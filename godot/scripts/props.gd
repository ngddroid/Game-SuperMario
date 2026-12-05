class_name Props
extends Node3D
## Scenery props per realm (level.decor + extra scatter), instanced per 32-column chunk with swaying foliage.

const CH := 32
var world: World
var realm := 0
var _meshes := {}
var _rng := RandomNumberGenerator.new()

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

func build(w: World) -> void:
	world = w
	realm = w.realm
	_rng.seed = int(w.d["num"]) * 7919 + 17
	var buckets := {}   # key "kind:chunk" -> Array[Transform3D]
	var decor: PackedFloat32Array = w.d["decor"]
	var n := decor.size() / 5
	for i in range(n):
		var type := int(decor[i * 5]); var x := decor[i * 5 + 1]; var y := decor[i * 5 + 2]
		var sc := decor[i * 5 + 3]; var v := int(decor[i * 5 + 4])
		var kind := ""
		var z := -1.2
		var yy := y
		match type:
			0: kind = "tree%d" % (v % 2); z = -2.4 - _rng.randf() * 3.6; yy = w.ground_y(x); sc *= 1.15
			1: kind = "bush%d" % (v % 2); z = -1.9 - _rng.randf() * 2.5; yy = w.ground_y(x)
			2: kind = "flower%d" % (v % 3); z = -1.0 - _rng.randf() * 0.4
			3: kind = "rock%d" % (v % 2); z = -1.7 - _rng.randf() * 2.0; yy = w.ground_y(x)
			4: kind = "grass%d" % (v % 2); z = -0.9 - _rng.randf() * 0.5
			5: kind = "special%d" % (v % 2); z = -2.6 - _rng.randf() * 2.5; yy = w.ground_y(x)
			6: continue  # foreground leaves block the view in 3D (perspective makes them huge)
			7: kind = "lamp"; z = -1.1
			8: kind = "fence"; z = -1.25
		if kind == "" or (yy <= 0.0 and type in [0, 1, 3, 5]): continue
		_add(buckets, kind, Transform3D(Basis.from_euler(Vector3(0, _rng.randf_range(-0.6, 0.6), 0)).scaled(Vector3.ONE * sc), Vector3(x, yy, z)))
	# extra scatter on the deep ground: grass tufts, small rocks, flowers, back trees
	var ww: int = w.w
	for x in range(0, ww):
		var top := w.deep_top(x)
		if top <= 0: continue
		for j in range(3 if w.quality == 0 else 1):
			var z := -1.6 - _rng.randf() * 5.6
			_add(buckets, "grass%d" % (j % 2), Transform3D(Basis.from_euler(Vector3(0, _rng.randf() * TAU, 0)).scaled(Vector3.ONE * _rng.randf_range(0.7, 1.2)), Vector3(x + _rng.randf(), top, z)))
		if _rng.randf() < 0.35:
			_add(buckets, "flower%d" % _rng.randi_range(0, 2), Transform3D(Basis().scaled(Vector3.ONE * _rng.randf_range(0.8, 1.1)), Vector3(x + _rng.randf(), top, -1.7 - _rng.randf() * 4.5)))
		if _rng.randf() < 0.12:
			_add(buckets, "tree%d" % _rng.randi_range(0, 1), Transform3D(Basis.from_euler(Vector3(0, _rng.randf() * TAU, 0)).scaled(Vector3.ONE * _rng.randf_range(0.9, 1.4)), Vector3(x + _rng.randf(), top, -5.0 - _rng.randf() * 2.2)))
		if _rng.randf() < 0.08:
			_add(buckets, "rock%d" % _rng.randi_range(0, 1), Transform3D(Basis.from_euler(Vector3(0, _rng.randf() * TAU, 0)).scaled(Vector3.ONE * _rng.randf_range(0.6, 1.2)), Vector3(x + _rng.randf(), top, -1.8 - _rng.randf() * 5.0)))
	# front-edge grass along every exposed ground top (tiny, in front of the path)
	for x in range(0, ww):
		for y in range(w.h - 1):
			if w.tile(x, y) == Proto.T_GROUND and w.tile(x, y + 1) == Proto.T_EMPTY and _rng.randf() < 0.6 and realm != 9 and realm != 7:
				_add(buckets, "grass_front", Transform3D(Basis.from_euler(Vector3(0, _rng.randf() * TAU, 0)).scaled(Vector3.ONE * _rng.randf_range(0.5, 0.8)), Vector3(x + _rng.randf(), y + 1.05, 0.82 + _rng.randf() * 0.15)))
	# festival decorations (F9): along the ground just behind the path
	var fest: String = w.d.get("festival", "")
	if fest != "":
		var x := 4
		while x < ww:
			var top := w.deep_top(x)
			if top > 0 and w.tile(x, top) == Proto.T_EMPTY:
				_add(buckets, "fest_" + fest, Transform3D(Basis.from_euler(Vector3(0, _rng.randf_range(-0.5, 0.5), 0)).scaled(Vector3.ONE * 1.6), Vector3(x + 0.5, top, -1.3)))
			x += 4 + _rng.randi() % 4
	# detail on cliff faces: embedded stones on deep soil, hanging roots / icicles / vines under grass lips
	for x in range(0, ww):
		for y in range(w.h - 1):
			if w.tile(x, y) != Proto.T_GROUND: continue
			var above := w.tile(x, y + 1)
			if above == Proto.T_EMPTY:
				if _rng.randf() < 0.22:
					_add(buckets, "lip", Transform3D(Basis.from_euler(Vector3(0, _rng.randf_range(-0.4, 0.4), 0)).scaled(Vector3.ONE * _rng.randf_range(0.7, 1.2)), Vector3(x + _rng.randf(), y + 0.72, 1.0)))
			elif above == Proto.T_GROUND and _rng.randf() < 0.075:
				_add(buckets, "wall", Transform3D(Basis.from_euler(Vector3(0, 0, _rng.randf() * TAU)).scaled(Vector3.ONE * _rng.randf_range(0.6, 1.15)), Vector3(x + 0.2 + _rng.randf() * 0.6, y + 0.2 + _rng.randf() * 0.6, 0.94)))
	for key in buckets:
		var kind: String = (key as String).get_slice(":", 0)
		var xs: Array = buckets[key]
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.mesh = _mesh(kind)
		mm.instance_count = xs.size()
		for i in range(xs.size()): mm.set_instance_transform(i, xs[i])
		var mi := MultiMeshInstance3D.new()
		mi.multimesh = mm
		mi.material_override = Mats.foliage if _sways(kind) else Mats.toon_static
		mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(mi)

func _add(b: Dictionary, kind: String, xf: Transform3D) -> void:
	var key := "%s:%d" % [kind, int(xf.origin.x) / CH]
	if not b.has(key): b[key] = []
	b[key].append(xf)

func _sways(kind: String) -> bool:
	return kind.begins_with("tree") or kind.begins_with("bush") or kind.begins_with("grass") or kind.begins_with("flower") or kind == "fg" or (kind == "lip" and realm in [0, 1, 5, 8])

func _mesh(kind: String) -> ArrayMesh:
	if _meshes.has(kind): return _meshes[kind]
	var k := MeshKit.new()
	PropArt.build(k, kind, realm)
	var m := k.commit()
	_meshes[kind] = m
	return m
