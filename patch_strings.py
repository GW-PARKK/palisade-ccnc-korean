import re,sys,os,json,glob
# usage: patch_strings.py <decoded_app_dir> <map.json>
app=sys.argv[1]; mp=json.load(open(sys.argv[2],encoding='utf-8'))
def esc(ko):  # encode non-ascii as \uXXXX for smali safety; keep ascii
    out=[]
    for ch in ko:
        o=ord(ch)
        if o<128: out.append(ch)
        else: out.append('\\u%04x'%o)
    return ''.join(out)
emap={en:esc(ko) for en,ko in mp.items()}
# match const-string with exact literal value == an english key
pat=re.compile(r'(const-string(?:/jumbo)?\s+[vp]\d+,\s*)"((?:[^"\\]|\\.)*)"')
counts={en:0 for en in mp}
files=glob.glob(os.path.join(app,'smali*','**','*.smali'),recursive=True)
for f in files:
    s=open(f,encoding='utf-8').read()
    def rep(m):
        val=m.group(2)
        if val in emap:
            counts[val]+=1
            return m.group(1)+'"'+emap[val]+'"'
        return m.group(0)
    ns=pat.sub(rep,s)
    if ns!=s: open(f,'w',encoding='utf-8').write(ns)
tot=sum(counts.values()); hit=sum(1 for c in counts.values() if c)
print(f"replaced {tot} occurrences across {hit}/{len(mp)} strings")
miss=[en for en,c in counts.items() if c==0]
if miss: print("NOT FOUND in smali:", miss)
