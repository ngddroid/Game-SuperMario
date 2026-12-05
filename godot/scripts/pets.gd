class_name Pets
## The four companion pets in 3D (firefly, mini-bot, owl, baby dragon).

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

static func _mi(parent: Node3D, k: MeshKit) -> MeshInstance3D:
	var mi := MeshInstance3D.new(); mi.mesh = k.commit(); mi.material_override = Mats.toon_static; parent.add_child(mi); return mi

static func make(kind: int) -> Node3D:
	var root := Node3D.new()
	var body := Node3D.new(); body.name = "body"; root.add_child(body)
	var k := MeshKit.new()
	var wl := Node3D.new(); wl.name = "wl"; body.add_child(wl)
	var wr := Node3D.new(); wr.name = "wr"; body.add_child(wr)
	match kind:
		1: # firefly
			k.ellipsoid(_at(Vector3(0, 0, 0)), Vector3(0.13, 0.1, 0.1), Color("#3A3A5A"), 10, 7)
			k.ellipsoid(_at(Vector3(-0.15, -0.02, 0)), Vector3(0.11, 0.09, 0.09), MeshKit.glow(Color("#E8FF6A"), 0.9), 10, 7)
			for zs in [-1.0, 1.0]: k.sphere(Vector3(0.09, 0.04, zs * 0.05), 0.03, Color.WHITE, 6, 4)
			k.tube(Transform3D.IDENTITY, [Vector3(0.08, 0.07, 0.03), Vector3(0.14, 0.18, 0.05)], [0.008, 0.006], Color("#3A3A5A"), 4)
			var g := Fx.glow_sprite(Color(0.85, 1.0, 0.4, 0.55), 1.8); g.position = Vector3(-0.15, 0, 0.1); body.add_child(g)
			_wing(wl, Color(0.85, 0.95, 1.0), -1.0); _wing(wr, Color(0.85, 0.95, 1.0), 1.0)
		2: # mini-bot
			k.sphere(Vector3.ZERO, 0.15, Color("#C8D0DA"), 12, 8)
			k.rbox(_at(Vector3(0.12, 0.02, 0)), Vector3(0.06, 0.08, 0.16), 0.02, MeshKit.glow(Color("#59E0FF"), 0.8))
			k.cone(_at(Vector3(0, 0.14, 0)), 0.01, 0.01, 0.1, Color("#8E98A8"), 5)
			k.sphere(Vector3(0, 0.25, 0), 0.03, MeshKit.glow(Color("#FFD24A"), 0.8), 6, 4)
			k.torus(_at(Vector3(0, -0.02, 0)), 0.16, 0.025, Color("#FF5A6E"), 16, 4)
		3: # owl
			k.ellipsoid(_at(Vector3.ZERO), Vector3(0.15, 0.17, 0.14), Color("#8C6A4A"), 12, 8)
			k.ellipsoid(_at(Vector3(0.08, -0.02, 0)), Vector3(0.08, 0.12, 0.1), Color("#E8D2B0"), 10, 6)
			for zs in [-1.0, 1.0]:
				k.sphere(Vector3(0.12, 0.06, zs * 0.055), 0.045, Color.WHITE, 8, 5)
				k.sphere(Vector3(0.155, 0.06, zs * 0.055), 0.022, Color("#2A1A10"), 6, 4)
				k.cone(_at(Vector3(-0.02, 0.15, zs * 0.07), Vector3(zs * 0.3, 0, -0.2)), 0.03, 0.0, 0.07, Color("#6A4A30"), 5, false)
			k.cone(_at(Vector3(0.15, 0.0, 0), Vector3(0, 0, -PI * 0.5)), 0.02, 0.0, 0.05, Color("#FFB42E"), 5, false)
			_wing(wl, Color("#7A5A3A"), -1.0); _wing(wr, Color("#7A5A3A"), 1.0)
		_: # baby dragon
			k.ellipsoid(_at(Vector3.ZERO), Vector3(0.16, 0.13, 0.12), Color("#5BD14A"), 12, 8)
			k.ellipsoid(_at(Vector3(0.08, -0.03, 0)), Vector3(0.08, 0.08, 0.09), Color("#FFE08A"), 10, 6)
			k.sphere(Vector3(0.14, 0.1, 0), 0.1, Color("#5BD14A"), 10, 7)
			for zs in [-1.0, 1.0]:
				k.sphere(Vector3(0.21, 0.13, zs * 0.045), 0.03, Color.WHITE, 6, 4)
				k.sphere(Vector3(0.235, 0.13, zs * 0.045), 0.016, Color("#1A1A1A"), 5, 3)
				k.cone(_at(Vector3(0.1, 0.19, zs * 0.05), Vector3(zs * 0.2, 0, 0.5)), 0.02, 0.0, 0.07, Color("#FFF1D6"), 5, false)
			k.tube(Transform3D.IDENTITY, [Vector3(-0.14, 0, 0), Vector3(-0.24, 0.03, 0), Vector3(-0.3, 0.1, 0)], [0.05, 0.035, 0.02], Color("#5BD14A"), 6)
			_wing(wl, Color("#A8F08A"), -1.0); _wing(wr, Color("#A8F08A"), 1.0)
	_mi(body, k)
	root.set_meta("kind", kind)
	return root

static func _wing(n: Node3D, col: Color, zs: float) -> void:
	n.position = Vector3(-0.02, 0.06, zs * 0.08)
	var k := MeshKit.new()
	k.blade(_at(Vector3.ZERO, Vector3(zs * -1.3, 0, 0)), 0.2, 0.12, col, col.lightened(0.2), 4)
	var mi := _mi(n, k)
	if col.v > 0.8:
		var m := Mats.make_lit(Mats.toon_alpha)
		m.set_shader_parameter("tint", Color(1, 1, 1, 0.55))
		mi.material_override = m

static func apply(p: Node3D, x: float, y: float, facing: float, t: float) -> void:
	p.position = Vector3(x, y, 0.35)
	var body := p.get_node("body") as Node3D
	body.rotation.y = -0.35 if facing > 0 else PI + 0.35
	body.position.y = sin(t * 4.0) * 0.04
	var flap := sin(t * 28.0) * 0.6
	var wl := body.get_node("wl") as Node3D; var wr := body.get_node("wr") as Node3D
	wl.rotation.x = flap; wr.rotation.x = -flap
