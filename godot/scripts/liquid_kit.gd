class_name LiquidKit
extends RefCounted
## Water / lava cells: a front face plus a top surface on surface cells. UV.y = 1 marks surface vertices.

var v := PackedVector3Array()
var n := PackedVector3Array()
var uv := PackedVector2Array()
var idx := PackedInt32Array()
const ZF := 1.05
const ZB := -1.6

func empty() -> bool: return v.is_empty()

func _q(a: Vector3, b: Vector3, c: Vector3, dd: Vector3, nn: Vector3, ua: float, ub: float, uc: float, ud: float) -> void:
	var base := v.size()
	for p in [a, b, c, dd]: v.append(p); n.append(nn)
	uv.append(Vector2(0, ua)); uv.append(Vector2(1, ub)); uv.append(Vector2(1, uc)); uv.append(Vector2(0, ud))
	idx.append(base); idx.append(base + 2); idx.append(base + 1)
	idx.append(base); idx.append(base + 3); idx.append(base + 2)

## depth_top = world y of this column's liquid surface; UV.y fades from 1 at the surface to 0 about 5 tiles down.
func cell(x: int, y: int, surface: bool, lava: bool, depth_top: float = -1.0) -> void:
	var top := y + (0.86 if surface else 1.0)
	var fx := float(x)
	var dt := depth_top if depth_top > 0.0 else top
	var ub := clampf(1.0 - (dt - y) / 5.0, 0.0, 0.92)
	var ut := 1.0 if surface else clampf(1.0 - (dt - top) / 5.0, 0.0, 0.92)
	_q(Vector3(fx, y, ZF), Vector3(fx + 1, y, ZF), Vector3(fx + 1, top, ZF), Vector3(fx, top, ZF), Vector3.BACK, ub, ub, ut, ut)
	if surface:
		_q(Vector3(fx, top, ZF), Vector3(fx + 1, top, ZF), Vector3(fx + 1, top, ZB), Vector3(fx, top, ZB), Vector3.UP, 1.0, 1.0, 1.0, 1.0)

func commit() -> ArrayMesh:
	var arr := []
	arr.resize(Mesh.ARRAY_MAX)
	arr[Mesh.ARRAY_VERTEX] = v; arr[Mesh.ARRAY_NORMAL] = n; arr[Mesh.ARRAY_TEX_UV] = uv; arr[Mesh.ARRAY_INDEX] = idx
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arr)
	return m
