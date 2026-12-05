// Spinning gold coin (instanced). The spin happens here, so thousands of coins cost no CPU.
shader_type spatial;
render_mode unshaded, cull_back, depth_draw_opaque;
#include "res://shaders/toon.gdshaderinc"
varying vec3 wn;
varying vec3 wp;
void vertex() {
	vec3 w0 = (MODEL_MATRIX * vec4(0.0, 0.0, 0.0, 1.0)).xyz;
	float a = TIME * 3.0 + w0.x * 0.35;
	float ca = cos(a); float sa = sin(a);
	VERTEX = vec3(VERTEX.x * ca + VERTEX.z * sa, VERTEX.y, -VERTEX.x * sa + VERTEX.z * ca);
	NORMAL = vec3(NORMAL.x * ca + NORMAL.z * sa, NORMAL.y, -NORMAL.x * sa + NORMAL.z * ca);
	VERTEX.y += sin(TIME * 2.2 + w0.x * 0.9) * 0.04;
	wn = (MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz;
	wp = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}
void fragment() {
	vec3 n = safe_norm(wn);
	vec3 c = toon_light(COLOR.rgb, n, wp, CAMERA_POSITION_WORLD, 1.0 - COLOR.a);
	vec3 v = safe_norm(CAMERA_POSITION_WORLD - wp);
	float sp = max(0.0, dot(reflect(-safe_norm(sun_dir), n), v));
	float spec = sp > 0.0 ? pow(sp, 18.0) : 0.0;
	c += vec3(1.0, 0.95, 0.75) * spec * 0.7;
	c = max(c, COLOR.rgb * 0.55);
	ALBEDO = toon_fog(c, wp, CAMERA_POSITION_WORLD);
}
