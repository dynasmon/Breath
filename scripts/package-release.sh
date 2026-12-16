#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME to your Android SDK}"
tools="$ANDROID_HOME/build-tools/37.0.0"
out="$PWD/dist"
apk="Breath-v1.0.0.apk"
mkdir -p "$out"
src=app/build/outputs/apk/release/app-release.apk
"$tools/apksigner" verify --verbose --print-certs "$src" > "$out/signature.txt"
"$tools/zipalign" -c -P 16 4 "$src"
"$tools/aapt" dump badging "$src" > "$out/manifest.txt"
grep -q "package: name='com.dynasmon.breath' versionCode='1' versionName='1.0.0'" "$out/manifest.txt"
grep -q "sdkVersion:'26'" "$out/manifest.txt"
grep -q "targetSdkVersion:'37'" "$out/manifest.txt"
if grep -q 'android.permission.INTERNET' "$out/manifest.txt"; then
    echo 'Unexpected network permission' >&2
    exit 1
fi
cp "$src" "$out/$apk"
(cd "$out" && sha256sum "$apk" > "$apk.sha256")
python3 - <<'PY'
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
base=Path("dist")
with ZipFile(base/"Breath-source.zip","w",ZIP_DEFLATED) as z:
    for name in ("README.md","settings.gradle.kts","gradle.properties","gradlew","gradlew.bat",".gitignore","app/build.gradle.kts","app/proguard-rules.pro"):
        z.write(name)
    for root in ("app/src","app/schemas","gradle/wrapper","docs","scripts"):
        for path in sorted(Path(root).rglob("*")):
            if not path.is_file(): continue
            if path.suffix in (".p12",".jks",".keystore",".secret") or path.name in ("password","local.properties"): raise ValueError(path)
            z.write(path)
with ZipFile(base/"Breath-source.zip") as z:
    assert z.testzip() is None
images=sorted(Path("app/build/screens").glob("*.png")) + sorted(Path("build/device").glob("*.png"))
if images:
    with ZipFile(base/"Breath-screens.zip","w",ZIP_DEFLATED) as z:
        for path in images: z.write(path, path.parent.name+"/"+path.name)
PY
cat "$out/$apk.sha256"
