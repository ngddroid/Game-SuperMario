// Lava: bright flowing crust with glowing cracks and bubbling surface (UV.y = 1 on surface vertices).
shader_type spatial;
render_mode unshaded, cull_back, depth_draw_opaque;
#include "res://shaders/toon.gdshaderinc"
varying vec3 wp;
uniform sampler2D noise_tex : filter_linear_mipmap, repeat_enable;
float vnoise(vec2 p) { return texture(noise_tex, p * 0.0625).r; }
void vertex() {
	vec3 w = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	VERTEX.y += UV.y * sin(w.x * 1.2 + TIME * 1.4) * 0.05;
	wp = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}
void fragment() {
	vec2 p = wp.xy * 1.3 + vec2(TIME * 0.18, -TIME * 0.05);
	float n = vnoise(p) * 0.6 + vnoise(p * 2.7) * 0.4;
	vec3 hot = vec3(1.0, 0.82, 0.3); vec3 mid = vec3(1.0, 0.38, 0.08); vec3 crust = vec3(0.45, 0.08, 0.05);
	vec3 c = mix(crust, mid, smoothstep(0.35, 0.6, n));
	c = mix(c, hot, smoothstep(0.62, 0.8, n));
	c += hot * smoothstep(0.9, 1.0, UV.y) * 0.6;
	ALBEDO = toon_fog(c, wp, CAMERA_POSITION_WORLD);
}
