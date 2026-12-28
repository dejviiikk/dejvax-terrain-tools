"""Original hand-authored pixel designs and bilingual strings. No external artwork."""
from pathlib import Path
import json
from PIL import Image, ImageDraw

root=Path('src/main/resources/assets/dejvax_terrain_tools')
tools=['selection_wand','flatten_tool','smooth_tool','raise_tool','lower_tool','vegetation_tool','terrain_inspector']
en=['Selection Wand','Flatten Tool','Smooth Tool','Raise Tool','Lower Tool','Vegetation Tool','Terrain Inspector']
cs=['Výběrová hůlka','Zarovnávací nástroj','Vyhlazovací nástroj','Zvyšovací nástroj','Snižovací nástroj','Vegetační nástroj','Inspektor terénu']
colors=['#64d6ff','#f2ca65','#bc9dff','#69e6ab','#ff9170','#8cde64','#7cd9df']
for i,tool in enumerate(tools):
    image=Image.new('RGBA',(32,32));d=ImageDraw.Draw(image)
    dark='#172d35';metal='#d3e7df';accent=colors[i]
    d.line([(6,27),(22,11)],fill=dark,width=7);d.line([(6,26),(21,11)],fill='#976c4d',width=4)
    d.line([(7,25),(20,12)],fill='#c39a68',width=1)
    if i==0:
        d.rectangle((15,3,28,16),outline=accent,width=2)
        for x,y in [(15,3),(26,3),(15,14),(26,14)]:d.rectangle((x,y,x+2,y+2),fill=metal)
        d.line((19,10,24,10),fill=accent,width=1);d.line((22,7,22,12),fill=accent,width=1)
    elif i==1:
        d.polygon([(9,7),(27,7),(29,12),(11,12)],fill=dark);d.rectangle((10,7,28,10),fill=accent)
        d.line((12,8,26,8),fill=metal,width=1)
    elif i==2:
        d.polygon([(12,5),(26,5),(29,13),(15,17),(10,12)],fill=dark)
        d.line([(12,10),(16,7),(20,10),(24,7),(27,10)],fill=accent,width=3)
        d.line([(14,14),(18,11),(22,14),(26,11)],fill=metal,width=1)
    elif i in (3,4):
        d.rectangle((14,3,28,18),fill=dark);d.rectangle((16,5,26,16),outline=accent,width=1)
        if i==3:d.polygon([(21,5),(16,10),(19,10),(19,15),(23,15),(23,10),(26,10)],fill=accent)
        else:d.polygon([(19,5),(23,5),(23,10),(26,10),(21,15),(16,10),(19,10)],fill=accent)
    elif i==5:
        d.polygon([(15,15),(15,7),(23,3),(28,4),(27,12),(21,17)],fill=dark)
        d.polygon([(17,13),(17,8),(24,5),(26,5),(25,11),(21,14)],fill=accent)
        d.line((16,16,25,6),fill=metal,width=1)
    else:
        d.ellipse((12,2,29,19),fill=dark);d.ellipse((15,5,26,16),fill=accent)
        d.line([(16,13),(19,10),(21,12),(25,7)],fill=dark,width=2);d.point((18,7),fill=metal)
    for folder in ['textures/item','models/item','items']:(root/folder).mkdir(parents=True,exist_ok=True)
    image.save(root/'textures/item'/f'{tool}.png')
    (root/'models/item'/f'{tool}.json').write_text(json.dumps({'parent':'minecraft:item/handheld','textures':{'layer0':f'dejvax_terrain_tools:item/{tool}'}}))
    (root/'items'/f'{tool}.json').write_text(json.dumps({'model':{'type':'minecraft:model','model':f'dejvax_terrain_tools:item/{tool}'}}))

strings={
'toolbox':('Terrain Toolbox · 0.2.0 ALPHA','Terrain Toolbox · 0.2.0 ALPHA'),
'tooltip.settings':('Right-click: toolbox · Shift + right-click: settings','Pravé tlačítko: toolbox · Shift + pravé: nastavení'),
'tooltip.permission':('Requires gamemaster permission (OP level 2).','Vyžaduje oprávnění gamemaster (OP úroveň 2).'),
'tooltip.selection_wand':('Left-click: first corner. Right-click: second corner.','Levé tlačítko: první roh. Pravé tlačítko: druhý roh.'),
'tooltip.flatten_tool':('Select a target height and preview a level building site.','Nastavte cílovou výšku a zobrazte rovnou stavební plochu.'),
'tooltip.smooth_tool':('Smooth sharp slopes using surrounding terrain heights.','Vyhlaďte ostré svahy podle okolních výšek terénu.'),
'tooltip.raise_tool':('Raise the brush or selected area, with edge blending.','Zvyšte terén štětcem nebo ve výběru s plynulými okraji.'),
'tooltip.lower_tool':('Lower terrain while preserving protected underground spaces.','Snižte terén se zachováním chráněných podzemních prostor.'),
'tooltip.vegetation_tool':('Choose plants, leaves, trees or all supported vegetation.','Vyberte rostliny, listí, stromy nebo veškerou podporovanou vegetaci.'),
'tooltip.terrain_inspector':('Measure surface height and local slope without world edits.','Změřte výšku povrchu a místní sklon bez úprav světa.'),
'selection.first':('Pick first corner','Vybrat první roh'),'selection.second':('Pick second corner','Vybrat druhý roh'),
'selection.clear':('Clear selection','Zrušit výběr'),'selection.saved':('Selection corner saved. Shift + right-click opens toolbox.','Roh výběru uložen. Shift + pravé otevře toolbox.'),
'selection.pick':('Click a block with Selection Wand to save the corner.','Klikněte hůlkou na blok pro uložení rohu.'),
'protect':('Protect selection','Chránit výběr'),'unprotect':('Unprotect exact selection','Odebrat ochranu výběru'),'protection.saved':('Protected regions saved.','Chráněné oblasti uloženy.'),
'source':('Mode: %s','Režim: %s'),'source.tip':('Edit the brush around the clicked block or the marked area.','Upravte štětec kolem kliknutého bloku nebo označenou oblast.'),
'source.selection':('Selected area','Vybraná oblast'),'source.brush':('Brush','Štětec'),
'shape':('Shape: %s','Tvar: %s'),'shape.tip':('Shape is applied inside the brush or selection bounds.','Tvar se použije uvnitř hranic štětce nebo výběru.'),
'shape.square':('Square','Čtverec'),'shape.circle':('Circle','Kruh'),'shape.diamond':('Diamond','Kosočtverec'),
'radius':('Radius: %s','Poloměr: %s'),'strength':('Strength: %s%%','Síla: %s%%'),
'material':('Surface: %s','Povrch: %s'),'material.tip':('Material for the resulting surface.','Materiál výsledného povrchu.'),
'material.grass':('Grass','Tráva'),'material.dirt':('Dirt','Hlína'),'material.stone':('Stone','Kámen'),'material.sand':('Sand','Písek'),'material.gravel':('Gravel','Štěrk'),'material.clay':('Clay','Jíl'),
'blend':('Blend width: %s','Šířka přechodu: %s'),'target':('Target height Y (-2048 to 2048)','Cílová výška Y (-2048 až 2048)'),
'target.save':('Save target height','Uložit cílovou výšku'),
'vegetation':('Vegetation: %s','Vegetace: %s'),'vegetation.tip':('Trees includes logs: protect wooden buildings first.','Stromy zahrnují kmeny: nejprve označte ochranu dřevěných staveb.'),
'vegetation.plants':('Plants','Rostliny'),'vegetation.leaves':('Leaves','Listí'),'vegetation.trees':('Trees','Stromy'),'vegetation.all':('All supported','Vše podporované'),
'inspect':('Measure height and slope','Změřit výšku a sklon'),'inspector.result':('Surface Y: %s · slope: %s°','Povrch Y: %s · sklon: %s°'),
'paint':('Preview surface painting','Náhled změny povrchu'),
'preview':('Create preview','Vytvořit náhled'),'apply':('Confirm changes','Potvrdit změny'),'cancel':('Cancel','Zrušit'),'undo':('Undo','Zpět'),'redo':('Redo','Znovu'),'history':('History','Historie'),
'history.entry':('%s · %s block changes','%s · %s změn bloků'),
'hud':('%s · %s planned block changes','%s · %s plánovaných změn bloků'),
'legend':('Red: remove · Green: add · Amber: change · Blue: selection','Červená: odebrat · Zelená: přidat · Oranžová: změnit · Modrá: výběr'),
'progress':('Progress: %s / %s','Průběh: %s / %s'),
'preview.ready':('Preview ready. Confirm changes in the toolbox within 60 seconds.','Náhled připraven. Potvrďte změny v toolboxu do 60 sekund.'),
'operation.complete':('Terrain operation completed.','Úprava terénu dokončena.'),
}
for phase,eng,cze in [('idle','Ready','Připraveno'),('planning','Planning','Plánování'),('checking','Checking preview','Ověřování náhledu'),('preview','Preview ready','Náhled připraven'),('validating','Validating','Ověřování'),('applying','Applying','Provádění'),('rolling_back','Restoring','Obnovování'),('complete','Complete','Dokončeno'),('failed','Failed','Selhalo')]:strings['phase.'+phase]=(eng,cze)
errors={
'permission':('You need gamemaster permission (OP level 2).','Potřebujete oprávnění gamemaster (OP úroveň 2).'),
'settings':('Invalid tool settings.','Neplatné nastavení nástroje.'),'cancelled':('Operation cancelled.','Operace zrušena.'),
'rollback':('Some blocks could not be restored; inspect the edited area.','Některé bloky nelze obnovit; zkontrolujte upravovanou oblast.'),
'stale':('The world, permissions or protections changed. Create a new preview.','Svět, oprávnění nebo ochrany se změnily. Vytvořte nový náhled.'),
'write':('Block write failed; restoring recorded changes.','Zápis bloku selhal; obnovuji zaznamenané změny.'),
'busy':('Another terrain operation is running. Please wait.','Probíhá jiná úprava terénu. Vyčkejte.'),
'distance':('Target is too far away or outside the world border.','Cíl je příliš daleko nebo mimo hranici světa.'),
'tool':('Hold a Terrain Tools item to use this toolbox.','Pro použití toolboxu držte nástroj Terrain Tools.'),
'protections':('Protection file could not be loaded. Editing is disabled.','Soubor ochran se nepodařilo načíst. Úpravy jsou vypnuté.'),
'operation':('Select a terrain editing tool.','Vyberte nástroj pro úpravu terénu.'),
'expired':('Preview missing or expired. Create a new preview.','Náhled chybí nebo vypršel. Vytvořte nový náhled.'),
'history':('No operation in this history.','Historie neobsahuje žádnou operaci.'),
'selection':('Choose both selection corners with the wand first.','Nejprve hůlkou vyberte oba rohy oblasti.'),
'anchor':('Right-click a terrain block to choose the brush center.','Pravým tlačítkem na terén vyberte střed štětce.'),
'loaded':('Load the selection and surrounding chunks first.','Nejprve načtěte výběr a okolní chunky.'),
'limit':('Operation exceeds the configured safety limits.','Operace přesahuje bezpečnostní limity.'),
'protection_missing':('No protection matches this exact selection.','Tomuto přesnému výběru neodpovídá žádná ochrana.'),
'save':('Could not save protected regions.','Chráněné oblasti nelze uložit.'),
'plan':('Cannot plan this area. Check loaded chunks, height and operation limits.','Oblast nelze naplánovat. Zkontrolujte načtené chunky, výšku a limity operace.'),
}
for key,val in errors.items():strings['error.'+key]=val
for index,lang in enumerate(['en_us','cs_cz']):
    out={'itemGroup.dejvax_terrain_tools':'Dejvax Terrain Tools'}
    for i,tool in enumerate(tools):out['item.dejvax_terrain_tools.'+tool]=[en,cs][index][i]
    out.update({'terrain.'+key:value[index] for key,value in strings.items()})
    old=json.loads((root/'lang'/f'{lang}.json').read_text(encoding='utf-8'))
    out.update({k:v for k,v in old.items() if k.startswith('terrain.update')})
    (root/'lang').mkdir(parents=True,exist_ok=True);(root/'lang'/f'{lang}.json').write_text(json.dumps(out,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
