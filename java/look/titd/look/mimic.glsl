// The Mimic in Viewpoint: its eyes and teeth shine, the flames on its skin and its pool move. Runs at the end of the shader for everybody's body, so first:
// does this point belong to a Mimic? By its place (near one of up to three), then by the colour the mod's second skin has there (../tools of the main mod,
// mimic_pool_skin.py). Lengths in tiles, seen from the camera.
float deep = 1.0 / max(gl_FragCoord.w, 0.000001);
vec2 way = (gl_FragCoord.xy / mimicSize * 2.0 - 1.0) * vec2(mimicSize.x / max(mimicSize.y, 1.0), 1.0) * mimicUp.w * deep;
vec3 place = mimicAhead.xyz * deep + mimicRight.xyz * way.x + mimicUp.xyz * way.y;
vec4 body[3] = vec4[3](mimicBodyOne, mimicBodyTwo, mimicBodyThree);
vec3 head[3] = vec3[3](mimicHeadOne, mimicHeadTwo, mimicHeadThree);
int mine = -1;
if (mimicSize.x > 1.0) for (int i = 0; i < 3; i++) if (body[i].w > 0.5 && distance(place, body[i].xyz + vec3(0.0, 0.0, 0.9)) < 2.4) mine = i;
if (mine >= 0) {
  vec3 c = g.albedo.rgb;
  vec3 off = abs(c - c.b - vec3(6.0, -6.0, 0.0) / 255.0);
  float both = c.r + c.b, lies = body[mine].w - 1.0;          // lies: how much of its pool there is
  bool calm = lies > 1.5;          // without the blaze (sandbox)
  if (calm) lies -= 2.0;
  if (c.g > 0.28 && max(off.r, off.g) < 2.6 / 255.0 && distance(place, head[mine]) < 0.75) {
    g.albedo = vec4(vec3(c.b), 0.25);
  } else if (c.g < 0.008 && both > 0.34 && abs(c.r / both - 0.15) < 0.02 && (both < 0.43 || abs(both - 0.784) < 0.03)) {
    // The blaze behind it. Nine wide flames out of one point, round a dark middle (owner, 2027-01-02). Of the upright pictures through that point only the one that faces the camera shows;
    // what it shows depends only on how far from that point one looks, so it has no seams.
    vec3 from = vec3(mix(body[mine].xy, head[mine].xy, 0.5), max(head[mine].z - 0.42, body[mine].z + 0.3));
    vec2 ahead = normalize(from.xy + mimicAhead.xy * 0.001);
    vec3 sheet = cross(dFdx(place), dFdy(place));          // the way this picture faces
    float t = mimicRight.w, turn = t * 0.8, own = 20.0 + 0.6 * sin(t * 0.13);
    if (calm || abs(dot(sheet.xy, ahead)) < 0.9912 * length(sheet.xy)) discard;
    // onto the sheet that stands straight across
    vec3 onto = place * (dot(from.xy, ahead) / max(dot(place.xy, ahead), 0.05)) - from;
    vec2 p = vec2(dot(onto.xy, vec2(ahead.y, -ahead.x)), onto.z);
    float left = 1.0 - 0.85 * (1.0 - smoothstep(0.15, 0.68, length(vec2(p.x, p.y > 0.0 ? p.y * 0.8 : p.y))));
    for (int j = 0; j < 9; j++) {
      float m = float(j), h = (m + 0.5) * 0.69813 + 0.35 * sin(m * 2.4 + own) + 0.16 * sin(6.2832 * (turn + m * 0.37)), up = cos(h), wide = sin(h);
      float far = (1.05 + 0.45 * max(up, 0.0) - 0.1 * max(-up, 0.0)) * (0.88 + 0.14 * sin(m * 4.1 + own * 1.3) + 0.1 * sin(6.2832 * (turn + m * 0.618)));
      vec2 e = vec2((p.x * up - p.y * wide) / 1.5, p.x * wide + p.y * up) / far, q = e;
      if (e.y < 0.0 || e.y > 1.0 || abs(e.x) > 0.6) continue;
      float its = m * 3.7 + 2.0 + own * 0.1;
      for (int i = 0; i < 4; i++) {
        float n = float(i), s = fract(turn + n * 0.25 + its * 0.618), hand = mod(n + m, 2.0) < 0.5 ? 1.0 : -1.0;
        vec2 d = q - vec2(hand * (0.15 + 0.05 * sin(its * 5.0 + n * 2.0)), 1.25 * s - 0.05);
        float a = hand * 1.1 * sin(3.14159 * s) * exp(-dot(d, d) / 0.03);
        q += vec2(d.x * cos(a) - d.y * sin(a), d.x * sin(a) + d.y * cos(a)) - d;
      }
      q.x += 0.05 * q.y * sin(6.2832 * (turn + its * 0.37) - 5.0 * q.y);
      float thin = abs(q.x) / (0.34 * max(1.0 - 0.8 * q.y, 0.08));
      left *= 1.0 - 0.9 * (1.0 - smoothstep(0.1, 1.0, thin)) * smoothstep(-0.04, 0.14, q.y) * (1.0 - smoothstep(0.45, 1.0, q.y)) * (1.0 - smoothstep(0.85, 1.0, e.y)) * (1.0 - smoothstep(0.42, 0.6, abs(e.x)));
    }
    float grain = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233)) + fract(t * 7.31) * 61.7) * 43758.5453);
    if (grain * (both < 0.43 ? 0.75 : 1.0) >= 1.0 - left - 0.03) discard;
    g.albedo.rgb = vec3(0.0);
  } else if (both > 0.03 && distance(place, body[mine].xyz + vec3(0.0, 0.0, 0.8)) < 2.2 && c.g < 0.25 * both && c.r > 0.27 * both && c.b > 0.27 * both && both < 0.81) {
    float side = c.r / both, high = clamp(c.g / both / 0.22, 0.0, 1.0), passed = both > 0.72 ? 1.0 : both / 0.7843, t = mimicRight.w, much;
    vec3 from = place - body[mine].xyz;
    vec2 ask[2];
    float cloud[2];
    bool pool = side > 0.5;
    vec2 p = pool ? vec2((side - 0.51) / 0.21, high) * 2.0 - 1.0 : vec2((side - 0.28) / 0.21 * 2.0 - 1.0, high);
    float far = length(p), own = dot(from, vec3(1.9, 1.5, 0.9)) + 20.0;
    if (pool) {
      vec2 to = p / max(far, 0.001);
      float s = t * 0.22;
      ask[0] = to * 2.6 + vec2(s, -s);
      ask[1] = to * 5.5 + vec2(far * 2.0 - s * 2.0, s);
    }
    if (pool) for (int i = 0; i < 2; i++) {
      vec2 k = floor(ask[i]), f = ask[i] - k;
      f = f * f * (3.0 - 2.0 * f);
      vec4 n = fract(sin(vec4(dot(k, vec2(41.3, 289.1)), dot(k + vec2(1.0, 0.0), vec2(41.3, 289.1)), dot(k + vec2(0.0, 1.0), vec2(41.3, 289.1)), dot(k + 1.0, vec2(41.3, 289.1)))) * 437.58);
      cloud[i] = mix(mix(n.x, n.y, f.x), mix(n.z, n.w, f.x), f.y);
    }
    if (pool) {
      float less = mix(0.35, 1.0, lies), tongue = cloud[0] * 0.65 + cloud[1] * 0.35;
      far /= less;
      much = clamp(lies * 3.0, 0.0, 1.0) * (1.0 - smoothstep(0.22 + 0.36 * tongue, 0.52 + 0.46 * tongue, far)) * (1.0 - smoothstep(0.85, 1.0, far));
    } else {
      // black fire: whirls rise through a flame on its left and right and roll it up. The same sums are in the main mod (tools/shaders/mimic.frag, fire)
      float turn = t * 0.8;
      vec2 q = vec2(p.x * 0.34, high);
      for (int i = 0; i < 4; i++) {
        float n = float(i), s = fract(turn + n * 0.25 + own * 0.618), hand = mod(n, 2.0) < 0.5 ? 1.0 : -1.0;
        vec2 d = q - vec2(hand * (0.15 + 0.05 * sin(own * 5.0 + n * 2.0)), 1.25 * s - 0.05);
        float a = hand * 1.1 * sin(3.14159 * s) * exp(-dot(d, d) / 0.03);
        q += vec2(d.x * cos(a) - d.y * sin(a), d.x * sin(a) + d.y * cos(a)) - d;
      }
      q.x += 0.05 * q.y * sin(6.2832 * (turn + own * 0.37) - 5.0 * q.y);
      float thin = abs(q.x) / (0.30 * max(1.0 - 0.8 * q.y, 0.08));
      much = 0.9 * (1.0 - smoothstep(0.0, 1.0, thin)) * smoothstep(-0.04, 0.3, q.y) * (1.0 - smoothstep(0.3, 1.0, q.y))
          * (1.0 - smoothstep(0.55, 1.0, abs(p.x))) * smoothstep(0.0, 0.25, high) * (1.0 - smoothstep(0.85, 1.0, high)) - 0.03;
    }
    if (both < 0.35) much = 0.0;          // the rim of a picture
    // soft, as a fine grain that changes with every picture, like everything see-through here
    float grain = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233)) + fract(t * 7.31) * 61.7) * 43758.5453);
    if (grain * (pool ? passed : max(passed, 0.75)) >= much) discard;
    g.albedo.rgb = vec3(0.0);
  }
}
