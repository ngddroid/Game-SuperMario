extends Node3D
## Close-up model sheet: all enemies (row 1), bosses (rows 2-3), items/objects (row 4). Renders to PNG and quits.
func _ready() -> void:
	Mats.init()
	var pal := {"sky_top": Color(0.55, 0.75, 1), "sky_bottom": Color(0.9, 0.95, 1), "far": Color(0.7, 0.8, 0.9), "mid": Color(0.6, 0.75, 0.5), "near": Color(0.4, 0.6, 0.4), "haze": Color(1, 1, 1), "sun": Color(1, 0.96, 0.85), "tint": Color.WHITE, "water": Color(0.2, 0.6, 0.9)}
	Mats.set_realm({"pal": pal, "realm": 0, "night": false, "stars": false})
	for m in Mats.lit_mats():
		(m as ShaderMaterial).set_shader_parameter("fog_near", 500.0)
		(m as ShaderMaterial).set_shader_parameter("fog_far", 900.0)
	var page := int(OS.get_cmdline_user_args()[1]) if OS.get_cmdline_user_args().size() > 1 else 0
	var cam := Camera3D.new(); add_child(cam); cam.fov = 40
	if page >= 10 and page < 20:
		# one enemy close up (pages 10..19), seen the way the game shows it (3/4 facing right)
		var e := Enemies.make(page - 9); add_child(e)
		for f in range(40): Enemies.update(e, page - 9, 0, 0, 1.0, [0, 0, 0, 1, 1], 0.3, 0.0)
		cam.position = Vector3(0.35, 0.75, 2.3); cam.look_at(Vector3(0.05, 0.36, 0)); cam.fov = 34
	elif page >= 20 and page < 30:
		var b := Bosses.make(page - 20); add_child(b)
		for f in range(60): Bosses.update(b, 0, 0, 1.0, [0, 0, 0, 0, 1], 0.3)
		cam.position = Vector3(0.8, 1.6, 6.2); cam.look_at(Vector3(0.3, 1.0, 0)); cam.fov = 34
	elif page == 0:
		for i in range(10):
			var e := Enemies.make(i + 1); e.position = Vector3(i * 1.3, 0, 0); add_child(e)
			Enemies.update(e, i + 1, i * 1.3, 0, 1.0, [0, 0, 0, 1, 1], 0.3, 0.0)
		cam.position = Vector3(5.85, 1.1, 5.2); cam.look_at(Vector3(5.85, 0.35, 0))
	elif page == 1:
		for i in range(10):
			var b := Bosses.make(i); add_child(b)
			Bosses.update(b, (i % 5) * 3.4, -(i / 5) * 3.2, 1.0, [0, 0, 0, 0, 1], 0.3)
		cam.position = Vector3(6.8, 1.2, 15.0); cam.look_at(Vector3(6.8, -0.6, 0))
	else:
		var items := [Items.pickup(2), Items.pickup(3), Items.pickup(4), Items.pickup(5), Items.pickup(6), Items.spring(), Items.saw(), Items.checkpoint(), Items.gem(), Items.portal(), Items.sign(), Items.shrine()]
		for i in range(items.size()):
			var n: Node3D = items[i]; n.position = Vector3(i * 1.5, 0, 0); add_child(n)
		cam.position = Vector3(8.25, 2.0, 9.0); cam.look_at(Vector3(8.25, 0.6, 0))
	for f in range(4): await RenderingServer.frame_post_draw
	get_viewport().get_texture().get_image().save_png(OS.get_cmdline_user_args()[0])
	get_tree().quit()
