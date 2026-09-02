#import "Common/ShaderLib/GLSLCompat.glsllib"

uniform mat4 g_WorldViewProjectionMatrix;
uniform mat4 g_WorldMatrix;
uniform mat3 g_NormalMatrix;

attribute vec3 inPosition;
attribute vec3 inNormal;
attribute vec2 inTexCoord;

varying vec3 wPosition;
varying vec3 wNormal;
varying vec3 localDir;
varying vec2 texCoord;

void main() {
    vec4 modelPos = vec4(inPosition, 1.0);

    gl_Position = g_WorldViewProjectionMatrix * modelPos;

    wPosition = (g_WorldMatrix * modelPos).xyz;
    wNormal   = normalize(g_NormalMatrix * inNormal);

    // Direction on the *local* unit sphere. Using local space (rather than
    // world space or UVs) keeps the crater field stable under
    // translation/rotation and seamless at the UV poles/seams.
    localDir = normalize(inPosition);

    texCoord = inTexCoord;
}
