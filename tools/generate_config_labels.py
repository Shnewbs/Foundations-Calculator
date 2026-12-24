"""Write readable names for every setting and section shown by NeoForge's Mods > Config screen."""
from pathlib import Path
import json,re
root=Path(__file__).resolve().parents[1];lang=root/'src/main/resources/assets/foundations_calculator/lang/en_us.json'
prefix='foundations_calculator.configuration.'
names=json.loads(lang.read_text(encoding='utf-8'));names={k:v for k,v in names.items() if not k.startswith(prefix)}
keys={part for row in json.loads((root/'src/main/resources/foundations/configuration.json').read_text(encoding='utf-8')) for part in row['key'].split('.')}
client=(root/'src/main/java/com/foundations/calculator/core/ClientConfig.java').read_text(encoding='utf-8')
keys|=set(re.findall(r'(?:push|define|defineInRange|defineEnum)\("(\w+)"',client))
special={'eu':'EU','fe':'FE','ae':'AE','ae2':'AE2','gtceu':'GregTech','emi':'EMI','jei':'JEI','api':'API','co2':'CO2','per':'per','to':'to'}
def label(key):
    for owner in('item.','block.'):
        if owner+'foundations_calculator.'+key in names:return names[owner+'foundations_calculator.'+key]
    words=re.sub(r'([a-z0-9])([A-Z])',r'\1 \2',re.sub(r'([A-Z]+)([A-Z][a-z])',r'\1 \2',key)).replace('_',' ').split()
    text=' '.join(special.get(w.lower(),w if w.isupper() and len(w)>1 else w.lower()) for w in words)
    return text[:1].upper()+text[1:]
names.update({prefix+k:label(k) for k in sorted(keys)})
names[prefix+'title']='Foundations Calculator Settings'
lang.write_text(json.dumps(names,indent=2,ensure_ascii=False)+'\n',encoding='utf-8',newline='\n')
print(len(keys),'config labels')
