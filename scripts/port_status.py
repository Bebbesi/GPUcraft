#!/usr/bin/env python3
"""Write documentation/PORT_26_4.md: which pack mods have a Minecraft 26.4 build (Modrinth API).

  python scripts/port_status.py
"""
import collections,datetime,json,os,re,subprocess,sys,tomllib,urllib.parse,urllib.request,zipfile
os.chdir(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
UA={'User-Agent':'modpack-port-check','Content-Type':'application/json'}
def req(u,body=None):
    r=urllib.request.Request(u,data=json.dumps(body).encode() if body else None,headers=UA)
    return json.load(urllib.request.urlopen(r,timeout=90))
mods=json.load(open('scripts/modlist.lock.json',encoding='utf-8'))['mods']
h=[m.get('upstream_sha512') or m['sha512'] for m in mods if m.get('sha512')]
res={}
for key,loader,gv in (('neoforge','neoforge',['26.4']),('fabric','fabric',['26.4']),('older','neoforge',['26.1','26.1.1','26.1.2','26.2','26.3'])):
    res[key]=req('https://api.modrinth.com/v2/version_files/update',{'hashes':h,'algorithm':'sha512','loaders':[loader],'game_versions':gv})
ids={m['slug']:m['url'].split('/data/')[1].split('/')[0] for m in mods if 'cdn.modrinth.com/data/' in (m.get('url') or '')}
al=sorted(set(ids.values()));proj={}
for i in range(0,len(al),100):
    for p in req('https://api.modrinth.com/v2/projects?ids='+urllib.parse.quote(json.dumps(al[i:i+100]))):proj[p['id']]=p
lock=mods
gl={}
scan=subprocess.run([sys.executable,'scripts/scan_gl_calls.py','mods'],capture_output=True,text=True,check=True).stdout
for l in scan.splitlines():
    m=re.match(r'(.+\.jar): \d+ methods, (\d+) distinct',l)
    if m:gl[m[1]]=int(m[2])
# dependency graph from jar metadata
provides,needs={},{}
for m in lock:
    p='mods/'+m['filename']
    if not os.path.exists(p):continue
    try:
        z=zipfile.ZipFile(p);t=tomllib.loads(z.read('META-INF/neoforge.mods.toml').decode('utf-8-sig'))
    except Exception:continue
    for x in t.get('mods',[]):provides[x['modId']]=m['slug']
    needs[m['slug']]={x['modId'] for v in (t.get('dependencies') if isinstance(t.get('dependencies'),dict) else {}).values() for x in (v if isinstance(v,list) else []) if isinstance(x,dict) and str(x.get('type','required')).lower()=='required'}
users=collections.defaultdict(set)
for s,ds in needs.items():
    for i in ds:
        if i in provides and provides[i]!=s:users[provides[i]].add(s)
def alldeps(s,seen):
    for u in users[s]:
        if u not in seen:seen.add(u);alldeps(u,seen)
    return seen
DROP={'vulkanmodneoforge':'26.4 ha Vulkan nativo','forgified-fabric-api':'serviva a VulkanMod; tenere solo se altri la richiedono'}
def vkey(v):return [int(x) for x in v.split('.')]
rows=[]
for m in lock:
    s=m['slug'];h=m.get('upstream_sha512') or m.get('sha512');p=proj.get(ids.get(s),{})
    rel=[v for v in p.get('game_versions',[]) if re.fullmatch(r'\d+(\.\d+)+',v)]
    last=max(rel,key=vkey) if rel else '?'
    new=''
    if s in DROP:st='RIMUOVERE';new=DROP[s]
    elif h in res['neoforge']:st='BUMP';new=res['neoforge'][h]['version_number']
    elif h in res['older']:st='ATTESA (NeoForge 26.x)';new=res['older'][h]['version_number']
    elif h in res['fabric']:st='SOLO-FABRIC';new=res['fabric'][h]['version_number']
    elif not p:st='MANUALE'
    elif last.startswith('26.'):st='PORT (ha 26.x)'
    elif last=='1.21.11' or (last.startswith('1.21.') and vkey(last)>[1,21,1]):st='PORT (ha 1.21.x)'
    else:st='PORT (fermo a 1.21.1)'
    n=len(alldeps(s,set()))
    rows.append(dict(s=s,t=m['title'],e='sì' if m['explicit'] else 'no',st=st,new=new,last=last,upd=p.get('updated','')[:10],gl=gl.get(m['filename'],''),n=n,lic=m.get('license',''),side=m.get('server_side')))
order=['PORT (fermo a 1.21.1)','PORT (ha 1.21.x)','PORT (ha 26.x)','ATTESA (NeoForge 26.x)','SOLO-FABRIC','MANUALE','BUMP','RIMUOVERE']
c=collections.Counter(r['st'] for r in rows);ce=collections.Counter(r['st'] for r in rows if r['e']=='sì')
o=['# Brief: porting di OalgoCraft a Minecraft 26.4 (Vulkan nativo)','',
f'Generato il {datetime.date.today()} da `scripts/modlist.lock.json` ({len(lock)} mod) e dall\'API Modrinth. Sorgente del pack: MC 1.21.1, NeoForge 21.1.268, Java 21/25.','',
'## Obiettivo e vincoli','',
'- Target: Minecraft **26.4**, NeoForge **26.4.0.x** (ultima vista: 26.4.0.32-beta), **Java 25**.',
'- Renderer: il backend **Vulkan di Mojang** (default in 26.4, secondo fonti terze: verificare). VulkanMod non ha build 26.4 e va rimosso, con il patch in `modsrc/vulkanmod-patch/` e `scripts/patch_vulkanmod.py`.',
'- Le chiamate OpenGL dirette non funzionano su Vulkan: la colonna `GL` indica quante ne fa il jar 1.21.1 (scan `scripts/scan_gl_calls.py`, tarato su VulkanMod: è un indicatore per difetto, perché esclude le chiamate che VulkanMod emulava e il backend di Mojang non le emula). Vale per il jar 1.21.1, anche nelle righe `BUMP`.',
'- Lavorare in un branch/worktree nuovo. Il branch `memory-fix` ha modifiche non committate: non toccarle.',
'- Prima di portare un mod a mano: controllare licenza (ARR = non redistribuibile modificato) e se l\'autore ha già un branch 26.x. Se non è fattibile, proporre un sostituto o la rimozione e chiedere all\'utente.','',
'Prima di iniziare rilanciare `python scripts/port_status.py`: NeoForge 26.4 è recente e le build escono ogni giorno.','',
'## Ordine di lavoro','',
'1. Piattaforma vuota 26.4 + NeoForge + Java 25, client Vulkan e server dedicato che partono.',
'2. Aggiornare i mod `BUMP` e verificare l\'avvio a gruppi.',
'3. I **bloccanti del pack** (sezione sotto), poi librerie e radici (colonna `Dip.` alta) e i loro addon. Fare lo scan GL anche sui jar 26.4 delle righe `BUMP`.',
'4. Mod foglia; per quelli non portabili, decidere sostituto/rimozione.',
'5. Contenuti propri (sotto).','',
'## Contenuti propri da portare','',
'- `modsrc/oalgocraft-core` e `modsrc/oalgocraft-client` (Java).',
'- `modsrc/mixin-strip` e le patch di `scripts/patch_mods.py` (rivedere: quasi tutte nate per VulkanMod).',
'- `kubejs/` (dipende da un KubeJS 26.4), `config/`, quest FTB, `config/oalgocraft/ages.json` (registry ID e formato dati cambiati), 6 dimensioni custom, script `scripts/gen_*.py` e `check_*.py`.','',
'## Riepilogo','','| Stato | Mod | di cui espliciti |','|---|---|---|']
o+=[f'| {k} | {c[k]} | {ce[k]} |' for k in order if c[k]]
o+=['','- `BUMP`: esiste una build NeoForge 26.4 su Modrinth. `SOLO-FABRIC`: esiste per Fabric, serve port di loader.',
'- `ATTESA`: c\'è una build NeoForge 26.1–26.3; probabilmente basta aspettare.',
'- `PORT (...)`: nessuna build 26.4 né NeoForge 26.x; la parentesi indica la versione più alta pubblicata (qualsiasi loader).',
'- `MANUALE`: non è su Modrinth (FTB: maven FTB arriva a 26.1.2; Antique Atlas: controllare CurseForge).',
'- Alcuni mod `PORT` potrebbero avere una 26.4 solo su CurseForge o GitHub: controllare prima di portare.',
'- `Dip.` = mod del pack che ne dipendono, anche indirettamente.','']
BLOCK={'ftb-quests':'richiesto da oalgocraft-core; tutta la progressione','ftb-library':'richiesto da FTB Quests','ftb-teams':'richiesto da FTB Quests','ftb-xmod-compat':'integrazione quest',
'architectury-api':'API usata da oalgocraft-core','curios':'integrazione di core (lock degli slot)','accessories':'integrazione di core (lock degli slot)','jei':'core nasconde gli oggetti futuri',
'kubejs':'224 oggetti, reliquie, catalizzatore','rhino':'motore di KubeJS','skills':'classi e alberi abilità','almostunified':'unificazione risorse','nourished':'nutrizione'}
by={r['s']:r for r in rows};assert not set(BLOCK)-set(by),set(BLOCK)-set(by)
o+=['## Bloccanti del pack','','Da risolvere per primi: senza di questi il pack non funziona, anche se pochi mod ne dipendono.','','| Mod | Stato | Versione / ultima MC | Perché |','|---|---|---|---|']
o+=[f"| {by[s]['t']} | {by[s]['st']} | {by[s]['new'] or by[s]['last']} | {w} |" for s,w in BLOCK.items()]+['']
for k in order:
    g=sorted([r for r in rows if r['st']==k],key=lambda r:(-r['n'],r['e']!='sì',r['s']))
    if not g:continue
    o+=[f'## {k} ({len(g)})','','| Mod | Slug | Esplicito | Dip. | GL | Ultima MC | Aggiornato | Versione 26.4 / nota | Licenza |','|---|---|---|---|---|---|---|---|---|']
    o+=['| '+' | '.join(str(x).replace('|','/') for x in (r['t'],r['s'],r['e'],r['n'],r['gl'],r['last'],r['upd'],r['new'],r['lic']))+' |' for r in g]+['']
open('documentation/PORT_26_4.md','w',encoding='utf-8',newline='\n').write('\n'.join(o))
print(dict(c));print({s:by[s]['st'] for s in BLOCK})
