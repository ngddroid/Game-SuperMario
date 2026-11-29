// Water volume: waving surface (UV.y = 1 on surface vertices), fresnel tint, caustic shimmer, foam line.
shader_type spatial;
render_mode unshaded, cull_back, depth_draw_never, blend_mix;
#include "res://shaders/toon.gdshaderinc"
uniform vec3 water_col : source_color = vec3(0.24, 0.62, 0.88);

varying vec3 wp;
varying float surf;
varying float wn_y;

uniform sampler2D noise_tex : filter_linear_mipmap, repeat_enable;
float vnoise(vec2 p) { return texture(noise_tex, p * 0.0625).r; }

void vertex() {
	surf = step(0.999, UV.y);
	wn_y = NORMAL.y;
	vec3 w = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	VERTEX.y += surf * (sin(w.x * 1.6 + TIME * 2.0) * 0.06 + sin(w.x * 3.7 - TIME * 1.3 + w.z) * 0.03);
	wp = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	float depth = clamp(1.0 - UV.y, 0.0, 1.0);
	vec3 c = mix(water_col * 1.25, water_col * 0.55, depth * 0.8);
	float ca = vnoise(wp.xy * 2.2 + vec2(TIME * 0.4, TIME * 0.25)) * vnoise(wp.xy * 3.1 - vec2(TIME * 0.3, 0.0));
	c += vec3(0.55, 0.85, 1.0) * smoothstep(0.32, 0.5, ca) * 0.35 * (1.0 - depth);
	float foam = smoothstep(0.985, 1.0, UV.y) * (0.6 + 0.4 * abs(wn_y));
	c = mix(c, vec3(0.92, 0.98, 1.0), foam * 0.8);
	c *= dark_mask(wp);
	ALBEDO = toon_fog(c, wp, CAMERA_POSITION_WORLD);
	ALPHA = mix(0.58, 0.82, depth) + foam * 0.2;
}
