#!/usr/bin/env bash
# ساخت دوباره‌ی کتابخانه و مدل تبدیل صدا به متن.
# نیاز: Rust با هدف‌های aarch64-linux-android و thumbv7neon-linux-androideabi، و NDK در متغیر ANDROID_NDK
set -euo pipefail
COMMIT=39021c5372df3d311c9968583c60331e03ab097b
HERE=$(cd "$(dirname "$0")" && pwd); MAIN=$HERE/../../android/app/src/main
W=${WORK:-$(mktemp -d)}; BIN=$ANDROID_NDK/toolchains/llvm/prebuilt/linux-x86_64/bin
[ -d "$W/tinyasr" ] || git clone https://github.com/dkaraush/tinyasr.git "$W/tinyasr"
cd "$W/tinyasr"; git checkout -q "$COMMIT"
build() { # هدف راست، هدف clang، پوشه
  cargo rustc --release --features c-api --target "$1" --crate-type staticlib
  mkdir -p "$MAIN/jniLibs/$3"
  "$BIN/$2-clang" -O2 -fPIC -shared -Iinclude "$HERE/dictation.c" "target/$1/release/libtinyasr.a" \
    -Wl,-z,max-page-size=16384 -Wl,--gc-sections -Wl,--exclude-libs,ALL -Wl,--no-undefined -Wl,-s -lm -ldl \
    -o "$MAIN/jniLibs/$3/libdictation.so"
}
build aarch64-linux-android aarch64-linux-android24 arm64-v8a
build thumbv7neon-linux-androideabi armv7a-linux-androideabi24 armeabi-v7a
# پسوند gz را ابزار ساخت اندروید دست‌کاری می‌کند؛ محتوا همان gzip است
mkdir -p "$MAIN/assets/asr"
cp models/fa.tzf.gz "$MAIN/assets/asr/fa.bin"
cp models/silero_vad.onnx.gz "$MAIN/assets/asr/vad.bin"
cp LICENSE "$MAIN/assets/asr/LICENSE.txt"
