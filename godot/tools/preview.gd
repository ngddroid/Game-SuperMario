extends Node3D
## Desktop preview (not exported): renders recorded frames of a level to PNG so visuals can be tuned on the Mac.
## Usage: Godot --path godot res://tools/preview.tscn -- level=1 frames=0,40,80 out=/abs/dir
## Data comes from the Kotlin unit test GodotPreviewExport (godot/tools/testdata/L<n>.blob / .frames).

var world: World
var frames: Array = []
var want: Array = []
var out_dir := "/tmp"
var level := 1
var idx := 0
var wait := 0
var vista := ""   # vista mode: render the realm scenery only (Home / level-map backgrounds), saved to this file

func _ready() -> void:
	for a in OS.get_cmdline_user_args():
		var kv := (a as String).split("=")
		if kv.size() != 2: continue
		match kv[0]:
			"level": level = int(kv[1])
			"frames": for f in kv[1].split(","): want.append(int(f))
			"out": out_dir = kv[1]
			"vista": vista = kv[1]
	Mats.init()
	world = World.new()
	add_child(world)
	var blob := FileAccess.get_file_as_bytes("res://tools/testdata/L%d.blob" % level)
	var d: Dictionary = bytes_to_var(blob)
	var t0 := Time.get_ticks_msec()
	world.build(d)
	print("built level ", level, " in ", Time.get_ticks_msec() - t0, " ms")
	var fa := FileAccess.open("res://tools/testdata/L%d.frames" % level, FileAccess.READ)
	var n := fa.get_32(); var snap := fa.get_32(); var pc := fa.get_32()
	for i in range(n):
		var s := fa.get_buffer(snap * 4).to_float32_array()
		var pa := fa.get_buffer(pc * 4).to_float32_array()
		var pb := fa.get_buffer(pc * 4).to_float32_array()
		frames.append([s, pa, pb])
	if want.is_empty(): want = [0]

func _process(_dt: float) -> void:
	if vista != "":
		_vista()
		return
	if idx >= want.size():
		get_tree().quit()
		return
	var f: Array = frames[clampi(want[idx], 0, frames.size() - 1)]
	world.apply(f[0], f[1], f[2])
	wait += 1
	if wait < 4: return
	wait = 0
	var img := get_viewport().get_texture().get_image()
	var path := "%s/L%d_f%d.png" % [out_dir, level, want[idx]]
	img.save_png(path)
	print("saved ", path)
	idx += 1

func _vista() -> void:
	var f: Array = frames[0]
	world.apply(f[0], f[1], f[2])
	world.player.visible = false
	world.shadow.visible = false
	world.ents.visible = false
	world.fx.visible = false
	world.overlay.visible = false
	if world.pet: world.pet.visible = false
	for c in world.get_children():
		if c is MultiMeshInstance3D and (c as MultiMeshInstance3D).material_override == Mats.coin: (c as Node3D).visible = false
	var st: PackedFloat32Array = world.d["start"]
	var gx := st[0] + 9.0
	var gy := world.ground_y(gx)
	world._place_camera(gx, gy + 2.6, 10.4, 0.0, 0.0)
	world.sky_quad.scale.x = world.sky_quad.scale.y * 2.6
	wait += 1
	if wait < 6: return
	var img := get_viewport().get_texture().get_image()
	img.save_webp(vista, false, 0.9)
	print("saved ", vista)
	get_tree().quit()
