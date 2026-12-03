#!/bin/bash
# ccnc/ 의 공식 소스로 12개 앱을 빌드하고 공식 APK와 비교합니다 (결과: out/source/apk, 설치 패키지는 translate.sh가 만듦).
# 공식 소스에 없는 폰트·그림은 공식 릴리스 APK에서 꺼내 씁니다 (저장소에는 넣지 않음).
#   필요: ANDROID_HOME(build-tools, platforms 하나씩), APKTOOL, JDK, python3
set -uo pipefail
CCNC_VER=2.0.6
CCNC_SHA256=3d146ed1c44610bebb52bd9269086759eaee4da2617afc1fbe43400c68dc9edd
HERE=$(cd "$(dirname "$0")/.." && pwd)
SRC=$HERE/ccnc; W=$HERE/out/source; REPORT=$HERE/out/report.txt
APPS="settings climate media weather phone radio voicememo profile ev phev navi home"
rm -rf "$W"; mkdir -p "$W/apk" "$W/log"; : > "$REPORT"

curl -fsSL -o "$W/ccnc.zip" \
  "https://github.com/JacobPantuso/ccnc-gen5w/releases/download/v$CCNC_VER/ccnc.gen5w-$CCNC_VER-nemesis.zip" || exit 1
echo "$CCNC_SHA256  $W/ccnc.zip" | sha256sum -c - || exit 1
unzip -q "$W/ccnc.zip" -d "$W/usb" && unzip -q "$W/usb/packages/ccnc.gen5w.zip" -d "$W/pkg" || exit 1

keytool -genkeypair -keystore "$W/test.jks" -storepass android -keypass android -alias androiddebugkey \
  -keyalg RSA -keysize 2048 -validity 30 -dname "CN=source-build-test" >/dev/null 2>&1 || exit 1

fail=0
for a in $APPS; do
  off=$W/pkg/files/apks/$a.apk; app=$SRC/ccnc-$a; com=$SRC/ccnc-common
  # 공식 APK의 assets 전체를 공용 폴더에 놓고, 앱별 폴더는 비워 둡니다.
  rm -rf "$com/assets" "$com/assets-da" "$com/fonts" "$W/x"
  mkdir -p "$com/assets-da" "$com/fonts" "$app/assets" "$app/assets-local" "$app/src/assets" "$app/src/main/assets" "$W/x"
  unzip -q "$off" 'assets/*' -d "$W/x" && mv "$W/x/assets" "$com/assets"
  if unzip -Z1 "$off" 'res/raw/*' >/dev/null 2>&1; then
    unzip -q -o "$off" 'res/raw/*' -d "$W/x" && mkdir -p "$app/src/main/res/raw" && cp "$W/x/res/raw/"* "$app/src/main/res/raw/"
  fi
  if (cd "$app" && KEYSTORE="$W/test.jks" bash ./build.sh) > "$W/log/$a.log" 2>&1; then
    cp "$app/build/ccnc-$a.apk" "$W/apk/$a.apk"
    python3 "$HERE/tools/compare_apk.py" "$a" "$off" "$W/apk/$a.apk" "$W/cmp" "$HERE" | tee -a "$REPORT"
    [ "${PIPESTATUS[0]}" = 0 ] || fail=1
  else
    echo "[$a] 빌드 실패" | tee -a "$REPORT"; tail -40 "$W/log/$a.log"; fail=1
  fi
done
echo "빌드된 앱: $(ls "$W/apk" | wc -l)/12" | tee -a "$REPORT"
exit $fail
