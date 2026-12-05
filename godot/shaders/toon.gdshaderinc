// Shared toon lighting for Lantern Leap 3D (unshaded materials, light computed here: one cheap pass on Mali).
uniform vec3 sun_dir = vec3(-0.45, 0.78, 0.45);
uniform vec3 key_col : source_color = vec3(1.0, 0.96, 0.88);
uniform vec3 fill_col : source_color = vec3(0.58, 0.64, 0.86);
uniform vec3 rim_col : source_color = vec3(1.0, 0.94, 0.78);
uniform float rim_amt = 0.32;
uniform vec3 fog_col : source_color = vec3(0.74, 0.86, 1.0);
uniform vec3 haze_warm : source_color = vec3(0.98, 0.9, 0.8);   // haze on the sun side of the view
uniform float fog_near = 24.0;
uniform float fog_far = 150.0;
uniform float fog_max = 0.92;
uniform float edge_dark = 0.30;
// darkness levels: light pool around Rufi (radius 0 = off)
uniform vec3 dark_center = vec3(0.0);
uniform float dark_radius = 0.0;

vec3 safe_norm(vec3 v) {
	float l = length(v);
	return l > 0.0001 ? v / l : vec3(0.0, 1.0, 0.0);
}

vec3 toon_light(vec3 base, vec3 n, vec3 wp, vec3 cam, float emissive) {
	float ndl = dot(n, safe_norm(sun_dir));
	float lt = smoothstep(-0.12, 0.38, ndl);
	vec3 light = mix(fill_col, key_col, lt);
	float sky = n.y * 0.5 + 0.5;
	vec3 c = base * (light + 0.08 * sky);
	vec3 v = safe_norm(cam - wp);
	float fres = 1.0 - clamp(dot(n, v), 0.0, 1.0);
	c += rim_col * (fres * fres * fres) * rim_amt * (0.3 + 0.7 * lt);
	c *= 1.0 - edge_dark * smoothstep(0.6, 0.96, fres);
	c = mix(c, base * 1.3 + vec3(0.12), emissive);
	return c;
}

vec3 toon_fog(vec3 c, vec3 wp, vec3 cam) {
	float d = length(cam - wp);
	float f = clamp((d - fog_near) / (fog_far - fog_near), 0.0, 1.0);
	f = f * f * (3.0 - 2.0 * f) * fog_max;
	// aerial perspective: distant colours lose saturation before they melt into the haze
	float l = dot(c, vec3(0.299, 0.587, 0.114));
	c = mix(c, vec3(l), clamp(f * 1.5, 0.0, 0.4));
	// two-tone haze: warmer toward the sun (right of the view), cooler away from it
	float sunward = clamp((wp.x - cam.x) / max(d, 1.0) * 1.8 + 0.5, 0.0, 1.0);
	return mix(c, mix(fog_col, haze_warm, sunward * 0.6), f);
}

float dark_mask(vec3 wp) {
	if (dark_radius <= 0.0) return 1.0;
	float d = length(wp.xy - dark_center.xy);
	return mix(1.0, 0.08, smoothstep(dark_radius * 0.55, dark_radius, d));
}
