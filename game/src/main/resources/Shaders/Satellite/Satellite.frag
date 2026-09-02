#import "Common/ShaderLib/GLSLCompat.glsllib"

uniform vec3 g_CameraPosition;

uniform vec3  m_LightDirection;   // direction the light travels (sun.getDirection())
uniform vec4  m_LightColor;
uniform vec4  m_BaseColor;
uniform vec4  m_AmbientColor;
uniform float m_Metalness;
uniform float m_Roughness;
uniform float m_SpecularStrength;
uniform float m_RimStrength;

#ifdef SOLAR_PANEL
uniform vec4  m_PanelColor;
uniform vec4  m_PanelLineColor;
uniform float m_PanelCellScale;
#else
uniform float m_FoilStrength;     // strength of the MLI/foil crinkle
#endif

varying vec3 wPosition;
varying vec3 wNormal;
varying vec3 localPos;
varying vec2 texCoord;

// ---------- Hash / noise (shared with the Moon shader's approach) ----------

float hash1(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 19.19);
    return fract((p.x + p.y) * p.z);
}

float valueNoise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);

    float n000 = hash1(i + vec3(0.0, 0.0, 0.0));
    float n100 = hash1(i + vec3(1.0, 0.0, 0.0));
    float n010 = hash1(i + vec3(0.0, 1.0, 0.0));
    float n110 = hash1(i + vec3(1.0, 1.0, 0.0));
    float n001 = hash1(i + vec3(0.0, 0.0, 1.0));
    float n101 = hash1(i + vec3(1.0, 0.0, 1.0));
    float n011 = hash1(i + vec3(0.0, 1.0, 1.0));
    float n111 = hash1(i + vec3(1.0, 1.0, 1.0));

    float nx00 = mix(n000, n100, f.x);
    float nx10 = mix(n010, n110, f.x);
    float nx01 = mix(n001, n101, f.x);
    float nx11 = mix(n011, n111, f.x);

    float nxy0 = mix(nx00, nx10, f.y);
    float nxy1 = mix(nx01, nx11, f.y);

    return mix(nxy0, nxy1, f.z);
}

float fbm(vec3 p) {
    float sum  = 0.0;
    float amp  = 0.5;
    float freq = 1.0;
    for (int i = 0; i < 4; i++) {
        sum  += amp * valueNoise(p * freq);
        freq *= 2.07;
        amp  *= 0.5;
    }
    return sum;
}

#ifndef SOLAR_PANEL
// Perturb the flat hull normal by the gradient of the foil noise so the gold
// MLI blanket catches light in crinkled patches instead of reading as plastic.
vec3 foilNormal(vec3 baseNormal, vec3 p, float strength) {
    float eps = 0.35;
    float h0 = fbm(p);
    float hx = fbm(p + vec3(eps, 0.0, 0.0));
    float hy = fbm(p + vec3(0.0, eps, 0.0));
    float hz = fbm(p + vec3(0.0, 0.0, eps));

    vec3 grad = vec3(hx - h0, hy - h0, hz - h0) / eps;
    vec3 tangential = grad - baseNormal * dot(grad, baseNormal);
    return normalize(baseNormal - tangential * strength);
}
#endif

void main() {
    vec3 N = normalize(wNormal);
    vec3 V = normalize(g_CameraPosition - wPosition);
    vec3 L = normalize(-m_LightDirection);

    vec3  albedo;
    vec3  shadingNormal;
    float roughness = m_Roughness;

#ifdef SOLAR_PANEL
    // Photovoltaic array: a grid of dark-blue cells with thin gaps, silver
    // busbars, and slight per-cell color variation from the hash.
    shadingNormal = N;

    vec2 cell = texCoord * m_PanelCellScale;
    vec2 g  = fract(cell);
    vec2 id = floor(cell);

    float gap  = 0.045;
    float line = step(g.x, gap) + step(1.0 - gap, g.x)
               + step(g.y, gap) + step(1.0 - gap, g.y);
    line = clamp(line, 0.0, 1.0);

    // Two busbars running across each cell.
    float bus = step(abs(g.x - 0.34), 0.014) + step(abs(g.x - 0.67), 0.014);
    bus = clamp(bus, 0.0, 1.0);

    float cellVar = hash1(vec3(id, 0.0)) * 0.12 - 0.06;
    albedo = m_PanelColor.rgb * (1.0 + cellVar);
    albedo = mix(albedo, m_PanelLineColor.rgb, max(line, bus * 0.55));

    // Cover glass is smoother than the cells -> a tighter, brighter sheen.
    roughness = max(0.05, m_Roughness * 0.35);
#else
    // Metallized (gold MLI) hull.
    vec3 domain = localPos * 0.02;
    shadingNormal = foilNormal(N, domain, m_FoilStrength);
    albedo = m_BaseColor.rgb * (0.85 + 0.30 * fbm(domain));
#endif

    // ---------- Lighting: Blinn diffuse + metallic-tinted spec + fresnel rim ----------
    float NdotL = max(dot(shadingNormal, L), 0.0);

    vec3  H       = normalize(L + V);
    float NdotH   = max(dot(shadingNormal, H), 0.0);
    float specPow = mix(8.0, 160.0, 1.0 - roughness);
    float spec    = pow(NdotH, specPow) * m_SpecularStrength;

    // Metals tint their specular toward the base color; dielectrics stay white.
    vec3 specColor = mix(vec3(1.0), albedo, m_Metalness);

    // Rim/fresnel gives the edge-lit look of hardware against black space.
    float rim = pow(1.0 - max(dot(shadingNormal, V), 0.0), 3.0) * m_RimStrength;

    vec3 color = albedo * m_LightColor.rgb * NdotL * (1.0 - m_Metalness * 0.7)
               + specColor * m_LightColor.rgb * spec
               + albedo * m_AmbientColor.rgb
               + albedo * rim;

    gl_FragColor = vec4(color, 1.0);
}
