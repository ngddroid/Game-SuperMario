class_name World
extends Node3D
## Builds one level from the Kotlin level blob and applies the per-frame snapshot.

const CHUNK := 16
const FOV := 32.0
const LIFT := 0.12          # camera raised by this fraction of its distance (gentle top-down tilt)

var d: Dictionary
var w := 0
var h := 0
var realm := 0
var tiles: PackedByteArray
var cam: Camera3D
var cam_rig: Node3D
var sky_quad: MeshInstance3D
var player: Creature
var ghost: Creature
var pet: Node3D
var shadow: MeshInstance3D
var ents: Entities
var fx: Fx
var props: Props
var backdrop: Backdrop
var overlay: Overlay
var dyn := {}              # tile index -> MeshInstance3D (crates, bricks, crumble)
var coin_slot := {}        # tile index -> [MultiMesh, instance]
var coin_xf := {}          # tile index -> Transform3D
var t_time := 0.0
var built := false
var last_cam := Vector3.ZERO
var _tile_meshes := {}
var photo := false           # photo mode: orbit camera driven by Kotlin PhotoMode.state()
var photo_state := PackedFloat32Array()
var _photo_shots := -1
var bridge: Object

func _ready() -> void:
	Mats.init()

func clear() -> void:
	for c in get_children():
		remove_child(c)
		c.free()
	dyn.clear(); coin_slot.clear(); coin_xf.clear()
	Mats.clear_extra()
	built = false
	player = null; ghost = null; pet = null

# ------------------------------------------------------------------ build
func build(blob: Dictionary) -> void:
	clear()
	d = blob
	w = d["w"]; h = d["h"]; realm = d["realm"]
	tiles = d["tiles"]
	Mats.set_realm(d)
	_apply_quality(int(d.get("quality", 0)))
	_build_camera()
	_build_terrain()
	_build_tiles()
	_build_coins()
	_build_liquids()
	backdrop = Backdrop.new(); add_child(backdrop); backdrop.build(self)
	props = Props.new(); add_child(props); props.build(self)
	var amb := Ambient.new(); add_child(amb); amb.build(self)
	var vault := BonusRoom.new(); add_child(vault); vault.build(self)
	ents = Entities.new(); add_child(ents); ents.setup(self)
	var look: Dictionary = d["look"]
	player = Creature.new(); add_child(player); player.build(look)
	if look.get("ghost", false):
		ghost = Creature.new(); add_child(ghost); ghost.build(look, true)
		ghost.visible = false
	if int(look.get("pet", 0)) > 0:
		pet = Pets.make(int(look["pet"])); add_child(pet)
	shadow = Fx.shadow_disc(); add_child(shadow)
	fx = Fx.new(); add_child(fx); fx.setup()
	overlay = Overlay.new(); add_child(overlay); overlay.setup(d)
	built = true

## High: native resolution + 2x MSAA. Balanced: 80% render scale, no MSAA (on Godot 4.7.2 Mali, MSAA combined
## with a render scale below 1 leaks memory, so they are never combined), fewer props.
var quality := 0
func _apply_quality(q: int) -> void:
	quality = q
	var vp := get_viewport()
	if q == 0:
		vp.scaling_3d_scale = 1.0
		vp.msaa_3d = Viewport.MSAA_2X
	else:
		vp.msaa_3d = Viewport.MSAA_DISABLED
		vp.scaling_3d_scale = 0.8

## Photo mode: orbit around Rufi (yaw / pitch / zoom from the Compose overlay), filters, capture.
func _photo_camera(s: PackedFloat32Array) -> void:
	if bridge == null: return
	photo_state = bridge.photoState()
	var target := Vector3(s[Proto.PLAYER], s[Proto.PLAYER + 1] + 0.6, 0.0)
	var yaw := clampf(photo_state[0], -1.1, 1.1)
	var pitch := clampf(photo_state[1], -0.25, 0.7)
	var dist := clampf(8.0 * photo_state[2], 2.2, 16.0)
	var off := Vector3(sin(yaw) * cos(pitch), sin(pitch) + 0.08, cos(yaw) * cos(pitch)) * dist
	cam.position = target + off
	cam.look_at(target, Vector3.UP)
	overlay.set_photo_filter(int(photo_state[3]))
	var shots := int(photo_state[4])
	if _photo_shots < 0: _photo_shots = shots
	if shots != _photo_shots:
		_photo_shots = shots
		_capture()

func _capture() -> void:
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	if img == null: return
	bridge.savePhoto(img.save_png_to_buffer())

func set_photo(on: bool) -> void:
	photo = on
	_photo_shots = -1
	if not on and overlay: overlay.set_photo_filter(0)

func _build_camera() -> void:
	cam_rig = Node3D.new(); add_child(cam_rig)
	cam = Camera3D.new()
	cam.fov = FOV
	cam.near = 0.3
	cam.far = 380.0
	cam.keep_aspect = Camera3D.KEEP_HEIGHT
	cam_rig.add_child(cam)
	cam.current = true
	sky_quad = MeshInstance3D.new()
	var q := QuadMesh.new(); q.size = Vector2(1, 1)
	sky_quad.mesh = q
	sky_quad.material_override = Mats.sky
	sky_quad.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	var dist := 360.0
	var hh := 2.0 * dist * tan(deg_to_rad(FOV * 0.5)) * 1.15
	sky_quad.scale = Vector3(hh * 2.6, hh, 1)
	sky_quad.position = Vector3(0, 0, -dist)
	sky_quad.extra_cull_margin = 16384.0
	cam.add_child(sky_quad)
	var st: PackedFloat32Array = d["start"]
	_place_camera(st[0] + 6.0, st[1] + 3.0, float(d["view_h"]), 0.0, 0.0)

func _place_camera(cx: float, cy: float, vh: float, sx: float, sy: float) -> void:
	var dist := vh * 0.5 / tan(deg_to_rad(FOV * 0.5))
	var target := Vector3(cx + sx, cy + sy, 0.0)
	var pos := Vector3(target.x, target.y + dist * LIFT, dist)
	cam_rig.position = Vector3.ZERO
	cam.position = pos
	cam.look_at(target, Vector3.UP)
	last_cam = pos

func _build_terrain() -> void:
	for ch in d["terrain"]:
		if (ch["i"] as PackedInt32Array).is_empty(): continue
		var arr := []
		arr.resize(Mesh.ARRAY_MAX)
		arr[Mesh.ARRAY_VERTEX] = ch["v"]
		arr[Mesh.ARRAY_NORMAL] = ch["n"]
		arr[Mesh.ARRAY_COLOR] = ch["c"]
		arr[Mesh.ARRAY_INDEX] = ch["i"]
		var m := ArrayMesh.new()
		m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arr)
		var mi := MeshInstance3D.new()
		mi.mesh = m
		mi.material_override = Mats.terrain
		mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		add_child(mi)

func tile(x: int, y: int) -> int:
	if x < 0 or x >= w or y < 0 or y >= h: return 0
	return tiles[x + y * w]

func deep_top(x: int) -> int:
	if x < 0 or x >= w: return 0
	return (d["deep"] as PackedByteArray)[x]

## Surface height near x (top of the bottom-connected ground), for placing scenery.
func ground_y(x: float) -> float:
	return float(deep_top(int(floor(x))))

# ------------------------------------------------------------------ special + dynamic tiles
func _build_tiles() -> void:
	var static_kinds := [Proto.T_ONEWAY, Proto.T_SPIKE, Proto.T_SPIKE_DOWN, Proto.T_ICE, Proto.T_CONV_L, Proto.T_CONV_R, Proto.T_BOUNCE]
	for cx0 in range(0, w, CHUNK):
		var lists := {}
		for x in range(cx0, mini(w, cx0 + CHUNK)):
			for y in range(h):
				var t := tile(x, y)
				if t in static_kinds:
					var variant := 0
					if t == Proto.T_ONEWAY:
						var l := tile(x - 1, y) == t; var r := tile(x + 1, y) == t
						variant = 0 if (l and r) else (1 if not l and r else (2 if l and not r else 3))
					var key := t * 10 + variant
					if not lists.has(key): lists[key] = []
					lists[key].append(Transform3D(Basis(), Vector3(x + 0.5, y, 0)))
				elif t == Proto.T_CRATE or t == Proto.T_CRATE_USED or t == Proto.T_BRICK or t == Proto.T_CRUMBLE:
					_make_dyn(x + y * w, t)
		for key in lists:
			var mm := MultiMesh.new()
			mm.transform_format = MultiMesh.TRANSFORM_3D
			var xs: Array = lists[key]
			mm.instance_count = xs.size()
			mm.mesh = _tile_mesh(int(key) / 10, int(key) % 10)
			for i in range(xs.size()):
				mm.set_instance_transform(i, xs[i])
			var mmi := MultiMeshInstance3D.new()
			mmi.multimesh = mm
			mmi.material_override = Mats.toon_static
			add_child(mmi)

func _tile_mesh(t: int, variant: int) -> ArrayMesh:
	var key := t * 10 + variant
	if _tile_meshes.has(key): return _tile_meshes[key]
	var m := TileArt.mesh(t, variant, realm)
	_tile_meshes[key] = m
	return m

func _make_dyn(k: int, t: int) -> void:
	if t == Proto.T_EMPTY: return
	var mi := MeshInstance3D.new()
	mi.mesh = _tile_mesh(t, 0)
	mi.material_override = Mats.toon_static
	var x := k % w; var y := k / w
	mi.position = Vector3(x + 0.5, y, 0)
	mi.set_meta("base", mi.position)
	add_child(mi)
	dyn[k] = mi
	if t == Proto.T_CRATE:
		var g := Fx.glow_sprite(Color(0.35, 0.95, 1.0, 0.35), 1.3)
		g.position = Vector3(0, 0.5, 0.75)
		g.name = "glow"
		mi.add_child(g)

func _on_tile(k: int, t: int) -> void:
	if dyn.has(k):
		var old: MeshInstance3D = dyn[k]
		dyn.erase(k)
		if old.get_parent(): old.get_parent().remove_child(old)
		old.free()
	tiles[k] = t
	if t == Proto.T_CRATE_USED or t == Proto.T_CRATE or t == Proto.T_BRICK or t == Proto.T_CRUMBLE:
		_make_dyn(k, t)

# ------------------------------------------------------------------ coins
func _build_coins() -> void:
	var coins: PackedByteArray = d["coins"]
	var cmesh := TileArt.coin_mesh()
	for cx0 in range(0, w, CHUNK):
		var ks := []
		for x in range(cx0, mini(w, cx0 + CHUNK)):
			for y in range(h):
				if coins[x + y * w] != 0: ks.append(x + y * w)
		if ks.is_empty(): continue
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		mm.instance_count = ks.size()
		mm.mesh = cmesh
		for i in range(ks.size()):
			var k: int = ks[i]
			var xf := Transform3D(Basis(), Vector3(k % w + 0.5, k / w + 0.5, 0))
			mm.set_instance_transform(i, xf)
			coin_slot[k] = [mm, i]
			coin_xf[k] = xf
		var mmi := MultiMeshInstance3D.new()
		mmi.multimesh = mm
		mmi.material_override = Mats.coin
		add_child(mmi)

func _on_coin(k: int, on: bool) -> void:
	if not coin_slot.has(k): return
	var s: Array = coin_slot[k]
	var mm: MultiMesh = s[0]
	if on: mm.set_instance_transform(s[1], coin_xf[k])
	else: mm.set_instance_transform(s[1], Transform3D(Basis().scaled(Vector3.ZERO), Vector3(0, -50, 0)))

# ------------------------------------------------------------------ liquids
func _build_liquids() -> void:
	var liq: PackedByteArray = d["liquid"]
	for kind: int in [1, 2]:
		for cx0 in range(0, w, CHUNK):
			var kit := LiquidKit.new()
			for x in range(cx0, mini(w, cx0 + CHUNK)):
				var col_top := -1.0
				for y in range(h - 1, -1, -1):
					if liq[x + y * w] != kind:
						col_top = -1.0
						continue
					var above: int = 0 if y + 1 >= h else liq[x + (y + 1) * w]
					var surface: bool = above != kind and not _solid(tile(x, y + 1))
					if col_top < 0.0: col_top = y + (0.86 if surface else 1.0)
					kit.cell(x, y, surface, kind == 2, col_top)
			if kit.empty(): continue
			var mi := MeshInstance3D.new()
			mi.mesh = kit.commit()
			mi.material_override = Mats.water if kind == 1 else Mats.lava
			add_child(mi)
			if kind == 2:
				for x in range(cx0, mini(w, cx0 + CHUNK), 2):
					for y in range(h):
						if liq[x + y * w] == 2 and (y + 1 >= h or liq[x + (y + 1) * w] != 2):
							var g := Fx.glow_sprite(Color(1.0, 0.45, 0.1, 0.45), 2.4)
							g.position = Vector3(x + 0.5, y + 1.0, 0.6)
							add_child(g)

func _solid(t: int) -> bool:
	return t != Proto.T_EMPTY and t != Proto.T_ONEWAY

# ------------------------------------------------------------------ per-frame
func apply(s: PackedFloat32Array, pa: PackedFloat32Array, pb: PackedFloat32Array) -> void:
	if not built: return
	t_time = s[Proto.H_TIME]
	var vh := s[Proto.H_VIEWH]
	var cx := s[Proto.H_CAMX]; var cy := s[Proto.H_CAMY]
	# boss intro (F6): push the camera in on the boss with letterbox bars for ~2.6 s
	var intro := s[Proto.H_BOSSINTRO]
	var bars := 0.0
	if intro >= 0.0 and intro < 2.6 and s[Proto.H_REDUCE] < 0.5:
		var bp: Vector3 = ents.boss_pos()
		if bp != Vector3.INF:
			var k := sin(clampf(intro / 2.6, 0.0, 1.0) * PI)
			k = k * k * (3.0 - 2.0 * k)
			cx = lerpf(cx, bp.x, k * 0.85); cy = lerpf(cy, bp.y + 1.2, k * 0.6)
			vh *= 1.0 - 0.32 * k
			bars = k
	overlay.set_bars(bars)
	_place_camera(cx, cy, vh, s[Proto.H_SHAKEX], s[Proto.H_SHAKEY])
	if photo: _photo_camera(s)
	sky_quad.scale.x = sky_quad.scale.y * maxf(1.0, s[Proto.H_ASPECT]) * 1.15
	backdrop.update(self, s)
	# events
	var ne := int(s[Proto.H_NEVT])
	for i in range(ne):
		var o := Proto.EVT0 + i * Proto.EVT_STRIDE
		var ty := int(s[o])
		if ty == Proto.EV_TILE: _on_tile(int(s[o + 1]), int(s[o + 2]))
		elif ty == Proto.EV_COIN: _on_coin(int(s[o + 1]), s[o + 2] > 0.5)
	# bumps / crumbles
	for k in dyn:
		var mi: MeshInstance3D = dyn[k]
		mi.position = mi.get_meta("base")
	var nb := int(s[Proto.H_NBUMP])
	for i in range(nb):
		var o := Proto.BUMP0 + i * Proto.BUMP_STRIDE
		var k := int(s[o])
		if dyn.has(k):
			var mi: MeshInstance3D = dyn[k]
			var base: Vector3 = mi.get_meta("base")
			mi.position = base + Vector3(s[o + 2] if s[o + 2] > -0.5 else 0.0, s[o + 1], 0)
	for k in dyn:
		var mi: MeshInstance3D = dyn[k]
		var g := mi.get_node_or_null("glow")
		if g: (g as Node3D).scale = Vector3.ONE * (1.3 + sin(t_time * 3.0) * 0.1)
	# player, ghost, pet
	player.apply(s, Proto.PLAYER, t_time)
	var ly := s[Proto.PLAYER + 52]
	var px := s[Proto.PLAYER]; var py := s[Proto.PLAYER + 1]
	if ly > -900.0 and int(s[Proto.PLAYER + 29]) == 0:
		shadow.visible = true
		var hgt := maxf(0.0, py - ly)
		shadow.position = Vector3(px, ly + 0.04, 0.0)
		var sc := clampf(1.0 - hgt * 0.07, 0.35, 1.0) * s[Proto.PLAYER + 3]
		shadow.scale = Vector3(sc, 1, sc)
		(shadow.material_override as ShaderMaterial).set_shader_parameter("strength", clampf(1.0 - hgt * 0.06, 0.25, 1.0))
	else:
		shadow.visible = false
	if ghost:
		ghost.visible = s[Proto.GHOST] > 0.5
		if ghost.visible: ghost.apply_ghost(s, Proto.GHOST, t_time)
	if pet:
		var pk := int(s[Proto.PET])
		pet.visible = pk > 0
		if pk > 0: Pets.apply(pet, s[Proto.PET + 1], s[Proto.PET + 2], s[Proto.PET + 3], t_time)
	ents.apply(s, t_time)
	fx.apply(pa, pb, int(s[Proto.H_NPA]), int(s[Proto.H_NPB]))
	overlay.apply(self, s)
