#version 330
#extension GL_ARB_separate_shader_objects : require

// Vanilla's core/block fragment shader as 26.3 writes it, without the order-independent transparency
// variants the mod's pipeline never asks for. See foliage_modern.vsh. From 26.4, with IMPROVED_FOG, the fog is
// the terrain's own (core/terrain.fsh), which mixes the sky -- and with CLOUDS_IN_FOG the clouds -- into it, so
// the foliage fades into the background as the chunks around it do. The foliage is only drawn near the player,
// in sections that are done fading in, so the terrain's chunk visibility is always 1 here.

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
#ifdef IMPROVED_FOG
uniform sampler2D SkySampler;
#ifdef CLOUDS_IN_FOG
uniform sampler2D CloudsSampler;
uniform sampler2D CloudsDepthSampler;
#endif
#endif

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec4 vertexColor;
layout(location = 3) in vec2 texCoord0;

layout(location = 0) out vec4 fragColor;

#ifdef IMPROVED_FOG
const float ENVIRONMENTAL_BACKGROUND_BLEND_START = 0.9;

vec3 sampleBackgroundColor(ivec2 pixelCoords) {
    vec3 skyColor = texelFetch(SkySampler, pixelCoords, 0).rgb;
    #ifdef CLOUDS_IN_FOG
    vec4 cloudColor = texelFetch(CloudsSampler, pixelCoords, 0);
    float cloudDepth = texelFetch(CloudsDepthSampler, pixelCoords, 0).r;
    float cloudsBehind = step(cloudDepth, gl_FragCoord.z);
    return mix(skyColor, cloudColor.rgb / (cloudColor.a > 0.0 ? cloudColor.a : 1.0), cloudColor.a * cloudsBehind);
    #else
    return skyColor;
    #endif
}

vec4 improved_fog(vec4 color) {
    float environmentalValue = linear_fog_value(sphericalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd);
    float renderDistanceValue = linear_fog_value(cylindricalVertexDistance, FogRenderDistanceStart, FogRenderDistanceEnd);
    float environmentalBackgroundValue = smoothstep(ENVIRONMENTAL_BACKGROUND_BLEND_START, 1.0, environmentalValue);
    float fogValue = max(environmentalValue, renderDistanceValue);
    float backgroundFogValue = max(environmentalBackgroundValue, renderDistanceValue);
    if (backgroundFogValue > 0.0) {
        vec3 backgroundColor = sampleBackgroundColor(ivec2(gl_FragCoord.xy));
        vec3 targetColor = mix(FogColor.rgb, backgroundColor, backgroundFogValue);
        return vec4(mix(color.rgb, targetColor, fogValue), color.a);
    }
    return vec4(mix(color.rgb, FogColor.rgb, fogValue), color.a);
}
#endif

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif
#ifdef IMPROVED_FOG
    fragColor = improved_fog(color);
#else
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
#endif
}
