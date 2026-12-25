#!/bin/bash
set -euo pipefail
APP=~/workspace/apk-geocampro-akaro
WORK=$APP/manual-build
APK_NAME=gps-akaro-1.0.0.apk
ANDROID_JAR=~/Android/Sdk/platforms/android-34/android.jar
BT=~/Android/Sdk/build-tools/36.1.0
export JAVA_HOME=~/jdk17; export PATH=~/jdk17/bin:$PATH
# Signer sama dengan GPS Map Akaro (keystore yang sama, alias akaro-gpsmap)
KEYSTORE=~/workspace/apk-gpsmap-akaro/release.keystore
KS_INFO=~/workspace/apk-gpsmap-akaro/release-keystore-info.md
KS_PASS=$(grep 'Store password' "$KS_INFO" | head -1 | sed 's/.*`\([^`]*\)`.*/\1/')
# Rakit HTML final: template + piexifjs lokal tertanam
PYBIN=$(command -v python3 || echo ~/workspace/moneyprinterturbo/.venv/bin/python)
"$PYBIN" - "$APP" <<'PY'
import os,sys
app=sys.argv[1]
tpl=open(os.path.join(app,'gps-akaro.template.html'),encoding='utf-8').read()
piexif=open(os.path.join(app,'piexif.js'),encoding='utf-8').read()
assert '/*__PIEXIF__*/' in tpl
out=tpl.replace('/*__PIEXIF__*/',piexif)
open(os.path.join(app,'gps-akaro.html'),'w',encoding='utf-8').write(out)
os.makedirs(os.path.join(app,'assets'),exist_ok=True)
open(os.path.join(app,'assets','gps-akaro.html'),'w',encoding='utf-8').write(out)
print('html final',len(out.encode()),'byte')
PY
rm -rf "$WORK"; mkdir -p "$WORK/classes" "$WORK/dex" "$WORK/gen"
"$BT/aapt2" compile --dir "$APP/res" -o "$WORK/compiled.zip"
"$BT/aapt2" link -o "$WORK/base.apk" -I "$ANDROID_JAR" --manifest "$APP/AndroidManifest.xml" \
  --java "$WORK/gen" -R "$WORK/compiled.zip" -A "$APP/assets" --auto-add-overlay \
  --min-sdk-version 24 --target-sdk-version 34 --version-code 1 --version-name 1.0.0
javac -encoding UTF-8 -cp "$ANDROID_JAR" -d "$WORK/classes" \
  $(find "$WORK/gen" -name "*.java") $(find "$APP/src" -name "*.java")
echo "classes: $(find "$WORK/classes" -name '*.class' | wc -l)"
jar cf "$WORK/classes.jar" -C "$WORK/classes" .
"$BT/d8" --release --lib "$ANDROID_JAR" --min-api 24 --output "$WORK/dex" "$WORK/classes.jar"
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
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --ks-key-alias akaro-gpsmap --out "$APP/$APK_NAME" "$WORK/aligned.apk"
"$BT/apksigner" verify --verbose --print-certs "$APP/$APK_NAME" | head -8
"$BT/aapt2" dump badging "$APP/$APK_NAME" | grep -E "^(package:|sdkVersion:|targetSdkVersion:|uses-permission:|application-label:|launchable-activity:)"
ls -la "$APP/$APK_NAME"; sha256sum "$APP/$APK_NAME"
