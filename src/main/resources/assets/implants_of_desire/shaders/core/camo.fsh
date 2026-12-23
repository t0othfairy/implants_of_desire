#version 150

uniform sampler2D Sampler0; // the picture behind the player
uniform sampler2D Sampler1; // the player's skin
uniform vec2 ScreenSize;
uniform float GameTime;
uniform float Strength;
uniform float Motion;
uniform float Reveal;
uniform float Damage;

in vec2 texCoord;
in vec3 viewNormal;
in vec3 viewPosition;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

vec3 behind(vec2 uv) {
    return texture(Sampler0, clamp(uv, vec2(0.001), vec2(0.999))).rgb;
}

void main() {
    vec4 skin = texture(Sampler1, texCoord);
    if (skin.a < 0.1) {
        discard;
    }
    float time = GameTime * 1200.0; // seconds
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    vec3 normal = normalize(viewNormal);
    // Ripples like hot air.
    vec2 ripple = vec2(sin(uv.y * 140.0 + time * 5.0), cos(uv.x * 110.0 + time * 4.0));
    vec2 offset = normal.xy * Strength + ripple * Strength * 0.35;
    offset.x += Damage * (hash(vec2(floor(uv.y * 60.0), floor(time * 20.0))) - 0.5) * 0.08;

    vec2 blur = vec2(Motion * 3.0) / ScreenSize;
    vec3 color = (behind(uv + offset) * 2.0 + behind(uv + offset + blur) + behind(uv + offset - blur)) * 0.25;

    float rim = pow(1.0 - abs(dot(normal, normalize(-viewPosition))), 3.0);
    color += rim * (0.025 + 0.16 * Motion);
    color = mix(color, skin.rgb, Reveal);

    if (Damage > 0.0) {
        vec2 cell = floor(texCoord * 64.0);
        if (hash(floor(cell / 2.0)) > 1.0 - 0.14 * Damage) {
            color = mix(color, vec3(0.42, 0.0, 0.02), min(1.0, Damage * 1.6));
        }
        color = mix(color, skin.rgb, Damage * step(0.6, hash(vec2(floor(time * 14.0), 3.0))) * 0.6);
    }
    fragColor = vec4(color, 1.0);
}
