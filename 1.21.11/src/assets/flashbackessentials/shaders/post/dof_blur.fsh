#version 330

// Flashback Essentials depth of field, step 1: the blurred picture, worked out at a
// lower resolution. Each pixel gathers the pixels around it on a golden-angle spiral;
// a pixel only lands here if its own blur is big enough to reach this far, so blurry
// things in front spread over sharp things behind them, but not the other way round.
// Like light through a lens, a pixel's colour is spread over its whole blur disc, so it
// counts for 1 / (the disc's area): that makes blurry edges in front melt properly.

uniform sampler2D DiffuseSampler;   // the frame (bilinear)
uniform sampler2D DepthSampler;     // the frame's depth

layout(std140) uniform DofConfig {
    mat4 InvProj;   // undoes the world's projection
    vec4 Lens;      // x: blur per dioptre, y: 1 / focus distance, z: most blur, w: blur in front too (1 / 0)
    vec4 Bokeh;     // x: aperture blades (0 = round), y: blade turn, z: anamorphic squeeze, w: highlight glow
    vec4 Tilt;      // x: tilt-shift amount, y: band middle (0 bottom, 1 top), z: band half height, w: band angle
    vec4 Misc;      // x: tilt-shift fade (picture heights), y: spiral step, z: width / height
    vec2 InSize;
    vec2 OutSize;   // this pass's size, in work pixels
    vec2 DepthMap;  // depth buffer value to -1..1 (x * depth + y): (2, -1), or (1, 0) where the GPU uses 0..1
};

in vec2 texCoord;

out vec4 fragColor;

const float GOLDEN_ANGLE = 2.39996323;
// Closer than 1/8 of a block is the first-person hand (shader packs squash its depth that
// close): it stays sharp, as it does without a shader pack.
const float HAND = 8.0;

// 1 / distance along the view (0 far away)
float invDepth(vec2 uv) {
    float d = texture(DepthSampler, uv).r;
    vec4 p = InvProj * vec4(uv * 2.0 - 1.0, d * DepthMap.x + DepthMap.y, 1.0);
    return max(-p.w / p.z, 0.0);
}

// How far this pixel spreads, in work pixels
float blurAt(vec2 uv, float inv) {
    if (inv > HAND) {
        return 0.0;
    }
    float c = Lens.x * (Lens.y - inv);
    if (Lens.w < 0.5) {
        c = max(c, 0.0);
    }
    c = abs(c);
    if (Tilt.x > 0.0) {
        vec2 p = uv - vec2(0.5, Tilt.y);
        p.x *= Misc.z;
        float across = abs(-sin(Tilt.w) * p.x + cos(Tilt.w) * p.y);
        float t = clamp((across - Tilt.z) / max(Misc.x, 0.0001), 0.0, 1.0);
        c = mix(c, Lens.z * t * t, Tilt.x);
    }
    return min(c, Lens.z);
}

void main() {
    vec2 texel = 1.0 / OutSize;
    float centerInv = invDepth(texCoord);
    float centerSize = blurAt(texCoord, centerInv);
    float own = 1.0 / max(centerSize * centerSize, 1.0);
    vec4 sum = texture(DiffuseSampler, texCoord) * own;
    float total = own;

    float stepSize = Misc.y;
    float radius = stepSize;
    float angle = 0.0;
    float squeeze = sqrt(max(Bokeh.z, 0.1));
    for (int i = 0; i < 2048; i++) {
        if (radius >= Lens.z) {
            break;
        }
        float shape = 1.0;
        if (Bokeh.x >= 3.0) {
            // Straight aperture blades make the discs polygons
            float side = 6.2831853 / Bokeh.x;
            float a = mod(angle + Bokeh.y, side) - side * 0.5;
            shape = cos(side * 0.5) / cos(a);
        }
        vec2 offset = vec2(cos(angle), sin(angle)) * radius * shape;
        offset.x /= squeeze;   // anamorphic lenses make tall ovals
        offset.y *= squeeze;
        vec2 uv = texCoord + offset * texel;
        vec4 color = texture(DiffuseSampler, uv);
        float sampleInv = invDepth(uv);
        float sampleSize = blurAt(uv, sampleInv);
        if (sampleInv < centerInv) {
            sampleSize = min(sampleSize, centerSize * 2.0);   // behind this pixel: can't spread over it
        }
        float reaches = smoothstep(radius - 0.5, radius + 0.5, sampleSize);
        float luma = dot(color.rgb, vec3(0.2126, 0.7152, 0.0722));
        float l2 = luma * luma;
        float weight = reaches * (1.0 + Bokeh.w * 12.0 * l2 * l2)   // bright points bloom into bokeh discs
                / max(sampleSize * sampleSize, 1.0);
        sum += color * weight;
        total += weight;
        angle += GOLDEN_ANGLE;
        radius += stepSize / radius;
    }
    fragColor = sum / total;
}
