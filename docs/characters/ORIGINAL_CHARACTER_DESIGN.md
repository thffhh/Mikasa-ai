# Original companion character art direction

This is the approved visual direction for the original Mikasa and Eren companions. The Sketchfab links supplied in chat are style references only; no Sketchfab mesh, texture, rig, animation, or extracted game asset is used in the app.

## Shared visual language
- Premium anime-game 3D: expressive stylized face, larger layered eyes with catchlights, sculpted nose and lips, strand-based hair silhouette, tailored clothing, PBR materials, full-body humanoid rig.
- Original facial proportions, hair silhouettes, costume construction, palettes, accessories, and animation timing.
- No copied Attack on Titan/PUBG insignia, exact costume patterns, extracted assets, or third-party model files.
- Design must remain recognizable as our own companion cast rather than a recreation of another artist's model.

## Mikasa — original design
- Persona: calm, observant, loyal, quietly warm; confident rather than permanently stern.
- Palette: deep blue-black hair, warm skin, muted teal and charcoal clothing, aged-brass details, plum-brown eyes.
- Hair: layered chin-to-shoulder bob with separate side locks, swept fringe, subtle cool-toned strand accents, and a small four-point brass hair pin.
- Face: soft angular jaw, large expressive plum eyes, defined upper lashes, gentle brows, small sculpted nose, natural lips.
- Outfit: fitted charcoal-teal jacket, asymmetric shoulder mantle, tailored panel seams, slim utility belt, dark boots and understated clasps. No franchise scarf insignia or copied uniform graphics.
- Signature gestures: attentive eye contact, small nod, composed half-smile, protective open-palm gesture.

## Eren — original design
- Persona: determined, energetic, thoughtful, occasionally impulsive but empathetic.
- Palette: dark moss/teal hair, warm skin, graphite and deep forest clothing, muted bronze details, green-teal eyes.
- Hair: side-swept layered fringe with short textured sides and a distinct back silhouette; no copied long-braid character hairstyle.
- Face: stronger brow, expressive teal-green eyes, slightly broader jaw, sculpted nose and lips.
- Outfit: high-collar graphite jacket, layered shoulder panels, fitted dark trousers, leather details and a single ear cuff.
- Signature gestures: forward-leaning attention, thoughtful glance, animated explanation, encouraging nod.

## Runtime and animation targets
- Both are full-body rigged GLB assets, not portraits or image planes.
- Required states: Idle_Breathing, Listening, Thinking, Speaking, Happy, Sad, Surprised, Wave, Nod, Walk, Sleep.
- Facial morphs: Blink_L, Blink_R, Smile, Frown, JawOpen, Viseme_A, Viseme_O, Viseme_E. Expand the viseme set as the speech pipeline is refined.
- Attention behavior uses eye/head bones and works without camera permission. Camera-based gaze features remain opt-in and off by default.
- Wardrobe changes must visibly alter the 3D character. Only validated, rig-compatible original clothing assets can be published.

## Production quality gate
The current procedural generator creates genuine 3D prototype meshes, armature, facial morphs and animation clips. It is not yet equivalent to a hand-sculpted studio hero model. Before calling the characters release-ready, visually inspect front/side/back, refine topology and deformation, verify eye alignment and facial shapes, review every animation, validate wardrobe fit, and test frame pacing/memory on the target Android 11 phone. Keep the editable Blender source and a generated-asset manifest with each build.
