"""Mechanically encode the 36 unchanged rendered frames, and hash source deliverables."""
import pathlib,json,hashlib
from PIL import Image
D=pathlib.Path(__file__).resolve().parent
paths=sorted((D/'motion').glob('frame_*.png'))
assert len(paths)==36,'Incomplete render sequence'
frames=[Image.open(p).convert('RGB')for p in paths]
frames[0].save(D/'review-motion.gif',save_all=True,append_images=frames[1:],duration=[180]+[30]*34+[300],loop=0,optimize=False)
files=['susanoo_dual_sword.bbmodel','susanoo_dual_sword.geo.json','susanoo_dual_sword.animation.json','susanoo-atlas-generated.png','uv-layout-painted.json','build_model.cjs','test_model.cjs','test_motion.cjs','motion-audit.json','DESIGN.md','render_review.py','encode_review.py','review-front.png','review-back.png','review-side.png','review-iso.png','review-left-slash.png','review-cross-slash.png','review-motion.gif']
manifest={'name':'susanoo-dual-sword-curved-source','version':'2026-10-20-curves','stage':'source-asset-preview-not-runtime-integrated','textureProvenance':'Built-in ImageGen, accepted original PNG; see DESIGN.md for prompt and source path','geometry':'Original locally authored faceted cuboids','files':{n:{'sha256':hashlib.sha256((D/n).read_bytes()).hexdigest(),'bytes':(D/n).stat().st_size}for n in files}}
(D/'manifest.json').write_text(json.dumps(manifest,indent=2),encoding='utf-8')
with Image.open(D/'review-motion.gif')as im:assert im.n_frames==36
print('REVIEW_PASS: 36-frame GIF encoded; source and preview hashes recorded.')
