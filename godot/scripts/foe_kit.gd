class_name FoeKit
## Shared parts that give enemies and bosses character: proper cartoon "villain" eyes (sclera, coloured iris,
## pupil, a shine, and a heavy angry lid slanting toward the middle of the face), glossy highlights and
## patterned shells. Models face +X; +Z is the side nearest the camera.

static func _at(p: Vector3, r := Vector3.ZERO, s := Vector3.ONE) -> Transform3D: return MeshKit.at(p, r, s)

## One eye at p (radius r) on side zs (-1 far, +1 near). lid = skin colour over the top; null lid = wide-eyed.
## Eyes are drawn bigger than the old dots so faces read from the gameplay camera.
const EYE_SCALE := 1.35

static func eye(k: MeshKit, p: Vector3, r0: float, zs: float, lid = null, iris := Color("#FFB42E"), slit := false) -> void:
	var r := r0 * EYE_SCALE
	k.ellipsoid(_at(p), Vector3(r * 0.78, r * 1.12, r), Color("#FDFCF8"), 12, 8, 0.0, Color("#D6D2E2"))
	var front := p + Vector3(r * 0.5, -r * 0.1, zs * r * 0.06)
	k.ellipsoid(_at(front), Vector3(r * 0.34, r * 0.66, r * 0.58), iris, 10, 6, 0.0, iris.darkened(0.4))
	if slit: k.ellipsoid(_at(front + Vector3(r * 0.16, 0, 0)), Vector3(r * 0.2, r * 0.5, r * 0.12), Color(0.06, 0.04, 0.06), 8, 5)
	else: k.ellipsoid(_at(front + Vector3(r * 0.16, -r * 0.04, 0)), Vector3(r * 0.22, r * 0.36, r * 0.32), Color(0.06, 0.04, 0.06), 8, 5)
	k.sphere(front + Vector3(r * 0.32, r * 0.24, zs * r * 0.1), r * 0.13, MeshKit.glow(Color.WHITE, 1.0), 6, 4)
	if lid != null:
		var lc: Color = lid
		# heavy upper lid, tilted down toward the face centre = a scowl that reads from the side camera too
		k.ellipsoid(_at(p + Vector3(r * 0.04, r * 0.12, 0), Vector3(-zs * 0.5, 0, -0.18)), Vector3(r * 0.9, r * 1.18, r * 1.12), lc, 12, 6, 0.52, lc.darkened(0.25))

static func eyes(k: MeshKit, at: Vector3, spread: float, r: float, lid = null, iris := Color("#FFB42E"), slit := false) -> void:
	for zs in [-1.0, 1.0]: eye(k, at + Vector3(0, 0, zs * spread), r, zs, lid, iris, slit)

## Glowing eyes (spirits, golems, bosses): a bright core, a darker ring and a squint lid.
static func glow_eyes(k: MeshKit, at: Vector3, spread: float, r0: float, col: Color, lid = null) -> void:
	var r := r0 * EYE_SCALE
	for zs in [-1.0, 1.0]:
		var p := at + Vector3(0, 0, zs * spread)
		k.ellipsoid(_at(p), Vector3(r * 0.7, r, r * 0.9), MeshKit.glow(col, 0.95), 10, 6)
		k.ellipsoid(_at(p + Vector3(r * 0.35, 0, 0)), Vector3(r * 0.4, r * 0.55, r * 0.5), MeshKit.glow(col.lerp(Color.WHITE, 0.6), 1.0), 8, 5)
		if lid != null:
			var lc: Color = lid
			k.ellipsoid(_at(p + Vector3(0, r * 0.2, 0), Vector3(-zs * 0.5, 0, -0.15)), Vector3(r * 0.85, r * 1.1, r * 1.05), lc, 10, 5, 0.55, lc.darkened(0.2))

## A soft specular streak on a glossy shell / bomb / pod.
static func gloss(k: MeshKit, p: Vector3, size: Vector3, tilt := 0.0) -> void:
	k.ellipsoid(_at(p, Vector3(0, 0, tilt)), size, MeshKit.glow(Color(1, 1, 1), 0.55), 10, 5)

## Unit-sphere point → is it inside one of these spot directions (dot threshold)?
static func spot(u: Vector3, dirs: Array, size: float) -> bool:
	for d in dirs:
		if u.normalized().dot((d as Vector3).normalized()) > 1.0 - size: return true
	return false
