class_name Enemies
## The 10 regular enemies in 3D. Each model: root (position) -> yaw (facing) -> body (squash/bob) -> parts.

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

static func _mi(parent: Node3D, k: MeshKit, mat: Material = null) -> MeshInstance3D:
	var mi := MeshInstance3D.new(); mi.mesh = k.commit(); mi.material_override = mat if mat else Mats.toon_static
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	parent.add_child(mi); return mi

static func dyn_mat(n: Node3D, body: Node3D) -> ShaderMaterial:
	if n.has_meta("dyn_mat"):
		return n.get_meta("dyn_mat") as ShaderMaterial
	var m := Mats.make_lit(Mats.toon)
	n.set_meta("dyn_mat", m)
	for c in body.find_children("*", "MeshInstance3D", true, false):
		var mi := c as MeshInstance3D
		if mi.material_override == Mats.toon_static:
			mi.material_override = m
	return m

static func _node(parent: Node3D, name: String, pos := Vector3.ZERO) -> Node3D:
	var n := Node3D.new(); n.name = name; n.position = pos; parent.add_child(n); return n

static func _eyes(k: MeshKit, at: Vector3, spread: float, r: float, angry := true, glow_col = null) -> void:
	if glow_col != null: FoeKit.glow_eyes(k, at, spread, r, glow_col)
	else: FoeKit.eyes(k, at, spread, r, Color(0.16, 0.12, 0.16) if angry else null)

## Leg with a knee: hip -> knee (out and up) -> foot, so bugs stand on proper little legs.
static func _leg(k: MeshKit, hip: Vector3, zs: float, reach: float, col: Color, r := 0.022) -> void:
	var knee := hip + Vector3(reach * 0.15, 0.03, zs * reach * 0.75)
	var foot := Vector3(hip.x + reach * 0.3, 0.0, hip.z + zs * reach * 1.0)
	k.tube(Transform3D.IDENTITY, [hip, knee, foot], [r, r * 0.9, r * 0.7], col, 5)
	k.sphere(foot, r * 1.1, col.lightened(0.1), 5, 3)

static func make(type: int) -> Node3D:
	var root := Node3D.new()
	var yaw := _node(root, "yaw")
	var body := _node(yaw, "body")
	var k := MeshKit.new()
	match type:
		1: # Bumbleen: a glossy ladybug with painted spots, white cheek patches, knee-bent legs
			var shell := Color("#E8442E")
			var spots := [Vector3(0.2, 0.9, 0.5), Vector3(-0.35, 0.8, 0.55), Vector3(0.25, 0.85, -0.5), Vector3(-0.4, 0.75, -0.5), Vector3(-0.8, 0.5, 0.3), Vector3(-0.85, 0.45, -0.3), Vector3(0.6, 0.6, 0.55), Vector3(0.6, 0.6, -0.55)]
			k.ellipsoid_fn(_at(Vector3(-0.04, 0.3, 0)), Vector3(0.36, 0.29, 0.31), func(u: Vector3) -> Color:
				if u.y > 0.05 and absf(u.z) < 0.05 and u.x < 0.75: return Color("#241820")
				return shell.lerp(shell.darkened(0.35), smoothstep(0.3, -0.5, u.y)), 18, 12, 0.3)
			for d in spots:
				var dn := (d as Vector3).normalized()
				var sp := Vector3(-0.04, 0.3, 0) + dn * Vector3(0.36, 0.29, 0.31) * 0.99
				k.ellipsoid(Transform3D(Basis.looking_at(dn, Vector3.UP if absf(dn.y) < 0.95 else Vector3.RIGHT), sp), Vector3(0.055, 0.055, 0.012), Color("#241820"), 10, 4)
			k.ellipsoid(_at(Vector3(-0.03, 0.2, 0)), Vector3(0.33, 0.1, 0.28), Color("#2A2230"), 12, 6)
			FoeKit.gloss(k, Vector3(0.02, 0.53, 0.12), Vector3(0.13, 0.035, 0.06), -0.25)
			var hc := Color("#2A2230")
			k.ellipsoid(_at(Vector3(0.28, 0.27, 0)), Vector3(0.15, 0.15, 0.17), hc, 12, 8)
			for zs in [-1.0, 1.0]:
				k.ellipsoid(_at(Vector3(0.3, 0.37, zs * 0.1)), Vector3(0.06, 0.04, 0.05), Color("#F4F0F0"), 8, 5)
				k.tube(Transform3D.IDENTITY, [Vector3(0.33, 0.38, zs * 0.05), Vector3(0.4, 0.5, zs * 0.1), Vector3(0.36, 0.58, zs * 0.14)], [0.012, 0.01, 0.009], hc, 4)
				k.sphere(Vector3(0.36, 0.58, zs * 0.14), 0.025, hc.lightened(0.15), 6, 4)
				k.cone(_at(Vector3(0.41, 0.2, zs * 0.05), Vector3(0, zs * 0.6, -PI * 0.5)), 0.018, 0.0, 0.06, Color("#3A2E34"), 5, false)
			FoeKit.eyes(k, Vector3(0.37, 0.29, 0), 0.07, 0.05, hc, Color("#FF8A3A"))
			var legs := _node(body, "legs")
			var lk := MeshKit.new()
			for i in range(3):
				for zs in [-1.0, 1.0]: _leg(lk, Vector3(-0.15 + i * 0.14, 0.1, zs * 0.16), zs, 0.16, Color("#2A1E26"), 0.026)
			_mi(legs, lk)
		2: # Spikeshell: a snail with a spiral-painted shell, gradient spikes and eye stalks (not stompable)
			var bodyc := Color("#5BC8B0")
			k.capsule(_at(Vector3(0.05, 0.08, 0), Vector3(0, 0, -PI * 0.5)), 0.12, 0.66, bodyc, 12, bodyc.lightened(0.2))
			k.ellipsoid(_at(Vector3(0.3, 0.17, 0)), Vector3(0.13, 0.15, 0.12), bodyc, 12, 8)
			var sc := Color("#8A5AD0")
			k.ellipsoid_fn(_at(Vector3(-0.05, 0.37, 0)), Vector3(0.28, 0.27, 0.22), func(u: Vector3) -> Color:
				var ang := atan2(u.y, u.x) / TAU
				var band := Species._fr(ang * 1.0 + Vector2(u.x, u.y).length() * 1.8)
				return sc.lerp(sc.lightened(0.35), Species._st(0.5, band)).lerp(sc.darkened(0.3), smoothstep(0.2, -0.6, u.y)), 18, 12)
			FoeKit.gloss(k, Vector3(0.02, 0.56, 0.1), Vector3(0.1, 0.03, 0.06), -0.4)
			for i in range(7):
				var a := -0.2 + i * 0.5
				k.cone(_at(Vector3(-0.05 + cos(a) * 0.25, 0.37 + sin(a) * 0.26, 0), Vector3(0, 0, a - PI * 0.5)), 0.065, 0.0, 0.2, sc.darkened(0.2), 7, false, Color("#FFFFFF"))
			for zs in [-1.0, 1.0]:
				k.tube(Transform3D.IDENTITY, [Vector3(0.33, 0.24, zs * 0.04), Vector3(0.37, 0.36, zs * 0.08)], [0.022, 0.017], bodyc, 6)
				FoeKit.eye(k, Vector3(0.38, 0.39, zs * 0.08), 0.045, zs, bodyc.darkened(0.15), Color("#FF5A6E"))
			k.torus(_at(Vector3(0.42, 0.14, 0), Vector3(0, 0, PI * 0.5), Vector3(1, 1, 1.4)), 0.035, 0.008, Color(0.2, 0.08, 0.12), 10, 4, PI)
		3: # Hopper: a spotted frog with a pale belly, cheek blush, big hind legs and webbed feet
			var g := Color("#6AC84A")
			var spots := [Vector3(-0.3, 0.9, 0.3), Vector3(0.1, 0.95, -0.25), Vector3(-0.6, 0.6, -0.5), Vector3(-0.7, 0.55, 0.5)]
			k.ellipsoid_fn(_at(Vector3(0, 0.25, 0)), Vector3(0.31, 0.23, 0.28), func(u: Vector3) -> Color:
				if u.y < -0.15 and u.x > -0.3: return Color("#E8F4B8")
				if FoeKit.spot(u, spots, 0.05): return g.darkened(0.3)
				return g.lerp(g.lightened(0.15), smoothstep(-0.2, 0.8, u.y)), 18, 12)
			for zs in [-1.0, 1.0]:
				k.ellipsoid(_at(Vector3(0.12, 0.43, zs * 0.12)), Vector3(0.09, 0.08, 0.09), g, 10, 6)
				k.ellipsoid(_at(Vector3(0.25, 0.22, zs * 0.17)), Vector3(0.04, 0.03, 0.03), Color("#FF8A9A"), 8, 4)
			FoeKit.eyes(k, Vector3(0.17, 0.47, 0), 0.12, 0.06, g.darkened(0.15), Color("#FFD23A"))
			k.torus(_at(Vector3(0.24, 0.19, 0), Vector3(0, 0, PI * 0.5), Vector3(1, 1, 1.8)), 0.08, 0.013, Color(0.3, 0.1, 0.12), 12, 4, PI)
			var legs := _node(body, "legs")
			var lk := MeshKit.new()
			for zs in [-1.0, 1.0]:
				lk.ellipsoid(_at(Vector3(-0.14, 0.12, zs * 0.23), Vector3(0, 0, 0.4)), Vector3(0.15, 0.08, 0.07), g.darkened(0.08), 10, 6)
				lk.ellipsoid(_at(Vector3(-0.04, 0.04, zs * 0.27)), Vector3(0.12, 0.03, 0.06), g.darkened(0.15), 8, 4)
				lk.blade(_at(Vector3(0.06, 0.01, zs * 0.27), Vector3(0, 0, -PI * 0.5)), 0.08, 0.09, Color("#4EA03A"), Color("#8AD86A"), 3)
				lk.capsule(_at(Vector3(0.16, 0.06, zs * 0.14), Vector3(zs * 0.3, 0, 0.3)), 0.025, 0.08, g.darkened(0.1), 6)
			_mi(legs, lk)
		4: # Flitbat: fuzzy body with a pale belly, big ears, fangs, and wings with finger bones
			var c := Color("#7A5AB8")
			k.ellipsoid_fn(_at(Vector3(0, 0.25, 0)), Vector3(0.21, 0.21, 0.2), func(u: Vector3) -> Color:
				return c.lerp(Color("#C8B0F0"), smoothstep(0.2, 0.7, u.x) * smoothstep(0.5, -0.2, u.y)), 16, 10)
			k.ellipsoid(_at(Vector3(0.17, 0.22, 0)), Vector3(0.07, 0.06, 0.08), c.lightened(0.2), 10, 6)
			k.sphere(Vector3(0.23, 0.23, 0), 0.025, Color("#FF8AB8"), 6, 4)
			for zs in [-1.0, 1.0]:
				k.cone(_at(Vector3(0.0, 0.4, zs * 0.1), Vector3(zs * 0.35, 0, -0.1)), 0.08, 0.0, 0.2, c, 8, false, c.lightened(0.1))
				k.cone(_at(Vector3(0.02, 0.41, zs * 0.11), Vector3(zs * 0.35, 0, -0.1)), 0.045, 0.0, 0.14, Color("#FF9AC8"), 6, false)
				k.cone(_at(Vector3(0.2, 0.15, zs * 0.04), Vector3(PI, 0, 0)), 0.018, 0.0, 0.06, Color.WHITE, 4, false)
			FoeKit.eyes(k, Vector3(0.14, 0.3, 0), 0.085, 0.05, c.darkened(0.15), Color("#FF4A5A"))
			for zs in [-1.0, 1.0]:
				var wn := _node(body, "wl" if zs < 0 else "wr", Vector3(-0.02, 0.32, zs * 0.15))
				var wk := MeshKit.new()
				wk.blade(_at(Vector3.ZERO, Vector3(zs * -0.75, 0, 0.35)), 0.52, 0.44, c.darkened(0.25), c.lightened(0.1), 6, 0.05)
				wk.blade(_at(Vector3(0.02, -0.02, 0), Vector3(zs * -0.9, 0, 0.75)), 0.36, 0.26, c.darkened(0.35), c, 5, 0.04)
				_mi(wn, wk)
		5: # Seed-pod turret: a striped pod with petals, leaves, angry eyes and a toothy cannon mouth
			var stem := Color("#4E9A44")
			k.cone(_at(Vector3(0, 0, 0)), 0.09, 0.06, 0.32, stem, 10, true, stem.lightened(0.15))
			for a in [0.0, 2.1, 4.2]:
				k.blade(_at(Vector3(0, 0.03, 0), Vector3(0, a, 1.2)), 0.32, 0.17, stem.lightened(0.1), stem.lightened(0.35), 5, 0.1)
			var head := _node(body, "head", Vector3(0, 0.46, 0))
			var hk := MeshKit.new()
			var pod := Color("#D86A9A")
			hk.ellipsoid_fn(_at(Vector3.ZERO), Vector3(0.27, 0.25, 0.25), func(u: Vector3) -> Color:
				var st := Species._st(0.55, Species._fr(atan2(u.z, u.y) / TAU * 8.0))
				return pod.lerp(pod.darkened(0.18), st * smoothstep(0.6, 0.0, u.x)).lerp(pod.lightened(0.15), smoothstep(0.3, 0.9, u.y)), 18, 12)
			FoeKit.gloss(hk, Vector3(0.05, 0.17, 0.12), Vector3(0.09, 0.03, 0.05), -0.3)
			hk.cone(_at(Vector3(0.19, -0.02, 0), Vector3(0, 0, -PI * 0.5)), 0.12, 0.16, 0.13, pod.darkened(0.12), 14, true, Color(0.22, 0.06, 0.12))
			for i in range(8):
				var a := float(i) / 8.0 * TAU
				hk.cone(_at(Vector3(0.32, -0.02 + sin(a) * 0.13, cos(a) * 0.13), Vector3(0, 0, -PI * 0.5) + Vector3(0, 0, 0)), 0.018, 0.0, 0.05, Color.WHITE, 4, false)
			FoeKit.eyes(hk, Vector3(0.12, 0.13, 0), 0.1, 0.055, pod.darkened(0.2), Color("#FFE45A"))
			for i in range(6):
				var a := float(i) / 6.0 * TAU
				hk.blade(_at(Vector3(-0.06, 0.2, 0) + Vector3(cos(a) * 0.08, 0, sin(a) * 0.08), Vector3(sin(a) * 0.6, 0, -cos(a) * 0.6 - 0.2)), 0.16, 0.08, Color("#F6D05A"), Color("#FFF2A0"), 3)
			_mi(head, hk)
		6: # Rock golem: stacked boulder chunks, moss cap, glowing rune seams and eyes, chunky fists
			var r := Color("#8C8A94")
			k.rbox(_at(Vector3(0, 0.36, 0)), Vector3(0.74, 0.6, 0.62), 0.18, r, r.darkened(0.3))
			k.rbox(_at(Vector3(0.04, 0.72, 0), Vector3(0, 0.1, 0.06)), Vector3(0.6, 0.26, 0.54), 0.12, r.lightened(0.06), r.darkened(0.15))
			k.rbox(_at(Vector3(-0.26, 0.6, 0.18), Vector3(0.2, 0.3, 0.1)), Vector3(0.26, 0.22, 0.24), 0.08, r.darkened(0.08))
			for i in range(6):
				var a := float(i) * 1.1
				k.ellipsoid(_at(Vector3(cos(a) * 0.22, 0.87, sin(a) * 0.2)), Vector3(0.16, 0.06, 0.13), Color("#6AB04A").lerp(Color("#8AD06A"), float(i % 2)), 10, 5)
			FoeKit.glow_eyes(k, Vector3(0.36, 0.55, 0), 0.13, 0.065, Color("#FFD24A"), r.darkened(0.2))
			k.box(_at(Vector3(0.34, 0.25, 0.25), Vector3(0, 0, 0.3)), Vector3(0.02, 0.22, 0.02), MeshKit.glow(Color("#7CF5FF"), 0.7))
			k.box(_at(Vector3(0.34, 0.3, -0.2), Vector3(0, 0, -0.4)), Vector3(0.02, 0.18, 0.02), MeshKit.glow(Color("#7CF5FF"), 0.7))
			var arms := _node(body, "arms")
			var ak := MeshKit.new()
			for zs in [-1.0, 1.0]:
				ak.rbox(_at(Vector3(0.02, 0.42, zs * 0.4)), Vector3(0.2, 0.24, 0.18), 0.07, r.darkened(0.06))
				ak.rbox(_at(Vector3(0.08, 0.2, zs * 0.42)), Vector3(0.26, 0.22, 0.24), 0.09, r.darkened(0.12), r.darkened(0.3))
			_mi(arms, ak)
			var crack := _node(body, "crack")
			var ck := MeshKit.new()
			ck.box(_at(Vector3(0.38, 0.35, 0.05), Vector3(0, 0, 0.8)), Vector3(0.02, 0.3, 0.03), MeshKit.glow(Color("#FF8A3A"), 0.8))
			ck.box(_at(Vector3(0.38, 0.28, -0.12), Vector3(0, 0, -0.6)), Vector3(0.02, 0.2, 0.03), MeshKit.glow(Color("#FF8A3A"), 0.8))
			_mi(crack, ck)
			crack.visible = false
		7: # Ember wisp: layered flame (yellow core, orange, red tips), little flame arms and a grin
			k.sphere(Vector3(0, 0.25, 0), 0.17, MeshKit.glow(Color("#FFD060"), 0.9), 14, 9)
			k.cone(_at(Vector3(-0.05, 0.3, 0), Vector3(0, 0, 0.4)), 0.17, 0.0, 0.42, MeshKit.glow(Color("#FF7A2A"), 0.85), 12, false)
			k.cone(_at(Vector3(-0.02, 0.33, 0.05), Vector3(0.2, 0, 0.25)), 0.09, 0.0, 0.3, MeshKit.glow(Color("#FFB040"), 0.9), 8, false)
			k.cone(_at(Vector3(-0.08, 0.3, -0.06), Vector3(-0.25, 0, 0.55)), 0.08, 0.0, 0.26, MeshKit.glow(Color("#FF4A2A"), 0.85), 8, false)
			for zs in [-1.0, 1.0]: k.cone(_at(Vector3(0.0, 0.2, zs * 0.17), Vector3(zs * 1.1, 0, 0.3)), 0.04, 0.0, 0.14, MeshKit.glow(Color("#FF8A3A"), 0.85), 6, false)
			for zs in [-1.0, 1.0]:
				k.ellipsoid(_at(Vector3(0.13, 0.29, zs * 0.06)), Vector3(0.02, 0.04, 0.025), Color(0.25, 0.06, 0.02), 6, 4)
				k.sphere(Vector3(0.145, 0.31, zs * 0.06), 0.008, Color.WHITE, 4, 3)
			k.torus(_at(Vector3(0.15, 0.21, 0), Vector3(0, 0, PI * 0.5), Vector3(1, 1, 1.5)), 0.035, 0.008, Color(0.3, 0.06, 0.02), 10, 4, PI)
			var g := Fx.glow_sprite(Color(1.0, 0.55, 0.15, 0.55), 1.8); g.position = Vector3(0, 0.3, 0.1); body.add_child(g)
		8: # Frost pengo: navy coat, white belly, bandit eye mask, red scarf, flippers and orange feet
			var c := Color("#2E4E8E")
			k.ellipsoid_fn(_at(Vector3(0, 0.33, 0)), Vector3(0.24, 0.32, 0.22), func(u: Vector3) -> Color:
				if u.x > 0.35 and u.y < 0.55: return Color("#F2F8FF")
				return c.lerp(c.lightened(0.2), smoothstep(0.0, 0.9, u.y)), 18, 12)
			k.ellipsoid(_at(Vector3(0.16, 0.5, 0)), Vector3(0.09, 0.06, 0.19), Color("#1A1E2E"), 10, 6)
			k.cone(_at(Vector3(0.22, 0.43, 0), Vector3(0, 0, -PI * 0.5)), 0.05, 0.0, 0.11, Color("#FFB42E"), 8, false, Color("#FF8A2A"))
			FoeKit.eyes(k, Vector3(0.18, 0.51, 0), 0.075, 0.042, c, Color("#7CD8FF"))
			k.torus(_at(Vector3(0.0, 0.27, 0)), 0.2, 0.045, Color("#E23A4A"), 18, 6)
			k.blade(_at(Vector3(-0.15, 0.25, 0.12), Vector3(0, 0, 2.6)), 0.16, 0.08, Color("#E23A4A"), Color("#FF6A7A"), 3)
			for zs in [-1.0, 1.0]:
				k.ellipsoid(_at(Vector3(0.07, 0.03, zs * 0.1)), Vector3(0.1, 0.03, 0.065), Color("#FFB42E"), 8, 4)
				k.ellipsoid(_at(Vector3(-0.02, 0.32, zs * 0.22), Vector3(zs * 0.3, 0, 0.25)), Vector3(0.05, 0.18, 0.04), c.darkened(0.15), 8, 5)
		9: # Bomb beetle: shiny bomb shell with a metal band, cap, sparking fuse, scowl and little feet
			var c := Color("#3A3A4A")
			k.ellipsoid_fn(_at(Vector3(0, 0.3, 0)), Vector3(0.28, 0.28, 0.28), func(u: Vector3) -> Color:
				return c.lerp(Color("#6A6A82"), smoothstep(0.3, 0.9, u.y * 0.6 + u.x * 0.3 + u.z * 0.4)), 18, 12)
			FoeKit.gloss(k, Vector3(0.05, 0.5, 0.14), Vector3(0.1, 0.04, 0.06), -0.5)
			k.torus(_at(Vector3(0, 0.3, 0), Vector3(0, 0, PI * 0.5)), 0.28, 0.025, Color("#B8C0D0"), 20, 5)
			for i in range(4): k.sphere(Vector3(0, 0.3 + sin(i * 1.57) * 0.28, cos(i * 1.57) * 0.28), 0.02, Color("#E8ECF4"), 5, 3)
			k.cone(_at(Vector3(-0.08, 0.55, 0), Vector3(0, 0, 0.4)), 0.06, 0.06, 0.08, Color("#8E98A8"), 10, true, Color("#C8D0DC"))
			k.tube(Transform3D.IDENTITY, [Vector3(-0.1, 0.6, 0), Vector3(-0.16, 0.7, 0), Vector3(-0.12, 0.78, 0)], [0.016, 0.014, 0.012], Color("#C8A878"), 5)
			FoeKit.eyes(k, Vector3(0.23, 0.33, 0), 0.09, 0.05, c.darkened(0.1), Color("#FF5A3A"))
			var spark := _node(body, "spark", Vector3(-0.12, 0.8, 0))
			var g := Fx.glow_sprite(Color(1.0, 0.75, 0.25, 0.8), 0.5); spark.add_child(g)
			var legs := _node(body, "legs")
			var lk := MeshKit.new()
			for i in range(2):
				for zs in [-1.0, 1.0]: _leg(lk, Vector3(-0.1 + i * 0.2, 0.12, zs * 0.14), zs, 0.16, Color("#22222A"), 0.028)
			_mi(legs, lk)
		10: # Gloomling ghost: wavy hem, little arms, glowing eyes and an "o" mouth
			var c := Color("#5A3A8A")
			k.ellipsoid_fn(_at(Vector3(0, 0.32, 0)), Vector3(0.25, 0.25, 0.24), func(u: Vector3) -> Color:
				return c.lerp(c.lightened(0.3), smoothstep(0.0, 0.9, u.y)), 16, 10)
			k.cone(_at(Vector3(-0.02, 0.04, 0)), 0.2, 0.24, 0.28, c.darkened(0.08), 14, false)
			for i in range(6):
				var a := float(i) / 6.0 * TAU
				k.cone(_at(Vector3(cos(a) * 0.16, 0.06, sin(a) * 0.16), Vector3(PI, 0, 0)), 0.07, 0.0, 0.13, c.darkened(0.1), 6, false)
			for zs in [-1.0, 1.0]: k.capsule(_at(Vector3(0.08, 0.24, zs * 0.24), Vector3(zs * 0.9, 0, -0.5)), 0.035, 0.12, c, 6)
			FoeKit.glow_eyes(k, Vector3(0.2, 0.37, 0), 0.08, 0.05, Color("#B8F0FF"))
			k.ellipsoid(_at(Vector3(0.23, 0.24, 0)), Vector3(0.02, 0.035, 0.03), Color(0.12, 0.04, 0.2), 8, 5)
			var m := Mats.make_lit(Mats.toon_alpha)
			m.set_shader_parameter("tint", Color(1, 1, 1, 0.85))
			_mi(body, k, m)
			root.set_meta("dyn_mat", m)
			root.set_meta("type", type)
			return root
	_mi(body, k)
	root.set_meta("type", type)
	return root

## s0 state, s1 squashed, s2 hurt flash, s3 grounded, s4 solid phase (gloomling)
static func update(n: Node3D, type: int, x: float, y: float, facing: float, a: Array, t: float, phase: float) -> void:
	n.position = Vector3(x, y, 0.0)
	var yaw := n.get_node("yaw") as Node3D
	var body := yaw.get_node("body") as Node3D
	var target := -0.62 if facing > 0 else PI + 0.62   # 3/4 toward the camera: faces read
	yaw.rotation.y = lerp_angle(yaw.rotation.y, target, 0.2)
	var squashed: float = a[1]
	var hurt: float = a[2]
	if squashed > 0.0:
		body.scale = Vector3(1.25, 0.28, 1.25)
		return
	# zapper states (bit 2 frozen, bit 4 bubbled; bit 1 is the gloomling's solid phase)
	var st := int(a[4])
	var frozen := st & 2 != 0; var bubbled := st & 4 != 0
	_hp_bar(n, float(a[4]) - float(st))
	if frozen or bubbled or n.has_node("ice") or n.has_node("bubble"):
		Zappers.foe_state(n, body, frozen, bubbled, t)
		if frozen or bubbled: return
	var w := t * 9.0 + phase
	match type:
		1, 9:
			body.scale = Vector3(1.0 + sin(w) * 0.03, 1.0 - sin(w) * 0.03, 1.0)
			body.rotation.z = sin(w * 0.5) * 0.05
			var legs := body.get_node_or_null("legs") as Node3D
			if legs: legs.rotation.x = sin(w * 1.6) * 0.15
			if type == 9:
				var armed := int(a[0]) == 1
				var sp := body.get_node("spark") as Node3D
				sp.scale = Vector3.ONE * (1.0 + (sin(t * 30.0) * 0.5 if armed else sin(t * 10.0) * 0.2))
				if armed or n.has_meta("dyn_mat"):
					dyn_mat(n, body).set_shader_parameter("flash", (0.5 + 0.5 * sin(t * 25.0)) * 0.6 if armed else 0.0)
		2:
			body.scale = Vector3(1.0 + sin(w * 0.7) * 0.05, 1.0, 1.0)
		3:
			var air: float = a[3]
			if air < 0.5: body.scale = Vector3(0.9, 1.15, 0.9)
			else: body.scale = Vector3(1.0 + sin(w * 0.5) * 0.02, 1.0 - sin(w * 0.5) * 0.04, 1.0)
		4:
			var f := sin(t * 22.0 + phase)
			(body.get_node("wl") as Node3D).rotation.x = f * 0.7
			(body.get_node("wr") as Node3D).rotation.x = -f * 0.7
		5:
			var head := body.get_node("head") as Node3D
			var firing := int(a[0]) == 1
			head.scale = Vector3(1.15, 0.85, 1.15) if firing else Vector3(1.0 + sin(w * 0.3) * 0.03, 1.0, 1.0)
		6:
			body.rotation.z = sin(w * 0.4) * 0.06
			(body.get_node("arms") as Node3D).rotation.z = sin(w * 0.4) * 0.3
			(body.get_node("crack") as Node3D).visible = hurt > 0.0 or n.get_meta("cracked", false)
		7:
			body.scale = Vector3.ONE * (1.0 + sin(t * 14.0 + phase) * 0.07)
			body.position.y = sin(t * 3.0 + phase) * 0.06
		8:
			if int(a[0]) == 1:
				body.rotation.z = -1.35
				body.position.y = 0.15
			else:
				body.rotation.z = sin(w * 0.6) * 0.12
				body.position.y = 0.0
		10:
			var solid: float = float(int(a[4]) & 1)
			body.position.y = sin(t * 2.0 + phase) * 0.08
			(n.get_meta("dyn_mat") as ShaderMaterial).set_shader_parameter("tint", Color(1, 1, 1, 0.85 if solid > 0.5 else 0.25))
	if type != 9 and type != 10 and (hurt > 0.0 or n.has_meta("dyn_mat")):
		dyn_mat(n, body).set_shader_parameter("flash", clampf(hurt * 2.5, 0.0, 0.8))


## A little health bar over a foe once a blaster has hit it (the fraction rides in the status slot).
static var _bar_bg: ArrayMesh
static var _bar_fill: ArrayMesh
static func _hp_bar(n: Node3D, frac: float) -> void:
	var bar := n.get_node_or_null("hp") as Node3D
	if frac <= 0.001:
		if bar: bar.visible = false
		return
	if bar == null:
		if _bar_bg == null:
			var kb := MeshKit.new(); kb.rbox(MeshKit.at(Vector3.ZERO), Vector3(0.74, 0.13, 0.04), 0.05, MeshKit.glow(Color(0.12, 0.1, 0.18), 0.6)); _bar_bg = kb.commit()
			var kf := MeshKit.new(); kf.rbox(MeshKit.at(Vector3(0.34, 0, 0)), Vector3(0.68, 0.08, 0.05), 0.035, MeshKit.glow(Color.WHITE, 0.9)); _bar_fill = kf.commit()
		bar = Node3D.new(); bar.name = "hp"; n.add_child(bar)
		var bg := MeshInstance3D.new(); bg.mesh = _bar_bg; bg.material_override = Mats.toon_static; bar.add_child(bg)
		var fill := MeshInstance3D.new(); fill.name = "fill"; fill.mesh = _bar_fill; fill.material_override = Mats.make_lit(Mats.toon); fill.position = Vector3(-0.34, 0, 0.03); bar.add_child(fill)
		bar.position = Vector3(0, 1.15, 0.5)
	bar.visible = true
	var f := bar.get_node("fill") as MeshInstance3D
	f.scale = Vector3(maxf(frac, 0.04), 1, 1)
	(f.material_override as ShaderMaterial).set_shader_parameter("tint", Color(1.0, 0.3, 0.3).lerp(Color(0.45, 1.0, 0.4), frac))
