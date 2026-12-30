#!/bin/bash
# TinyASR'yi sabit bir surumden derler ve libsuper.so olarak uygulamaya koyar.
set -euo pipefail
# ABI=x86_64: yalnizca sanal telefon denemesi icin
ABI="${ABI:-arm64-v8a}"
[ "$ABI" = x86_64 ] && M=x86_64 || M=aarch64
MB=$(echo $M | tr a-z A-Z)
cd "$(dirname "$0")/.."
SURUM=c2e03f26442ab2e4b9e14c3919a85eede2f86d84
NDK="${ANDROID_NDK_LATEST_HOME:-${ANDROID_NDK_HOME:-}}"
CLANG="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/$M-linux-android29-clang"
AR="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-ar"
if [ ! -d tinyasr ]; then
  # Modeller (1,3 GB) inmesin diye yalnizca kaynak klasorleri alinir.
  git clone --filter=blob:none --no-checkout https://github.com/dkaraush/tinyasr tinyasr
  git -C tinyasr sparse-checkout set src include
fi
git -C tinyasr checkout -q "$SURUM"
rustup target add $M-linux-android
env "CARGO_TARGET_${MB}_LINUX_ANDROID_LINKER=$CLANG" "CARGO_TARGET_${MB}_LINUX_ANDROID_AR=$AR" \
  cargo build --manifest-path tinyasr/Cargo.toml --release --features c-api --target $M-linux-android
mkdir -p app/src/main/jniLibs/$ABI
"$CLANG" -shared -fPIC -O2 -Itinyasr/include yerel/kopru.c \
  tinyasr/target/$M-linux-android/release/libtinyasr.a \
  -Wl,--gc-sections -Wl,--no-undefined -Wl,-z,max-page-size=16384 -s -lm -ldl -llog \
  -o app/src/main/jniLibs/$ABI/libsuper.so
ls -la app/src/main/jniLibs/$ABI
