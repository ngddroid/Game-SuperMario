class_name Items
## Pickups, projectiles and level objects in 3D. Static meshes are built once and cached by key.

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)
static func _node(parent: Node3D, name: String, pos := Vector3.ZERO) -> Node3D:
	var n := Node3D.new(); n.name = name; n.position = pos; parent.add_child(n); return n

static var _cache := {}
static func _mesh_node(parent: Node3D, key: String, pos := Vector3.ZERO) -> MeshInstance3D:
	if not _cache.has(key): _cache[key] = _build(key).commit()
	var mi := MeshInstance3D.new()
	mi.mesh = _cache[key]
	mi.material_override = Mats.toon_static
	mi.position = pos
	parent.add_child(mi)
	return mi

# ------------------------------------------------------------------ pickups (item id)
static func pickup(item: int) -> Node3D:
	var root := Node3D.new()
	var spin := _node(root, "spin", Vector3(0, 0.35, 0))
	var col := Color(1, 1, 0.7, 0.45)
	var key := "heart"
	match item:
		2: key = "sprout"; col = Color(0.6, 1.0, 0.5, 0.45)
		3: key = "spark"; col = Color(1.0, 0.8, 0.3, 0.6)
		4: key = "leaf"; col = Color(0.7, 1.0, 0.5, 0.45)
		5: key = "comet"; col = Color(1.0, 0.95, 0.5, 0.6)
		6: key = "heart"; col = Color(1.0, 0.4, 0.5, 0.45)
	_mesh_node(spin, key)
	var g := Fx.glow_sprite(col, 1.4); g.position = Vector3(0, 0.35, -0.1); root.add_child(g)
	return root

# ------------------------------------------------------------------ projectiles
static func projectile(type: int) -> Node3D:
	if type >= 10: return Zappers.projectile(type)
	var root := Node3D.new()
	var spin := _node(root, "spin")
	match type:
		0:
			_mesh_node(spin, "acorn_p")
			root.add_child(Fx.glow_sprite(Color(1.0, 0.85, 0.3, 0.6), 0.8))
		1:
			_mesh_node(spin, "seed_p")
		2:
			_mesh_node(spin, "boss_p")
			root.add_child(Fx.glow_sprite(Color(1.0, 0.4, 0.6, 0.6), 1.2))
		_:
			_mesh_node(spin, "dragon_p")
			root.add_child(Fx.glow_sprite(Color(1.0, 0.5, 0.2, 0.8), 0.9))
	return root

# ------------------------------------------------------------------ level objects
static func mover(width: float, realm: int) -> Node3D:
	var root := Node3D.new()
	var w := maxf(width, 1.0)
	var key := "mover_%d_%d" % [int(round(w * 10.0)), realm]
	if not _cache.has(key): _cache[key] = _mover_kit(w, realm).commit()
	var mi := MeshInstance3D.new(); mi.mesh = _cache[key]; mi.material_override = Mats.toon_static
	mi.position = Vector3(0, -0.36, 0)
	root.add_child(mi)
	return root

static func _mover_kit(w: float, realm: int) -> MeshKit:
	var k := MeshKit.new()
	if realm == 6 or realm == 4 or realm == 8:
		var top := Color(1, 0.98, 1) if realm != 8 else Color(0.82, 0.86, 1.0)
		for i in range(int(w * 2.0)):
			k.ellipsoid(_at(Vector3(-w * 0.5 + 0.25 + i * 0.5, 0.2, 0)), Vector3(0.32, 0.2, 0.6), top, 10, 6, 0.0, top.darkened(0.2))
		return k
	var c := Color("#C8A46A") if realm != 9 else Color("#A8AEB8")
	k.rbox(_at(Vector3(0, 0.2, 0)), Vector3(w, 0.3, 1.25), 0.08, c.lightened(0.1), c.darkened(0.25))
	for i in range(1, int(w)):
		k.box(_at(Vector3(-w * 0.5 + i, 0.355, 0)), Vector3(0.02, 0.01, 1.2), c.darkened(0.35))
	k.torus(_at(Vector3(-w * 0.5 + 0.14, 0.12, 0.62), Vector3(PI * 0.5, 0, 0)), 0.07, 0.02, Color("#8E98A8"), 10, 4)
	k.torus(_at(Vector3(w * 0.5 - 0.14, 0.12, 0.62), Vector3(PI * 0.5, 0, 0)), 0.07, 0.02, Color("#8E98A8"), 10, 4)
	return k

static func spring() -> Node3D:
	var root := Node3D.new()
	_mesh_node(root, "spring_base")
	var coil := _node(root, "coil")
	_mesh_node(coil, "spring_coil")
	var pad := _node(root, "pad", Vector3(0, 0.34, 0))
	_mesh_node(pad, "spring_pad")
	return root

static func geyser() -> Node3D:
	var root := Node3D.new()
	_mesh_node(root, "geyser")
	var g := Fx.glow_sprite(Color(1.0, 0.95, 0.8, 0.25), 1.6); g.position = Vector3(0, 0.6, 0); root.add_child(g)
	return root

static func saw() -> Node3D:
	var root := Node3D.new()
	var disc := _node(root, "disc")
	_mesh_node(disc, "saw")
	return root

static func rock() -> Node3D:
	var root := Node3D.new()
	_mesh_node(root, "stalactite")
	return root

static func checkpoint() -> Node3D:
	var root := Node3D.new()
	_mesh_node(root, "cp_post")
	var lamp := _node(root, "lamp", Vector3(0.28, 1.2, -0.3))
	_mesh_node(lamp, "cp_lamp_off").name = "off"
	_mesh_node(lamp, "cp_lamp_on").name = "on"
	var g := Fx.glow_sprite(Color(1.0, 0.75, 0.3, 0.5), 1.8); g.name = "glow"; lamp.add_child(g)
	return root

static func gem() -> Node3D:
	var root := Node3D.new()
	var spin := _node(root, "spin", Vector3(0, 0.3, 0))
	_mesh_node(spin, "stargem")
	var g := Fx.glow_sprite(Color(0.5, 0.95, 1.0, 0.55), 1.5); g.position = Vector3(0, 0.3, 0.1); root.add_child(g)
	return root

static func portal() -> Node3D:
	var root := Node3D.new()
	var ring := _node(root, "ring", Vector3(0, 0.8, 0))
	_mesh_node(ring, "portal_ring")
	var swirl := Fx.glow_sprite(Color(0.65, 0.4, 1.0, 0.6), 1.6); swirl.name = "swirl"; swirl.position = Vector3(0, 0.8, 0); root.add_child(swirl)
	return root

static func sign() -> Node3D:
	var root := Node3D.new()
	_mesh_node(root, "sign")
	var lbl := Label3D.new()
	lbl.name = "label"
	lbl.font_size = 40
	lbl.outline_size = 10
	lbl.outline_modulate = Color(0.25, 0.15, 0.1)
	lbl.pixel_size = 0.006
	lbl.position = Vector3(0, 0.62, -0.36)
	root.add_child(lbl)
	var bubble := Label3D.new()
	bubble.name = "bubble"
	bubble.font_size = 56
	bubble.outline_size = 14
	bubble.pixel_size = 0.0065
	bubble.billboard = BaseMaterial3D.BILLBOARD_ENABLED
	bubble.modulate = Color(1, 0.95, 0.6)
	bubble.outline_modulate = Color(0.2, 0.12, 0.3)
	bubble.position = Vector3(0, 2.3, 0.4)
	bubble.visible = false
	root.add_child(bubble)
	return root

const HINTS := ["Move", "Jump!", "Crates", "Stomp!", "Twirl", "Gems", "Save", "Lantern", "Wall jump", "Spring!", "Jump up!", "Throw!", "Glide", "Pound!", "Spikes!", "Ride!", "Crumbles", "Belts", "Saws!", "Ice!", "Swim!", "Bounce!", "Lava!", "Dark", "Updraft", "Rocks!"]
const HINT_LONG := ["Hold ◀ ▶ to run", "Tap JUMP, hold it to jump higher", "Hit rune crates from below", "Jump on enemies to stomp them", "Tap JUMP again in the air to twirl", "Find the 3 hidden Star Gems", "Lanterns save your progress", "Reach the Sky Lantern!", "Jump off walls to climb", "Springs launch you high", "Jump up through clouds", "Tap ACTION to throw acorns", "Hold JUMP in the air to glide", "ACTION in the air: ground pound", "Spikes hurt, jump over them", "Ride the moving platforms", "These blocks fall, keep moving", "Belts push you along", "Time your run past the saws", "Ice is slippery!", "Tap JUMP to swim up", "Bounce pads launch you", "Never touch lava", "Your lantern lights the dark", "Ride the updrafts", "Rocks fall from above"]

static func shrine() -> Node3D:
	var root := Node3D.new()
	_mesh_node(root, "shrine_base")
	var lantern := _node(root, "lantern", Vector3(0, 1.55, 0))
	_mesh_node(lantern, "sky_lantern")
	var g := Fx.glow_sprite(Color(1.0, 0.72, 0.35, 0.6), 3.6); g.name = "glow"; lantern.add_child(g)
	return root

static func _lantern_kit(k: MeshKit, c: Color, lit: bool) -> void:
	var body := MeshKit.glow(c, 0.85) if lit else c
	k.lathe(_at(Vector3.ZERO), [Vector2(0.03, -0.17), Vector2(0.12, -0.12), Vector2(0.15, 0.0), Vector2(0.12, 0.12), Vector2(0.03, 0.17)], body, 12)
	k.cone(_at(Vector3(0, 0.15, 0)), 0.07, 0.05, 0.05, Color("#5A4030"), 10)
	k.cone(_at(Vector3(0, -0.2, 0)), 0.05, 0.07, 0.05, Color("#5A4030"), 10)
	for i in range(4):
		var a := float(i) / 4.0 * TAU
		k.box(_at(Vector3(cos(a) * 0.14, 0, sin(a) * 0.14), Vector3(0, -a, 0)), Vector3(0.012, 0.26, 0.012), Color("#5A4030"))

# ------------------------------------------------------------------ cached mesh builders
static func _build(key: String) -> MeshKit:
	var k := MeshKit.new()
	match key:
		"sprout":
			k.ellipsoid(_at(Vector3(0, -0.12, 0)), Vector3(0.18, 0.12, 0.18), Color("#8A5A30"), 10, 6, 0.0, Color("#6A4024"))
			k.cone(_at(Vector3(0, -0.04, 0)), 0.03, 0.022, 0.22, Color("#4E9A44"), 6)
			k.blade(_at(Vector3(0, 0.14, 0), Vector3(0, 0, -1.0)), 0.25, 0.16, Color("#6AC84A"), Color("#B8F08A"))
			k.blade(_at(Vector3(0, 0.14, 0), Vector3(0, 0, 1.0)), 0.22, 0.14, Color("#6AC84A"), Color("#B8F08A"))
		"spark":
			k.ellipsoid(_at(Vector3(0, -0.02, 0)), Vector3(0.17, 0.21, 0.17), MeshKit.glow(Color("#FFB42E"), 0.45), 12, 8)
			k.ellipsoid(_at(Vector3(0, 0.15, 0)), Vector3(0.2, 0.09, 0.2), Color("#8A5A30"), 12, 6)
			k.cone(_at(Vector3(0, 0.22, 0)), 0.02, 0.01, 0.1, Color("#6A4024"), 5)
		"leaf":
			k.blade(_at(Vector3(0, -0.25, 0), Vector3(0, 0, 0.2)), 0.55, 0.36, Color("#7ACF4A"), Color("#D8F57A"), 6, 0.1)
			k.box(_at(Vector3(0.02, 0.0, 0.01), Vector3(0, 0, 0.2)), Vector3(0.015, 0.5, 0.01), Color("#4E8A34"))
		"comet":
			k.gem(_at(Vector3.ZERO, Vector3(PI * 0.5, 0, 0), Vector3(1, 0.35, 1)), 0.24, 0.24, MeshKit.glow(Color("#FFE45A"), 0.7), 5, MeshKit.glow(Color.WHITE, 0.8))
			var tails := [Color("#FF5A6E"), Color("#5AD8FF"), Color("#9A6AFF")]
			for i in range(3):
				k.tube(Transform3D.IDENTITY, [Vector3(-0.1, 0, 0), Vector3(-0.3 - i * 0.05, -0.08 + i * 0.08, 0), Vector3(-0.5, -0.12 + i * 0.12, 0)], [0.04, 0.025, 0.01], MeshKit.glow(tails[i], 0.7), 5)
		"heart":
			var r := Color("#FF4A6A")
			k.sphere(Vector3(-0.09, 0.05, 0), 0.13, r, 10, 7)
			k.sphere(Vector3(0.09, 0.05, 0), 0.13, r, 10, 7)
			k.cone(_at(Vector3(0, 0.02, 0), Vector3(PI, 0, 0)), 0.2, 0.0, 0.24, r, 12, false)
			k.sphere(Vector3(-0.1, 0.11, 0.09), 0.035, MeshKit.glow(Color.WHITE, 0.7), 5, 3)
		"acorn_p":
			k.ellipsoid(_at(Vector3(0, -0.02, 0)), Vector3(0.12, 0.15, 0.12), MeshKit.glow(Color("#FFB42E"), 0.5), 10, 6)
			k.ellipsoid(_at(Vector3(0, 0.09, 0)), Vector3(0.14, 0.06, 0.14), Color("#8A5A30"), 10, 5)
		"seed_p":
			k.ellipsoid(_at(Vector3.ZERO, Vector3(0, 0, PI * 0.5)), Vector3(0.1, 0.16, 0.1), Color("#8ACF3A"), 10, 6, 0.0, Color("#4E8A24"))
		"boss_p":
			k.sphere(Vector3.ZERO, 0.24, MeshKit.glow(Color("#FF5A8A"), 0.75), 12, 8)
		"dragon_p":
			k.sphere(Vector3.ZERO, 0.14, MeshKit.glow(Color("#FFB04A"), 0.85), 10, 6)
		"spring_base":
			k.cone(_at(Vector3.ZERO), 0.3, 0.3, 0.05, Color("#5A6270"), 16)
		"spring_coil":
			for i in range(4): k.torus(_at(Vector3(0, 0.06 + i * 0.07, 0)), 0.2, 0.025, Color("#C8D0DA"), 14, 4)
		"spring_pad":
			k.cone(_at(Vector3.ZERO), 0.3, 0.27, 0.09, Color("#FF5A7A"), 16, true, Color("#FF8AA8"))
		"geyser":
			k.torus(_at(Vector3(0, 0.05, 0)), 0.28, 0.09, Color("#B89A72"), 16, 6)
			k.cone(_at(Vector3.ZERO), 0.22, 0.22, 0.04, Color("#3A2A20"), 14)
		"saw":
			k.cone(_at(Vector3(0, 0, -0.04), Vector3(PI * 0.5, 0, 0)), 0.33, 0.33, 0.08, Color("#C8D0DA"), 20)
			for i in range(10):
				var a := float(i) / 10.0 * TAU
				k.cone(_at(Vector3(cos(a) * 0.32, sin(a) * 0.32, 0), Vector3(0, 0, a - PI * 0.5)), 0.06, 0.0, 0.1, Color("#E8ECF4"), 4, false)
			k.sphere(Vector3(0, 0, 0.05), 0.07, Color("#5A6270"), 8, 5)
		"stalactite":
			k.cone(_at(Vector3(0, 0.8, 0), Vector3(PI, 0, 0)), 0.22, 0.0, 0.8, Color("#8C7A9E"), 8, false, Color("#B8A8C8"))
		"cp_post":
			k.cone(_at(Vector3(0, 0, -0.3)), 0.12, 0.1, 0.1, Color("#7A6A5A"), 10)
			k.cone(_at(Vector3(0, 0.08, -0.3)), 0.04, 0.035, 1.35, Color("#6A4A30"), 8)
			k.tube(Transform3D.IDENTITY, [Vector3(0, 1.4, -0.3), Vector3(0.15, 1.5, -0.3), Vector3(0.28, 1.45, -0.3)], [0.03, 0.028, 0.025], Color("#6A4A30"), 6)
		"cp_lamp_off":
			_lantern_kit(k, Color("#8A8A9A"), false)
		"cp_lamp_on":
			_lantern_kit(k, Color("#FFB84A"), true)
		"stargem":
			k.gem(_at(Vector3.ZERO), 0.24, 0.28, MeshKit.glow(Color("#6AF0FF"), 0.5), 6, MeshKit.glow(Color("#E8FFFF"), 0.7))
		"portal_ring":
			k.torus(_at(Vector3.ZERO, Vector3(PI * 0.5, 0, 0), Vector3(0.85, 1, 1.05)), 0.55, 0.08, MeshKit.glow(Color("#B46AFF"), 0.6), 24, 6)
			for i in range(6):
				var a := float(i) / 6.0 * TAU
				k.gem(_at(Vector3(cos(a) * 0.47, sin(a) * 0.58, 0), Vector3(PI * 0.5, 0, a)), 0.06, 0.06, MeshKit.glow(Color("#E8C8FF"), 0.8), 4)
		"sign":
			k.cone(_at(Vector3(0, 0, -0.4)), 0.04, 0.035, 0.6, Color("#6A4A30"), 6)
			k.rbox(_at(Vector3(0, 0.62, -0.4)), Vector3(0.62, 0.36, 0.06), 0.03, Color("#C8964E"), Color("#A0723A"))
		"shrine_base":
			var st := Color("#D8CDB8")
			k.rbox(_at(Vector3(0, 0.12, -0.2)), Vector3(1.8, 0.24, 1.4), 0.06, st, st.darkened(0.2))
			k.rbox(_at(Vector3(0, 0.3, -0.2)), Vector3(1.4, 0.14, 1.1), 0.05, st.lightened(0.05))
			for x in [-0.6, 0.6]:
				k.cone(_at(Vector3(x, 0.36, -0.55)), 0.1, 0.09, 1.7, st, 10)
				k.rbox(_at(Vector3(x, 2.1, -0.55)), Vector3(0.28, 0.12, 0.28), 0.03, st.darkened(0.05))
			k.rbox(_at(Vector3(0, 2.25, -0.55)), Vector3(1.75, 0.16, 0.42), 0.05, Color("#C84A3A"), Color("#8A2A20"))
			k.rbox(_at(Vector3(0, 2.38, -0.55)), Vector3(2.0, 0.08, 0.5), 0.03, Color("#C84A3A"))
			for x in [-0.45, 0.0, 0.45]:
				k.sphere(Vector3(x, 1.95, -0.32), 0.05, MeshKit.glow(Color("#FFD86A"), 0.8), 6, 4)
		"sky_lantern":
			var cols := [MeshKit.glow(Color("#FF8A2A"), 0.7), MeshKit.glow(Color("#FFB04A"), 0.8), MeshKit.glow(Color("#FFD27A"), 0.9), MeshKit.glow(Color("#FFB04A"), 0.8), MeshKit.glow(Color("#FF8A2A"), 0.7)]
			k.lathe(_at(Vector3.ZERO), [Vector2(0.18, -0.38), Vector2(0.3, -0.25), Vector2(0.34, 0.0), Vector2(0.3, 0.28), Vector2(0.16, 0.42)], cols[2], 16, cols)
			for i in range(6):
				var a := float(i) / 6.0 * TAU
				k.tube(Transform3D.IDENTITY, [Vector3(cos(a) * 0.18, -0.38, sin(a) * 0.18), Vector3(cos(a) * 0.34, 0.0, sin(a) * 0.34), Vector3(cos(a) * 0.16, 0.42, sin(a) * 0.16)], [0.012, 0.012, 0.012], Color("#C84A2A"), 4)
			k.torus(_at(Vector3(0, -0.38, 0)), 0.18, 0.02, Color("#8A4A2A"), 14, 4)
			k.sphere(Vector3(0, -0.3, 0), 0.07, MeshKit.glow(Color("#FFF2B0"), 0.95), 8, 5)
	return k
