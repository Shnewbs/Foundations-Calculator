"""Import item and block names from the original mod's language files: tools/import_translations.py <original lang folder>."""
import json,re,sys
from pathlib import Path
R=Path(__file__).resolve().parents[1];LANG=R/'src/main/resources/assets/foundations_calculator/lang';OVERRIDES=R/'tools/asset_overrides/lang/en_us.json'
def flat(s):return re.sub('[^a-z0-9]','',s.lower())
def names(path):
 out={}
 for line in path.read_text(encoding='utf-8-sig').splitlines():
  if '=' not in line:continue
  key,value=line.split('=',1);m=re.fullmatch(r'(tile|item)\.(.+)\.name',key.strip())
  if m and value.strip():out[(m[1],flat(m[2]))]=value.strip()
 return out
en=json.loads((LANG/'en_us.json').read_text(encoding='utf-8'));ids=[k for k in en if re.match(r'(block|item)\.foundations_calculator\.[a-z0-9_]+$',k)]
def find(table,key):
 kind,_,id=key.split('.');order=['tile','item'] if kind=='block' or 'block.foundations_calculator.'+id in en else ['item','tile']
 return next((table[(k,flat(id))] for k in order if (k,flat(id)) in table),None)
source=Path(sys.argv[1]);english=names(source/'en_US.lang');overrides=json.loads(OVERRIDES.read_text(encoding='utf-8'))
KEEP={'info_calculator','co2_generator'}
for key in ids:
 name=find(english,key)
 if name and key.split('.')[-1] not in KEEP and name!=en[key]:overrides[key]=name
OVERRIDES.write_text(json.dumps(overrides,indent=2,ensure_ascii=False)+'\n',encoding='utf-8',newline='\n')
en.update(overrides);(LANG/'en_us.json').write_text(json.dumps(en,indent=2,ensure_ascii=False)+'\n',encoding='utf-8',newline='\n')
for file,code in [('ru_RU','ru_ru'),('zh_CN','zh_cn')]:
 table=names(source/(file+'.lang'));out={k:n for k in ids if (n:=find(table,k)) and not n.isascii()}
 (LANG/(code+'.json')).write_text(json.dumps(out,indent=2,ensure_ascii=False)+'\n',encoding='utf-8',newline='\n');print(code,len(out),'of',len(ids))
