#include <list>
#include <vector>
#include <mutex>
#include <string.h>
#include <stdint.h>
#include <pthread.h>
#include <cstring>
#include <jni.h>
#include <unistd.h>
#include <fstream>
#include <iostream>
#include <dlfcn.h>
#include <sys/mman.h>

#include "Includes/Logger.h"
#include "Includes/obfuscate.h"
#include "Includes/Utils.h"
#include <Libraries/SOCKET/server.h>
#include "Libraries/Dobby/dobby.h"
#include "Libraries/KittyMemory/KittyInclude.hpp"

#define targetLibName OBFUSCATE("libil2cpp.so")

#include "Includes/Misc.h"

enum Mode { InitMode = 1, HackMode = 2, StopMode = 3, EspMode = 99 };

struct Request {
    int Mode; bool boolean; int value;
    int screenWidth; int screenHeight; char text[96];
};
struct Response { bool Success; };

SocketServer server;

int InitServer() {
    if (!server.Create()) return -1;
    if (!server.Bind()) return -1;
    if (!server.Listen()) return -1;
    return 0;
}

// ---- feature IDs ----
#define FEAT_GOD_MODE      2
#define FEAT_ONE_HIT       3
#define FEAT_DMG_MUL       4
#define FEAT_DEF_MUL       5
#define FEAT_DUMB_ENEMY    6

volatile bool g_ready = false;
JavaVM *g_vm = nullptr;

volatile bool godMode   = false;
volatile bool oneHit    = false;
volatile int  dmgMulIdx = 0;
volatile int  defMulIdx = 0;
volatile bool IsDumbEnemy = false;

static const double kCombatFactors[9] = {1, 2, 5, 10, 25, 50, 100, 250, 500};

struct Hit {
    int kind; int pad;
    void *skill;
    void *attacker;
    void *defender;
    double damage;
    double raw_damage;
    uint8_t flags[8];
    int hit_type;
    int source_type;
    int skill_type;
    int tail_pad;
};

// ---- Safe Pointer & Owner Checks ----
static inline bool IsValidPtr(void *p) {
    uintptr_t a = (uintptr_t)p;
    return a > 0x10000 && a < 0x00007FFFFFFFFFFF;
}

// IsValidPtr only range-checks the address. A garbage-but-in-range pointer (common
// right after a struct layout mismatch, or reading a field during an object's
// construction/teardown) still passes it and will SIGSEGV the game thread on
// dereference. mincore() fails with ENOMEM for any address not backed by a mapping
// in this process, so it's a cheap way to confirm the page is actually there first.
static inline bool IsReadablePtr(void *p, size_t len = 1) {
    if (!IsValidPtr(p)) return false;
    uintptr_t pageStart = (uintptr_t)p & ~((uintptr_t)0xFFF);
    uintptr_t pageEnd   = ((uintptr_t)p + len + 0xFFF) & ~((uintptr_t)0xFFF);
    size_t numPages = (pageEnd - pageStart) / 0x1000;
    unsigned char vec[32]; // enough for 128KB of range, far more than ever needed here
    if (numPages > sizeof(vec)) numPages = sizeof(vec);
    return mincore((void *)pageStart, numPages * 0x1000, vec) == 0;
}

static inline uint8_t UnitCat(void *u) {
    if (!IsReadablePtr(u, 0x19)) return 0xFF;
    return *(uint8_t *)((uintptr_t)u + 0x18);
}

static inline bool PlayerSide(uint8_t c) { return c == 0 || c == 2 || c == 4; }

static inline uint8_t OwnerCat(void *skillMod) {
    if (!IsReadablePtr(skillMod, 0x18)) return 0xFF;
    void *owner = *(void **)((uintptr_t)skillMod + 0x10);
    if (!IsReadablePtr(owner, 0x19)) return 0xFF;
    return UnitCat(owner);
}

static inline double Clamp(double v) {
    if (v < 0.0) return 0.0;
    if (v > 1e15) return 1e15;
    return v;
}

// ============================================================
// COMBAT HOOK
// ============================================================
void (*old_Hit)(void *instance, Hit *hit, const void *mi);
void Hit_hook(void *instance, Hit *hit, const void *mi) {
    if (hit != NULL) {
        uint8_t dAtk = UnitCat(hit->attacker);
        uint8_t dDef = UnitCat(hit->defender);

        // enemy is being hit by player
        if (dDef == 1 && PlayerSide(dAtk)) {
            double dmg = hit->damage;
            if (oneHit) {
                dmg = 1000000.0;
            } else if (dmgMulIdx != 0) {
                dmg = Clamp(dmg * kCombatFactors[dmgMulIdx]);
            }

            Hit copy = *hit;
            copy.damage     = dmg;
            copy.raw_damage = dmg;
            old_Hit(instance, &copy, mi);
            return;
        }

        // player side is being hit
        if (PlayerSide(dDef)) {
            if (godMode) {
                Hit copy = *hit;
                copy.damage     = 0.0;
                copy.raw_damage = 0.0;
                old_Hit(instance, &copy, mi);
                return;
            }
            if (defMulIdx != 0) {
                Hit copy = *hit;
                copy.damage     = Clamp(hit->damage / kCombatFactors[defMulIdx]);
                copy.raw_damage = Clamp(hit->raw_damage / kCombatFactors[defMulIdx]);
                old_Hit(instance, &copy, mi);
                return;
            }
        }
    }
    old_Hit(instance, hit, mi);
}

// 0x6273510: private bool JJKHJOHKBJA(global::HKINEEMNIMF, bool)
bool (*old_DumbEnemy)(void *instance, void *skill, bool flag, const void *mi);
bool DumbEnemy(void *instance, void *skill, bool flag, const void *mi) {
    if (IsDumbEnemy && instance != NULL && OwnerCat(instance) == 1) {
        return false;
    }
    return old_DumbEnemy(instance, skill, flag, mi);
}

void Hooks() {
    HOOK("0x6AC1D90", Hit_hook, old_Hit);
    HOOK("0x6273510", DumbEnemy, old_DumbEnemy);
    g_ready = true;
}

static int ClampIdx(int v, int hi) { return v < 0 ? 0 : (v > hi ? hi : v); }

static bool HandleFeature(const Request &r) {
    switch (r.Mode) {
        case FEAT_GOD_MODE: godMode   = r.value != 0;         break;
        case FEAT_ONE_HIT:  oneHit    = r.value != 0;         break;
        case FEAT_DMG_MUL:  dmgMulIdx = ClampIdx(r.value, 8); break;
        case FEAT_DEF_MUL:  defMulIdx = ClampIdx(r.value, 8); break;
        case FEAT_DUMB_ENEMY: IsDumbEnemy = r.value != 0;     break;
        default: return false;
    }
    // The value is now stored either way, so a toggle made before Hooks() has run is
    // not lost -- it takes effect the moment the hook installs. g_ready still governs
    // the reported success, so the UI's "ready" status stays honest.
    return g_ready;
}

void *CreateServer(void *) {
    if (InitServer() != 0) {
        // Bind/listen failed -- most likely this lib is already loaded once in this
        // process and still owns the port. Nothing more this thread can do.
        return nullptr;
    }
    // Keep serving clients for the life of the process instead of exiting after the
    // first one disconnects. Without this loop, once the Java-side client dropped for
    // any reason (menu app killed by the system ANR dialog, socket error, etc.) no
    // later Retry could ever reconnect, because nothing was accepting anymore.
    while (true) {
        if (!server.Accept()) {
            usleep(200000); // avoid a tight spin if Accept() fails fast
            continue;
        }
        Request request{};
        while (server.receive((void *) &request) > 0) {
            Response response{};
            response.Success = (request.Mode == Mode::InitMode) ? true : HandleFeature(request);
            server.sendX((void *) &response, sizeof(response));
        }
        // Client disconnected (receive() returned <= 0) -- loop back and accept the
        // next connection attempt instead of returning.
    }
    return nullptr;
}

void *Thread(void *) {
    do {
        sleep(1);
        g_il2cppBaseMap = KittyMemory::getElfBaseMap("libil2cpp.so");
    } while (!g_il2cppBaseMap.isValid());

    Hooks();
    return NULL;
}

extern "C" jint JNIEXPORT JNI_OnLoad(JavaVM *vm, void *key) {
    if (key != (void *) 1337) return JNI_VERSION_1_6;

    // The environment is shared by every copy of this lib loaded into the same
    // process, so this survives across repeated injection attempts even though each
    // one is a fresh memfd-mapped instance with its own globals.
    if (getenv("MODMENU_LIB_LOADED") != nullptr) {
        LOGD(OBFUSCATE("JNI_OnLoad called again in an already-injected process; ignoring."));
        return JNI_VERSION_1_6;
    }
    setenv("MODMENU_LIB_LOADED", "1", 1);

    g_vm = vm;

    pthread_t PidThread;
    pthread_create(&PidThread, NULL, Thread, NULL);

    pthread_t ptid;
    pthread_create(&ptid, nullptr, CreateServer, nullptr);

    return JNI_VERSION_1_6;
}

