class_name Ambient
extends Node3D
## Ambient life (A6): butterflies by day, fireflies at night, embers over lava, dust motes in caves and deserts,
## bird flocks on the far plane. Every layer is one MultiMesh animated in the vertex shader (one draw call each).
## Snow, rain and falling leaves already come from the Kotlin particle sim, so they are not repeated here.

static var wing_mat: ShaderMaterial
static var glow_mat: ShaderMaterial
static var _butterfly: ArrayMesh
static var _bird: ArrayMesh
var _rng := RandomNumberGenerator.new()

const BUTTERFLY := [Color("#FFB23A"), Color("#FF6A8A"), Color("#6AC8FF"), Color("#FFE45A"), Color("#B48AFF"), Color("#FFFFFF")]

func build(w: World) -> void:
	if wing_mat == null:
		wing_mat = ShaderMaterial.new(); wing_mat.shader = load("res://shaders/ambient_wing.gdshader")
		glow_mat = ShaderMaterial.new(); glow_mat.shader = load("res://shaders/ambient_glow.gdshader")
		_butterfly = _make_butterfly(); _bird = _make_bird()
	for m in [wing_mat]: Mats.register_lit(m)
	_rng.seed = int(w.d["num"]) * 977 + 3
	var realm := w.realm
	var night: bool = w.d["night"]
	var dense := 1.0 if w.quality == 0 else 0.6
	var ww := float(w.w)
	# butterflies: sunny, green realms
	if not night and realm in [0, 1, 5, 6, 8]:
		var xs := []
		var x := 6.0
		while x < ww:
			var gy := _ground(w, x)
			if gy > 0.0:
				var c: Color = BUTTERFLY[_rng.randi() % BUTTERFLY.size()]
				if realm == 6: c = [Color("#FF7AC0"), Color("#7AE0FF"), Color("#FFF07A")][_rng.randi() % 3]
				xs.append([Vector3(x, gy + _rng.randf_range(1.0, 3.2), _rng.randf_range(-3.2, 0.2)), c, Vector4(0, _rng.randf(), _rng.randf_range(0.6, 1.0), _rng.randf_range(1.2, 2.6)), 1.0])
			x += _rng.randf_range(7.0, 13.0) / dense
		_layer(w, _butterfly, wing_mat, xs)
	# fireflies: night levels, the moonlit grove, forest dusk and caves
	if night or realm in [2, 8]:
		var xs := []
		var x := 3.0
		var tint := Color("#D8FF7A") if realm != 8 and realm != 2 else Color("#8AF4FF")
		while x < ww:
			var gy := _ground(w, x)
			if gy > 0.0:
				xs.append([Vector3(x, gy + _rng.randf_range(0.6, 3.6), _rng.randf_range(-4.5, 0.5)), tint, Vector4(0, _rng.randf(), _rng.randf_range(0.5, 0.9), _rng.randf_range(0.8, 1.8)), 0.22])
			x += _rng.randf_range(2.0, 4.5) / dense
		_layer(w, _quad(), glow_mat, xs)
	# embers rising from the lava realm
	if realm == 7:
		var xs := []
		var x := 2.0
		while x < ww:
			xs.append([Vector3(x, _rng.randf_range(0.0, 3.0), _rng.randf_range(-5.0, 0.8)), Color("#FF8A3A"), Vector4(1, _rng.randf(), _rng.randf_range(0.6, 1.1), _rng.randf_range(7.0, 12.0)), 0.13])
			x += _rng.randf_range(1.2, 2.6) / dense
		_layer(w, _quad(), glow_mat, xs)
	# floating dust motes catching the light
	if realm in [1, 2, 3, 9]:
		var xs := []
		var x := 2.0
		var c := {1: Color(1.0, 0.95, 0.7, 0.55), 2: Color(0.6, 0.9, 1.0, 0.6), 3: Color(1.0, 0.85, 0.6, 0.45), 9: Color(1.0, 0.85, 0.45, 0.5)}[realm] as Color
		while x < ww:
			var gy := maxf(_ground(w, x), 1.0)
			xs.append([Vector3(x, gy + _rng.randf_range(0.5, 6.0), _rng.randf_range(-3.0, 0.8)), c, Vector4(2, _rng.randf(), _rng.randf_range(0.4, 0.8), _rng.randf_range(0.6, 1.4)), 0.1])
			x += _rng.randf_range(1.5, 3.0) / dense
		_layer(w, _quad(), glow_mat, xs)
	# bird flocks crossing the sky behind the hills
	if not night and realm in [0, 1, 3, 5]:
		var xs := []
		var x := 20.0
		var bc := Color("#3A3A4A") if realm != 3 else Color("#5A4030")
		while x < ww:
			var by := float(w.h) * 0.5 + _rng.randf_range(6.0, 12.0)
			for i in range(3 + _rng.randi() % 3):
				xs.append([Vector3(x + i * 1.1, by + absf(i - 2.0) * 0.6, -60.0 - _rng.randf() * 10.0), bc, Vector4(1, _rng.randf() * 0.05 + float(i) * 0.01, 0.9, 260.0), 1.0])
			x += _rng.randf_range(60.0, 110.0)
		_layer(w, _bird, wing_mat, xs)

func _ground(w: World, x: float) -> float:
	var t := w.deep_top(int(x))
	return float(t) if t > 0 else -1.0

func _layer(w: World, mesh: Mesh, mat: Material, xs: Array) -> void:
	if xs.is_empty(): return
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_colors = true
	mm.use_custom_data = true
	mm.mesh = mesh
	mm.instance_count = xs.size()
	for i in range(xs.size()):
		var e: Array = xs[i]
		mm.set_instance_transform(i, Transform3D(Basis().scaled(Vector3.ONE * float(e[3])), e[0]))
		mm.set_instance_color(i, e[1])
		var cu: Vector4 = e[2]
		mm.set_instance_custom_data(i, Color(cu.x, cu.y, cu.z, cu.w))
	var mi := MultiMeshInstance3D.new()
	mi.multimesh = mm
	mi.material_override = mat
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	mi.custom_aabb = AABB(Vector3(-20, -20, -90), Vector3(float(w.w) + 300.0, float(w.h) + 60.0, 110))
	add_child(mi)

static func _quad() -> Mesh:
	var q := QuadMesh.new(); q.size = Vector2(1, 1)
	return q

static func _make_butterfly() -> ArrayMesh:
	var k := MeshKit.new()
	for s in [-1.0, 1.0]:
		k.ellipsoid(MeshKit.at(Vector3(s * 0.085, 0.035, 0), Vector3(0, 0, s * 0.35)), Vector3(0.08, 0.06, 0.006), Color.WHITE, 8, 5, 0.0, Color(0.85, 0.85, 0.85))
		k.ellipsoid(MeshKit.at(Vector3(s * 0.055, -0.045, 0), Vector3(0, 0, -s * 0.4)), Vector3(0.05, 0.042, 0.006), Color(0.92, 0.92, 0.92), 7, 4)
	k.capsule(MeshKit.at(Vector3(0, -0.04, 0.008)), 0.012, 0.1, Color(0.2, 0.18, 0.2), 5)
	return k.commit()

static func _make_bird() -> ArrayMesh:
	var k := MeshKit.new()
	for s in [-1.0, 1.0]:
		k.ellipsoid(MeshKit.at(Vector3(s * 0.32, 0.05, 0), Vector3(0, 0, s * 0.35)), Vector3(0.34, 0.05, 0.08), Color.WHITE, 6, 3)
	k.ellipsoid(MeshKit.at(Vector3.ZERO), Vector3(0.14, 0.08, 0.08), Color.WHITE, 6, 3)
	return k.commit()
