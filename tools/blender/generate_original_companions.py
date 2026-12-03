# Original procedural companion authoring source.
"""
Generate original, procedural Mikasa/Eren 3D companion prototypes.
Run with Blender 4.x:
  blender --background --python tools/blender/generate_original_companions.py -- --output-dir build/characters

All geometry, materials, rigging, morph targets and animation clips are authored by this script.
No external character meshes, textures, or model downloads are used.
The output is a stylized production prototype, not a finished hand-sculpted hero asset.
"""
import bpy
import math
import os
import sys
from mathutils import Vector

def args_after_separator():
    args = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    out = "build/characters"
    for i, arg in enumerate(args):
        if arg == "--output-dir" and i + 1 < len(args):
            out = args[i + 1]
    return os.path.abspath(out)

def clear_scene():
    bpy.ops.object.select_all(action="SELECT")
    bpy.ops.object.delete(use_global=False)
    for datablocks in (bpy.data.meshes, bpy.data.curves, bpy.data.materials, bpy.data.armatures, bpy.data.actions):
        for block in list(datablocks):
            if block.users == 0:
                datablocks.remove(block)

def material(name, color, metallic=0.0, roughness=0.58):
    mat = bpy.data.materials.new(name)
    mat.diffuse_color = (*color, 1.0)
    mat.use_nodes = True
    bsdf = mat.node_tree.nodes.get("Principled BSDF")
    bsdf.inputs["Base Color"].default_value = (*color, 1.0)
    bsdf.inputs["Metallic"].default_value = metallic
    bsdf.inputs["Roughness"].default_value = roughness
    return mat

def apply_object_transform(obj):
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    obj.select_set(False)

def add_weighted(obj, armature, bone_name, mat):
    if mat:
        obj.data.materials.append(mat)
    group = obj.vertex_groups.new(name=bone_name)
    if obj.data.vertices:
        group.add([v.index for v in obj.data.vertices], 1.0, "REPLACE")
    obj.parent = armature
    mod = obj.modifiers.new("CompanionRig", "ARMATURE")
    mod.object = armature
    obj.select_set(False)
    return obj

def sphere(name, location, scale, mat, armature, bone, segments=24, rings=16):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=segments, ring_count=rings, location=location)
    obj = bpy.context.object
    obj.name = name
    obj.scale = scale
    apply_object_transform(obj)
    return add_weighted(obj, armature, bone, mat)

def capsule(name, start, end, radius, mat, armature, bone, segments=16):
    a, b = Vector(start), Vector(end)
    direction = b - a
    mid = (a + b) * 0.5
    bpy.ops.mesh.primitive_uv_sphere_add(segments=segments, ring_count=12, location=mid)
    obj = bpy.context.object
    obj.name = name
    obj.scale = (radius, radius, direction.length * 0.62 + radius)
    obj.rotation_mode = "QUATERNION"
    obj.rotation_quaternion = Vector((0, 0, 1)).rotation_difference(direction.normalized())
    apply_object_transform(obj)
    return add_weighted(obj, armature, bone, mat)

def loft(name, rings, mat, armature, bone, sides=24):
    verts, faces = [], []
    for z, rx, ry in rings:
        for j in range(sides):
            angle = (j / sides) * math.tau
            verts.append((math.cos(angle) * rx, math.sin(angle) * ry, z))
    for ring in range(len(rings) - 1):
        for j in range(sides):
            a = ring * sides + j
            b = ring * sides + (j + 1) % sides
            c = (ring + 1) * sides + (j + 1) % sides
            d = (ring + 1) * sides + j
            faces.append((a, b, c, d))
    faces.append(tuple(range(sides - 1, -1, -1)))
    last = (len(rings) - 1) * sides
    faces.append(tuple(last + j for j in range(sides)))
    mesh = bpy.data.meshes.new(name + "Mesh")
    mesh.from_pydata(verts, [], faces)
    mesh.materials.append(mat)
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    for poly in mesh.polygons:
        poly.use_smooth = True
    return add_weighted(obj, armature, bone, mat)

def curve_line(name, points, bevel, mat, armature, bone):
    curve = bpy.data.curves.new(name + "Curve", "CURVE")
    curve.dimensions = "3D"
    curve.bevel_depth = bevel
    curve.bevel_resolution = 3
    spline = curve.splines.new("BEZIER")
    spline.bezier_points.add(len(points) - 1)
    for p, co in zip(spline.bezier_points, points):
        p.co = co
        p.handle_left_type = "AUTO"
        p.handle_right_type = "AUTO"
    obj = bpy.data.objects.new(name, curve)
    bpy.context.collection.objects.link(obj)
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    bpy.ops.object.convert(target="MESH")
    obj = bpy.context.object
    obj.name = name
    return add_weighted(obj, armature, bone, mat)

def build_rig():
    arm_data = bpy.data.armatures.new("CompanionSkeleton")
    arm = bpy.data.objects.new("CompanionRig", arm_data)
    bpy.context.collection.objects.link(arm)
    bpy.context.view_layer.objects.active = arm
    arm.select_set(True)
    bpy.ops.object.mode_set(mode="EDIT")
    bones = {
        "root": ((0, 0, 0.0), (0, 0, 0.92), None),
        "spine": ((0, 0, 0.88), (0, 0, 1.28), "root"),
        "chest": ((0, 0, 1.25), (0, 0, 1.58), "spine"),
        "neck": ((0, 0, 1.56), (0, 0, 1.72), "chest"),
        "head": ((0, 0, 1.70), (0, 0, 2.04), "neck"),
        "eye.L": ((0.078, -0.14, 1.91), (0.078, -0.20, 1.91), "head"),
        "eye.R": ((-0.078, -0.14, 1.91), (-0.078, -0.20, 1.91), "head"),
        "upper_arm.L": ((0.19, 0, 1.51), (0.40, 0, 1.25), "chest"),
        "forearm.L": ((0.40, 0, 1.25), (0.46, -0.01, 0.99), "upper_arm.L"),
        "hand.L": ((0.46, -0.01, 0.99), (0.48, -0.03, 0.88), "forearm.L"),
        "upper_arm.R": ((-0.19, 0, 1.51), (-0.40, 0, 1.25), "chest"),
        "forearm.R": ((-0.40, 0, 1.25), (-0.46, -0.01, 0.99), "upper_arm.R"),
        "hand.R": ((-0.46, -0.01, 0.99), (-0.48, -0.03, 0.88), "forearm.R"),
        "thigh.L": ((0.12, 0, 0.94), (0.14, 0, 0.54), "root"),
        "shin.L": ((0.14, 0, 0.54), (0.14, 0, 0.16), "thigh.L"),
        "foot.L": ((0.14, 0, 0.16), (0.14, -0.16, 0.08), "shin.L"),
        "thigh.R": ((-0.12, 0, 0.94), (-0.14, 0, 0.54), "root"),
        "shin.R": ((-0.14, 0, 0.54), (-0.14, 0, 0.16), "thigh.R"),
        "foot.R": ((-0.14, 0, 0.16), (-0.14, -0.16, 0.08), "shin.R"),
    }
    for name, (head, tail, parent) in bones.items():
        bone = arm_data.edit_bones.new(name)
        bone.head = head
        bone.tail = tail
        if parent:
            bone.parent = arm_data.edit_bones[parent]
            bone.use_connect = (Vector(head) - Vector(bone.parent.tail)).length < 0.001
    bpy.ops.object.mode_set(mode="OBJECT")
    arm.select_set(False)
    return arm

def animate_bone(arm, bone, frame, rotation=None, location=None):
    pose = arm.pose.bones[bone]
    pose.rotation_mode = "XYZ"
    if rotation is not None:
        pose.rotation_euler = rotation
        pose.keyframe_insert(data_path="rotation_euler", frame=frame, group=bone)
    if location is not None:
        pose.location = location
        pose.keyframe_insert(data_path="location", frame=frame, group=bone)

def add_action(arm, name, keys, frame_end=48):
    bpy.context.view_layer.objects.active = arm
    arm.animation_data_create()
    action = bpy.data.actions.new(name)
    arm.animation_data.action = action
    for frame, bone_values in keys:
        for bone, rotation in bone_values.items():
            animate_bone(arm, bone, frame, rotation=rotation)
    for fc in action.fcurves:
        for key in fc.keyframe_points:
            key.interpolation = "BEZIER"
    track = arm.animation_data.nla_tracks.new()
    track.name = name
    strip = track.strips.new(name, 1, action)
    strip.frame_end = frame_end
    arm.animation_data.action = None

def anime_head_mesh(name, mat, armature):
    """Create a tapered, softly sculpted anime head silhouette from authored quad rings."""
    # z, half-width, half-depth, front/back centre offset. Forward faces -Y.
    profile = [
        (1.605, 0.018, 0.025, 0.012),
        (1.625, 0.075, 0.072, 0.006),
        (1.665, 0.112, 0.102, 0.000),
        (1.715, 0.151, 0.130, 0.000),
        (1.775, 0.178, 0.148, 0.000),
        (1.845, 0.194, 0.160, 0.004),
        (1.920, 0.198, 0.160, 0.008),
        (1.990, 0.180, 0.145, 0.012),
        (2.055, 0.130, 0.112, 0.016),
        (2.090, 0.020, 0.025, 0.016),
    ]
    sides = 40
    verts, faces = [], []
    for z, rx, ry, cy in profile:
        for i in range(sides):
            a = math.tau * i / sides
            verts.append((math.cos(a) * rx, cy - math.sin(a) * ry, z))
    for ring in range(len(profile) - 1):
        for i in range(sides):
            a = ring * sides + i
            b = ring * sides + (i + 1) % sides
            faces.append((a, b, b + sides, a + sides))
    faces.append(tuple(range(sides - 1, -1, -1)))
    last = (len(profile) - 1) * sides
    faces.append(tuple(last + i for i in range(sides)))
    mesh = bpy.data.meshes.new(name + "Mesh")
    mesh.from_pydata(verts, [], faces)
    mesh.materials.append(mat)
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    for poly in mesh.polygons:
        poly.use_smooth = True
    # The quad rings are deliberately dense enough for a smooth silhouette. Do not leave a
    # Subdivision modifier on this mesh: Blender's glTF exporter cannot reliably preserve
    # shape keys when export_apply evaluates a modifier stack. Facial morphs are a release gate.
    # Keep the mesh unwrapped so facial shape keys can be authored before armature binding.
    return obj

def build_character(name, palette):
    clear_scene()
    skin = material(name + "_Skin", palette["skin"], roughness=0.72)
    hair = material(name + "_Hair", palette["hair"], metallic=0.02, roughness=0.34)
    cloth = material(name + "_Outfit", palette["cloth"], roughness=0.66)
    accent = material(name + "_Trim", palette["accent"], metallic=0.22, roughness=0.38)
    eye_white = material(name + "_EyeWhite", (0.96, 0.94, 0.90), roughness=0.25)
    iris = material(name + "_Iris", palette["iris"], metallic=0.05, roughness=0.24)
    pupil = material(name + "_Pupil", (0.018, 0.014, 0.025), roughness=0.2)
    mouth_mat = material(name + "_Mouth", (0.22, 0.055, 0.075), roughness=0.6)
    boot = material(name + "_Boot", (0.055, 0.065, 0.09), metallic=0.12)

    arm = build_rig()

    # Tailored torso and waist are curved loft meshes, not UI cards or primitive boxes.
    loft(name + "_JacketTorso", [
        (0.98, 0.19, 0.115), (1.08, 0.22, 0.13), (1.30, 0.25, 0.135),
        (1.48, 0.29, 0.14), (1.58, 0.22, 0.12)
    ], cloth, arm, "chest")
    loft(name + "_Waist", [(0.88, 0.18, 0.12), (0.98, 0.20, 0.12), (1.08, 0.20, 0.12)], accent, arm, "spine")
    sphere(name + "_Neck", (0, 0, 1.66), (0.075, 0.075, 0.13), skin, arm, "neck")
    head = anime_head_mesh(name + "_SculptedAnimeFace", skin, arm)

    # Face shape keys are exported as glTF morph targets.
    head.shape_key_add(name="Basis")
    for key_name in ("Blink_L", "Blink_R", "Smile", "Frown", "JawOpen", "Viseme_A", "Viseme_O", "Viseme_E"):
        head.shape_key_add(name=key_name)
    basis = head.data.shape_keys.key_blocks["Basis"]
    for key_name in ("Blink_L", "Blink_R"):
        block = head.data.shape_keys.key_blocks[key_name]
        side = 1 if key_name.endswith("L") else -1
        for idx, vert in enumerate(basis.data):
            x, y, z = vert.co
            if abs(x - side * 0.078) < 0.065 and y < -0.105 and 0.015 < z < 0.105:
                block.data[idx].co.z -= 0.018
    for key_name, delta in (("Smile", 0.012), ("Frown", -0.010)):
        block = head.data.shape_keys.key_blocks[key_name]
        for idx, vert in enumerate(basis.data):
            x, y, z = vert.co
            if abs(x) < 0.105 and y < -0.125 and -0.03 < z < 0.015:
                block.data[idx].co.z += delta
    for key_name, amount in (("JawOpen", -0.045), ("Viseme_A", -0.052), ("Viseme_O", -0.032), ("Viseme_E", -0.018)):
        block = head.data.shape_keys.key_blocks[key_name]
        for idx, vert in enumerate(basis.data):
            x, y, z = vert.co
            if abs(x) < 0.09 and y < -0.11 and z < -0.015:
                block.data[idx].co.z += amount
                if key_name in ("Viseme_O", "Viseme_A"):
                    block.data[idx].co.y -= 0.008

    # Sculpted facial structure: cheek volume, chin transition and subtle nose/philtrum accents.
    for side, label in ((1, "L"), (-1, "R")):
        sphere(name + "_Cheek_" + label, (side * 0.112, -0.115, 1.785), (0.066, 0.035, 0.052), skin, arm, "head", 20, 14)
        sphere(name + "_Nostril_" + label, (side * 0.014, -0.199, 1.810), (0.006, 0.004, 0.004), mouth_mat, arm, "head", 10, 8)
    curve_line(name + "_Philtrum", [(0, -0.179, 1.805), (0, -0.181, 1.792)], 0.0025, skin, arm, "head")
    # Add skinning after morph targets exist; glTF exports both skin and facial animation data.
    add_weighted(head, arm, "head", skin)
    # Eyes, irises, pupils and brows sit on the forward (-Y) face plane.
    for side, label in ((1, "L"), (-1, "R")):
        eye_bone = "eye." + label
        sphere(name + "_Eye_" + label, (side * 0.078, -0.153, 1.91), (0.045, 0.025, 0.027), eye_white, arm, eye_bone, 20, 12)
        sphere(name + "_Iris_" + label, (side * 0.078, -0.178, 1.91), (0.019, 0.012, 0.021), iris, arm, eye_bone, 16, 10)
        sphere(name + "_Pupil_" + label, (side * 0.078, -0.188, 1.91), (0.008, 0.007, 0.014), pupil, arm, eye_bone, 12, 8)
        curve_line(name + "_Brow_" + label,
                   [(side * 0.125, -0.158, 1.958), (side * 0.078, -0.17, 1.97), (side * 0.035, -0.158, 1.958)],
                   0.008, hair, arm, "head")
    curve_line(name + "_Mouth",
               [(-0.035, -0.164, 1.785), (0, -0.176, 1.778), (0.035, -0.164, 1.785)],
               0.0045, mouth_mat, arm, "head")
    # Additional authored facial landmarks improve the silhouette and readability.
    sphere(name + "_NoseBridge", (0, -0.158, 1.845), (0.025, 0.035, 0.060), skin, arm, "head", 20, 14)
    sphere(name + "_NoseTip", (0, -0.188, 1.815), (0.028, 0.022, 0.020), skin, arm, "head", 20, 12)
    for side, label in ((1, "L"), (-1, "R")):
        sphere(name + "_Ear_" + label, (side * 0.198, -0.005, 1.855), (0.035, 0.045, 0.072), skin, arm, "head", 18, 12)
        curve_line(name + "_LowerEyelid_" + label,
                   [(side * 0.125, -0.166, 1.895), (side * 0.078, -0.181, 1.879), (side * 0.032, -0.166, 1.895)],
                   0.004, skin, arm, "head")
    curve_line(name + "_LowerLip",
               [(-0.026, -0.169, 1.766), (0, -0.180, 1.760), (0.026, -0.169, 1.766)],
               0.0055, skin, arm, "head")

    # Original hair cap and layered locks; silhouette differs between the two personas.
    sphere(name + "_HairCap", (0, 0.015, 2.035), (0.214, 0.18, 0.13), hair, arm, "head", 32, 20)
    for idx, x in enumerate((-0.17, -0.105, -0.035, 0.04, 0.11, 0.17)):
        z = 1.99 - (0.025 if idx % 2 else 0.0)
        capsule(name + "_Fringe_" + str(idx), (x, -0.145, z), (x * 0.88, -0.16, 1.83 + (idx % 3) * 0.025),
                0.035 if idx in (0, 5) else 0.027, hair, arm, "head", 16)
    for side in (-1, 1):
        capsule(name + "_SideLock_" + str(side), (side * 0.18, 0.01, 1.98),
                (side * 0.17, -0.005, 1.69), 0.034, hair, arm, "head", 16)

    # Distinct original silhouettes and costume signatures for the two companions.
    if name == "Mikasa":
        # Fan-inspired signature: dark bob silhouette, separated side locks and red scarf.
        capsule(name + "_Ponytail", (0, 0.13, 2.00), (0.015, 0.30, 1.76), 0.075, hair, arm, "head", 20)
        capsule(name + "_ScarfTail", (-0.10, 0.10, 1.62), (-0.24, 0.22, 1.38), 0.040, accent, arm, "chest", 18)
        loft(name + "_ScarfCollar", [
            (1.55, 0.11, 0.10), (1.60, 0.145, 0.12), (1.67, 0.12, 0.105)
        ], accent, arm, "chest", 32)
        for idx, side in enumerate((-1, 1)):
            capsule(name + "_BobLayer_" + str(idx), (side * 0.16, 0.035, 1.91),
                    (side * 0.15, 0.02, 1.73), 0.040, hair, arm, "head", 18)
    else:
        # Fan-inspired long-haired Eren silhouette with a tied-back rear section.
        capsule(name + "_BackHair", (0, 0.12, 2.00), (0, 0.18, 1.67), 0.095, hair, arm, "head", 20)
        capsule(name + "_LongHairTail", (0, 0.17, 1.78), (0, 0.31, 1.48), 0.070, hair, arm, "head", 20)
        capsule(name + "_LongFringe", (0.02, -0.12, 1.98), (0.01, -0.17, 1.80), 0.045, hair, arm, "head", 20)
        for idx, side in enumerate((-1, 1)):
            capsule(name + "_TempleLock_" + str(idx), (side * 0.16, 0.015, 1.94),
                    (side * 0.13, -0.015, 1.72), 0.030, hair, arm, "head", 16)

    # Scout-inspired leather harness and brass fasteners add a recognizable uniform silhouette.
    harness = material(name + "_HarnessLeather", (0.075, 0.052, 0.038), metallic=0.04, roughness=0.48)
    buckle = material(name + "_HarnessMetal", (0.62, 0.48, 0.25), metallic=0.72, roughness=0.30)
    for side, label in ((1, "L"), (-1, "R")):
        curve_line(name + "_HarnessShoulder_" + label,
                   [(side * 0.20, -0.115, 1.55), (side * 0.13, -0.145, 1.40),
                    (side * 0.08, -0.145, 1.12), (side * 0.16, -0.12, 0.98)],
                   0.018, harness, arm, "chest")
        sphere(name + "_HarnessBuckle_" + label, (side * 0.12, -0.155, 1.25),
               (0.025, 0.012, 0.032), buckle, arm, "chest", 16, 10)
        sphere(name + "_JacketButton_" + label, (side * 0.045, -0.145, 1.38),
               (0.010, 0.008, 0.010), buckle, arm, "chest", 12, 8)

    # Arms, hands, legs, boots and tailored shoulder pieces.
    for side, label in ((1, "L"), (-1, "R")):
        capsule(name + "_UpperArm_" + label, (side * 0.22, 0, 1.50), (side * 0.39, 0, 1.27), 0.075, cloth, arm, "upper_arm." + label)
        sphere(name + "_Elbow_" + label, (side * 0.40, 0, 1.25), (0.062, 0.064, 0.064), accent, arm, "forearm." + label)
        capsule(name + "_Forearm_" + label, (side * 0.40, 0, 1.23), (side * 0.46, -0.01, 0.99), 0.052, cloth, arm, "forearm." + label)
        sphere(name + "_Hand_" + label, (side * 0.48, -0.025, 0.92), (0.045, 0.035, 0.075), skin, arm, "hand." + label)
        sphere(name + "_Shoulder_" + label, (side * 0.245, 0, 1.49), (0.12, 0.13, 0.095), accent, arm, "upper_arm." + label)
        capsule(name + "_Thigh_" + label, (side * 0.12, 0, 0.92), (side * 0.14, 0, 0.55), 0.095, cloth, arm, "thigh." + label)
        sphere(name + "_Knee_" + label, (side * 0.14, -0.005, 0.53), (0.075, 0.08, 0.07), accent, arm, "shin." + label)
        capsule(name + "_Shin_" + label, (side * 0.14, 0, 0.52), (side * 0.14, 0, 0.17), 0.062, cloth, arm, "shin." + label)
        sphere(name + "_Boot_" + label, (side * 0.14, -0.065, 0.105), (0.075, 0.14, 0.09), boot, arm, "foot." + label)

    # Collar, belt, and jacket piping add authored costume detail.
    curve_line(name + "_Collar", [(-0.10, -0.13, 1.55), (0, -0.15, 1.48), (0.10, -0.13, 1.55)], 0.012, accent, arm, "chest")
    curve_line(name + "_JacketSeam", [(0, -0.14, 1.45), (0, -0.145, 1.25), (0, -0.12, 1.05)], 0.004, accent, arm, "chest")

    # Original anime-grade polish: layered eye highlights, eyelid rims, hair strand ribbons,
    # costume panels and unique silhouette accents. These are authored meshes, not downloaded assets.
    highlight = material(name + "_EyeHighlight", (1.0, 0.98, 0.92), metallic=0.0, roughness=0.12)
    lash = material(name + "_Lash", palette["hair"], roughness=0.42)
    for side, label in ((1, "L"), (-1, "R")):
        # Larger stylized anime eyes with layered iris, pupil and two catchlights.
        sphere(name + "_AnimeEyeOuter_" + label, (side * 0.078, -0.160, 1.91), (0.050, 0.020, 0.034), eye_white, arm, "eye." + label, 24, 16)
        sphere(name + "_AnimeIris_" + label, (side * 0.078, -0.181, 1.91), (0.024, 0.012, 0.028), iris, arm, "eye." + label, 20, 14)
        sphere(name + "_AnimePupil_" + label, (side * 0.078, -0.192, 1.91), (0.010, 0.007, 0.018), pupil, arm, "eye." + label, 16, 10)
        sphere(name + "_EyeCatchlight_" + label, (side * 0.069, -0.199, 1.922), (0.006, 0.004, 0.008), highlight, arm, "eye." + label, 12, 8)
        sphere(name + "_EyeCatchlightSmall_" + label, (side * 0.087, -0.198, 1.900), (0.0035, 0.003, 0.0045), highlight, arm, "eye." + label, 10, 8)
        curve_line(name + "_UpperLash_" + label,
                   [(side * 0.128, -0.170, 1.916), (side * 0.078, -0.184, 1.947), (side * 0.030, -0.170, 1.916)],
                   0.0065, lash, arm, "head")
        # Individually modeled tapered-looking locks add a strand-based anime hair silhouette.
        for strand in range(3):
            x = side * (0.105 + strand * 0.025)
            capsule(name + "_HairStrand_" + label + "_" + str(strand),
                    (x, -0.105 + strand * 0.012, 2.075 - strand * 0.012),
                    (x * 0.84, -0.145, 1.88 - strand * 0.025),
                    0.012 + strand * 0.002, hair, arm, "head", 12)

    # Original layered costume design: asymmetric shoulder mantle, fitted panel seams,
    # decorative piping and small metal clasps. No franchise logos or copied insignia.
    mantle = material(name + "_Mantle", palette["mantle"], roughness=0.72)
    piping = material(name + "_Piping", palette["piping"], metallic=0.28, roughness=0.38)
    for side, label in ((1, "L"), (-1, "R")):
        capsule(name + "_ShoulderMantle_" + label,
                (side * 0.20, 0.025, 1.53), (side * 0.28, 0.045, 1.34),
                0.065, mantle, arm, "chest", 16)
        curve_line(name + "_TailoredPanel_" + label,
                   [(side * 0.13, -0.147, 1.42), (side * 0.16, -0.151, 1.24), (side * 0.12, -0.132, 1.04)],
                   0.0045, piping, arm, "chest")
        sphere(name + "_MantleClasp_" + label, (side * 0.205, -0.118, 1.49),
               (0.016, 0.010, 0.020), buckle, arm, "chest", 12, 8)

    # Persona-specific original accessories, deliberately distinct from the reference fan models.
    if name == "Mikasa":
        # Her new signature is a dark teal shoulder mantle and a small star-shaped hair pin.
        pin = material(name + "_HairPin", (0.78, 0.66, 0.40), metallic=0.68, roughness=0.25)
        sphere(name + "_HairPinCenter", (0.145, -0.125, 2.005), (0.018, 0.010, 0.018), pin, arm, "head", 12, 8)
        for idx in range(4):
            angle = idx * math.pi / 2
            sphere(name + "_HairPinRay_" + str(idx),
                   (0.145 + math.cos(angle) * 0.022, -0.126, 2.005 + math.sin(angle) * 0.022),
                   (0.006, 0.006, 0.012), pin, arm, "head", 10, 8)
    else:
        # Eren's new signature is a high-collar jacket, layered side-swept fringe and ear cuff.
        collar = material(name + "_HighCollar", (0.10, 0.16, 0.17), metallic=0.05, roughness=0.62)
        loft(name + "_HighCollar", [(1.55, 0.105, 0.105), (1.62, 0.12, 0.11), (1.68, 0.095, 0.09)], collar, arm, "chest", 28)
        sphere(name + "_EarCuff", (-0.202, -0.025, 1.86), (0.012, 0.018, 0.025), buckle, arm, "head", 12, 8)

    # Animation clips. These are genuine armature actions exported as glTF animations.
    add_action(arm, "Idle_Breathing", [
        (1, {"chest": (0, 0, 0), "head": (0, 0, 0)}),
        (24, {"chest": (-0.025, 0, 0), "head": (0, 0.012, 0)}),
        (48, {"chest": (0, 0, 0), "head": (0, 0, 0)})
    ])
    add_action(arm, "Listening", [
        (1, {"head": (0, 0, 0)}), (24, {"head": (0.035, 0.03, 0)}), (48, {"head": (0, 0, 0)})
    ])
    add_action(arm, "Thinking", [
        (1, {"head": (0, 0, 0)}), (24, {"head": (0.10, 0.08, 0.04)}), (48, {"head": (0.06, 0.04, 0)})
    ])
    add_action(arm, "Speaking", [
        (1, {"head": (0, 0, 0)}), (12, {"head": (0.015, 0, 0)}),
        (24, {"head": (-0.01, 0, 0)}), (36, {"head": (0.012, 0, 0)}), (48, {"head": (0, 0, 0)})
    ])
    add_action(arm, "Happy", [
        (1, {"head": (0, 0, 0), "chest": (0, 0, 0)}),
        (24, {"head": (-0.04, 0, 0), "chest": (-0.02, 0, 0)}),
        (48, {"head": (0, 0, 0), "chest": (0, 0, 0)})
    ])
    add_action(arm, "Sad", [
        (1, {"head": (0, 0, 0)}), (24, {"head": (0.12, 0, -0.04)}), (48, {"head": (0, 0, 0)})
    ])
    add_action(arm, "Surprised", [
        (1, {"head": (0, 0, 0)}), (12, {"head": (-0.08, 0, 0)}), (48, {"head": (0, 0, 0)})
    ])
    add_action(arm, "Wave", [
        (1, {"upper_arm.L": (0, 0, 0), "forearm.L": (0, 0, 0)}),
        (12, {"upper_arm.L": (0, 0, -0.8), "forearm.L": (0, 0, -0.5)}),
        (24, {"upper_arm.L": (0, 0, -0.9), "forearm.L": (0, 0, -0.9)}),
        (36, {"upper_arm.L": (0, 0, -0.7), "forearm.L": (0, 0, -0.4)}),
        (48, {"upper_arm.L": (0, 0, 0), "forearm.L": (0, 0, 0)})
    ])
    add_action(arm, "Nod", [
        (1, {"head": (0, 0, 0)}), (12, {"head": (-0.16, 0, 0)}),
        (24, {"head": (0.06, 0, 0)}), (36, {"head": (-0.10, 0, 0)}), (48, {"head": (0, 0, 0)})
    ])
    add_action(arm, "Walk", [
        (1, {"thigh.L": (0.35, 0, 0), "thigh.R": (-0.35, 0, 0)}),
        (13, {"thigh.L": (-0.35, 0, 0), "thigh.R": (0.35, 0, 0)}),
        (25, {"thigh.L": (0.35, 0, 0), "thigh.R": (-0.35, 0, 0)}),
        (37, {"thigh.L": (-0.35, 0, 0), "thigh.R": (0.35, 0, 0)}),
        (49, {"thigh.L": (0.35, 0, 0), "thigh.R": (-0.35, 0, 0)})
    ], 49)
    add_action(arm, "Sleep", [
        (1, {"head": (0, 0, 0), "chest": (0, 0, 0)}),
        (48, {"head": (0.22, 0, 0.10), "chest": (0.04, 0, 0)})
    ])
    # Additional game-style companion gestures: small readable movements rather than
    # exaggerated single-bone rotations. Runtime can blend these with Idle_Breathing.
    add_action(arm, "LookAround", [
        (1, {"head": (0, 0, 0), "neck": (0, 0, 0)}),
        (12, {"head": (0, 0.18, 0), "neck": (0, 0.05, 0)}),
        (24, {"head": (0, -0.20, 0), "neck": (0, -0.05, 0)}),
        (36, {"head": (0, 0.10, 0), "neck": (0, 0.025, 0)}),
        (48, {"head": (0, 0, 0), "neck": (0, 0, 0)})
    ])
    add_action(arm, "Confident", [
        (1, {"chest": (0, 0, 0), "head": (0, 0, 0)}),
        (16, {"chest": (-0.045, 0, 0), "head": (-0.035, 0, 0)}),
        (32, {"chest": (-0.035, 0, 0), "head": (-0.025, 0, 0)}),
        (48, {"chest": (0, 0, 0), "head": (0, 0, 0)})
    ])
    add_action(arm, "Concerned", [
        (1, {"head": (0, 0, 0), "chest": (0, 0, 0)}),
        (18, {"head": (0.09, 0.035, 0), "chest": (0.025, 0, 0)}),
        (36, {"head": (0.07, 0.02, 0), "chest": (0.015, 0, 0)}),
        (48, {"head": (0, 0, 0), "chest": (0, 0, 0)})
    ])
    add_action(arm, "Explain", [
        (1, {"upper_arm.R": (0, 0, 0), "forearm.R": (0, 0, 0), "head": (0, 0, 0)}),
        (14, {"upper_arm.R": (0, 0, 0.42), "forearm.R": (0, 0, -0.25), "head": (-0.025, 0, 0)}),
        (28, {"upper_arm.R": (0, 0, 0.18), "forearm.R": (0, 0, -0.48), "head": (0.02, 0, 0)}),
        (40, {"upper_arm.R": (0, 0, 0.35), "forearm.R": (0, 0, -0.20), "head": (0, 0, 0)}),
        (48, {"upper_arm.R": (0, 0, 0), "forearm.R": (0, 0, 0), "head": (0, 0, 0)})
    ])
    add_action(arm, "Laugh", [
        (1, {"head": (0, 0, 0), "chest": (0, 0, 0)}),
        (10, {"head": (-0.07, 0, 0), "chest": (-0.035, 0, 0)}),
        (20, {"head": (0.035, 0, 0), "chest": (-0.015, 0, 0)}),
        (30, {"head": (-0.06, 0, 0), "chest": (-0.03, 0, 0)}),
        (40, {"head": (0.02, 0, 0), "chest": (-0.01, 0, 0)}),
        (48, {"head": (0, 0, 0), "chest": (0, 0, 0)})
    ])
    add_action(arm, "Attention", [
        (1, {"head": (0, 0, 0), "neck": (0, 0, 0)}),
        (12, {"head": (-0.025, 0, 0), "neck": (-0.015, 0, 0)}),
        (24, {"head": (0.015, 0, 0), "neck": (0.01, 0, 0)}),
        (36, {"head": (-0.01, 0, 0), "neck": (0, 0, 0)}),
        (48, {"head": (0, 0, 0), "neck": (0, 0, 0)})
    ])

    # Set render and export configuration.
    engine_ids = {item.identifier for item in bpy.types.RenderSettings.bl_rna.properties["engine"].enum_items}
    if "BLENDER_EEVEE_NEXT" in engine_ids:
        bpy.context.scene.render.engine = "BLENDER_EEVEE_NEXT"
    elif "BLENDER_EEVEE" in engine_ids:
        bpy.context.scene.render.engine = "BLENDER_EEVEE"
    bpy.context.scene.render.resolution_x = 512
    bpy.context.scene.render.resolution_y = 768
    bpy.context.scene.render.resolution_percentage = 100
    bpy.context.scene.frame_start = 1
    bpy.context.scene.frame_end = 49
    bpy.context.scene.unit_settings.system = "METRIC"
    bpy.ops.object.select_all(action="DESELECT")
    arm.select_set(True)
    bpy.context.view_layer.objects.active = arm
    for obj in bpy.context.scene.objects:
        if obj.type == "MESH" or obj.type == "CURVE":
            obj.select_set(True)
    os.makedirs(OUTPUT_DIR, exist_ok=True)
    filename = os.path.join(OUTPUT_DIR, name.lower() + ".glb")
    bpy.ops.export_scene.gltf(
        filepath=filename,
        export_format="GLB",
        export_animations=True,
        export_skins=True,
        export_morph=True,
        export_nla_strips=True,
        # Preserve facial shape keys as glTF morph targets. Applying the modifier stack here
        # previously stripped every morph target from the exported GLB.
        export_apply=False,
        export_materials="EXPORT",
        export_cameras=False,
        export_lights=False
    )
    print("EXPORTED_ORIGINAL_COMPANION:", filename)

OUTPUT_DIR = args_after_separator()
MIKASA = {
    "skin": (0.88, 0.65, 0.55), "hair": (0.075, 0.105, 0.13),
    "cloth": (0.13, 0.19, 0.22), "accent": (0.20, 0.48, 0.47), "iris": (0.36, 0.20, 0.27),
    "mantle": (0.10, 0.27, 0.29), "piping": (0.66, 0.57, 0.39)
}
EREN = {
    "skin": (0.78, 0.56, 0.46), "hair": (0.10, 0.16, 0.15),
    "cloth": (0.15, 0.19, 0.22), "accent": (0.53, 0.36, 0.20), "iris": (0.20, 0.38, 0.32),
    "mantle": (0.18, 0.25, 0.28), "piping": (0.72, 0.53, 0.29)
}

build_character("Mikasa", MIKASA)
build_character("Eren", EREN)
