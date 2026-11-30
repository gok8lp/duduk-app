import re,json,sys
def flight(path):
    s=open(path,encoding='utf-8').read()
    out=[]
    for m in re.finditer(r'self\.__next_f\.push\(\[1,("(?:[^"\\]|\\.)*")\]\)',s):
        out.append(json.loads(m.group(1)))
    return ''.join(out)
def extract(j,key):
    i=j.find('"%s":'%key)
    if i<0: return None
    st=i+len(key)+3
    dec=json.JSONDecoder()
    return dec.raw_decode(j,st)[0]
if __name__=='__main__':
    j=flight(sys.argv[1]); d=extract(j,sys.argv[2])
    json.dump(d,open(sys.argv[3],'w'),ensure_ascii=False,indent=1)
    print(type(d),len(d))
