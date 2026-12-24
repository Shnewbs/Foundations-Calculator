"""Multipart models for machines whose faces show configured outputs and whose front animates while running."""
import json
from pathlib import Path
R=Path(__file__).resolve().parents[1];N='foundations_calculator';A=R/'src/main/resources/assets'/N
WORLD={'north':0,'east':90,'south':180,'west':270};DIRS=['north','east','south','west','up','down']
B=N+':legacy_calculator/blocks/';M=N+':legacy_calculator/model/'
# geometry, front, side, up, down, each as (normal, output); then the running front, if any
def plain(front,side,running=None):return ('sonarmachine',front,side,side,side,running)
MACHINES={
 'advanced_power_cube':plain((B+'advancedpowercube_front_slot1',B+'advancedpowercube_front_slot2'),(B+'advancedpowercube_side_slot1',B+'advancedpowercube_side_slot2')),
 'algorithm_separator':plain((B+'algorithmseperator_front_1',B+'algorithmseperator_front_2'),(B+'algorithmseperator_slot1',B+'algorithmseperator_slot2'),(B+'algorithmseperatoranimate_front1',B+'algorithmseperatoranimate_front2')),
 'stone_separator':plain((B+'stoneseperator_still_front1',B+'stoneseperator_still_front2'),(B+'stoneseperator_slot1',B+'stoneseperator_slot2'),(B+'stoneseperator_animate_front1',B+'stoneseperator_animate_front2')),
 'reinforced_furnace':plain((B+'reinforced_furnace',B+'reinforced_furnace2'),(B+'stoneseperator_slot1',B+'stoneseperator_slot2'),(B+'reinforced_furnace_active',B+'reinforced_furnace2_active')),
 'health_processor':plain((B+'healthprocessor_front2',B+'healthprocessor_front1'),(B+'healthprocessor_slot2',B+'healthprocessor_slot1')),
 'hunger_processor':plain((B+'hungerprocessor_front2',B+'hungerprocessor_front1'),(B+'hungerprocessor_slot2',B+'hungerprocessor_slot1')),
 'analysing_chamber':('analysingchamber',(M+'analysing_chamber_front_1',M+'analysing_chamber_front_2'),(M+'analysing_chamber_side_1',M+'analysing_chamber_side_2'),(M+'analysing_chamber_slot1',M+'analysing_chamber_slot2'),(M+'analysing_chamber2_slot1',M+'analysing_chamber2_slot2'),None),
}
def write(p,o):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(o,indent=2),newline='\n')
for geometry in sorted({m[0] for m in MACHINES.values()}):
 whole=json.loads((A/'models/legacy_calculator/block'/f'{geometry}.json').read_text())
 for d in DIRS:
  parts=[{**{k:v for k,v in e.items() if k in('from','to','rotation','shade')},'faces':{f:{**v,'texture':'#face'} for f,v in e['faces'].items() if v['texture']=='#'+d}} for e in whole['elements']]
  write(A/'models/block/sided'/f'{geometry}_{d}.json',{'parent':'minecraft:block/block','elements':[e for e in parts if e['faces']]})
for id,(geometry,front,side,up,down,running) in MACHINES.items():
 multi=[]
 def piece(d,suffix,texture,when,y):
  name=f'{id}_{d}{suffix}';write(A/'models/block/sided'/f'{name}.json',{'parent':f'{N}:block/sided/{geometry}_{d}','textures':{'particle':front[0],'face':texture}})
  multi.append({'when':when,'apply':{'model':f'{N}:block/sided/{name}','y':y}})
 for facing,y in WORLD.items():
  for d in DIRS:
   world=d if d in('up','down') else next(k for k,v in WORLD.items() if v==(WORLD[d]+y)%360)
   looks={'north':front,'up':up,'down':down}.get(d,side)
   for i,out in enumerate(['false','true']):
    when={'facing':facing,'output_'+world:out};suffix='_output' if i else ''
    if d=='north' and running:
     piece(d,suffix,looks[i],{**when,'powered':'false'},y);piece(d,suffix+'_running',running[i],{**when,'powered':'true'},y)
    else:piece(d,suffix,looks[i],when,y)
 write(A/'blockstates'/f'{id}.json',{'multipart':multi})
