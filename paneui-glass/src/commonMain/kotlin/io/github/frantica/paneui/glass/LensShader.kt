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
// 1 when the caller draws the rim and cuts the edge itself, as it does for a lens drawn at low resolution.
uniform float drawnEdge;

const half3 luma = half3(0.2126, 0.7152, 0.0722);

// A polynomial instead of the exact curve. It is within a few 8-bit steps and saves a pow per channel.
half3 toLinear(half3 c) {
    return max(c / 12.92, c * (c * (c * 0.305306 + 0.682171) + 0.012523));
}

half3 toGamma(half3 c) {
    return mix(c * 12.92, 1.055 * pow(c, half3(1.0 / 2.4)) - 0.055, step(0.0031308, c));
}

// Keeps text readable: lifts only what is too dark for dark text, or dims only what is
// too bright for light text, with a soft knee so no line shows where it starts.
half3 guard(half3 c) {
    half3 lin = toLinear(clamp(c, 0.0, 1.0));
    float y = dot(lin, luma);
    float knee = sqrt((y - limit) * (y - limit) + 0.0016);
    if (dims > 0.5) {
        float target = max(0.5 * (y + limit - knee), 0.0);
        lin *= half(target / max(y, 0.0001));
    } else {
        float target = min(0.5 * (y + limit + knee), 1.0);
        // Coloured glass brightens toward its own tint, because white would turn it muddy.
        half3 goal = mix(half3(1.0), toLinear(half3(wash.rgb)), half(filters));
        lin = mix(lin, goal, half(clamp((target - y) / max(dot(goal, luma) - y, 0.0001), 0.0, 1.0)));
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
    // A lens drawn at low resolution reaches a pixel past its shape, and the caller cuts it sharp.
    float bleed = drawnEdge;
    if (distance > 1.0 + bleed) return half4(0.0);

    float slope = clamp(1.0 + distance / edge, 0.0, 1.0);
    float lift = 1.0 - sqrt(1.0 - slope * slope);
    float2 look = -normal * bend * lift - p * (1.0 - 1.0 / zoom);
    float cover = clamp(0.5 + bleed - distance, 0.0, 1.0);

    // Clear glass only bends what is drawn inside it, such as a label.
    if (clear > 0.5) return content.eval(xy + look) * half(cover);

    half4 seen = content.eval(xy + look);
    // Below this the fringe is thinner than a pixel.
    if (lift * bend * dispersion > 0.4) {
        seen.r = content.eval(xy + look * (1.0 - dispersion)).r;
        seen.b = content.eval(xy + look * (1.0 + dispersion)).b;
    }
    half4 tint = half4(wash);
    half3 color = seen.rgb + tint.rgb * (1.0 - seen.a);
    color = mix(half3(dot(color, luma)), color, half(vibrancy));
    // Coloured glass takes light away, so white turns into the full tint instead of a pale one.
    color = mix(color, color * tint.rgb, half(filters));
    color = mix(color, tint.rgb, tint.a);

    float facingLight = dot(normal, light);
    float glint = facingLight > 0.0 ? facingLight : -0.6 * facingLight;
    // The glow reaches far enough to sit under text, so it goes through the guard. The rim does not.
    color = guard(color + half(0.12 * glint * slope * slope * slope * rimStrength));
    float rim = smoothstep(-rimWidth - 1.0, -rimWidth, distance);
    color = mix(color, half3(1.0), half((0.15 + 0.85 * glint * glint) * rim * rimStrength * (1.0 - drawnEdge)));

    return half4(clamp(color, 0.0, 1.0) * half(cover), half(cover));
}
"""
