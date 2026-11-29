class_name Limbs
## Arm and leg meshes. Origin = shoulder / hip joint; the limb hangs down -Y, the model faces +X.

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

static func arm(kind: String, limb: Color, paw: Color, s: Dictionary) -> MeshKit:
	var k := MeshKit.new()
	match kind:
		"wing", "batwing":
			var wc: Color = s.get("c_wing", s["fur"])
			k.blade(_at(Vector3(-0.01, 0.02, 0), Vector3(0, 0, PI + 0.25)), 0.26, 0.16, wc, wc.darkened(0.15), 5, 0.04)
		"flipper":
			k.ellipsoid(_at(Vector3(0, -0.11, 0), Vector3(0, 0, 0.2)), Vector3(0.05, 0.13, 0.035), limb, 10, 6)
		"hoof":
			k.capsule(_at(Vector3(0, -0.2, 0)), 0.05, 0.2, limb, 8)
			k.cone(_at(Vector3(0, -0.23, 0)), 0.052, 0.052, 0.05, s.get("c_hoof", paw.darkened(0.3)), 8)
		"tiny":
			k.capsule(_at(Vector3(0, -0.12, 0)), 0.035, 0.12, limb, 8)
		"claw", "big", "mitten":
			k.capsule(_at(Vector3(0, -0.2, 0)), 0.06, 0.2, limb, 8)
			k.sphere(Vector3(0.01, -0.2, 0), 0.075, paw, 10, 6)
		_:
			k.capsule(_at(Vector3(0, -0.22, 0)), 0.055, 0.23, limb, 8)
			k.sphere(Vector3(0.01, -0.22, 0), 0.065, paw, 10, 6)
	return k

static func leg(kind: String, limb: Color, paw: Color, s: Dictionary) -> MeshKit:
	var k := MeshKit.new()
	var foot: Color = s.get("foot", paw)
	match kind:
		"hoof":
			k.capsule(_at(Vector3(0, -0.17, 0)), 0.06, 0.18, limb, 8)
			k.cone(_at(Vector3(0.0, -0.19, 0)), 0.065, 0.06, 0.06, s.get("c_hoof", foot.darkened(0.35)), 10)
		"bird", "webbed", "flipper":
			var fc: Color = s.get("foot", Color("#FF9F2E"))
			if kind == "bird":
				k.cone(_at(Vector3(0, -0.17, 0)), 0.018, 0.018, 0.17, fc, 6)
				for a in [-0.5, 0.0, 0.5]: k.capsule(_at(Vector3(0.04, -0.185, 0), Vector3(a, 0, -PI * 0.5)), 0.014, 0.09, fc, 5)
			else:
				k.capsule(_at(Vector3(0, -0.14, 0)), 0.04, 0.14, limb, 8)
				k.ellipsoid(_at(Vector3(0.05, -0.175, 0)), Vector3(0.09, 0.02, 0.07), fc, 10, 5)
		"dino":
			k.capsule(_at(Vector3(0, -0.17, 0)), 0.085, 0.2, limb, 10)
			k.ellipsoid(_at(Vector3(0.04, -0.17, 0)), Vector3(0.1, 0.05, 0.08), limb.darkened(0.1), 10, 6)
			for zz in [-0.04, 0.0, 0.04]: k.cone(_at(Vector3(0.13, -0.18, zz), Vector3(0, 0, -PI * 0.5)), 0.018, 0.0, 0.04, Color(1, 1, 0.92), 5, false)
		"big":
			k.capsule(_at(Vector3(0, -0.15, 0)), 0.065, 0.16, limb, 8)
			k.ellipsoid(_at(Vector3(0.06, -0.17, 0)), Vector3(0.13, 0.05, 0.075), foot, 12, 6)
		_:
			k.capsule(_at(Vector3(0, -0.15, 0)), 0.065, 0.16, limb, 8)
			k.ellipsoid(_at(Vector3(0.035, -0.17, 0)), Vector3(0.09, 0.048, 0.068), foot, 12, 6)
	return k
