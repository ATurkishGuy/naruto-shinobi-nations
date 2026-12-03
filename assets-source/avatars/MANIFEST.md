# Original avatar assets

Seven editable GeckoLib-format Blockbench projects: six purple Susanoo stages and one wooden oni warrior. Current art pass: 619 cuboids, 77 authored animation clips, two 256×256 atlases and one 16×16 item icon. The humanoid forms are locally authored stylized interpretations; no third-party meshes/textures were downloaded or copied. Project license/IP terms continue to apply.

`build-assets.cjs` and `art-direction.cjs` are the deterministic source for geometry, UVs, palettes, PNGs, keyframes, shared attachment measurements and editable projects. They use only Node built-ins. `validate-assets.cjs` checks every stage, cube, UV and animated bone, editable/exported pose parity, texture dimensions and the hand-reach measurement. `validate-art.cjs` checks armored shoulder readability, articulated secondary wings and loop closure. Runtime files are exported under the mod's `geo/avatars`, `animations/avatars` and `textures/entity/avatars` paths.

`render-preview.py` produces an offline Blender studio contact sheet from the exported geometry. It uses a new background Blender process, not the user's open project or desktop. The contact sheet is a geometry/silhouette preview, not proof of Minecraft rendering, network sync, alpha blending or first-person alignment.

Regenerate: `node assets-source/avatars/build-assets.cjs`

Validate: `node assets-source/avatars/validate-assets.cjs`

Studio render: run the installed Blender executable with `--background --python assets-source/avatars/render-preview.py`.

Current texture-aware gallery and posed review: `--background --threads 6 --python assets-source/avatars/render-art-review.py`. Outputs `art-gallery.png` and `art-motion-review.png`. These show actual atlas UVs with opaque review materials; they are not Minecraft screenshots and do not prove in-game alpha/camera/network behavior. The older `avatar-preview.png` is retained only as a before-art-pass reference.

Motion review: append `-- --motion` to that Blender invocation, then run `assemble-preview.py` with Python/Pillow to produce `art-motion.gif`. It juxtaposes walk, punch and wingbeat/dive sample clips, not seamless gameplay transitions. Raw frames are intermediate output and are not required in the editable source package.

For the final cleaned art pass, use `art-contact.png` / `art-motion.gif` and `docs/avatar-art-review.md`. The earlier gallery stills are intermediate iteration references, not the final revision receipt.

Design: armored V-shaped shoulders, recessed eye sockets and tengu mask for the winged guardian; rib-to-warrior progression; layered lamellar plates; articulated outer wing tips; wood grain and carved oni face with its fixed nose platform. Windup/contact/recovery keys are hand-authored. Contact remains at 0.3 seconds. A fast authored fist is distinguished from a teleport by comparing previous-frame pose in the current actor coordinate system.

The art pass replaces old body/shoulder shells rather than overlaying them, and offsets overlapping lamellar rows in depth. Shared UV material swatches are intentional; generic UV-overlap and distant-pivot heuristics are not a clean audit or proof of a rendering defect. Actual runtime transparency and multiplayer still require Minecraft review.

Wood Human's pilot attachment and the combat fist measurements are derived from authored geometry rather than independent visual offsets. The server samples combat action timing; clients sample the same animation keyframes against synchronized start times. Base game flight/terrain safeguards remain server-owned.

Original articulated hand-seal assets are unrelated and remain under `assets-source/hand-seals`; this package does not overwrite them.

Follow-up pilot fix: Wood Human's root stays at its authored orientation in every exported/editable clip so its fixed mounted nose attachment cannot drift during idle, dive or recovery. Arms and legs retain their animation; Susanoo's independent root lean is unchanged. The installed Blockbench GeckoLib plugin's `geckolib_model` identifier was verified against these projects. No claim is made that they were manually authored or inspected through Blockbench's GUI.
