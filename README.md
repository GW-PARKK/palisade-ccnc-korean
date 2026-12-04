<div align="center">

# ccNC for Gen5W 한글판

**더 뉴 팰리세이드(LX2PE) 한국형 순정에 맞춘 ccNC**

[![최신 버전](https://img.shields.io/github/v/release/GW-PARKK/palisade-ccnc-korean?label=%EC%B5%9C%EC%8B%A0%20%EB%B2%84%EC%A0%84)](../../releases/latest)
![헤드유닛](https://img.shields.io/badge/head%20unit-Gen5W-1f6feb)
![Android](https://img.shields.io/badge/Android-4.4-3ddc84)
![NEMESIS](https://img.shields.io/badge/NEMESIS-1.17.1%2B-8957e5)
![라이선스](https://img.shields.io/badge/license-MIT-lightgrey)

![눈 내리는 크리스마스 겨울밤 테마](docs/video/christmas-snow.webp)

[▶ 선명한 영상으로 보기](docs/video/christmas-snow.mp4)

[내려받기](../../releases/latest) · [화면](#화면-미리보기) · [기능](#앱별-기능) · [설치](#설치) · [삭제](#삭제와-복구) · [문제 해결](#문제-해결) · [빌드](#직접-빌드하기)

</div>

---

## 소개

[JacobPantuso/ccnc-gen5w](https://github.com/JacobPantuso/ccnc-gen5w) 공식 **v2.0.6** 소스로 만든 한글판입니다.
앱 12개(홈, 환경설정, 공조, 미디어, 라디오, 전화, 내비게이션, 날씨, 프로필, 음성 메모, EV, PHEV)의 글자를 현대 순정 용어로 바꾸고,
한국형 순정에만 있는 메뉴를 더했습니다.

- **순정 앱은 지우지 않습니다.** ccNC는 순정 앱과 나란히 설치됩니다.
- **`/system`을 고쳐 쓰지 않습니다.** NEMESIS LivePatch가 시동할 때 바뀐 파일을 덧씌우며, 삭제하고 재시작하면 순정으로 돌아갑니다.
- **차에 있는 메뉴만 나옵니다.** 추가한 순정 메뉴는 순정 화면과 같은 조건을 확인하고 표시합니다.

> [!IMPORTANT]
> 주요 기능은 실차에서 확인했지만 **아직 확인하지 못한 항목도 있습니다.** 아래 [확인 상태](#확인-상태)를 먼저 읽어 주세요.
> 기준 차량은 더 뉴 팰리세이드(LX2PE), 펌웨어 `LX2PE.KOR.S5W_M.V039.001.260902`입니다. 다른 차에서는 메뉴 구성이 다를 수 있습니다.

## 화면 미리보기

에뮬레이터에서 찍은 화면입니다. 날씨, 방송국, 재생 중인 곡, 연락처, 집·회사 주소는 예시이며, 홈 메뉴는 확인용으로 모두 켜 둔 상태입니다.

### 기본 테마: ccNC 네뷸라

<table>
<tr>
<td width="50%"><img src="docs/screenshots/nebula-home.jpg" alt="네뷸라 홈"><br>홈</td>
<td width="50%"><img src="docs/screenshots/nebula-menu2.jpg" alt="네뷸라 홈 메뉴"><br>홈 메뉴</td>
</tr>
<tr>
<td><img src="docs/screenshots/nebula-settings.jpg" alt="환경설정"><br>환경설정</td>
<td><img src="docs/screenshots/nebula-vehicle.jpg" alt="차량 설정"><br>차량 설정</td>
</tr>
<tr>
<td><img src="docs/screenshots/nebula-media.jpg" alt="미디어"><br>미디어</td>
<td><img src="docs/screenshots/nebula-radio.jpg" alt="라디오"><br>라디오</td>
</tr>
<tr>
<td><img src="docs/screenshots/nebula-weather.jpg" alt="날씨"><br>날씨</td>
<td><img src="docs/screenshots/nebula-climate.jpg" alt="공조"><br>공조</td>
</tr>
<tr>
<td><img src="docs/screenshots/nebula-navi.jpg" alt="내비게이션"><br>내비게이션</td>
<td><img src="docs/screenshots/nebula-search.jpg" alt="내비게이션 한글 검색"><br>내비게이션 한글 검색</td>
</tr>
</table>

### 크리스마스 겨울밤

배경과 카드 그림 20장(트리, 눈사람, 스노볼, 달과 썰매, 선물, 오두막, 등불, 방울, 벽난로, 생강 쿠키, 지팡이 사탕, 종, 순록, 산타, 오로라, 코코아, 리스, 눈 결정, 펭귄, 장난감 기차)을 모두 코드로 직접 그린 내장 테마입니다.

홈과 모든 ccNC 화면에 **눈이 내리고**, 별과 마을 불빛이 반짝입니다. 화면을 넘길 때는 두 화면이 겹치며 바뀝니다. 환경설정 > 화면구성 > 움직이는 배경에서 끌 수 있습니다. ([영상](docs/video/christmas-snow.mp4))

<table>
<tr>
<td width="50%"><img src="docs/screenshots/christmas-home.jpg" alt="크리스마스 홈"><br>홈</td>
<td width="50%"><img src="docs/screenshots/christmas-menu2.jpg" alt="크리스마스 홈 메뉴"><br>홈 메뉴</td>
</tr>
<tr>
<td><img src="docs/screenshots/christmas-settings.jpg" alt="크리스마스 환경설정"><br>환경설정</td>
<td><img src="docs/screenshots/christmas-media.jpg" alt="크리스마스 미디어"><br>미디어</td>
</tr>
<tr>
<td><img src="docs/screenshots/christmas-radio.jpg" alt="크리스마스 라디오"><br>라디오</td>
<td><img src="docs/screenshots/christmas-weather.jpg" alt="크리스마스 날씨"><br>날씨</td>
</tr>
<tr>
<td><img src="docs/screenshots/christmas-menu3.jpg" alt="크리스마스 순정 메뉴"><br>홈에 더한 순정 메뉴</td>
<td><img src="docs/screenshots/christmas-select.jpg" alt="테마 고르기"><br>테마 고르기</td>
</tr>
</table>

<details>
<summary><b>화면 더 보기</b></summary>

<table>
<tr>
<td width="50%"><img src="docs/screenshots/nebula-menu1.jpg" alt="홈 메뉴 첫 쪽"><br>홈 메뉴 첫 쪽</td>
<td width="50%"><img src="docs/screenshots/nebula-menu3.jpg" alt="홈에 더한 순정 메뉴"><br>홈에 더한 순정 메뉴</td>
</tr>
<tr>
<td><img src="docs/screenshots/nebula-scc.jpg" alt="스마트 크루즈 컨트롤"><br>스마트 크루즈 컨트롤</td>
<td><img src="docs/screenshots/nebula-stations.jpg" alt="라디오 방송 목록"><br>라디오 방송 목록</td>
</tr>
<tr>
<td><img src="docs/screenshots/nebula-phone.jpg" alt="전화"><br>전화</td>
<td><img src="docs/screenshots/nebula-quick.jpg" alt="퀵 컨트롤"><br>퀵 컨트롤(홈에서 위쪽을 쓸어내림)</td>
</tr>
<tr>
<td colspan="2"><img src="docs/screenshots/christmas-cards.jpg" alt="크리스마스 카드 그림 20장"><br>크리스마스: 카드 그림 20장</td>
</tr>
</table>

</details>

## 앱별 기능

공식판의 기능에 한글판에서 더하거나 고친 내용입니다. 공식판의 기능은 [공식 기능 문서(영어)](ccnc/docs/FEATURES.md)에 있습니다.

| 앱 | 한글판에서 달라진 점 |
|---|---|
| **홈** | 검색/경로, 발레 모드, 인카페이먼트, 후석 대화, 후석 취침 모드, 후석 공조, 알림, 빌트인 캠, 카투홈, 매뉴얼 카드. 누르면 순정 화면이 열립니다. |
| **환경설정** | 차량, 사운드, 화면구성, 디스플레이, 버튼, 기기 연결, 일반 등을 한국형 순정 메뉴에 맞췄습니다. |
| **미디어** | 라디오, DMB, 블루투스 오디오, USB 음악, USB 비디오, 지니 뮤직, 멜론, 자연의 소리, Apple CarPlay, Android Auto |
| **라디오** | 한국 주파수 간격(FM 0.1MHz, AM 9kHz), 방송 목록 탭, 방송국 이름, 순정 즐겨찾기 읽기 |
| **날씨** | 오늘/내일/모레 표기, 대기질 4단계. 자료는 차의 블루링크가 받은 것을 씁니다. |
| **내비게이션** | 순정 내비에 등록한 집, 회사, 즐겨찾기를 불러와 누르면 바로 안내합니다. 검색은 한글 자판(두벌식)을 씁니다. 전기차가 아니면 충전소 대신 주유소가 나옵니다. |
| **전화** | 블루투스로 받은 순정 연락처와 통화 기록을 보여 줍니다. |
| **공조, 프로필, 음성 메모** | 한글 표시, 고른 테마에 맞춘 색 |
| **EV, PHEV** | 한글 표시. 팰리세이드처럼 해당하지 않는 차에서는 홈에서 숨깁니다. |

### 차량 설정

실제 차의 메뉴를 순정 자료와 맞춰 보고 빠진 항목을 되살렸습니다.

| 분류 | 주요 항목 |
|---|---|
| 운전자 보조 | 스마트 크루즈 컨트롤(운전 스타일 연동, 차간 거리, 가속 강도, 반응 속도, 초기화), 주행 편의, 속도 제한, 경고 방식, 주행 안전, 주차 안전 |
| 액티브 사운드 디자인 | 주행 소음 저감 |
| HUD, 클러스터 | 표시 정보, 클러스터 테마 선택, 평균연비 표시, 웰컴 사운드 |
| 공조, 시트 | 외부 공기 차단, 자동 환기, 공조 편의, 열선/통풍 편의, 승하차 편의, 에르고 모션 시트 |
| 라이트, 도어 | 실내 무드 조명, 원터치 방향지시등, 웰컴 미러/라이트, 자동 잠금, 파워/스마트 테일게이트 |
| 디지털 키, 편의 | 디지털 키(순정 화면 연결), 후석 승객 알림, 무선 충전, 뒷유리 와이퍼 |

**아직 안 되는 것**
- 속도 오프셋, 경고 음량, 클러스터 음성 안내 음량, HUD 높이·회전·밝기, 주차 카메라 설정: 순정 앱이 값을 알려 주지 않습니다.
- 주차 안전의 일부 항목과 전방 차량 출발 알림: 실차 시험 전까지 켜짐/꺼짐만 보여 줍니다.
- 스마트 자세 제어: 시트가 움직일 수 있어 조작을 막았습니다.

이 항목들은 순정 설정 화면에서 바꾸면 됩니다.

### 테마

| 하고 싶은 일 | 방법 |
|---|---|
| 테마 바꾸기 | 환경설정 > 화면구성 > ccNC 테마 |
| 크리스마스 테마 | 환경설정 > 화면구성 > ccNC 테마 > **크리스마스 겨울밤** |
| 다른 테마 설치 | 환경설정 > 화면구성 > 테마 스토어 (인터넷 연결 필요) |
| 움직이는 배경 켜고 끄기 | 환경설정 > 화면구성 > **움직이는 배경** (크리스마스 테마) |
| 환경설정 바로 열기 | 차의 **SETUP** 버튼. 세 번 누르면 NEMESIS가 열립니다 |
| 강조 색 바꾸기 | 환경설정 > 화면구성 > 강조 색상 |

- 테마를 바꾸면 카드, 선택 표시, 글자색이 함께 바뀝니다.
- 테마 스토어의 테마는 [ccnc-themes](https://github.com/JacobPantuso/ccnc-themes)에서 받습니다.
- `v2.0.6.105`에서는 테마 스토어의 설치가 되지 않습니다. `v2.0.6.106` 이상을 쓰세요.

## 설치

### 준비물

| | |
|---|---|
| 헤드유닛 | 현대·기아 **Gen5W** (화면 1920x720) |
| NEMESIS | **1.17.1 이상** |
| 빈 공간 | `/data`에 약 100MB |
| USB | FAT32 또는 exFAT |
| 차량 | 설치가 끝날 때까지 **정차 상태**, 전원 유지 |

### 순서

1. **공식 ccNC나 `v2.0.6.110` 이하 한글판이 깔려 있으면 먼저 삭제합니다.** NEMESIS 매니저에서 삭제한 뒤 헤드유닛을 재시작하세요.
   `v2.0.6.118`부터 패키지 ID가 `pkw.ccnc.gen5w`로 바뀌어, 옛 ID(`ccnc.gen5w`)가 남아 있으면 NEMESIS가 설치를 막습니다.
   삭제하면 홈 배치와 테마는 처음으로 돌아갑니다. `v2.0.6.118` 이상이 깔려 있으면 이 단계는 건너뜁니다.
2. [최신 릴리스](../../releases/latest)에서 **`ccnc-gen5w-KR-src-usb.zip`** 을 받습니다.
3. USB의 **맨 위 폴더**에 압축을 풉니다. 아래처럼 보여야 합니다.
   ```
   USB
   ├── NEMESIS.data
   └── packages
       └── pkw.ccnc.gen5w.zip   ← 이 파일은 풀지 마세요
   ```
4. 정차한 뒤 USB를 꽂고 NEMESIS에서 **ccNC for Gen5W By PKW**를 설치합니다.
5. 설치가 끝나면 헤드유닛을 재시작하고 USB를 뽑습니다.
6. **홈 버튼**을 누르고 **ccNC Home > 항상**을 고릅니다.

### 업데이트

`v2.0.6.118` 이상에서는 새 버전을 같은 방법으로 설치하면 됩니다. 홈 배치, 테마, 설정은 유지됩니다.

## 삭제와 복구

| 상황 | 방법 |
|---|---|
| 삭제하고 순정으로 | NEMESIS 매니저에서 ccNC 삭제 → **바로 헤드유닛 재시작** |
| 헤드유닛이 켜지지 않음 | 차 전원을 껐다 켜기를 몇 번 반복하면 NEMESIS가 순정 상태로 시작합니다. 그다음 ccNC를 삭제하세요. |
| 그래도 안 됨 | 이름이 `NEMESIS.emergency`인 빈 파일을 넣은 USB를 꽂고 재시작 |

자세한 내용은 [공식 안전 문서(영어)](ccnc/docs/SAFETY.md)에 있습니다.

## 문제 해결

| 증상 | 해결 |
|---|---|
| 설치가 거부됨 | NEMESIS가 1.17.1 이상인지, 공식 ccNC나 ccNC 1.x가 남아 있지 않은지 확인 |
| 순정 홈이 계속 나옴 | 홈 버튼을 누르고 **ccNC Home > 항상** 선택 |
| 공조 버튼이 순정 화면을 엶 | 설치 뒤 헤드유닛 재시작 |
| 날씨에 "날씨 정보를 기다리고 있습니다." | 블루링크가 연결되고 차가 날씨를 받으면 표시됩니다. |
| 내비게이션의 집, 회사가 "설정 안 됨" | 순정 내비에 집, 회사가 등록돼 있는지 확인. 시동 직후라면 순정 내비가 다 켜진 뒤 다시 열기 |
| 테마 스토어가 비어 있음 | 헤드유닛의 인터넷 연결 확인 |
| 순정에 있는 메뉴가 안 보임 | 장착 사양에 따라 숨겨질 수 있습니다. 순정에 있는데 안 나오면 이슈로 알려 주세요. |

이슈에는 **차종, 연식, 펌웨어 버전, 한글판 버전**을 적어 주세요. 차대번호나 전화번호가 보이는 사진은 가려 주세요.

## 확인 상태

| 항목 | 상태 |
|---|---|
| 앱 12개 빌드, 공식판과 비교, 설치 파일 검사 | 빌드할 때마다 자동 확인 |
| 화면과 메뉴 동작 | 에뮬레이터에서 확인 |
| 설치, 운전 스타일 연동, 공조, 날씨, 후방 카메라 | 실차(LX2PE)에서 확인 |
| 라디오·미디어 소리와 채널, 오른쪽 아래 음악 정보 | 실차에서 확인 |
| 내비게이션의 집·회사 불러오기, 한글 검색, 전화 | 실차에서 확인 |
| 움직이는 배경, 화면 겹쳐 넘기기, SETUP 버튼, 블루투스 표시 | 실차에서 확인 |
| 그 밖의 차량 설정 항목 | **실차 확인 전** |
| 지니·멜론 재생 정보, 라디오 방송 목록과 순정 즐겨찾기 | **실차 확인 전** |
| 내비게이션의 '지도' 타일, 테마 스토어의 인터넷 연결 | **실차 확인 전** |

## 직접 빌드하기

`main`에 푸시하면 GitHub Actions가 빌드하고 검사한 뒤 릴리스를 만듭니다. 문서와 사진만 바꾼 푸시는 제외됩니다.

```
공식 소스(ccnc/) → 앱 12개 빌드 → 공식 APK와 비교 → 한글 적용 → 서명 → USB 패키지 → 검사 → 릴리스
```

| 파일 | 하는 일 |
|---|---|
| `ko_strings.json` | 한글 사전(723개) |
| `patch_strings.py` | 사전을 앱에 적용 |
| `ccnc/` | 앱 소스. 메뉴와 기능은 여기서 고칩니다. |
| `tools/build-source.sh` | 앱 12개 빌드와 비교 |
| `tools/compare_apk.py` | 공식 APK와 비교. 일부러 고친 클래스는 `CHANGED` 목록에 적습니다. |
| `translate.sh` | 한글 적용, 서명, 패키지 만들기 |
| `tools/verify_package.py` | 설치 파일 검사 |

- 직접 포크해서 빌드하려면 저장소 시크릿 `SIGN_KEY_PEM`과 `SIGN_CERT_PEM`에 자신의 서명키를 넣어야 합니다.
- 폰트와 그림은 저장소에 없으며 빌드할 때 공식 릴리스에서 가져옵니다.
- 설치 목록에 보이는 이름은 `translate.sh`가 끝에 `By PKW`를 붙여 만듭니다. 패키지 ID(`pkw.ccnc.gen5w`)도 여기서 정합니다.
- 버전은 `2.0.6.<번호>`입니다. NEMESIS는 숫자와 점으로 된 버전만 받습니다.
- 사전은 앱 안의 모든 문자열에 적용됩니다. 화면 글자가 아닌 값(통신 항목 이름 등)과 같은 단어는 넣지 마세요.

## 주의

- 헤드유닛을 개조하는 취미 프로젝트입니다. **사용에 따른 책임은 사용자에게 있습니다.**
- 보증에 영향을 줄 수 있고, 헤드유닛 업데이트를 하면 NEMESIS와 ccNC가 지워질 수 있습니다.
- 설치와 조작은 정차 상태에서 하세요.
- 현대자동차, 기아와 관계없는 프로젝트입니다.

## 라이선스와 감사

- 원본 ccNC: [JacobPantuso/ccnc-gen5w](https://github.com/JacobPantuso/ccnc-gen5w), [MIT](ccnc/LICENSE)
- 이 저장소의 사전, 스크립트, 추가 코드: MIT
- ccNC, 현대, 기아의 이름과 그림, 폰트, 로고의 권리는 각 소유자에게 있습니다.
