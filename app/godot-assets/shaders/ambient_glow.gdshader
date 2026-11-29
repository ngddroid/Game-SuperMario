// Ambient glowing motes (A6): fireflies, rising embers, floating dust. Additive camera-facing quads, GPU animated.
// INSTANCE_CUSTOM = (mode, phase 0..1, speed, range). mode 0 firefly, 1 ember, 2 dust.
shader_type spatial;
render_mode unshaded, cull_disabled, depth_draw_never, blend_add, fog_disabled;
varying vec4 col;
varying float glow;

void vertex() {
	vec4 cu = INSTANCE_CUSTOM;
	float t = TIME * cu.z + cu.y * 61.0;
	vec3 anchor = MODEL_MATRIX[3].xyz;
	float size = length(MODEL_MATRIX[0].xyz);
	vec3 off;
	glow = 1.0;
	if (cu.x < 0.5) {
		off = vec3(sin(t * 0.41) * cu.w, sin(t * 0.67 + 2.0) * 0.7, sin(t * 0.23) * 0.6);
		glow = smoothstep(0.1, 0.9, sin(TIME * 1.6 + cu.y * 50.0) * 0.5 + 0.5);   // slow blink
	} else if (cu.x < 1.5) {
		float h = mod(t * 0.9, cu.w);
		off = vec3(sin(t * 1.3) * 0.4 + h * 0.15, h, cos(t * 0.9) * 0.3);
		glow = smoothstep(cu.w, cu.w * 0.6, h) * (0.7 + 0.3 * sin(TIME * 13.0 + cu.y * 9.0));
	} else {
		off = vec3(sin(t * 0.21) * cu.w, sin(t * 0.17 + 1.0) * 0.8, cos(t * 0.13) * 0.5);
		glow = 0.35 + 0.25 * sin(t * 0.9);
	}
	vec3 right = INV_VIEW_MATRIX[0].xyz;
	vec3 up = INV_VIEW_MATRIX[1].xyz;
	vec3 wpos = anchor + off + (right * VERTEX.x + up * VERTEX.y) * size * (0.75 + 0.25 * glow);
	col = COLOR;
	POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(wpos, 1.0);
}

void fragment() {
	float r = length(UV * 2.0 - 1.0);
	float a = exp(-r * r * 9.0) + smoothstep(0.25, 0.0, r) * 0.6;
	ALBEDO = col.rgb * a * glow * col.a;
}
