class_name Emotes
## Victory poses (F4) performed at the Sky Lantern shrine and in the showroom. t = seconds since the win.

const ALL := ["cheer", "wave", "dance", "flip", "bow", "spin"]

## Returns Vector4(armA, armB, legA, legB).
static func pose(e: String, t: float) -> Vector4:
	match e:
		"wave": return Vector4(-2.7 + sin(t * 10.0) * 0.45, 0.15, 0.0, 0.0)
		"dance": return Vector4(-2.2 + sin(t * 8.0) * 0.9, -2.2 - sin(t * 8.0) * 0.9, sin(t * 8.0) * 0.5, -sin(t * 8.0) * 0.5)
		"flip": return Vector4(-2.8, -2.8, 0.6, 0.6)
		"bow": return Vector4(0.9, 0.9, 0.1, -0.1)
		"spin": return Vector4(-1.6, -1.6, 0.3, -0.3)
	return Vector4(-2.6 + sin(t * 12.0) * 0.5, -2.3, 0.0, 0.0)

static func yaw(e: String, t: float) -> float:
	match e:
		"spin": return t * 9.0
		"dance": return sin(t * 4.0) * 0.6
		"flip": return 0.0
	return 0.0
