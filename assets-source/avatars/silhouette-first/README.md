# Susanoo silhouette-first study

2026-10-20. This is a new untextured continuous-mesh design, not a recoloring or reuse of the rejected UV-first model. Source: `build_clay.py`; editable scene: `susanoo_clay.blend`; portable preview: `susanoo_clay.glb`.

User's latest direction is implemented as a combat-ready guard: both elbows bend, fists are held forward, blades point forward/up, three continuous wrapping fingers and an opposing thumb grip each hilt. Hands and swords share a parent chain; the weapons were not merely rotated independently in world space. Prior downward-weapon files are preserved in `before-guard-*`.

`test_guard_pose.py` opens the saved Blend and checks actual blade-tip/grip positions, forward fist placement, hand-parented weapons and wrapping finger presence. The test failed against the downward pose and passed against this revision. Rendered front, side, isometric and rear views were generated; front/side/isometric were visually inspected after the pose change. Background Blender is isolated from the user's open projects.

One neutral clay material; no image textures. Articulation markers are empties, not a completed skinned character rig. No attack animation, UV, final texture, GeckoLib cuboid conversion, runtime resource replacement or game/JAR test is claimed. The polygon design is a source study: the existing game's GeckoLib geometry path does not automatically accept this mesh. Visual approval and a deliberate compatible import strategy are needed before it replaces any runtime model.

References were inspected through an image search for Susanoo armor proportions. No downloaded third-party model, texture or image is included. All mesh shapes are locally authored; no third-party asset license is inferred.
