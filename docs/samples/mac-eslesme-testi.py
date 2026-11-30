import json,collections,sys,glob,os,re,difflib
D=sys.argv[1]
A=json.load(open(D+'/rw.json'))
T=[]
for f in sorted(glob.glob(D+'/tbf/m_*.json')): T+= (json.load(open(f)).get('data') or [])
S={}
for f in sorted(glob.glob(D+'/tbf/s_*.json')):
    for g in (json.load(open(f)).get('data') or []):
        for r in g['standings']: S[r['takimIslemId']]=g['grup']
Td=[x for x in T if re.match(r'\d{4}-',x['matchDate'])]
print('team id in standings:',sum(1 for x in Td if int(x['homeTeam']['id']) in S),'/',len(Td))
def fold(s):
    s=s.replace('İ','I').replace('ı','I').replace('i','I').upper()
    return s.translate(str.maketrans('ÇĞÖŞÜÂÎÛ','CGOSUAIU'))
def hallkey(h):
    h=re.sub(r'[^A-Z0-9 ]',' ',fold(h))
    return ' '.join(t for t in h.split() if t not in('SPOR','SALONU','KOMPLEKSI','ANKARA','BESEVLER'))
STOP={'SK','SPOR','KULUBU','GSK','S','K'}
ALIAS={'GB':'GLOBAL BASKETBALL','BASKETBOL':'BASKETBALL'}
def teamkey(n):
    n=fold(n); m=re.search(r'\(([A-Z])\)\s*$',n.strip()); suf=m.group(1) if m else ''
    n=re.sub(r'\([A-Z]\)\s*$','',n.strip()); n=re.sub(r'[^A-Z0-9 ]',' ',n)
    toks=[]
    for t in n.split():
        if t in STOP: continue
        t=ALIAS.get(t,t)
        if len(t)>6 and t.endswith('SPOR'): t=t[:-4]
        toks.append(t)
    return ''.join(toks).replace(' ',''),suf
def sim(a,b):
    (ka,sa),(kb,sb)=teamkey(a),teamkey(b)
    if sa!=sb: 
        if sa and sb: return 0.0
        pen=0.15
    else: pen=0
    if ka==kb: return 1.0-pen
    r=difflib.SequenceMatcher(None,ka,kb).ratio()
    if min(len(ka),len(kb))>=4 and (ka in kb or kb in ka): r=max(r,0.85)
    return r-pen
LIG={'U 14 ERKEK':22328,'U 14 KIZ':22329,'U 16 ERKEK':22330,'U 16 KIZ':22331,'U 18 ERKEK':22332,'U 18 KIZ':22333,'BÜYÜK ERKEK':22320,'BÜYÜK KADIN':22321}
def ligid(l):
    m=re.match(r'^(.*?)\s+([A-D])$',l); 
    return (LIG.get(m.group(1)),m.group(2)) if m else (None,None)
bydate=collections.defaultdict(list)
for x in Td: bydate[(x['matchDateOnly'],int(x['activityId']))].append(x)
stats=collections.Counter(); rows=[]; grpchk=collections.Counter()
for a in A:
    if a['matchType']!='BÖLGE' or a['date']>'2026-11-09': continue
    lid,sev=ligid(a['league'])
    best=None
    for x in bydate.get((a['date'],lid),[]):
        s=min(sim(a['teamA'],x['homeTeam']['name']),sim(a['teamB'],x['awayTeam']['name']))
        slot=(x['matchTime']==a['time'] and hallkey(x['salonAdi'])==hallkey(a['hall']))
        sc=s+(0.3 if slot else 0)
        if best is None or sc>best[0]: best=(sc,s,slot,x)
    wk=a['week']
    if best and (best[1]>=0.7 or (best[2] and best[1]>=0.45)):
        stats[(wk,'HIT slot+team' if best[2] else 'HIT team-only (saat/salon farklı)')]+=1
        x=best[3]; g=S.get(int(x['homeTeam']['id']))
        gl=re.sub(r'^Grup\s+','',a['groupName'])
        exp=f"{a['league'].rsplit(' ',1)[0]} {a['league'].rsplit(' ',1)[1]} LİGİ {gl} GRUBU"
        grpchk[(g==exp)]+=1
        if g!=exp: grpchk[('diff',a['league'],a['groupName'],g)]+=1
        rows.append({'matchNumber':a['matchNumber'],'date':a['date'],'time':a['time'],'hall':a['hall'],'league':a['league'],'groupName':a['groupName'],'teamA':a['teamA'],'teamB':a['teamB'],'tbfMatchId':x['matchId'],'tbfMatchCode':x['matchCode'],'tbfActivityId':int(x['activityId']),'tbfWeek':x['week'],'tbfDate':x['matchDate'],'tbfHall':x['salonAdi'],'tbfHome':x['homeTeam']['name'],'tbfAway':x['awayTeam']['name'],'score':x['homeTeam']['score']+'-'+x['awayTeam']['score'],'statusId':x['matchStatusId'],'teamSim':round(best[1],2),'slotEqual':best[2],'tbfGroup':g})
        if not best[2]: print('TEAM-ONLY',a['date'],a['time'],a['hall'],'|',a['teamA'],'--',a['teamB'],'=>',x['matchDate'],x['salonAdi'],x['homeTeam']['name'],x['awayTeam']['name'],x['matchStatusId'],round(best[1],2))
    else:
        stats[(wk,'MISS')]+=1
        print('MISS',a['date'],a['time'],a['hall'],a['league'],a['groupName'],'|',a['teamA'],'--',a['teamB'],'best:',best and (round(best[1],2),best[3]['homeTeam']['name'],best[3]['awayTeam']['name']))
for k,v in sorted(stats.items()): print(k,v)
print(grpchk.most_common(30))
print('lowest sims',sorted((r['teamSim'],r['teamA'],r['tbfHome'],r['teamB'],r['tbfAway']) for r in rows)[:8])
json.dump(rows,open(D+'/match_join.json','w'),ensure_ascii=False,indent=1)
