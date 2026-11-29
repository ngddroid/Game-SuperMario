class_name Bosses
## The 10 realm bosses (one per realm, every 50th level). Rig: yaw -> body (breathe/squash) -> head, arm_l, arm_r.
## Boss box in the sim is 2.0 x 1.9 tiles; models are built around that size.

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)
static func _mi(parent: Node3D, k: MeshKit, mat: Material = null) -> MeshInstance3D:
	var mi := MeshInstance3D.new(); mi.mesh = k.commit(); mi.material_override = mat if mat else Mats.toon
	parent.add_child(mi); return mi
static func _node(parent: Node3D, name: String, pos := Vector3.ZERO) -> Node3D:
	var n := Node3D.new(); n.name = name; n.position = pos; parent.add_child(n); return n

static func _eyes(k: MeshKit, at: Vector3, spread: float, r: float, glow = null) -> void:
	# bosses share the enemies' expressive eyes: iris, pupil, shine and a heavy scowling lid
	if glow != null: FoeKit.glow_eyes(k, at, spread, r, glow, Color(0.14, 0.1, 0.12))
	else: FoeKit.eyes(k, at, spread, r, Color(0.2, 0.14, 0.14), Color("#FF7A2A"))

static func make(kind: int) -> Node3D:
	var root := Node3D.new()
	var yaw := _node(root, "yaw")
	var body := _node(yaw, "body")
	var head := _node(body, "head", Vector3(0.75, 1.25, 0))
	var al := _node(body, "arm_l", Vector3(0.35, 0.9, -0.5 if kind == 0 else -0.75))
	var ar := _node(body, "arm_r", Vector3(0.35, 0.9, 0.5 if kind == 0 else 0.75))
	if kind == 2:   # crab claws reach forward, clear of the shell
		al.position = Vector3(0.75, 0.75, -0.55); ar.position = Vector3(0.75, 0.75, 0.55)
	var bk := MeshKit.new(); var hk := MeshKit.new(); var ak := MeshKit.new()
	match kind:
		0: # Thornback Boar
			var c := Color("#8A5A3A")
			bk.ellipsoid_fn(_at(Vector3(0, 0.85, 0)), Vector3(1.0, 0.75, 0.75), func(u: Vector3) -> Color:
				var col := c.lerp(Color("#C89A6A"), smoothstep(0.0, -0.7, u.y) * 0.8)
				col = col.lerp(c.darkened(0.45), smoothstep(0.55, 0.85, u.y))
				return col.lerp(col.darkened(0.12), Species._st(0.6, Species._fr(u.x * 6.0 + sin(u.z * 9.0) * 0.4)) * 0.6), 22, 14)
			for i in range(7): bk.cone(_at(Vector3(0.6 - i * 0.2, 1.48 - absf(i - 2.5) * 0.04, 0), Vector3(0, 0, 0.5)), 0.09, 0.0, 0.3, c.darkened(0.5), 6, false, c.darkened(0.2))
			for i in range(9):
				var a := 0.4 + i * 0.28
				bk.cone(_at(Vector3(-cos(a) * 0.75, 0.85 + sin(a) * 0.7, (i % 3 - 1) * 0.3), Vector3(0, 0, a - PI * 0.5)), 0.12, 0.0, 0.45, Color("#5A8A3A"), 6, false, Color("#E8F0A0"))
			hk.ellipsoid_fn(_at(Vector3(0.1, 0, 0)), Vector3(0.5, 0.42, 0.5), func(u: Vector3) -> Color:
				return c.lightened(0.05).lerp(Color("#C89A6A"), smoothstep(0.3, 0.9, u.x) * smoothstep(0.4, -0.3, u.y)).lerp(c.darkened(0.3), smoothstep(0.5, 0.9, u.y)), 18, 12)
			hk.cone(_at(Vector3(0.5, -0.1, 0), Vector3(0, 0, -PI * 0.5)), 0.22, 0.2, 0.2, Color("#D89A8A"), 14, true, Color("#E8AAA0"))
			for zs in [-1.0, 1.0]: hk.ellipsoid(_at(Vector3(0.71, -0.1, zs * 0.07)), Vector3(0.015, 0.05, 0.035), Color("#5A2A2A"), 8, 5)
			for zs in [-1.0, 1.0]:
				hk.tube(Transform3D.IDENTITY, [Vector3(0.45, -0.25, zs * 0.22), Vector3(0.68, -0.05, zs * 0.33), Vector3(0.74, 0.2, zs * 0.27)], [0.075, 0.055, 0.02], Color("#FFF4DD"), 10)
				hk.cone(_at(Vector3(-0.15, 0.35, zs * 0.3), Vector3(zs * 0.4, 0, 0.3)), 0.13, 0.0, 0.28, c.darkened(0.25), 8, false)
				hk.cone(_at(Vector3(-0.12, 0.37, zs * 0.31), Vector3(zs * 0.4, 0, 0.3)), 0.07, 0.0, 0.18, Color("#E89A9A"), 6, false)
			_eyes(hk, Vector3(0.42, 0.15, 0), 0.2, 0.08)
			for zs in [-1.0, 1.0]:
				bk.capsule(_at(Vector3(-0.55, 0.0, zs * 0.5)), 0.17, 0.75, c.darkened(0.18), 10)
				bk.cone(_at(Vector3(-0.55, 0.0, zs * 0.5)), 0.17, 0.15, 0.08, Color("#3A2A20"), 10)
			ak.capsule(_at(Vector3(0, -0.85, 0)), 0.16, 0.85, c.darkened(0.15), 10)
			ak.cone(_at(Vector3(0, -0.9, 0)), 0.16, 0.14, 0.08, Color("#3A2A20"), 10)
		1: # Old Mossjaw
			var c := Color("#4E7A4A")
			bk.ellipsoid(_at(Vector3(0, 0.75, 0)), Vector3(1.0, 0.7, 0.8), c, 18, 12, 0.0, c.darkened(0.3))
			bk.ellipsoid(_at(Vector3(-0.1, 1.15, 0)), Vector3(0.85, 0.35, 0.7), Color("#7ABF4A"), 16, 8, 0.45)
			for i in range(6): bk.sphere(Vector3(-0.6 + i * 0.25, 1.3 + sin(i) * 0.08, (i % 2) * 0.3 - 0.15), 0.14, Color("#8ACF5A"), 8, 6)
			hk.ellipsoid(_at(Vector3(0.25, 0, 0)), Vector3(0.6, 0.32, 0.5), c.lightened(0.08), 14, 9)
			hk.ellipsoid(_at(Vector3(0.35, -0.25, 0)), Vector3(0.55, 0.14, 0.45), c.darkened(0.1), 14, 6)
			for i in range(5): hk.cone(_at(Vector3(0.0 + i * 0.15, -0.14, 0.4), Vector3(PI, 0, 0)), 0.035, 0.0, 0.1, Color(1, 1, 0.9), 5, false)
			_eyes(hk, Vector3(0.3, 0.25, 0), 0.25, 0.09, Color("#FFE45A"))
			for zs in [-1.0, 1.0]: ak.capsule(_at(Vector3(0, -0.8, 0)), 0.17, 0.8, c.darkened(0.15), 10)
		2: # Prism Crab
			var c := Color("#5AC8F0")
			var cspots := [Vector3(0.3, 0.9, 0.3), Vector3(-0.2, 0.9, -0.4), Vector3(-0.5, 0.8, 0.3), Vector3(0.6, 0.7, -0.3), Vector3(0.1, 0.95, 0.0)]
			bk.ellipsoid_fn(_at(Vector3(0, 0.7, 0)), Vector3(0.95, 0.5, 0.8), func(u: Vector3) -> Color:
				if FoeKit.spot(u, cspots, 0.03): return Color("#E8FBFF")
				return c.lerp(c.darkened(0.35), smoothstep(0.2, -0.6, u.y)), 22, 12)
			for i in range(5): bk.gem(_at(Vector3(-0.5 + i * 0.25, 1.15, (i % 2) * 0.3 - 0.15)), 0.13, 0.3, MeshKit.glow(Color("#B8F4FF"), 0.4), 5)
			head.position = Vector3(0.7, 1.0, 0)
			for zs in [-1.0, 1.0]:
				hk.tube(Transform3D.IDENTITY, [Vector3(0, 0, zs * 0.2), Vector3(0.05, 0.3, zs * 0.25)], [0.04, 0.035], c, 6)
				FoeKit.eye(hk, Vector3(0.05, 0.38, zs * 0.25), 0.08, zs, c.darkened(0.2), Color("#FF7A2A"))
			for zs in [-1.0, 1.0]:
				ak.capsule(_at(Vector3(0.1, -0.3, 0), Vector3(0, 0, -0.6)), 0.1, 0.55, c.darkened(0.1), 8)
				ak.ellipsoid(_at(Vector3(0.55, 0.0, 0)), Vector3(0.35, 0.25, 0.2), c.lightened(0.1), 12, 8)
				ak.cone(_at(Vector3(0.75, 0.15, 0), Vector3(0, 0, -1.2)), 0.12, 0.0, 0.35, c.lightened(0.25), 6, false)
		3: # Sandscale Serpent
			var c := Color("#D8A24A")
			for i in range(5):
				var a := float(i) * 0.9
				bk.sphere(Vector3(-0.8 + i * 0.35, 0.35 + sin(a) * 0.15, cos(a) * 0.35), 0.42 - i * 0.03, c if i % 2 == 0 else c.darkened(0.15), 12, 8)
			head.position = Vector3(0.75, 1.35, 0)
			hk.ellipsoid(_at(Vector3(0.1, 0, 0)), Vector3(0.55, 0.38, 0.42), c.lightened(0.1), 14, 9)
			hk.ellipsoid(_at(Vector3(-0.2, 0.05, 0), Vector3(0, 0, 0.2)), Vector3(0.2, 0.55, 0.6), Color("#C8502E"), 12, 6)
			_eyes(hk, Vector3(0.35, 0.18, 0), 0.22, 0.08, Color("#7CFF5A"))
			hk.tube(Transform3D.IDENTITY, [Vector3(0.62, -0.1, 0), Vector3(0.85, -0.12, 0.05), Vector3(0.95, -0.05, 0.1)], [0.03, 0.02, 0.01], Color("#E84A5A"), 5)
		4: # Blizzard Yeti
			var c := Color("#EEF4FF")
			bk.ellipsoid_fn(_at(Vector3(0, 0.85, 0)), Vector3(0.85, 0.85, 0.75), func(u: Vector3) -> Color:
				return c.lerp(Color("#B8C8E8"), smoothstep(0.2, -0.8, u.y)).lerp(Color("#DCE6FA"), Species._st(0.6, Species._fr(u.x * 5.0 + u.y * 7.0)) * 0.5), 22, 14)
			for i in range(10):
				var a := float(i) / 10.0 * TAU
				bk.cone(_at(Vector3(cos(a) * 0.5, 1.45, sin(a) * 0.45), Vector3(sin(a) * 0.5, 0, -cos(a) * 0.5)), 0.12, 0.0, 0.25, c, 6, false, Color("#FFFFFF"))
			hk.ellipsoid(_at(Vector3(0.1, 0, 0)), Vector3(0.45, 0.42, 0.45), c, 14, 9)
			hk.ellipsoid(_at(Vector3(0.36, -0.04, 0)), Vector3(0.2, 0.28, 0.32), Color("#7A98D0"), 14, 9, 0.0, Color("#5A78B0"))
			FoeKit.eyes(hk, Vector3(0.48, 0.08, 0), 0.13, 0.065, Color("#7A98D0"), Color("#5AE0FF"))
			hk.torus(_at(Vector3(0.53, -0.16, 0), Vector3(0, 0, PI * 0.5), Vector3(1, 1, 1.6)), 0.08, 0.016, Color(0.15, 0.1, 0.2), 12, 4, PI)
			for zs in [-1.0, 1.0]:
				hk.cone(_at(Vector3(0.55, -0.15, zs * 0.06), Vector3(PI, 0, 0)), 0.025, 0.0, 0.07, Color.WHITE, 5, false)
				hk.tube(Transform3D.IDENTITY, [Vector3(-0.05, 0.3, zs * 0.25), Vector3(-0.1, 0.52, zs * 0.42), Vector3(0.05, 0.62, zs * 0.5)], [0.07, 0.05, 0.015], Color("#E8DCC0"), 8)
			for zs in [-1.0, 1.0]:
				ak.capsule(_at(Vector3(0, -1.0, 0)), 0.2, 1.0, c, 10)
				ak.sphere(Vector3(0.05, -1.0, 0), 0.24, Color("#8CA8D8"), 10, 6)
		5: # Captain Clawde
			var c := Color("#E8503A")
			bk.ellipsoid(_at(Vector3(0, 0.8, 0)), Vector3(0.75, 0.75, 0.6), c, 18, 12, 0.0, c.darkened(0.3))
			for i in range(4): bk.torus(_at(Vector3(0, 0.4 + i * 0.25, 0), Vector3(0, 0, 0.1)), 0.62 - abs(i - 1.5) * 0.12, 0.03, c.darkened(0.25), 18, 4)
			hk.ellipsoid(_at(Vector3(0.1, 0, 0)), Vector3(0.4, 0.35, 0.4), c, 14, 9)
			_eyes(hk, Vector3(0.38, 0.12, 0), 0.15, 0.08)
			for zs in [-1.0, 1.0]: hk.tube(Transform3D.IDENTITY, [Vector3(0.48, -0.08, 0.0), Vector3(0.5, -0.1, zs * 0.16), Vector3(0.44, 0.0, zs * 0.3)], [0.05, 0.04, 0.015], Color("#3A2A2A"), 8)
			hk.ellipsoid(_at(Vector3(-0.05, 0.35, 0)), Vector3(0.6, 0.08, 0.55), Color("#2A2230"), 16, 6)
			hk.ellipsoid(_at(Vector3(-0.05, 0.45, 0)), Vector3(0.35, 0.2, 0.35), Color("#2A2230"), 14, 8, 0.45)
			hk.torus(_at(Vector3(-0.05, 0.42, 0)), 0.34, 0.025, Color("#E8C24A"), 18, 4)
			for zs in [-1.0, 1.0]:
				ak.capsule(_at(Vector3(0.1, -0.4, 0), Vector3(0, 0, -0.5)), 0.1, 0.6, c.darkened(0.1), 8)
				ak.ellipsoid(_at(Vector3(0.6, 0.05, 0)), Vector3(0.4, 0.22, 0.22), c.lightened(0.1), 12, 8)
				ak.cone(_at(Vector3(0.85, 0.2, 0), Vector3(0, 0, -1.3)), 0.14, 0.0, 0.35, c.lightened(0.15), 6, false)
		6: # Jellybop Queen
			var c := Color("#FF7AC0")
			var dots := [Vector3(-0.6, 0.6, 0.5), Vector3(-0.2, 0.9, 0.4), Vector3(-0.7, 0.2, 0.7), Vector3(-0.3, 0.5, -0.8), Vector3(-0.8, 0.4, -0.4), Vector3(0.0, 0.95, -0.3)]
			bk.ellipsoid_fn(_at(Vector3(0, 0.85, 0)), Vector3(0.9, 0.85, 0.8), func(u: Vector3) -> Color:
				if FoeKit.spot(u, dots, 0.04): return MeshKit.glow(Color("#FFE0F0"), 0.5)
				return MeshKit.glow(c.lerp(Color("#FFB8E0"), smoothstep(0.0, 0.9, u.y)), 0.15), 22, 14)
			for i in range(14):
				var a := float(i) / 14.0 * TAU
				bk.sphere(Vector3(cos(a) * 0.85, 0.2 + sin(i * 2.0) * 0.03, sin(a) * 0.75), 0.13, MeshKit.glow(c.lightened(0.2), 0.25), 8, 5)
			bk.torus(_at(Vector3(0.82, 0.68, 0), Vector3(0, 0, PI * 0.5), Vector3(1, 1, 1.6)), 0.1, 0.022, Color(0.45, 0.1, 0.25), 12, 4, PI)
			for zs in [-1.0, 1.0]: bk.ellipsoid(_at(Vector3(0.72, 0.82, zs * 0.42)), Vector3(0.04, 0.06, 0.1), Color("#FF5A8A"), 8, 5)
			head.position = Vector3(0.3, 1.55, 0)
			hk.cone(_at(Vector3(0, 0, 0)), 0.3, 0.32, 0.18, Color("#F6C431"), 14, false)
			for i in range(5):
				var a := float(i) / 5.0 * TAU
				hk.cone(_at(Vector3(cos(a) * 0.3, 0.16, sin(a) * 0.3)), 0.06, 0.0, 0.16, Color("#F6C431"), 6, false)
			_eyes(bk, Vector3(0.7, 1.05, 0), 0.25, 0.1)
			for zs in [-1.0, 1.0]: ak.tube(Transform3D.IDENTITY, [Vector3.ZERO, Vector3(0.2, -0.4, 0), Vector3(0.1, -0.8, 0)], [0.12, 0.1, 0.06], MeshKit.glow(c.lightened(0.15), 0.2), 8)
		7: # Magma Golem: a heap of basalt chunks held together by glowing lava seams
			var c := Color("#4A3A3A")
			bk.ellipsoid(_at(Vector3(0, 0.8, 0)), Vector3(0.85, 0.75, 0.7), MeshKit.glow(Color("#FF6A2A"), 0.8), 14, 9)
			var chunks := [Vector3(0.3, 0.55, 0.45), Vector3(-0.35, 0.5, 0.4), Vector3(0.45, 1.05, 0.25), Vector3(-0.3, 1.15, 0.3), Vector3(0.0, 0.85, 0.6), Vector3(-0.55, 0.8, -0.2), Vector3(0.5, 0.75, -0.35), Vector3(0.0, 1.35, -0.1), Vector3(-0.1, 0.35, -0.45)]
			for i in range(chunks.size()):
				var p: Vector3 = chunks[i]
				bk.rbox(_at(p, Vector3(sin(i * 1.7) * 0.5, cos(i * 2.3) * 0.6, sin(i * 0.9) * 0.4)), Vector3(0.62, 0.52, 0.55) * (0.85 + 0.25 * sin(i * 3.1)), 0.12, c.lightened(0.04 * (i % 3)), c.darkened(0.3))
			hk.rbox(_at(Vector3(0.05, 0.05, 0), Vector3(0, 0, -0.15)), Vector3(0.7, 0.5, 0.62), 0.15, c.lightened(0.05), c.darkened(0.2))
			hk.cone(_at(Vector3(-0.1, 0.28, 0.2), Vector3(0.3, 0, 0.5)), 0.12, 0.0, 0.28, c.darkened(0.1), 6, false)
			hk.cone(_at(Vector3(-0.1, 0.28, -0.2), Vector3(-0.3, 0, 0.5)), 0.12, 0.0, 0.28, c.darkened(0.1), 6, false)
			_eyes(hk, Vector3(0.38, 0.08, 0), 0.15, 0.08, Color("#FFB42E"))
			var g := Fx.glow_sprite(Color(1.0, 0.45, 0.1, 0.4), 3.5); g.position = Vector3(0.2, 0.9, 0.7); body.add_child(g)
			ak.rbox(_at(Vector3(0.05, -0.3, 0), Vector3(0.2, 0, 0.1)), Vector3(0.42, 0.55, 0.4), 0.12, c)
			ak.rbox(_at(Vector3(0.1, -0.8, 0), Vector3(-0.2, 0, -0.1)), Vector3(0.5, 0.5, 0.45), 0.14, c.darkened(0.1))
			ak.box(_at(Vector3(0.12, -0.55, 0.2)), Vector3(0.2, 0.04, 0.04), MeshKit.glow(Color("#FF8A2A"), 0.9))
		8: # Gloom Owl
			var c := Color("#3A2E5A")
			bk.ellipsoid(_at(Vector3(0, 0.85, 0)), Vector3(0.8, 0.85, 0.7), c, 18, 12, 0.0, c.darkened(0.3))
			bk.ellipsoid_fn(_at(Vector3(0.35, 0.75, 0)), Vector3(0.45, 0.6, 0.5), func(u: Vector3) -> Color:
				var sc := Species._st(0.6, Species._fr(u.y * 5.0 + absf(Species._fr(u.z * 3.0) - 0.5)))
				return Color("#6A5A8A").lerp(Color("#8A7AAA"), sc), 18, 12)
			head.position = Vector3(0.4, 1.55, 0)
			hk.sphere(Vector3.ZERO, 0.5, c, 18, 12)
			for zs in [-1.0, 1.0]: hk.ellipsoid(_at(Vector3(0.36, 0.05, zs * 0.2)), Vector3(0.1, 0.24, 0.22), Color("#5A4A7A"), 14, 9)
			_eyes(hk, Vector3(0.42, 0.05, 0), 0.2, 0.13, Color("#B8F0FF"))
			hk.cone(_at(Vector3(0.48, -0.1, 0), Vector3(0, 0, -PI * 0.5)), 0.07, 0.0, 0.15, Color("#FFB42E"), 6, false)
			for zs in [-1.0, 1.0]: hk.cone(_at(Vector3(-0.05, 0.4, zs * 0.25), Vector3(zs * 0.4, 0, -0.3)), 0.1, 0.0, 0.3, c.darkened(0.2), 6, false)
			for zs in [-1.0, 1.0]: ak.blade(_at(Vector3(0, 0, 0), Vector3(zs * -0.6, 0, PI - 0.3)), 1.1, 0.7, c.lightened(0.1), c.darkened(0.2), 6)
		_: # Gearmind
			var c := Color("#A8AEB8")
			bk.rbox(_at(Vector3(0, 0.8, 0)), Vector3(1.4, 1.3, 1.1), 0.18, c, c.darkened(0.3))
			var gear := _node(body, "gear", Vector3(0.0, 0.85, 0.58))
			var gk := MeshKit.new()
			gk.torus(_at(Vector3.ZERO, Vector3(PI * 0.5, 0, 0)), 0.38, 0.08, Color("#D8B45A"), 20, 6)
			for i in range(8):
				var a := float(i) / 8.0 * TAU
				gk.box(_at(Vector3(cos(a) * 0.48, sin(a) * 0.48, 0), Vector3(0, 0, a)), Vector3(0.14, 0.1, 0.1), Color("#D8B45A"))
			gk.sphere(Vector3.ZERO, 0.16, MeshKit.glow(Color("#59E0FF"), 0.7), 10, 6)
			_mi(gear, gk)
			hk.rbox(_at(Vector3(0.05, 0.05, 0)), Vector3(0.7, 0.5, 0.65), 0.1, c.lightened(0.1))
			hk.rbox(_at(Vector3(0.4, 0.08, 0)), Vector3(0.05, 0.14, 0.5), 0.03, MeshKit.glow(Color("#59E0FF"), 0.85))
			hk.cone(_at(Vector3(0, 0.3, 0)), 0.02, 0.02, 0.3, Color("#8E98A8"), 6)
			hk.sphere(Vector3(0, 0.62, 0), 0.06, MeshKit.glow(Color("#FF5A6E"), 0.9), 8, 5)
			for zs in [-1.0, 1.0]:
				ak.cone(_at(Vector3(0, -0.7, 0)), 0.12, 0.12, 0.7, c.darkened(0.15), 10)
				ak.torus(_at(Vector3(0, -0.75, 0)), 0.18, 0.05, Color("#D8B45A"), 14, 5)
				ak.cone(_at(Vector3(0.08, -0.82, 0), Vector3(0, 0, -2.6)), 0.06, 0.0, 0.25, Color("#8E98A8"), 6, false)
				ak.cone(_at(Vector3(-0.08, -0.82, 0), Vector3(0, 0, 2.6)), 0.06, 0.0, 0.25, Color("#8E98A8"), 6, false)
	if bk.count() > 0: _mi(body, bk)
	if hk.count() > 0: _mi(head, hk)
	if ak.count() > 0:
		var m := ak.commit()
		for arm in [al, ar]:
			var mi := MeshInstance3D.new(); mi.mesh = m; mi.material_override = Mats.toon; arm.add_child(mi)
	var sh := Fx.shadow_disc(); sh.scale = Vector3(2.4, 1, 1.8); sh.position.y = 0.03; root.add_child(sh)
	root.set_meta("kind", kind)
	return root

## a: [state, invuln, dying, attackAnim, hpFrac]
static func update(n: Node3D, x: float, y: float, facing: float, a: Array, t: float) -> void:
	n.position = Vector3(x, y, 0.0)
	var yaw := n.get_node("yaw") as Node3D
	# a strong 3/4 turn toward the camera so the boss's face is what the player sees
	yaw.rotation.y = lerp_angle(yaw.rotation.y, -0.7 if facing > 0 else PI + 0.7, 0.12)
	var body := yaw.get_node("body") as Node3D
	var head := body.get_node("head") as Node3D
	var state := int(a[0]); var inv: float = a[1]; var dying: float = a[2]; var atk: float = a[3]
	var breathe := 1.0 + sin(t * 3.0) * 0.025
	body.scale = Vector3(1.0, breathe, 1.0)
	body.rotation = Vector3.ZERO
	head.rotation.z = sin(t * 1.7) * 0.05
	var al := body.get_node("arm_l") as Node3D; var ar := body.get_node("arm_r") as Node3D
	al.rotation.z = sin(t * 2.0) * 0.15; ar.rotation.z = -sin(t * 2.0) * 0.15
	match state:
		2: body.scale = Vector3(1.12, 0.85, 1.12)
		3: body.scale = Vector3(0.9, 1.15, 0.9)
		4: head.rotation.z = 0.25; al.rotation.z = -1.2; ar.rotation.z = -1.2
		5: body.rotation.z = -0.25
		9:
			var k := clampf(dying / 1.6, 0.0, 1.0)
			body.scale = Vector3.ONE * (1.0 - k * 0.6)
			body.rotation.z = sin(dying * 30.0) * 0.1
	var gear := body.get_node_or_null("gear") as Node3D
	if gear: gear.rotation.z = t * (2.0 if state != 4 else 6.0)
	var flash := 0.0
	if inv > 0.0 and int(t * 20.0) % 2 == 0: flash = 0.6
	if atk > 0.0: flash = maxf(flash, 0.0)
	for c in body.find_children("*", "MeshInstance3D", true, false):
		(c as MeshInstance3D).set_instance_shader_parameter("flash", flash)
