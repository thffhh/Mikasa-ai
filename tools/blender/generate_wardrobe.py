"""
Generate modular original wardrobe GLBs for the Mikasa/Eren companion rig.
Run: blender --background --python tools/blender/generate_wardrobe.py -- --output-dir build/wardrobe
"""
import bpy, math, os, sys
from mathutils import Vector

def output_dir():
    args=sys.argv[sys.argv.index("--")+1:] if "--" in sys.argv else []
    for i,a in enumerate(args):
        if a=="--output-dir" and i+1<len(args): return os.path.abspath(args[i+1])
    return os.path.abspath("build/wardrobe")

def mat(name,color,metallic=0.0,roughness=0.62):
    m=bpy.data.materials.new(name); m.diffuse_color=(*color,1); m.use_nodes=True
    bs=m.node_tree.nodes["Principled BSDF"]; bs.inputs["Base Color"].default_value=(*color,1)
    bs.inputs["Metallic"].default_value=metallic; bs.inputs["Roughness"].default_value=roughness
    return m

def rig():
    data=bpy.data.armatures.new("CompanionSkeleton"); arm=bpy.data.objects.new("CompanionRig",data)
    bpy.context.collection.objects.link(arm); bpy.context.view_layer.objects.active=arm; arm.select_set(True)
    bpy.ops.object.mode_set(mode="EDIT")
    bones={
      "root":((0,0,0),(0,0,.92),None),"spine":((0,0,.88),(0,0,1.28),"root"),
      "chest":((0,0,1.25),(0,0,1.58),"spine"),"neck":((0,0,1.56),(0,0,1.72),"chest"),
      "head":((0,0,1.70),(0,0,2.04),"neck"),
      "eye.L":((.078,-.14,1.91),(.078,-.20,1.91),"head"),"eye.R":((-.078,-.14,1.91),(-.078,-.20,1.91),"head"),
      "upper_arm.L":((.19,0,1.51),(.40,0,1.25),"chest"),"forearm.L":((.40,0,1.25),(.46,-.01,.99),"upper_arm.L"),"hand.L":((.46,-.01,.99),(.48,-.03,.88),"forearm.L"),
      "upper_arm.R":((-.19,0,1.51),(-.40,0,1.25),"chest"),"forearm.R":((-.40,0,1.25),(-.46,-.01,.99),"upper_arm.R"),"hand.R":((-.46,-.01,.99),(-.48,-.03,.88),"forearm.R"),
      "thigh.L":((.12,0,.94),(.14,0,.54),"root"),"shin.L":((.14,0,.54),(.14,0,.16),"thigh.L"),"foot.L":((.14,0,.16),(.14,-.16,.08),"shin.L"),
      "thigh.R":((-.12,0,.94),(-.14,0,.54),"root"),"shin.R":((-.14,0,.54),(-.14,0,.16),"thigh.R"),"foot.R":((-.14,0,.16),(-.14,-.16,.08),"shin.R")}
    for name,(h,t,p) in bones.items():
        b=data.edit_bones.new(name); b.head=h; b.tail=t
        if p: b.parent=data.edit_bones[p]
    bpy.ops.object.mode_set(mode="OBJECT"); arm.select_set(False); return arm

def skinned(name,verts,faces,arm,bone,material):
    mesh=bpy.data.meshes.new(name+"Mesh"); mesh.from_pydata(verts,[],faces); mesh.update()
    obj=bpy.data.objects.new(name,mesh); bpy.context.collection.objects.link(obj); mesh.materials.append(material)
    for poly in mesh.polygons: poly.use_smooth=True
    group=obj.vertex_groups.new(name=bone)
    if verts: group.add(list(range(len(verts))),1.0,"REPLACE")
    obj.parent=arm; mod=obj.modifiers.new("CompanionRig","ARMATURE"); mod.object=arm
    return obj

def rings(name,profile,sides,arm,bone,material,x_center=0.0):
    verts=[]; faces=[]
    for z,rx,ry in profile:
        for i in range(sides):
            a=math.tau*i/sides; verts.append((x_center+math.cos(a)*rx,math.sin(a)*ry,z))
    for r in range(len(profile)-1):
        for i in range(sides):
            a=r*sides+i; b=r*sides+(i+1)%sides; faces.append((a,b,b+sides,a+sides))
    faces.extend([tuple(range(sides-1,-1,-1)),tuple((len(profile)-1)*sides+i for i in range(sides))])
    return skinned(name,verts,faces,arm,bone,material)

def limb(name,start,end,radius,arm,bone,material,sides=16):
    a,b=Vector(start),Vector(end); d=b-a
    bpy.ops.mesh.primitive_uv_sphere_add(segments=sides,ring_count=12,location=(a+b)*.5)
    obj=bpy.context.object; obj.name=name; obj.scale=(radius,radius,d.length*.62+radius)
    obj.rotation_mode="QUATERNION"; obj.rotation_quaternion=Vector((0,0,1)).rotation_difference(d.normalized())
    bpy.ops.object.transform_apply(location=False,rotation=False,scale=True)
    obj.data.materials.append(material); g=obj.vertex_groups.new(name=bone); g.add(list(range(len(obj.data.vertices))),1.0,"REPLACE")
    obj.parent=arm; mod=obj.modifiers.new("CompanionRig","ARMATURE"); mod.object=arm
    return obj

def outfit(name,palette,scarf_on=False):
    bpy.ops.object.select_all(action="SELECT"); bpy.ops.object.delete(use_global=False); arm=rig()
    jacket=mat(name+"_Jacket",palette["jacket"]); trim=mat(name+"_Trim",palette["trim"],.18,.4)
    pants=mat(name+"_Trousers",palette["pants"]); leather=mat(name+"_Leather",palette["leather"],.08,.48)
    scarf=mat(name+"_Scarf",palette["scarf"])
    rings(name+"_TailoredJacket",[(1.00,.205,.126),(1.12,.225,.137),(1.30,.255,.145),(1.48,.292,.148),(1.58,.225,.126)],32,arm,"chest",jacket)
    rings(name+"_WaistBelt",[(.91,.19,.126),(.96,.205,.13),(1.01,.205,.13)],32,arm,"spine",trim)
    # Two trouser legs are separate skinned pieces, avoiding a single tube through the crotch.
    for side,label in ((1,"L"),(-1,"R")):
        rings(name+"_Trouser_"+label,[(.18,.070,.075),(.38,.075,.080),(.57,.078,.082),(.78,.09,.095),(.94,.095,.10)],20,arm,"thigh."+label,pants,side*.14)
        limb(name+"_Sleeve_"+label,(side*.22,0,1.50),(side*.39,0,1.27),.079,arm,"upper_arm."+label,jacket)
        limb(name+"_Cuff_"+label,(side*.40,0,1.25),(side*.46,-.01,.99),.056,arm,"forearm."+label,trim)
        limb(name+"_Boot_"+label,(side*.14,-.02,.20),(side*.14,-.13,.08),.078,arm,"foot."+label,leather)
        rings(name+"_KneeGuard_"+label,[(.48,.072,.075),(.56,.076,.078)],20,arm,"shin."+label,trim,side*.14)
    if scarf_on:
        rings(name+"_Scarf",[(1.56,.105,.10),(1.61,.145,.12),(1.67,.12,.105)],32,arm,"chest",scarf)
        limb(name+"_ScarfTail",(.10,.08,1.62),(.24,.26,1.35),.035,arm,"chest",scarf)
    bpy.ops.object.select_all(action="DESELECT"); arm.select_set(True); bpy.context.view_layer.objects.active=arm
    for obj in bpy.context.scene.objects:
        if obj.type=="MESH": obj.select_set(True)
    os.makedirs(OUT,exist_ok=True); path=os.path.join(OUT,name.lower().replace(" ","_")+".glb")
    bpy.ops.export_scene.gltf(filepath=path,export_format="GLB",export_skins=True,export_animations=False,export_materials="EXPORT",export_cameras=False,export_lights=False)
    print("EXPORTED_WARDROBE:",path)

OUT=output_dir()
outfit("Scout Uniform",{"jacket":(.20,.24,.31),"trim":(.68,.48,.20),"pants":(.16,.18,.22),"leather":(.055,.06,.075),"scarf":(.48,.08,.16)},True)
outfit("Night Casual",{"jacket":(.12,.14,.20),"trim":(.34,.39,.52),"pants":(.09,.10,.14),"leather":(.035,.04,.055),"scarf":(.16,.18,.28)},False)
