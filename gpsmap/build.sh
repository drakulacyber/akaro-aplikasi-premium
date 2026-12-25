#!/bin/bash
set -euo pipefail
APP=~/workspace/apk-gpsmap-akaro
WORK=$APP/manual-build
APK_NAME=gpsmap-akaro-1.6.1.apk
ANDROID_JAR=~/Android/Sdk/platforms/android-34/android.jar
BT=~/Android/Sdk/build-tools/36.1.0
export JAVA_HOME=~/jdk17; export PATH=~/jdk17/bin:$PATH
if [ ! -f "$APP/release.keystore" ]; then
  PASS=$(head -c 24 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 20)
  keytool -genkeypair -keystore "$APP/release.keystore" -alias akaro-gpsmap -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$PASS" -keypass "$PASS" -dname "CN=GPS Map Akaro, O=Akaro, C=ID" >/dev/null
  printf 'Store password: `%s`\nAlias: akaro-gpsmap\n' "$PASS" > "$APP/release-keystore-info.md"
  chmod 600 "$APP/release.keystore" "$APP/release-keystore-info.md"
fi
KS_PASS=$(grep 'Store password' "$APP/release-keystore-info.md" | head -1 | sed 's/.*`\([^`]*\)`.*/\1/')
rm -rf "$WORK"; mkdir -p "$WORK/classes" "$WORK/dex" "$WORK/gen"
"$BT/aapt2" compile --dir "$APP/res" -o "$WORK/compiled.zip"
"$BT/aapt2" link -o "$WORK/base.apk" -I "$ANDROID_JAR" --manifest "$APP/AndroidManifest.xml" \
  --java "$WORK/gen" -R "$WORK/compiled.zip" --auto-add-overlay \
  --min-sdk-version 24 --target-sdk-version 34 --version-code 15 --version-name 1.6.1
javac -encoding UTF-8 -cp "$ANDROID_JAR" -d "$WORK/classes" \
  $(find "$WORK/gen" -name "*.java") $(find "$APP/src" -name "*.java")
echo "classes: $(find "$WORK/classes" -name '*.class' | wc -l)"
jar cf "$WORK/classes.jar" -C "$WORK/classes" .
"$BT/d8" --release --lib "$ANDROID_JAR" --min-api 24 --output "$WORK/dex" "$WORK/classes.jar"
PYBIN=$(command -v python3 || echo ~/workspace/moneyprinterturbo/.venv/bin/python)
"$PYBIN" - "$WORK/base.apk" "$WORK/final-unaligned.apk" "$WORK/dex" <<'PY'
import os,sys,zipfile
base,out,dexdir=sys.argv[1:4]
zin=zipfile.ZipFile(base); zout=zipfile.ZipFile(out,"w",zipfile.ZIP_DEFLATED)
for item in zin.infolist(): zout.writestr(item,zin.read(item.filename))
zin.close()
for n in sorted(os.listdir(dexdir)):
    if n.endswith(".dex"):
        zi=zipfile.ZipInfo(n); zi.compress_type=zipfile.ZIP_STORED; zout.writestr(zi,open(os.path.join(dexdir,n),"rb").read())
zout.close(); print("assembled",os.path.getsize(out))
PY
"$BT/zipalign" -f -p 4 "$WORK/final-unaligned.apk" "$WORK/aligned.apk"
"$BT/apksigner" sign --ks "$APP/release.keystore" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --ks-key-alias akaro-gpsmap --out "$APP/$APK_NAME" "$WORK/aligned.apk"
"$BT/apksigner" verify --verbose --print-certs "$APP/$APK_NAME" | head -8
"$BT/aapt2" dump badging "$APP/$APK_NAME" | grep -E "^(package:|sdkVersion:|targetSdkVersion:|uses-permission:|application-label:|launchable-activity:)"
ls -la "$APP/$APK_NAME"; sha256sum "$APP/$APK_NAME"
