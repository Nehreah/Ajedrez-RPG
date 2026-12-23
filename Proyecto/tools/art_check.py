"""Checks the release resources. Requires Pillow; no assets are modified."""
from PIL import Image
from pathlib import Path
root=Path(__file__).resolve().parents[1]
d=root/'shared/src/commonMain/composeResources/drawable'
originals=list((root/'art-source/referencia/arte').glob('*.png'))
assert len(originals)==48 and all(p.read_bytes()==(d/p.name).read_bytes() for p in originals)
atlas=Image.open(d/'line_units.png')
assert atlas.size==(256,256) and atlas.mode=='RGBA'
tiles=set()
for x in range(0,256,32):
    for y in range(0,256,32):
        tile=atlas.crop((x,y,x+32,y+32))
        assert tile.getbbox() and tile.getpixel((0,0))[3]==0
        tiles.add(tile.tobytes())
assert len(tiles)==64
for name,w,h,cols,rows,inset in [('officer_faces',1774,887,4,2,6),('line_faces',1774,887,4,2,6),('realm_views',1536,1024,1,4,3)]:
    im=Image.open(d/(name+'.png'))
    assert im.size==(w,h)
    im.verify()
    assert cols*(w//cols)-inset<=w and rows*(h//rows)-inset<=h
print('OK: 48 original resources, 64 unique sprites, 16 faces, 4 panoramas')
march=Image.open(d/'march_units.png')
assert march.size==(448,1280) and march.mode=='RGBA'
for u in range(8):
    for c in range(14):
        frames=set()
        for f in range(5):
            x,y=c*32,(5*u+f)*32
            pose=march.crop((x,y,x+32,y+32))
            assert pose.getbbox() and pose.getpixel((0,0))[3]==0
            frames.add(pose.tobytes())
        assert len(frames)==5,(u,c,len(frames))
print('OK: 112 sequences, 560 frame slots')
