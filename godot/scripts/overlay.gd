class_name Overlay
extends CanvasLayer
## Full-screen 2D overlay drawn over the 3D view: vignette, hurt flash, darkness levels.

var rect: ColorRect
var mat: ShaderMaterial
var filter_rect: ColorRect
var filter_mat: ShaderMaterial
var dark_level := false
var night := false

func setup(d: Dictionary) -> void:
	layer = 1
	rect = ColorRect.new()
	rect.set_anchors_preset(Control.PRESET_FULL_RECT)
	rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
	mat = ShaderMaterial.new()
	mat.shader = load("res://shaders/overlay.gdshader")
	rect.material = mat
	add_child(rect)
	filter_rect = ColorRect.new()
	filter_rect.set_anchors_preset(Control.PRESET_FULL_RECT)
	filter_rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
	filter_mat = ShaderMaterial.new()
	filter_mat.shader = load("res://shaders/photo_filter.gdshader")
	filter_rect.material = filter_mat
	filter_rect.visible = false
	add_child(filter_rect)
	dark_level = d["dark"]
	night = d["night"]
	mat.set_shader_parameter("vignette", 0.5 if night else 0.3)

func apply(world: World, s: PackedFloat32Array) -> void:
	var vp := world.get_viewport().get_visible_rect().size
	mat.set_shader_parameter("aspect", vp.x / maxf(vp.y, 1.0))
	var hurt := clampf(s[Proto.H_HURT], 0.0, 0.6)
	mat.set_shader_parameter("hurt", Color(1.0, 0.22, 0.2, hurt * 0.55))
	var rad := s[Proto.H_DARK]
	if rad > 0.0:
		mat.set_shader_parameter("dark", 1.0)
		var vh := s[Proto.H_VIEWH]
		var p := world.cam.unproject_position(Vector3(s[Proto.H_LIGHTX], s[Proto.H_LIGHTY], 0.0))
		mat.set_shader_parameter("light0", Vector3(p.x / vp.x, p.y / vp.y, rad / vh))
		var ls := world.ents.light_points(world)
		var arr: Array[Vector3] = []
		for l in ls:
			var sp := world.cam.unproject_position(Vector3(l.x, l.y, 0.0))
			arr.append(Vector3(sp.x / vp.x, sp.y / vp.y, l.z / vh))
			if arr.size() >= 8: break
		while arr.size() < 8: arr.append(Vector3.ZERO)
		mat.set_shader_parameter("lights", arr)
		mat.set_shader_parameter("light_count", mini(ls.size(), 8))
	else:
		mat.set_shader_parameter("dark", 0.0)

func set_photo_filter(mode: int) -> void:
	filter_rect.visible = mode > 0
	filter_mat.set_shader_parameter("mode", mode)

func set_bars(k: float) -> void:
	mat.set_shader_parameter("bars", k * 0.11)
