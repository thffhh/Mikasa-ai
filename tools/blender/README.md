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

## Honest quality note

These are **procedural stylized 3D prototypes**, not final hand-sculpted production characters. They are genuine 3D meshes with a skeleton, animation clips and facial morph targets, but require visual/art review, weight/rig validation, facial-shape refinement, and actual Android device testing before being treated as release-ready. Do not present a prototype as a finished hero character.

Keep the editable Blender source and generated GLB provenance with each release. Only publish the GLB after validating its rig, animation clips, morph targets, performance, and original-asset status.
