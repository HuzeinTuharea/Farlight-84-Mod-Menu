#!/usr/bin/env bash
set -euo pipefail

NDK_VERSION="${NDK_VERSION:-26.3.11579264}"
ANDROID_SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"

if [ -z "$ANDROID_SDK" ]; then
    echo "ERROR: ANDROID_HOME is not set."
    exit 1
fi

NDK_DIR="$ANDROID_SDK/ndk/$NDK_VERSION"
if [ ! -d "$NDK_DIR" ]; then
    NDK_DIR=$(find "$ANDROID_SDK/ndk" -maxdepth 1 -mindepth 1 -type d | sort -V | tail -n 1 || true)
fi

if [ -z "$NDK_DIR" ] || [ ! -d "$NDK_DIR" ]; then
    echo "ERROR: Android NDK not found under $ANDROID_SDK/ndk"
    exit 1
fi

HOST_TAG="linux-x86_64"
if [ "$(uname -s)" = "Darwin" ]; then
    HOST_TAG="darwin-x86_64"
fi

CXX="$NDK_DIR/toolchains/llvm/prebuilt/$HOST_TAG/bin/aarch64-linux-android26-clang++"
if [ ! -x "$CXX" ]; then
    echo "ERROR: Compiler not found at $CXX"
    exit 1
fi

OUT_DIR="app/src/main/jniLibs/arm64-v8a"
mkdir -p "$OUT_DIR"

echo "[+] Building native root ESP daemon with $CXX"
"$CXX" -std=c++17 -O2 -Wall -Wextra -Wno-unused-parameter \
    -fPIE -pie -pthread \
    native_daemon/src/main.cpp \
    native_daemon/src/memory.cpp \
    native_daemon/src/ue4.cpp \
    -I native_daemon/include \
    -o "$OUT_DIR/libfarlight_esp_daemon.so"

"$NDK_DIR/toolchains/llvm/prebuilt/$HOST_TAG/bin/llvm-strip" "$OUT_DIR/libfarlight_esp_daemon.so" || true
ls -lh "$OUT_DIR/libfarlight_esp_daemon.so"
echo "[+] Native daemon compiled successfully."
