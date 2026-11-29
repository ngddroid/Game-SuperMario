class_name Markings
## Face and body details built into the head / body meshes (muzzles, noses, masks, spots, stripes, horns...).

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

## Point on the head ellipsoid surface in direction (dx, dy, dz) (not normalised on purpose: easy to aim).
static func on(hc: Vector3, hs: Vector3, dir: Vector3, inset := 0.0) -> Vector3:
	var u := dir.normalized()
	return hc + Vector3(u.x * hs.x, u.y * hs.y, u.z * hs.z) * (1.0 - inset)

static func face(k: MeshKit, s: Dictionary, hc: Vector3, hs: Vector3) -> void:
	var feats: Array = s.get("feats", [])
	if s["face"] == "rufi":
		var cream: Color = s["cream"]
		k.ellipsoid(_at(on(hc, hs, Vector3(1, -0.45, 0), 0.32)), Vector3(0.14, 0.1, 0.19), cream, 14, 8)
		for zs in [-1.0, 1.0]:
			k.ellipsoid(_at(on(hc, hs, Vector3(0.75, 0.42, zs * 0.42), 0.12), Vector3(0, zs * 0.4, 0)), Vector3(0.035, 0.03, 0.055), cream, 8, 5)
			k.ellipsoid(_at(on(hc, hs, Vector3(0.75, -0.18, zs * 0.62), 0.1), Vector3(0, zs * 0.5, 0)), Vector3(0.035, 0.07, 0.04), s["tear"], 8, 5)
		k.ellipsoid(_at(on(hc, hs, Vector3(1, -0.22, 0), 0.0) + Vector3(0.015, 0, 0)), Vector3(0.032, 0.028, 0.045), s["nose"], 8, 5)
		k.sphere(on(hc, hs, Vector3(1, -0.15, 0.05), 0.0) + Vector3(0.035, 0.0, 0.0), 0.009, MeshKit.glow(Color.WHITE, 0.6), 5, 3)
		return
	var cream: Color = s["muzzle_col"]
	var shape: String = s.get("head_shape", "round")
	var front := on(hc, hs, Vector3(1, -0.35, 0), 0.25)
	# long-faced animals get a snout
	if shape == "long" or shape == "dino" or shape == "croc":
		var sl := 0.16 if shape == "long" else 0.22
		k.ellipsoid(_at(front + Vector3(sl * 0.6, -0.02, 0)), Vector3(sl, 0.1 if shape == "long" else 0.08, 0.14), cream if shape == "long" else s["fur"], 12, 8)
		front += Vector3(sl * 1.1, 0, 0)
		if shape != "long":
			for zs in [-1.0, 1.0]:
				for i in range(3):
					k.cone(_at(front + Vector3(-0.06 - i * 0.07, -0.07, zs * 0.1), Vector3(PI, 0, 0)), 0.018, 0.0, 0.04, Color(1, 1, 0.95), 5, false)
	match s.get("muzzle", ""):
		"puffs":
			for zs in [-1.0, 1.0]: k.sphere(front + Vector3(0.0, -0.01, zs * 0.06), 0.075, cream, 10, 7)
		"patch": k.ellipsoid(_at(front), Vector3(0.12, 0.09, 0.15), cream, 12, 8)
		"mask": k.ellipsoid(_at(on(hc, hs, Vector3(1, -0.55, 0), 0.4)), Vector3(0.2, 0.14, 0.24), cream, 14, 8)
		"cheeks":
			for zs in [-1.0, 1.0]: k.sphere(on(hc, hs, Vector3(0.6, -0.4, zs * 0.75), 0.12), 0.08, cream, 10, 6)
		"lower": k.ellipsoid(_at(on(hc, hs, Vector3(0.9, -0.7, 0), 0.25)), Vector3(0.14, 0.08, 0.18), cream, 10, 6)
	if s.has("eye_patch"):
		for zs in [-1.0, 1.0]:
			k.ellipsoid(_at(on(hc, hs, Vector3(0.74, 0.08, zs * 0.42), 0.06), Vector3(0, -zs * 0.5, zs * 0.35)), Vector3(0.035, 0.085, 0.07), s["eye_patch"], 10, 6)
	# nose
	var nose_p := front + Vector3(0.1 if s.get("muzzle", "") != "" else 0.04, 0.05, 0)
	match s.get("nose_kind", ""):
		"button": k.ellipsoid(_at(nose_p), Vector3(0.03, 0.025, 0.04), s["nose"], 8, 5)
		"small": k.ellipsoid(_at(nose_p), Vector3(0.022, 0.018, 0.028), s["nose"], 8, 5)
		"tri": k.cone(_at(nose_p, Vector3(0, 0, -PI * 0.5)), 0.03, 0.0, 0.03, s["nose"], 3)
		"koala": k.ellipsoid(_at(nose_p + Vector3(0, -0.01, 0)), Vector3(0.04, 0.06, 0.05), s["nose"], 10, 6)
		"dots":
			for zs in [-1.0, 1.0]: k.sphere(nose_p + Vector3(0, 0, zs * 0.03), 0.012, s["nose"], 5, 3)
	if s.has("beak"):
		var bk: Color = s["beak"]
		if s["id"] == "duck":
			k.ellipsoid(_at(on(hc, hs, Vector3(1, -0.3, 0), 0.05) + Vector3(0.06, 0, 0)), Vector3(0.1, 0.035, 0.09), bk, 10, 5)
		elif s["id"] == "toucan":
			k.ellipsoid(_at(on(hc, hs, Vector3(1, -0.1, 0), 0.05) + Vector3(0.13, -0.02, 0)), Vector3(0.18, 0.07, 0.07), bk, 10, 6, 0.0, Color("#FFE04A"))
		else:
			k.cone(_at(on(hc, hs, Vector3(1, -0.2, 0), 0.05), Vector3(0, 0, -PI * 0.5)), 0.06, 0.0, 0.11, bk, 8, false, bk.lightened(0.2))
	if s.get("snout", false):
		var sn := on(hc, hs, Vector3(1, -0.3, 0), 0.05)
		k.cone(_at(sn, Vector3(0, 0, -PI * 0.5)), 0.07, 0.07, 0.06, s["fur_l"], 10, true, (s["fur_l"] as Color).lightened(0.1))
		for zs in [-1.0, 1.0]: k.ellipsoid(_at(sn + Vector3(0.062, 0, zs * 0.025)), Vector3(0.005, 0.02, 0.012), s["nose"], 5, 3)
	if s.get("trunk", false):
		var b := on(hc, hs, Vector3(1, -0.25, 0), 0.08)
		k.tube(Transform3D.IDENTITY, [b, b + Vector3(0.12, -0.05, 0), b + Vector3(0.2, -0.16, 0), b + Vector3(0.22, -0.27, 0)], [0.07, 0.055, 0.045, 0.04], s["fur"], 10)
		for zs in [-1.0, 1.0]:
			k.ellipsoid(_at(hc + Vector3(-0.02, 0.0, zs * hs.z * 0.95), Vector3(zs * 0.25, 0, 0)), Vector3(0.18, 0.22, 0.04), s["fur"], 12, 6)
			k.ellipsoid(_at(hc + Vector3(-0.0, 0.0, zs * hs.z * 1.0), Vector3(zs * 0.25, 0, 0)), Vector3(0.13, 0.16, 0.02), s["inner"], 10, 5)
	if "whiskers" in feats:
		for zs in [-1.0, 1.0]:
			for i in range(2):
				k.box(_at(front + Vector3(0.05, 0.01 - i * 0.03, zs * 0.16), Vector3(0, zs * 0.35, (i - 0.5) * 0.25)), Vector3(0.14, 0.006, 0.006), (s["nose"] as Color).darkened(0.2))
	if "blush" in feats:
		for zs in [-1.0, 1.0]:
			k.ellipsoid(_at(on(hc, hs, Vector3(0.6, -0.3, zs * 0.78), 0.03)), Vector3(0.025, 0.035, 0.05), MeshKit.glow(Color("#FF7E9C"), 0.25), 8, 5)
	if "teeth" in feats:
		k.rbox(_at(front + Vector3(0.06, -0.075, 0)), Vector3(0.02, 0.05, 0.05), 0.008, Color.WHITE)
	if s.get("unihorn", false):
		var hp := on(hc, hs, Vector3(0.55, 0.85, 0), 0.05)
		k.cone(_at(hp, Vector3(0, 0, -0.35)), 0.05, 0.0, 0.26, MeshKit.glow(Color("#FFE58A"), 0.3), 10, false, MeshKit.glow(Color("#FFFFFF"), 0.5))
		for i in range(4): k.torus(_at(hp + Vector3(sin(0.35) * 0.05 * i, cos(0.35) * 0.05 * i + 0.03, 0), Vector3(0, 0, -0.35)), 0.04 - i * 0.008, 0.008, Color("#F7C84A"), 10, 4)
	if s.has("rhorn"):
		k.cone(_at(front + Vector3(0.02, 0.07, 0), Vector3(0, 0, -0.5)), 0.06, 0.0, 0.2, s["rhorn"], 8, false)
		k.cone(_at(front + Vector3(-0.09, 0.12, 0), Vector3(0, 0, -0.35)), 0.04, 0.0, 0.1, s["rhorn"], 8, false)
	if s.has("mane"):
		var mc: Color = s["mane"]
		var n := 9 if s["id"] == "lion" else 5
		for i in range(n):
			var a := -PI * 0.15 + PI * 1.3 * float(i) / (n - 1)
			var p := hc + Vector3(-hs.x * 0.55 * sin(a) - 0.04, hs.y * 0.85 * cos(a), 0)
			if s["id"] == "lion":
				for zs in [-1.0, 0.0, 1.0]: k.sphere(p + Vector3(-0.03, 0, zs * hs.z * 0.75), 0.11, mc.darkened(0.1 * abs(zs)), 8, 6)
			else:
				k.ellipsoid(_at(p + Vector3(-0.05, 0.02, 0)), Vector3(0.05, 0.08, 0.05), mc, 8, 5)
	if s.has("gills"):
		for zs in [-1.0, 1.0]:
			for i in range(3):
				var b := hc + Vector3(-0.05, 0.08 - i * 0.08, zs * hs.z * 0.9)
				k.tube(Transform3D.IDENTITY, [b, b + Vector3(-0.08, 0.06 - i * 0.02, zs * 0.08), b + Vector3(-0.16, 0.1 - i * 0.05, zs * 0.12)], [0.03, 0.025, 0.02], s["gills"], 6)
	if s.has("frill"):
		k.ellipsoid(_at(hc + Vector3(-0.2, 0.12, 0), Vector3(0, 0, 0.35)), Vector3(0.05, 0.3, 0.34), s["frill"], 14, 6)
		for zs in [-1.0, 1.0]: k.cone(_at(on(hc, hs, Vector3(0.6, 0.8, zs * 0.5), 0.05), Vector3(zs * 0.2, 0, -0.6)), 0.04, 0.0, 0.22, Color("#FFF4DD"), 8, false)
		k.cone(_at(front + Vector3(0.0, 0.06, 0), Vector3(0, 0, -0.6)), 0.035, 0.0, 0.1, Color("#FFF4DD"), 8, false)
	if s.has("wool"):
		for i in range(6):
			var a := float(i) / 6.0 * TAU
			k.sphere(hc + Vector3(-0.05 + cos(a) * 0.12, hs.y * 0.85, sin(a) * 0.16), 0.09, s["wool"], 8, 6)

static func body(k: MeshKit, s: Dictionary, r: Vector3) -> void:
	var feats: Array = s.get("feats", [])
	var c0 := Vector3(0, 0.11, 0)
	var dark: Color = s.get("dark", (s["fur"] as Color).darkened(0.45))
	if s.get("kind", "") == "rufi": return
	if "stripes" in feats:
		var sc: Color = s.get("c_stripe", dark)
		for i in range(4):
			var a := -0.9 + i * 0.6
			k.ellipsoid(_at(c0 + Vector3(sin(a) * r.x * 0.7 - 0.02, cos(a) * r.y * 0.55, 0), Vector3(0, 0, -a)), Vector3(0.025, 0.09, r.z * 1.02), sc, 10, 5)
	if "spots" in feats:
		var spc: Color = s.get("c_patch", dark)
		var pts := [Vector3(-0.6, 0.5, 0.7), Vector3(0.1, 0.8, 0.5), Vector3(-0.8, -0.1, 0.55), Vector3(-0.2, 0.3, -0.9), Vector3(0.3, -0.2, 0.92), Vector3(-0.5, 0.6, -0.6)]
		for p in pts:
			var u: Vector3 = (p as Vector3).normalized()
			k.ellipsoid(_at(c0 + Vector3(u.x * r.x, u.y * r.y, u.z * r.z) * 0.97), Vector3(0.05, 0.045, 0.05), spc, 8, 5)
	if s.has("shell"):
		var sh: Color = s["shell"]
		k.ellipsoid(_at(c0 + Vector3(-0.08, 0.04, 0)), Vector3(r.x * 1.05, r.y * 1.15, r.z * 1.2), sh, 14, 8, 0.35, sh.darkened(0.2))
		k.torus(_at(c0 + Vector3(-0.08, -0.03, 0)), r.z * 1.15, 0.025, s.get("c_rim", Color("#E6C77A")), 18, 5)
	if s.has("spines"):
		for i in range(10):
			var a := -0.3 + float(i % 5) * 0.55
			var zz := -0.12 if i < 5 else 0.12
			var p := c0 + Vector3(-sin(a) * r.x * 0.9 - 0.05, cos(a) * r.y * 0.9, zz)
			k.cone(_at(p, Vector3(zz * 2.0, 0, a + 0.6)), 0.04, 0.0, 0.16, s["spines"], 6, false, (s["spines"] as Color).lightened(0.3))
	if s.has("wings"):
		var wc: Color = s["wings"]
		for zs in [-1.0, 1.0]:
			k.blade(_at(c0 + Vector3(-0.1, 0.12, zs * r.z * 0.8), Vector3(zs * 0.6, 0, 1.9)), 0.34, 0.28, wc, wc.lightened(0.2), 5, zs * 0.06)
	if s.has("wool"):
		for i in range(10):
			var a := float(i) / 10.0 * TAU
			k.sphere(c0 + Vector3(cos(a) * r.x * 0.75, sin(a) * r.y * 0.6 + 0.03, (0.12 if i % 2 == 0 else -0.12)), 0.1, s["wool"], 8, 6)
	if s.has("neck"):
		k.capsule(_at(c0 + Vector3(0.06, 0.08, 0)), 0.08, 0.2 + float(s["neck"]), s["fur"])
