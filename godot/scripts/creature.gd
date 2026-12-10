class_name Creature
extends Node3D
## True-3D character rig shared by Rufi, his 12 skins, the ghost run and all 68 animals.
## Joint angles come from Kotlin's RufiRig.poseFor() (snapshot block at Proto.PLAYER), so the 3D motion keeps
## the tuned 2D timing. The model is built facing +X; the rig turns it to a 3/4 view towards the camera.

const U := 0.0072            # 2D rig pixel -> world units (0.92 / 128)
const MODEL_SCALE := 1.18    # the 3D model reads a bit larger than the 2D sprite at the same hitbox
const YAW_R := -0.42         # facing right: front turned towards the camera
const YAW_L := -PI + 0.42

var spin: Node3D             # dying spin (screen plane)
var yaw: Node3D              # facing / turn / twirl
var squash: Node3D           # squash & stretch + visual scale (pivot at the feet)
var hips: Node3D
var body: Node3D
var head: Node3D
var ear_l: Node3D
var ear_r: Node3D
var arm_l: Node3D
var arm_r: Node3D
var leg_l: Node3D
var leg_r: Node3D
var tail: Array[Node3D] = []
var eyes: Array = []         # per eye: {ball, closed, happy, hurt}
var mouths: Array[Node3D] = []
var sprout: Node3D
var glider: Node3D
var aura: MeshInstance3D
var scarf: MeshInstance3D
var scarf_mesh: ImmediateMesh
var scarf_col := Color(0.13, 0.71, 0.66)
var parts: Array[MeshInstance3D] = []
var cur_yaw := YAW_R
var is_ghost := false
var look: Dictionary
var spec: Dictionary         # resolved colours + part shapes (CharSpec)
var prof: Dictionary         # species anatomy (Species)
var body_top := 0.45
var lift := 0.0              # hips raised / lowered for long / short legs
var mat: ShaderMaterial
var _last_eye := -1
var _last_mouth := -1
var _tint_t := 0.0
var emote := ""
var held: Array[MeshInstance3D] = []   # zapper prop in each paw (only the front one shows)
var _held_kind := -1

func build(lk: Dictionary, ghost := false) -> void:
	look = lk
	is_ghost = ghost
	mat = Mats.make_lit(Mats.toon_alpha if ghost else Mats.toon)
	spec = CharSpec.resolve(lk)
	prof = Species.profile(spec)
	lift = float(prof.get("leg_len", 0.17)) - 0.17
	scarf_col = lk.get("scarf", Color(0.13, 0.71, 0.66))
	emote = lk.get("emote", "cheer")
	spin = Node3D.new(); add_child(spin)
	yaw = Node3D.new(); spin.add_child(yaw)
	squash = Node3D.new(); yaw.add_child(squash)
	hips = Node3D.new(); squash.add_child(hips)
	hips.position.y = lift
	_build_body()
	_build_head()
	_build_limbs()
	_build_tail()
	Accessories.attach(self, lk, spec)
	# the scarf is Rufi's signature; animals wear only their own fur (a scarf on them read as a costume)
	if not ghost and spec.get("kind", "") == "rufi":
		scarf_mesh = ImmediateMesh.new()
		scarf = MeshInstance3D.new()
		scarf.mesh = scarf_mesh
		scarf.material_override = mat
		scarf.top_level = true
		scarf.extra_cull_margin = 64.0
		add_child(scarf)
	if not ghost:
		aura = Fx.glow_sprite(Color(1, 0.85, 0.3, 0.0), 2.0)
		aura.top_level = true
		add_child(aura)
	if ghost:
		mat.set_shader_parameter("tint", Color(0.6, 0.85, 1.0, 0.32))

# ------------------------------------------------------------------ model
func _mi(parent: Node3D, kit: MeshKit, pos := Vector3.ZERO) -> MeshInstance3D:
	var mi := MeshInstance3D.new()
	mi.mesh = kit.commit()
	mi.material_override = mat
	mi.position = pos
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	parent.add_child(mi)
	parts.append(mi)
	return mi

func _pivot(parent: Node3D, pos: Vector3) -> Node3D:
	var n := Node3D.new(); n.position = pos; parent.add_child(n); return n

func _build_body() -> void:
	var r: Vector3 = prof["body_r"]
	body = _pivot(hips, Vector3(0, 22 * U, 0))
	var k := MeshKit.new()
	var cy: float = r.y * 0.58
	k.ellipsoid_fn(MeshKit.at(Vector3(0, cy, 0)), r, Species.body_painter(spec, prof), 18, 12)
	var neck: float = prof.get("neck", 0.0)
	if neck > 0.0:
		var nc: Color = spec["fur"]
		k.capsule(MeshKit.at(Vector3(r.x * 0.25, cy + r.y * 0.5, 0), Vector3(0, 0, -0.12)), 0.075 + r.z * 0.12, neck + 0.14, nc, 12)
	if prof.get("back_plates", false):
		for i in range(5):
			var a := 0.2 + i * 0.32
			k.cone(MeshKit.at(Vector3(-sin(a) * r.x * 0.95, cy + cos(a) * r.y * 0.95, 0), Vector3(0, 0, a)), 0.045, 0.0, 0.08, (spec["fur"] as Color).darkened(0.2), 5, false)
	Markings.body(k, spec, r)
	_mi(body, k)
	body_top = 22 * U + cy + r.y * 0.97

func _build_head() -> void:
	var neck: float = prof.get("neck", 0.0)
	var drop := 0.1 if prof.get("head_merge", false) else 0.0
	head = _pivot(hips, Vector3(4 * U, body_top + neck - drop, 0))
	var k := MeshKit.new()
	var info := SpeciesHead.build(k, spec, prof)
	var cc: Vector3 = info["cc"]; var cr: Vector3 = info["cr"]
	spec["hc"] = cc; spec["head_r"] = cr
	_mi(head, k)
	# eyes
	var ek := SpeciesHead.eye_kits(spec, prof, look)
	for zs in [-1.0, 1.0]:
		var an := SpeciesHead.eye_anchor(prof, cc, cr, zs)
		var e := _pivot(head, an["pos"])
		e.rotation = an["rot"]
		var d := {}
		for key in ["ball", "closed", "happy", "hurt"]: d[key] = _mi(e, ek[key])
		eyes.append(d)
	# mouth variants (smile, open, grit, o); beaks keep their own shape
	if not info["beak"]:
		var mo := _pivot(head, info["mouth"])
		mo.scale = Vector3.ONE * float(info["mouth_s"])
		var dark := Color(0.17, 0.09, 0.07)
		# smile: a shallow U arc centred on the chin (the old half-ring faced sideways and read as a "c")
		var sarc := PI * 0.72; var sc0 := sarc * 0.5
		var sb := Basis.from_scale(Vector3(1, 0.62, 1.2)) * Basis(Vector3(0, -cos(sc0), -sin(sc0)), Vector3(1, 0, 0), Vector3(0, -sin(sc0), cos(sc0)))
		var m0 := MeshKit.new(); m0.torus(Transform3D(sb, Vector3(0, 0.02, 0)), 0.036, 0.009, dark, 10, 4, sarc); mouths.append(_mi(mo, m0))
		var m1 := MeshKit.new(); m1.ellipsoid(MeshKit.at(Vector3(0, -0.01, 0)), Vector3(0.02, 0.042, 0.048), dark); m1.ellipsoid(MeshKit.at(Vector3(0.012, -0.032, 0)), Vector3(0.012, 0.017, 0.033), Color(1.0, 0.45, 0.5)); mouths.append(_mi(mo, m1))
		var m2 := MeshKit.new(); m2.rbox(MeshKit.at(Vector3.ZERO), Vector3(0.02, 0.034, 0.085), 0.008, Color(1, 1, 1)); mouths.append(_mi(mo, m2))
		var m3 := MeshKit.new(); m3.ellipsoid(MeshKit.at(Vector3.ZERO), Vector3(0.015, 0.028, 0.025), dark); mouths.append(_mi(mo, m3))
	# ears: on top of the skull, or out to the sides (monkeys, elephants, cows, sheep)
	var ear_kind: String = prof.get("ear", "pointy")
	var side: bool = prof.get("ear_pos", "top") == "side" or ear_kind in ["elephant", "side", "cowhorn"]
	var es: float = prof.get("ear_scale", 1.0)
	for zs in [-1.0, 1.0]:
		var pos := cc + (Vector3(-0.03, cr.y * 0.22, zs * cr.z * 0.94) if side else Vector3(-0.03, cr.y * 0.8, zs * cr.z * 0.6))
		var e := _pivot(head, pos)
		e.scale = Vector3.ONE * es
		if side: e.rotation = Vector3(zs * 1.15, 0, 0)
		var kit := Ears.build(ear_kind, spec, zs)
		if kit != null: _mi(e, kit)
		if zs < 0.0: ear_l = e
		else: ear_r = e
	# sprout (Mighty Rufi) + leaf glider
	sprout = _pivot(head, cc + Vector3(0.02, cr.y * 0.98, 0))
	var sk := MeshKit.new()
	sk.cone(MeshKit.at(Vector3.ZERO), 0.018, 0.012, 0.12, Color(0.35, 0.7, 0.25), 6)
	sk.blade(MeshKit.at(Vector3(0, 0.1, 0), Vector3(0, 0, -0.9)), 0.16, 0.1, Color(0.5, 0.85, 0.3), Color(0.7, 0.95, 0.4))
	sk.blade(MeshKit.at(Vector3(0, 0.1, 0), Vector3(0, 0, 0.9)), 0.14, 0.09, Color(0.5, 0.85, 0.3), Color(0.7, 0.95, 0.4))
	_mi(sprout, sk)
	sprout.visible = false
	glider = _pivot(squash, Vector3(0, 1.2, 0))
	var gk := MeshKit.new()
	gk.blade(MeshKit.at(Vector3(0, 0, 0), Vector3(-PI * 0.5, 0, 0)), 1.0, 0.7, Color(0.45, 0.78, 0.3), Color(0.75, 0.92, 0.4), 6, 0.15)
	gk.blade(MeshKit.at(Vector3(0, 0, 0), Vector3(PI * 0.5, 0, PI)), 1.0, 0.7, Color(0.45, 0.78, 0.3), Color(0.75, 0.92, 0.4), 6, -0.15)
	gk.cone(MeshKit.at(Vector3(0, -0.55, 0)), 0.015, 0.015, 0.55, Color(0.45, 0.3, 0.2), 5)
	_mi(glider, gk)
	glider.visible = false

func _build_limbs() -> void:
	var limb: Color = spec["limb"]
	var paw: Color = spec.get("paw", limb)
	if prof.has("sock"): paw = Species.c(spec, prof["sock"], paw); limb = paw.lerp(limb, 0.35) if prof["sock"] != "limb" else limb
	var arm_kind: String = prof.get("arm", spec.get("arm", "paw"))
	var leg_kind: String = prof.get("leg", spec.get("leg", "paw"))
	var r: Vector3 = prof["body_r"]
	var arm_s := Vector3(prof.get("arm_r", 0.055) / 0.055, prof.get("arm_len", 0.23) / 0.23, prof.get("arm_r", 0.055) / 0.055)
	var leg_s := Vector3(prof.get("leg_r", 0.065) / 0.065, prof.get("leg_len", 0.17) / 0.17, prof.get("leg_r", 0.065) / 0.065)
	var arm_y := body_top - 0.07
	arm_l = _pivot(hips, Vector3(4 * U, arm_y, -(r.z + 0.02)))
	arm_r = _pivot(hips, Vector3(4 * U, arm_y, r.z + 0.02))
	for a in [arm_l, arm_r]:
		var mi := _mi(a, Limbs.arm(arm_kind, limb, paw, spec))
		if arm_kind not in ["wing", "batwing"]: mi.scale = arm_s
	leg_l = _pivot(hips, Vector3(0, 27 * U, -r.z * 0.55))
	leg_r = _pivot(hips, Vector3(0, 27 * U, r.z * 0.55))
	for l in [leg_l, leg_r]:
		var mi := _mi(l, Limbs.leg(leg_kind, limb, paw, spec))
		mi.scale = leg_s

func _build_tail() -> void:
	var tspec := spec.duplicate()
	tspec["tail"] = prof.get("tail", spec.get("tail", "none"))
	if prof.get("tail_tip", "") == "white": tspec["tail_tip"] = Color("#FFFDF8")
	var tk := Tails.build(tspec)
	if tk.is_empty(): return
	var parent: Node3D = hips
	var r: Vector3 = prof["body_r"]
	var pos := Vector3(-r.x * 0.82, 30 * U, 0)
	var ts: float = prof.get("tail_scale", 1.0)
	for seg in tk:
		var p := _pivot(parent, pos)
		var mi := _mi(p, seg["kit"])
		mi.scale = Vector3.ONE * ts
		tail.append(p)
		parent = p
		pos = (seg["next"] as Vector3) * ts

# ------------------------------------------------------------------ animation
func apply(s: PackedFloat32Array, o: int, time: float) -> void:
	var facing := s[o + 2]
	var px := s[o]; var py := s[o + 1]
	position = Vector3(px, py, 0)
	visible = s[o + 21] > 0.5
	var target_yaw := YAW_R if facing > 0 else YAW_L
	cur_yaw = lerpf(cur_yaw, target_yaw, 1.0 - exp(-18.0 * get_process_delta_time()))
	var twirl := s[o + 30]
	var spin_y := 0.0
	if twirl > 0.0: spin_y = (1.0 - twirl / 0.3) * TAU
	var pstate := int(s[o + 29])
	if pstate == 2: spin_y += Emotes.yaw(emote, s[o + 37])
	yaw.rotation = Vector3(0, cur_yaw + spin_y, 0)
	spin.rotation = Vector3(0, 0, -s[o + 20] if facing > 0 else s[o + 20])
	var vs := s[o + 3]
	squash.scale = Vector3(s[o + 4], s[o + 5], s[o + 4]) * vs * MODEL_SCALE
	var front_is_r := facing > 0
	var legA := s[o + 6]; var legB := s[o + 7]; var armA := s[o + 8]; var armB := s[o + 9]
	if pstate == 2:
		var em := Emotes.pose(emote, s[o + 37])
		armA = em.x; armB = em.y; legA = em.z; legB = em.w
	(leg_r if front_is_r else leg_l).rotation.z = legA
	(leg_l if front_is_r else leg_r).rotation.z = legB
	_arm(arm_r if front_is_r else arm_l, armA, 1.0 if front_is_r else -1.0)
	_arm(arm_l if front_is_r else arm_r, armB, -1.0 if front_is_r else 1.0)
	body.rotation.z = s[o + 10]
	head.rotation.z = s[o + 11]
	hips.position.y = lift + s[o + 12] * U
	var tl := s[o + 13]
	for i in range(tail.size()):
		tail[i].rotation.z = (0.1 + tl) * (0.55 if i == 0 else 0.4) + sin(time * 2.1 + i * 0.8) * 0.06
	ear_r.rotation.z = s[o + 14] * 0.8
	ear_l.rotation.z = s[o + 15] * 0.8
	_set_eye(int(s[o + 16]))
	_set_mouth(int(s[o + 17]))
	glider.visible = s[o + 19] > 0.5
	sprout.visible = int(s[o + 23]) != 0
	# tint: comet rainbow, hurt flash
	var comet := s[o + 22]
	var hurt := s[o + 34]
	if comet > 0.0:
		var hue := fmod(time * 1.6, 1.0)
		_tint(Color.from_hsv(hue, 0.35, 1.0), 0.0)
	elif hurt > 0.0:
		_tint(Color(1, 0.7, 0.7), clampf(hurt * 1.5, 0.0, 0.6))
	elif _tint_t != 0.0:
		_tint(Color.WHITE, 0.0)
	# aura (spark power / comet / grow flash)
	if aura:
		var a := 0.0; var col := Color(1, 0.85, 0.3)
		if int(s[o + 23]) == 2: a = 0.32 + sin(time * 6.0) * 0.06
		if comet > 0.0: a = 0.5; col = Color.from_hsv(fmod(time * 1.6, 1.0), 0.6, 1.0)
		var gf := s[o + 24]
		if gf > 0.0: a = maxf(a, gf); col = Color(1, 1, 0.8)
		aura.visible = a > 0.01
		aura.global_position = Vector3(px, py + 0.6 * vs, 0.3)
		aura.scale = Vector3.ONE * (2.2 + gf * 2.0)
		(aura.material_override as ShaderMaterial).set_shader_parameter("tint", Color(col.r, col.g, col.b, a))
	_update_scarf(s, o, vs)
	if not is_ghost and o == Proto.PLAYER: _update_held(s, front_is_r)

## The equipped blaster stays in the front paw (only while Rufi is powered up). While firing, the arm holds it out (Kotlin sets the arm angle),
## the gun tilts with the auto-aim, kicks back a little and flashes at the muzzle.
func _update_held(s: PackedFloat32Array, front_is_r: bool) -> void:
	var fa := s[Proto.H_FIREANIM]
	var kind := int(s[Proto.H_WEAPON])
	# -1: small Rufi has no blaster yet (it comes with the Sprout power-up); keep the built gun hidden
	if kind < 0:
		for h in held: h.visible = false
		return
	if kind != _held_kind:
		for h in held: h.queue_free()
		held.clear()
		_held_kind = kind
		var py: float = -0.22 * prof.get("arm_len", 0.23) / 0.23
		var col: Color = Zappers.COLS[kind % Zappers.COLS.size()]
		for a in [arm_l, arm_r]:
			var mi := MeshInstance3D.new()
			mi.mesh = Zappers.model(kind)
			mi.material_override = mat
			mi.position = Vector3(0.03, py, 0)
			mi.scale = Vector3.ONE * 1.75
			var fl := Fx.glow_sprite(Color(col.r, col.g, col.b, 0.9), 0.55)
			fl.name = "flash"; fl.position = Vector3(Zappers.MUZZLE[kind % 10] + 0.04, 0.08, 0); fl.visible = false
			mi.add_child(fl)
			a.add_child(mi)
			held.append(mi)
	var front := arm_r if front_is_r else arm_l
	var aiming := fa > 0.55
	var kick := clampf((fa - 1.06) / 0.14, 0.0, 1.0)     # first ~0.14 s after a shot
	var py2: float = -0.22 * prof.get("arm_len", 0.23) / 0.23
	for i in range(held.size()):
		var h := held[i]
		var arm := arm_l if i == 0 else arm_r
		h.visible = arm == front
		if not h.visible: continue
		# cancel the arm swing so the gun points forward; relaxed it points a little down, aiming it follows the aim
		var tilt := (s[Proto.H_AIM] if aiming else -0.45)
		h.rotation = Vector3(-arm.rotation.x, 0, -arm.rotation.z + tilt + kick * 0.25)
		h.position = Vector3(0.03 - kick * 0.05, py2, 0)
		var fl := h.get_node("flash") as Node3D
		fl.visible = kick > 0.05
		if fl.visible: fl.scale = Vector3.ONE * (0.6 + kick)

## Arms swing in the side plane (2D rig angle) and splay outwards as they rise, so raised paws clear the big head.
func _arm(n: Node3D, ang: float, zs: float) -> void:
	# 2D "raised" angles lean back behind the head; in 3D push them just past vertical (slightly forward)
	var lift := smoothstep(1.4, 2.4, -ang)
	var z := ang - 0.75 * lift
	n.rotation = Vector3(zs * (0.16 + 0.38 * lift), 0, z)

func _tint(c: Color, flash: float) -> void:
	_tint_t = 1.0 if (c != Color.WHITE or flash > 0.0) else 0.0
	mat.set_shader_parameter("tint", c)
	mat.set_shader_parameter("flash", flash)

func _set_eye(id: int) -> void:
	if id == _last_eye: return
	_last_eye = id
	for e in eyes:
		(e["ball"] as Node3D).visible = id == 0 or id == 4 or id == 5
		(e["closed"] as Node3D).visible = id == 1
		(e["happy"] as Node3D).visible = id == 2
		(e["hurt"] as Node3D).visible = id == 3
		var b: Node3D = e["ball"]
		b.scale = Vector3(1, 0.62, 1) if id == 4 else (Vector3.ONE * 1.12 if id == 5 else Vector3.ONE)

func _set_mouth(id: int) -> void:
	if id == _last_mouth: return
	_last_mouth = id
	for i in range(mouths.size()): mouths[i].visible = i == id

func _update_scarf(s: PackedFloat32Array, o: int, vs: float) -> void:
	if scarf_mesh == null: return
	scarf_mesh.clear_surfaces()
	if not look.get("scarf_on", true): return
	scarf_mesh.surface_begin(Mesh.PRIMITIVE_TRIANGLE_STRIP)
	var wdt := 0.045 * vs
	var c0 := scarf_col; var c1 := scarf_col.darkened(0.25)
	for i in range(7):
		var x := s[o + 38 + i * 2]; var y := s[o + 39 + i * 2]
		var k := float(i) / 6.0
		var z := 0.18 - k * 0.1
		var ww := wdt * (1.0 - k * 0.35)
		var col := c0.lerp(c1, k)
		scarf_mesh.surface_set_normal(Vector3(0, 0.2, 1).normalized())
		scarf_mesh.surface_set_color(col)
		scarf_mesh.surface_add_vertex(Vector3(x, y + ww, z))
		scarf_mesh.surface_set_color(col.darkened(0.12))
		scarf_mesh.surface_add_vertex(Vector3(x, y - ww, z))
	scarf_mesh.surface_end()

## Ghost of the best run: position + simple run cycle (block at Proto.GHOST).
func apply_ghost(s: PackedFloat32Array, o: int, time: float) -> void:
	position = Vector3(s[o + 1], s[o + 2], -0.35)
	var facing := s[o + 3]
	cur_yaw = lerpf(cur_yaw, YAW_R if facing > 0 else YAW_L, 0.25)
	yaw.rotation = Vector3(0, cur_yaw, 0)
	var moving := s[o + 4] > 0.5; var rising := s[o + 5] > 0.5
	var la := 0.0; var aa := 0.0
	if rising: la = 0.5; aa = -2.4
	elif moving: la = sin(time * 11.0) * 0.8; aa = -sin(time * 11.0) * 0.9
	leg_r.rotation.z = la; leg_l.rotation.z = -la; _arm(arm_r, aa, 1.0); _arm(arm_l, -aa if not rising else -2.0, -1.0)
	_set_eye(0); _set_mouth(0)

## Static pose for portraits / showroom: keys legA legB armA armB lean head tail earA earB eye mouth yaw bob.
func set_pose(p: Dictionary) -> void:
	yaw.rotation = Vector3(0, p.get("yaw", -0.7), 0)
	squash.scale = Vector3.ONE * MODEL_SCALE * p.get("scale", 1.0)
	leg_r.rotation.z = p.get("legA", 0.0); leg_l.rotation.z = p.get("legB", 0.0)
	_arm(arm_r, p.get("armA", 0.1), 1.0); _arm(arm_l, p.get("armB", -0.05), -1.0)
	body.rotation.z = p.get("lean", 0.0)
	head.rotation.z = p.get("head", 0.0)
	hips.position.y = lift + p.get("bob", 0.0) * U
	for i in range(tail.size()): tail[i].rotation.z = (0.1 + p.get("tail", 0.1)) * (0.55 if i == 0 else 0.4)
	ear_r.rotation.z = p.get("earA", 0.0); ear_l.rotation.z = p.get("earB", 0.0)
	_set_eye(int(p.get("eye", 0))); _set_mouth(int(p.get("mouth", 0)))
	glider.visible = false; sprout.visible = false
	if aura: aura.visible = false
	if scarf_mesh:
		# a short static scarf trailing behind
		var pts := PackedFloat32Array()
		for i in range(7):
			pts.append(-0.05 - i * 0.075); pts.append(0.5 * MODEL_SCALE - i * 0.012 + sin(i * 1.3) * 0.02)
		var fake := PackedFloat32Array(); fake.resize(Proto.PLAYER + 56)
		for i in range(14): fake[Proto.PLAYER + 38 + i] = pts[i]
		scarf.top_level = false
		_update_scarf(fake, Proto.PLAYER, MODEL_SCALE)
