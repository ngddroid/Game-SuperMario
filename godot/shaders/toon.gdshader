shader_type spatial;
render_mode unshaded, cull_back, depth_draw_opaque;
#include "res://shaders/toon.gdshaderinc"

instance uniform vec4 tint : source_color = vec4(1.0);
instance uniform float flash = 0.0;

varying vec3 wn;
varying vec3 wp;

void vertex() {
	wn = (MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz;
	wp = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	vec3 base = COLOR.rgb * tint.rgb;
	float em = 1.0 - COLOR.a;
	vec3 c = toon_light(base, normalize(wn), wp, CAMERA_POSITION_WORLD, em);
	c = mix(c, vec3(1.0, 0.96, 0.92), flash);
	c *= mix(dark_mask(wp), 1.0, em);
	ALBEDO = toon_fog(c, wp, CAMERA_POSITION_WORLD);
}
