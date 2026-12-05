extends Node3D
## Entry point of the Godot rendering layer. Kotlin owns the game; this node builds and draws it.

var bridge: Object = null
var world: World
var playing := false
var showroom: Showroom

func _ready() -> void:
	var t0 := Time.get_ticks_msec()
	Mats.init()
	var t1 := Time.get_ticks_msec()
	world = World.new()
	add_child(world)
	get_viewport().size_changed.connect(_on_resize)
	if Engine.has_singleton("LanternBridge"):
		bridge = Engine.get_singleton("LanternBridge")
		bridge.connect("command", _on_command)
		_on_resize()
		bridge.log("godot boot: mats %d ms, ready at %d ms after engine start" % [t1 - t0, Time.get_ticks_msec()])
		_warmup()

## Draw every material once at boot (behind the menus) so the GPU compiles shaders now, not mid-level.
func _warmup() -> void:
	var cam := Camera3D.new(); cam.position = Vector3(0, 0, 6); add_child(cam); cam.current = true
	var holder := Node3D.new(); add_child(holder)
	var mats: Array = [Mats.toon, Mats.toon_static, Mats.toon_alpha, Mats.terrain, Mats.sky, Mats.particle, Mats.particle_add, Mats.water, Mats.lava, Mats.glow, Mats.foliage, Mats.coin]
	for i in range(mats.size()):
		var mi := MeshInstance3D.new()
		var k := MeshKit.new(); k.sphere(Vector3.ZERO, 0.5, Color(1, 1, 1, 0.9), 6, 4)
		mi.mesh = k.commit(); mi.material_override = mats[i]; mi.position = Vector3(i * 0.3 - 1.5, 0, 0)
		holder.add_child(mi)
	var mm := MultiMesh.new(); mm.transform_format = MultiMesh.TRANSFORM_3D; mm.use_colors = true; mm.use_custom_data = true
	mm.mesh = QuadMesh.new(); mm.instance_count = 1
	var mmi := MultiMeshInstance3D.new(); mmi.multimesh = mm; mmi.material_override = Mats.particle; holder.add_child(mmi)
	var t := Time.get_ticks_msec()
	for f in range(3): await get_tree().process_frame
	holder.queue_free(); cam.queue_free()
	bridge.log("shader warm-up %d ms" % (Time.get_ticks_msec() - t))
	bridge.hello(Proto.PROTOCOL)
	_set_idle(true)

func _on_resize() -> void:
	if bridge == null: return
	var s := get_viewport().get_visible_rect().size
	bridge.viewport(int(s.x), int(s.y))

func _on_command(code: int) -> void:
	match code:
		Proto.CMD_START: _start()
		Proto.CMD_END:
			world.clear()
			playing = false
			_set_idle(true)
		Proto.CMD_PHOTO:
			world.bridge = bridge
			world.set_photo(true)
		Proto.CMD_PHOTO_END:
			world.set_photo(false)
		Proto.CMD_SHOWROOM:
			world.clear(); playing = false
			if showroom: remove_child(showroom); showroom.free(); showroom = null
			showroom = Showroom.new(); add_child(showroom); showroom.build(bridge)
			_set_idle(false)
		Proto.CMD_SHOWROOM_END:
			if showroom: remove_child(showroom); showroom.free(); showroom = null
			if not playing: _set_idle(true)

func _start() -> void:
	if showroom: remove_child(showroom); showroom.free(); showroom = null
	var blob: PackedByteArray = bridge.levelBlob()
	if blob.is_empty(): return
	var t0 := Time.get_ticks_msec()
	var d: Dictionary = bytes_to_var(blob)
	world.build(d)
	world.bridge = bridge
	playing = true
	_set_idle(false)
	bridge.log("level %d built in %d ms (%d KB)" % [d["num"], Time.get_ticks_msec() - t0, blob.size() / 1024])
	bridge.levelReady()

func _set_idle(idle: bool) -> void:
	OS.low_processor_usage_mode = idle
	RenderingServer.render_loop_enabled = not idle

var _pf := 0
var _t_bridge := 0
var _t_apply := 0

func _process(delta: float) -> void:
	if showroom != null and bridge != null:
		showroom.apply(bridge.showroomState(), delta)
		return
	if not playing or bridge == null: return
	var t0 := Time.get_ticks_usec()
	var s: PackedFloat32Array = bridge.frame(delta)
	if s.size() < Proto.ENT0 or s[Proto.H_STATE] < 0.0: return
	var pa: PackedFloat32Array = bridge.particlesAlpha()
	var pb: PackedFloat32Array = bridge.particlesAdd()
	var t1 := Time.get_ticks_usec()
	world.apply(s, pa, pb)
	var t2 := Time.get_ticks_usec()
	_t_bridge += t1 - t0; _t_apply += t2 - t1
	_pf += 1
	if _pf >= 180 and OS.is_debug_build() == false and ProjectSettings.get_setting("application/config/perf_log", true):
		bridge.log("perf: draws %d, prims %dk, objs %d, bridge %.2f ms, apply %.2f ms, process %.2f ms" % [
			Performance.get_monitor(Performance.RENDER_TOTAL_DRAW_CALLS_IN_FRAME), Performance.get_monitor(Performance.RENDER_TOTAL_PRIMITIVES_IN_FRAME) / 1000,
			Performance.get_monitor(Performance.RENDER_TOTAL_OBJECTS_IN_FRAME), _t_bridge / 1000.0 / _pf, _t_apply / 1000.0 / _pf, Performance.get_monitor(Performance.TIME_PROCESS) * 1000.0])
		_pf = 0; _t_bridge = 0; _t_apply = 0
