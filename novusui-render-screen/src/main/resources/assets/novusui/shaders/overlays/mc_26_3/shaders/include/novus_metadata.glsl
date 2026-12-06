// NovusUI clean-room Shaderc include helper for Minecraft 26.3 (pack format 97).

bool novusIsMetadataColor(vec3 rgb, float posZ) {
    int r = int(round(rgb.r * 255.0));
    int g = int(round(rgb.g * 255.0));
    int b = int(round(rgb.b * 255.0));
    return !(r == g && g == b) && abs(posZ) < 0.001;
}

float novusDecodeYOffset(vec3 rgb) {
    int r = int(round(rgb.r * 255.0));
    int g = int(round(rgb.g * 255.0));
    int raw = (r << 16) | (g << 8);
    int biasedY = (raw >> 8) & 0x7FF;
    return float(biasedY - 1024);
}
