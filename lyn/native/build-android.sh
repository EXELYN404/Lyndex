#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
NDK="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
if [[ -z "$NDK" || ! -d "$NDK/toolchains/llvm/prebuilt" ]]; then
    echo "Set ANDROID_NDK_HOME to an installed Android NDK" >&2
    exit 1
fi

HOST_TAG="linux-x86_64"
if [[ "$(uname -s)" == "Darwin" ]]; then
    HOST_TAG="darwin-x86_64"
fi
TOOLCHAIN="$NDK/toolchains/llvm/prebuilt/$HOST_TAG/bin"
API=26
ABIS=("$@")
if [[ ${#ABIS[@]} -eq 0 ]]; then
    ABIS=(arm64-v8a x86_64)
fi

for abi in "${ABIS[@]}"; do
    case "$abi" in
        arm64-v8a) target="aarch64-linux-android$API-clang" ;;
        armeabi-v7a) target="armv7a-linux-androideabi$API-clang" ;;
        x86_64) target="x86_64-linux-android$API-clang" ;;
        x86) target="i686-linux-android$API-clang" ;;
        *) echo "unsupported ABI: $abi" >&2; exit 2 ;;
    esac

    out="$ROOT/androidApp/src/main/jniLibs/$abi"
    mkdir -p "$out"
    "$TOOLCHAIN/$target" -std=c11 -O2 -fPIC -shared \
        "$ROOT/lyn/native/lyndex_json.c" \
        "$ROOT/lyn/native/lyndex_core.c" \
        "$ROOT/lyn/native/lyndex_jni.c" \
        -lm -o "$out/liblyndex_core.so"
    echo "built $out/liblyndex_core.so"
done
