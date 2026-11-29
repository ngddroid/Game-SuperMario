// Photo mode colour filters (only visible while photo mode is open, so normal play never samples the screen).
shader_type canvas_item;
uniform sampler2D screen_tex : hint_screen_texture, filter_linear_mipmap;
uniform int mode = 0;
void fragment() {
	vec3 c = texture(screen_tex, SCREEN_UV).rgb;
	float l = dot(c, vec3(0.299, 0.587, 0.114));
	vec2 d = SCREEN_UV - 0.5;
	float vig = 1.0 - dot(d, d) * 1.1;
	if (mode == 1) { c = c * vec3(1.12, 1.0, 0.82) + vec3(0.04, 0.02, 0.0); c *= vig; }
	else if (mode == 2) { c = c * vec3(0.86, 0.98, 1.15) + vec3(0.0, 0.02, 0.05); }
	else if (mode == 3) { vec3 s = vec3(l * 1.07, l * 0.9, l * 0.68); c = mix(c, s, 0.75) * (vig * 0.9 + 0.1); }
	else if (mode == 4) { c = vec3(smoothstep(0.05, 0.95, l)) * vig; }
	else if (mode == 5) { vec3 b = textureLod(screen_tex, SCREEN_UV, 3.0).rgb; c = mix(c, max(c, b), 0.6) * 1.05 + vec3(0.04, 0.02, 0.06); }
	COLOR = vec4(c, 1.0);
}
