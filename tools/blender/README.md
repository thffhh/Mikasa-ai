# Original Mikasa & Eren 3D asset source

This folder contains the procedural Blender authoring source for the first original Mikasa and Eren 3D prototypes.

## Generate

The repository workflow **Generate Original 3D Companion Models** runs Blender in GitHub Actions and publishes the resulting GLB files as a downloadable workflow artifact.

To run locally with Blender 4.x:

```bash
blender --background --python tools/blender/generate_original_companions.py -- --output-dir build/characters
```

Outputs:

- `build/characters/mikasa.glb`
- `build/characters/eren.glb`

## What the generator authors

- Original mesh geometry, materials, hair and outfit details.
- Humanoid armature with named body bones.
- Face mesh morph targets for blinking, smile/frown, jaw opening and vowel-like mouth shapes.
- Armature animation actions for idle, listening, thinking, speaking, happy, sad, surprised, wave, nod, walk and sleep.

No character mesh, texture, animation or model file is downloaded from the internet.

## Original art direction

See [`docs/characters/ORIGINAL_CHARACTER_DESIGN.md`](../../docs/characters/ORIGINAL_CHARACTER_DESIGN.md) for the distinct Mikasa and Eren visual bibles. The generator adds layered anime eyes and catchlights, strand geometry, tailored costume panels, and unique persona accessories. The Sketchfab embeds supplied by the owner are references only; their files are not used.

## Honest quality note

These are **procedural stylized 3D prototypes**, not final hand-sculpted production characters. They are genuine 3D meshes with a skeleton, animation clips and facial morph targets, but require visual/art review, weight/rig validation, facial-shape refinement, and actual Android device testing before being treated as release-ready. Do not present a prototype as a finished hero character.

Keep the editable Blender source and generated GLB provenance with each release. Only publish the GLB after validating its rig, animation clips, morph targets, performance, and original-asset status.


## Latest CI validation

The first successful GitHub Actions generation run (run `47172476996`) produced and bundled both original GLB prototypes into `app/src/main/assets/characters/`.

Structural validation passed for each model:
- 1 glTF skin/skeleton.
- 44 mesh primitives.
- 8 facial morph targets.
- 11 named animation clips.
- Mikasa: approximately 2.5 MB; SHA-256 `2234425a528099521bc05943cb151a383c5d2f8f587d3e1da38814802d8801a0`.
- Eren: approximately 2.6 MB; SHA-256 `5a8ab88498fcb29134a186f07ceaa1799ece4c5f3cc3ba5dcdd12a170ffc7a49`.

This is structural validation only. It does not replace visual review, animation-quality review, or testing on the actual Android device.
