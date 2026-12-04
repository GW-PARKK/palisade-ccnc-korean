#!/usr/bin/env python3
"""만든 USB 설치 파일 검사: NEMESIS 규칙, 공식 패키지와의 구성 차이, APK 서명·targetSdk·한글.
사용: verify_package.py <한글판 usb.zip> <공식 usb.zip> <cert.pem>   (ANDROID_BUILD_TOOLS 필요)"""
import io, os, re, subprocess, sys, tempfile, zipfile
new, off, cert = sys.argv[1:4]
bt = os.environ["ANDROID_BUILD_TOOLS"]
errs = []
def check(ok, msg):
    print(("  정상  " if ok else "  오류  ") + msg)
    if not ok: errs.append(msg)
def run(*a): return subprocess.run(a, capture_output=True, text=True)

ID = "pkw.ccnc.gen5w"   # 한글판 패키지 id(공식은 ccnc.gen5w)
U, O = zipfile.ZipFile(new), zipfile.ZipFile(off)
check(U.testzip() is None, "압축 손상 없음")
check({n for n in U.namelist() if not n.endswith("/")} == {"NEMESIS.data", f"packages/{ID}.zip"}, "USB 루트 구성")
def named(t):   # 한글판은 이름 끝에 By PKW가 붙고, id가 다르고, 공식 id와 함께 깔리지 않는다
    for a, b in ((r"^(name=.*)$", r"\1 By PKW"), (r"^id=ccnc\.gen5w$", "id=" + ID), (r"^(depends=.*)$", r"\1,!ccnc.gen5w"), (r"^path=packages/.*$", f"path=packages/{ID}.zip")):
        t = re.sub(a, b, t, flags=re.M)
    return t
check(U.read("NEMESIS.data").decode() == named(O.read("NEMESIS.data").decode()), "USB 목록 파일은 이름과 파일 이름만 다름")
P, Q = (zipfile.ZipFile(io.BytesIO(z.read(f"packages/{i}.zip"))) for z, i in ((U, ID), (O, "ccnc.gen5w")))
check(P.testzip() is None, "패키지 압축 손상 없음")
fn = lambda z: {n.removeprefix("./") : n for n in z.namelist() if not n.endswith("/")}
a, b = fn(P), fn(Q)
check(set(a) == set(b), f"패키지 파일 목록이 공식과 같음 ({len(a)}개)")
diff = sorted(n for n in set(a) & set(b) if P.read(a[n]) != Q.read(b[n]))
check(P.read(a["scripts/common.sh"]).decode() == re.sub(r"^ID=ccnc\.gen5w$", "ID=" + ID, Q.read(b["scripts/common.sh"]).decode(), flags=re.M), "공용 스크립트는 id만 다름")
check(all(n in ("NEMESIS.data", "scripts/common.sh") or re.fullmatch(r"files/apks/\w+\.apk", n) for n in diff), f"앱과 버전 표기 외에는 공식과 같음 (다른 파일 {len(diff)}개)")
d, e = P.read(a["NEMESIS.data"]).decode(), Q.read(b["NEMESIS.data"]).decode()
ver = re.search(r"^package-version=(.*)$", d, re.M).group(1)
check(re.fullmatch(r"\d+(\.\d+)*", ver) is not None, f"버전이 숫자와 점으로만 됨: {ver}")
strip = lambda t: re.sub(r"^package-version=.*$", "", t, flags=re.M)
check(strip(d) == strip(named(e)) and "\nname=ccNC for Gen5W By PKW\n" in d and f"\nid={ID}\n" in d and d.count(",!ccnc.gen5w") == 1, "NEMESIS.data는 버전, 이름, id, 함께 못 까는 표시만 다름")

want = run("openssl", "x509", "-in", cert, "-noout", "-fingerprint", "-sha256").stdout.split("=")[1].strip().replace(":", "").lower()
apks = sorted(n for n in a if n.endswith(".apk"))
check(len(apks) == 12, "앱 12개")
with tempfile.TemporaryDirectory() as t:
    for n in apks:
        f = os.path.join(t, os.path.basename(n)); open(f, "wb").write(P.read(a[n]))
        v = run(bt + "/apksigner", "verify", "--min-sdk-version", "19", "--max-sdk-version", "19", "--print-certs", f)
        got = re.findall(r"certificate SHA-256 digest: (\w+)", v.stdout)
        z = run(bt + "/zipalign", "-c", "4", f)
        g = run(bt + "/aapt", "dump", "badging", f).stdout
        dex = zipfile.ZipFile(f).read("classes.dex").decode("utf-8", "replace")
        ko = len(re.findall("[가-힣]+", dex))
        check(v.returncode == 0 and got == [want] and z.returncode == 0 and "targetSdkVersion:'19'" in g
              and "application-debuggable" not in g and ko > 0, f"{os.path.basename(n)}: 서명·정렬·targetSdk 19·한글({ko})")
print("결과: " + (f"오류 {len(errs)}개" if errs else "모두 통과"))
sys.exit(bool(errs))
