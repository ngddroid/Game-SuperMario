class_name Mats
## Shared materials (one resource per look, so every mesh batches state and realm lighting is set once).

static var toon: ShaderMaterial
static var toon_static: ShaderMaterial
static var toon_alpha: ShaderMaterial
static var terrain: ShaderMaterial
static var sky: ShaderMaterial
static var particle: ShaderMaterial
static var particle_add: ShaderMaterial
static var water: ShaderMaterial
static var lava: ShaderMaterial
static var glow: ShaderMaterial
static var foliage: ShaderMaterial
static var coin: ShaderMaterial
static var _ready := false
static var noise_tex: ImageTexture

## 128x128 tileable value noise (R: soft blobs, G: fine grain, B: pebble cells). One texture fetch on the GPU is far
## cheaper than evaluating hash noise per pixel on a single-core Mali.
static func _make_noise() -> ImageTexture:
	const N := 128
	var img := Image.create(N, N, false, Image.FORMAT_RGB8)
	var rng := RandomNumberGenerator.new(); rng.seed = 1337
	var g8 := PackedFloat32Array(); g8.resize(8 * 8)
	for i in range(64): g8[i] = rng.randf()
	var g32 := PackedFloat32Array(); g32.resize(32 * 32)
	for i in range(1024): g32[i] = rng.randf()
	var cells := []
	for i in range(28): cells.append(Vector2(rng.randf() * N, rng.randf() * N))
	for y in range(N):
		for x in range(N):
			var a := _vn(g8, 8, x / 16.0, y / 16.0)
			var b := _vn(g32, 32, x / 4.0, y / 4.0)
			var md := 99.0
			for c in cells:
				var dx := absf(x - c.x); dx = minf(dx, N - dx)
				var dy := absf(y - c.y); dy = minf(dy, N - dy)
				md = minf(md, sqrt(dx * dx + dy * dy))
			img.set_pixel(x, y, Color(a, b, clampf(1.0 - md / 7.0, 0.0, 1.0)))
	img.generate_mipmaps()
	return ImageTexture.create_from_image(img)

static func _vn(g: PackedFloat32Array, n: int, x: float, y: float) -> float:
	var ix := int(floor(x)); var iy := int(floor(y))
	var fx := x - ix; var fy := y - iy
	fx = fx * fx * (3.0 - 2.0 * fx); fy = fy * fy * (3.0 - 2.0 * fy)
	var x0 := posmod(ix, n); var x1 := posmod(ix + 1, n); var y0 := posmod(iy, n); var y1 := posmod(iy + 1, n)
	return lerpf(lerpf(g[x0 + y0 * n], g[x1 + y0 * n], fx), lerpf(g[x0 + y1 * n], g[x1 + y1 * n], fx), fy)

static func init() -> void:
	if _ready: return
	_ready = true
	toon = _m("res://shaders/toon.gdshader")
	toon_static = _m("res://shaders/toon_static.gdshader")
	toon_alpha = _m("res://shaders/toon_alpha.gdshader")
	toon_alpha.render_priority = 1
	terrain = _m("res://shaders/terrain.gdshader")
	sky = _m("res://shaders/sky.gdshader")
	sky.render_priority = -100
	particle = _m("res://shaders/particle.gdshader")
	particle.render_priority = 4
	particle_add = _m("res://shaders/particle_add.gdshader")
	particle_add.render_priority = 5
	water = _m("res://shaders/water.gdshader")
	water.render_priority = 2
	lava = _m("res://shaders/lava.gdshader")
	glow = _m("res://shaders/glow.gdshader")
	glow.render_priority = 6
	foliage = _m("res://shaders/foliage.gdshader")
	coin = _m("res://shaders/coin.gdshader")
	noise_tex = _make_noise()
	terrain.set_shader_parameter("noise_tex", noise_tex)
	water.set_shader_parameter("noise_tex", noise_tex)
	lava.set_shader_parameter("noise_tex", noise_tex)

static func _m(path: String) -> ShaderMaterial:
	var m := ShaderMaterial.new()
	m.shader = load(path)
	return m

static var extra_lit: Array = []

static func lit_mats() -> Array:
	return [toon, toon_static, toon_alpha, terrain, foliage, coin, lava, water] + extra_lit

static func clear_extra() -> void:
	extra_lit.clear()

static func make_lit(base: ShaderMaterial) -> ShaderMaterial:
	init()
	var m := base.duplicate() as ShaderMaterial
	if not extra_lit.has(m): extra_lit.append(m)
	return m

## Late-created lit materials (ambient life) join realm lighting and the darkness pool, starting from the current state.
static func register_lit(m: ShaderMaterial) -> void:
	if not extra_lit.has(m): extra_lit.append(m)
	for p in ["key_col", "fill_col", "rim_col", "rim_amt", "fog_col", "haze_warm", "sun_dir", "fog_near", "fog_far", "fog_max", "dark_center", "dark_radius"]:
		var v = toon.get_shader_parameter(p)
		if v != null: m.set_shader_parameter(p, v)

## Realm + remix-variant lighting from the level palette (see docs/GODOT_3D_MASTER_SCRIPT.md §3).
static func set_realm(d: Dictionary) -> void:
	init()
	var pal: Dictionary = d["pal"]
	var realm: int = d["realm"]
	var night: bool = d["night"]
	var tint: Color = pal["tint"]
	var key := Color(1.0, 0.96, 0.88)
	var fill: Color = (pal["sky_top"] as Color).lerp(Color.WHITE, 0.3) * 0.62 + Color(0.08, 0.08, 0.1)
	var rim: Color = (pal["sun"] as Color).lerp(Color.WHITE, 0.3)
	var rim_amt := 0.32
	match realm:
		2: # caves
			key = Color(0.78, 0.74, 1.0); fill = Color(0.32, 0.27, 0.52); rim = Color(0.55, 0.95, 1.0); rim_amt = 0.5
		7: # volcano
			key = Color(1.0, 0.78, 0.58); fill = Color(0.46, 0.24, 0.26); rim = Color(1.0, 0.55, 0.22); rim_amt = 0.55
		8: # grove
			key = Color(0.66, 0.74, 0.98); fill = Color(0.24, 0.27, 0.48); rim = Color(0.7, 0.85, 1.0); rim_amt = 0.5
	if night and realm != 2 and realm != 8:
		key = key * Color(0.68, 0.74, 0.96); fill = fill * Color(0.5, 0.55, 0.8); rim = Color(0.65, 0.8, 1.0); rim_amt = 0.48
	key = key * tint; fill = fill * tint
	var fog: Color = (pal["haze"] as Color).lerp(pal["sky_bottom"], 0.4)
	var sun_dir := Vector3(-0.45, 0.78, 0.45).normalized()
	for m in lit_mats():
		var sm := m as ShaderMaterial
		sm.set_shader_parameter("key_col", key)
		sm.set_shader_parameter("fill_col", fill)
		sm.set_shader_parameter("rim_col", rim)
		sm.set_shader_parameter("rim_amt", rim_amt)
		sm.set_shader_parameter("fog_col", fog)
		sm.set_shader_parameter("haze_warm", fog.lerp(pal["sun"], 0.4 if not night else 0.15))
		sm.set_shader_parameter("sun_dir", sun_dir)
		sm.set_shader_parameter("dark_radius", 0.0)
	particle.set_shader_parameter("fog_col", fog)
	particle_add.set_shader_parameter("fog_col", fog)
	sky.set_shader_parameter("top_col", pal["sky_top"])
	sky.set_shader_parameter("bottom_col", pal["sky_bottom"])
	sky.set_shader_parameter("sun_col", pal["sun"])
	sky.set_shader_parameter("night", 1.0 if night else 0.0)
	sky.set_shader_parameter("stars", 1.0 if d["stars"] else 0.0)
	sky.set_shader_parameter("aurora", 1.0 if realm == 8 or realm == 4 and night else 0.0)
	# terrain detail per realm
	var strata := Color(0.35, 0.22, 0.15); var speck := Color(0.86, 0.78, 0.66); var glow_amt := 0.0; var glow_col := Color(1.0, 0.45, 0.1); var seams := 0.0
	match realm:
		2: strata = Color(0.25, 0.2, 0.45); speck = Color(0.55, 0.95, 1.0); glow_amt = 0.32; glow_col = Color(0.45, 0.95, 1.0)
		3: strata = Color(0.7, 0.42, 0.22); speck = Color(1.0, 0.9, 0.7)
		4: strata = Color(0.3, 0.42, 0.62); speck = Color(0.92, 0.97, 1.0)
		6: strata = Color(1.0, 0.95, 0.9); speck = Color(0.95, 0.4, 0.6)
		7: strata = Color(0.18, 0.1, 0.1); speck = Color(0.5, 0.4, 0.4); glow_amt = 0.62
		8: strata = Color(0.16, 0.18, 0.34); speck = Color(0.7, 0.95, 1.0); glow_amt = 0.14; glow_col = Color(0.6, 0.95, 1.0)
		9: strata = Color(0.4, 0.32, 0.24); speck = Color(1.0, 0.85, 0.4); seams = 1.0
	terrain.set_shader_parameter("strata_col", strata)
	terrain.set_shader_parameter("speck_col", speck)
	terrain.set_shader_parameter("glow_amt", glow_amt)
	terrain.set_shader_parameter("glow_col", glow_col)
	terrain.set_shader_parameter("tile_seams", seams)
	water.set_shader_parameter("water_col", pal["water"])

static func set_dark(center: Vector3, radius: float) -> void:
	for m in lit_mats():
		(m as ShaderMaterial).set_shader_parameter("dark_center", center)
		(m as ShaderMaterial).set_shader_parameter("dark_radius", radius)
