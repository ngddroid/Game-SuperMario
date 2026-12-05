class_name Fx
extends Node3D
## Particles (two MultiMeshes fed directly with buffers built in Kotlin) + small effect helpers.

var mm_a: MultiMesh
var mm_b: MultiMesh

func setup() -> void:
	mm_a = _mm(Mats.particle)
	mm_b = _mm(Mats.particle_add)

func _mm(mat: Material) -> MultiMesh:
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.use_colors = true
	mm.use_custom_data = true
	var q := QuadMesh.new(); q.size = Vector2(1, 1)
	mm.mesh = q
	mm.instance_count = Proto.PCAP
	mm.visible_instance_count = 0
	var mi := MultiMeshInstance3D.new()
	mi.multimesh = mm
	mi.material_override = mat
	mi.custom_aabb = AABB(Vector3(-10000, -10000, -10000), Vector3(20000, 20000, 20000))
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(mi)
	return mm

func apply(pa: PackedFloat32Array, pb: PackedFloat32Array, na: int, nb: int) -> void:
	if pa.size() == Proto.PCAP * 20:
		mm_a.buffer = pa
		mm_a.visible_instance_count = na
	if pb.size() == Proto.PCAP * 20:
		mm_b.buffer = pb
		mm_b.visible_instance_count = nb

static func glow_sprite(col: Color, size: float) -> MeshInstance3D:
	var mi := MeshInstance3D.new()
	var q := QuadMesh.new(); q.size = Vector2(1, 1)
	mi.mesh = q
	var m := Mats.glow.duplicate() as ShaderMaterial
	m.set_shader_parameter("tint", col)
	mi.material_override = m
	mi.scale = Vector3.ONE * size
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	return mi

static var _shadow_shader: Shader
static func shadow_disc() -> MeshInstance3D:
	if _shadow_shader == null:
		_shadow_shader = load("res://shaders/shadow.gdshader")
	var m := ShaderMaterial.new()
	m.shader = _shadow_shader
	m.render_priority = 1
	var mi := MeshInstance3D.new()
	var p := PlaneMesh.new(); p.size = Vector2(1.05, 0.9)
	mi.mesh = p
	mi.material_override = m
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	return mi
