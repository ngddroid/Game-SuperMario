class_name Entities
extends Node3D
## Keeps one node per simulated entity (stable Kotlin uid), created on first sight and freed when it leaves the view.

var world: World
var nodes := {}          # uid -> Node3D
var kinds := {}          # uid -> kind
var shrine: Node3D
var goal := Vector2.ZERO
var lights: Array = []   # Vector3(x, y, radius) light pools for dark levels
var boss_intro_done := false

func setup(w: World) -> void:
	world = w
	var g: PackedFloat32Array = w.d["goal"]
	goal = Vector2(g[0], g[1])
	shrine = Items.shrine()
	shrine.position = Vector3(goal.x, goal.y, -0.2)
	add_child(shrine)

func _make(kind: int) -> Node3D:
	if kind >= Proto.K_ENEMY and kind < Proto.K_BOSS: return Enemies.make(kind - Proto.K_ENEMY)
	if kind >= Proto.K_BOSS and kind < Proto.K_PICKUP: return Bosses.make(kind - Proto.K_BOSS)
	if kind >= Proto.K_PICKUP and kind < Proto.K_PROJ: return Items.pickup(kind - Proto.K_PICKUP)
	if kind >= Proto.K_PROJ and kind < Proto.K_MOVER: return Items.projectile(kind - Proto.K_PROJ)
	match kind:
		Proto.K_SPRING: return Items.spring()
		Proto.K_GEYSER: return Items.geyser()
		Proto.K_SAW: return Items.saw()
		Proto.K_ROCK: return Items.rock()
		Proto.K_CHECKPOINT: return Items.checkpoint()
		Proto.K_GEM: return Items.gem()
		Proto.K_PORTAL: return Items.portal()
		Proto.K_SIGN: return Items.sign()
		Proto.K_FLYCOIN:
			var n := Node3D.new()
			var mi := MeshInstance3D.new(); mi.mesh = TileArt.coin_mesh(); mi.material_override = Mats.coin; mi.scale = Vector3.ONE * 0.8
			n.add_child(mi)
			return n
	return Node3D.new()

func apply(s: PackedFloat32Array, t: float) -> void:
	var n := int(s[Proto.H_NENT])
	var seen := {}
	lights.clear()
	for i in range(n):
		var o := Proto.ENT0 + i * Proto.ENT_STRIDE
		var kind := int(s[o]); var uid := int(s[o + 1])
		var x := s[o + 2]; var y := s[o + 3]; var facing := s[o + 4]
		var node: Node3D = nodes.get(uid)
		if node == null:
			if kind == Proto.K_MOVER:
				node = Items.mover(s[o + 5], world.realm)
			else:
				node = _make(kind)
			add_child(node)
			nodes[uid] = node; kinds[uid] = kind
		seen[uid] = true
		var a := [s[o + 5], s[o + 6], s[o + 7], s[o + 8], s[o + 9]]
		_update(node, kind, uid, x, y, facing, a, t)
	for uid in nodes.keys():
		if not seen.has(uid):
			var dead := nodes[uid] as Node3D
			nodes.erase(uid); kinds.erase(uid)
			if dead.get_parent(): dead.get_parent().remove_child(dead)
			dead.free()
	# goal shrine + Sky Lantern
	var open := s[Proto.H_GOALOPEN] > 0.5
	var rise := s[Proto.H_LANTERN]
	var lantern := shrine.get_node("lantern") as Node3D
	lantern.position = Vector3(0, 1.55 + rise * 7.0 + sin(t * 2.0) * 0.06, 0)
	lantern.rotation.y = t * 0.4
	var g := lantern.get_node("glow") as MeshInstance3D
	(g.material_override as ShaderMaterial).set_shader_parameter("tint", Color(1.0, 0.72, 0.35, (0.6 if open else 0.15) + sin(t * 3.0) * 0.06))
	lights.append(Vector3(goal.x, goal.y + 1.6, 4.0))

func _update(node: Node3D, kind: int, uid: int, x: float, y: float, facing: float, a: Array, t: float) -> void:
	if kind >= Proto.K_ENEMY and kind < Proto.K_BOSS:
		Enemies.update(node, kind - Proto.K_ENEMY, x, y, facing, a, t, float(uid % 7))
		if kind - Proto.K_ENEMY == 7: lights.append(Vector3(x, y + 0.3, 1.6))
		return
	if kind >= Proto.K_BOSS and kind < Proto.K_PICKUP:
		Bosses.update(node, x, y, facing, a, t)
		return
	node.position = Vector3(x, y, 0.0)
	if kind >= Proto.K_PICKUP and kind < Proto.K_PROJ:
		var sp := node.get_node("spin") as Node3D
		sp.rotation.y = t * 2.2
		sp.position.y = 0.35 + sin(t * 3.0) * 0.06
		return
	if kind >= Proto.K_PROJ and kind < Proto.K_MOVER:
		if kind - Proto.K_PROJ >= 10:
			Zappers.update_shot(node, kind - Proto.K_PROJ, a, t, facing)
			return
		var sp := node.get_node("spin") as Node3D
		sp.rotation.z = -t * 12.0 * facing
		node.position.z = 0.2
		return
	match kind:
		Proto.K_MOVER: pass
		Proto.K_SPRING:
			var sq: float = a[0]
			var k := 1.0 - clampf(sq * 2.4, 0.0, 0.55)
			(node.get_node("coil") as Node3D).scale = Vector3(1, k, 1)
			(node.get_node("pad") as Node3D).position.y = 0.34 * k
		Proto.K_SAW:
			(node.get_node("disc") as Node3D).rotation.z = -t * 9.0
			node.position.z = 0.1
		Proto.K_ROCK:
			if int(a[0]) == 1: node.position.x += sin(t * 70.0) * 0.04
		Proto.K_CHECKPOINT:
			var lit: bool = a[0] > 0.5
			var lamp := node.get_node("lamp") as Node3D
			(lamp.get_node("off") as Node3D).visible = not lit
			(lamp.get_node("on") as Node3D).visible = lit
			var gl := lamp.get_node("glow") as MeshInstance3D
			gl.visible = lit
			(gl.material_override as ShaderMaterial).set_shader_parameter("tint", Color(1.0, 0.75, 0.3, 0.45 + sin(t * 4.0) * 0.06))
			lamp.rotation.z = sin(t * 1.6 + x) * 0.08
			if lit: lights.append(Vector3(x + 0.28, y + 1.2, 3.0))
		Proto.K_GEM:
			var sp := node.get_node("spin") as Node3D
			sp.rotation.y = t * 2.0
			sp.position.y = 0.3 + sin(t * 2.5 + a[0]) * 0.1
			lights.append(Vector3(x, y + 0.3, 1.6))
		Proto.K_PORTAL:
			(node.get_node("ring") as Node3D).rotation.z = t * 0.5
			(node.get_node("swirl") as Node3D).rotation.z = -t * 4.0
			node.position.z = -0.2
		Proto.K_SIGN:
			var hint := int(a[0])
			var lbl := node.get_node("label") as Label3D
			if lbl.text == "": lbl.text = Items.HINTS[clampi(hint, 0, Items.HINTS.size() - 1)]
			var bub := node.get_node("bubble") as Label3D
			bub.visible = a[1] > 0.5
			if bub.visible:
				bub.text = Items.HINT_LONG[clampi(hint, 0, Items.HINT_LONG.size() - 1)]
				bub.position.y = 2.3 + sin(t * 3.0) * 0.08
		Proto.K_FLYCOIN:
			node.position.z = 0.2

func boss_pos() -> Vector3:
	for uid in kinds:
		var k: int = kinds[uid]
		if k >= Proto.K_BOSS and k < Proto.K_PICKUP: return (nodes[uid] as Node3D).position
	return Vector3.INF

func light_points(_w: World) -> Array:
	return lights
