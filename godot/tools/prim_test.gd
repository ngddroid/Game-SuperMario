extends Node3D
## Renders each MeshKit primitive with back-face culling, to verify winding (outside must be visible + lit).
func _ready() -> void:
	Mats.init()
	var d := {"pal": {"sky_top": Color(0.4, 0.7, 1), "sky_bottom": Color(0.85, 0.95, 1), "far": Color(0.6, 0.8, 0.9), "mid": Color(0.5, 0.75, 0.4), "near": Color(0.3, 0.6, 0.3), "haze": Color(0.9, 0.95, 1), "sun": Color(1, 0.95, 0.8), "tint": Color.WHITE, "water": Color(0.2, 0.6, 0.9)}, "realm": 0, "night": false, "stars": false}
	Mats.set_realm(d)
	var cam := Camera3D.new(); cam.position = Vector3(3.5, 0.2, 5.2); cam.fov = 60; add_child(cam); cam.look_at(Vector3(3.5, 0.2, 0))
	var c := Color(0.9, 0.5, 0.3)
	var kits := []
	var k := MeshKit.new(); k.ellipsoid(MeshKit.at(Vector3.ZERO), Vector3(0.5, 0.5, 0.5), c); kits.append(k)
	k = MeshKit.new(); k.rbox(MeshKit.at(Vector3.ZERO), Vector3(0.9, 0.9, 0.9), 0.15, c); kits.append(k)
	k = MeshKit.new(); k.box(MeshKit.at(Vector3.ZERO), Vector3(0.9, 0.9, 0.9), c); kits.append(k)
	k = MeshKit.new(); k.cone(MeshKit.at(Vector3(0, -0.5, 0)), 0.45, 0.2, 1.0, c); kits.append(k)
	k = MeshKit.new(); k.torus(MeshKit.at(Vector3.ZERO, Vector3(PI * 0.5, 0, 0)), 0.35, 0.12, c); kits.append(k)
	k = MeshKit.new(); k.capsule(MeshKit.at(Vector3(0, -0.5, 0)), 0.25, 1.0, c); kits.append(k)
	k = MeshKit.new(); k.tube(Transform3D.IDENTITY, [Vector3(-0.4, -0.3, 0), Vector3(0, 0.2, 0), Vector3(0.4, 0.4, 0)], [0.2, 0.15, 0.1], c); kits.append(k)
	k = MeshKit.new(); k.lathe(MeshKit.at(Vector3(0, -0.4, 0)), [Vector2(0.1, 0), Vector2(0.4, 0.3), Vector2(0.3, 0.7), Vector2(0.05, 0.8)], c); kits.append(k)
	k = MeshKit.new(); k.gem(MeshKit.at(Vector3.ZERO), 0.4, 0.4, c); kits.append(k)
	for i in range(kits.size()):
		var mi := MeshInstance3D.new(); mi.mesh = kits[i].commit(); mi.material_override = Mats.toon
		mi.position = Vector3((i % 5) * 1.5, 1.2 - (i / 5) * 1.6, 0)
		mi.rotation = Vector3(0.3, 0.5, 0)
		add_child(mi)
	var refs := [BoxMesh.new(), SphereMesh.new(), CylinderMesh.new()]
	for i in range(refs.size()):
		var mi := MeshInstance3D.new(); mi.mesh = refs[i]; mi.material_override = Mats.toon
		mi.position = Vector3(6.0, 1.2 - i * 1.3, 0); mi.rotation = Vector3(0.3, 0.5, 0); mi.scale = Vector3.ONE * 0.9
		add_child(mi)
	await get_tree().process_frame
	await get_tree().process_frame
	await get_tree().process_frame
	get_viewport().get_texture().get_image().save_png(OS.get_cmdline_user_args()[0])
	get_tree().quit()
