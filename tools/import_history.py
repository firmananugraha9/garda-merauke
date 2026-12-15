from openpyxl import load_workbook
from pathlib import Path
from datetime import datetime
import sys,json,hashlib
from collections import Counter
rows=iter(load_workbook(sys.argv[1],data_only=True,read_only=True).active.values)
headers=next(rows)
assets={}; records=[]; counts=Counter()
for r in rows:
    unit,num=[str(r[i]).strip().upper() for i in (3,5)]
    gid=unit+'/'+num
    stamp=datetime.strptime(r[0],'%d/%m/%Y %H.%M.%S').isoformat()+'+09:00'
    if gid not in assets or stamp>=assets[gid][0]:
        assets[gid]=(stamp,dict(id=gid,unit=unit,nomor=num,penyulang=r[4],kva=r[8]))
    raw=dict(zip(headers,r))
    digest=hashlib.sha256(json.dumps(raw,default=str,sort_keys=True).encode()).hexdigest()
    counts[digest]+=1
    def pct(i):
        return round(r[i]*100,3) if isinstance(r[i],(int,float)) and all(isinstance(r[j],(int,float)) for j in (16,17,18)) else None
    records.append(dict(id='legacy-'+digest+'-'+str(counts[digest]),gardu_id=gid,waktu=stamp,periode=r[7],nilai=raw,beban=pct(38),timpang=pct(37),asal='appsheet'))
units={'42510':'MERAUKE KOTA','42520':'TANAH MERAH','42530':'KUPRIK','42540':'KURIK','42550':'KEPI'}
master={}
for row in list(load_workbook(sys.argv[2],read_only=True,data_only=True).active.values)[1:]:
    if not row[2]: continue
    num=str(row[2]).strip().upper()
    unit=units[row[14].split('.')[-1]]
    gid=unit+'/'+num
    lat,lon=row[34:36]
    if not (isinstance(lat,(float,int)) and isinstance(lon,(float,int)) and -10<lat<-4 and 135<lon<142): lat=lon=None
    assert gid not in master
    master[gid]=(None,dict(id=gid,nomor=num,unit=unit,penyulang=row[27],alamat=row[28],lat=lat,lon=lon,status=row[15],kva=assets.get(gid,(None,{}))[1].get('kva')))
assert assets.keys()<=master.keys(),assets.keys()-master.keys()
assets=master
print(sum(a['status']=='OPERATING' and not a['nomor'].startswith('DUMMY') for _,a in assets.values()))
data=dict(gardu=[x[1] for x in assets.values()],pengukuran=records)
folder=Path('private');folder.mkdir(exist_ok=True)
def quote(x):
    if x is None:return 'NULL'
    if isinstance(x,dict):x=json.dumps(x,default=str)
    return "'"+str(x).replace("'","''")+"'"
with (folder/'import.sql').open('w') as f:
    print('begin;',file=f)
    for table,items in data.items():
        for item in items:
            print('insert into '+table+' ('+','.join(item)+') values ('+','.join(map(quote,item.values()))+') on conflict(id) do nothing;',file=f)
    print('commit;',file=f)
page=Path('web/index.html').read_text().replace('/*DATA*/null',json.dumps(data,default=str).replace('<','\\u003c'))
(folder/'GARDA-preview.html').write_text(page)
print(len(records),len(assets))
