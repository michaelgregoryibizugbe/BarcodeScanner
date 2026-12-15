#!/bin/bash
set -e
ROOT=/workspace/android-build
SDK=$ROOT/tools
BT=$SDK/build-tools
JAR=$SDK/plat/android-34/android.jar
export PATH=$SDK/jdk17/bin:$PATH
APP=$ROOT/app
OUT=$ROOT/build

rm -rf $OUT
mkdir -p $OUT/gen $OUT/classes $OUT/dex

echo "== aapt2 compile =="
$BT/aapt2 compile --dir $APP/res -o $OUT/res.zip

echo "== aapt2 link =="
$BT/aapt2 link -o $OUT/base.apk -I $JAR --manifest $APP/AndroidManifest.xml \
  --min-sdk-version 24 --target-sdk-version 34 --java $OUT/gen $OUT/res.zip

echo "== javac =="
javac -source 8 -target 8 -nowarn -classpath $JAR -d $OUT/classes \
  $(find $OUT/gen $APP/src -name '*.java')

echo "== d8 =="
$BT/d8 --release --lib $JAR --output $OUT/dex $(find $OUT/classes -name '*.class')

echo "== package =="
(cd $OUT/dex && zip -q -u $OUT/base.apk classes.dex)

echo "== zipalign =="
$BT/zipalign -f 4 $OUT/base.apk $OUT/aligned.apk

if [ ! -f $ROOT/debug.keystore ]; then
  keytool -genkeypair -keystore $ROOT/debug.keystore -alias androiddebugkey \
    -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=EstateGuard Demo,O=EstateGuard,C=SG"
fi

echo "== sign =="
$BT/apksigner sign --ks $ROOT/debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out $ROOT/EstateGuard-Demo.apk $OUT/aligned.apk

echo "== verify =="
$BT/apksigner verify --print-certs $ROOT/EstateGuard-Demo.apk | head -5
ls -la $ROOT/EstateGuard-Demo.apk
