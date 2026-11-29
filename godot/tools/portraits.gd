extends Node3D
## Renders the 3D characters into the PNG portraits used by the Compose menus (Store, results, intro card...).
## Run: Godot --path godot res://tools/portraits.tscn -- out=/abs/app/src/main/res/drawable-nodpi [only=prefix]
## Output names and sizes match the old 2D art so nothing else in the app changes.

const SKINS := {
	"explorer": ["amber", "goggles", "satchel", "#22B5A8", false, false],
	"ninja": ["amber", "hat_ninja", "", "#2B2F3A", false, false],
	"astronaut": ["amber", "hat_astro", "suit_astro", "#3D7BE0", false, false],
	"pirate": ["amber", "hat_pirate", "", "#D9343A", true, false],
	"knight": ["amber", "hat_knight", "armor_body", "#3D7BE0", false, false],
	"robo": ["snow", "hat_robo", "", "#FF5A6E", false, false],
	"snowy": ["snow", "hat_beanie", "", "#3D7BE0", false, false],
	"wizard": ["amber", "hat_wizard", "", "#5B3FB8", false, false],
	"samurai": ["amber", "hat_samurai", "", "#B0282E", false, false],
	"hero": ["shadow", "hat_hero", "", "#E23A4A", false, true],
	"golden": ["golden", "hat_crown", "", "#F6C431", false, false],
	"shadow": ["shadow", "goggles", "", "#9A6AFF", false, true],
}
const POSES := {
	"idle": {"armA": 0.15, "armB": -0.1, "tail": 0.15, "eye": 0, "mouth": 0},
	"happy": {"armA": -0.5, "armB": 0.3, "tail": 0.35, "eye": 2, "mouth": 1, "head": 0.08},
	"hero": {"armA": -2.6, "armB": -2.3, "tail": 0.4, "eye": 2, "mouth": 1, "legA": 0.15, "legB": -0.1},
	"jump": {"armA": -2.4, "armB": -2.0, "legA": 0.55, "legB": -0.25, "tail": 0.5, "eye": 4, "mouth": 1, "lean": 0.05},
	"wave": {"armA": -2.75, "armB": 0.15, "tail": 0.25, "eye": 2, "mouth": 1, "head": 0.1},
}

var vp: SubViewport
var cam: Camera3D
var holder: Node3D
var out_dir := ""
var only := ""

func _ready() -> void:
	for a in OS.get_cmdline_user_args():
		var kv := (a as String).split("=")
		if kv.size() == 2 and kv[0] == "out": out_dir = kv[1]
		if kv.size() == 2 and kv[0] == "only": only = kv[1]
	Mats.init()
	var pal := {"sky_top": Color(0.55, 0.75, 1), "sky_bottom": Color(0.9, 0.95, 1), "far": Color(0.7, 0.8, 0.9), "mid": Color(0.6, 0.75, 0.5), "near": Color(0.4, 0.6, 0.4), "haze": Color(1, 1, 1), "sun": Color(1, 0.96, 0.85), "tint": Color.WHITE, "water": Color(0.2, 0.6, 0.9)}
	Mats.set_realm({"pal": pal, "realm": 0, "night": false, "stars": false})
	for m in Mats.lit_mats():
		(m as ShaderMaterial).set_shader_parameter("fog_near", 500.0)
		(m as ShaderMaterial).set_shader_parameter("fog_far", 900.0)
		(m as ShaderMaterial).set_shader_parameter("rim_amt", 0.45)
	vp = SubViewport.new()
	vp.transparent_bg = true
	vp.msaa_3d = Viewport.MSAA_4X
	vp.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	add_child(vp)
	cam = Camera3D.new(); cam.fov = 28.0
	vp.add_child(cam)
	holder = Node3D.new(); vp.add_child(holder)
	await _run()
	get_tree().quit()

func _job_list() -> Array:
	var jobs := []
	for id in SKINS:
		var s: Array = SKINS[id]
		jobs.append({"name": "skin_" + id, "look": {"fur": s[0], "hat": s[1], "body": s[2], "scarf": Color(s[3]), "patch": s[4], "eye_glow": s[5]}, "pose": "idle", "size": Vector2i(220, 240)})
	for id in AnimalDB.DATA:
		var a: Dictionary = AnimalDB.DATA[id]
		jobs.append({"name": "animal_" + id, "look": {"fur": "an_" + id, "hat": "", "body": "", "scarf": a["scarf"]}, "pose": "idle", "size": Vector2i(220, 240)})
	var rufi := {"fur": "amber", "hat": "goggles", "body": "satchel", "scarf": Color("#22B5A8")}
	jobs.append({"name": "rufi_hero_pose", "look": rufi, "pose": "hero", "size": Vector2i(300, 320)})
	jobs.append({"name": "rufi_jump_pose", "look": rufi, "pose": "jump", "size": Vector2i(300, 320)})
	jobs.append({"name": "rufi_wave", "look": rufi, "pose": "wave", "size": Vector2i(300, 320)})
	jobs.append({"name": "icon_fg", "look": rufi, "pose": "wave", "size": Vector2i(432, 432), "icon": true})
	jobs.append({"name": "splash_icon", "look": rufi, "pose": "wave", "size": Vector2i(288, 288), "icon": true})
	for p in [[1, "firefly"], [2, "bot"], [3, "owl"], [4, "dragon"]]:
		jobs.append({"name": "petui_" + p[1], "pet": p[0], "size": Vector2i(160, 160)})
	var wids := ["pop", "twin", "scatter", "rapid", "bubble", "frost", "disc", "seeker", "thunder", "nova"]
	for i in range(wids.size()):
		jobs.append({"name": "weapon_" + wids[i], "weapon": i, "size": Vector2i(180, 160)})
	return jobs

func _run() -> void:
	for job in _job_list():
		if only != "" and not (job["name"] as String).begins_with(only): continue
		for c in holder.get_children(): c.queue_free()
		var size: Vector2i = job["size"]
		vp.size = size * 2
		if job.has("weapon"):
			# zapper icon: the held prop, big and tilted up like it is being shown off
			var mi := MeshInstance3D.new(); mi.mesh = Zappers.model(job["weapon"]); mi.material_override = Mats.toon
			# fit every blaster to the same frame from its bounding box, then show it at a 3/4 angle
			var bb: AABB = mi.mesh.get_aabb()
			var fit := 1.42 / maxf(bb.size.x, bb.size.y * 1.4)
			var pivot := Node3D.new(); holder.add_child(pivot)
			pivot.position = Vector3(0.48, 0.22, 0); pivot.rotation = Vector3(0.2, -0.45, 0.12)
			mi.scale = Vector3.ONE * fit; mi.position = -bb.get_center() * fit
			pivot.add_child(mi)
			cam.position = Vector3(0.5, 0.28, 3.4); cam.look_at(Vector3(0.48, 0.22, 0)); cam.fov = 28.0
		elif job.has("pet"):
			var p := Pets.make(job["pet"]); holder.add_child(p)
			(p.get_node("body") as Node3D).rotation.y = -0.9
			p.scale = Vector3.ONE * 2.6
			cam.position = Vector3(0, 0.25, 3.2); cam.look_at(Vector3(0, 0.12, 0))
		else:
			var cr := Creature.new(); holder.add_child(cr)
			cr.build(job["look"])
			var pose: Dictionary = (POSES[job["pose"]] as Dictionary).duplicate()
			pose["yaw"] = -1.08
			cr.set_pose(pose)
			var tall := 1.0 if job["pose"] != "hero" and job["pose"] != "wave" else 1.15
			var aspect := float(size.x) / size.y
			cam.position = Vector3(0.15, 0.72 * tall, 4.0)
			cam.look_at(Vector3(0.0, 0.68 * tall, 0))
			cam.fov = 26.0 / maxf(aspect, 0.8)
			if job.get("icon", false):
				# adaptive icon: everything inside the central 66% safe zone, lantern floating at the upper right
				var lan := Items.shrine().get_node("lantern") as Node3D
				lan.get_parent().remove_child(lan)
				holder.add_child(lan)
				lan.position = Vector3(0.62, 1.15, 0.2); lan.scale = Vector3.ONE * 0.7; lan.rotation.y = 0.4
				cam.position = Vector3(0.3, 0.86, 4.0); cam.look_at(Vector3(0.2, 0.8, 0)); cam.fov = 33.0
		# additive glow sprites can't be composited onto a transparent portrait
		for g in holder.find_children("*", "MeshInstance3D", true, false):
			if (g as MeshInstance3D).material_override == Mats.glow: (g as MeshInstance3D).visible = false
		for f in range(4): await RenderingServer.frame_post_draw
		var img := vp.get_texture().get_image()
		img.resize(size.x, size.y, Image.INTERPOLATE_LANCZOS)
		var path := "%s/%s.png" % [out_dir, job["name"]]
		img.save_png(path)
		print("saved ", path)
