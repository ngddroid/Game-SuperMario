class_name TileArt
## 3D models for the special and dynamic tiles. Origin = bottom-centre of the tile (x+0.5, y, 0).

static func _k() -> MeshKit: return MeshKit.new()
static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

static func mesh(t: int, variant: int, realm: int) -> ArrayMesh:
	match t:
		Proto.T_CRATE: return crate(true)
		Proto.T_CRATE_USED: return crate(false)
		Proto.T_BRICK: return crystal_block(realm)
		Proto.T_CRUMBLE: return crumble()
		Proto.T_ONEWAY: return oneway(variant, realm)
		Proto.T_SPIKE: return spikes(false, realm)
		Proto.T_SPIKE_DOWN: return spikes(true, realm)
		Proto.T_ICE: return ice()
		Proto.T_CONV_L: return conveyor(-1)
		Proto.T_CONV_R: return conveyor(1)
		Proto.T_BOUNCE: return jelly()
	return _k().rbox(_at(Vector3(0, 0.5, 0)), Vector3(0.9, 0.9, 0.9), 0.1, Color.MAGENTA).commit()

## Rune crate: warm wooden box, darker frame, glowing rune on the front (used crates: dim, darker wood).
static func crate(active: bool) -> ArrayMesh:
	var k := _k()
	var wood := Color(0.78, 0.5, 0.27) if active else Color(0.5, 0.36, 0.26)
	var frame := wood.darkened(0.35)
	k.rbox(_at(Vector3(0, 0.49, 0)), Vector3(0.96, 0.96, 0.96), 0.09, wood.lightened(0.06), wood.darkened(0.12))
	# frame bars on the front (slightly proud of the face)
	for y in [0.1, 0.88]:
		k.rbox(_at(Vector3(0, y, 0.47)), Vector3(0.94, 0.14, 0.06), 0.03, frame)
	for x in [-0.4, 0.4]:
		k.rbox(_at(Vector3(x, 0.49, 0.47)), Vector3(0.14, 0.92, 0.06), 0.03, frame)
	# plank lines
	for y in [0.34, 0.64]:
		k.box(_at(Vector3(0, y, 0.475)), Vector3(0.66, 0.025, 0.02), wood.darkened(0.25))
	var rune := MeshKit.glow(Color(0.42, 0.98, 1.0), 0.85) if active else Color(0.42, 0.42, 0.46)
	k.torus(_at(Vector3(0, 0.49, 0.5), Vector3(PI * 0.5, 0, 0)), 0.17, 0.035, rune, 18, 6)
	k.gem(_at(Vector3(0, 0.49, 0.52), Vector3(PI * 0.5, 0, 0), Vector3(1, 0.5, 1)), 0.09, 0.09, rune, 4)
	for a in [0.0, PI * 0.5, PI, PI * 1.5]:
		k.box(_at(Vector3(cos(a) * 0.27, 0.49 + sin(a) * 0.27, 0.5), Vector3(0, 0, a), Vector3.ONE), Vector3(0.07, 0.07, 0.03), rune)
	return k.commit()

static func crystal_block(realm: int) -> ArrayMesh:
	var k := _k()
	var base := Color(0.45, 0.82, 1.0)
	if realm == 7: base = Color(1.0, 0.6, 0.35)
	elif realm == 6: base = Color(1.0, 0.6, 0.82)
	k.rbox(_at(Vector3(0, 0.49, 0)), Vector3(0.95, 0.95, 0.95), 0.12, base.lightened(0.2), base.darkened(0.25))
	# facets on the front face
	k.gem(_at(Vector3(-0.18, 0.62, 0.42), Vector3(PI * 0.5, 0, 0.4), Vector3(1, 0.35, 1)), 0.2, 0.2, MeshKit.glow(base.lightened(0.45), 0.35), 5)
	k.gem(_at(Vector3(0.2, 0.32, 0.42), Vector3(PI * 0.5, 0, -0.3), Vector3(1, 0.35, 1)), 0.16, 0.16, MeshKit.glow(base.lightened(0.3), 0.25), 5)
	k.box(_at(Vector3(-0.28, 0.78, 0.48), Vector3(0, 0, 0.8)), Vector3(0.18, 0.04, 0.02), MeshKit.glow(Color.WHITE, 0.6))
	return k.commit()

static func crumble() -> ArrayMesh:
	var k := _k()
	var c := Color(0.8, 0.66, 0.47)
	k.rbox(_at(Vector3(0, 0.49, 0)), Vector3(0.95, 0.92, 0.95), 0.1, c.lightened(0.08), c.darkened(0.2))
	var crack := c.darkened(0.55)
	k.box(_at(Vector3(-0.1, 0.55, 0.48), Vector3(0, 0, 0.9)), Vector3(0.5, 0.035, 0.02), crack)
	k.box(_at(Vector3(0.18, 0.35, 0.48), Vector3(0, 0, -0.5)), Vector3(0.36, 0.035, 0.02), crack)
	k.box(_at(Vector3(0.05, 0.72, 0.48), Vector3(0, 0, 0.2)), Vector3(0.3, 0.03, 0.02), crack)
	for p in [Vector3(-0.3, 0.06, 0.4), Vector3(0.32, 0.05, 0.38)]:
		k.sphere(p, 0.07, c.darkened(0.2), 6, 4)
	return k.commit()

## One-way platform: variant 0 middle, 1 left end, 2 right end, 3 single.
static func oneway(variant: int, realm: int) -> ArrayMesh:
	var k := _k()
	var cloud := realm == 6 or realm == 4 or realm == 8
	if cloud:
		var top := Color(1.0, 0.98, 1.0) if realm != 8 else Color(0.82, 0.86, 1.0)
		var bot := top.darkened(0.2)
		for i in range(3):
			var x := -0.33 + i * 0.33
			k.ellipsoid(_at(Vector3(x, 0.82, 0.0)), Vector3(0.26, 0.17, 0.55), top, 10, 6, 0.0, bot)
		if variant == 1 or variant == 3: k.ellipsoid(_at(Vector3(-0.48, 0.8, 0.0)), Vector3(0.18, 0.14, 0.45), top, 10, 6, 0.0, bot)
		if variant == 2 or variant == 3: k.ellipsoid(_at(Vector3(0.48, 0.8, 0.0)), Vector3(0.18, 0.14, 0.45), top, 10, 6, 0.0, bot)
		return k.commit()
	var wood := Color(0.72, 0.5, 0.3)
	if realm == 2: wood = Color(0.55, 0.45, 0.85)
	elif realm == 7: wood = Color(0.35, 0.28, 0.28)
	elif realm == 9: wood = Color(0.78, 0.66, 0.4)
	k.rbox(_at(Vector3(0, 0.87, 0)), Vector3(1.02, 0.2, 1.3), 0.06, wood.lightened(0.08), wood.darkened(0.2))
	k.box(_at(Vector3(-0.25, 0.975, 0)), Vector3(0.02, 0.01, 1.28), wood.darkened(0.3))
	k.box(_at(Vector3(0.25, 0.975, 0)), Vector3(0.02, 0.01, 1.28), wood.darkened(0.3))
	if variant == 1 or variant == 3:
		k.cone(_at(Vector3(-0.42, 0.45, 0.45)), 0.05, 0.05, 0.42, wood.darkened(0.3), 6)
		k.sphere(Vector3(-0.42, 0.97, 0.6), 0.06, wood.darkened(0.2), 6, 4)
	if variant == 2 or variant == 3:
		k.cone(_at(Vector3(0.42, 0.45, 0.45)), 0.05, 0.05, 0.42, wood.darkened(0.3), 6)
		k.sphere(Vector3(0.42, 0.97, 0.6), 0.06, wood.darkened(0.2), 6, 4)
	return k.commit()

static func spikes(down: bool, realm: int) -> ArrayMesh:
	var k := _k()
	var metal := Color(0.75, 0.78, 0.85)
	if realm == 2 or realm == 8: metal = Color(0.6, 0.85, 1.0)
	elif realm == 7: metal = Color(0.35, 0.3, 0.32)
	var tip := metal.lightened(0.4)
	var base_y := 1.0 if down else 0.0
	var dir := -1.0 if down else 1.0
	k.rbox(_at(Vector3(0, base_y + dir * 0.06, 0)), Vector3(0.98, 0.12, 1.2), 0.04, metal.darkened(0.35))
	for i in range(3):
		for j in range(2):
			var x := -0.32 + i * 0.32 + (0.16 if j == 1 else 0.0)
			var z := -0.28 + j * 0.56
			if x > 0.45: continue
			var xf := _at(Vector3(x, base_y + dir * 0.1, z), Vector3(PI if down else 0.0, 0, 0))
			k.cone(xf, 0.13, 0.0, 0.62, metal, 8, false, tip)
	return k.commit()

static func ice() -> ArrayMesh:
	var k := _k()
	var c := Color(0.7, 0.92, 1.0)
	k.rbox(_at(Vector3(0, 0.49, 0)), Vector3(0.98, 0.98, 1.3), 0.12, MeshKit.glow(c.lightened(0.3), 0.1), c.darkened(0.15))
	k.box(_at(Vector3(-0.2, 0.7, 0.66), Vector3(0, 0, 0.7)), Vector3(0.34, 0.035, 0.01), MeshKit.glow(Color.WHITE, 0.6))
	k.box(_at(Vector3(0.05, 0.58, 0.66), Vector3(0, 0, 0.7)), Vector3(0.16, 0.03, 0.01), MeshKit.glow(Color.WHITE, 0.5))
	return k.commit()

static func conveyor(dir: int) -> ArrayMesh:
	var k := _k()
	var body := Color(0.38, 0.42, 0.5)
	k.rbox(_at(Vector3(0, 0.45, 0)), Vector3(0.98, 0.9, 1.25), 0.08, body, body.darkened(0.3))
	k.rbox(_at(Vector3(0, 0.92, 0)), Vector3(1.0, 0.12, 1.28), 0.04, Color(0.18, 0.18, 0.22))
	var arrow := MeshKit.glow(Color(1.0, 0.85, 0.25), 0.6)
	for i in range(2):
		var x := -0.18 + i * 0.36
		k.box(_at(Vector3(x, 0.55, 0.63), Vector3(0, 0, dir * 0.7)), Vector3(0.22, 0.06, 0.02), arrow)
		k.box(_at(Vector3(x, 0.38, 0.63), Vector3(0, 0, -dir * 0.7)), Vector3(0.22, 0.06, 0.02), arrow)
	for x in [-0.42, 0.42]:
		k.cone(_at(Vector3(x, 0.45, 0.62), Vector3(PI * 0.5, 0, 0)), 0.14, 0.14, 0.04, Color(0.7, 0.72, 0.78), 10)
	return k.commit()

static func jelly() -> ArrayMesh:
	var k := _k()
	var base := Color(0.55, 0.45, 0.65)
	k.rbox(_at(Vector3(0, 0.3, 0)), Vector3(0.98, 0.6, 1.2), 0.1, base, base.darkened(0.25))
	var gel := Color(1.0, 0.45, 0.7)
	k.ellipsoid(_at(Vector3(0, 0.6, 0)), Vector3(0.5, 0.36, 0.62), MeshKit.glow(gel, 0.15), 14, 8, 0.5)
	k.sphere(Vector3(-0.18, 0.86, 0.32), 0.07, MeshKit.glow(Color.WHITE, 0.7), 6, 4)
	return k.commit()

static var _coin: ArrayMesh
static func coin_mesh() -> ArrayMesh:
	if _coin: return _coin
	var k := _k()
	var gold := Color(1.0, 0.8, 0.22)
	var rim := Color(0.93, 0.62, 0.12)
	var xf := _at(Vector3(0, 0, -0.045), Vector3(PI * 0.5, 0, 0))
	k.cone(xf, 0.31, 0.31, 0.09, MeshKit.glow(rim, 0.12), 20, true, MeshKit.glow(gold, 0.18))
	k.torus(_at(Vector3(0, 0, 0.05), Vector3(PI * 0.5, 0, 0)), 0.22, 0.025, MeshKit.glow(Color(1.0, 0.92, 0.55), 0.3), 20, 5)
	k.gem(_at(Vector3(0, 0, 0.05), Vector3(PI * 0.5, 0, 0), Vector3(1, 0.3, 1)), 0.11, 0.11, MeshKit.glow(Color(1.0, 0.95, 0.6), 0.35), 5)
	k.torus(_at(Vector3(0, 0, -0.06), Vector3(PI * 0.5, 0, 0)), 0.22, 0.025, MeshKit.glow(Color(1.0, 0.92, 0.55), 0.3), 20, 5)
	_coin = k.commit()
	return _coin
