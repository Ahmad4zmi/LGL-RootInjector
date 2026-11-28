# Android Mod Injector

## Rework

This project is a rework of the LGL-based [NepMods Android-Mod-Inject](https://github.com/NepMods/Android-Mod-Inject) injector.

## How It Works

To understand how it works, check these files:

* [Main.cpp](app/src/main/jni/Main.cpp)
* [server.cpp](app/src/main/jni/server.cpp)
* [FloatingModMenuService.java](app/src/main/java/uk/lgl/modmenu/FloatingModMenuService.java)

## Credits

* NepMods, [Android-Mod-Inject](https://github.com/NepMods/Android-Mod-Inject) (base of this rework)
* LGLTeam, [Android Mod Menu](https://github.com/LGLTeam/Android-Mod-Menu) (mod template)
* MJx0, [KittyMemory](https://github.com/MJx0/KittyMemory) (memory patching and utilities)
* jmpews, [Dobby](https://github.com/jmpews/Dobby) (hook framework)
* MJx0, [AndKittyInjector](https://github.com/MJx0/AndKittyInjector) (library injector)
* [Keystone](https://github.com/keystone-engine/keystone) (assembler used by KittyMemory)
* Chainfire / evilsocket, [inject library framework](https://github.com/Chainfire/inject-hook-cflumen) (original project)
