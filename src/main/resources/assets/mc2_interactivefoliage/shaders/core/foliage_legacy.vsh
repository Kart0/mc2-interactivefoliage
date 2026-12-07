#version 150

// The foliage vertex shader for versions before 1.21.11, where a core shader is GLSL 150 and reads loose
// uniforms. It is vanilla's rendertype_cutout vertex shader with the same sway as foliage.vsh added before
// projection; everything about the sway itself is kept identical to that file, so both look the same.

#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;
// The mod's two per-vertex values, each packed whole into one float. See foliage.vsh.
in float SwayCell;
in float SwayWeights;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
// The region's corner relative to the camera, which SwayCell is measured from.
uniform vec3 ChunkOffset;
uniform int FogShape;
uniform float GameTime;

// Settings the player changes in game. SwayIntensity multiplies SWAY_STRENGTH, from 0.5 to 2.0.
uniform float SwayIntensity;
// 1 while plants sway in calm weather, 0 while they stand still until the weather wind moves them.
uniform float CalmSway;
// The edge of the area this renderer draws, relative to the camera: x and y its lowest x and z, z and w its highest.
uniform vec4 SwayEdge;
// What newer versions hand every shader: the camera's block, and that block's corner minus the camera.
uniform ivec3 CameraBlockPos;
uniform vec3 CameraOffset;
// The world's down and the way rain's wind blows as a sub-level's plot sees them; see sublevel.glsl.
uniform vec3 mc2_SubLevelDown;
uniform vec2 mc2_SubLevelWind;
uniform vec3 mc2_SubLevelHang;
// A sub-level's faces are shaded by where they look once it has turned: its quaternion, all zero for the world itself,
// and the shade of a face looking down, up, along z and along x. A quad that takes no shade -- a plant's -- is meshed
// looking up, so it is shaded as the top of the block it grows on.
uniform vec4 mc2_SubLevelTurn;
uniform vec4 mc2_SubLevelShade;

// Keeps the sway and the wind level on a sub-level lying over: what of them runs along the world's up is taken out,
// so a plant only sways sideways as the world sees it. See sublevel.glsl.
vec2 mc2_subLevelLevel(vec2 offset) {
    vec2 up = -mc2_SubLevelDown.xz;
    float leaning = dot(up, up);
    if (leaning == 0.0) {
        return offset;
    }
    return offset - up * (dot(offset, up) / max(leaning, 0.25));
}

float mc2_subLevelShade(vec3 normal) {
    if (mc2_SubLevelTurn == vec4(0.0)) {
        return 1.0;
    }
    vec3 axis = mc2_SubLevelTurn.xyz;
    vec3 turned = normal + 2.0 * cross(axis, cross(axis, normal) + mc2_SubLevelTurn.w * normal);
    return pow(clamp(-turned.y, 0.0, 1.0), 3.0) * mc2_SubLevelShade.x
            + pow(clamp(turned.y, 0.0, 1.0), 3.0) * mc2_SubLevelShade.y
            + turned.z * turned.z * mc2_SubLevelShade.z + turned.x * turned.x * mc2_SubLevelShade.w;
}
// The level's rain in x and its thunder in y, how far from the camera it blows in z and over how far it eases off in w.
// See sway.glsl.
uniform vec4 Weather;

const float SWAY_SPEED = 2513.2741;
const int PHASE_WRAP = 4095;
const float SWAY_SCALE = 6.2831853 * 230.0 / 4096.0;
const float SWAY_STRENGTH = 0.33;
// How hard a tree's leaves wave, which a block hanging on them moves with: WavingWhitelist's LEAVES intensity.
const float LEAVES_WAVE = 0.20;

#define MAX_CELLS 128
layout(std140) uniform FoliageInteraction {
    int CellCount;
    vec4 CellBoundsMin;           // xyz: lowest cell corner, relative to the camera
    vec4 CellBoundsMax;           // xyz: highest cell corner, relative to the camera
    vec4 CellPosition[MAX_CELLS]; // xyz: anchor block corner, relative to the camera
    vec4 CellForce[MAX_CELLS];    // xy: push along x and z; z: the most this plant may be pushed
};

const float INTERACT_STRENGTH = 1.0;
const float PUSHED_SWAY = 0.25;
const float PUSH_FOR_CALM = 0.2;
// What a plant weighed down by snow keeps of its calm sway. See sway.glsl.
const float LADEN_CALM = 0.25;
const float EDGE_EASE_BLOCKS = 6.0;

// Rain's wind, as in sway.glsl, where each value is explained.
// On one of Sable's sub-levels the wind blows the world's west as the plot sees it, and plants hang toward the
// world's down: sublevel.glsl, where each is explained, and which this follows.
// A function, not a macro: Veil rewrites this shader and drops the brackets around a macro's choice, which broke the
// compile (GitHub issue 43).
vec2 windDirection() {
    return mc2_SubLevelDown == vec3(0.0) ? vec2(-1.0, 0.0) : mc2_SubLevelWind;
}
const float SUB_LEVEL_BUFFET = 0.5;
const float SUB_LEVEL_LOOSE = 0.2;
const float WIND_LEAN = 2.5;
const float WIND_GUST = 0.4;
const float STORM_STRENGTH = 2.0;
const float WIND_FLUTTER = 0.2;
const float WIND_TUG = 0.2;
const float GUST_SPEED = 6.2831853 * 300.0;
const float FLUTTER_SPEED = 6.2831853 * 1600.0;
const float TUG_SPEED = 6.2831853 * 2100.0;

// How much of the wind a plant keeps near the edge. See foliage.vsh.
float edgeEase(vec3 cell) {
    vec2 centre = cell.xz + 0.5;
    float inside = min(min(centre.x - SwayEdge.x, SwayEdge.z - centre.x),
                       min(centre.y - SwayEdge.y, SwayEdge.w - centre.y));
    return smoothstep(0.0, EDGE_EASE_BLOCKS, inside);
}

vec2 swayCellPush(vec3 cell) {
    if (CellCount == 0
            || any(lessThan(cell, CellBoundsMin.xyz - 0.5))
            || any(greaterThan(cell, CellBoundsMax.xyz + 0.5))) {
        return vec2(0.0);
    }
    for (int i = 0; i < CellCount; i++) {
        if (all(lessThan(abs(CellPosition[i].xyz - cell), vec3(0.5)))) {
            vec2 force = CellForce[i].xy;
            float limit = CellForce[i].z;
            float amount = length(force);
            return amount > limit ? force * (limit / amount) : force;
        }
    }
    return vec2(0.0);
}

vec3 unpackCell(float bits) {
    float x = floor(bits / 65536.0);
    float rest = bits - x * 65536.0;
    float y = floor(rest / 256.0);
    return vec3(x, y, rest - y * 256.0) - 64.0;
}

// The wind weight, ten bits, the push, eight, whether the plant stands still in calm weather, one, whether it waves as a
// steady (a push leaves its sway as it is), one, then how much of rain's wind reaches the plant, four. w: how much of the calm sway the plant has. See
// sway.glsl.
vec4 unpackWeights(float bits) {
    float exposure = bits - floor(bits / 16.0) * 16.0;
    float rest = (bits - exposure) / 16.0;
    float steady = rest - floor(rest / 2.0) * 2.0;
    rest = (rest - steady) / 2.0;
    float still = rest - floor(rest / 2.0) * 2.0;
    float weights = (rest - still) / 2.0;
    float wave = floor(weights / 256.0);
    return vec4(wave / 1023.0, (weights - wave * 256.0) / 255.0, exposure / 15.0, 1.0 - still);
}

// Whether a push leaves the block swaying, read apart: no value comes back through a parameter. See sway.glsl.
float unpackSteady(float bits) {
    float rest = floor(bits / 16.0);
    return rest - floor(rest / 2.0) * 2.0;
}

// How far rain's wind moves a vertex that may sway this much. See sway.glsl.
vec2 wind(vec3 world, float phase, float reach, float shake) {
    float strength = reach * mix(1.0, STORM_STRENGTH, Weather.y);
    vec2 direction = windDirection();
    float along = -dot(world.xz, direction);
    float gust = 0.5 + 0.5 * sin(along * SWAY_SCALE + GameTime * GUST_SPEED);
    vec2 across = vec2(-direction.y, direction.x);
    float flutter = sin(phase + GameTime * FLUTTER_SPEED) * WIND_FLUTTER * shake;
    float tug = sin(phase * 1.3 + GameTime * TUG_SPEED) * WIND_TUG * shake;
    float lean = WIND_LEAN * (1.0 - WIND_GUST + WIND_GUST * gust);
    return (direction * (lean + tug) + across * flutter) * strength;
}

// The calm sway and rain's wind of a vertex that may sway this far, in xy; the wind's part of it in zw. See sway.glsl.
vec4 motion(vec3 world, float phase, float reach, float shake, float calmShare, float exposure, vec3 easeAt) {
    vec2 sway = vec2(sin(phase), cos(phase * 1.3) * 0.7) * reach * shake * CalmSway * calmShare;
    float rain = Weather.x * exposure * (1.0 - smoothstep(Weather.z - Weather.w, Weather.z, length(easeAt.xz + 0.5)));
    vec2 windOffset = rain > 0.0 ? wind(world, phase, reach, shake) * rain : vec2(0.0);
    return vec4(mix(sway, vec2(0.0), rain) + windOffset, windOffset);
}

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;

void main() {
    vec3 pos = Position + ChunkOffset;

    vec3 world = pos + vec3(CameraBlockPos & PHASE_WRAP) - CameraOffset;
    float phase = (world.x + world.z) * SWAY_SCALE + GameTime * SWAY_SPEED;
    vec3 cell = unpackCell(SwayCell) + ChunkOffset;
    vec2 force = swayCellPush(cell);
    float steady = unpackSteady(SwayWeights);
    vec4 weights = unpackWeights(SwayWeights);
    // Still and steady at once: a block hanging on leaves, swaying as a plant and moving as the leaves. See sway.glsl.
    bool hanging = steady > 0.5 && weights.w < 0.5;
    float calmShare = hanging ? 1.0 : mix(LADEN_CALM, 1.0, weights.w);
    float exposure = weights.z;
    // Three of the wind's bits, and whether the leaves wave where this vertex is: so it moves as the leaf beside it. See sway.glsl.
    float leafWaves = 1.0;
    if (hanging) {
        float bits = floor(weights.z * 15.0 + 0.5);
        leafWaves = bits - floor(bits / 2.0) * 2.0;
        exposure = floor(bits / 2.0) / 7.0;
    }
    // The leaves ease where each vertex is, so blocks that touch never part. See sway.glsl.
    vec3 easeAt = steady > 0.5 && !hanging ? pos - 0.5 : cell;
    float calm = smoothstep(0.0, PUSH_FOR_CALM, length(force));
    float reach = weights.x * SWAY_STRENGTH * SwayIntensity * edgeEase(easeAt);
    // A steady block never calms, so what hangs on the leaves stays on them while pushed. See sway.glsl.
    float shake = steady > 0.5 ? 1.0 : mix(1.0, PUSHED_SWAY, calm);
    vec2 push = force * weights.y * INTERACT_STRENGTH;
    vec4 moved = motion(world, phase, reach, shake, calmShare, exposure, easeAt);
    vec2 offset = moved.xy;
    vec2 windOffset = moved.zw;
    if (hanging) {
        vec3 atVertex = pos - 0.5;
        float leafReach = LEAVES_WAVE * leafWaves * SWAY_STRENGTH * SwayIntensity * edgeEase(atVertex);
        vec4 leafMoved = motion(world, phase, leafReach, 1.0, 1.0, exposure, atVertex);
        offset += leafMoved.xy;
        windOffset += leafMoved.zw;
    }
    pos.xz += mc2_subLevelLevel(offset) + push;
    float pushed = length(push + windOffset);
    pos.y -= min(pushed * pushed, pushed) * 0.5;
    // On a sub-level a plant hangs toward the world's down and behind the sub-level as it moves, by Sway's curve along
    // it; and rain's wind shakes a plant it meets head on. See sublevel.glsl, which this follows.
    if (mc2_SubLevelDown != vec3(0.0)) {
        float headOn = Weather.x * weights.z * (1.0 - min(length(mc2_SubLevelWind), 1.0));
        if (headOn > 0.0) {
            float buffetReach = weights.x * SWAY_STRENGTH * SwayIntensity * mix(1.0, STORM_STRENGTH, Weather.y);
            // A tree's leaves go by where the vertex is, so the corners they share move together; see sublevel.glsl.
            float buffetPhase = steady > 0.5 ? (world.x + world.y + world.z) * SWAY_SCALE * 4.0 : SwayCell * 0.37;
            vec2 buffet = vec2(sin(buffetPhase + GameTime * FLUTTER_SPEED), sin(buffetPhase * 1.3 + GameTime * TUG_SPEED));
            pos.xz += mc2_subLevelLevel(buffet) * (SUB_LEVEL_BUFFET * buffetReach * headOn);
        }
        vec2 hang = mc2_SubLevelHang.xz * weights.y;
        float hung = length(hang);
        pos.y -= min(hung * hung, hung) * 0.5;
        // What nothing pushes hangs whole wherever it sways, and a block hanging on leaves as the leaf beside it.
        float loose = hanging ? leafWaves
                : weights.y * 255.0 < 0.5 && weights.x * 1023.0 >= 0.5 ? 1.0 : 0.0;
        pos.xz += mc2_SubLevelHang.xz * max(weights.y, loose * SUB_LEVEL_LOOSE);
    }

    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    vertexDistance = fog_distance(pos, FogShape);
    vertexColor = Color * minecraft_sample_lightmap(Sampler2, UV2);
    vertexColor.rgb *= mc2_subLevelShade(Normal);
    texCoord0 = UV0;
}
