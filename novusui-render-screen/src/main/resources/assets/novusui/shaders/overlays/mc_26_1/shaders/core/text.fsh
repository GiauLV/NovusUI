#version 150

// NovusUI clean-room core/text.fsh for Minecraft 26.1-26.2 (pack formats 84-88).
// Self-contained fragment shader.

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in float novusUiFlag;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (color.a < 0.05) {
        discard;
    }

    if (novusUiFlag > 0.5) {
        fragColor = color;
        return;
    }

    float fogRange = max(FogEnd - FogStart, 0.0001);
    float fogFactor = clamp((vertexDistance - FogStart) / fogRange, 0.0, 1.0);
    fragColor = vec4(mix(color.rgb, FogColor.rgb, fogFactor * FogColor.a), color.a);
}
