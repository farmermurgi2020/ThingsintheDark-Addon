// where this dot of a body, car or plant is, in Viewpoint's own lengths: tiles, y up. Its camera is that of the picture before.
float deep = 1.0 / max(gl_FragCoord.w, 0.000001);
vec2 way = (gl_FragCoord.xy / mimicSize.xy * 2.0 - 1.0) * vec2(mimicSize.x / max(mimicSize.y, 1.0), 1.0) * mimicSize.z * deep;
vec3 eye = mimicEye.xyz, place = eye + mimicAhead.xyz * deep + mimicRight.xyz * way.x + mimicUp.xyz * way.y;
