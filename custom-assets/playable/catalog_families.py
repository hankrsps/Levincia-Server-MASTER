"""Original shared visual families for remaining compatible equipment. Candidate list, not live ID claims."""
import argparse,csv,json,re,hashlib
from pathlib import Path
FAMILIES=['Aurora','Frostborn','Bloodforged','Toxic','Storm','Infernal','Shadow','Dragon','Spellweaver','Ironclad','Windstalker','Ebony','Mystic','Hellish','Midnight','Divine']
KINDS={'FULL_HELMET':'Helm','FULL_MASK':'Helm','PLATEBODY':'Body','LEGS':'Legs','CAPE':'Cape','GLOVES':'Gloves','BOOTS':'Boots','SHIELD':'Shield'}
# Avoid guessing custom aliases, special forms, bows used as crossbows, shields used as books.
EXCLUDE=re.compile(r'\b(owner|admin|moderator|staff cape|donat(?:or|ion)|test|debug|unknown|costume|pet|dummy|invisible|wings?|aura|placeholder|null|fragment|attachment|ornament kit)\b',re.I)
def family(name):
 n=name.lower()
 for w,f in [('bronze','Bloodforged'),('iron','Ironclad'),('steel','Ebony'),('mithril','Storm'),('adamant','Toxic'),('rune','Storm'),('dragon','Dragon'),('divine','Divine'),('infernal','Infernal'),('hellish','Hellish'),('mystic','Mystic'),('shadow','Shadow'),('frost','Frostborn'),('magic','Spellweaver'),('ranged','Windstalker'),('range','Windstalker'),('melee','Ironclad'),('midnight','Midnight'),('ebony','Ebony'),('blood','Bloodforged'),('storm','Storm'),('toxic','Toxic')]:
  if re.search(r'\b'+w+r'\w*\b',n):return f
 first=re.sub(r'[^a-z0-9]+',' ',n).split()
 return FAMILIES[int(hashlib.sha256((first[0] if first else n).encode()).hexdigest()[:8],16)%len(FAMILIES)]
def selection(name,slot,available):
 n=name.lower();f=family(n)
 if EXCLUDE.search(n) or len(n)<3:return None
 if slot=='WEAPON':
  if re.search(r'\b(crossbow|dart|knife|javelin|throwing|whip|claw|dagger|axe|mace|flail|gun|cannon|sling)\b',n):return None
  if re.search(r'\b(staff|wand|sceptre|scepter|rod)\b',n):kind='Staff'
  elif re.search(r'\b(?:longbow|shortbow|bow|darkbow)\b',n):kind='Bow'
  elif re.search(r'\b(scythe)\b',n):return 'Shadow_Scythe'
  elif re.search(r'\b(spear|halberd|lance|pike)\b',n):return 'Toxic_Spear'
  elif re.search(r'\b(maul|warhammer|hammer)\b',n):return 'Empyrean_Maul'
  elif re.search(r'\b(sword|longsword|greatsword|blade|scimitar|rapier|katana|sabre|saber)\b',n):kind='Sword'
  else:return None
 elif slot in KINDS:
  kind=KINDS[slot]
  if slot=='CAPE' and not re.search(r'\b(cape|cloak|mantle)\b',n):return None
  if slot=='SHIELD' and not re.search(r'\b(shield|kiteshield|buckler|defender)\b',n):return None
  if slot=='SHIELD' and 'defender' in n:return None
  if slot=='FULL_MASK' and not re.search(r'\b(helm|helmet|mask|headgear)\b',n):return None
  if slot=='LEGS' and not re.search(r'\b(legs|platelegs|greaves|pants|trousers|leggings|bottoms|legguards|chaps)\b',n):return None
  if slot=='PLATEBODY' and not re.search(r'\b(body|platebody|chest|cuirass|chestplate|plate|top|torso|hauberk|mail)\b',n):return None
 else:return None
 target=f+'_'+kind
 if target in available:return target
 for t in ['Aurora','Storm','Frostborn','Bloodforged','Ironclad','Spellweaver']:
  if t+'_'+kind in available:return t+'_'+kind
 return None
def main():
 p=argparse.ArgumentParser();p.add_argument('--catalog',type=Path,required=True);p.add_argument('--plan',type=Path,required=True);p.add_argument('--models',type=Path,nargs='+',required=True);p.add_argument('--out',type=Path,required=True);a=p.parse_args()
 base=json.loads(a.plan.read_text());rows=base['items'];known={x['item_id'] for x in rows};avail={o.stem for d in a.models for o in d.rglob('*.obj')};summary={};skipped=[]
 for x in csv.DictReader(a.catalog.open()):
  i=int(x['id']);s=x['equipment_type'];name=x['current_name']
  if i in known:continue
  if i==7995 or x['records']!='1' or x['noted']!='false' or x['stackable']!='false' or (s=='WEAPON' and x['is_weapon']!='true'):continue
  if s not in KINDS and s!='WEAPON':continue
  asset=selection(name,s,avail)
  if not asset or asset not in avail:skipped.append({'item_id':i,'name':name,'slot':s,'reason':'special shape or protected name; manual original design required'});continue
  rows.append({'item_id':i,'server_name':name,'client_name':name,'equipment_type':s,'asset':asset,'preserve_id':True,'preserve_stats':True,'preserve_worn_animation':True,'candidate_only':True})
  summary[s]=summary.get(s,0)+1
 base['mode']='original shared design families; exact runtime name gate; unverified extras require current client review';base['candidate_summary']=summary;base['review_exclusions']=skipped
 a.out.write_text(json.dumps(base,indent=2)+'\n')
 print('Additional matched-by-slot visual family candidates',sum(summary.values()),summary,'manual exclusions in supported slots',len(skipped),'unique assets',len(set(x['asset'] for x in rows)))
if __name__=='__main__':main()
