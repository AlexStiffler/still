# Build Instructions (Excluded `.sh` Script Contents)

Gmail blocks `.apk` binaries and `.sh` shell scripts inside email attachments.
To rebuild `StillMinimalistDark-v1.0.0.apk` locally, save the commands below as
`android-launcher/build.sh`, make it executable (`chmod +x android-launcher/build.sh`),
and run it with Android SDK build-tools `35.0.0`, platform `android-35`, and Java 11+.

```bash
#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT_DIR="${SCRIPT_DIR}/../build"
WORK_DIR="${OUT_DIR}/work"

SDK_ROOT="${ANDROID_HOME:-/opt/android-sdk}"
BUILD_TOOLS="${SDK_ROOT}/build-tools/35.0.0"
PLATFORM_JAR="${SDK_ROOT}/platforms/android-35/android.jar"

rm -rf "${WORK_DIR}"
mkdir -p "${WORK_DIR}/gen" "${WORK_DIR}/classes" "${WORK_DIR}/dex" "${WORK_DIR}/res_compiled"

echo "1/6 Compiling Android resources with aapt2..."
"${BUILD_TOOLS}/aapt2" compile \
  --dir "${SCRIPT_DIR}/res" \
  -o "${WORK_DIR}/res_compiled/resources.zip"

echo "2/6 Linking resources and generating R.java..."
"${BUILD_TOOLS}/aapt2" link \
  -I "${PLATFORM_JAR}" \
  --manifest "${SCRIPT_DIR}/AndroidManifest.xml" \
  --java "${WORK_DIR}/gen" \
  -o "${WORK_DIR}/app-unaligned.apk" \
  "${WORK_DIR}/res_compiled/resources.zip"

echo "3/6 Compiling Java sources..."
mapfile -t JAVA_FILES < <(find "${SCRIPT_DIR}/src" "${WORK_DIR}/gen" -name "*.java")
javac -source 11 -target 11 \
  -classpath "${PLATFORM_JAR}" \
  -d "${WORK_DIR}/classes" \
  "${JAVA_FILES[@]}"

echo "4/6 Converting bytecode to DEX with d8..."
mapfile -t CLASS_FILES < <(find "${WORK_DIR}/classes" -name "*.class")
"${BUILD_TOOLS}/d8" \
  --lib "${PLATFORM_JAR}" \
  --min-api 26 \
  --output "${WORK_DIR}/dex" \
  "${CLASS_FILES[@]}"

echo "5/6 Packaging classes.dex and aligning APK..."
(cd "${WORK_DIR}/dex" && zip -q -u "${WORK_DIR}/app-unaligned.apk" classes.dex)
"${BUILD_TOOLS}/zipalign" -f 4 "${WORK_DIR}/app-unaligned.apk" "${WORK_DIR}/app-aligned.apk"

KEYSTORE="${WORK_DIR}/debug.keystore"
if [[ ! -f "${KEYSTORE}" ]]; then
  keytool -genkeypair -v \
    -keystore "${KEYSTORE}" \
    -storepass android \
    -alias androiddebugkey \
    -keypass android \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=Still Minimalist,O=Android,C=US" >/dev/null 2>&1
fi

echo "6/6 Signing APK with apksigner (v1 + v2 + v3)..."
FINAL_APK="${OUT_DIR}/StillMinimalistDark-v1.0.0.apk"
"${BUILD_TOOLS}/apksigner" sign \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --ks "${KEYSTORE}" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --ks-key-alias androiddebugkey \
  --out "${FINAL_APK}" \
  "${WORK_DIR}/app-aligned.apk"

"${BUILD_TOOLS}/apksigner" verify --verbose "${FINAL_APK}" | head -n 10
ls -lh "${FINAL_APK}"
echo "Build complete: ${FINAL_APK}"
```
