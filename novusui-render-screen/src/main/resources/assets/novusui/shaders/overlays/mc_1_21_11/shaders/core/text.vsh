#version 150

// NovusUI clean-room core/text.vsh for Minecraft 1.21.11 (pack format 75).
// Self-contained vertex shader with no external time or global-include dependencies.

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
out float novusUiFlag;

bool isNovusMetadataColor(vec3 rgb) {
    int r = int(round(rgb.r * 255.0));
    int g = int(round(rgb.g * 255.0));
    int b = int(round(rgb.b * 255.0));
    // Anti-greyscale guarantee: NovusUI metadata never emits R == G == B.
    return !(r == g && g == b) && Position.z == 0.0;
}

float decodeNovusYOffset(vec3 rgb) {
    int r = int(round(rgb.r * 255.0));
    int g = int(round(rgb.g * 255.0));
    int raw = (r << 16) | (g << 8);
    int biasedY = (raw >> 8) & 0x7FF;
    return float(biasedY - 1024);
}

void main() {
    vec3 pos = Position;
    novusUiFlag = 0.0;

    if (isNovusMetadataColor(Color.rgb)) {
        novusUiFlag = 1.0;
        pos.y += decodeNovusYOffset(Color.rgb);
        vertexColor = vec4(1.0, 1.0, 1.0, Color.a);
    } else {
        vertexColor = Color * texelFetch(Sampler2, UV2 / 16, 0);
    }

    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    vertexDistance = length((ModelViewMat * vec4(pos, 1.0)).xyz);
    texCoord0 = UV0;
}
