"""Read generated pixels and map actual painted rectangles without resizing/editing them."""
import json
from pathlib import Path
from PIL import Image

ROOT=Path(__file__).parent
im=Image.open(ROOT/'susanoo-atlas-generated.png').convert('RGB')
source=json.loads((ROOT/'uv-layout.json').read_text())
result={'width':im.width,'height':im.height,'mode':'explicit-per-face','regions':{}}
assert im.width==im.height, 'Atlas must remain square'
for name,region in source['regions'].items():
    col,row=region['cell'];hits=[]
    for y in range(row*im.height//4,(row+1)*im.height//4):
        for x in range(col*im.width//4,(col+1)*im.width//4):
            r,g,b=im.getpixel((x,y))
            if b>80 and r>35 and b>g*1.3 and r>g*1.1:hits.append((x,y))
    assert len(hits)>1000,(name,'Missing painted region')
    rect=[min(x for x,y in hits),min(y for x,y in hits),max(x for x,y in hits)+1,max(y for x,y in hits)+1]
    expected=[v*im.width/1024 for v in region['rect']]
    error=max(abs(a-b) for a,b in zip(rect,expected))
    assert error<im.width*.012,(name,'Island moved too far',rect,expected)
    # Inset 2 source pixels to avoid sampling the boundary/background at grazing angles.
    rect=[rect[0]+2,rect[1]+2,rect[2]-2,rect[3]-2]
    result['regions'][name]={'rect':rect,'cell':region['cell'],'painted_pixels':len(hits),'layout_max_error_pixels':round(error,2)}
(ROOT/'uv-layout-painted.json').write_text(json.dumps(result,indent=2))
print('ATLAS_LAYOUT_PASS',im.size,'16 painted islands; exact source PNG retained, no image resampling')
