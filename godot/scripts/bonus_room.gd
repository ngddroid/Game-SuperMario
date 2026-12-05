class_name BonusRoom
extends Node3D
## The secret coin room behind the purple portal, dressed as a treasure vault: a stone back wall in the
## portal's violet, gold trims, hanging lanterns, coin piles, and one centrepiece per layout so every room
## reads differently (LevelGenerator.buildBonusRoom designs 0..9). Two merged meshes, two draw calls.

const WALL_Z := -2.6
const FLOOR := 3.0
const TOP := 13.0
var _rng := RandomNumberGenerator.new()

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

## Per-design accent colour (wall tint + centrepiece) so each vault has its own mood.
const ACCENT := [Color("#F6C431"), Color("#FFB23A"), Color("#8CD8FF"), Color("#5AE0C8"), Color("#FF7AA8"),
	Color("#FFE45A"), Color("#7CF5FF"), Color("#8CE85A"), Color("#FF9A3A"), Color("#C8A8FF")]

func build(w: World) -> void:
	var b: PackedFloat32Array = w.d.get("bonus", PackedFloat32Array())
	if b.size() < 2 or b[0] < 0.0: return
	var x0 := b[0]; var x1 := b[1]
	var design := int(b[3]) if b.size() > 3 else 0
	_rng.seed = int(w.d["num"]) * 31 + 5
	var acc: Color = ACCENT[design % ACCENT.size()]
	var stone := Color("#4A3A78").lerp(acc, 0.12)
	var k := MeshKit.new()      # opaque stone, wood and gold
	var g := MeshKit.new()      # glowing bits (lantern cores, gems, crystal) on the same toon material via vertex glow
	# back wall: big rounded blocks in staggered courses, a little depth and colour jitter
	var y := FLOOR - 0.6
	var row := 0
	while y < TOP + 1.0:
		var bx := x0 - 0.5 + (0.9 if row % 2 == 1 else 0.0)
		while bx < x1 + 0.5:
			var bw := _rng.randf_range(1.5, 2.1)
			var c := stone.lerp(Color.BLACK, _rng.randf_range(0.0, 0.18)).lerp(Color.WHITE, _rng.randf_range(0.0, 0.06))
			k.rbox(_at(Vector3(bx + bw * 0.5, y + 0.55, WALL_Z + _rng.randf_range(-0.06, 0.06))), Vector3(bw - 0.08, 1.02, 0.5), 0.12, c.lightened(0.05), c.darkened(0.15))
			bx += bw
		y += 1.1; row += 1
	# gold trim bands and two columns that frame the room
	for ty in [FLOOR + 0.15, TOP - 0.45]:
		k.rbox(_at(Vector3((x0 + x1) * 0.5, ty, WALL_Z + 0.32)), Vector3(x1 - x0, 0.22, 0.16), 0.06, Color("#F6C431"), Color("#B8862A"))
	for cx in [x0 + 1.6, x1 - 1.6]:
		k.cone(_at(Vector3(cx, FLOOR, WALL_Z + 0.4)), 0.42, 0.42, TOP - FLOOR, Color("#6A5AA0").lerp(acc, 0.1), 14, false, Color("#8A7AC0"))
		k.rbox(_at(Vector3(cx, FLOOR + 0.2, WALL_Z + 0.4)), Vector3(1.2, 0.4, 1.0), 0.08, Color("#F6C431"))
		k.rbox(_at(Vector3(cx, TOP - 0.6, WALL_Z + 0.4)), Vector3(1.2, 0.4, 1.0), 0.08, Color("#F6C431"))
	# hanging lanterns along the top
	var lx := x0 + 4.0
	while lx < x1 - 3.0:
		var top := Vector3(lx, TOP - 0.45, WALL_Z + 1.2)
		k.cone(_at(top + Vector3(0, -0.9, 0)), 0.012, 0.012, 0.9, Color("#3A2A2A"), 4)
		k.cone(_at(top + Vector3(0, -1.32, 0)), 0.2, 0.16, 0.12, Color("#B8862A"), 10)
		k.cone(_at(top + Vector3(0, -1.0, 0)), 0.16, 0.0, 0.16, Color("#B8862A"), 10, false)
		g.sphere(top + Vector3(0, -1.12, 0), 0.15, MeshKit.glow(Color("#FFE27A"), 1.0), 10, 6)
		lx += 5.0
	# coin piles at the foot of the wall
	var px := x0 + 3.0
	while px < x1 - 2.0:
		if _rng.randf() < 0.7:
			var n := _rng.randi_range(3, 7)
			for i in range(n):
				var o := Vector3(_rng.randf_range(-0.5, 0.5), 0.0, _rng.randf_range(-0.3, 0.3))
				k.cone(_at(Vector3(px, FLOOR + 0.04 * i, WALL_Z + 0.9) + o), 0.16, 0.16, 0.05, Color("#F6C431"), 10, true, Color("#FFE27A"))
			k.ellipsoid(_at(Vector3(px, FLOOR, WALL_Z + 0.75)), Vector3(0.55, 0.32, 0.4), Color("#E8B43A"), 10, 6, 0.5, Color("#B8862A"))
		px += _rng.randf_range(2.5, 4.0)
	_centrepiece(k, g, design, (x0 + x1) * 0.5, acc)
	_commit(k)
	_commit(g)

## One landmark per layout, on the back wall.
func _centrepiece(k: MeshKit, g: MeshKit, design: int, cx: float, acc: Color) -> void:
	var z := WALL_Z + 0.35
	var gold := Color("#F6C431")
	match design:
		0: # vault door
			k.cone(_at(Vector3(cx, 8.0, z), Vector3(PI * 0.5, 0, 0)), 2.3, 2.3, 0.2, Color("#8A8AA8"), 28, true, Color("#B8B8D0"))
			k.torus(_at(Vector3(cx, 8.0, z + 0.2), Vector3(PI * 0.5, 0, 0)), 2.1, 0.14, gold, 32, 6)
			k.torus(_at(Vector3(cx, 8.0, z + 0.25), Vector3(PI * 0.5, 0, 0)), 0.7, 0.1, gold, 20, 5)
			for i in range(6): k.box(_at(Vector3(cx, 8.0, z + 0.25), Vector3(0, 0, float(i) / 6.0 * PI)), Vector3(1.7, 0.1, 0.1), gold)
		1: # golden pyramid relief
			k.cone(_at(Vector3(cx, 4.0, z - 0.3), Vector3(0, PI * 0.25, 0)), 5.0, 0.0, 7.5, gold.darkened(0.15), 4, false, gold.lightened(0.2), Vector2(1.0, 0.1))
			g.gem(_at(Vector3(cx, 11.6, z + 0.3)), 0.4, 0.6, MeshKit.glow(Color("#FFE27A"), 0.8), 6)
		2: # clouds and a rainbow
			for i in range(6):
				var c: Color = [Color("#FF5A6E"), Color("#FFB42E"), Color("#FFE45A"), Color("#5BD14A"), Color("#3DB6F0"), Color("#9A6AFF")][i]
				k.torus(_at(Vector3(cx, 4.5, z), Vector3(-PI * 0.5, 0, 0)), 6.0 - i * 0.32, 0.16, c, 40, 5, PI)
			for sx in [-6.0, 6.0]:
				for j in range(4): k.ellipsoid(_at(Vector3(cx + sx + j * 0.7 - 1.0, 4.6 + sin(j * 1.7) * 0.3, z + 0.3)), Vector3(0.9, 0.7, 0.5), Color("#F4F8FF"), 10, 6)
		3: # fountain
			for i in range(3):
				var r := 2.4 - i * 0.75
				k.cone(_at(Vector3(cx, 4.0 + i * 2.0, z)), r, r * 1.1, 0.35, Color("#B8C0D8"), 20, true, Color("#D8E0F0"))
				k.cone(_at(Vector3(cx, 4.35 + i * 2.0, z)), 0.18, 0.18, 1.65, Color("#9AA4C0"), 10)
				g.ellipsoid(_at(Vector3(cx, 4.42 + i * 2.0, z)), Vector3(r * 0.95, 0.05, r * 0.95 * 0.6), MeshKit.glow(acc, 0.6), 16, 3)
		4: # heart
			for s in [-1.0, 1.0]: k.sphere(Vector3(cx + s * 0.95, 9.0, z), 1.25, Color("#FF6A9A"), 16, 10)
			k.cone(_at(Vector3(cx, 9.1, z), Vector3(PI, PI * 0.25, 0)), 2.05, 0.0, 2.9, Color("#FF6A9A"), 4, false, null, Vector2(1.0, 0.25))
			g.sphere(Vector3(cx - 1.2, 9.6, z + 0.9), 0.25, MeshKit.glow(Color.WHITE, 0.9), 8, 5)
		5: # star relief
			for i in range(5):
				# silver-blue so the gold coin star in front of it stays readable
				k.cone(_at(Vector3(cx, 8.4, z), Vector3(0, 0, float(i) / 5.0 * TAU)), 0.9, 0.0, 2.6, Color("#7A8AE8"), 4, false, Color("#B8C4FF"), Vector2(1.0, 0.35))
			k.sphere(Vector3(cx, 8.4, z), 0.95, Color("#8A9AF0"), 14, 8)
		6: # giant crystal
			g.gem(_at(Vector3(cx, 5.0, z), Vector3.ZERO, Vector3(1, 1.6, 0.6)), 1.6, 3.6, MeshKit.glow(acc, 0.55), 6)
			for s in [-1.0, 1.0]: g.gem(_at(Vector3(cx + s * 2.0, 4.0, z), Vector3(0, 0, -s * 0.35), Vector3(1, 1.3, 0.6)), 0.7, 1.8, MeshKit.glow(acc.lerp(Color.WHITE, 0.3), 0.45), 6)
		7: # sunrise over painted hills
			k.cone(_at(Vector3(cx, 8.2, z - 0.1), Vector3(PI * 0.5, 0, 0)), 2.0, 2.0, 0.15, Color("#FFC24A"), 28)
			for i in range(12): k.box(_at(Vector3(cx, 8.2, z - 0.05), Vector3(0, 0, float(i) / 12.0 * PI)), Vector3(6.0, 0.14, 0.05), Color("#FFE27A"))
			for i in range(3): k.ellipsoid(_at(Vector3(cx - 5.0 + i * 5.0, 4.0, z + 0.2)), Vector3(4.0, 2.2 - (i % 2) * 0.6, 0.4), Color("#5BB84A").darkened(i * 0.08), 18, 8, 0.5)
		8: # treasure chest
			k.rbox(_at(Vector3(cx, 4.6, z + 0.3)), Vector3(3.6, 2.2, 1.6), 0.2, Color("#8A5A30"), Color("#5A3A20"))
			k.cone(_at(Vector3(cx - 1.8, 5.7, z + 0.3), Vector3(0, 0, -PI * 0.5)), 0.8, 0.8, 3.6, Color("#9A6A3A"), 16, true, null, Vector2(1.0, 0.8))
			for sx in [-1.2, 0.0, 1.2]: k.box(_at(Vector3(cx + sx, 5.0, z + 1.12)), Vector3(0.2, 2.6, 0.06), gold)
			k.rbox(_at(Vector3(cx, 5.4, z + 1.15)), Vector3(0.5, 0.6, 0.1), 0.05, gold)
			for i in range(14): k.cone(_at(Vector3(cx + _rng.randf_range(-1.6, 1.6), 6.4 + _rng.randf() * 0.5, z + _rng.randf_range(-0.3, 0.6)), Vector3(_rng.randf() - 0.5, 0, _rng.randf() - 0.5)), 0.18, 0.18, 0.05, gold, 10)
		_: # temple columns with a pediment
			for sx in [-3.0, -1.0, 1.0, 3.0]:
				k.cone(_at(Vector3(cx + sx, FLOOR, z)), 0.42, 0.36, 7.0, Color("#E8E0F0"), 14, false, Color("#FFFFFF"))
				k.rbox(_at(Vector3(cx + sx, FLOOR + 7.1, z)), Vector3(1.1, 0.3, 1.0), 0.05, Color("#F0E8F8"))
			k.cone(_at(Vector3(cx, FLOOR + 7.3, z), Vector3.ZERO, Vector3(1.0, 1.0, 0.25)), 4.6, 0.0, 1.6, Color("#F0E8F8"), 3, true)
			g.gem(_at(Vector3(cx, FLOOR + 8.0, z + 0.4)), 0.35, 0.5, MeshKit.glow(acc, 0.8), 6)

func _commit(k: MeshKit) -> void:
	if k.count() == 0: return
	var mi := MeshInstance3D.new()
	mi.mesh = k.commit()
	mi.material_override = Mats.toon_static
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(mi)
