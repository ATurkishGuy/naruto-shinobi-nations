"""Design artifact: deterministic UV region guide, not a runtime model."""
from PIL import Image, ImageDraw, ImageFont
from pathlib import Path
import json

ROOT=Path(__file__).parent
REGIONS=[
 ('head_front','KAFA / ON',160,176),('head_back','KAFA / ARKA',160,176),
 ('chest_front','GOGUS / ON',224,208),('chest_back','GOGUS / ARKA',224,208),
 ('shoulder','OMUZ',192,128),('upper_arm','UST KOL',96,208),
 ('forearm','ON KOL',128,192),('hand','EL',128,144),
 ('pelvis_front','BEL / ON',208,112),('pelvis_back','BEL / ARKA',208,112),
 ('thigh','UYLUK',112,208),('knee','DIZ',128,112),
 ('shin','BALDIR',96,208),('foot','AYAK',128,112),
 ('joint','EKLEM',128,128),('sword','KILIC',64,224)]

def main():
    ROOT.mkdir(parents=True,exist_ok=True)
    im=Image.new('RGB',(1024,1024),(33,35,43));d=ImageDraw.Draw(im)
    font=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',17)
    tiny=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',12)
    regions={}
    for idx,(name,label,w,h) in enumerate(REGIONS):
        cx=(idx%4)*256+128;cy=(idx//4)*256+128
        x,y=cx-w//2,cy-h//2
        regions[name]={'cell':[idx%4,idx//4],'rect':[x,y,x+w,y+h]}
        d.rectangle([x,y,x+w-1,y+h-1],fill=(114,96,151),outline=(228,216,252),width=2)
        d.text((cx,cy),label,font=font,anchor='mm',fill='white')
        d.text((cx,y+8),str(idx+1),font=tiny,anchor='mt',fill=(220,211,240))
    im.save(ROOT/'uv-guide.png')
    (ROOT/'uv-layout.json').write_text(json.dumps({'width':1024,'height':1024,'mode':'explicit-per-face','regions':regions},indent=2))

if __name__=='__main__':main()
