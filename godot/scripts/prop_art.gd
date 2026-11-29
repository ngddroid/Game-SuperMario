class_name PropArt
## Realm scenery models. Origin = base on the ground. Realms: 0 meadow, 1 forest, 2 caves, 3 desert, 4 frost,
## 5 lagoon, 6 candy, 7 volcano, 8 grove, 9 clockwork.

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

const LEAF := [Color("#5DBE4A"), Color("#3E8F4E"), Color("#7A6AD8"), Color("#8AB84A"), Color("#E8F2FA"), Color("#4EC28A"), Color("#FF9ACB"), Color("#5A4A44"), Color("#4A8EB8"), Color("#C8A04A")]
const TRUNK := [Color("#8A5A36"), Color("#5E3E2A"), Color("#4A3E6A"), Color("#A8784A"), Color("#6A5A50"), Color("#9A7A50"), Color("#F2E0C8"), Color("#2A1E1E"), Color("#3A3450"), Color("#8E7A5A")]

static func build(k: MeshKit, kind: String, realm: int) -> void:
	var leaf: Color = LEAF[realm]; var trunk: Color = TRUNK[realm]
	match kind:
		"tree0", "tree1":
			var alt := kind == "tree1"
			match realm:
				3: _cactus(k, alt)
				5: _palm(k, alt)
				6: _lolly(k, alt)
				4: _pine(k, leaf, trunk, true)
				1:
					if alt: _pine(k, leaf, trunk, false)
					else: _round_tree(k, leaf, trunk, false, false)
				2: _crystal_tree(k, alt)
				7: _dead_tree(k)
				9: _gear_tower(k, alt)
				_: _round_tree(k, leaf, trunk, alt, realm == 8)
		"bush0", "bush1":
			var c := leaf.darkened(0.08)
			if realm == 3: c = Color("#9AB04A")
			if realm == 7: c = Color("#4A3A36")
			if realm == 9: c = Color("#8E7A5A")
			var n := 4 if kind == "bush0" else 3
			for i in range(n):
				var a := float(i) / n * TAU
				k.sphere(Vector3(cos(a) * 0.32, 0.32 + sin(a * 2.0) * 0.05, sin(a) * 0.2), 0.38 - i * 0.02, c.lightened(0.05 * i), 10, 7)
			if realm == 0 or realm == 5 or realm == 8:
				for i in range(4): k.sphere(Vector3(-0.3 + i * 0.2, 0.62 + (i % 2) * 0.08, 0.22), 0.05, MeshKit.glow(Color("#FFF2A0") if realm != 8 else Color("#9AF0FF"), 0.4 if realm == 8 else 0.0), 6, 4)
		"flower0", "flower1", "flower2":
			var pc: Color = [Color("#FF7A9A"), Color("#FFD24A"), Color("#B48AFF")][int(kind.right(1))]
			if realm == 4: pc = Color("#9AD8FF")
			if realm == 7: pc = Color("#FF8A3A")
			k.cone(_at(Vector3.ZERO), 0.015, 0.012, 0.32, Color("#4E9A44"), 5)
			k.blade(_at(Vector3(0, 0.1, 0), Vector3(0, 0, -0.9)), 0.12, 0.07, Color("#5DBE4A"), Color("#8ADF6A"), 3)
			for i in range(5):
				var a := float(i) / 5.0 * TAU
				k.ellipsoid(_at(Vector3(cos(a) * 0.06, 0.34, sin(a) * 0.06), Vector3(0, -a, 0.5)), Vector3(0.05, 0.02, 0.035), pc, 6, 4)
			k.sphere(Vector3(0, 0.345, 0), 0.03, Color("#FFE45A"), 6, 4)
		"rock0", "rock1":
			var rc := Color("#A8A498")
			match realm:
				2: rc = Color("#6A5A98")
				3: rc = Color("#D8A86A")
				4: rc = Color("#C8D8EA")
				7: rc = Color("#3A2E2E")
				8: rc = Color("#5A6080")
			k.ellipsoid(_at(Vector3(0, 0.22, 0), Vector3(0.1, 0.4, 0.05)), Vector3(0.42, 0.3, 0.36), rc, 9, 6, 0.0, rc.darkened(0.25))
			if kind == "rock1": k.ellipsoid(_at(Vector3(0.38, 0.12, 0.12), Vector3(0, 1.0, 0.2)), Vector3(0.22, 0.16, 0.2), rc.lightened(0.06), 8, 5)
			if realm == 0 or realm == 1 or realm == 5: k.ellipsoid(_at(Vector3(-0.05, 0.42, 0)), Vector3(0.28, 0.08, 0.24), Color("#6AB04A"), 8, 4)
			if realm == 4: k.ellipsoid(_at(Vector3(0, 0.45, 0)), Vector3(0.32, 0.09, 0.28), Color("#FFFFFF"), 8, 4)
		"grass0", "grass1", "grass_front":
			var gc := leaf.lightened(0.1)
			match realm:
				3: gc = Color("#C8B05A")
				4: gc = Color("#E8F4FF")
				6: gc = Color("#FFB8DA")
				7: gc = Color("#6A4A3A")
				2: gc = Color("#8A7ADF")
			var n := 5 if kind != "grass1" else 4
			for i in range(n):
				var a := float(i) / n * TAU + 0.3
				k.blade(_at(Vector3(cos(a) * 0.05, 0, sin(a) * 0.05), Vector3(0, a, (i - n * 0.5) * 0.18)), 0.26 + (i % 2) * 0.08, 0.06, gc.darkened(0.25), gc, 3)
		"special0", "special1":
			_special(k, realm, kind == "special1")
		"fg":
			var c := leaf.darkened(0.35)
			for i in range(4):
				k.blade(_at(Vector3(i * 0.3 - 0.45, 0, 0), Vector3(0, 0, (i - 1.5) * 0.35)), 1.6 + (i % 2) * 0.5, 0.5, c, c.lightened(0.15), 5, 0.2)
		"wall":
			# a stone half-buried in the cliff face (realm-coloured)
			var rc: Color = [Color("#C8C0B0"), Color("#9AA088"), Color("#8A7AD8"), Color("#F0D8A8"), Color("#D8E8F6"), Color("#E8E0C8"), Color("#FFF0F6"), Color("#2E2626"), Color("#7A86AA"), Color("#C8B07A")][realm]
			if realm == 2 or realm == 4:
				k.gem(_at(Vector3(0, 0, 0.02), Vector3(PI * 0.5, 0, 0), Vector3(1, 0.5, 1)), 0.16, 0.2, MeshKit.glow(rc, 0.3 if realm == 2 else 0.1), 5)
			elif realm == 6:
				for i in range(4): k.capsule(_at(Vector3(cos(i * 1.6) * 0.12, sin(i * 1.6) * 0.12, 0.02), Vector3(0, 0, i * 0.8 + 0.3)), 0.025, 0.12, [Color("#FF5A8A"), Color("#5AD8FF"), Color("#FFE45A"), Color("#8AE05A")][i], 5)
			elif realm == 9:
				k.cone(_at(Vector3(0, 0, -0.02), Vector3(PI * 0.5, 0, 0)), 0.07, 0.06, 0.06, Color("#D8B45A"), 8)
				k.cone(_at(Vector3(0.35, 0.0, -0.02), Vector3(PI * 0.5, 0, 0)), 0.07, 0.06, 0.06, Color("#D8B45A"), 8)
			else:
				k.ellipsoid(_at(Vector3.ZERO), Vector3(0.2, 0.15, 0.1), rc, 8, 5, 0.0, rc.darkened(0.25))
				k.ellipsoid(_at(Vector3(0.2, -0.08, -0.02)), Vector3(0.11, 0.09, 0.07), rc.darkened(0.08), 7, 4)
		"lip":
			# hanging under a grass / snow / frosting lip
			match realm:
				4: # icicles
					for i in range(3): k.cone(_at(Vector3(-0.15 + i * 0.15, 0.0, 0), Vector3(PI, 0, 0)), 0.045 - i * 0.008, 0.0, 0.2 + (i % 2) * 0.15, MeshKit.glow(Color("#DFF4FF"), 0.15), 6, false)
				6: # frosting drops
					for i in range(2): k.ellipsoid(_at(Vector3(-0.1 + i * 0.22, -0.08 - i * 0.05, 0)), Vector3(0.06, 0.12, 0.06), Color("#FFC4E0"), 8, 5)
				2, 7: # glowing crystal / ember shards
					k.gem(_at(Vector3(0, -0.08, 0), Vector3(PI, 0, 0), Vector3(1, 1.6, 1)), 0.06, 0.12, MeshKit.glow(Color("#7CF5FF") if realm == 2 else Color("#FF8A3A"), 0.6), 5)
				9: # pipe end
					k.cone(_at(Vector3(0, -0.15, 0)), 0.05, 0.05, 0.18, Color("#A8AEB8"), 8)
				3: pass
				_: # roots and vines
					var rc := Color("#6A4A30") if realm != 8 else Color("#3A5A7A")
					k.tube(Transform3D.IDENTITY, [Vector3(0, 0.02, 0), Vector3(0.04, -0.12, 0.02), Vector3(-0.02, -0.26, 0.03), Vector3(0.03, -0.38, 0.02)], [0.025, 0.02, 0.014, 0.008], rc, 5)
					if realm == 1 or realm == 5 or realm == 8:
						k.blade(_at(Vector3(0.03, -0.18, 0.04), Vector3(0, 0, 0.9)), 0.12, 0.07, Color("#4E9A44") if realm != 8 else Color("#5AA8B0"), null, 3)
		"fest_lights": # clay lamps with little flames
			for i in range(3):
				var p := Vector3(-0.25 + i * 0.25, 0, (i % 2) * 0.15)
				k.lathe(_at(p), [Vector2(0.0, 0.0), Vector2(0.09, 0.02), Vector2(0.1, 0.06), Vector2(0.05, 0.07)], Color("#C8663A"), 10)
				k.cone(_at(p + Vector3(0, 0.06, 0)), 0.025, 0.0, 0.09, MeshKit.glow(Color("#FFD24A"), 0.95), 6, false)
		"fest_colours": # colour powder heaps
			var cs := [Color("#FF5A8A"), Color("#5AD8FF"), Color("#8AE05A"), Color("#FFE45A")]
			for i in range(4): k.cone(_at(Vector3(-0.3 + i * 0.2, 0, (i % 2) * 0.12)), 0.11, 0.0, 0.12, cs[i], 8, false)
		"fest_eid": # crescent lantern on a post
			k.cone(_at(Vector3.ZERO), 0.03, 0.025, 0.9, Color("#8E7A5A"), 6)
			k.lathe(_at(Vector3(0, 0.75, 0)), [Vector2(0.02, -0.12), Vector2(0.09, -0.06), Vector2(0.1, 0.03), Vector2(0.04, 0.12)], MeshKit.glow(Color("#5ADFA8"), 0.8), 10)
			k.torus(_at(Vector3(0, 0.98, 0), Vector3(PI * 0.5, 0, 0.6)), 0.07, 0.018, MeshKit.glow(Color("#FFE08A"), 0.7), 12, 4, PI * 1.3)
		"fest_lunar": # red paper lantern on a hook
			k.cone(_at(Vector3.ZERO), 0.03, 0.025, 1.1, Color("#5A3A2A"), 6)
			k.tube(Transform3D.IDENTITY, [Vector3(0, 1.08, 0), Vector3(0.18, 1.12, 0), Vector3(0.28, 1.05, 0)], [0.02, 0.02, 0.02], Color("#5A3A2A"), 5)
			k.ellipsoid(_at(Vector3(0.28, 0.86, 0)), Vector3(0.14, 0.17, 0.14), MeshKit.glow(Color("#E5484D"), 0.75), 12, 8)
			k.cone(_at(Vector3(0.28, 0.66, 0)), 0.015, 0.015, 0.06, Color("#FFD24A"), 5)
		"fest_spooky": # gourd lantern with a friendly face
			k.ellipsoid(_at(Vector3(0, 0.17, 0)), Vector3(0.22, 0.17, 0.2), MeshKit.glow(Color("#FF8A2E"), 0.35), 12, 8)
			k.cone(_at(Vector3(0, 0.32, 0)), 0.03, 0.02, 0.08, Color("#4E8A34"), 5)
			for zs in [-1.0, 1.0]: k.cone(_at(Vector3(0.05, 0.22, zs * 0.07), Vector3(0, 0, -PI * 0.5)), 0.035, 0.0, 0.18, MeshKit.glow(Color("#FFE45A"), 0.95), 3, false)
			k.torus(_at(Vector3(0.18, 0.12, 0), Vector3(0, 0, PI * 0.5), Vector3(1, 1, 1.6)), 0.06, 0.015, MeshKit.glow(Color("#FFE45A"), 0.95), 8, 3, PI)
		"fest_winter": # gift boxes
			var gc := [Color("#E5484D"), Color("#5BD14A"), Color("#3D7BE0")]
			for i in range(2):
				var p := Vector3(-0.15 + i * 0.3, 0.12 + i * 0.02, i * 0.1)
				var sz := 0.24 - i * 0.05
				k.rbox(_at(p), Vector3(sz, sz, sz), 0.02, gc[i])
				k.box(_at(p), Vector3(sz * 1.02, sz * 1.02, 0.04), Color("#FFE45A"))
				k.box(_at(p), Vector3(0.04, sz * 1.02, sz * 1.02), Color("#FFE45A"))
				k.torus(_at(p + Vector3(0, sz * 0.5, 0), Vector3(PI * 0.5, 0, 0)), 0.04, 0.012, Color("#FFE45A"), 8, 3)
		"lamp":
			k.cone(_at(Vector3.ZERO), 0.05, 0.04, 0.55, Color("#C8D8E8"), 8)
			k.ellipsoid(_at(Vector3(0, 0.6, 0)), Vector3(0.24, 0.13, 0.24), MeshKit.glow(Color("#6AE0FF"), 0.7), 12, 7, 0.45)
			for i in range(3): k.sphere(Vector3(cos(i * 2.1) * 0.14, 0.66, sin(i * 2.1) * 0.14), 0.03, MeshKit.glow(Color.WHITE, 0.8), 5, 3)
		"fence":
			var fc := Color("#C8964E") if realm != 4 else Color("#E8EEF6")
			for x in [-0.45, 0.0, 0.45]:
				k.rbox(_at(Vector3(x, 0.3, 0)), Vector3(0.09, 0.6, 0.07), 0.02, fc, fc.darkened(0.2))
				k.cone(_at(Vector3(x, 0.6, 0)), 0.05, 0.0, 0.08, fc, 4, false)
			k.rbox(_at(Vector3(0, 0.42, 0.04)), Vector3(1.05, 0.07, 0.04), 0.02, fc.darkened(0.08))
			k.rbox(_at(Vector3(0, 0.2, 0.04)), Vector3(1.05, 0.07, 0.04), 0.02, fc.darkened(0.08))

static func _round_tree(k: MeshKit, leaf: Color, trunk: Color, alt: bool, moon: bool) -> void:
	k.cone(_at(Vector3.ZERO), 0.17, 0.11, 1.4, trunk, 8, false, trunk.lightened(0.1))
	k.tube(Transform3D.IDENTITY, [Vector3(0, 1.0, 0), Vector3(0.3, 1.35, 0.1)], [0.07, 0.04], trunk, 6)
	var lc := leaf
	var blobs := [Vector3(0, 1.85, 0), Vector3(-0.5, 1.6, 0.15), Vector3(0.5, 1.65, -0.1), Vector3(0.1, 2.25, -0.05), Vector3(-0.2, 1.7, -0.4)]
	if alt: blobs = [Vector3(0, 1.7, 0), Vector3(0, 2.25, 0), Vector3(0, 2.7, 0)]
	for i in range(blobs.size()):
		var r := 0.62 - i * 0.05 if not alt else 0.65 - i * 0.12
		k.ellipsoid(_at(blobs[i]), Vector3(r, r * 0.88, r), lc.lightened(0.05 * i + 0.04), 14, 10, 0.0, lc.darkened(0.3))
	if moon:
		for i in range(5): k.sphere(Vector3(cos(i * 1.3) * 0.55, 1.6 + i * 0.15, sin(i * 1.3) * 0.5), 0.05, MeshKit.glow(Color("#BFF4FF"), 0.9), 5, 3)
	else:
		for i in range(4): k.sphere(Vector3(cos(i * 1.6) * 0.55, 1.75 + (i % 2) * 0.3, 0.35 + sin(i * 1.6) * 0.1), 0.07, Color("#FF6A5A") if i % 2 == 0 else Color("#FFD24A"), 6, 4)

static func _pine(k: MeshKit, leaf: Color, trunk: Color, snow: bool) -> void:
	k.cone(_at(Vector3.ZERO), 0.15, 0.1, 0.6, trunk, 8, false)
	var c := Color("#3E8A5A") if snow else leaf
	for i in range(4):
		var y := 0.5 + i * 0.55
		k.cone(_at(Vector3(0, y, 0)), 0.95 - i * 0.2, 0.0, 0.95, c.lightened(0.05 * i), 10, true, c.lightened(0.15))
		if snow: k.cone(_at(Vector3(0, y + 0.55, 0)), 0.55 - i * 0.12, 0.0, 0.4, Color("#FFFFFF"), 10, false)

static func _cactus(k: MeshKit, alt: bool) -> void:
	var c := Color("#5AAE5A")
	k.capsule(_at(Vector3.ZERO), 0.22, 1.7 if not alt else 1.2, c, 10, c.lightened(0.1))
	k.capsule(_at(Vector3(0.38, 0.6, 0), Vector3(0, 0, 0)), 0.13, 0.6, c, 8)
	k.tube(Transform3D.IDENTITY, [Vector3(0.15, 0.6, 0), Vector3(0.38, 0.62, 0)], [0.12, 0.12], c, 8)
	if not alt:
		k.capsule(_at(Vector3(-0.36, 0.9, 0)), 0.12, 0.55, c, 8)
		k.tube(Transform3D.IDENTITY, [Vector3(-0.15, 0.9, 0), Vector3(-0.36, 0.92, 0)], [0.11, 0.11], c, 8)
	k.sphere(Vector3(0, 1.72 if not alt else 1.22, 0), 0.08, Color("#FF7AB0"), 6, 4)

static func _palm(k: MeshKit, alt: bool) -> void:
	var t := Color("#B08A5A")
	var pts := [Vector3.ZERO, Vector3(0.15, 0.9, 0), Vector3(0.4, 1.8, 0), Vector3(0.55, 2.5, 0)]
	k.tube(Transform3D.IDENTITY, pts, [0.16, 0.13, 0.11, 0.09], t, 8)
	var top := Vector3(0.55, 2.5, 0)
	for i in range(7):
		var a := float(i) / 7.0 * TAU
		k.blade(_at(top, Vector3(0, a, 2.0)), 1.3, 0.35, Color("#3EA85A"), Color("#8AD86A"), 5, -0.5)
	if not alt:
		for i in range(3): k.sphere(top + Vector3(cos(i * 2.1) * 0.12, -0.12, sin(i * 2.1) * 0.12), 0.1, Color("#7A5A30"), 6, 4)

static func _lolly(k: MeshKit, alt: bool) -> void:
	k.cone(_at(Vector3.ZERO), 0.06, 0.05, 1.6, Color("#FFF4E8"), 8)
	var c := Color("#FF7AB8") if not alt else Color("#8AD8FF")
	k.cone(_at(Vector3(0, 1.95, -0.05), Vector3(PI * 0.5, 0, 0)), 0.55, 0.55, 0.12, c, 20, true, c.lightened(0.25))
	k.torus(_at(Vector3(0, 1.95, 0.07), Vector3(PI * 0.5, 0, 0)), 0.33, 0.06, Color("#FFFFFF"), 20, 5)
	k.torus(_at(Vector3(0, 1.95, 0.07), Vector3(PI * 0.5, 0, 0)), 0.16, 0.05, c.darkened(0.15), 16, 5)

static func _crystal_tree(k: MeshKit, alt: bool) -> void:
	var c := Color("#8A7AF0") if not alt else Color("#5AD8F0")
	for i in range(5):
		var a := float(i) / 5.0 * TAU
		var h := 1.2 + (i % 3) * 0.4
		k.gem(_at(Vector3(cos(a) * 0.25, h * 0.5, sin(a) * 0.2), Vector3(cos(a) * 0.25, 0, sin(a) * 0.25), Vector3(1, h * 2.0, 1)), 0.16, 0.25, MeshKit.glow(c.lightened(0.1 * i), 0.35), 6)
	k.ellipsoid(_at(Vector3(0, 0.08, 0)), Vector3(0.45, 0.12, 0.4), Color("#4A3E6A"), 10, 5)

static func _dead_tree(k: MeshKit) -> void:
	var c := Color("#2A1E1E")
	k.tube(Transform3D.IDENTITY, [Vector3.ZERO, Vector3(0.05, 0.8, 0), Vector3(-0.1, 1.6, 0), Vector3(0.0, 2.2, 0)], [0.18, 0.13, 0.08, 0.04], c, 7)
	k.tube(Transform3D.IDENTITY, [Vector3(0.03, 1.0, 0), Vector3(0.45, 1.4, 0.05), Vector3(0.7, 1.5, 0.1)], [0.07, 0.04, 0.02], c, 6)
	k.tube(Transform3D.IDENTITY, [Vector3(-0.08, 1.4, 0), Vector3(-0.5, 1.75, -0.05)], [0.05, 0.02], c, 6)
	for p in [Vector3(0.2, 0.6, 0.15), Vector3(-0.1, 1.2, 0.12)]: k.box(_at(p, Vector3(0, 0, 0.4)), Vector3(0.03, 0.2, 0.02), MeshKit.glow(Color("#FF7A2A"), 0.85))

static func _gear_tower(k: MeshKit, alt: bool) -> void:
	var c := Color("#A8AEB8"); var b := Color("#D8B45A")
	k.cone(_at(Vector3.ZERO), 0.22, 0.18, 2.0 if not alt else 1.4, c, 10, true, c.lightened(0.1))
	var top := Vector3(0, 2.0 if not alt else 1.4, 0)
	k.torus(_at(top, Vector3(PI * 0.5, 0, 0)), 0.45, 0.07, b, 18, 5)
	for i in range(8):
		var a := float(i) / 8.0 * TAU
		k.box(_at(top + Vector3(cos(a) * 0.53, sin(a) * 0.53, 0), Vector3(0, 0, a)), Vector3(0.12, 0.1, 0.1), b)
	k.sphere(top, 0.12, MeshKit.glow(Color("#FFE08A"), 0.6), 8, 5)

static func _special(k: MeshKit, realm: int, alt: bool) -> void:
	match realm:
		0: # meadow: hay bale / mailbox
			if alt:
				k.cone(_at(Vector3(0, 0.0, 0)), 0.05, 0.05, 0.9, Color("#8A5A36"), 6)
				k.rbox(_at(Vector3(0.05, 1.0, 0)), Vector3(0.36, 0.26, 0.24), 0.08, Color("#D94A3A"))
			else:
				k.cone(_at(Vector3(0, 0.45, 0), Vector3(PI * 0.5, 0, 0)), 0.45, 0.45, 0.9, Color("#E8C05A"), 14, true, Color("#F2D88A"))
		1: # forest: tree stump with mushrooms (blue caps)
			k.cone(_at(Vector3.ZERO), 0.4, 0.36, 0.5, Color("#6A4A30"), 12, true, Color("#C8A070"))
			for i in range(3): k.ellipsoid(_at(Vector3(0.3 + i * 0.1, 0.15 + i * 0.12, 0.3), Vector3(0, 0, -0.3)), Vector3(0.1, 0.05, 0.1), Color("#6AB8E8"), 8, 4, 0.45)
		2: # caves: glowing crystal cluster
			for i in range(4): k.gem(_at(Vector3((i - 1.5) * 0.18, 0.3, 0), Vector3(0, 0, (i - 1.5) * 0.3), Vector3(1, 2.0 + (i % 2), 1)), 0.13, 0.2, MeshKit.glow(Color("#7CF5FF"), 0.7), 6)
		3: # desert: broken ruin column
			k.cone(_at(Vector3.ZERO), 0.32, 0.3, 1.3 if alt else 0.8, Color("#E0C08A"), 10, true, Color("#F0D8A8"))
			k.rbox(_at(Vector3(0, 0.05, 0)), Vector3(0.8, 0.1, 0.8), 0.03, Color("#C8A06A"))
		4: # frost: ice crystal spire
			k.gem(_at(Vector3(0, 0.7, 0), Vector3.ZERO, Vector3(1, 3.0, 1)), 0.25, 0.3, MeshKit.glow(Color("#BFF0FF"), 0.35), 6)
			k.gem(_at(Vector3(0.25, 0.35, 0.1), Vector3(0, 0, -0.4), Vector3(1, 1.6, 1)), 0.13, 0.2, MeshKit.glow(Color("#E8FAFF"), 0.4), 6)
		5: # lagoon: coral
			var cc := Color("#FF7A7A") if not alt else Color("#FFA84A")
			for i in range(5): k.tube(Transform3D.IDENTITY, [Vector3.ZERO, Vector3((i - 2) * 0.12, 0.4, (i % 2) * 0.1), Vector3((i - 2) * 0.22, 0.75 + (i % 2) * 0.15, 0)], [0.07, 0.05, 0.03], cc, 6)
		6: # candy: candy cane
			k.tube(Transform3D.IDENTITY, [Vector3.ZERO, Vector3(0, 1.0, 0), Vector3(0.12, 1.25, 0), Vector3(0.3, 1.2, 0)], [0.08, 0.08, 0.08, 0.08], Color("#FF4A6A"), 8, [Color("#FF4A6A"), Color("#FFFFFF"), Color("#FF4A6A"), Color("#FFFFFF")])
		7: # volcano: obsidian spike with ember glow
			k.cone(_at(Vector3.ZERO), 0.3, 0.0, 1.3, Color("#2A2230"), 6, false, Color("#4A3A5A"))
			k.box(_at(Vector3(0.08, 0.4, 0.15), Vector3(0, 0, 0.3)), Vector3(0.03, 0.35, 0.02), MeshKit.glow(Color("#FF7A2A"), 0.9))
		8: # grove: moonstone with runes
			k.ellipsoid(_at(Vector3(0, 0.5, 0)), Vector3(0.3, 0.55, 0.22), Color("#5A6080"), 10, 7)
			for i in range(3): k.box(_at(Vector3(0.0, 0.3 + i * 0.22, 0.22)), Vector3(0.15, 0.04, 0.02), MeshKit.glow(Color("#9AF0FF"), 0.85))
		9: # clockwork: gear
			k.torus(_at(Vector3(0, 0.55, 0), Vector3(PI * 0.5, 0, 0)), 0.42, 0.1, Color("#D8B45A"), 20, 5)
			for i in range(10):
				var a := float(i) / 10.0 * TAU
				k.box(_at(Vector3(cos(a) * 0.52, 0.55 + sin(a) * 0.52, 0), Vector3(0, 0, a)), Vector3(0.14, 0.12, 0.14), Color("#D8B45A"))
