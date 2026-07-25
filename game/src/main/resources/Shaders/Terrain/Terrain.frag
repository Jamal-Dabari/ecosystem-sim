#import "Common/ShaderLib/GLSLCompat.glsllib"

uniform sampler2D m_RockTex;
uniform sampler2D m_RockNormal;
uniform sampler2D m_MudTex;
uniform sampler2D m_MudNormal;
uniform sampler2D m_GrassTex;
uniform sampler2D m_GrassNormal;

#ifdef HAS_SPLATMAP
uniform sampler2D m_SplatMap;
#endif

uniform float m_TexScale;

uniform vec3 m_LightDir;
uniform vec3 m_LightColor;
uniform vec3 m_AmbientColor;

uniform vec3 m_GradeShadowTint;
uniform vec3 m_GradeHighlightTint;
uniform float m_Desaturation;

uniform float m_Wetness;
uniform vec3 m_WetTint;
uniform float m_WetSpecPower;

uniform float m_SlopeThreshold;
uniform float m_SlopeSharpness;

uniform vec3 m_FogColor;
uniform float m_FogDensity;
uniform float m_RimStrength;
uniform vec3 m_RimColor;

in vec2 texCoord;
in vec3 worldNormal;
in vec3 worldPosition;
in float viewDistance;
in float slope;

out vec4 fragColor;

// Standard luminance-preserving desaturation
vec3 desaturate(vec3 color, float amount) {
    float luma = dot(color, vec3(0.299, 0.587, 0.114));
    return mix(color, vec3(luma), amount);
}

void main() {
    vec2 uv = texCoord * m_TexScale;

    vec3 rockCol  = texture2D(m_RockTex,  uv).rgb;
    vec3 mudCol   = texture2D(m_MudTex,   uv).rgb;
    vec3 grassCol = texture2D(m_GrassTex, uv).rgb;

    // --- Blend weights ---
    // Start from splat map if present, otherwise fall back to a pure slope-driven blend
    #ifdef HAS_SPLATMAP
        vec3 mask = texture2D(m_SplatMap, texCoord).rgb; // r=mud g=grass b=rock
        float mudWeight   = mask.r;
        float grassWeight = mask.g;
        float rockWeight   = mask.b;
    #else
        float mudWeight = 0.5;
        float grassWeight = 0.5;
        float rockWeight = 0.0;
    #endif

    // Steep slopes push everything toward bare rock, regardless of splat mask —
    // this is what reads as "cliffs and scree" rather than "grass painted on a wall"
    float slopeRock = smoothstep(m_SlopeThreshold - (1.0 / m_SlopeSharpness),
                                   m_SlopeThreshold + (1.0 / m_SlopeSharpness),
                                   1.0 - slope);
    rockWeight = clamp(rockWeight + slopeRock, 0.0, 1.0);
    mudWeight *= (1.0 - slopeRock);
    grassWeight *= (1.0 - slopeRock);

    float totalWeight = max(mudWeight + grassWeight + rockWeight, 0.0001);
    mudWeight /= totalWeight;
    grassWeight /= totalWeight;
    rockWeight /= totalWeight;

    vec3 albedo = rockCol * rockWeight + mudCol * mudWeight + grassCol * grassWeight;

    // --- Wetness: darkens + desaturates further, adds a tight specular sheen ---
    // Pooled water reads strongly in mud areas; rock and grass wet less visibly
    float wetMask = m_Wetness * clamp(mudWeight * 1.3 + rockWeight * 0.4, 0.0, 1.0);
    albedo = mix(albedo, albedo * m_WetTint, wetMask);

    // --- Lighting ---
    vec3 N = normalize(worldNormal);
    vec3 L = normalize(-m_LightDir);
    float NdotL = max(dot(N, L), 0.0);

    vec3 diffuse = m_LightColor * NdotL;
    vec3 lit = albedo * (m_AmbientColor + diffuse);

    // Wet specular highlight — sharp and narrow, not a broad glossy sheen
    vec3 V = normalize(-worldPosition);
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0), m_WetSpecPower) * wetMask;
    lit += m_LightColor * spec * 0.6;

    // --- Tonal grade: cold shadows, slightly warm-neutral highlights, pulled-down saturation ---
    // This single step does most of the "overcast, melancholic" visual signature
    vec3 graded = mix(lit * m_GradeShadowTint, lit * m_GradeHighlightTint, NdotL);
    graded = desaturate(graded, m_Desaturation);

    // --- Rim light: cool edge glow, mimics diffuse overcast skylight wrapping geometry ---
    float rim = 1.0 - max(dot(N, V), 0.0);
    rim = pow(rim, 3.0) * m_RimStrength;
    graded += m_RimColor * rim;

    // --- Distance fog: exponential, desaturated toward FogColor ---
    float fogFactor = 1.0 - exp(-m_FogDensity * viewDistance);
    fogFactor = clamp(fogFactor, 0.0, 1.0);
    vec3 finalColor = mix(graded, m_FogColor, fogFactor);

    fragColor = vec4(finalColor, 1.0);
}