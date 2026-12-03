# Virtual Wardrobe & Outfit Fitting

## Included authoring pipeline
- `tools/blender/generate_wardrobe.py` creates original Scout Uniform and Night Casual outfit GLBs.
- Outfit assets use the companion skeleton's bone names and bind-space dimensions.
- `catalog.json` records compatible characters, categories, fit profile and safe-import requirements.
- CI generates GLBs as artifacts; the assets are authored procedurally and do not download third-party meshes.

## Runtime integration in Character Studio
- Character Studio exposes Scout Uniform, Night Casual and Original Outfit controls when the bundled GLBs are present.
- The Three.js viewer loads an outfit GLB through AndroidX WebViewAssetLoader, maps outfit bones to the active companion bones by exact name, and rebinds each skinned mesh to the character skeleton. Existing character animation clips continue driving the shared bones.
- Switching outfits removes the previous garment group and disposes its mesh geometry/materials. Only one outfit is active at a time to bound memory on Android 11.

## Runtime contract for future imports
1. Build a bone-name map from the active companion GLB.
2. Load an outfit GLB, validate required bone names and skinned meshes.
3. Rebind outfit SkinnedMeshes to the active companion skeleton by bone name and bind matrices; preserve the character's animation mixer.
4. Dispose the old outfit's geometry/materials before switching to keep memory bounded.
5. Persist outfit ID and palette locally. Do not execute imported scripts or fetch external textures.

## Planned fit workflow
- Import GLB/GLTF from device storage or Admin Character Studio.
- Validate rig identity, required bones, scale, bounds and skin weights.
- Preview clipping around shoulders, waist, knees and boots.
- 2D clothing photo/design conversion can create only a draft garment mesh; it must be reviewed and rigged before use. A single image cannot guarantee accurate 3D reconstruction.
- Outfit slots: top, bottom, outerwear, footwear, scarf and accessories. Support layering only when explicitly enabled.

## Cloth movement
Current generated outfits use lightweight skinned deformation. Full cloth simulation is an optional future High-graphics feature; it is disabled in Low mode and must be capped on entry-level devices.

## Acceptance checks
- Both GLBs contain skinned meshes and expected skeleton names.
- Character animations deform clothing with the same skeleton.
- Outfit switching removes prior meshes and disposes resources.
- Import rejects missing bones, external resource URIs and files above 20 MB.


## CI artifact note
The GitHub Actions Blender pipeline generates the original companion and wardrobe GLBs from the checked-in authoring scripts, validates the GLB structure, and commits the generated files back to the feature branch. The structural validator confirms the expected bone names and skinned-mesh structure; it does not certify visual garment fit or device performance.
