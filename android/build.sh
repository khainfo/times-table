set -e
cd /root/ttshell
SDK=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build && mkdir -p build/gen build/classes
aapt package -f -m -0 arsc -0 png -J build/gen -M AndroidManifest.xml -S res -A assets -I $SDK -F build/res.apk
javac --release 8 -Xlint:-options -classpath $SDK -d build/classes build/gen/my/kids/timestables/R.java src/my/kids/timestables/*.java
dalvik-exchange --dex --min-sdk-version=21 --output=build/classes.dex build/classes
cp build/res.apk build/unsigned.apk
(cd build && zip -q unsigned.apk classes.dex)
zipalign -f -p 4 build/unsigned.apk build/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias kids -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Times Tables"
apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out build/TimesTables.apk build/aligned.apk
apksigner verify -v build/TimesTables.apk | head -5
ls -la build/TimesTables.apk
