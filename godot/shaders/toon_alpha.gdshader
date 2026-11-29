// Translucent toon (ghost run, Gloomling phase-out, glassy crystal blocks, ice).
shader_type spatial;
render_mode unshaded, cull_back, depth_draw_opaque, blend_mix;
#include "res://shaders/toon.gdshaderinc"

instance uniform vec4 tint : source_color = vec4(1.0, 1.0, 1.0, 0.5);
instance uniform float flash = 0.0;
uniform float fresnel_alpha = 0.5;

varying vec3 wn;
varying vec3 wp;

void vertex() {
	wn = (MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz;
	wp = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	vec3 n = normalize(wn);
	vec3 base = COLOR.rgb * tint.rgb;
	float em = 1.0 - COLOR.a;
	vec3 c = toon_light(base, n, wp, CAMERA_POSITION_WORLD, em);
	c = mix(c, vec3(1.0), flash);
	float fres = 1.0 - clamp(dot(n, normalize(CAMERA_POSITION_WORLD - wp)), 0.0, 1.0);
	ALBEDO = toon_fog(c, wp, CAMERA_POSITION_WORLD);
	ALPHA = clamp(tint.a + fres * fresnel_alpha, 0.0, 1.0);
}
