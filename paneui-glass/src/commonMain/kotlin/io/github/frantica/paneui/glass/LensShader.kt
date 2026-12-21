package io.github.frantica.paneui.glass

/**
 * The lens, written in the shading language that Android (AGSL) and Skia (SkSL) share.
 *
 * The glass is flat in the middle and curves down in a band along its edge. The distance to the
 * edge gives the slope at each pixel, and the slope decides how far inward that pixel looks. The
 * corners follow the same curve as PaneCorner.
 */
internal const val LensShader: String = """
uniform shader content;
uniform float2 size;
uniform float margin;
uniform float extent;
uniform float power;
uniform float edge;
uniform float bend;
uniform float zoom;
uniform float clear;
uniform float dispersion;
uniform float vibrancy;
uniform float4 wash;
uniform float filters;
uniform float limit;
uniform float dims;
uniform float2 light;
uniform float rimWidth;
uniform float rimStrength;

const float3 luma = float3(0.2126, 0.7152, 0.0722);

float3 toLinear(float3 c) {
    return mix(c / 12.92, pow((c + 0.055) / 1.055, float3(2.4)), step(0.04045, c));
}

float3 toGamma(float3 c) {
    return mix(c * 12.92, 1.055 * pow(c, float3(1.0 / 2.4)) - 0.055, step(0.0031308, c));
}

// Keeps text readable: lifts only what is too dark for dark text, or dims only what is
// too bright for light text, with a soft knee so no line shows where it starts.
float3 guard(float3 c) {
    float3 lin = toLinear(clamp(c, 0.0, 1.0));
    float y = dot(lin, luma);
    float knee = sqrt((y - limit) * (y - limit) + 0.0016);
    if (dims > 0.5) {
        float target = max(0.5 * (y + limit - knee), 0.0);
        lin *= target / max(y, 0.0001);
    } else {
        float target = min(0.5 * (y + limit + knee), 1.0);
        // Coloured glass brightens toward its own tint, because white would turn it muddy.
        float3 goal = mix(float3(1.0), toLinear(wash.rgb), filters);
        lin = mix(lin, goal, clamp((target - y) / max(dot(goal, luma) - y, 0.0001), 0.0, 1.0));
    }
    return toGamma(clamp(lin, 0.0, 1.0));
}

half4 main(float2 xy) {
    float2 p = xy - margin - size * 0.5;
    float2 q = abs(p) - size * 0.5 + extent;
    float2 facing = float2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
    float distance = max(q.x, q.y) - extent;
    float2 normal = q.x > q.y ? float2(facing.x, 0.0) : float2(0.0, facing.y);
    if (q.x > 0.0 && q.y > 0.0) {
        float reach = pow(pow(q.x, power) + pow(q.y, power), 1.0 / power);
        float2 rise = pow(q / reach, float2(power - 1.0));
        float steepness = length(rise);
        distance = (reach - extent) / steepness;
        normal = facing * rise / steepness;
    }
    if (distance > 1.0) return half4(0.0);

    float slope = clamp(1.0 + distance / edge, 0.0, 1.0);
    float lift = 1.0 - sqrt(1.0 - slope * slope);
    float2 look = -normal * bend * lift - p * (1.0 - 1.0 / zoom);
    float cover = clamp(0.5 - distance, 0.0, 1.0);

    // Clear glass only bends what is drawn inside it, such as a label.
    if (clear > 0.5) return content.eval(xy + look) * half(cover);

    half4 seen = content.eval(xy + look);
    if (lift > 0.01) {
        seen.r = content.eval(xy + look * (1.0 - dispersion)).r;
        seen.b = content.eval(xy + look * (1.0 + dispersion)).b;
    }
    float3 color = float3(seen.rgb) + wash.rgb * (1.0 - float(seen.a));
    color = mix(float3(dot(color, luma)), color, vibrancy);
    // Coloured glass takes light away, so white turns into the full tint instead of a pale one.
    color = mix(color, color * wash.rgb, filters);
    color = mix(color, wash.rgb, wash.a);

    float facingLight = dot(normal, light);
    float glint = facingLight > 0.0 ? facingLight : -0.6 * facingLight;
    // The glow reaches far enough to sit under text, so it goes through the guard. The rim does not.
    color = guard(color + 0.12 * glint * slope * slope * slope * rimStrength);
    float rim = smoothstep(-rimWidth - 1.0, -rimWidth, distance);
    color = mix(color, float3(1.0), (0.15 + 0.85 * glint * glint) * rim * rimStrength);

    return half4(half3(clamp(color, 0.0, 1.0) * cover), half(cover));
}
"""
