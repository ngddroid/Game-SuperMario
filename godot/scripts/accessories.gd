class_name Accessories
## Skin accessories (hats, goggles, armour, satchel, cape...) attached to the Creature rig.

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

static func attach(cr: Creature, look: Dictionary, s: Dictionary) -> void:
	var hs: Vector3 = s.get("head_r", Vector3(0.31, 0.27, 0.3))
	var hc: Vector3 = s.get("hc", Vector3(0.04, 0.25, 0))
	var hat: String = look.get("hat", "")
	var body: String = look.get("body", "")
	var k := MeshKit.new()
	match hat:
		"goggles":
			k.torus(_at(hc + Vector3(-0.02, hs.y * 0.45, 0), Vector3(0, 0, 0.25), Vector3(hs.x * 3.25, 1, hs.z * 3.4)), 0.3, 0.018, Color("#5A3A26"), 24, 5)
			for zs in [-1.0, 1.0]:
				var p := Markings.on(hc, hs, Vector3(0.5, 0.78, zs * 0.42), -0.05)
				k.torus(_at(p, Vector3(0, -zs * 0.5, PI * 0.5 - 0.6)), 0.07, 0.022, Color("#C8902E"), 14, 5)
				k.ellipsoid(_at(p, Vector3(0, -zs * 0.5, -0.6)), Vector3(0.025, 0.065, 0.065), MeshKit.glow(Color("#7FD8FF"), 0.35), 10, 6)
		"hat_ninja":
			k.ellipsoid(_at(hc + Vector3(-0.02, 0.06, 0)), hs * Vector3(1.06, 1.04, 1.06), Color("#2B2F3A"), 18, 10, 0.42)
			k.torus(_at(hc + Vector3(0, 0.06, 0), Vector3(0, 0, 0.08), Vector3(hs.x * 3.4, 1, hs.z * 3.4)), 0.3, 0.025, Color("#D9343A"), 24, 5)
			for i in range(2): k.blade(_at(hc + Vector3(-hs.x * 1.0, 0.08, (i - 0.5) * 0.08), Vector3(0, 0, 1.8 + i * 0.3)), 0.3, 0.06, Color("#D9343A"), Color("#A82028"), 4)
		"hat_astro":
			k.torus(_at(hc + Vector3(0, -hs.y * 0.82, 0), Vector3.ZERO, Vector3(1.1, 1, 1.1)), hs.x * 0.95, 0.045, Color("#E8ECF4"), 24, 6)
		"hat_pirate":
			var hp := hc + Vector3(-0.02, hs.y * 0.82, 0)
			k.ellipsoid(_at(hp), Vector3(0.36, 0.06, 0.34), Color("#2A2230"), 18, 6)
			k.ellipsoid(_at(hp + Vector3(0, 0.07, 0)), Vector3(0.22, 0.13, 0.22), Color("#2A2230"), 14, 8, 0.45)
			k.torus(_at(hp + Vector3(0, 0.05, 0)), 0.21, 0.02, Color("#E8C24A"), 20, 4)
			k.sphere(hp + Vector3(0.12, 0.13, 0.12), 0.04, Color.WHITE, 8, 5)
		"hat_knight":
			k.ellipsoid(_at(hc + Vector3(0, 0.04, 0)), hs * Vector3(1.08, 1.06, 1.08), Color("#B8C2D2"), 18, 10, 0.3)
			k.box(_at(Markings.on(hc, hs, Vector3(1, 0.1, 0), -0.1), Vector3.ZERO), Vector3(0.03, 0.04, 0.3), Color("#3A4250"))
			k.tube(Transform3D.IDENTITY, [hc + Vector3(-0.05, hs.y * 1.0, 0), hc + Vector3(-0.15, hs.y * 1.25, 0), hc + Vector3(-0.32, hs.y * 1.15, 0)], [0.05, 0.06, 0.03], Color("#3D7BE0"), 8)
		"hat_robo":
			k.rbox(_at(hc + Vector3(0, 0.02, 0)), hs * 2.12, 0.08, Color("#C8D0DA"), Color("#8E98A8"))
			k.rbox(_at(Markings.on(hc, hs, Vector3(1, 0.15, 0), -0.08)), Vector3(0.04, 0.12, 0.42), 0.02, MeshKit.glow(Color("#59E0FF"), 0.7))
			k.cone(_at(hc + Vector3(0, hs.y * 1.05, 0)), 0.012, 0.012, 0.14, Color("#8E98A8"), 6)
			k.sphere(hc + Vector3(0, hs.y * 1.05 + 0.16, 0), 0.035, MeshKit.glow(Color("#FF5A6E"), 0.8), 8, 5)
		"hat_beanie":
			k.ellipsoid(_at(hc + Vector3(-0.02, hs.y * 0.18, 0)), hs * Vector3(1.05, 1.0, 1.05), Color("#3D7BE0"), 18, 10, 0.5)
			k.torus(_at(hc + Vector3(-0.02, hs.y * 0.22, 0), Vector3.ZERO, Vector3(hs.x * 3.4, 1, hs.z * 3.4)), 0.3, 0.035, Color("#E8F0FF"), 24, 6)
			k.sphere(hc + Vector3(-0.04, hs.y * 1.18, 0), 0.07, Color("#E8F0FF"), 10, 7)
		"hat_wizard":
			var hp := hc + Vector3(-0.03, hs.y * 0.78, 0)
			k.ellipsoid(_at(hp), Vector3(0.38, 0.04, 0.36), Color("#5B3FB8"), 18, 5)
			k.tube(Transform3D.IDENTITY, [hp, hp + Vector3(-0.04, 0.22, 0), hp + Vector3(-0.16, 0.4, 0), hp + Vector3(-0.3, 0.44, 0)], [0.2, 0.13, 0.06, 0.02], Color("#5B3FB8"), 12)
			for p in [Vector3(0.1, 0.12, 0.12), Vector3(-0.05, 0.25, 0.08), Vector3(0.05, 0.06, -0.15)]:
				k.gem(_at(hp + p, Vector3(PI * 0.5, 0, 0), Vector3(1, 0.3, 1)), 0.035, 0.035, MeshKit.glow(Color("#FFE45A"), 0.8), 5)
		"hat_samurai":
			k.ellipsoid(_at(hc + Vector3(0, 0.05, 0)), hs * Vector3(1.08, 1.04, 1.08), Color("#3A2A2E"), 18, 10, 0.4)
			k.torus(_at(hc + Vector3(0, 0.02, 0), Vector3.ZERO, Vector3(1.15, 1, 1.15)), hs.x * 1.0, 0.03, Color("#B0282E"), 24, 5)
			var cp := Markings.on(hc, hs, Vector3(0.6, 0.9, 0), -0.08)
			k.torus(_at(cp, Vector3(0, 0, PI * 0.5 + 0.2)), 0.12, 0.022, MeshKit.glow(Color("#F6C431"), 0.2), 14, 5, PI)
		"hat_hero":
			for zs in [-1.0, 1.0]:
				k.ellipsoid(_at(Markings.on(hc, hs, Vector3(0.74, 0.06, zs * 0.42), -0.05), Vector3(0, -zs * 0.5, 0)), Vector3(0.035, 0.1, 0.1), Color("#1E1A2A"), 10, 6)
			k.torus(_at(hc + Vector3(0, 0.03, 0), Vector3(0, 0, 0.05), Vector3(hs.x * 3.35, 1, hs.z * 3.35)), 0.3, 0.03, Color("#1E1A2A"), 24, 5)
		"hat_crown":
			var hp := hc + Vector3(-0.02, hs.y * 0.86, 0)
			k.cone(_at(hp), 0.16, 0.17, 0.09, Color("#F6C431"), 14, false)
			for i in range(5):
				var a := float(i) / 5.0 * TAU
				k.cone(_at(hp + Vector3(cos(a) * 0.15, 0.08, sin(a) * 0.15)), 0.035, 0.0, 0.08, Color("#F6C431"), 6, false)
			for i in range(3):
				var a := float(i) / 3.0 * TAU + 0.5
				k.sphere(hp + Vector3(cos(a) * 0.165, 0.045, sin(a) * 0.165), 0.025, MeshKit.glow([Color("#FF4A6A"), Color("#4AC8FF"), Color("#5BD14A")][i], 0.6), 6, 4)
	if look.get("patch", false):
		k.ellipsoid(_at(Markings.on(hc, hs, Vector3(0.74, 0.1, 0.42), -0.05), Vector3(0, -0.5, 0)), Vector3(0.03, 0.08, 0.075), Color("#1E1A1E"), 10, 6)
		k.torus(_at(hc + Vector3(0, 0.12, 0), Vector3(0.0, 0, -0.5), Vector3(hs.x * 3.3, 1, hs.z * 3.3)), 0.3, 0.012, Color("#1E1A1E"), 24, 4)
	if k.count() > 0: cr._mi(cr.head, k)
	if hat == "hat_astro":
		var dome := MeshKit.new()
		dome.ellipsoid(_at(hc), hs * 1.32, Color(0.7, 0.9, 1.0), 18, 12)
		var mi := cr._mi(cr.head, dome)
		var m := Mats.make_lit(Mats.toon_alpha)
		m.set_shader_parameter("tint", Color(0.8, 0.95, 1.0, 0.18))
		mi.material_override = m
	_outfit(cr, hat, s)
	# body items
	var b := MeshKit.new()
	match body:
		"satchel":
			b.rbox(_at(Vector3(-0.06, 0.02, 0.18), Vector3(0, 0.2, 0)), Vector3(0.16, 0.13, 0.07), 0.025, Color("#8A5A30"), Color("#6A4024"))
			b.rbox(_at(Vector3(-0.02, 0.06, 0.215), Vector3(0, 0.2, 0)), Vector3(0.1, 0.04, 0.02), 0.01, Color("#C8902E"))
			b.torus(_at(Vector3(0, 0.15, 0), Vector3(0.55, 0, 0.5), Vector3(1, 1, 1.15)), 0.19, 0.014, Color("#6A4024"), 22, 4)
		"suit_astro":
			b.ellipsoid(_at(Vector3(0, 0.11, 0)), Vector3(0.215, 0.2, 0.195), Color("#E8ECF4"), 14, 9, 0.0, Color("#B8C0D0"))
			b.rbox(_at(Vector3(0.18, 0.14, 0)), Vector3(0.05, 0.08, 0.12), 0.02, MeshKit.glow(Color("#59E0FF"), 0.6))
			b.rbox(_at(Vector3(-0.2, 0.15, 0)), Vector3(0.12, 0.2, 0.2), 0.04, Color("#C8D0DA"))
		"armor_body":
			b.ellipsoid(_at(Vector3(0.02, 0.13, 0)), Vector3(0.215, 0.19, 0.2), Color("#B8C2D2"), 14, 9, 0.0, Color("#7A8496"))
			b.gem(_at(Vector3(0.2, 0.14, 0), Vector3(0, 0, -PI * 0.5), Vector3(1, 0.4, 1)), 0.05, 0.05, MeshKit.glow(Color("#FFD24A"), 0.5), 6)
	if hat == "hat_hero" or s.get("id", "") == "hero":
		b.blade(_at(Vector3(-0.16, 0.3, 0), Vector3(0, 0, PI - 0.15)), 0.5, 0.42, Color("#E23A4A"), Color("#A81E2E"), 6, 0.08)
	if b.count() > 0: cr._mi(cr.body, b)

## Skin outfits painted onto a shell just outside the body, plus a few trims, so each skin is a whole look.
static func _outfit(cr: Creature, hat: String, s: Dictionary) -> void:
	var r: Vector3 = cr.prof["body_r"] * 1.045
	var cy: float = cr.prof["body_r"].y * 0.58
	var painter: Callable
	var k := MeshKit.new()
	var trims := MeshKit.new()
	match hat:
		"hat_ninja":
			painter = func(u: Vector3) -> Color: return Color("#2B2F3A").lerp(Color("#3A4050"), smoothstep(0.3, 0.8, u.y))
			trims.torus(_at(Vector3(0, cy - r.y * 0.25, 0), Vector3.ZERO, Vector3(r.x / r.z, 1, 1)), r.z * 0.96, 0.02, Color("#D9343A"), 22, 5)
		"hat_pirate":
			painter = func(u: Vector3) -> Color: return Color("#F2EEE6") if fposmod(u.y * 4.0 + 0.5, 1.0) < 0.5 else Color("#2E4A8A")
			trims.torus(_at(Vector3(0, cy - r.y * 0.3, 0), Vector3(0, 0, 0.1), Vector3(r.x / r.z, 1, 1)), r.z * 0.97, 0.03, Color("#D9343A"), 22, 5)
		"hat_knight":
			painter = func(u: Vector3) -> Color: return Color("#C8D0DC").lerp(Color("#8E98A8"), smoothstep(0.4, -0.4, u.y)).lerp(Color("#3D7BE0"), smoothstep(0.55, 0.75, u.x) * smoothstep(0.5, 0.2, absf(u.z)))
		"hat_robo":
			painter = func(u: Vector3) -> Color: return Color("#C8D0DA").lerp(Color("#8E98A8"), Species._st(0.5, fposmod(u.y * 3.0, 1.0)))
			trims.rbox(_at(Vector3(r.x * 0.95, cy + 0.02, 0)), Vector3(0.03, 0.09, 0.12), 0.015, MeshKit.glow(Color("#59E0FF"), 0.7))
		"hat_beanie":
			painter = func(u: Vector3) -> Color: return Color("#3D7BE0").lerp(Color("#E8F0FF"), Species._st(0.6, fposmod(u.y * 3.5, 1.0)))
		"hat_wizard":
			painter = func(u: Vector3) -> Color:
				var col := Color("#5B3FB8").lerp(Color("#3A2A8A"), smoothstep(0.4, -0.6, u.y))
				var st := Species._fr(sin(u.x * 41.0) * sin(u.z * 37.0 + u.y * 13.0) * 43758.0)
				return col.lerp(Color("#FFE45A"), Species._st(0.97, st))
		"hat_samurai":
			painter = func(u: Vector3) -> Color: return Color("#B0282E").lerp(Color("#3A2A2E"), Species._st(0.5, fposmod(u.y * 4.0, 1.0)) * 0.6)
			trims.torus(_at(Vector3(0, cy - r.y * 0.25, 0), Vector3.ZERO, Vector3(r.x / r.z, 1, 1)), r.z * 0.97, 0.025, Color("#F6C431"), 22, 5)
		"hat_hero":
			painter = func(u: Vector3) -> Color: return Color("#2A2A3A").lerp(Color("#E23A4A"), smoothstep(0.55, 0.75, u.x) * smoothstep(0.6, 0.1, absf(u.y - 0.1)))
			trims.gem(_at(Vector3(r.x * 0.96, cy + 0.03, 0), Vector3(0, 0, -PI * 0.5), Vector3(1, 0.4, 1)), 0.05, 0.05, MeshKit.glow(Color("#FFD24A"), 0.5), 5)
		"hat_crown":
			painter = func(u: Vector3) -> Color: return Color("#B0282E").lerp(Color("#FFFDF4"), smoothstep(0.55, 0.7, u.x) * 0.0 + Species._st(-0.55, -u.y) * 1.0).lerp(Color("#F6C431"), smoothstep(0.06, 0.0, absf(u.z)) * smoothstep(0.4, 0.7, u.x))
			trims.torus(_at(Vector3(0, cy - r.y * 0.62, 0), Vector3.ZERO, Vector3(r.x / r.z, 1, 1)), r.z * 0.95, 0.035, Color("#FFFDF4"), 22, 6)
		"goggles":
			if s.get("fur_l") != null and (s["fur"] as Color).v < 0.5:   # Moon Shadow: a dark cloak
				painter = func(u: Vector3) -> Color: return Color("#2A2040").lerp(Color("#4A3A70"), smoothstep(-0.2, 0.8, u.y))
	if painter.is_valid():
		k.ellipsoid_fn(_at(Vector3(0, cy, 0)), r, painter, 18, 12, 0.32)
		cr._mi(cr.body, k)
	if trims.count() > 0: cr._mi(cr.body, trims)
