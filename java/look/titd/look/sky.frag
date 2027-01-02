#version 330
// It is drawn as if it stood far out, behind everything solid, as a fine grain that changes with every picture: see-through pictures of its own an add-on can have only with a warning.
in vec2 at;
uniform float fClock, fSeen, fDepth;
out vec4 colour;
void main() {
  vec2 q0 = at;
  float through = 1.0;
  //LAYERS
  float grain = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233)) + fract(fClock * 7.31) * 61.7) * 43758.5453);
  if (grain >= (1.0 - through) * fSeen - 0.01) discard;
  gl_FragDepth = fDepth;
  colour = vec4(0.0, 0.0, 0.0, 1.0);
}
