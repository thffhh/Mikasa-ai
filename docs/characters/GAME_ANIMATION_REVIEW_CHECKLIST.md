# Game-quality companion animation review checklist

This checklist is required before Mikasa or Eren is described as release-ready.

## Blender authoring review
- [ ] Inspect front, profile, three-quarter and rear silhouettes at gameplay camera distance.
- [ ] Review topology around shoulders, elbows, wrists, hips, knees, neck, jaw and eyelids.
- [ ] Inspect weight paint while rotating every joint through its full range.
- [ ] Confirm feet remain planted during idle, walk starts/stops and turns.
- [ ] Review all 17 exported animation clips in Blender's Action/NLA editor.
- [ ] Check loop seams on Idle_Breathing and Walk; no visible pose pop at the loop boundary.
- [ ] Check transition poses between Idle, Listening, Thinking, Speaking and gestures.
- [ ] Verify eye bones aim independently and do not detach from eyelids.
- [ ] Verify all eight facial morphs deform the intended regions without collapsing the face.
- [ ] Add secondary hair motion and cloth follow-through only after the primary rig is stable.
- [ ] Review wardrobe deformation on every animation, not only the neutral pose.

## Runtime review
- [ ] Blend idle under gestures and return to idle without snapping.
- [ ] Drive attention with eye/head aim targets; camera access remains optional.
- [ ] Blend facial emotion and visemes without conflicting weights.
- [ ] Pause animation when the companion view is hidden or the app is backgrounded.
- [ ] Use reduced bone updates, texture sizes and render resolution on low-end devices.
- [ ] Measure frame pacing, memory, startup time, thermal behavior and battery use on Android 11 hardware.

## Release gate
A successful GLB structural validator proves only that the file contains the expected skeleton, skin weights, morph targets and animation clips. It does not prove visual quality, deformation quality, natural timing, wardrobe fit or target-device performance. Those require visual review and device testing.
