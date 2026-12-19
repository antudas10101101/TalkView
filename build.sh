#!/usr/bin/env bash
# Build a signed test APK with a local key. Never publish the build directory.
set -euo pipefail
umask 077
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
: "${sdk:?Set ANDROID_HOME to the Android SDK directory}"
tools="$sdk/build-tools/36.0.0"
platform="$sdk/platforms/android-36/android.jar"
test -f "$platform" && test -x "$tools/aapt2" || {
    echo 'Install Android SDK Platform 36 and Build Tools 36.0.0' >&2
    exit 1
}
mkdir -p build
work=$(mktemp -d build/work.XXXXXXXX)
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/classes" "$work/res/values" "$work/res/drawable"
cp styles.xml "$work/res/values/"
cp icon.xml "$work/res/drawable/"
"$tools/aapt2" compile --dir "$work/res" -o "$work/resources.zip"
"$tools/aapt2" link -I "$platform" --manifest AndroidManifest.xml \
    --version-code 3 --version-name 1.2 -o "$work/base.apk" "$work/resources.zip"
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -Xlint:-options \
    -classpath "$platform" -d "$work/classes" Main.java
java -cp "$tools/lib/d8.jar" com.android.tools.r8.D8 --min-api 30 --lib "$platform" \
    --output "$work" "$work"/classes/dev/antu/talkview/*.class
(cd "$work"; zip -q -0 base.apk classes.dex)
"$tools/zipalign" -f 4 "$work/base.apk" "$work/aligned.apk"
if [[ ! -f build/test.p12 ]]; then
    openssl rand -hex 32 > build/test.pass
    keytool -genkeypair -storetype PKCS12 -keystore build/test.p12 \
        -storepass:file build/test.pass -alias talkview -keyalg RSA \
        -keysize 3072 -validity 3650 -dname "CN=TalkView Local Test"
fi
"$tools/apksigner" sign --ks build/test.p12 --ks-pass file:build/test.pass \
    --out build/TalkView-test.apk "$work/aligned.apk"
"$tools/apksigner" verify --verbose build/TalkView-test.apk
"$tools/zipalign" -c 4 build/TalkView-test.apk
