// Camera-facing particle billboards drawn from the Kotlin particle sim (MultiMesh, one draw per blend mode).
// INSTANCE_CUSTOM = (kind, rotation, life 0..1, 0). Shapes are drawn in the shader (no textures).
shader_type spatial;
render_mode unshaded, cull_disabled, depth_draw_never, blend_add, fog_disabled;

uniform vec3 fog_col : source_color = vec3(0.74, 0.86, 1.0);
varying vec4 cust;
varying vec4 col;

void vertex() {
	cust = INSTANCE_CUSTOM;
	col = COLOR;
	float size = length(MODEL_MATRIX[0].xyz);
	float rot = cust.y;
	float k = cust.x;
	vec2 q = VERTEX.xy;
	if (k > 8.5 && k < 9.5) { q.x *= 0.12; q.y *= 1.6; rot = 0.12; } // rain streak
	if (k > 13.5) { q.x *= 0.35; q.y *= 1.4; }                          // streak
	float cr = cos(rot); float sr = sin(rot);
	q = vec2(q.x * cr - q.y * sr, q.x * sr + q.y * cr) * size;
	vec3 center = MODEL_MATRIX[3].xyz;
	vec3 right = INV_VIEW_MATRIX[0].xyz;
	vec3 up = INV_VIEW_MATRIX[1].xyz;
	vec3 wpos = center + right * q.x + up * q.y;
	POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(wpos, 1.0);
}

float star(vec2 p, float n, float sharp) {
	float a = atan(p.y, p.x);
	float r = length(p);
	float s = 0.5 + 0.5 * cos(a * n);
	return smoothstep(0.5, 0.44, r / mix(0.45, 1.0, s > 0.0 ? pow(s, sharp) : 0.0));
}

void fragment() {
	vec2 p = UV * 2.0 - 1.0;
	float k = cust.x;
	float r = length(p);
	float a = 0.0;
	vec3 c = col.rgb;
	if (k < 0.5) { a = smoothstep(1.0, 0.35, r) * 0.85; c *= 0.92 + 0.1 * (1.0 - r); }            // dust
	else if (k < 1.5) { a = star(p, 4.0, 3.0) + smoothstep(0.5, 0.0, r) * 0.6; }                  // sparkle
	else if (k < 2.5) { a = smoothstep(0.08, 0.0, abs(r - 0.82)) * 0.95; }                         // ring
	else if (k < 3.5) { float d = max(0.0, 1.0 - r); a = d > 0.0 ? pow(d, 2.2) : 0.0; }                                         // glow
	else if (k < 4.5) { a = smoothstep(1.0, 0.25, r) * 0.8; }                                      // smoke
	else if (k < 5.5) { vec2 q = abs(p); a = step(max(q.x, q.y * 1.2), 0.75); c *= 0.85 + 0.3 * step(p.y, 0.0); } // chunk
	else if (k < 6.5) { vec2 q = abs(p); a = step(q.x, 0.55) * step(q.y, 0.95); }                  // confetti
	else if (k < 7.5) { vec2 q = vec2(p.x * 1.8, p.y); a = step(length(q), 0.95) * step(abs(p.x) + 0.0, 0.6); c *= 0.9 + 0.2 * step(0.0, p.x); } // leaf
	else if (k < 8.5) { a = smoothstep(1.0, 0.55, r); }                                            // snow
	else if (k < 9.5) { a = smoothstep(1.0, 0.0, abs(p.x)) * 0.7; }                                // rain
	else if (k < 10.5) { a = smoothstep(0.12, 0.0, abs(r - 0.8)) + smoothstep(0.35, 0.0, length(p - vec2(-0.3, 0.35))) * 0.8; } // bubble
	else if (k < 11.5) { float d = max(0.0, 1.0 - r); a = d > 0.0 ? pow(d, 1.6) : 0.0; }                                        // ember
	else if (k < 12.5) { a = star(p, 5.0, 2.0); }                                                  // star
	else if (k < 13.5) { a = step(length(vec2(p.x * 1.15, p.y)), 0.9); c = mix(vec3(1.0, 0.82, 0.25), vec3(1.0, 0.95, 0.55), step(0.0, p.y + p.x * 0.3)); } // coin pop
	else { a = smoothstep(1.0, 0.0, abs(p.x)) * smoothstep(1.0, 0.3, abs(p.y)); }                   // streak
	if (a < 0.01) discard;
	ALBEDO = c;
	ALPHA = a * col.a;
}
