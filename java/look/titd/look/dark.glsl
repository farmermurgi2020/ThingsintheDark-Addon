// Darkens what lies behind the Mimic's fire, and the floor under it (owner, 2027-01-02: smooth, in layers). Runs for everything solid that Viewpoint draws: place = where this dot is,
// eye = the camera, both in tiles, y up; what comes out is `keep`, how much of its colour stays. Without dots or edges, at any strength, and whoever stands in front stays as they are.
float keep = 1.0;
vec4 stand[3] = vec4[3](mimicBodyOne, mimicBodyTwo, mimicBodyThree);
vec4 face[3] = vec4[3](mimicHeadOne, mimicHeadTwo, mimicHeadThree);
if (mimicSize.x > 1.0) for (int b = 0; b < 3; b++) {
  float lies = stand[b].w - 1.0, seen = face[b].w;          // how much of its pool there is, 2 more without the fire (sandbox)
  if (lies < -0.5 || seen < 0.004) continue;
  bool calm = lies > 1.5;
  if (calm) lies -= 2.0;
  vec3 from = place - stand[b].xyz;
  if (lies > 0.01 && abs(from.x) < 1.95 && abs(from.z) < 1.95 && from.y > -0.2 && from.y < 0.1 && eye.y > stand[b].y) {
    // the pool: tongues that creep outwards, torn at the edge. The sums are those of the main mod (tools/shaders/mimic.frag)
    vec2 p = from.xz / 1.95 / mix(0.35, 1.0, lies);
    float r = length(p), t = mimicSize.w * 0.22, cloud[2];
    vec2 to = p / max(r, 0.001), ask[2] = vec2[2](to * 2.6 + vec2(t, -t), to * 5.5 + vec2(r * 2.0 - t * 2.0, t));
    for (int i = 0; i < 2; i++) {
      vec2 k = floor(ask[i]), f = ask[i] - k;
      f = f * f * (3.0 - 2.0 * f);
      vec4 n = fract(sin(vec4(dot(k, vec2(41.3, 289.1)), dot(k + vec2(1.0, 0.0), vec2(41.3, 289.1)), dot(k + vec2(0.0, 1.0), vec2(41.3, 289.1)), dot(k + 1.0, vec2(41.3, 289.1)))) * 437.58);
      cloud[i] = mix(mix(n.x, n.y, f.x), mix(n.z, n.w, f.x), f.y);
    }
    float tongue = cloud[0] * 0.65 + cloud[1] * 0.35;
    keep *= 1.0 - seen * clamp(lies * 3.0, 0.0, 1.0) * 0.93 * (1.0 - smoothstep(0.22 + 0.36 * tongue, 0.52 + 0.46 * tongue, r)) * (1.0 - smoothstep(0.85, 1.0, r))
        * smoothstep(-0.2, -0.1, from.y) * (1.0 - smoothstep(0.05, 0.1, from.y));
  }
  if (calm) continue;
  // the fire: as on an upright picture through the middle of the body that faces the camera; where does the line from the camera to this dot cross it?
  vec3 centre = vec3(mix(stand[b].x, face[b].x, 0.5), max(face[b].y - 0.42, stand[b].y + 0.3), mix(stand[b].z, face[b].z, 0.5));
  vec2 flat_ = centre.xz - eye.xz;
  float near = max(length(flat_), 0.001), behind = dot(place.xz - eye.xz, flat_ / near) - near;
  if (behind <= 0.0) continue;
  vec3 onto = eye + (place - eye) * (near / (near + behind)) - centre;
  vec2 q0 = vec2(dot(onto.xz, vec2(-flat_.y, flat_.x) / near), onto.y);
  if (abs(q0.x) > 1.45 || q0.y < -1.15 || q0.y > 1.7) continue;
  float through = 1.0;
  //LAYERS
  keep *= 1.0 - seen * (1.0 - through) * smoothstep(0.0, 0.15, behind);
}
