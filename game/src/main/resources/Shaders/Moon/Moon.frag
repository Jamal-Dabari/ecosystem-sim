#import "Common/ShaderLib/GLSLCompat.glsllib"

uniform vec3 g_CameraPosition;

uniform vec3  m_LightDirection;   // direction the light travels (e.g. sun.getDirection())
uniform vec4  m_LightColor;
uniform vec4  m_HighlandColor;
uniform vec4  m_MareColor;
uniform vec4  m_AmbientColor;
uniform float m_Roughness;
uniform float m_CraterScale;
uniform float m_CraterStrength;
uniform float m_TerrainScale;
uniform float m_SurgeStrength;
uniform float m_SpecularStrength;
uniform int   m_Octaves;

#ifdef USE_ALBEDO_MAP
uniform sampler2D m_AlbedoMap;
#endif

varying vec3 wPosition;
varying vec3 wNormal;
varying vec3 localDir;
varying vec2 texCoord;

// ---------- Hash / noise ----------

float hash1(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 19.19);
    return fract((p.x + p.y) * p.z);
}

vec3 hash3(vec3 p) {
    p = vec3(dot(p, vec3(127.1, 311.7, 74.7)),
             dot(p, vec3(269.5, 183.3, 246.1)),
             dot(p, vec3(113.5, 271.9, 124.6)));
    return fract(sin(p) * 43758.5453123);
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

float fbm(vec3 p, int octaves) {
    float sum  = 0.0;
    float amp  = 0.5;
    float freq = 1.0;
    for (int i = 0; i < octaves; i++) {
        sum  += amp * valueNoise(p * freq);
        freq *= 2.03;
        amp  *= 0.5;
    }
    return sum;
}

// ---------- Craters ----------
// 3x3x3 cell search on a jittered grid. Each cell may contain one crater;
// bowl = smooth depression, ring = raised rim just outside the bowl radius.
float craterField(vec3 p, out float rimMask) {
    vec3 cellBase = floor(p);
    float height = 0.0;
    rimMask = 0.0;

    for (int xi = -1; xi <= 1; xi++) {
        for (int yi = -1; yi <= 1; yi++) {
            for (int zi = -1; zi <= 1; zi++) {
                vec3 cell = cellBase + vec3(float(xi), float(yi), float(zi));
                vec3 rnd = hash3(cell);
                vec3 center = cell + 0.15 + rnd * 0.7;
                float radius = 0.18 + rnd.x * 0.32;
                float d = length(p - center) / radius;

                float bowl = 1.0 - smoothstep(0.0, 1.0, d);
                bowl = bowl * bowl;

                float ring = exp(-pow((d - 1.08) * 7.0, 2.0));

                height  -= bowl * 0.55;
                height  += ring * 0.22;
                rimMask += ring;
            }
        }
    }
    return height;
}

vec3 perturbNormal(vec3 baseNormal, vec3 p, float strength) {
    float eps = 0.01;
    float rimTmp;
    float h0 = craterField(p, rimTmp);
    float hx = craterField(p + vec3(eps, 0.0, 0.0), rimTmp);
    float hy = craterField(p + vec3(0.0, eps, 0.0), rimTmp);
    float hz = craterField(p + vec3(0.0, 0.0, eps), rimTmp);

    vec3 grad = vec3(hx - h0, hy - h0, hz - h0) / eps;
    vec3 tangentialGrad = grad - baseNormal * dot(grad, baseNormal);
    return normalize(baseNormal - tangentialGrad * strength);
}

// ---------- Lighting ----------
// Oren-Nayar rough diffuse: real regolith is closer to this than Lambert,
// it's what gives the Moon its flat, non-glossy look away from full phase.
float orenNayarDiffuse(vec3 N, vec3 L, vec3 V, float roughness) {
    float sigma2 = roughness * roughness;
    float A = 1.0 - 0.5 * sigma2 / (sigma2 + 0.33);
    float B = 0.45 * sigma2 / (sigma2 + 0.09);

    float NdotL = max(dot(N, L), 0.0);
    float NdotV = max(dot(N, V), 0.0);

    float angleV = acos(clamp(NdotV, 0.0, 1.0));
    float angleL = acos(clamp(NdotL, 0.0, 1.0));
    float alpha = max(angleV, angleL);
    float beta  = min(min(angleV, angleL), 1.5);

    vec3 lightPlane = normalize(L - N * NdotL);
    vec3 viewPlane  = normalize(V - N * NdotV);
    float gammaCos  = max(dot(lightPlane, viewPlane), 0.0);

    return NdotL * clamp(A + B * gammaCos * sin(alpha) * tan(beta), 0.0, 2.0);
}

void main() {
    vec3 N = normalize(wNormal);
    vec3 V = normalize(g_CameraPosition - wPosition);
    vec3 L = normalize(-m_LightDirection);

#ifdef USE_ALBEDO_MAP
    // Real lunar map drives the color; craters/maria are baked into the texture,
    // so skip the procedural fields and shade the smooth geometric normal.
    vec3 albedo = texture2D(m_AlbedoMap, texCoord).rgb;
    vec3 shadingNormal = N;
#else
    vec3 domain = localDir * m_CraterScale;
    float rimMask;
    float craterHeight = craterField(domain, rimMask);

    vec3 shadingNormal = perturbNormal(N, domain, m_CraterStrength);

    float terrain = fbm(localDir * m_TerrainScale, m_Octaves);
    float mareBlend = smoothstep(0.52, 0.68, terrain);

    vec3 albedo = mix(m_HighlandColor.rgb, m_MareColor.rgb, mareBlend);
    albedo *= 1.0 + rimMask * 0.35;
    albedo *= 1.0 - clamp(-craterHeight, 0.0, 1.0) * 0.18;
#endif

    float diffuse = orenNayarDiffuse(shadingNormal, L, V, m_Roughness);

    float phaseAngle = acos(clamp(dot(V, L), -1.0, 1.0));
    float surge = m_SurgeStrength * exp(-phaseAngle * 9.0);

    vec3 H = normalize(L + V);
    float spec = pow(max(dot(shadingNormal, H), 0.0), 24.0)
               * m_SpecularStrength * (1.0 - m_Roughness);

    vec3 color = albedo * m_LightColor.rgb * (diffuse * (1.0 + surge))
               + albedo * m_AmbientColor.rgb
               + vec3(spec);

    gl_FragColor = vec4(color, 1.0);
}
