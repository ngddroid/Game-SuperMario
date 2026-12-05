class_name Zappers
## Toy blasters for the FIRE button (docs/ROUND4_VISUALS_WEAPONS_POLISH.md §C): the gun Rufi holds, the shots,
## and what a blasted foe looks like (bubble / ice block). Bright sci-fi toy guns firing energy bolts; foes poof
## into sparkles, never anything gory.

const COLS := [Color("#FF8A3A"), Color("#3DB6F0"), Color("#FF5A6E"), Color("#5BD14A"), Color("#FF7AB8"), Color("#9AE8FF"), Color("#B8F04A"), Color("#FFB42E"), Color("#B48AFF"), Color("#FF6AD5")]
static var _cache := {}

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

# ------------------------------------------------------------------ blasters (grip at origin, barrel along +X)
const DARK := Color("#3A3F4A")

## Shared toy-blaster parts: body block, angled grip, trigger and a top sight.
static func _base(k: MeshKit, body: Color, length: float, hgt: float, wid: float) -> void:
	k.rbox(_at(Vector3(length * 0.5 - 0.05, 0.075, 0)), Vector3(length, hgt, wid), 0.022, body.lightened(0.05), body.darkened(0.22))
	k.rbox(_at(Vector3(-0.015, -0.035, 0), Vector3(0, 0, 0.32)), Vector3(0.075, 0.17, wid * 0.82), 0.02, DARK, DARK.darkened(0.25))
	k.rbox(_at(Vector3(0.045, -0.005, 0)), Vector3(0.018, 0.055, 0.02), 0.006, DARK.darkened(0.2))
	k.rbox(_at(Vector3(length * 0.35, 0.075 + hgt * 0.5 + 0.012, 0)), Vector3(0.05, 0.022, 0.02), 0.006, DARK)

static func _barrel(k: MeshKit, at: Vector3, r: float, length: float, col: Color, r_end := -1.0) -> void:
	k.cone(_at(at, Vector3(0, 0, -PI * 0.5)), r, r if r_end < 0.0 else r_end, length, col, 12, true, col.lightened(0.1))

static func _ring(k: MeshKit, at: Vector3, r: float, col: Color, thick := 0.012) -> void:
	k.torus(_at(at, Vector3(0, 0, PI * 0.5)), r, thick, col, 14, 5)

## Length of each blaster to its muzzle (for the flash and the shot spawn).
const MUZZLE := [0.32, 0.34, 0.37, 0.44, 0.36, 0.4, 0.33, 0.3, 0.5, 0.42]

static func model(kind: int) -> ArrayMesh:
	var key := "gun%d" % kind
	if _cache.has(key): return _cache[key]
	var k := MeshKit.new()
	var c: Color = COLS[kind % COLS.size()]
	var white := Color("#F4F6FA")
	match kind:
		0: # Pop Pistol: compact orange pistol, white barrel, teal energy cell
			_base(k, c, 0.24, 0.09, 0.07)
			_barrel(k, Vector3(0.18, 0.08, 0), 0.03, 0.12, white)
			_ring(k, Vector3(0.3, 0.08, 0), 0.034, MeshKit.glow(Color("#5AE0FF"), 0.8))
			k.sphere(Vector3(0.08, 0.13, 0), 0.032, MeshKit.glow(Color("#5AE0FF"), 0.9), 10, 6)
		1: # Twin Blasters: stacked double barrels
			_base(k, c, 0.26, 0.11, 0.07)
			for yy in [0.055, 0.105]:
				_barrel(k, Vector3(0.2, yy, 0), 0.022, 0.13, white)
				_ring(k, Vector3(0.33, yy, 0), 0.026, MeshKit.glow(Color("#BFF4FF"), 0.8), 0.009)
			k.sphere(Vector3(0.06, 0.14, 0), 0.028, MeshKit.glow(Color("#FFE45A"), 0.9), 10, 6)
		2: # Scatter Blaster: chunky body, flared muzzle, pump grip
			_base(k, c, 0.28, 0.1, 0.09)
			_barrel(k, Vector3(0.22, 0.08, 0), 0.04, 0.1, DARK.lightened(0.2), 0.075)
			k.rbox(_at(Vector3(0.17, 0.015, 0)), Vector3(0.12, 0.04, 0.07), 0.015, Color("#8A5A30"))
			for i in range(3): k.sphere(Vector3(0.06 + i * 0.045, 0.135, 0), 0.016, MeshKit.glow(Color("#FFB42E"), 0.9), 6, 4)
		3: # Rapid Repeater: long body, drum magazine, vented barrel
			_base(k, c, 0.34, 0.08, 0.07)
			k.cone(_at(Vector3(0.12, -0.02, -0.035), Vector3(PI * 0.5, 0, 0)), 0.06, 0.06, 0.07, DARK.lightened(0.1), 14, true, Color("#5BD14A"))
			_barrel(k, Vector3(0.28, 0.075, 0), 0.02, 0.16, white)
			for i in range(3): _ring(k, Vector3(0.31 + i * 0.04, 0.075, 0), 0.026, DARK, 0.008)
			k.sphere(Vector3(0.2, 0.125, 0), 0.025, MeshKit.glow(Color("#C8FF7A"), 0.9), 8, 5)
		4: # Bubble Bazooka: a big tube with a bubble tank on top
			_base(k, c, 0.16, 0.08, 0.07)
			_barrel(k, Vector3(-0.08, 0.14, 0), 0.07, 0.44, c.lightened(0.15))
			_ring(k, Vector3(0.36, 0.14, 0), 0.075, white, 0.018)
			k.sphere(Vector3(0.06, 0.25, 0), 0.06, MeshKit.glow(Color("#8CE0FF"), 0.6), 12, 8)
		5: # Frost Ray: rounded ray gun, glowing rings, ice crystal tip
			k.ellipsoid(_at(Vector3(0.1, 0.08, 0)), Vector3(0.13, 0.06, 0.05), c, 14, 8, 0.0, c.darkened(0.25))
			k.rbox(_at(Vector3(-0.015, -0.035, 0), Vector3(0, 0, 0.32)), Vector3(0.075, 0.17, 0.06), 0.02, DARK)
			_barrel(k, Vector3(0.2, 0.08, 0), 0.03, 0.16, white, 0.018)
			for i in range(3): _ring(k, Vector3(0.23 + i * 0.045, 0.08, 0), 0.045 - i * 0.006, MeshKit.glow(Color("#7CDFFF"), 0.85), 0.01)
			k.gem(_at(Vector3(0.39, 0.08, 0), Vector3(0, 0, -PI * 0.5)), 0.025, 0.06, MeshKit.glow(Color("#DFF8FF"), 0.8), 6)
		6: # Disc Launcher: a wide body with a glowing disc loaded on top
			_base(k, c, 0.28, 0.1, 0.1)
			k.cone(_at(Vector3(0.18, 0.13, 0)), 0.075, 0.075, 0.02, MeshKit.glow(Color("#E4FF7A"), 0.7), 18)
			_ring(k, Vector3(0.24, 0.07, 0), 0.04, DARK, 0.012)
		7: # Seeker Rockets: a box launcher with three rocket tubes
			k.rbox(_at(Vector3(0.1, 0.11, 0)), Vector3(0.28, 0.15, 0.13), 0.025, DARK.lightened(0.25), DARK)
			k.rbox(_at(Vector3(-0.015, -0.035, 0), Vector3(0, 0, 0.32)), Vector3(0.075, 0.17, 0.06), 0.02, DARK)
			for yy in [0.07, 0.15]:
				for zz in [-0.035, 0.035]:
					if yy > 0.1 and zz > 0.0: continue
					k.cone(_at(Vector3(0.24, yy, zz), Vector3(0, 0, -PI * 0.5)), 0.022, 0.0, 0.05, c, 8, false)
			k.rbox(_at(Vector3(0.1, 0.11, 0.066)), Vector3(0.2, 0.05, 0.01), 0.005, c)
		8: # Thunder Rifle: long rifle, stock, coil rings, forked tip
			_base(k, c, 0.4, 0.07, 0.06)
			k.rbox(_at(Vector3(-0.1, 0.06, 0)), Vector3(0.12, 0.09, 0.05), 0.02, DARK)
			_barrel(k, Vector3(0.34, 0.075, 0), 0.018, 0.12, white)
			for i in range(3): _ring(k, Vector3(0.18 + i * 0.05, 0.075, 0), 0.04, MeshKit.glow(Color("#E0C8FF"), 0.85), 0.01)
			for zz in [-0.02, 0.02]: k.cone(_at(Vector3(0.45, 0.075, zz), Vector3(0, 0, -PI * 0.5 + zz * 6.0)), 0.008, 0.0, 0.06, Color("#FFE45A"), 5, false)
		_: # Nova Cannon: chunky cannon with a glowing orb chamber in a gold cage
			_base(k, Color("#E8B84A"), 0.3, 0.12, 0.11)
			_barrel(k, Vector3(0.24, 0.085, 0), 0.06, 0.12, c, 0.08)
			_ring(k, Vector3(0.36, 0.085, 0), 0.08, Color("#F6C431"), 0.016)
			k.sphere(Vector3(0.1, 0.18, 0), 0.07, MeshKit.glow(c, 0.9), 14, 8)
			k.torus(_at(Vector3(0.1, 0.18, 0)), 0.075, 0.012, Color("#F6C431"), 16, 4)
			k.torus(_at(Vector3(0.1, 0.18, 0), Vector3(PI * 0.5, 0, 0)), 0.075, 0.01, Color("#F6C431"), 16, 4)
	_cache[key] = k.commit()
	return _cache[key]

# ------------------------------------------------------------------ shots (type = Kotlin Projectile.W_* = 10 + kind)
const GLOW := {10: [Color(1.0, 0.6, 0.25, 0.8), 0.9], 11: [Color(0.35, 0.75, 1.0, 0.8), 0.9], 12: [Color(1.0, 0.4, 0.45, 0.8), 0.6],
	13: [Color(0.5, 1.0, 0.4, 0.8), 0.6], 15: [Color(0.7, 0.93, 1.0, 0.7), 0.9], 16: [Color(0.85, 1.0, 0.4, 0.7), 1.0],
	17: [Color(1.0, 0.7, 0.3, 0.9), 0.7], 18: [Color(0.75, 0.6, 1.0, 0.9), 1.1], 19: [Color(1.0, 0.45, 0.85, 0.9), 2.2]}

static func projectile(type: int) -> Node3D:
	var root := Node3D.new()
	var spin := Node3D.new(); spin.name = "spin"; root.add_child(spin)
	var key := "shot%d" % type
	if not _cache.has(key): _cache[key] = _shot(type).commit()
	var mi := MeshInstance3D.new(); mi.mesh = _cache[key]
	if type == 14:
		var m := Mats.make_lit(Mats.toon_alpha)
		m.set_shader_parameter("tint", Color(0.75, 0.93, 1.0, 0.22))
		mi.material_override = m
	else:
		mi.material_override = Mats.toon_static
	spin.add_child(mi)
	if GLOW.has(type):
		var g := Fx.glow_sprite(GLOW[type][0], GLOW[type][1]); g.name = "glow"; root.add_child(g)
	return root

static func _bolt(k: MeshKit, col: Color, length: float, r: float) -> void:
	k.ellipsoid(_at(Vector3.ZERO), Vector3(length, r, r), MeshKit.glow(col, 0.85), 10, 6)
	k.ellipsoid(_at(Vector3(length * 0.25, 0, 0)), Vector3(length * 0.55, r * 0.5, r * 0.5), MeshKit.glow(Color.WHITE, 1.0), 8, 5)

static func _shot(type: int) -> MeshKit:
	var k := MeshKit.new()
	match type:
		10: _bolt(k, Color("#FF9A4A"), 0.18, 0.055)
		11: _bolt(k, Color("#5AC8FF"), 0.18, 0.05)
		12: k.sphere(Vector3.ZERO, 0.07, MeshKit.glow(Color("#FF6A7A"), 0.9), 8, 5)
		13: _bolt(k, Color("#8CFF6A"), 0.14, 0.03)
		14:
			k.sphere(Vector3.ZERO, 0.3, Color(0.85, 0.95, 1.0), 16, 10)
			k.ellipsoid(_at(Vector3(0.1, 0.13, 0.22)), Vector3(0.06, 0.04, 0.02), MeshKit.glow(Color.WHITE, 1.0), 8, 5)
		15:
			k.gem(_at(Vector3.ZERO, Vector3(0, 0, -PI * 0.5)), 0.06, 0.2, MeshKit.glow(Color("#CFF4FF"), 0.75), 6)
			_bolt(k, Color("#9AE8FF"), 0.12, 0.03)
		16:
			k.cone(_at(Vector3.ZERO), 0.18, 0.18, 0.04, MeshKit.glow(Color("#E4FF7A"), 0.7), 18)
			k.torus(_at(Vector3(0, 0.02, 0)), 0.18, 0.02, Color("#5A7A2A"), 18, 4)
		17:
			k.capsule(_at(Vector3.ZERO, Vector3(0, 0, -PI * 0.5)), 0.04, 0.16, Color("#F4F6FA"), 8)
			k.cone(_at(Vector3(0.1, 0, 0), Vector3(0, 0, -PI * 0.5)), 0.04, 0.0, 0.07, Color("#FF8A3A"), 8, false)
			for i in range(3): k.blade(_at(Vector3(-0.08, 0, 0), Vector3(float(i) / 3.0 * TAU, 0, PI * 0.5)), 0.06, 0.04, Color("#FF5A3A"), null, 2)
		18:
			for i in range(3): k.ellipsoid(_at(Vector3(-0.12 + i * 0.12, (0.03 if i % 2 == 0 else -0.03), 0), Vector3(0, 0, (0.5 if i % 2 == 0 else -0.5))), Vector3(0.08, 0.025, 0.025), MeshKit.glow(Color("#E8D8FF"), 1.0), 8, 4)
		19:
			k.sphere(Vector3.ZERO, 0.3, MeshKit.glow(Color("#FF6AD5"), 0.8), 16, 10)
			k.sphere(Vector3.ZERO, 0.18, MeshKit.glow(Color.WHITE, 1.0), 12, 8)
	return k

## Per-frame shot animation. a = [vx, vy, kind].
static func update_shot(node: Node3D, type: int, a: Array, t: float, facing: float) -> void:
	var sp := node.get_node("spin") as Node3D
	node.position.z = 0.25
	var vx: float = a[0]; var vy: float = a[1]
	var dir := atan2(vy, vx)
	var g := node.get_node_or_null("glow") as Node3D
	match type:
		14:
			var big := 1.4 if float(a[2]) > 0.5 else 1.0
			sp.scale = Vector3(1.0 + sin(t * 9.0) * 0.06, 1.0 - sin(t * 9.0) * 0.06, 1.0) * big
			sp.position.y = 0.3 * big
		16: sp.rotation = Vector3(0.4, t * 26.0, 0.0); sp.position.y = 0.18
		19:
			var big := 1.35 if float(a[2]) > 0.5 else 1.0
			sp.scale = Vector3.ONE * big * (1.0 + sin(t * 18.0) * 0.08); sp.position.y = 0.4 * big
			if g: g.position.y = 0.4 * big
		_:
			sp.rotation.z = dir
			sp.position.y = 0.15
			if g:
				g.position.y = 0.15
				g.scale = Vector3.ONE * (1.0 + sin(t * 30.0) * 0.12)

# ------------------------------------------------------------------ zapped foes
## Bubble (floats off and pops) and ice block (bounce on it) around an enemy node. Created on first use.
static func foe_state(n: Node3D, body: Node3D, frozen: bool, bubbled: bool, t: float) -> void:
	var ice := n.get_node_or_null("ice") as MeshInstance3D
	var bub := n.get_node_or_null("bubble") as MeshInstance3D
	if frozen and ice == null:
		if not _cache.has("ice"):
			var k := MeshKit.new()
			k.rbox(_at(Vector3(0, 0.45, 0)), Vector3(1.0, 0.95, 0.9), 0.1, Color(0.82, 0.95, 1.0), Color(0.6, 0.8, 1.0))
			_cache["ice"] = k.commit()
		var im := Mats.make_lit(Mats.toon_alpha)
		im.set_shader_parameter("tint", Color(0.85, 0.96, 1.0, 0.42))
		ice = MeshInstance3D.new(); ice.name = "ice"; ice.mesh = _cache["ice"]; ice.material_override = im
		n.add_child(ice)
	if bubbled and bub == null:
		if not _cache.has("bubble"):
			var k := MeshKit.new()
			k.sphere(Vector3(0, 0.4, 0), 0.62, Color(0.85, 0.95, 1.0), 18, 12)
			k.ellipsoid(_at(Vector3(0.2, 0.68, 0.45)), Vector3(0.1, 0.06, 0.03), MeshKit.glow(Color.WHITE, 1.0), 8, 5)
			_cache["bubble"] = k.commit()
		var bm := Mats.make_lit(Mats.toon_alpha)
		bm.set_shader_parameter("tint", Color(0.8, 0.94, 1.0, 0.16))
		bub = MeshInstance3D.new(); bub.name = "bubble"; bub.mesh = _cache["bubble"]; bub.material_override = bm
		n.add_child(bub)
	if ice: ice.visible = frozen
	if bub:
		bub.visible = bubbled
		if bubbled: bub.scale = Vector3(1.0 + sin(t * 7.0) * 0.05, 1.0 - sin(t * 7.0) * 0.05, 1.0)
	if bubbled:
		body.rotation.z = sin(t * 2.5) * 0.5
		body.position.y = 0.1
	if frozen and not n.has_meta("tinted"):
		n.set_meta("tinted", true)
		var m := Enemies.dyn_mat(n, body)
		var v: Variant = m.get_shader_parameter("tint")
		m.set_shader_parameter("tint", Color(0.7, 0.85, 1.0, (v as Color).a if v is Color else 1.0))
	elif not frozen and n.has_meta("tinted"):
		n.remove_meta("tinted")
		var m := Enemies.dyn_mat(n, body)
		var v: Variant = m.get_shader_parameter("tint")
		m.set_shader_parameter("tint", Color(1.0, 1.0, 1.0, (v as Color).a if v is Color else 1.0))
