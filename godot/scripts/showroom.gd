class_name Showroom
extends Node3D
## 3D Character Showroom (F3): the selected character on a pedestal, rotated / zoomed from the Compose store panel.

var cam: Camera3D
var stage: Node3D
var cr: Creature
var pet: Node3D
var version := -1
var t := 0.0
var bridge: Object

func build(b: Object) -> void:
	bridge = b
	Mats.init()
	var pal := {"sky_top": Color("#5FB8F5"), "sky_bottom": Color("#E8F6FF"), "far": Color("#A9D4EC"), "mid": Color("#7CC26A"), "near": Color("#4E9E48"), "haze": Color("#FFF4C8"), "sun": Color("#FFF4C8"), "tint": Color.WHITE, "water": Color("#3D9EE0")}
	Mats.set_realm({"pal": pal, "realm": 0, "night": false, "stars": false})
	for m in Mats.lit_mats():
		(m as ShaderMaterial).set_shader_parameter("rim_amt", 0.45)
	var vp := get_viewport()
	vp.scaling_3d_scale = 1.0
	vp.msaa_3d = Viewport.MSAA_4X
	cam = Camera3D.new(); cam.fov = 30.0; add_child(cam); cam.current = true
	var sky := MeshInstance3D.new(); var q := QuadMesh.new(); sky.mesh = q; sky.material_override = Mats.sky
	sky.position = Vector3(0, 0, -200); sky.scale = Vector3(400, 160, 1); sky.extra_cull_margin = 9999.0
	cam.add_child(sky)
	stage = Node3D.new(); add_child(stage)
	var k := MeshKit.new()
	k.ellipsoid(MeshKit.at(Vector3(0, -2.0, -6.0)), Vector3(22, 2.2, 14), Color("#7CC26A"), 24, 10, 0.5, Color("#5EA850"))
	k.cone(MeshKit.at(Vector3(0, -0.22, 0)), 0.95, 0.85, 0.22, Color("#E8DCC8"), 32, true, Color("#F6EEDC"))
	k.torus(MeshKit.at(Vector3(0, -0.02, 0)), 0.86, 0.04, MeshKit.glow(Color("#FFD86A"), 0.55), 32, 6)
	for i in range(9):
		var a := PI * (1.05 + 0.9 * float(i) / 8.0)   # an arc behind the stage only
		var p := Vector3(cos(a) * 3.0 + 0.6, -0.1, sin(a) * 1.4 - 1.6)
		k.sphere(p + Vector3(0, 0.25, 0), 0.34, Color("#5DBE4A").lerp(Color("#3E8F4E"), float(i % 3) / 3.0), 10, 7)
	var mi := MeshInstance3D.new(); mi.mesh = k.commit(); mi.material_override = Mats.toon_static; stage.add_child(mi)
	for i in range(6):
		var fk := MeshKit.new(); PropArt.build(fk, "flower%d" % (i % 3), 0)
		var f := MeshInstance3D.new(); f.mesh = fk.commit(); f.material_override = Mats.foliage
		var a := -0.6 + i * 0.35
		f.position = Vector3(cos(a) * 1.2 + 0.3, -0.02, -0.75 - absf(sin(a)) * 0.5); f.scale = Vector3.ONE * 1.3
		stage.add_child(f)
	var back := Fx.glow_sprite(Color(1.0, 0.95, 0.75, 0.5), 3.2); back.position = Vector3(0, 0.8, -0.8); stage.add_child(back)

func _rebuild(d: Dictionary) -> void:
	if cr: stage.remove_child(cr); cr.free(); cr = null
	if pet: stage.remove_child(pet); pet.free(); pet = null
	Mats.clear_extra()
	cr = Creature.new(); stage.add_child(cr)
	cr.build(d["look"])
	var pk := int(d.get("pet", 0))
	if pk > 0:
		pet = Pets.make(pk); stage.add_child(pet)

func apply(st: PackedFloat32Array, dt: float) -> void:
	t += dt
	if int(st[0]) != version:
		version = int(st[0])
		var d: Dictionary = bytes_to_var(bridge.showroomBlob())
		_rebuild(d)
	if cr == null: return
	var yaw := -1.12 + st[1]
	var zoom := clampf(st[2], 0.6, 1.8)
	var pose_i := int(st[3]); var pt := st[4]
	var pose := {"yaw": yaw, "tail": 0.12 + sin(t * 1.4) * 0.12, "armA": 0.15 + sin(t * 2.2) * 0.05, "armB": -0.1, "bob": sin(t * 2.2) * 1.2, "eye": 1 if fmod(t, 3.7) < 0.12 else 0, "mouth": 0, "earA": sin(t * 1.1) * 0.06}
	if pt >= 0.0:
		var e: String = Emotes.ALL[clampi(pose_i, 0, Emotes.ALL.size() - 1)]
		var v := Emotes.pose(e, pt)
		pose["armA"] = v.x; pose["armB"] = v.y; pose["legA"] = v.z; pose["legB"] = v.w
		pose["yaw"] = yaw + Emotes.yaw(e, pt)
		pose["eye"] = 2; pose["mouth"] = 1
		pose["bob"] = absf(sin(pt * 6.0)) * 6.0
		if e == "flip": cr.position.y = sin(clampf(pt / 0.8, 0.0, 1.0) * PI) * 0.6
		if e == "bow": pose["lean"] = -0.45 * sin(clampf(pt / 1.2, 0.0, 1.0) * PI)
	else:
		cr.position.y = 0.0
	cr.set_pose(pose)
	if pet:
		Pets.apply(pet, 0.75, 1.25 + sin(t * 2.0) * 0.08, -1.0, t)
		pet.position.z = 0.3
	# camera: character in the left part of the screen (the store panel covers the right side)
	var dist := 5.6 / zoom
	var look := Vector3(1.25 / zoom, 0.72, 0)
	cam.position = Vector3(look.x, 1.25, dist)
	cam.look_at(look)
