// Soft blob shadow on the ground under characters (projected straight down: landing marker too).
shader_type spatial;
render_mode unshaded, cull_disabled, depth_draw_never, blend_mix, fog_disabled;
instance uniform float strength = 1.0;
void fragment() {
	float r = length(UV * 2.0 - 1.0);
	float a = smoothstep(1.0, 0.25, r) * 0.42 * strength;
	if (a < 0.003) discard;
	ALBEDO = vec3(0.05, 0.04, 0.1);
	ALPHA = a;
}
