# ccNC for Gen5W — 한글판 (팰리세이드 LX2)

[JacobPantuso/ccnc-gen5w](https://github.com/JacobPantuso/ccnc-gen5w)(MIT)의 ccNC 앱
12개(홈·환경설정·공조·EV·PHEV·내비·미디어·라디오·전화·프로필·음성메모·날씨) UI 문자열을
**현대·기아 순정 용어로 한글화**한 빌드입니다.

! 아직까지는 기본버전에서 한글화만 한 버전이며 곧 펠리세이드 LX2 순정을 백업하여 세부설정까지 최대한 만들어볼 생각입니다 !

## 내려받기
**[최신 릴리스](../../releases/latest)의 `ccnc-gen5w-KR-src-usb.zip`** 을 받으세요.
⛔ `kr-1`~`kr-3` 릴리스는 버전 표기 문제로 NEMESIS가 설치를 거부하므로 쓰지 마세요.

## 동작 방식
- `ccnc/`에 있는 **공식 ccNC v2.0.6 소스**로 앱 12개를 빌드 → `ko_strings.json` 사전으로 한글 적용 →
  고정 키로 서명 → NEMESIS USB 패키지로 묶습니다.
- 공식 소스에 없는 폰트·그림과 시스템 패치 도구는 빌드할 때 공식 릴리스에서 꺼내 씁니다(저장소에는 없음).
- 서명키는 저장소 시크릿 `SIGN_KEY_PEM`·`SIGN_CERT_PEM`의 고정 키를 사용(없으면 빌드 중단).
- 버전은 `2.0.6.<번호>`입니다. NEMESIS는 숫자와 점으로 된 버전만 받습니다.

## 빌드
`main`에 푸시하면 Actions가 빌드·검사 후 릴리스를 만듭니다(`.md`만 바꾼 푸시는 제외).
- 번역 추가·수정: `ko_strings.json`
- 메뉴·기능 추가: `ccnc/`의 앱 소스
- 검사: `tools/compare_apk.py`(공식 APK와 비교), `tools/verify_package.py`(설치 파일 검사).
  앱 소스를 고치면 비교 단계에서 차이가 나므로 그때 비교 기준도 함께 고쳐야 합니다.

## 설치 (차량: NEMESIS 1.17.1 이상)
1. ⚠️ **정품 ccNC는 NEMESIS 매니저에서 먼저 삭제 → 헤드유닛 재시작** (서명키가 달라 덮어쓰기 불가)
2. `ccnc-gen5w-KR-src-usb.zip` 을 FAT32/exFAT USB 루트에 압축 해제
3. USB 꽂고 NEMESIS 설치 → 재시작 → Home → ccNC Home > Always

## 번역 범위
화면에 보이는 UI 문자열 위주(약 519개 매핑, 설치 시 수백 곳 치환). 고유명사(채널·곡명)·브랜드명·
내부 키·로직 비교용 짧은 토큰은 깨짐 방지로 영어 유지.

## 라이선스
원본 ccNC: MIT (© JacobPantuso). 본 저장소의 사전·스크립트도 MIT.
