# Simple UV-first Susanoo — design preview

User direction: simple head/chest/arms/legs/joints first, ImageGen art assigned to those UV regions, then two swords and GeckoLib sword-swing animations in Blockbench. This folder is a new design path, not an accepted version of the rejected Blender v2 prototypes. Runtime files have not been replaced.

## Layout

One texture atlas with sixteen deliberately separated regions. Their sizes and placement are in uv-layout.json and the labeled guide PNG. Actual painted rectangles are measured from the output image in uv-layout-painted.json; use that map rather than assuming ImageGen returned the requested pixel resolution.

Rows:
1. Head front, head back, chest front, chest back.
2. Shoulder, upper arm, forearm, closed hand.
3. Waist front, waist back, thigh, knee.
4. Shin, foot, joint, chakra sword blade surface.

Left and right limb textures may be deliberately shared/mirrored. Head front is never mapped onto side/back faces. The sword material may be shared by both blades; each sword still needs its own model geometry and wrist-parented bone.

## Intended next implementation after design review

- Small cuboid/tapered-plate model using the existing GeckoLib pipeline, not arbitrary Blender meshes or high-poly sculpting. Keep torso, shoulders/elbows, hips/knees and wrists as separately articulated bones.
- Two swords, one parented to each hand so they stay attached throughout motion.
- Left slash, right slash and combined cross slash; short anticipation, contact and recovery. Swords must not pass through their own torso during the approved motion range.
- Open in Blockbench, inspect front/back/side, UV placement and moving sword poses, then export editable .bbmodel, GeckoLib .geo.json/.animation.json and original texture PNG.
- Preview/model export is separate from gameplay damage integration. Existing punch/collision code must not silently be treated as a sword hit volume.

## Current status — curved revision, 2026-10-20

User requested more physical curvature after rejecting the first flat model. The current editable source and GeckoLib exports have 97 cuboids on 16 articulated bones. This is a faceted Minecraft-compatible curve treatment, not smooth high-poly mesh geometry.

- Seven tangent shoulder panels on each side, continuous shoulder joint underneath.
- Seven curved chest facets, three abdominal lamellae, flared hip guards.
- Five curved bracer facets on each arm; rounded crown bands, projecting cheeks/nose and connected tapering horns.
- Two independently wrist-parented shallow curved blades, grip/guard/blade/tip geometry, outward neutral stance.
- Authored idle, walk, left slash, right slash and cross slash clips.
- Original accepted ImageGen atlas preserved unmodified; continuous front artwork is cropped across adjacent curved panels, not repeated on every strip. Shared limb/joint UVs are intentional.

`build_model.cjs` generates the editable `.bbmodel`, `.geo.json` and `.animation.json` together. The editable coordinate conversion follows the locally installed Blockbench 5.2.2 Bedrock codec: reflect X positions, negate Euler X/Y, and reverse top/bottom UV endpoints. Runtime animations also negate editable X/Y keyframes. A regression test checks this conversion.

Validation performed:

- `node test_model.cjs`: physical chest/shoulder/blade facets, positive sizes, atlas bounds, both swords bound to their hands, distinct animations, editable/export count and coordinate parity.
- `node test_motion.cjs`: 743 sampled poses at 120 Hz, oriented-box SAT; zero blade intersections with head/chest/pelvis/legs/shins. This is sampled geometry validation, not a proof at every real-valued time or a gameplay hitbox test.
- Six 1000×1100 renders of the exported geometry: front/back/side/isometric/left-contact/cross-contact. Inspected the actual renders. First-pass detached horns and inward blades were corrected.
- 36 rendered frames of cross slash for `review-motion.gif`.

The initial flat model was loaded in Blockbench (31 cubes, 16 groups, no model errors). The curved revision has NOT been reloaded or played in the live Blockbench UI: user stopped remote control and the revision was rendered in a separate background Blender process instead. Existing open Blender projects were not touched.

Runtime mod resources, gameplay collision, six-stage assignment, JAR and Minecraft integration have NOT been changed by this source-asset revision. Do not describe these preview exports as tested in game. `before-curves-*` preserves the previous source bytes.

## Provenance and prompt specification

Built-in ImageGen edit mode, 2026-10-20. Input: uv-guide.png. Original generated image: C:/Users/Said/.codex/generated_images/019fe6d5-12ec-7451-8aed-28caa55905df/exec-16a1c66d-348c-4d47-8060-0bbf3aed9e2b.png. Original PNG copied to this folder without resampling.

Prompt: edit the exact square template into a flat diffuse purple Susanoo armor atlas. Preserve all sixteen rectangular island positions and proportions and the dark charcoal background. Remove all labels, numbers and outlines. Paint front-facing tengu mask on head-front, matching helmet back, chest front/back, layered shoulder, vertical upper arm/bracer, gauntlet bands, front/back lamellar waist, thigh, knee, shin, foot, flexible chakra joint and uninterrupted lavender chakra blade material. Use restrained cel-shaded violet/lavender, readable large surfaces and no perspective, scene shadows, gold, watermark, text or full-body/part thumbnails. Each painted region is intended to texture physical geometry, not substitute for geometry. The exact island coordinates were supplied from uv-layout.json.
