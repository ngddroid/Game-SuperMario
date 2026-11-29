// Ambient life with wings (A6): butterflies and far bird flocks, animated entirely in the vertex shader.
// INSTANCE_CUSTOM = (mode, phase 0..1, speed, wander range). mode 0 butterfly, 1 bird.
shader_type spatial;
render_mode unshaded, cull_disabled, depth_draw_opaque;
#include "res://shaders/toon.gdshaderinc"
varying vec3 wp;
varying vec3 col;

void vertex() {
	vec4 cu = INSTANCE_CUSTOM;
	float t = TIME * cu.z + cu.y * 37.0;
	vec3 anchor = MODEL_MATRIX[3].xyz;
	float sc = length(MODEL_MATRIX[0].xyz);
	vec3 v = VERTEX;
	vec3 off;
	if (cu.x < 0.5) {
		// butterfly: wings face the camera and fold toward it (classic side-view flap), lazy figure-8 wander
		float fl = sin(TIME * 14.0 + cu.y * 40.0);
		v.z += abs(v.x) * fl * 0.9;
		v.x *= 0.3 + 0.7 * abs(cos(TIME * 7.0 + cu.y * 20.0));
		off = vec3(sin(t * 0.37) * cu.w, sin(t * 0.83 + 1.3) * 0.5 + sin(t * 2.6) * 0.12, sin(t * 0.29 + 0.7) * 0.8);
	} else {
		// bird: V-shaped wings beat, slow drift across the far plane (wraps every 'range' units)
		float fl = sin(TIME * 6.0 + cu.y * 30.0);
		v.y += abs(v.x) * fl * 0.6;
		off = vec3(mod(TIME * cu.z * 2.2 + cu.y * cu.w, cu.w) - cu.w * 0.5, sin(t * 0.5) * 0.6, 0.0);
	}
	vec3 world = anchor + v * sc + off;
	wp = world;
	col = COLOR.rgb;
	POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(world, 1.0);
}

void fragment() {
	vec3 c = col * mix(fill_col, key_col, 0.75) * dark_mask(wp);
	ALBEDO = toon_fog(c, wp, CAMERA_POSITION_WORLD);
}
