// Additive camera-facing glow sprite (coins, lanterns, gems, portals, wisps). Colour = vertex colour * tint.
shader_type spatial;
render_mode unshaded, cull_disabled, depth_draw_never, blend_add, fog_disabled;
uniform vec4 tint : source_color = vec4(1.0, 0.8, 0.4, 0.6);
uniform float falloff = 2.0;
void vertex() {
	vec3 center = MODEL_MATRIX[3].xyz;
	float sx = length(MODEL_MATRIX[0].xyz); float sy = length(MODEL_MATRIX[1].xyz);
	vec3 wpos = center + INV_VIEW_MATRIX[0].xyz * VERTEX.x * sx + INV_VIEW_MATRIX[1].xyz * VERTEX.y * sy;
	POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(wpos, 1.0);
}
void fragment() {
	float r = length(UV * 2.0 - 1.0);
	float d = max(0.0, 1.0 - r);
	float a = d > 0.0 ? pow(d, falloff) : 0.0;
	if (a < 0.003) discard;
	ALBEDO = tint.rgb * a * tint.a;
}
