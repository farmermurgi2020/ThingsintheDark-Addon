// Out of one point, each layer further in is smaller and darker; all move alike, each one outwards 0.1 s later (owner, 2027-01-02). q0: tiles from the point; through: what shines through. The darkest first: where that is black already, the others don't matter.
for (int k = 0; k < LAYERS; k++) {
  vec2 p = q0 / SIZES[k];
  if (through < 0.01) break;
  if (dot(p, p) > 3.1) continue;
  float t = CLOCK - 0.1 * float(k), turn = t * 0.8, own = 20.0 + 0.6 * sin(t * 0.13);
  float left = 1.0 - 0.85 * (1.0 - smoothstep(0.15, 0.68, length(vec2(p.x, p.y > 0.0 ? p.y * 0.8 : p.y))));
  //BLAZE
  through *= 1.0 - DARKS[k] * (1.0 - left);
}
