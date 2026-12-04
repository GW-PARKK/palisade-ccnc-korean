#!/bin/sh
# 공식 ccNC(JacobPantuso)를 받아 ko_strings.json 으로 12개 앱을 한글화하고,
# 재서명 후 NEMESIS USB 패키지로 다시 묶습니다.
#   필요: apktool.jar, ANDROID_BUILD_TOOLS(apksigner,zipalign), SIGN_KEY(RSA PEM), SIGN_CERT(cert PEM)
#   선택: SRC_APKS=소스로 빌드한 APK 폴더 (공식 APK 대신 사용), KR_REV=한글판 번호(숫자), OUT_NAME=결과 파일 이름
# 결과: out/ccnc-gen5w-KR-usb.zip
set -e
HERE=$(cd "$(dirname "$0")" && pwd)
CCNC_VER=${CCNC_VER:-2.0.6}
KR_REV=${KR_REV:?한글판 번호(숫자)가 필요합니다}
OUT_NAME=${OUT_NAME:-ccnc-gen5w-KR-usb.zip}
# NEMESIS는 숫자와 점으로 된 버전만 받습니다 ("2.0.6-kr" 같은 이름은 설치가 거부됨).
PKG_VER=$CCNC_VER.$KR_REV
case $PKG_VER in *[!0-9.]*) echo "버전은 숫자와 점만 가능: $PKG_VER"; exit 1;; esac
APKTOOL=${APKTOOL:-$HERE/.tools/apktool.jar}
BT=$ANDROID_BUILD_TOOLS
SIGN_KEY=${SIGN_KEY:?}; SIGN_CERT=${SIGN_CERT:?}
OUT=$HERE/out; W=$OUT/w
rm -rf "$W"; mkdir -p "$W" "$OUT"

echo "== 공식 ccNC $CCNC_VER 내려받기"
curl -fsSL -o "$W/ccnc.zip" \
  "https://github.com/JacobPantuso/ccnc-gen5w/releases/download/v$CCNC_VER/ccnc.gen5w-$CCNC_VER-nemesis.zip"
mkdir -p "$W/src"; unzip -q "$W/ccnc.zip" -d "$W/src"
mkdir -p "$W/pkg"; unzip -q "$W/src/packages/ccnc.gen5w.zip" -d "$W/pkg"

if [ -n "${SRC_APKS:-}" ]; then
  echo "== 소스로 빌드한 APK 사용"
  for apk in "$W/pkg/files/apks/"*.apk; do cp "$SRC_APKS/$(basename "$apk")" "$apk"; done
fi

openssl pkcs8 -topk8 -nocrypt -inform PEM -outform DER -in "$SIGN_KEY" -out "$W/key.pk8"

echo "== 12개 앱 한글 패치 + 재서명"
for apk in "$W/pkg/files/apks/"*.apk; do
  name=$(basename "$apk" .apk)
  java -jar "$APKTOOL" d -f -o "$W/dec/$name" "$apk" >/dev/null 2>&1
  python3 "$HERE/patch_strings.py" "$W/dec/$name" "$HERE/ko_strings.json" | sed "s/^/  $name: /"
  java -jar "$APKTOOL" b -f "$W/dec/$name" -o "$W/u.apk" >/dev/null 2>&1
  "$BT/zipalign" -f 4 "$W/u.apk" "$W/a.apk"
  "$BT/apksigner" sign --min-sdk-version 19 --v1-signing-enabled true --v2-signing-enabled false \
    --v3-signing-enabled false --key "$W/key.pk8" --cert "$SIGN_CERT" --out "$apk" "$W/a.apk"
done
rm -f "$W/key.pk8"

echo "== 버전 올리고 이름 붙여 재패키징"
# 공식 ccNC(id=ccnc.gen5w)와 섞이지 않도록 id를 따로 쓰고, 이름 끝에 "By PKW"를 붙인다. 앱과 고치는 파일이 같아서
# 함께 깔 수 없으므로 depends에 !ccnc.gen5w를 넣는다(옛 id가 남아 있으면 NEMESIS가 설치를 막는다).
# sed -i.bak은 GNU와 맥 모두에서 된다.
ID=pkw.ccnc.gen5w
sed -i.bak -e "s/^package-version=.*/package-version=$PKG_VER/" -e "s/^name=.*/& By PKW/" \
  -e "s/^id=.*/id=$ID/" -e "s/^depends=.*/&,!ccnc.gen5w/" "$W/pkg/NEMESIS.data"; rm -f "$W/pkg/NEMESIS.data.bak"
sed -i.bak "s/^ID=.*/ID=$ID/" "$W/pkg/scripts/common.sh"; rm -f "$W/pkg/scripts/common.sh.bak"
mkdir -p "$W/usb/packages"
(cd "$W/pkg" && zip -q -r -X "$W/usb/packages/$ID.zip" .)
sed -e "s/^name=.*/& By PKW/" -e "s|^path=.*|path=packages/$ID.zip|" "$W/src/NEMESIS.data" > "$W/usb/NEMESIS.data"
rm -f "$OUT/$OUT_NAME"
(cd "$W/usb" && zip -q -r -X "$OUT/$OUT_NAME" NEMESIS.data packages)
ls -l "$OUT/$OUT_NAME"
echo "완료: out/$OUT_NAME ($PKG_VER)"
