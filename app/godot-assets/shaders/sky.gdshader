// Sky on a big quad parented to the camera just inside the far plane: gradient, sun or moon with glow, rays, stars, aurora.
shader_type spatial;
render_mode unshaded, cull_disabled, depth_draw_never, fog_disabled;

uniform vec3 top_col : source_color = vec3(0.37, 0.72, 0.96);
uniform vec3 bottom_col : source_color = vec3(0.84, 0.94, 1.0);
uniform vec3 sun_col : source_color = vec3(1.0, 0.96, 0.78);
uniform vec2 sun_pos = vec2(0.78, 0.76);
uniform float night = 0.0;
uniform float stars = 0.0;
uniform float aurora = 0.0;
uniform float scroll = 0.0;

float h21(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }

void fragment() {
	vec2 uv = SCREEN_UV;
	uv.y = 1.0 - uv.y;
	float t = smoothstep(0.0, 1.0, uv.y);
	vec3 c = mix(bottom_col, top_col, t);
	float aspect = VIEWPORT_SIZE.x / VIEWPORT_SIZE.y;
	vec2 d = (uv - sun_pos) * vec2(aspect, 1.0);
	float r = length(d);
	float disc = smoothstep(0.075, 0.068, r);
	float glow = exp(-r * 6.0) * 0.55 + exp(-r * 18.0) * 0.4;
	c += sun_col * glow * (night > 0.5 ? 0.35 : 1.0);
	c = mix(c, mix(sun_col, vec3(1.0), 0.55), disc * (night > 0.5 ? 0.95 : 0.9));
	if (night > 0.5) {
		// crescent: cut a disc
		float cut = smoothstep(0.07, 0.064, length(d - vec2(0.028, 0.018)));
		c = mix(c, mix(bottom_col, top_col, t), cut * disc);
	} else {
		float ang = atan(d.y, d.x);
		float sr = max(0.0, sin(ang * 9.0 + TIME * 0.05));
		float rays = (sr > 0.0 ? pow(sr, 8.0) : 0.0) * exp(-r * 3.5) * 0.12;
		c += sun_col * rays;
	}
	if (stars > 0.0) {
		vec2 sp = (uv + vec2(scroll * 0.02, 0.0)) * vec2(aspect * 70.0, 70.0);
		vec2 g = floor(sp);
		float s = h21(g);
		vec2 o = vec2(h21(g + 7.1), h21(g + 3.7)) * 0.6 + 0.2;     // jitter inside the cell
		float rr = length(fract(sp) - o);
		float big = step(0.996, s);
		float pt = smoothstep(0.16 + big * 0.12, 0.0, rr) + big * exp(-rr * 9.0) * 0.35;
		float tw = 0.55 + 0.45 * sin(TIME * (1.0 + s * 3.0) + s * 40.0);
		c += vec3(0.9, 0.95, 1.0) * step(0.986, s) * pt * tw * smoothstep(0.25, 0.8, uv.y) * stars;
	}
	if (aurora > 0.0) {
		float band = sin(uv.x * 6.0 + TIME * 0.2 + sin(uv.x * 13.0 + TIME * 0.3)) * 0.06 + 0.72;
		float ab = (uv.y - band) * 14.0;
		float a = exp(-(ab * ab)) * aurora;
		c += mix(vec3(0.3, 1.0, 0.7), vec3(0.6, 0.4, 1.0), uv.x) * a * 0.45;
	}
	ALBEDO = c;
}
