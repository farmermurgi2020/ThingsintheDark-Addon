// The Mimic in Viewpoint: its eyes and teeth shine, the flames on its skin move. The large fire and the pool: dark.glsl. Runs at the end of the shader for everybody's body, so first:
// does this point belong to a Mimic? By its place (near one of up to three), then by the colour the mod's second skin has there (../tools of the main mod,
// mimic_pool_skin.py). Lengths in tiles, y up.
//WHERE
vec4 body[3] = vec4[3](mimicBodyOne, mimicBodyTwo, mimicBodyThree);
vec3 head[3] = vec3[3](mimicHeadOne.xyz, mimicHeadTwo.xyz, mimicHeadThree.xyz);
vec3 there = vec3(mimicHeadOne.w, mimicHeadTwo.w, mimicHeadThree.w);          // how much of its fire there is: fades when it dies; shine and small flames are out at half of it
int mine = -1;
if (mimicSize.x > 1.0) for (int i = 0; i < 3; i++) if (body[i].w > 0.5 && distance(place, body[i].xyz + vec3(0.0, 0.9, 0.0)) < 2.4) mine = i;
if (mine >= 0) {
  vec3 c = g.albedo.rgb;
  float still = clamp(there[mine] * 2.0 - 1.0, 0.0, 1.0);
  // soft, as a fine grain that changes with every picture, like everything see-through on a body here
  float grain = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233)) + fract(mimicSize.w * 7.31) * 61.7) * 43758.5453);
  vec3 off = abs(c - c.b - vec3(6.0, -6.0, 0.0) / 255.0);
  float both = c.r + c.b;
  bool calm = body[mine].w > 2.5;          // without the blaze (sandbox)
  if (c.g > 0.28 && max(off.r, off.g) < 2.6 / 255.0 && distance(place, head[mine]) < 0.75) {
    g.albedo = vec4(vec3(c.b), grain < still ? 0.25 : g.albedo.a);
  } else if (both > 0.03 && distance(place, body[mine].xyz + vec3(0.0, 0.8, 0.0)) < 2.2 && c.g < 0.25 * both && c.r > 0.27 * both && c.b > 0.27 * both && c.r < 0.5 * both && both < 0.81) {
    // a flame on its skin: whirls rise through it on its left and right and roll it up. The same sums are in the main mod (tools/shaders/mimic.frag, fire)
    float high = clamp(c.g / both / 0.22, 0.0, 1.0), passed = both / 0.7843, t = mimicSize.w, turn = t * 0.8;
    vec3 from = place - body[mine].xyz;
    vec2 p = vec2((c.r / both - 0.28) / 0.21 * 2.0 - 1.0, high), q = vec2(p.x * 0.34, high);
    float own = dot(from, vec3(1.9, 0.9, 1.5)) + 20.0;
    for (int i = 0; i < 4; i++) {
      float n = float(i), s = fract(turn + n * 0.25 + own * 0.618), hand = mod(n, 2.0) < 0.5 ? 1.0 : -1.0;
      vec2 d = q - vec2(hand * (0.15 + 0.05 * sin(own * 5.0 + n * 2.0)), 1.25 * s - 0.05);
      float a = hand * 1.1 * sin(3.14159 * s) * exp(-dot(d, d) / 0.03);
      q += vec2(d.x * cos(a) - d.y * sin(a), d.x * sin(a) + d.y * cos(a)) - d;
    }
    q.x += 0.05 * q.y * sin(6.2832 * (turn + own * 0.37) - 5.0 * q.y);
    float thin = abs(q.x) / (0.30 * max(1.0 - 0.8 * q.y, 0.08));
    float much = 0.9 * (1.0 - smoothstep(0.0, 1.0, thin)) * smoothstep(-0.04, 0.3, q.y) * (1.0 - smoothstep(0.3, 1.0, q.y))
        * (1.0 - smoothstep(0.55, 1.0, abs(p.x))) * smoothstep(0.0, 0.25, high) * (1.0 - smoothstep(0.85, 1.0, high)) - 0.03;
    if (both < 0.35) much = 0.0;          // the rim of a picture
    if (!calm) much *= 1.0 - smoothstep(0.55, 0.95, from.y);          // higher up the layers behind it do this, without grain
    much *= still;
    if (grain * max(passed, 0.75) >= much) discard;
    g.albedo.rgb = vec3(0.0);
  } else if (!calm) {
    // its own skin: the innermost and darkest flames behind it (layers.glsl) lick over it too, without grain. Not over the face, and not over who stands beside it
    vec3 along = head[mine] - body[mine].xyz, at = place - body[mine].xyz;
    float beside = distance(at, along * clamp(dot(at, along) / max(dot(along, along), 0.01), 0.0, 1.0));
    float much = SKIN * clamp(there[mine], 0.0, 1.0) * (1.0 - smoothstep(0.3, 0.5, beside)) * smoothstep(0.2, 0.36, distance(place, head[mine]));
    if (much > 0.0) {
      vec3 centre = vec3(mix(body[mine].x, head[mine].x, 0.5), max(head[mine].y - 0.42, body[mine].y + 0.3), mix(body[mine].z, head[mine].z, 0.5));
      vec2 flat_ = centre.xz - eye.xz;
      float near = max(length(flat_), 0.001);
      vec3 onto = eye + (place - eye) * (near / max(dot(place.xz - eye.xz, flat_ / near), 0.05)) - centre;
      vec2 p = vec2(dot(onto.xz, vec2(-flat_.y, flat_.x) / near), onto.y) / LEAST;
      float t = mimicSize.w, turn = t * 0.8, own = 20.0 + 0.6 * sin(t * 0.13), left = 1.0;
      //BLAZE
      g.albedo.rgb *= 1.0 - much * (1.0 - left);
    }
  }
}
