// Toon foliage that sways in the wind. Sway grows with local height (VERTEX.y) and COLOR.a stays 1 (no glow).
shader_type spatial;
render_mode unshaded, cull_disabled, depth_draw_opaque;
#include "res://shaders/toon.gdshaderinc"
uniform float wind = 0.0;
uniform float sway = 0.08;
varying vec3 wn;
varying vec3 wp;
void vertex() {
	vec3 w0 = (MODEL_MATRIX * vec4(0.0, 0.0, 0.0, 1.0)).xyz;
	float k = max(VERTEX.y, 0.0);
	float s = sin(TIME * 1.7 + w0.x * 0.7 + w0.z * 0.3) * sway + wind * 0.04;
	VERTEX.x += s * k * k;
	wn = (MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz;
	wp = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}
void fragment() {
	vec3 n = normalize(wn);
	if (!FRONT_FACING) n = -n;
	vec3 c = toon_light(COLOR.rgb, n, wp, CAMERA_POSITION_WORLD, 1.0 - COLOR.a);
	c *= dark_mask(wp);
	ALBEDO = toon_fog(c, wp, CAMERA_POSITION_WORLD);
}
