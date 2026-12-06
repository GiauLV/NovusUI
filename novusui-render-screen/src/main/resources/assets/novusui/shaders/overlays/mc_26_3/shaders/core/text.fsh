#version 330 core

// NovusUI experimental Shaderc-compliant core/text.fsh for Minecraft 26.3 (pack format 97).
// Explicit layout(location = ...) qualifiers.

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

layout(location = 0) in float vertexDistance;
layout(location = 1) in vec4 vertexColor;
layout(location = 2) in vec2 texCoord0;
layout(location = 3) in float novusUiFlag;

layout(location = 0) out vec4 fragColor;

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
