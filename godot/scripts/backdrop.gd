class_name Backdrop
extends Node3D
## Depth layers behind the playfield: valley floor, rolling hill bands, far mountains with realm landmarks, clouds.
## Real perspective gives the parallax; fog in the shaders gives the atmospheric depth.

const CH := 64.0
var clouds: Node3D
var realm := 0
var pal: Dictionary
var _rng := RandomNumberGenerator.new()

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

func _noise(x: float, seed: float) -> float:
	return sin(x * 0.071 + seed) * 0.5 + sin(x * 0.163 + seed * 2.1) * 0.3 + sin(x * 0.41 + seed * 3.7) * 0.2

func build(w: World) -> void:
	realm = w.realm
	pal = w.d["pal"]
	_rng.seed = int(w.d["num"]) * 131 + 7
	var ww := float(w.w)
	var base := 999.0
	for x in range(w.w):
		var t := w.deep_top(x)
		if t > 0: base = minf(base, float(t))
	if base > 900.0: base = 2.0
	var near: Color = pal["near"]; var mid: Color = pal["mid"]; var far: Color = pal["far"]
	var x0 := -60.0; var x1 := ww + 60.0
	# valley floor (or sea) far below the play path, so pits read as deep ravines
	var floor_y := base - 6.5
	var kf := MeshKit.new()
	var fc := near.darkened(0.38)   # deep and dark so pits read as chasms, not a green floor
	if realm == 5: fc = Color(pal["water"]).darkened(0.1)
	kf.box(_at(Vector3((x0 + x1) * 0.5, floor_y - 0.5, -140.0)), Vector3(x1 - x0 + 300.0, 1.0, 270.0), fc, fc.lightened(0.06))
	_commit(kf, Mats.toon_static)
	# hill bands
	var bands := [[-16.0, 2.2, 3.0, near, 1.0], [-30.0, 4.5, 5.0, near.lerp(mid, 0.5), 2.0], [-52.0, 7.5, 8.0, mid, 3.0]]
	for b in bands:
		var z: float = b[0]; var hb: float = b[1]; var amp: float = b[2]; var col: Color = b[3]; var sd: float = b[4]
		var cx := x0 - 40.0
		while cx < x1 + 40.0:
			var k := MeshKit.new()
			_hill_strip(k, cx, minf(cx + CH, x1 + 40.0), z, floor_y, base + hb, amp, col, sd)
			_commit(k, Mats.toon_static)
			cx += CH
	# far ridge + landmarks
	var kr := MeshKit.new()
	var span := x1 - x0 + 400.0
	var steps := int(span / 6.0)
	for i in range(steps):
		var x := x0 - 200.0 + i * 6.0
		var hgt := 16.0 + _noise(x, 11.0) * 9.0 + (sin(x * 0.02) * 6.0)
		if realm == 3 or realm == 5 or realm == 6: hgt *= 0.6
		var col := far
		if realm == 4: col = far.lightened(0.1)
		kr.cone(_at(Vector3(x, floor_y, -150.0 - _rng.randf() * 30.0)), 10.0 + _rng.randf() * 6.0, 0.6 if realm != 3 else 6.0, hgt, col, 7, false, col.lerp(Color.WHITE, 0.25 if realm == 4 or realm == 0 else 0.08))
		if realm == 4 and hgt > 18.0: kr.cone(_at(Vector3(x, floor_y + hgt * 0.72, -150.0)), 3.2, 0.3, hgt * 0.3, Color(1, 1, 1), 7, false)
	_commit(kr, Mats.toon_static)
	if realm != 2 and realm != 3 and realm != 7 and realm != 9:
		var kt := MeshKit.new()
		_tree_line(kt, x0 - 40.0, x1 + 40.0, floor_y, base)
		_commit(kt, Mats.toon_static)
	_landmarks(x0, x1, floor_y, base)
	# clouds
	clouds = Node3D.new(); add_child(clouds)
	if realm != 2:
		var kc := MeshKit.new()
		var cc := Color(1, 1, 1) if not w.d["night"] else Color(0.55, 0.6, 0.85)
		var x := x0 - 100.0
		while x < x1 + 200.0:
			var z := -70.0 - _rng.randf() * 40.0
			var y := base + 14.0 + _rng.randf() * 12.0
			for j in range(4 + _rng.randi() % 3):
				kc.ellipsoid(_at(Vector3(x + j * 2.4 - 4.0, y + sin(j * 1.7) * 0.8, z)), Vector3(3.0 - absf(j - 2.5) * 0.4, 1.8, 2.2), cc, 10, 6, 0.0, cc.darkened(0.12))
			x += 22.0 + _rng.randf() * 18.0
		var mi := MeshInstance3D.new(); mi.mesh = kc.commit(); mi.material_override = Mats.toon_static; clouds.add_child(mi)
	# caves: a rocky ceiling with stalactites over the top of the level
	if realm == 2:
		var kk := MeshKit.new()
		var top := float(w.h) + 1.0
		var cx := x0
		while cx < x1:
			kk.box(_at(Vector3(cx + 3.0, top + 3.0, -6.0)), Vector3(6.2, 6.0, 26.0), Color("#2A2250"), Color("#3A3070"))
			for j in range(3):
				kk.cone(_at(Vector3(cx + 1.0 + j * 2.0, top, -2.0 - j * 3.0), Vector3(PI, 0, 0)), 0.6, 0.0, 1.6 + _rng.randf() * 1.8, Color("#4A3E86"), 6, false, Color("#7A6AC8"))
			cx += 6.0
		_commit(kk, Mats.toon_static)

func _hill_strip(k: MeshKit, xa: float, xb: float, z: float, floor_y: float, hb: float, amp: float, col: Color, sd: float) -> void:
	var base := k.v.size()
	var step := 2.0
	var n := int((xb - xa) / step) + 1
	var crest := col.lerp(Color.WHITE, 0.18)
	for i in range(n):
		var x := xa + i * step
		var y := hb + _noise(x, sd * 5.0) * amp
		if realm == 3: y = hb + absf(_noise(x * 0.6, sd)) * amp * 0.7
		var nrm := Vector3(-(_noise(x + 0.5, sd * 5.0) - _noise(x - 0.5, sd * 5.0)) * amp, 1.0, 0.6).normalized()
		k.v.append(Vector3(x, floor_y, z)); k.n.append(Vector3(0, 0.2, 1).normalized()); k.c.append(col.darkened(0.25))
		k.v.append(Vector3(x, y, z)); k.n.append(nrm); k.c.append(crest)
		k.v.append(Vector3(x, y - 0.05, z - 6.0)); k.n.append(Vector3(0, 1, 0)); k.c.append(col)
	for i in range(n - 1):
		var a := base + i * 3
		k.quad(a, a + 3, a + 4, a + 1)
		k.quad(a + 1, a + 4, a + 5, a + 2)
	# trees / props dotted along the crest
	for i in range(0, n, 3):
		if _rng.randf() > 0.55: continue
		var x := xa + i * step + _rng.randf()
		var y := hb + _noise(x, sd * 5.0) * amp
		if realm == 3: y = hb + absf(_noise(x * 0.6, sd)) * amp * 0.7
		var s := 1.4 + absf(z) * 0.03
		_bg_tree(k, Vector3(x, y - 0.2, z - 1.0 - _rng.randf() * 3.0), s, col)

func _bg_tree(k: MeshKit, p: Vector3, s: float, col: Color) -> void:
	var c := col.lerp(Color(pal["mid"]), 0.3).darkened(0.08)
	match realm:
		3:
			k.capsule(_at(p), 0.25 * s, 1.6 * s, Color("#6A9E5A").lerp(col, 0.5), 6)
		4, 1:
			k.cone(_at(p), 0.9 * s, 0.0, 2.6 * s, c, 7, false, c.lightened(0.2) if realm == 1 else Color.WHITE)
		6:
			k.cone(_at(p), 0.05 * s, 0.05 * s, 1.5 * s, Color("#FFF4E8"), 5)
			var lc := _jitter(Color("#FFB8DA").lerp(col, 0.4))
			k.ellipsoid(_at(p + Vector3(0, 1.8 * s, 0)), Vector3(0.7, 0.7, 0.32) * s, lc.lightened(0.08), 14, 9, 0.0, lc.darkened(0.2))
			k.torus(_at(p + Vector3(0, 1.8 * s, 0.22 * s), Vector3(PI * 0.5, 0, 0)), 0.38 * s, 0.06 * s, Color(1, 1, 1).lerp(lc, 0.3), 16, 5)
		7:
			k.cone(_at(p), 0.12 * s, 0.03 * s, 2.0 * s, Color("#2A1E1E"), 5)
		9:
			var gc := Color("#B89A5A").lerp(col, 0.45)
			var gp := p + Vector3(0, 1.2 * s, 0)
			k.cone(_at(p), 0.12 * s, 0.12 * s, 1.2 * s, gc.darkened(0.2), 5)
			k.cone(_at(gp, Vector3(PI * 0.5, 0, 0)), 0.75 * s, 0.75 * s, 0.25 * s, gc, 12)
			for i in range(8):
				var a := float(i) / 8.0 * TAU
				k.box(_at(gp + Vector3(cos(a) * 0.82 * s, sin(a) * 0.82 * s, 0.12 * s), Vector3(0, 0, a)), Vector3(0.25 * s, 0.22 * s, 0.25 * s), gc)
		_:
			k.cone(_at(p), 0.1 * s, 0.08 * s, 1.2 * s, Color("#6A4A3A").lerp(col, 0.4), 6)
			_canopy(k, p + Vector3(0, 1.5 * s, 0), 0.75 * s, _jitter(c))

## Clustered canopy: 3-4 overlapping smooth blobs, lighter crown, darker underside (baked AO) instead of one faceted ball.
func _canopy(k: MeshKit, p: Vector3, r: float, c: Color) -> void:
	var n := 3 + _rng.randi() % 2
	for i in range(n):
		var a := float(i) / n * TAU + _rng.randf() * 0.8
		var rr := r * (0.62 + _rng.randf() * 0.18)
		var o := Vector3(cos(a) * r * 0.42, (_rng.randf() - 0.3) * r * 0.35, sin(a) * r * 0.3)
		k.ellipsoid(_at(p + o), Vector3(rr, rr * 0.9, rr * 0.85), c.lightened(0.1), 10, 7, 0.0, c.darkened(0.28))
	k.ellipsoid(_at(p + Vector3(0, r * 0.32, 0)), Vector3(r * 0.66, r * 0.6, r * 0.6), c.lightened(0.16), 10, 7, 0.0, c.darkened(0.15))

## +-4% hue, +-8% value so repeated trees never look copy-pasted.
func _jitter(c: Color) -> Color:
	return Color.from_hsv(fposmod(c.h + _rng.randf_range(-0.04, 0.04), 1.0), c.s, clampf(c.v * _rng.randf_range(0.92, 1.08), 0.0, 1.0))

## A far tree line between the last hill band and the mountains: one more soft depth plane.
func _tree_line(k: MeshKit, x0: float, x1: float, floor_y: float, base: float) -> void:
	var c: Color = Color(pal["mid"]).lerp(pal["far"], 0.55)
	var x := x0
	while x < x1:
		var y := base + 5.5 + _noise(x, 23.0) * 3.0
		var rr := 2.0 + _rng.randf() * 1.4
		k.ellipsoid(_at(Vector3(x, y, -78.0 - _rng.randf() * 6.0)), Vector3(rr, rr * 1.25, rr * 0.8), c.lightened(0.04), 9, 6, 0.0, c.darkened(0.06))
		k.box(_at(Vector3(x, (y + floor_y) * 0.5, -79.0)), Vector3(rr * 1.6, y - floor_y, 1.0), c.darkened(0.04))
		x += 2.2 + _rng.randf() * 1.8

func _landmarks(x0: float, x1: float, floor_y: float, base: float) -> void:
	var k := MeshKit.new()
	var x := x0 + 30.0
	var far: Color = pal["far"]
	while x < x1:
		var z := -95.0 - _rng.randf() * 20.0
		var p := Vector3(x, floor_y, z)
		var c := far.lerp(Color(pal["mid"]), 0.35)
		match realm:
			0: # windmill on a hill
				k.ellipsoid(_at(p), Vector3(14, 6, 8), c, 12, 6, 0.5)
				var top := p + Vector3(0, 6.0, 0)
				k.cone(_at(top), 1.2, 0.8, 6.0, c.lightened(0.15), 8, true, c.lightened(0.2))
				k.cone(_at(top + Vector3(0, 6.0, 0)), 1.3, 0.0, 1.6, Color("#C84A3A").lerp(c, 0.5), 8, false)
				for i in range(4): k.box(_at(top + Vector3(0, 5.4, 1.2), Vector3(0, 0, i * PI * 0.5 + 0.4)), Vector3(0.4, 7.0, 0.1), c.lightened(0.25))
			1: # giant ancient tree
				k.cone(_at(p), 3.0, 2.0, 18.0, c.darkened(0.1), 9, false)
				for i in range(5): k.sphere(p + Vector3(cos(i * 1.3) * 5.0, 18.0 + sin(i * 2.1) * 2.0, sin(i * 1.3) * 3.0), 6.0, c.lightened(0.05), 9, 6)
			2: # crystal spires
				for i in range(3): k.gem(_at(p + Vector3(i * 4.0 - 4.0, 0, i * 2.0), Vector3(0, 0, (i - 1) * 0.2), Vector3(1, 6.0 + i * 2.0, 1)), 2.0, 2.4, MeshKit.glow(Color("#7CF5FF").lerp(c, 0.4), 0.35), 6)
			3: # mesa
				k.cone(_at(p), 12.0, 9.0, 12.0 + _rng.randf() * 6.0, Color("#D88A4A").lerp(c, 0.4), 9, true, Color("#E8A86A").lerp(c, 0.3))
			4: # ice peak
				k.cone(_at(p), 12.0, 0.0, 26.0, c, 8, false, Color.WHITE)
			5: # island with palms
				k.ellipsoid(_at(p + Vector3(0, -1.0, 0)), Vector3(12, 4, 7), Color("#E8D29A").lerp(c, 0.3), 12, 6, 0.5)
				for i in range(3): k.cone(_at(p + Vector3(i * 3.0 - 3.0, 2.5, 0)), 0.3, 0.2, 7.0, Color("#B08A5A").lerp(c, 0.4), 5)
			6: # candy towers
				for i in range(3):
					var tp := p + Vector3(i * 5.0 - 5.0, 0, 0)
					var hh := 10.0 + i * 4.0
					k.cone(_at(tp), 2.0, 1.8, hh, Color("#FFC8E2").lerp(c, 0.35), 10, true)
					k.cone(_at(tp + Vector3(0, hh, 0)), 2.6, 0.0, 4.0, Color("#FF7AB8").lerp(c, 0.35), 10, false)
			7: # volcano with glowing crater
				k.cone(_at(p), 18.0, 4.0, 20.0, Color("#3A2626").lerp(c, 0.3), 10, true, MeshKit.glow(Color("#FF6A2A"), 0.6))
			8: # moon trees
				for i in range(2):
					var tp := p + Vector3(i * 8.0 - 4.0, 0, 0)
					k.cone(_at(tp), 1.2, 0.6, 14.0, c.darkened(0.2), 7, false)
					k.sphere(tp + Vector3(0, 15.0, 0), 5.0, Color("#3A5A8A").lerp(c, 0.4), 9, 6)
					for j in range(6): k.sphere(tp + Vector3(cos(j) * 4.0, 15.0 + sin(j * 2.0) * 3.0, sin(j) * 3.0 + 4.0), 0.3, MeshKit.glow(Color("#BFF4FF"), 0.95), 5, 3)
			9: # clock tower + gears
				k.cone(_at(p), 3.0, 2.6, 24.0, c.lightened(0.1), 8, true)
				k.cone(_at(p + Vector3(0, 24.0, 0)), 4.0, 0.0, 6.0, Color("#B89A5A").lerp(c, 0.4), 8, false)
				k.torus(_at(p + Vector3(0, 18.0, 3.0), Vector3(PI * 0.5, 0, 0)), 2.2, 0.3, MeshKit.glow(Color("#FFE8A8").lerp(c, 0.4), 0.4), 18, 4)
				k.torus(_at(p + Vector3(8.0, 26.0, -6.0), Vector3(PI * 0.5, 0, 0.3)), 4.0, 0.8, Color("#B89A5A").lerp(c, 0.5), 16, 4)
		x += 55.0 + _rng.randf() * 40.0
	_commit(k, Mats.toon_static)

func _commit(k: MeshKit, mat: Material) -> void:
	if k.count() == 0: return
	var mi := MeshInstance3D.new()
	mi.mesh = k.commit()
	mi.material_override = mat
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(mi)

func update(_w: World, s: PackedFloat32Array) -> void:
	if clouds: clouds.position.x = s[Proto.H_TIME] * 0.35
