import sys
from PIL import Image
N="momoshiki isshiki urashiki toneri hagoromo hamura indra asura".split()
s=[Image.open(n+"_sheet.png").convert("RGB") for n in N]; f=[Image.open(n+"_face.png").convert("RGB") for n in N]
print(s[0].size,f[0].size)
w,h=1400,int(1400*s[0].height/s[0].width)
for part in (0,4):
    im=Image.new("RGB",(w+int(h*f[0].width/f[0].height),h*4))
    for i in range(4):
        im.paste(s[part+i].resize((w,h)),(0,i*h)); im.paste(f[part+i].resize((int(h*f[0].width/f[0].height),h)),(w,i*h))
    im.save(f"_m{part}.png")
