#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
MODE="${1:-all}"
OUT_DIR="${2:-$ROOT/build/native}"
CC="${CC:-cc}"
CFLAGS=(-std=c11 -O2 -fPIC -Wall -Wextra -Werror)

mkdir -p "$OUT_DIR"

build_cli() {
    "$CC" "${CFLAGS[@]}" \
        "$ROOT/lyn/native/lyndex_json.c" \
        "$ROOT/lyn/native/lyndex_core.c" \
        "$ROOT/lyn/native/lyndex_cli.c" \
        -lm -o "$OUT_DIR/lyndex_cli"
    echo "built $OUT_DIR/lyndex_cli"
}

build_jni() {
    local java_home="${JAVA_HOME:-}"
    if [[ -z "$java_home" ]]; then
        local javac_path
        javac_path="$(command -v javac || true)"
        if [[ -n "$javac_path" ]]; then
            java_home="$(dirname "$(dirname "$(readlink -f "$javac_path")")")"
        fi
    fi
    if [[ -z "$java_home" || ! -f "$java_home/include/jni.h" ]]; then
        echo "JAVA_HOME must point to a JDK with JNI headers" >&2
        exit 1
    fi

    local platform_include="$java_home/include/linux"
    if [[ "$(uname -s)" == "Darwin" ]]; then
        platform_include="$java_home/include/darwin"
    fi

    "$CC" "${CFLAGS[@]}" -shared \
        -I"$java_home/include" -I"$platform_include" \
        "$ROOT/lyn/native/lyndex_json.c" \
        "$ROOT/lyn/native/lyndex_core.c" \
        "$ROOT/lyn/native/lyndex_jni.c" \
        -lm -o "$OUT_DIR/liblyndex_core.so"
    echo "built $OUT_DIR/liblyndex_core.so"
}

case "$MODE" in
    all)
        build_cli
        build_jni
        ;;
    cli)
        build_cli
        ;;
    jni)
        build_jni
        ;;
    *)
        echo "usage: $0 [all|cli|jni] [output-dir]" >&2
        exit 2
        ;;
esac
