#import "Common/ShaderLib/GLSLCompat.glsllib"

uniform mat4 g_WorldViewProjectionMatrix;
uniform mat4 g_WorldMatrix;
uniform mat3 g_NormalMatrix;
uniform mat4 g_WorldViewMatrix;
uniform vec3 g_CameraPosition;

in vec3 inPosition;
in vec3 inNormal;
in vec2 inTexCoord;

out vec2 texCoord;
out vec3 worldNormal;
out vec3 worldPosition;
out float viewDistance;
out float slope;

void main() {
    vec4 worldPos4 = g_WorldMatrix * vec4(inPosition, 1.0);
    worldPosition = worldPos4.xyz;

    worldNormal = normalize(g_NormalMatrix * inNormal);

    // slope: 1.0 = flat ground, 0.0 = vertical cliff face
    slope = clamp(dot(worldNormal, vec3(0.0, 1.0, 0.0)), 0.0, 1.0);

    texCoord = inTexCoord;

    viewDistance = distance(g_CameraPosition, worldPosition);

    gl_Position = g_WorldViewProjectionMatrix * vec4(inPosition, 1.0);
}