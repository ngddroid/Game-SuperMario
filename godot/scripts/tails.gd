class_name Tails
## Tail chains. Returns segments [{kit, next}] where `next` is the child pivot in the segment's space.
## The tail grows backwards (-X) and up from the tail base.

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

static func _blob_seg(len: float, rad: float, ang: float, cols: Array) -> Dictionary:
	var k := MeshKit.new()
	var dir := Vector3(-cos(ang), sin(ang), 0)
	var n := cols.size()
	for i in range(n):
		var t := (float(i) + 0.5) / n
		k.ellipsoid(_at(dir * len * t), Vector3(rad * 1.05, rad * 1.05, rad) * (1.0 - 0.12 * t), cols[i], 12, 8)
	return {"kit": k, "next": dir * len}

static func build(s: Dictionary) -> Array:
	var kind: String = s.get("tail", "none")
	var fur: Color = s.get("tail_col", s["fur"])
	var tip: Color = s["tail_tip"] if s.get("tail_tip") != null else fur
	match kind:
		"rufi":
			var ring: Color = s["ring"]; var dk: Color = s["tail_dark"]
			return [_blob_seg(0.15, 0.1, 0.55, [s["fur"], ring]), _blob_seg(0.16, 0.115, 0.35, [s["fur"], ring]), _blob_seg(0.15, 0.1, 0.1, [s["fur"], dk])]
		"plume", "squirrel":
			var big := 1.25 if kind == "squirrel" else 1.0
			return [_blob_seg(0.14, 0.085 * big, 0.6, [fur, fur]), _blob_seg(0.16, 0.115 * big, 0.5, [fur, fur]), _blob_seg(0.14, 0.1 * big, 0.25 if kind == "plume" else 1.2, [fur, tip])]
		"ringed":
			var ring: Color = s["tail_ring"] if s.get("tail_ring") != null else s.get("dark", fur.darkened(0.4))
			return [_blob_seg(0.13, 0.065, 0.5, [fur, ring]), _blob_seg(0.13, 0.06, 0.4, [fur, ring]), _blob_seg(0.12, 0.055, 0.3, [fur, ring])]
		"long", "reptile", "dino":
			var r := 0.04 if kind == "long" else 0.09
			return [_blob_seg(0.13, r, 0.25, [fur]), _blob_seg(0.13, r * 0.8, 0.45 if kind == "long" else 0.05, [fur]), _blob_seg(0.12, r * 0.6, 0.8 if kind == "long" else -0.1, [tip])]
		"tuft", "hair", "fin":
			var k := MeshKit.new()
			k.tube(Transform3D.IDENTITY, [Vector3.ZERO, Vector3(-0.12, 0.02, 0), Vector3(-0.22, -0.06, 0)], [0.025, 0.022, 0.02], fur, 6)
			if kind == "hair":
				for a in [-0.3, 0.0, 0.3]: k.blade(_at(Vector3(-0.1, 0.02, 0), Vector3(a, 0, 2.2)), 0.25, 0.08, tip, tip.darkened(0.2), 4)
			else:
				k.ellipsoid(_at(Vector3(-0.24, -0.09, 0)), Vector3(0.05, 0.07, 0.05), tip, 8, 6)
			return [{"kit": k, "next": Vector3(-0.22, -0.06, 0)}]
		"stub", "wool", "cotton", "custom", "spiral":
			var k := MeshKit.new()
			var c := Color.WHITE if kind == "cotton" else fur
			k.sphere(Vector3(-0.04, 0.02, 0), 0.07 if kind != "cotton" else 0.08, c, 10, 6)
			return [{"kit": k, "next": Vector3(-0.08, 0.02, 0)}]
		"curl", "corkscrew":
			var k := MeshKit.new()
			k.torus(_at(Vector3(-0.07, 0.04, 0), Vector3(PI * 0.5, 0, 0)), 0.045, 0.016, fur, 12, 5, TAU * 0.85)
			return [{"kit": k, "next": Vector3(-0.08, 0.04, 0)}]
		"feathers", "flippers", "paddle":
			var k := MeshKit.new()
			if kind == "paddle":
				k.ellipsoid(_at(Vector3(-0.12, -0.02, 0), Vector3(0, 0, -0.2)), Vector3(0.13, 0.025, 0.09), s.get("dark", fur.darkened(0.3)), 10, 5)
			else:
				for a in [-0.4, 0.0, 0.4]: k.blade(_at(Vector3(0, 0, a * 0.1), Vector3(a * 0.6, 0, 1.9)), 0.16, 0.08, fur, tip, 4)
			return [{"kit": k, "next": Vector3(-0.1, 0.0, 0)}]
	return []
