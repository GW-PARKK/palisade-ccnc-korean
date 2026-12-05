#!/usr/bin/env python3
"""공식 APK와 소스로 빌드한 APK 비교: assets·res 내용, 매니페스트, 클래스·메서드·문자열, 한글 치환 수."""
import hashlib, os, re, shutil, subprocess, sys, zipfile
name, off, new, work, root = sys.argv[1:6]
jar = os.environ["APKTOOL"]

# 한글판에서 일부러 고친 클래스. 이것만 비교에서 빼고 나머지는 공식판과 같아야 합니다.
CHANGED = re.compile(r"""Ldev/ccnc/(
    settings/(MainActivity|api/(Ask|Page|Scontrol|Words)
        |sections/(Vehicle(Fix|Level|Section|SectionUsm)|Button(Section|SectionStock)|General(Section|Stock)|Display(Section|Cluster)
            |Bluetooth(Section|SectionDevices)|(DataNetwork|DeviceConnections|Sound|Theme|UserProfile|VoiceRecognition)Section|ThemeStorePage))
    |home/(AppRepo|BarProbe|CardView|ChromeViews|Curated|HardKeyReceiver|HomeActivity|MapNowPlaying|MediaNotificationBlocker|NowPlaying|PhoneInfo|QuickControl|SnowView|StockMenus|StoreCheckReceiver|Theme|ThemeProvider|ThemeStore|VolumeOsdService|WelcomePage)
    |common/(Art|Bg|CarMedia|ChristmasArt|Chrome|DevMenu|NinePatchArt|NowPlayingArt|Popup|QuickCar|Snow|StartupChooser|StartupScreen|Themes|Tint|WeatherFeed)
    |media/(MainActivity|StockSources|VehicleSource)
    |climate/ClimateView|navi/(CategoriesActivity|Hangul|Keyboard|MainActivity|Places|SearchActivity|StockNavi|StockPlaces)|phone/(Dialer|MainActivity|Pic)
        |profile/MainActivity|radio/(DemoBackend|Favorites|HkmcBackend|MainActivity|Radio|RadioView|Stations)
    |weather/(Feed|MainActivity|WeatherView)
    )(\$\w+)*;""", re.X)

def files(p, pre):
    z = zipfile.ZipFile(p)
    return {n: hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist() if n.startswith(pre) and not n.endswith("/")}

def decode(p, d):
    shutil.rmtree(d, ignore_errors=True)
    subprocess.run(["java", "-jar", jar, "d", "-f", "-o", d, p], check=True, capture_output=True)

def scan(d):
    cls, meth, strs, body = set(), set(), set(), {}
    for b, _, fs in os.walk(d):
        if "smali" not in b: continue
        for f in fs:
            if not f.endswith(".smali"): continue
            t = open(os.path.join(b, f), encoding="utf-8").read()
            c = re.search(r"^\.class .*?(L\S+;)$", t, re.M).group(1)
            if CHANGED.fullmatch(c): changed.add(c); continue
            strs |= set(re.findall(r'const-string(?:/jumbo)? \S+, (".*")$', t, re.M))
            if "Synthetic" in c or re.search(r"/R(\$\w+)?;$", c): continue   # 컴파일러 버전에 따라 달라지는 것
            cls.add(c)
            meth |= {c + m for m in re.findall(r"^\.method .*?(\S+\(.*)$", t, re.M) if "$r8$" not in m and "lambda$" not in m and "access$" not in m}
            body[c] = re.sub(r"^\s*\.(line|source|local|end local|restart local|param|prologue).*\n", "", t, flags=re.M)
    return cls, meth, strs, body

bad = 0
changed = set()
def row(label, a, b):
    global bad
    lost, extra = sorted(a - b), sorted(b - a)
    if lost or extra: bad = 1
    print(f"  {label}: 공식 {len(a)} / 빌드 {len(b)} / 빠짐 {len(lost)} / 추가 {len(extra)}")
    for x in lost[:5]: print("    - " + str(x)[:160])
    for x in extra[:5]: print("    + " + str(x)[:160])

print(f"[{name}] 빌드 성공")
row("assets", set(files(off, "assets/").items()), set(files(new, "assets/").items()))
row("res/raw", set(files(off, "res/raw/").items()), set(files(new, "res/raw/").items()))
o, n = os.path.join(work, "o"), os.path.join(work, "n")
decode(off, o); decode(new, n)
man = [set(l.strip() for l in open(os.path.join(d, "AndroidManifest.xml"), encoding="utf-8")
           if not l.startswith("<?xml") and "<manifest" not in l) for d in (o, n)]
man[1] = {l for l in man[1] if "com.hkmc.intent.action.SETUP_SHORTCUT" not in l}   # 한글판: SETUP 버튼을 받는 줄
man[0] = {l for l in man[0] if not re.search(r"\.StoreCheckReceiver|CONNECTIVITY_CHANGE", l) and not (name == "home" and "ACCESS_NETWORK_STATE" in l)}   # 한글판: 테마 스토어 자동 확인을 없앰
row("매니페스트 줄", *man)
A, B = scan(o), scan(n)
row("클래스", A[0], B[0]); row("메서드", A[1], B[1]); row("문자열", A[2], B[2])
same = sum(1 for c in A[3] if B[3].get(c) == A[3][c])
if changed: print(f"  일부러 고쳐서 비교에서 뺀 클래스: {len(changed)}개")
print(f"  코드까지 같은 클래스(참고): {same}/{len(A[3])}")
# 같은 문자열이 코드에 나오는 횟수가 다르면 어느 메서드인지 보여 줍니다.
def places(d):
    out = {}
    for b, _, fs in os.walk(d):
        for f in fs:
            if "smali" not in b or not f.endswith(".smali"): continue
            m = ""
            for l in open(os.path.join(b, f), encoding="utf-8"):
                if l.startswith(".method"): m = l.split()[-1]
                k = re.search(r'const-string(?:/jumbo)? \S+, (".*")$', l.rstrip("\n"))
                if k: out.setdefault(k.group(1), []).append(f[:-6] + "." + m)
    return out
P, Q = places(o), places(n)
ko = {'"' + k + '"' for k in __import__("json").load(open(os.path.join(root, "ko_strings.json"), encoding="utf-8"))}
for k in sorted(ko & set(P) & set(Q)):
    if len(P[k]) != len(Q[k]):
        print(f"  횟수 다름 {k}: 공식 {len(P[k])} {sorted(P[k])} / 빌드 {len(Q[k])} {sorted(Q[k])}")
r = []
for d in (o, n):
    out = subprocess.run([sys.executable, os.path.join(root, "patch_strings.py"), d, os.path.join(root, "ko_strings.json")],
                         capture_output=True, text=True).stdout
    m = re.search(r"replaced (\d+) occurrences", out); r.append(int(m.group(1)) if m else -1)
print(f"  한글 치환: 공식 {r[0]}곳 / 빌드 {r[1]}곳")
# 컴파일러가 같은 문자열을 합치면 횟수만 달라질 수 있어 횟수는 참고로만 봅니다 (문자열 종류는 위에서 비교).
if min(r) < 0: bad = 1
print("  결과: " + ("차이 있음" if bad else "일치"))
sys.exit(bad)
