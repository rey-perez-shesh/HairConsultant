# Wig assets (Face AR)

Default try-on GLB (`WIG_ASSET` in ArTryOnOverlay.kt):

`Meshy_AI__buzzcut_texture.glb` — Boy Cut

Bundled 3D try-ons (`HairstyleArCatalog`):

- `Meshy_AI__buzzcut_texture.glb`   ← SHORT_STRAIGHT_0 "Boy Cut"
- `Meshy_AI_curtains.glb`           ← SHORT_STRAIGHT_1 "Curtains"
- `Meshy_AI_modern_pompadour.glb`   ← SHORT_STRAIGHT_7 "Modern Pompadour"
- `Meshy_AI_french crop.glb`        ← SHORT_STRAIGHT_9 "French Crop"
- `Meshy_AI_long_wavy.glb`          ← LONG_WAVY_1 "Long Wavy Hair"
- `Meshy_AI_shaggy_wolfcut.glb`     ← LONG_WAVY_7 "Shaggy Wolfcut"

A style with a DeepAR effect or GLB uploaded from the admin dashboard uses that file instead
(downloaded to `remote/<id>_v<version>`), so these bundled models are the offline fallback.

Not loaded by any code (only named in comments, or not at all):

- `Waves_AR_Prepared.glb` (named in ArTryOnOverlay / HairMaterialTint comments)
- `Meshy_AI_layered_hair_3k_tris_curtain_texture.glb` (same file as Meshy_AI_curtains.glb)
- `Meshy_AI_Long_Wavy_Hair_AR_texture.glb` (same file as Meshy_AI_long_wavy.glb)
- `Meshy_AI_Slicked_Back_texture.glb`
- `Meshy_AI__0823201911_texture.glb`
- `Meshy_AI_Layered_Brunette_Hair_0822091245_generate.glb`
- `wavy_black_wig.glb`

## Live 3D AR pipeline

1. Tap a hairstyle → previous ModelNode is disposed; only the selected GLB loads.
2. Transparent SceneView draws the wig over the live camera.
3. MediaPipe → HeadPoseEstimator → ModelNode (+ per-asset local fit).
4. Boy Cut / Curtains: face cutout disabled (real camera face stays visible).

Logcat tag: `ArTryOnOverlay`
