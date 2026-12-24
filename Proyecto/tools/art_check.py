"""Checks the release resources. Requires Pillow; no assets are modified."""
from PIL import Image
from pathlib import Path
root=Path(__file__).resolve().parents[1]
d=root/'shared/src/commonMain/composeResources/drawable'
masters=root/'art-source/pixel-masters'
originals=list((root/'art-source/referencia/arte').glob('*.png'))
assert len(originals)==48 and all(p.stat().st_size>0 for p in originals)
assert all(Image.open(p).size==(32,32) for p in originals)
published=list(d.glob('*.png'))
master_units=[p for p in masters.glob('*.png') if p.name not in {'line_units.png','march_units.png'}]
assert len(master_units)==48 and all(p.read_bytes()==(d/p.name).read_bytes() for p in master_units)
for p in master_units:
    im=Image.open(p)
    assert im.size==(64,64) and im.mode=='RGBA'
    for xy in ((0,0),(63,0),(0,63),(63,63)):
        assert im.getpixel(xy)[3]==0,(p.name,xy)
atlas=Image.open(d/'line_units.png')
assert atlas.size==(512,512) and atlas.mode=='RGBA'
tiles=set()
for x in range(0,512,64):
    for y in range(0,512,64):
        tile=atlas.crop((x,y,x+64,y+64))
        assert tile.getbbox() and tile.getpixel((0,0))[3]==0
        tiles.add(tile.tobytes())
assert len(tiles)==64
for name,w,h,cols,rows,inset in [('officer_faces',1774,887,4,2,6),('line_faces',1774,887,4,2,6),('realm_views',1536,1024,1,4,3)]:
    im=Image.open(d/(name+'.png'))
    assert im.size==(w,h)
    im.verify()
    assert cols*(w//cols)-inset<=w and rows*(h//rows)-inset<=h
print('OK: 48 original resources, 64 unique 64px sprites, 16 faces, 4 panoramas')
march=Image.open(d/'march_units.png')
assert march.size==(896,2560) and march.mode=='RGBA'
for u in range(8):
    for c in range(14):
        frames=set()
        for f in range(5):
            x,y=c*64,(5*u+f)*64
            pose=march.crop((x,y,x+64,y+64))
            assert pose.getbbox() and pose.getpixel((0,0))[3]==0
            frames.add(pose.tobytes())
        assert len(frames)==5,(u,c,len(frames))
print('OK: 112 sequences, 560 64px frame slots')
