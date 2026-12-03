import re,sys,os,json,glob
# usage: patch_strings.py <decoded_app_dir> <map.json>
app=sys.argv[1]; mp=json.load(open(sys.argv[2],encoding='utf-8'))
def plain(s):  # smali escapes (\' \" \\ \n \t \uXXXX) to the real characters, so "can\'t" matches "can't"
    return re.sub(r'\\(u[0-9a-fA-F]{4}|.)',lambda m:chr(int(m[1][1:],16)) if len(m[1])==5 else {'n':'\n','t':'\t','r':'\r'}.get(m[1],m[1]),s)
def esc(ko):  # encode non-ascii as \uXXXX for smali safety; keep ascii
    out=[]
    for ch in ko:
        o=ord(ch)
        if ch in '"\\\'': out.append('\\'+ch)
        elif ch=='\n': out.append('\\n')
        elif o<128: out.append(ch)
        else: out.append('\\u%04x'%o)
    return ''.join(out)
emap={plain(en):(en,esc(plain(ko))) for en,ko in mp.items()}
# match const-string with exact literal value == an english key
pat=re.compile(r'(const-string(?:/jumbo)?\s+[vp]\d+,\s*)"((?:[^"\\]|\\.)*)"')
counts={en:0 for en in mp}
files=glob.glob(os.path.join(app,'smali*','**','*.smali'),recursive=True)
for f in files:
    s=open(f,encoding='utf-8').read()
    def rep(m):
        hit=emap.get(plain(m.group(2)))
        if hit:
            counts[hit[0]]+=1
            return m.group(1)+'"'+hit[1]+'"'
        return m.group(0)
    ns=pat.sub(rep,s)
    if ns!=s: open(f,'w',encoding='utf-8').write(ns)
tot=sum(counts.values()); hit=sum(1 for c in counts.values() if c)
print(f"replaced {tot} occurrences across {hit}/{len(mp)} strings")
miss=[en for en,c in counts.items() if c==0]
if miss: print("NOT FOUND in smali:", miss)
