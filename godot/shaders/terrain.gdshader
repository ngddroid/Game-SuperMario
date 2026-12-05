// Playfield terrain: vertex colour (from the Kotlin mesher) + procedural strata, pebbles and grass grain.
// COLOR.a encodes the material: 1.0 soil, 0.5 cap (grass/snow/sand/frosting), 0.25 stone.
shader_type spatial;
render_mode unshaded, cull_back, depth_draw_opaque;
#include "res://shaders/toon.gdshaderinc"

uniform vec3 strata_col : source_color = vec3(0.35, 0.22, 0.15);
uniform float strata_amt = 0.22;
uniform vec3 speck_col : source_color = vec3(0.85, 0.78, 0.66);
uniform float speck_amt = 0.35;
uniform vec3 glow_col : source_color = vec3(1.0, 0.45, 0.1);
uniform float glow_amt = 0.0;   // volcano cracks / crystal veins
uniform float cap_grain = 0.10;
uniform float tile_seams = 0.0; // clockwork plates

uniform sampler2D noise_tex : filter_linear_mipmap, repeat_enable;

varying vec3 wn;
varying vec3 wp;

void vertex() {
	wn = (MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz;
	wp = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	vec3 n = safe_norm(wn);
	vec3 base = COLOR.rgb;
	float mat = COLOR.a;
	float em = 0.0;
	// planar coordinates: front faces use xy, tops use xz, sides use zy
	vec2 uv = abs(n.y) > 0.6 ? wp.xz : (abs(n.x) > 0.6 ? wp.zy : wp.xy);
	vec3 nz = texture(noise_tex, uv * 0.125).rgb;          // 8 tiles per repeat: blobs, grain, pebbles
	if (mat > 0.75) {
		// soil: wavy strata + pebbles
		float wave = texture(noise_tex, vec2(uv.x * 0.04, 0.37)).r * 0.9;
		float s = smoothstep(0.42, 0.5, abs(fract((uv.y + wave) * 1.35) - 0.5));
		base = mix(base, strata_col, s * strata_amt);
		vec3 nz2 = texture(noise_tex, uv * 0.23 + vec2(0.37, 0.11)).rgb;
		float peb = smoothstep(0.7, 0.82, nz2.b) * step(0.45, nz.r);
		base = mix(base, speck_col, peb * speck_amt);
		base *= 0.92 + 0.16 * nz.r;
		// value hierarchy: the cliff face sits a step below the walkable cap (less saturated, a touch darker)
		base = mix(base, vec3(dot(base, vec3(0.299, 0.587, 0.114))), 0.14) * 0.93;
		float crack = smoothstep(0.03, 0.0, abs(nz.r - 0.5)) * (0.55 + 0.45 * nz.g);
		base = mix(base, glow_col, crack * glow_amt);
		if (tile_seams > 0.0) {
			// clockwork: riveted 2x2 plates instead of plain earth
			vec2 q = fract(uv * 0.5);
			vec2 e = abs(q - 0.5);
			base *= 1.0 - smoothstep(0.465, 0.49, max(e.x, e.y)) * 0.38 * tile_seams;
			float rv = smoothstep(0.03, 0.018, length(e - vec2(0.41)));
			base = mix(base, base * 1.35 + vec3(0.06), rv * tile_seams);
		}
		em = crack * glow_amt;
	} else if (mat > 0.35) {
		// cap: fine grain + soft brighter tips
		float g = texture(noise_tex, uv * 0.9).g * 0.6 + nz.g * 0.4;
		base *= 1.0 - cap_grain + 2.0 * cap_grain * g;
	} else {
		// stone: subtle mottling + seams
		base *= 0.9 + 0.18 * nz.r;
		float seam = tile_seams * smoothstep(0.46, 0.5, abs(fract(uv.x * 2.0) - 0.5));
		base *= 1.0 - seam * 0.3;
	}
	vec3 c = toon_light(base, n, wp, CAMERA_POSITION_WORLD, em);
	c *= mix(dark_mask(wp), 1.0, em);
	ALBEDO = toon_fog(c, wp, CAMERA_POSITION_WORLD);
}
