#version 330 core

// NovusUI experimental Shaderc-compliant core/text.vsh for Minecraft 26.3 (pack format 97).
// Uses #include and explicit layout(location = ...) qualifiers.

#include "novus_metadata.glsl"

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV2;

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

layout(location = 0) out float vertexDistance;
layout(location = 1) out vec4 vertexColor;
layout(location = 2) out vec2 texCoord0;
layout(location = 3) out float novusUiFlag;

void main() {
    vec3 pos = Position;
    novusUiFlag = 0.0;

    if (novusIsMetadataColor(Color.rgb, pos.z)) {
        novusUiFlag = 1.0;
        pos.y += novusDecodeYOffset(Color.rgb);
        vertexColor = vec4(1.0, 1.0, 1.0, Color.a);
    } else {
        ivec2 lmSize = textureSize(Sampler2, 0);
        vec4 light = (lmSize.x <= 1 && lmSize.y <= 1)
            ? vec4(1.0)
            : texelFetch(Sampler2, UV2 / 16, 0);
        vertexColor = Color * light;
    }

    vec4 viewPos = ModelViewMat * vec4(pos, 1.0);
    gl_Position = ProjMat * viewPos;
    vertexDistance = length(viewPos.xyz);
    texCoord0 = UV0;
}
