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
