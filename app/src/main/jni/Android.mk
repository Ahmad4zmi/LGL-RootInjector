LOCAL_PATH := $(call my-dir)
MAIN_LOCAL_PATH := $(call my-dir)

# ==============================================================================
# KittyInjector (prebuilt static)
# ==============================================================================
include $(CLEAR_VARS)
LOCAL_MODULE := AndKittyInjector
LOCAL_SRC_FILES := Libraries/AndKittyInjector/$(TARGET_ARCH_ABI)/libAndKittyInjector.so
include $(PREBUILT_SHARED_LIBRARY)

# ==============================================================================
# Dobby (prebuilt static)
# ==============================================================================
include $(CLEAR_VARS)
LOCAL_MODULE := libdobby
LOCAL_SRC_FILES := Libraries/Dobby/$(TARGET_ARCH_ABI)/libdobby.a
LOCAL_EXPORT_C_INCLUDES := $(LOCAL_PATH)/Libraries/Dobby
include $(PREBUILT_STATIC_LIBRARY)

# ==============================================================================
# Keystone (prebuilt static)
# ==============================================================================
include $(CLEAR_VARS)
LOCAL_MODULE := libkeystone
LOCAL_SRC_FILES := Libraries/KittyMemory/Deps/Keystone/libs-android/$(TARGET_ARCH_ABI)/libkeystone.a
LOCAL_EXPORT_C_INCLUDES := $(LOCAL_PATH)/Libraries/KittyMemory/Deps/Keystone
include $(PREBUILT_STATIC_LIBRARY)

# ==============================================================================
# MyLibName (Shared Library)
# ==============================================================================
include $(CLEAR_VARS)
LOCAL_MODULE    := MyLibName
# Code optimization
LOCAL_CFLAGS := -Wno-error=format-security -fvisibility=hidden -ffunction-sections -fdata-sections -w
LOCAL_CFLAGS += -fno-rtti -fno-exceptions -fpermissive
LOCAL_CPPFLAGS := -Wno-error=format-security -fvisibility=hidden -ffunction-sections -fdata-sections -w -Werror -s -std=c++17
LOCAL_CPPFLAGS += -Wno-error=c++11-narrowing -fms-extensions -fno-rtti -fno-exceptions -fpermissive
LOCAL_LDFLAGS += -Wl,--gc-sections,--strip-all -llog
LOCAL_ARM_MODE := arm

LOCAL_C_INCLUDES += $(MAIN_LOCAL_PATH)

# Here you add the cpp file (Removed trailing spaces and extra tabs)
LOCAL_SRC_FILES := Main.cpp \
    Libraries/SOCKET/client.cpp

LOCAL_LDLIBS := -llog -landroid -lGLESv2
include $(BUILD_SHARED_LIBRARY)

# ==============================================================================
# LibServer (Shared Library)
# ==============================================================================
include $(CLEAR_VARS)
LOCAL_MODULE    := LibServer

LOCAL_CFLAGS := -Wno-error=format-security -fvisibility=hidden -ffunction-sections -fdata-sections -w
LOCAL_CFLAGS += -fno-rtti -fno-exceptions -fpermissive
LOCAL_CPPFLAGS := -Wno-error=format-security -fvisibility=hidden -ffunction-sections -fdata-sections -w -Werror -s -std=c++17
LOCAL_CPPFLAGS += -Wno-error=c++11-narrowing -fms-extensions -fno-rtti -fno-exceptions -fpermissive
LOCAL_LDFLAGS += -Wl,--gc-sections,--strip-all -llog
LOCAL_ARM_MODE := arm

LOCAL_C_INCLUDES += $(MAIN_LOCAL_PATH)
LOCAL_C_INCLUDES += $(LOCAL_PATH)/Libraries/Dobby

# Here you add the cpp file (Removed trailing spaces and fixed casing)
LOCAL_SRC_FILES := Server.cpp \
    Libraries/KittyMemory/KittyArm64.cpp \
    Libraries/KittyMemory/KittyMemory.cpp \
    Libraries/KittyMemory/KittyScanner.cpp \
    Libraries/KittyMemory/KittyUtils.cpp \
    Libraries/KittyMemory/MemoryBackup.cpp \
    Libraries/KittyMemory/MemoryPatch.cpp \
    Libraries/SOCKET/server.cpp
    
LOCAL_LDLIBS := -llog -landroid -lGLESv2

LOCAL_STATIC_LIBRARIES := \
    libdobby \
    libkeystone

include $(BUILD_SHARED_LIBRARY)
