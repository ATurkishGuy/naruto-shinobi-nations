"""Assemble original Blender frame renders into a compact review animation."""
from pathlib import Path
from PIL import Image
root=Path(__file__).resolve().parent
frames=[Image.open(p).convert('RGB').resize((768,480)) for p in sorted((root/'motion-frames').glob('frame_*.png'))]
if len(frames)!=60:raise RuntimeError('Expected all 60 rendered review frames')
frames[0].save(root/'art-motion.gif',save_all=True,append_images=frames[1:],duration=50,loop=0,optimize=False)
print('PASS: 60-frame original model/pose review GIF')
