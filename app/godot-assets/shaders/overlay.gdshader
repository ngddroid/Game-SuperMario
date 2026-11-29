// Screen overlay: vignette, hurt flash, lantern-light darkness with extra light pools (checkpoints, gems, shrine).
shader_type canvas_item;
uniform float vignette = 0.32;
uniform vec4 hurt = vec4(1.0, 0.2, 0.2, 0.0);
uniform float dark = 0.0;
uniform vec3 light0 = vec3(0.5, 0.5, 0.3);   // xy = screen uv, z = radius (in screen heights)
uniform vec3 lights[8];
uniform int light_count = 0;
uniform float aspect = 2.2;
uniform vec4 flash = vec4(1.0, 1.0, 1.0, 0.0);
uniform float bars = 0.0;   // cinematic letterbox (boss intro)
void fragment() {
	vec2 uv = SCREEN_UV;
	vec2 c = (uv - 0.5) * vec2(aspect, 1.0);
	float v = smoothstep(0.55, 1.35, length(c)) * vignette;
	vec4 col = vec4(0.0, 0.0, 0.05, v);
	if (dark > 0.0) {
		float lit = 1.0 - smoothstep(light0.z * 0.55, light0.z, length((uv - light0.xy) * vec2(aspect, 1.0)));
		for (int i = 0; i < 8; i++) {
			if (i >= light_count) break;
			vec3 l = lights[i];
			lit = max(lit, 0.85 * (1.0 - smoothstep(l.z * 0.3, l.z, length((uv - l.xy) * vec2(aspect, 1.0)))));
		}
		float a = (1.0 - lit) * 0.9 * dark;
		col = vec4(0.0, 0.0, 0.02, max(col.a, a) + v * (1.0 - a) * 0.0);
	}
	col.rgb = mix(col.rgb, hurt.rgb, hurt.a);
	col.a = max(col.a, hurt.a);
	col.rgb = mix(col.rgb, flash.rgb, flash.a);
	col.a = max(col.a, flash.a);
	if (uv.y < bars || uv.y > 1.0 - bars) col = vec4(0.0, 0.0, 0.0, 1.0);
	COLOR = col;
}
