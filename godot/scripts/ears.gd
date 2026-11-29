class_name Ears
## Ear / horn shapes. Local origin = base of the ear on the head; zs = side (-1 back, +1 near).

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

static func build(kind: String, s: Dictionary, zs: float) -> MeshKit:
	var k := MeshKit.new()
	var fur: Color = s.get("ear_col", s["fur"])
	var inner: Color = s.get("ear_inner", s.get("cream", Color.WHITE))
	var tilt := Vector3(zs * 0.32, 0, -0.12)
	match kind:
		"panda":
			# rounded triangular ear, cream rim, soft inner fluff (no dark centre: it read as an extra eye)
			k.ellipsoid(_at(Vector3(0, 0.075, 0), tilt), Vector3(0.05, 0.105, 0.085), s["fur"], 10, 7, 0.0, (s["fur"] as Color).darkened(0.1))
			k.ellipsoid(_at(Vector3(0.03, 0.07, zs * 0.008), tilt), Vector3(0.022, 0.078, 0.06), (s["cream"] as Color).darkened(0.04), 8, 5)
			k.ellipsoid(_at(Vector3(0.038, 0.06, zs * 0.01), tilt), Vector3(0.014, 0.052, 0.04), (s["fur"] as Color).lerp(s["cream"], 0.55), 6, 4)
		"pointy", "cat", "bat", "horse":
			var h: float = {"pointy": 0.22, "cat": 0.16, "bat": 0.24, "horse": 0.13}[kind]
			var r0: float = {"pointy": 0.085, "cat": 0.085, "bat": 0.11, "horse": 0.055}[kind]
			var tip: Color = s["ear_tip"] if s.get("ear_tip") != null else fur
			k.cone(_at(Vector3.ZERO, tilt, Vector3(1, 1, 0.55)), r0, 0.012, h, fur, 8, false, tip)
			k.cone(_at(Vector3(0.025, 0.01, 0), tilt, Vector3(0.5, 0.9, 0.45)), r0, 0.0, h * 0.85, inner, 8, false)
		"round", "mouse", "koala":
			var r: float = {"round": 0.075, "mouse": 0.12, "koala": 0.11}[kind]
			k.ellipsoid(_at(Vector3(0, r * 0.7, 0), tilt), Vector3(0.04, r, r), fur, 10, 7)
			k.ellipsoid(_at(Vector3(0.025, r * 0.7, 0), tilt), Vector3(0.02, r * 0.62, r * 0.62), inner, 8, 5)
			if kind == "koala":
				for i in range(3): k.sphere(Vector3(-0.02, r * 0.7 + (i - 1) * 0.05, zs * 0.06), 0.04, Color(0.95, 0.95, 0.98), 6, 4)
		"long":
			k.ellipsoid(_at(Vector3(0, 0.2, 0), tilt * 0.6), Vector3(0.045, 0.22, 0.075), fur, 10, 8)
			k.ellipsoid(_at(Vector3(0.03, 0.2, 0), tilt * 0.6), Vector3(0.015, 0.17, 0.05), inner, 8, 6)
		"pig":
			k.cone(_at(Vector3(0, 0.02, 0), Vector3(zs * 0.4, 0, -0.9), Vector3(1, 1, 0.5)), 0.08, 0.01, 0.14, fur, 8, false, inner)
		"tuft", "tufts":
			k.cone(_at(Vector3(0, 0, 0), tilt * 1.4, Vector3(1, 1, 0.6)), 0.05, 0.0, 0.14, fur.darkened(0.15), 6, false)
		"horn", "goathorn", "dragonhorn", "trihorn":
			var hc: Color = s.get("c_horn", Color("#F1E4C8"))
			var pts := [Vector3.ZERO, Vector3(-0.04, 0.09, zs * 0.03), Vector3(-0.12, 0.15, zs * 0.06), Vector3(-0.2, 0.14, zs * 0.08)]
			if kind == "trihorn": pts = [Vector3.ZERO, Vector3(0.05, 0.12, 0), Vector3(0.12, 0.2, 0)]
			if kind == "dragonhorn": pts = [Vector3.ZERO, Vector3(-0.03, 0.1, zs * 0.02), Vector3(-0.09, 0.17, zs * 0.03)]
			k.tube(Transform3D.IDENTITY, pts, [0.045, 0.035, 0.022, 0.012], hc, 8)
		"antler", "moose":
			var ac: Color = s.get("c_antler", Color("#C9A26E"))
			k.tube(Transform3D.IDENTITY, [Vector3.ZERO, Vector3(-0.02, 0.12, zs * 0.06), Vector3(-0.06, 0.24, zs * 0.12)], [0.025, 0.02, 0.016], ac, 6)
			if kind == "moose":
				k.ellipsoid(_at(Vector3(-0.05, 0.22, zs * 0.16), Vector3(zs * 0.5, 0, 0)), Vector3(0.12, 0.08, 0.03), ac, 10, 5)
			else:
				k.tube(Transform3D.IDENTITY, [Vector3(-0.03, 0.15, zs * 0.08), Vector3(0.05, 0.22, zs * 0.1)], [0.016, 0.01], ac, 6)
				k.tube(Transform3D.IDENTITY, [Vector3(-0.05, 0.2, zs * 0.1), Vector3(-0.14, 0.27, zs * 0.12)], [0.014, 0.009], ac, 6)
			k.ellipsoid(_at(Vector3(0.02, -0.02, zs * 0.03), tilt), Vector3(0.03, 0.06, 0.05), fur, 8, 5)
		"ossicone":
			k.cone(_at(Vector3.ZERO), 0.03, 0.03, 0.12, fur, 8, false)
			k.sphere(Vector3(0, 0.13, 0), 0.04, s.get("dark", fur.darkened(0.4)), 8, 5)
		"floppy":   # hangs down beside the head (beagle, dalmatian)
			k.ellipsoid(_at(Vector3(0.02, -0.06, zs * 0.06), Vector3(zs * -0.35, 0, -0.15)), Vector3(0.06, 0.13, 0.035), fur.darkened(0.12), 10, 7)
		"lop":      # long lop ears
			k.ellipsoid(_at(Vector3(0.0, -0.12, zs * 0.08), Vector3(zs * -0.2, 0, -0.1)), Vector3(0.055, 0.2, 0.04), fur, 10, 7)
			k.ellipsoid(_at(Vector3(0.012, -0.12, zs * 0.075), Vector3(zs * -0.2, 0, -0.1)), Vector3(0.03, 0.16, 0.03), inner, 8, 5)
		"side":     # sticks out sideways (sheep, rhino); pivot is already rotated outwards
			k.ellipsoid(_at(Vector3(0, 0.07, 0)), Vector3(0.035, 0.08, 0.05), fur, 10, 6)
			k.ellipsoid(_at(Vector3(0.012, 0.07, 0)), Vector3(0.018, 0.06, 0.035), inner, 8, 5)
		"cowhorn":
			k.ellipsoid(_at(Vector3(0, 0.07, 0)), Vector3(0.035, 0.09, 0.055), fur, 10, 6)
			k.ellipsoid(_at(Vector3(0.012, 0.07, 0)), Vector3(0.018, 0.07, 0.04), inner, 8, 5)
			k.tube(Transform3D.IDENTITY, [Vector3(-0.03, -0.02, 0), Vector3(-0.03, 0.06, -zs * 0.03), Vector3(0.0, 0.13, -zs * 0.04)], [0.025, 0.018, 0.008], Color("#F2E8D0"), 6)
		"elephant":
			k.ellipsoid(_at(Vector3(-0.02, 0.0, 0)), Vector3(0.03, 0.2, 0.17), fur, 14, 8)
			k.ellipsoid(_at(Vector3(0.0, 0.0, 0)), Vector3(0.02, 0.15, 0.12), inner, 12, 6)
		"none", "":
			return null
		_:
			k.ellipsoid(_at(Vector3(0, 0.06, 0), tilt), Vector3(0.04, 0.08, 0.07), fur, 10, 6)
	return k
