class_name SpeciesHead
## Builds a species' head (skull, snout, nose, face markings, extras) and its eyes. Head space: pivot at the neck,
## model faces +X, +Z is the character's near side. Returns anchor points the rig uses (eyes, mouth, ears, hats).

static func _at(pos: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(pos, r, s)

const BEAKS := ["beak", "hook", "bill", "toucan", "flamingo", "beakdino"]

static func build(k: MeshKit, spec: Dictionary, p: Dictionary) -> Dictionary:
	var cr: Vector3 = p["cr"]
	var cc := Vector3(0.04, cr.y * 0.92, 0.0)
	var fur: Color = spec["fur"]; var furl: Color = spec.get("fur_l", fur.lightened(0.2))
	var cream: Color = spec.get("cream", furl.lightened(0.3)); var nose_c: Color = spec.get("nose", Color("#2A1A14"))
	var dark: Color = spec.get("dark", fur.darkened(0.5))
	var muz: Color = spec.get("muzzle_col", cream)
	if p.get("muzzle", "") == "pink": muz = Color("#F4B8B0")
	k.ellipsoid_fn(_at(cc), cr, Species.head_painter(spec, p), 22, 15)
	var out := {"cc": cc, "cr": cr, "mouth": cc + Vector3(cr.x * 0.86, -cr.y * 0.42, 0.0), "mouth_s": 1.0, "beak": p["snout"] in BEAKS}
	var front := cc + Vector3(cr.x * 0.8, -cr.y * 0.3, 0.0)
	var L: float = p.get("snout_len", 0.1); var W: float = p.get("snout_w", 0.1); var H: float = p.get("snout_h", 0.1)
	# cheek fluff (foxes, cats, red pandas)
	var ch: int = p.get("cheeks", 0)
	for zs in [-1.0, 1.0]:
		for i in range(ch):
			var a := -0.35 + i * 0.35
			k.cone(_at(cc + Vector3(cr.x * 0.05, -cr.y * 0.3 + a * 0.12, zs * cr.z * 0.82), Vector3(zs * -1.75, 0, a)), 0.075, 0.0, 0.13 + 0.02 * i, furl if i % 2 == 0 else cream, 8, false, cream)
	match p["snout"]:
		"canine":
			var sc := front + Vector3(L * 0.42, -0.01, 0.0)
			var painter := func(u: Vector3) -> Color: return fur.lerp(muz, smoothstep(0.15, -0.35, u.y) * 0.9 + smoothstep(0.2, 0.9, u.x) * 0.15)
			k.ellipsoid_fn(_at(sc, Vector3(0, 0, -0.12)), Vector3(L * 0.62, H * 0.55, W * 0.58), painter, 14, 9)
			out["nose_p"] = sc + Vector3(L * 0.6, H * 0.18, 0.0)
			out["mouth"] = sc + Vector3(L * 0.38, -H * 0.42, 0.0); out["mouth_s"] = 0.9
		"feline":
			for zs in [-1.0, 1.0]: k.sphere(front + Vector3(0.025, -0.015, zs * W * 0.42), W * 0.52, muz, 10, 7)
			k.sphere(front + Vector3(0.0, -0.075, 0.0), W * 0.38, muz.darkened(0.04), 8, 5)
			out["nose_p"] = front + Vector3(0.07, 0.04, 0.0)
			out["mouth"] = front + Vector3(0.075, -0.045, 0.0); out["mouth_s"] = 0.8
		"ursine", "round":
			var sc := front + Vector3(L * 0.3, -0.01, 0.0)
			k.ellipsoid(_at(sc), Vector3(L * 0.8 + 0.03, H * 0.62, W * 0.68), muz if p["snout"] == "ursine" else furl, 12, 8)
			out["nose_p"] = sc + Vector3(L * 0.82 + 0.02, H * 0.3, 0.0)
			out["mouth"] = sc + Vector3(L * 0.7 + 0.02, -H * 0.38, 0.0)
		"rodent":
			var sc := front + Vector3(L * 0.45, 0.0, 0.0)
			for zs in [-1.0, 1.0]: k.sphere(sc + Vector3(0.0, -0.01, zs * W * 0.38), W * 0.5, muz, 10, 7)
			out["nose_p"] = sc + Vector3(L * 0.65 + 0.03, 0.035, 0.0)
			out["mouth"] = sc + Vector3(0.05, -0.05, 0.0); out["mouth_s"] = 0.8
		"hoof":
			var sc := cc + Vector3(cr.x * 0.68 + L * 0.35, -cr.y * 0.38, 0.0)
			var mc := muz
			if p["id"] in ["pony", "unicorn", "zebra", "deer", "moose", "giraffe"]: mc = fur.darkened(0.25) if p["id"] != "unicorn" else Color("#F2D8E8")
			if p["id"] == "zebra": mc = Color("#2A2630")
			var painter := func(u: Vector3) -> Color: return fur.lerp(mc, smoothstep(0.0, 0.6, u.x))
			k.ellipsoid_fn(_at(sc, Vector3(0, 0, -0.25)), Vector3(L * 0.7, H * 0.55, W * 0.52), painter, 14, 9)
			for zs in [-1.0, 1.0]: k.ellipsoid(_at(sc + Vector3(L * 0.62, H * 0.02, zs * W * 0.22), Vector3(0, zs * 0.4, 0)), Vector3(0.012, 0.022, 0.016), nose_c.darkened(0.3), 6, 4)
			out["mouth"] = sc + Vector3(L * 0.45, -H * 0.42, 0.0); out["mouth_s"] = 0.9
			out["no_nose"] = true
		"pig":
			var sc := front + Vector3(0.02, 0.0, 0.0)
			k.cone(_at(sc, Vector3(0, 0, -PI * 0.5)), 0.085, 0.08, 0.075, furl, 14, true, furl.lightened(0.15))
			for zs in [-1.0, 1.0]: k.ellipsoid(_at(sc + Vector3(0.078, 0.0, zs * 0.03)), Vector3(0.006, 0.022, 0.012), Color("#8A4A4A"), 6, 4)
			out["mouth"] = sc + Vector3(0.0, -0.08, 0.0)
			out["no_nose"] = true
		"primate":
			var fc: Color = spec.get("face_col", cream)
			if p["id"] == "gorilla": fc = Color("#4A4650")
			k.ellipsoid(_at(cc + Vector3(cr.x * 0.66, -cr.y * 0.1, 0.0)), Vector3(0.075, cr.y * 0.6, cr.z * 0.72), fc, 14, 9)
			k.ellipsoid(_at(cc + Vector3(cr.x * 0.82, -cr.y * 0.42, 0.0)), Vector3(0.075, 0.07, 0.11), fc.lightened(0.06), 12, 8)
			for zs in [-1.0, 1.0]: k.ellipsoid(_at(cc + Vector3(cr.x * 1.0, -cr.y * 0.3, zs * 0.025)), Vector3(0.008, 0.012, 0.01), Color("#2A1A14"), 5, 3)
			out["mouth"] = cc + Vector3(cr.x * 1.04, -cr.y * 0.52, 0.0)
			out["no_nose"] = true
		"beak":
			var bc: Color = spec.get("beak", Color("#FF9F2E"))
			k.cone(_at(front + Vector3(-0.01, 0.06, 0.0), Vector3(0, 0, -PI * 0.5), Vector3(1, 1, 0.85)), W, 0.0, L, bc, 10, false, bc.lightened(0.2))
			k.cone(_at(front + Vector3(-0.01, 0.03, 0.0), Vector3(0, 0, -PI * 0.5 - 0.25), Vector3(1, 0.6, 0.8)), W * 0.8, 0.0, L * 0.8, bc.darkened(0.15), 10, false)
		"hook":
			var bc: Color = spec.get("beak", Color("#3A3A40") if p["id"] == "parrot" else Color("#C89A3A"))
			k.tube(Transform3D.IDENTITY, [front + Vector3(-0.02, 0.1, 0.0), front + Vector3(L * 0.6, 0.11, 0.0), front + Vector3(L, 0.02, 0.0), front + Vector3(L * 0.85, -0.05, 0.0)], [W, W * 0.8, W * 0.5, W * 0.2], bc, 10)
		"bill":
			var bc: Color = spec.get("bill", spec.get("beak", Color("#FFA53A")))
			k.ellipsoid(_at(front + Vector3(L * 0.55, 0.0, 0.0)), Vector3(L * 0.75, 0.032, W * 1.25), bc, 12, 6)
			k.ellipsoid(_at(front + Vector3(L * 0.5, -0.03, 0.0)), Vector3(L * 0.65, 0.025, W * 1.1), bc.darkened(0.12), 12, 6)
		"toucan":
			var bc: Color = spec.get("beak", Color("#FF9A2A"))
			var painter := func(u: Vector3) -> Color: return Color("#FFE04A").lerp(bc, smoothstep(-0.6, 0.3, u.x)).lerp(Color("#2A2228"), smoothstep(0.75, 0.95, u.x))
			k.ellipsoid_fn(_at(front + Vector3(L * 0.5, 0.03, 0.0), Vector3(0, 0, -0.18)), Vector3(L * 0.62, 0.085, 0.075), painter, 14, 8)
		"flamingo":
			k.tube(Transform3D.IDENTITY, [front + Vector3(-0.01, 0.04, 0.0), front + Vector3(L * 0.5, 0.05, 0.0), front + Vector3(L * 0.85, -0.03, 0.0), front + Vector3(L * 0.8, -0.1, 0.0)], [0.045, 0.04, 0.03, 0.014], Color("#F6E8E0"), 8, [Color("#F6E8E0"), Color("#F6E8E0"), Color("#2A2228"), Color("#2A2228")])
		"reptile", "croc", "dino":
			var sc := front + Vector3(L * 0.4, 0.02, 0.0)
			var hh := H * (0.45 if p["snout"] == "croc" else 0.55)
			k.ellipsoid(_at(sc), Vector3(L * 0.62 + 0.02, hh, W * 0.55), fur, 14, 8)
			k.ellipsoid(_at(sc + Vector3(-0.01, -hh * 0.55, 0.0)), Vector3(L * 0.58 + 0.02, hh * 0.45, W * 0.5), spec.get("belly", furl), 12, 6)
			var n := 5 if p["snout"] == "croc" else 3
			for zs in [-1.0, 1.0]:
				for i in range(n):
					k.cone(_at(sc + Vector3(L * 0.5 - i * L * 0.22, -hh * 0.35, zs * W * 0.42), Vector3(PI, 0, 0)), 0.014, 0.0, 0.035, Color("#FFFDF0"), 5, false)
			for zs in [-1.0, 1.0]: k.sphere(sc + Vector3(L * 0.6 + 0.01, hh * 0.65, zs * 0.03), 0.018, fur.darkened(0.15), 6, 4)
			out["mouth"] = sc + Vector3(L * 0.55, -hh * 0.25, 0.0); out["mouth_s"] = 1.1
			out["no_nose"] = true
		"beakdino":
			var bc := Color("#E8D8B8")
			k.ellipsoid(_at(front + Vector3(L * 0.3, 0.0, 0.0)), Vector3(L * 0.6, H * 0.5, W * 0.5), fur, 12, 8)
			k.cone(_at(front + Vector3(L * 0.75, -0.02, 0.0), Vector3(0, 0, -PI * 0.5 - 0.3)), 0.05, 0.0, 0.1, bc, 8, false)
			out["no_nose"] = true
		"wide":
			k.torus(_at(cc + Vector3(cr.x * 0.86, -cr.y * 0.32, 0.0), Vector3(0, 0, PI * 0.5), Vector3(1, 1, 2.6)), 0.07, 0.01, fur.darkened(0.45), 14, 4, PI)
			out["mouth"] = cc + Vector3(cr.x * 0.92, -cr.y * 0.42, 0.0); out["mouth_s"] = 1.2
			out["no_nose"] = true
		"trunk":
			var b := front + Vector3(0.0, 0.04, 0.0)
			k.tube(Transform3D.IDENTITY, [b, b + Vector3(0.1, -0.04, 0.0), b + Vector3(0.17, -0.14, 0.0), b + Vector3(0.18, -0.26, 0.0), b + Vector3(0.22, -0.3, 0.0)], [0.075, 0.06, 0.048, 0.04, 0.035], fur, 12)
			out["mouth"] = cc + Vector3(cr.x * 0.7, -cr.y * 0.62, 0.0)
			out["no_nose"] = true
		"none":
			pass
	# nose
	if not out.get("no_nose", false) and not out["beak"]:
		var np: Vector3 = out.get("nose_p", front + Vector3(0.05, 0.03, 0.0))
		var ns: float = p.get("nose_size", 1.0)
		match p.get("nose", "oval"):
			"tri": k.cone(_at(np, Vector3(0, 0, -PI * 0.5)), 0.026 * ns, 0.004, 0.022, Color("#F08BA6") if spec.get("nose") == null or p["fam"] == "feline" else nose_c, 3, true)
			"small": k.ellipsoid(_at(np), Vector3(0.018, 0.016, 0.024) * ns, Color("#F48EA2") if p["fam"] == "rodent" else nose_c, 8, 5)
			"big": k.ellipsoid(_at(np), Vector3(0.03, 0.026, 0.045) * ns, nose_c, 10, 6)
			"koala": k.ellipsoid(_at(np + Vector3(0.0, -0.02, 0.0)), Vector3(0.045, 0.07, 0.055) * ns, Color("#3A3036"), 10, 7)
			"dots":
				for zs in [-1.0, 1.0]: k.sphere(np + Vector3(0, 0, zs * 0.03), 0.01, nose_c, 5, 3)
			"nostrils":
				for zs in [-1.0, 1.0]: k.ellipsoid(_at(np + Vector3(0, 0, zs * 0.022)), Vector3(0.008, 0.012, 0.01), nose_c.darkened(0.3), 5, 3)
			"none": pass
			_: k.ellipsoid(_at(np), Vector3(0.026, 0.022, 0.034) * ns, nose_c, 9, 6)
		if p.get("nose", "") in ["oval", "big", "koala"]:
			k.sphere(np + Vector3(0.012, 0.012, 0.01), 0.007, MeshKit.glow(Color.WHITE, 0.6), 5, 3)
	_face_bits(k, spec, p, out, cc, cr)
	_extras(k, spec, p, out, cc, cr)
	return out

static func _face_bits(k: MeshKit, spec: Dictionary, p: Dictionary, out: Dictionary, cc: Vector3, cr: Vector3) -> void:
	var ey: float = p.get("eye_y", 0.1)
	match p.get("face", "none"):
		"rufi":
			for zs in [-1.0, 1.0]:
				k.ellipsoid(_at(Markings.on(cc, cr, Vector3(0.72, ey + 0.32, zs * 0.42), 0.02), Vector3(0, -zs * 0.45, 0)), Vector3(0.028, 0.024, 0.05), spec.get("cream", Color.WHITE), 8, 5)
				k.ellipsoid(_at(Markings.on(cc, cr, Vector3(0.72, ey - 0.4, zs * 0.55), 0.02), Vector3(0, -zs * 0.55, 0)), Vector3(0.026, 0.07, 0.034), spec.get("tear", Color("#B44E25")), 8, 5)
		"panda":
			for zs in [-1.0, 1.0]:
				k.ellipsoid(_at(Markings.on(cc, cr, Vector3(0.75, ey, zs * 0.42), 0.04), Vector3(0, -zs * 0.5, zs * 0.4)), Vector3(0.03, 0.085, 0.065), Color("#24222A"), 10, 6)
		"tear":
			for zs in [-1.0, 1.0]:
				var a := Markings.on(cc, cr, Vector3(0.8, ey - 0.1, zs * 0.3), -0.01)
				k.tube(Transform3D.IDENTITY, [a, a + Vector3(0.02, -0.06, zs * 0.01), a + Vector3(0.04, -0.11, -zs * 0.005)], [0.009, 0.008, 0.006], Color("#2A2228"), 4)
		"sloth":
			pass
	if p.get("brow", false):
		k.ellipsoid(_at(cc + Vector3(cr.x * 0.7, cr.y * 0.3, 0.0)), Vector3(0.06, 0.04, cr.z * 0.75), (spec["fur"] as Color).darkened(0.25), 12, 6)

static func _extras(k: MeshKit, spec: Dictionary, p: Dictionary, out: Dictionary, cc: Vector3, cr: Vector3) -> void:
	var fur: Color = spec["fur"]; var furl: Color = spec.get("fur_l", fur.lightened(0.2))
	var mouth: Vector3 = out["mouth"]
	if p.get("whiskers", false):
		var wp: Vector3 = out.get("nose_p", mouth + Vector3(-0.02, 0.05, 0.0))
		for zs in [-1.0, 1.0]:
			for i in range(3):
				k.box(_at(wp + Vector3(-0.025, -0.02 - i * 0.012, zs * 0.075), Vector3(0, zs * 0.25, (i - 1) * 0.2)), Vector3(0.12, 0.004, 0.004), Color(1, 1, 1, 1).darkened(0.1) if fur.v < 0.35 else (spec.get("dark", fur.darkened(0.5)) as Color))
	if p.get("teeth", false):
		k.rbox(_at(mouth + Vector3(0.008, -0.022, 0.0)), Vector3(0.016, 0.04, 0.052), 0.006, Color("#FFFDF4"))
	if p.get("fangs", false):
		for zs in [-1.0, 1.0]: k.cone(_at(mouth + Vector3(0.0, -0.005, zs * 0.025), Vector3(PI, 0, 0)), 0.01, 0.0, 0.025, Color.WHITE, 4, false)
	if p.get("tusks", false):
		for zs in [-1.0, 1.0]:
			var b := cc + Vector3(cr.x * 0.8, -cr.y * 0.5, zs * 0.08)
			k.tube(Transform3D.IDENTITY, [b, b + Vector3(0.06, -0.04, zs * 0.02), b + Vector3(0.1, 0.0, zs * 0.03)], [0.022, 0.016, 0.006], Color("#FFF8E8"), 6)
	if p.get("mane", false):
		var mc: Color = spec.get("c_mane", spec.get("mane", fur.darkened(0.3)))
		if p["id"] == "unicorn": mc = Color("#FF9AD5")
		if p["fam"] == "feline":
			for i in range(14):
				var a := float(i) / 14.0 * TAU
				var d := Vector3(-0.25, sin(a), cos(a)).normalized()
				k.cone(_at(cc + Vector3(-0.03, 0.0, 0.0) + Vector3(0.0, d.y * cr.y, d.z * cr.z) * 1.0, Vector3(a, 0, 0)), 0.11, 0.0, 0.2, mc.lerp(mc.darkened(0.25), float(i % 3) / 3.0), 7, false)
		else:
			var cols := [Color("#FF9AD5"), Color("#9AD8FF"), Color("#C8A8FF"), Color("#FFE08A")] if p["id"] == "unicorn" else [mc]
			for i in range(7):
				var y := cr.y * (0.95 - i * 0.22)
				k.ellipsoid(_at(cc + Vector3(-cr.x * 0.25 - i * 0.025, y, 0.0), Vector3(0, 0, 0.4)), Vector3(0.05, 0.08, 0.04), cols[i % cols.size()], 8, 5)
	if p.get("unihorn", false):
		var hp := Markings.on(cc, cr, Vector3(0.55, 0.85, 0.0), 0.05)
		k.cone(_at(hp, Vector3(0, 0, -0.35)), 0.045, 0.0, 0.26, MeshKit.glow(Color("#FFE58A"), 0.35), 10, false, MeshKit.glow(Color.WHITE, 0.5))
		for i in range(4): k.torus(_at(hp + Vector3(sin(0.35) * 0.05 * i, cos(0.35) * 0.05 * i + 0.03, 0.0), Vector3(0, 0, -0.35)), 0.038 - i * 0.008, 0.008, Color("#F7C84A"), 10, 4)
	if p.get("rhorn", false):
		var hc := Color("#E8E0D0")
		k.cone(_at(mouth + Vector3(-0.02, 0.16, 0.0), Vector3(0, 0, -0.45)), 0.055, 0.0, 0.2, hc, 8, false)
		k.cone(_at(mouth + Vector3(-0.12, 0.2, 0.0), Vector3(0, 0, -0.3)), 0.035, 0.0, 0.1, hc, 8, false)
	if p.get("beard", false):
		k.cone(_at(mouth + Vector3(-0.03, -0.03, 0.0), Vector3(PI, 0, 0.2)), 0.035, 0.0, 0.11, fur.darkened(0.25), 6, false)
	if p.get("crest", false):
		var cc2: Color = Color("#E5484D") if p["id"] == "parrot" else furl
		for i in range(3): k.blade(_at(cc + Vector3(-0.02 - i * 0.04, cr.y * 0.92, 0.0), Vector3(0, 0, 0.3 + i * 0.25)), 0.14 - i * 0.02, 0.05, cc2, cc2.lightened(0.2), 4)
	if p.get("gills", false):
		var gc: Color = spec.get("gills", Color("#FF7AA8"))
		for zs in [-1.0, 1.0]:
			for i in range(3):
				var b := cc + Vector3(-0.04, cr.y * 0.35 - i * 0.09, zs * cr.z * 0.92)
				k.tube(Transform3D.IDENTITY, [b, b + Vector3(-0.07, 0.06 - i * 0.02, zs * 0.07), b + Vector3(-0.14, 0.1 - i * 0.05, zs * 0.1)], [0.026, 0.022, 0.016], gc, 6)
	if p.get("frill", false):
		var fc: Color = spec.get("frill", furl)
		k.ellipsoid(_at(cc + Vector3(-0.18, 0.1, 0.0), Vector3(0, 0, 0.35)), Vector3(0.045, 0.3, 0.34), fc, 16, 6)
		for zs in [-1.0, 1.0]: k.cone(_at(Markings.on(cc, cr, Vector3(0.6, 0.8, zs * 0.5), 0.05), Vector3(zs * 0.2, 0, -0.6)), 0.04, 0.0, 0.22, Color("#FFF4DD"), 8, false)
	if p.get("casque", false):
		k.ellipsoid(_at(cc + Vector3(-0.1, cr.y * 0.75, 0.0), Vector3(0, 0, 0.6)), Vector3(0.14, 0.09, 0.05), fur.lightened(0.1), 10, 6)
	if p.get("wool", false):
		for i in range(7):
			var a := float(i) / 7.0 * TAU
			k.sphere(cc + Vector3(-0.04 + cos(a) * 0.12, cr.y * 0.82, sin(a) * 0.15), 0.085, spec.get("c_wool", Color("#FFFFFF")), 8, 6)

# ------------------------------------------------------------------ eyes
## Where the two eyes sit and which way they face (head space).
static func eye_anchor(p: Dictionary, cc: Vector3, cr: Vector3, zs: float) -> Dictionary:
	var style: String = p.get("eye", "cartoon")
	var spread: float = p.get("eye_spread", 0.4)
	var ey: float = p.get("eye_y", 0.1)
	var dir: Vector3
	if style == "top" or style == "turret":
		dir = Vector3(0.55, ey * 1.25, zs * spread).normalized()
	else:
		dir = Vector3(1.0 - spread * 0.45, ey, zs * spread * 1.25).normalized()
	var pos := cc + Vector3(dir.x * cr.x, dir.y * cr.y, dir.z * cr.z) * 0.94
	var yaw := -zs * float(p.get("eye_yaw", 0.55))
	return {"pos": pos, "rot": Vector3(0, yaw, 0)}

## Eye meshes in eye space (+X looks out): ball (open), closed, happy, hurt. Sizes and style follow the species.
static func eye_kits(spec: Dictionary, p: Dictionary, look: Dictionary) -> Dictionary:
	var s: float = p.get("eye_size", 1.0)
	var style: String = p.get("eye", "cartoon")
	var iris: Color = p.get("iris", Color("#3B2212"))
	if look.get("eye_glow", false): iris = MeshKit.glow(Color("#59E8FF"), 0.9)
	var fur: Color = spec["fur"]
	var dark := Color("#1A120E")
	var ball := MeshKit.new()
	match style:
		"almond":
			ball.ellipsoid(_at(Vector3.ZERO), Vector3(0.03, 0.068, 0.062) * s, iris.lightened(0.35), 12, 8)
			ball.ellipsoid(_at(Vector3(0.022 * s, 0.0, 0.0)), Vector3(0.012, 0.05, 0.045) * s, iris, 12, 8)
			ball.ellipsoid(_at(Vector3(0.03 * s, 0.0, 0.0)), Vector3(0.006, 0.048, 0.01) * s, dark, 8, 5)
			ball.ellipsoid(_at(Vector3(-0.004, 0.035 * s, 0.0), Vector3(0, 0, -0.35)), Vector3(0.036, 0.03, 0.072) * s, fur, 10, 6, 0.5)
			ball.sphere(Vector3(0.036, 0.02, 0.016) * s, 0.011 * s, MeshKit.glow(Color.WHITE, 0.9), 6, 4)
		"bead":
			ball.ellipsoid(_at(Vector3.ZERO), Vector3(0.03, 0.05, 0.045) * s, Color("#16100E"), 12, 8)
			ball.sphere(Vector3(0.028, 0.02, 0.012) * s, 0.013 * s, MeshKit.glow(Color.WHITE, 0.92), 6, 4)
			ball.sphere(Vector3(0.028, -0.018, -0.012) * s, 0.006 * s, MeshKit.glow(Color.WHITE, 0.8), 5, 3)
		"owl":
			ball.torus(_at(Vector3(-0.005, 0.0, 0.0), Vector3(0, 0, PI * 0.5)), 0.085 * s, 0.022 * s, spec.get("cream", Color("#E8D2B0")), 18, 6)
			ball.ellipsoid(_at(Vector3.ZERO), Vector3(0.025, 0.08, 0.08) * s, iris, 14, 8)
			ball.ellipsoid(_at(Vector3(0.016 * s, 0.0, 0.0)), Vector3(0.012, 0.045, 0.045) * s, dark, 12, 6)
			ball.sphere(Vector3(0.03, 0.03, 0.02) * s, 0.016 * s, MeshKit.glow(Color.WHITE, 0.9), 6, 4)
		"top", "turret":
			var bump := fur.darkened(0.05) if style == "top" else fur
			ball.sphere(Vector3(-0.02, -0.01, 0.0) * s, 0.07 * s, bump, 12, 8)
			ball.ellipsoid(_at(Vector3(0.03, 0.01, 0.0) * s), Vector3(0.035, 0.05, 0.05) * s, Color.WHITE if style == "top" else iris.lightened(0.2), 12, 8)
			ball.ellipsoid(_at(Vector3(0.058, 0.012, 0.0) * s), Vector3(0.012, 0.034, 0.03 if p.get("pupil", "round") == "round" else 0.008) * s, dark, 10, 6)
			ball.sphere(Vector3(0.064, 0.03, 0.012) * s, 0.009 * s, MeshKit.glow(Color.WHITE, 0.9), 5, 3)
		_:  # cartoon, side, sleepy
			ball.ellipsoid(_at(Vector3.ZERO), Vector3(0.034, 0.076, 0.06) * s, Color.WHITE, 12, 8)
			ball.ellipsoid(_at(Vector3(0.025 * s, -0.006 * s, 0.0)), Vector3(0.016, 0.055, 0.045) * s, iris, 12, 8)
			ball.ellipsoid(_at(Vector3(0.033 * s, -0.008 * s, 0.0)), Vector3(0.01, 0.032, 0.026) * s, dark, 10, 6)
			ball.sphere(Vector3(0.04, 0.025, 0.013) * s, 0.013 * s, MeshKit.glow(Color.WHITE, 0.9), 6, 4)
			ball.sphere(Vector3(0.04, -0.024, -0.013) * s, 0.006 * s, MeshKit.glow(Color.WHITE, 0.8), 5, 3)
			if style == "sleepy":
				ball.ellipsoid(_at(Vector3(0.0, 0.02 * s, 0.0)), Vector3(0.04, 0.06, 0.068) * s, fur, 10, 6, 0.5)
			elif style == "side":
				ball.ellipsoid(_at(Vector3(-0.004, 0.045 * s, 0.0), Vector3(0, 0, -0.25)), Vector3(0.04, 0.03, 0.068) * s, fur, 10, 6, 0.5)
	var arc_r := 0.045 * s
	var closed := MeshKit.new(); closed.torus(_at(Vector3(0.02, 0.02, 0) * s, Vector3(0, 0, PI * 0.5), Vector3(1, 1, 1.2)), arc_r, 0.011 * s, dark, 10, 4, PI)
	var happy := MeshKit.new(); happy.torus(_at(Vector3(0.02, -0.02, 0) * s, Vector3(0, 0, -PI * 0.5), Vector3(1, 1, 1.2)), arc_r, 0.012 * s, dark, 10, 4, PI)
	var hurt := MeshKit.new()
	hurt.box(_at(Vector3(0.03, 0.018, 0) * s, Vector3(0.5, 0, 0)), Vector3(0.02, 0.018, 0.08) * s, dark)
	hurt.box(_at(Vector3(0.03, -0.018, 0) * s, Vector3(-0.5, 0, 0)), Vector3(0.02, 0.018, 0.08) * s, dark)
	if style == "top" or style == "turret":
		for kk in [closed, happy, hurt]: (kk as MeshKit).sphere(Vector3(-0.02, -0.01, 0.0) * s, 0.068 * s, fur.darkened(0.05), 12, 8)
	return {"ball": ball, "closed": closed, "happy": happy, "hurt": hurt}
