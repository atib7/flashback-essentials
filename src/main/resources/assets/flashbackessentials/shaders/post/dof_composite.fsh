#version 330

// Flashback Essentials depth of field, step 2: puts the sharp frame and the blurred one
// together. In-focus pixels stay full resolution; the blur shows where a pixel is out of
// focus, or where something blurry in front of it spreads over it.

uniform sampler2D DiffuseSampler;   // the sharp frame
uniform sampler2D DepthSampler;     // its depth
uniform sampler2D BlurSampler;      // step 1's blurred frame (bilinear)

layout(std140) uniform DofConfig {
    mat4 InvProj;
    vec4 Lens;      // as in step 1, in the frame's pixels
    vec4 Bokeh;
    vec4 Tilt;
    vec4 Misc;      // x: tilt-shift fade, y: frame pixels per blur pixel, z: width / height, w: show focus (1 / 0)
    vec2 InSize;
    vec2 OutSize;   // the frame's size in pixels
    vec2 DepthMap;  // depth buffer value to -1..1 (x * depth + y): (2, -1), or (1, 0) where the GPU uses 0..1
};

in vec2 texCoord;

out vec4 fragColor;

const float GOLDEN_ANGLE = 2.39996323;
// Closer than 1/8 of a block is the first-person hand (shader packs squash its depth that
// close): it stays sharp, as it does without a shader pack.
const float HAND = 8.0;

float invDepth(vec2 uv) {
    float d = texture(DepthSampler, uv).r;
    vec4 p = InvProj * vec4(uv * 2.0 - 1.0, d * DepthMap.x + DepthMap.y, 1.0);
    return max(-p.w / p.z, 0.0);
}

float signedBlur(float inv) {
    float c = Lens.x * (Lens.y - inv);
    if (Lens.w < 0.5) {
        c = max(c, 0.0);
    }
    return c;
}

float blurAt(vec2 uv, float inv) {
    if (inv > HAND) {
        return 0.0;
    }
    float c = abs(signedBlur(inv));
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
    float inv = invDepth(texCoord);
    float size = blurAt(texCoord, inv);
    float scale = Misc.y;
    float amount = smoothstep(0.35 * scale, 1.25 * scale, size);

    // Something blurry in front whose blur reaches this pixel
    for (int i = 0; i < 16; i++) {
        float r = Lens.z * (0.12 + 0.88 * float(i / 4) / 3.0);
        float a = float(i) * GOLDEN_ANGLE;
        vec2 uv = texCoord + vec2(cos(a), sin(a)) * r / OutSize;
        float otherInv = invDepth(uv);
        if (otherInv > inv) {
            amount = max(amount, smoothstep(r * 0.7, r, blurAt(uv, otherInv)));
        }
    }

    vec4 sharp = texture(DiffuseSampler, texCoord);
    vec4 soft = texture(BlurSampler, texCoord);
    vec4 color = mix(sharp, soft, amount);

    if (Misc.w > 0.5) {
        // Show focus (editor only): green is sharp, orange is blurred in front, blue behind
        float sharpLimit = 1.0 + 0.001 * OutSize.y;
        vec3 tint;
        float strength;
        if (size <= sharpLimit || inv > HAND) {
            tint = vec3(0.2, 1.0, 0.35);
            strength = 0.55;
        } else {
            float how = clamp(size / max(Lens.z, 1.0), 0.0, 1.0);
            tint = signedBlur(inv) < 0.0 ? vec3(1.0, 0.55, 0.15) : vec3(0.25, 0.5, 1.0);
            strength = 0.15 + 0.35 * how;
        }
        color.rgb = mix(color.rgb, tint, strength);
    }
    fragColor = color;
}
