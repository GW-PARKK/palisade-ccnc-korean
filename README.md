# ccNC for Gen5W — 한글판 (팰리세이드 LX2)

[JacobPantuso/ccnc-gen5w](https://github.com/JacobPantuso/ccnc-gen5w)(MIT)의 ccNC 앱
12개(홈·환경설정·공조·EV·PHEV·내비·미디어·라디오·전화·프로필·음성메모·날씨) UI 문자열을
**현대·기아 순정 용어로 한글화**한 빌드입니다.

! 아직까지는 기본버전에서 한글화만 한 버전이며 곧 펠리세이드 LX2 순정을 백업하여 세부설정까지 최대한 만들어볼 생각입니다 !

## 동작 방식
- GitHub Actions가 **공식 ccNC 릴리스를 내려받아** → `ko_strings.json` 사전으로 apktool 패치 →
  재서명 → NEMESIS USB 패키지로 다시 묶습니다. (원본 저장소 코드는 포함하지 않음)
- 서명키는 저장소 시크릿 `SIGN_KEY_PEM`·`SIGN_CERT_PEM`의 고정 키를 사용(없으면 빌드 중단).
- `.md` 문서만 바꾼 푸시는 빌드하지 않음.

## 빌드
저장소를 올리면 Actions가 자동 빌드 → **Releases / Artifacts 의 `ccnc-gen5w-KR-usb.zip`**.
- 공식 버전이 바뀌면 `translate.sh`의 `CCNC_VER` 수정 후 푸시.
- 번역 추가/수정은 `ko_strings.json` 만 편집.

## 설치 (차량: NEMESIS 필요)
1. `ccnc-gen5w-KR-usb.zip` 을 FAT32/exFAT USB 루트에 압축 해제
2. ⚠️ **정품 ccNC 또는 `kr-2` 이하 한글판은 NEMESIS 매니저에서 먼저 삭제 → 헤드유닛 재시작** (서명키가 달라 덮어쓰기 불가)
3. USB 꽂고 NEMESIS 설치 → 재시작 → Home → ccNC Home > Always

## 번역 범위
화면에 보이는 UI 문자열 위주(약 519개 매핑, 설치 시 수백 곳 치환). 고유명사(채널·곡명)·브랜드명·
내부 키·로직 비교용 짧은 토큰은 깨짐 방지로 영어 유지.

## 라이선스
원본 ccNC: MIT (© JacobPantuso). 본 저장소의 사전·스크립트도 MIT.
