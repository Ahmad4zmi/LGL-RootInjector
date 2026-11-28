#include <list>
#include <vector>
#include <string.h>
#include <pthread.h>
#include <cstring>
#include <jni.h>
#include <unistd.h>
#include <fstream>
#include <iostream>
#include <dlfcn.h>
#include "Includes/Logger.h"
#include "Includes/obfuscate.h"
#include "Includes/Utils.h"
#include "Menu.h"
#include <Libraries/SOCKET/client.h>
#include <Libraries/SOCKET/IncludeClient.h>

// ---- feature IDs (must match server.cpp) ----
//  2  God Mode            (toggle)
//  3  One-Hit Kill        (toggle)
//  4  Damage Multiplier   (seekbar index 0..8 -> x1,x2,x5,x10,x25,x50,x100,x250,x500)
//  5  Defense Multiplier  (seekbar index 0..8 -> same table)
//  6  Dumb Enemy          (toggle)

//JNI calls
extern "C" {

    JNIEXPORT jobjectArray
    JNICALL
    Java_uk_lgl_modmenu_FloatingModMenuService_getFeatureList(JNIEnv *env, jobject context) {
        jobjectArray ret;

        const char *features[] = {
            OBFUSCATE("Category_Combat"),
            OBFUSCATE("2_Toggle_God Mode"),
            OBFUSCATE("3_Toggle_One-Hit Kill"),
            OBFUSCATE("4_SeekBar_Damage Multiplier_0_8"),
            OBFUSCATE("5_SeekBar_Defense Multiplier_0_8"),
            OBFUSCATE("6_Toggle_DumbEnemy"),
        };

        //Now you dont have to manually update the number everytime;
        int Total_Feature = (sizeof features / sizeof features[0]);
        ret = (jobjectArray)
        env->NewObjectArray(Total_Feature, env->FindClass(OBFUSCATE("java/lang/String")),
            env->NewStringUTF(""));

        for (int i = 0; i < Total_Feature; i++)
            env->SetObjectArrayElement(ret, i, env->NewStringUTF(features[i]));

        pthread_t ptid;
        pthread_create(&ptid, NULL, antiLeech, NULL);

        return (ret);
    }

    JNIEXPORT void JNICALL
    Java_uk_lgl_modmenu_Preferences_Changes(JNIEnv *env, jclass clazz, jobject obj,
        jint featNum, jstring featName, jint value,
        jboolean boolean, jstring str) {

        LOGD(OBFUSCATE("Feature name: %d - %s | Value: = %d | Bool: = %d | Text: = %s"), featNum,
            env->GetStringUTFChars(featName, 0), value,
            boolean, str != NULL ? env->GetStringUTFChars(str, 0): "");

        switch (featNum) {
            // seekbars: send the value
            case 4:
            case 5:
                Send(featNum, (int) value);
                break;

            // toggles: send the state (1 = on, 0 = off)
            case 2:
            case 3:
            case 6:
                Send(featNum, (int) boolean);
                break;
        }
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_uk_lgl_modmenu_FloatingModMenuService_DrawOn(JNIEnv *env, jclass type, jobject espView, jobject canvas) {
	/*
    espOverlay = ESP(env, espView, canvas);
    if (espOverlay.isValid()) {
        DrawESP(espOverlay, espOverlay.getWidth(), espOverlay.getHeight());
    }
	*/
}


extern "C" {
    JNIEXPORT jboolean JNICALL
    Java_uk_lgl_modmenu_FloatingModMenuService_IsConnected(JNIEnv *env, jobject thiz) {
        return client.connected;
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_uk_lgl_modmenu_FloatingModMenuService_Init(JNIEnv *env, jobject thiz) {
    startClient();
}

extern "C"
JNIEXPORT void JNICALL
Java_uk_lgl_modmenu_FloatingModMenuService_Stop(JNIEnv *env, jobject type) {
    stopClient();
}

