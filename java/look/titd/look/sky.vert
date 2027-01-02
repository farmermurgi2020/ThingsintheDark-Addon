#version 330
// The same fire against the open sky, where nothing solid is that could be darkened: an upright picture that faces the camera. Tiles from the camera, y up.
layout(location = 0) in vec2 corner;
uniform mat4 fView, fProjection;
uniform vec3 fMiddle, fAcross;
out vec2 at;
void main() {
  at = vec2(corner.x * 1.45, 0.275 + corner.y * 1.425);
  gl_Position = fProjection * fView * vec4(fMiddle + fAcross * at.x + vec3(0.0, at.y, 0.0), 1.0);
}
