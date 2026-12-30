#!/bin/bash
# TinyASR'yi sabit bir surumden derler ve libsuper.so olarak uygulamaya koyar.
set -euo pipefail
cd "$(dirname "$0")/.."
SURUM=c2e03f26442ab2e4b9e14c3919a85eede2f86d84
NDK="${ANDROID_NDK_LATEST_HOME:-${ANDROID_NDK_HOME:-}}"
CLANG="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android29-clang"
AR="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-ar"
if [ ! -d tinyasr ]; then
  # Modeller (1,3 GB) inmesin diye yalnizca kaynak klasorleri alinir.
  git clone --filter=blob:none --no-checkout https://github.com/dkaraush/tinyasr tinyasr
  git -C tinyasr sparse-checkout set src include
fi
git -C tinyasr checkout -q "$SURUM"
rustup target add aarch64-linux-android
CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$CLANG" CARGO_TARGET_AARCH64_LINUX_ANDROID_AR="$AR" \
  cargo build --manifest-path tinyasr/Cargo.toml --release --features c-api --target aarch64-linux-android
mkdir -p app/src/main/jniLibs/arm64-v8a
"$CLANG" -shared -fPIC -O2 -Itinyasr/include yerel/kopru.c \
  tinyasr/target/aarch64-linux-android/release/libtinyasr.a \
  -Wl,--gc-sections -Wl,--no-undefined -Wl,-z,max-page-size=16384 -s -lm -ldl -llog \
  -o app/src/main/jniLibs/arm64-v8a/libsuper.so
ls -la app/src/main/jniLibs/arm64-v8a
