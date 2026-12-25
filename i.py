import json,urllib.request,urllib.parse,zipfile,subprocess,re
def get(u): return urllib.request.urlopen(urllib.request.Request(u,headers={'User-Agent':'implants-of-desire'})).read()
out=open('report.txt','w')
for slug,pat in [('xaeros-minimap',r'(HudMod|MinimapRenderer|MinimapElement|InGameHud|GuiIngame|MinimapFBORenderer|hud/render|HudRender|XaeroMinimap\b|MixinInGameHud|MixinGui)'),('journeymap',r'(UIManager|MiniMapRender|minimap/MiniMap$|UIManagerImpl|HudOverlay)'),('voxelmap-updated',r'(voxelmap/Map$|VoxelConstants$|MixinInGameHud|MixinGui|mixins/APIMixinInGameHud)')]:
    try:
        q=urllib.parse.urlencode({'loaders':'["fabric"]','game_versions':'["1.21.1"]'})
        v=json.loads(get(f'https://api.modrinth.com/v2/project/{slug}/version?{q}'))[0]
        open(slug+'.jar','wb').write(get([f for f in v['files'] if f['primary']][0]['url']))
        jars=[slug+'.jar']
        z=zipfile.ZipFile(slug+'.jar')
        for n in z.namelist():
            if n.startswith('META-INF/jars/') and re.search('xaero|journey|voxel',n,re.I): jars.append(z.extract(n))
        out.write(f'\n===== {slug} {v["version_number"]}\n')
        for jar in jars:
            z=zipfile.ZipFile(jar); names=z.namelist()
            out.write('mixinconfigs: '+' '.join(n for n in names if 'mixin' in n.lower() and n.endswith('.json'))+'\n')
            found=[n[:-6] for n in names if n.endswith('.class') and re.search(pat,n[:-6])]
            out.write('classes: '+' '.join(found[:60])+'\n')
            for c in found[:25]:
                out.write(subprocess.run(['javap','-p','-cp',jar,c.replace('/','.')],capture_output=True,text=True).stdout[:2500])
    except Exception as e: out.write(f'{slug} failed {e}\n')
