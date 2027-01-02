package viewpoint.render;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.*;
import viewpoint.api.render.*;
import viewpoint.api.view.Vec3;
import static org.lwjgl.opengl.GL45.*;

/** Draws the Mimic's fire and pool on this PC's graphics card and looks at the dots: our pieces of shader in a small scene of our own (floor, wall, sky), then our Java through the installed
 *  Viewpoint's own code for the sky. Nothing of Viewpoint is ours or shipped.
 *  With SCENE=<file> (main mod, tools/sim/shade.sh, DUMP) and OUT=<png>: over the body itself, on a floor, as a picture. */
public class DrawCheck {
    static int bad = 0, W = 520, H = 620;
    static float[] P, V;
    static double high = 1.5, far = 3.2;
    static AddonGpu gpu;
    static int solid;
    static double took;          // ms on the graphics card for the solid things
    static boolean exact = true;
    static final java.util.Map<String, float[]> told = new java.util.HashMap<>();
    static int unit(int type, String src) { int id = glCreateShader(type); glShaderSource(id, src); glCompileShader(id); if (glGetShaderi(id, GL_COMPILE_STATUS) == 0) { System.out.println("!! does not compile: " + glGetShaderInfoLog(id)); System.exit(1); } return id; }
    static int solid(String surface, String body) {
        String names = "uniform vec4 mimicSize, mimicBodyOne, mimicBodyTwo, mimicBodyThree, mimicHeadOne, mimicHeadTwo, mimicHeadThree; uniform vec3 mimicEye, mimicAhead, mimicRight, mimicUp;\n";
        String frag = "#version 330\nuniform sampler2D picture, depths; uniform mat4 back; uniform int exact; out vec4 colour;\n" + names
            + "struct Surface { vec3 albedo; vec3 normal; vec4 light; bool foliage; };\nstruct GBuffer { vec4 albedo; vec4 normal; vec4 light; vec4 velocity; };\nvoid one(inout Surface s, vec3 local, vec3 pos, vec3 eye) {\n" + surface + "}\n"
            + "float w;\nvoid two(inout GBuffer g) {\n" + body.replace("gl_FragCoord.w", "w") + "}\n"
            + "void main() { colour = texelFetch(picture, ivec2(gl_FragCoord.xy), 0); float z = texelFetch(depths, ivec2(gl_FragCoord.xy), 0).r; if (z >= 1.0) return; vec4 p = back * vec4(gl_FragCoord.xy / vec2(textureSize(picture, 0)) * 2.0 - 1.0, z * 2.0 - 1.0, 1.0); p /= p.w; w = 1.0 / dot(p.xyz - mimicEye, mimicAhead);\n"
            + "  if (exact == 1) { Surface s = Surface(colour.rgb, vec3(0), vec4(0), false); one(s, vec3(0), p.xyz, mimicEye); colour.rgb = s.albedo; } else { GBuffer g = GBuffer(colour, vec4(0), vec4(0), vec4(0)); two(g); colour.rgb = g.albedo.rgb; } }\n";
        int p = glCreateProgram(); glAttachShader(p, unit(GL_VERTEX_SHADER, "#version 330\nvoid main() { gl_Position = vec4(vec2((gl_VertexID << 1) & 2, gl_VertexID & 2) * 2.0 - 1.0, 0.0, 1.0); }")); glAttachShader(p, unit(GL_FRAGMENT_SHADER, frag)); glLinkProgram(p);
        if (glGetProgrami(p, GL_LINK_STATUS) == 0) { System.out.println("!! " + glGetProgramInfoLog(p)); System.exit(1); } return p;
    }
    static Targets targets;
    static Object look, painter;
    static java.lang.reflect.Method draw;
    static final double UP = 2.4494896, OX = 8000.5, OY = 9000.25, OZ = 1;          // where the scene lies in the world

    static void check(boolean ok, String what) { if (!ok) { bad++; System.out.println("!! " + what); } }

    /** One picture: what stands there (or an empty floor, a wall at `wall` tiles behind it), then ours on top. */
    static byte[] picture(byte[] col, float[] z, double wall, double t, double pool, double seen, double under) throws Exception {
        org.joml.Matrix4f inv = m(P).mul(m(V)).invert();
        byte[] c = col == null ? new byte[W * H * 4] : col.clone();
        float[] d = new float[W * H];
        org.joml.Vector3f at = new org.joml.Vector3f();
        org.joml.Matrix4f pv = m(P).mul(m(V));
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int i = y * W + x;
            d[i] = z == null ? 1 : z[i];
            inv.transformProject((x + .5f) / W * 2 - 1, (y + .5f) / H * 2 - 1, 1, at);
            double ax = at.x, ay = at.y - high, az = at.z - far, best = 1e9; int grey = 0;          // from the camera at 0, high, far
            double s = (under - high) / ay; if (s > 0 && s < best) { best = s; double fx = ax * s, fz = far + az * s; grey = (Math.floor(fx * 2) + Math.floor(fz * 2)) % 2 == 0 ? 120 : 105; }
            s = (-wall - far) / az; if (s > 0 && s < best) { best = s; grey = 150; }
            if (best > 1e8 || best * -new org.joml.Vector3f((float) ax, (float) ay, (float) az).dot(-V[2], -V[6], -V[10]) < -250) { if (d[i] >= 1) { c[i * 4] = c[i * 4 + 1] = c[i * 4 + 2] = (byte) 170; } continue; }
            pv.transformProject((float) (ax * best), (float) (high + ay * best), (float) (far + az * best), at);
            float dd = at.z * .5f + .5f;
            if (dd < d[i]) { d[i] = dd; c[i * 4] = c[i * 4 + 1] = c[i * 4 + 2] = (byte) grey; }
        }
        int ct = glCreateTextures(GL_TEXTURE_2D), dt = glCreateTextures(GL_TEXTURE_2D), fb = glCreateFramebuffers();
        glTextureStorage2D(ct, 1, GL_RGBA8, W, H); glTextureStorage2D(dt, 1, GL_DEPTH_COMPONENT32F, W, H);
        glTextureParameteri(dt, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTextureParameteri(dt, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glTextureSubImage2D(ct, 0, 0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, BufferUtils.createByteBuffer(c.length).put(c).flip());
        glTextureSubImage2D(dt, 0, 0, 0, W, H, GL_DEPTH_COMPONENT, GL_FLOAT, BufferUtils.createFloatBuffer(d.length).put(d).flip());
        glNamedFramebufferTexture(fb, GL_COLOR_ATTACHMENT0, ct, 0); glNamedFramebufferTexture(fb, GL_DEPTH_ATTACHMENT, dt, 0);
        glBindFramebuffer(GL_FRAMEBUFFER, fb); glViewport(0, 0, W, H);
        targets.depth = dt; WorldRenderer.targets = targets;
        FrameView f = new FrameView(V.clone(), P.clone(), new Vec3(0, high, far), new Vec3(OX, OY, OZ), W, H, t);
        var was = look.getClass().getDeclaredField("view"); was.setAccessible(true); was.set(null, f);
        // Lua: a clock, and where the Mimic is in the world
        call(look.getClass(), "clock", t);
        call(look.getClass(), "body", 2, OX, OY, OZ, pool, OX, OY, OZ + 1.725 / UP, seen);
        // what Viewpoint's shaders do with our pieces: colour in, colour out; the body's own dots keep clear of the surface piece
        glDisable(GL_BLEND); glDisable(GL_CULL_FACE); glDisable(GL_DEPTH_TEST);
        int pic = glCreateTextures(GL_TEXTURE_2D); glTextureStorage2D(pic, 1, GL_RGBA8, W, H); glCopyImageSubData(ct, GL_TEXTURE_2D, 0, 0, 0, 0, pic, GL_TEXTURE_2D, 0, 0, 0, 0, W, H, 1);
        int dp = glCreateTextures(GL_TEXTURE_2D); glTextureStorage2D(dp, 1, GL_R32F, W, H); glTextureSubImage2D(dp, 0, 0, 0, W, H, GL_RED, GL_FLOAT, BufferUtils.createFloatBuffer(d.length).put(d).flip());
        glNamedFramebufferTexture(fb, GL_DEPTH_ATTACHMENT, 0, 0);
        glUseProgram(solid); glBindTextureUnit(0, pic); glBindTextureUnit(1, dp);
        glUniform1i(glGetUniformLocation(solid, "picture"), 0); glUniform1i(glGetUniformLocation(solid, "depths"), 1); glUniform1i(glGetUniformLocation(solid, "exact"), exact ? 1 : 0);
        glUniformMatrix4fv(glGetUniformLocation(solid, "back"), false, inv.get(new float[16]));
        for (var e : told.entrySet()) { int u = glGetUniformLocation(solid, e.getKey()); float[] q = e.getValue(); if (q.length == 3) glUniform3f(u, q[0], q[1], q[2]); else glUniform4f(u, q[0], q[1], q[2], q[3]); }
        int va = glCreateVertexArrays(); glBindVertexArray(va); glFinish(); int q = glGenQueries(); glBeginQuery(GL_TIME_ELAPSED, q); glDrawArrays(GL_TRIANGLES, 0, 3); glEndQuery(GL_TIME_ELAPSED); took = glGetQueryObjecti64(q, GL_QUERY_RESULT) / 1e6; glDeleteQueries(q); glBindVertexArray(0); glUseProgram(0); glDeleteVertexArrays(va); glDeleteTextures(pic); glDeleteTextures(dp);
        glNamedFramebufferTexture(fb, GL_DEPTH_ATTACHMENT, dt, 0);
        DrawContext ctx = new DrawContext() {
            public DrawPoint point() { return DrawPoint.AFTER_OPAQUE; } public FrameView view() { return f; } public int width() { return W; } public int height() { return H; } public Gpu gpu() { return gpu; }
        };
        viewpoint.platform.Gl.resetState();
        GlCheck.before(); gpu.begin();
        try { draw.invoke(painter, ctx); } finally { gpu.end(); }
        String left = GlCheck.after();
        check(left == null, "left behind: " + left);
        check(!glIsEnabled(GL_BLEND) && glIsEnabled(GL_DEPTH_TEST) && glGetBoolean(GL_DEPTH_WRITEMASK), "the state is not put back");
        int e = glGetError(); check(e == 0, "GL error " + e);
        ByteBuffer o = BufferUtils.createByteBuffer(W * H * 4); glPixelStorei(GL_PACK_ALIGNMENT, 1); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, o); byte[] r = new byte[W * H * 4]; o.get(r);
        glDeleteFramebuffers(fb); glDeleteTextures(ct); glDeleteTextures(dt);
        for (int i = 0; i < W * H; i++) { int a = r[i * 4] & 255, b = r[i * 4 + 1] & 255, g = r[i * 4 + 2] & 255; if (col == null && (Math.abs(a - b) > 1 || Math.abs(a - g) > 1)) { check(false, "a colour that isn't there: " + a + " " + b + " " + g); break; } }
        return r;
    }
    static org.joml.Matrix4f m(float[] a) { return new org.joml.Matrix4f().set(a); }
    static void call(Class<?> L, String name, Object... a) throws Exception { for (var x : L.getMethods()) if (x.getName().equals(name)) x.invoke(null, a); }
    static int dot(byte[] p, double x, double y, double z) {          // how bright the dot over that place is
        org.joml.Vector3f at = m(P).mul(m(V)).transformProject((float) x, (float) y, (float) z, new org.joml.Vector3f());
        return p[((int) ((at.y * .5 + .5) * H) * W + (int) ((at.x * .5 + .5) * W)) * 4] & 255;
    }
    static void camera(double h, double f, double lookAt, double fov) { high = h; far = f; P = new org.joml.Matrix4f().perspective((float) fov, W / (float) H, .05f, 300).get(new float[16]); V = new org.joml.Matrix4f().lookAt(0, (float) h, (float) f, 0, (float) lookAt, 0, 0, 1, 0).get(new float[16]); }

    /** Where a place on the map lies in Viewpoint's lengths, with the origin as Viewpoint itself hands it to an add-on. It counts both ways across the map backwards (its water_body.glsl:
     *  world = -(uSceneOrigin.xz + p.xz)); the Mimic's fire burned on the far side of the player until 2027-01-02, and a Mimic standing on the origin didn't show it. */
    static void place() throws Exception {
        double camX = 12600.25, camY = 1370.5, camZ = 1, x = 12604, y = 1369, z = 1.5;
        FrameContext c = new FrameContext();
        c.scene = new SceneData(); c.scene.originX = -camX; c.scene.originY = camZ * UP; c.scene.originZ = -camY;          // as Viewpoint's FrameFill sets them
        c.look(new org.joml.Matrix4f(), 0, 0, 0);
        var view = AddonDraws.class.getDeclaredMethod("view", FrameContext.class); view.setAccessible(true);
        var scene = Class.forName("titd.look.Fire").getDeclaredMethod("scene", FrameView.class, double.class, double.class, double.class, double.class); scene.setAccessible(true);
        float[] is = (float[]) scene.invoke(null, view.invoke(null, c), x, y, z, 1.0);
        double[] want = { -x - c.scene.originX, z * UP - c.scene.originY, -y - c.scene.originZ };
        for (int i = 0; i < 3; i++) check(Math.abs(is[i] - want[i]) < .01, "the Mimic is put in the wrong place, " + "xyz".charAt(i) + ": " + is[i] + " instead of " + want[i]);
    }

    public static void main(String[] a) throws Exception {
        GLFW.glfwInit(); GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, 0);
        long w = GLFW.glfwCreateWindow(64, 64, "", 0, 0); GLFW.glfwMakeContextCurrent(w); GL.createCapabilities();
        var un = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); un.setAccessible(true);
        targets = (Targets) ((sun.misc.Unsafe) un.get(null)).allocateInstance(Targets.class);
        var asks = new java.util.Properties(); try (var in = new FileInputStream(a[1])) { asks.load(in); }          // as much graphics memory as it asks for
        viewpoint.platform.Pool.ADDON_GPU.grant(1, Long.parseLong(asks.getProperty("draw.gpuMiB", "0")) << 20);
        gpu = new AddonGpu(1, "titd-mimic-look");
        look = Class.forName("titd.look.Look").getConstructor().newInstance();
        var made = Class.forName("titd.look.Fire").getDeclaredConstructor(); made.setAccessible(true); painter = made.newInstance(); draw = painter.getClass().getDeclaredMethod("draw", DrawContext.class); draw.setAccessible(true);
        var now = look.getClass().getDeclaredField("now"); now.setAccessible(true); now.set(null, look);
        for (String s : new String[] { "size", "eye", "ahead", "right", "up" }) { var f = look.getClass().getDeclaredField(s); f.setAccessible(true); f.set(look, value("mimic" + Character.toUpperCase(s.charAt(0)) + s.substring(1))); }
        for (String s : new String[] { "bodies", "heads" }) { var f = look.getClass().getDeclaredField(s); f.setAccessible(true); for (int i = 0; i < 3; i++) ((Object[]) f.get(look))[i] = value((s.equals("bodies") ? "mimicBody" : "mimicHead") + new String[] { "One", "Two", "Three" }[i]); }
        solid = solid(java.nio.file.Files.readString(java.nio.file.Path.of(a[0], "surface.glsl")), java.nio.file.Files.readString(java.nio.file.Path.of(a[0], "body.glsl")));
        if (System.getenv("SCENE") != null) { scene(); return; }

        place();
        camera(1.5, 3.2, .93, 1.05);
        byte[] empty = picture(null, null, 6, 3, -1, 1, 0), fire = picture(null, null, 6, 3, 1, 1, 0), calm = picture(null, null, 6, 3, 3, 1, 0), air = picture(null, null, 6, 3, 0, 1, 0), faint = picture(null, null, 6, 3, 1, .5, 0), gone = picture(null, null, 6, 3, 1, 0, 0), before = picture(null, null, -.6, 3, 1, 1, 0), above = picture(null, null, 6, 3, 3, 1, -3), bare = picture(null, null, 6, 3, -1, 1, -3);
        check(java.util.Arrays.equals(empty, gone), "a hidden Mimic still burns");
        double cy = .93 + .4; cy = Math.max(1.725 - .42, .3);          // the point the fire comes from
        check(dot(fire, 0, cy, 0) < 8, "the middle isn't black: " + dot(fire, 0, cy, 0));
        check(dot(fire, 1.4, .9, 0) == dot(empty, 1.4, .9, 0), "the fire ends with an edge at its side");
        // further in is darker, on the whole
        double[] ring = new double[4]; double[] R = { .35, .6, .85, 1.1 };
        for (int k = 0; k < 4; k++) for (int n = 0; n < 72; n++) { double t = (n / 71. - .5) * Math.PI, x = Math.sin(t) * R[k], y = cy + Math.cos(t) * R[k] * .9; ring[k] += dot(fire, x, y, 0) / (double) dot(empty, x, y, 0) / 72; }
        System.out.printf("   bright: %.2f at .35, %.2f at .6, %.2f at .85, %.2f at 1.1 tiles%n", ring[0], ring[1], ring[2], ring[3]);
        check(ring[0] < ring[1] && ring[1] < ring[2] && ring[2] < ring[3] && ring[0] < .25, "it isn't darker further in");
        check(dot(before, 0, cy, 0) == 150, "it shows through a wall in front of it");
        check(dot(faint, 0, cy, 0) > 60 && dot(faint, 0, cy, 0) < 100, "half visible isn't half");
        check(dot(calm, 0, cy, 0) == dot(empty, 0, cy, 0) && dot(calm, .2, 0, .2) < 20, "the sandbox switch: no fire, but the pool: " + dot(calm, .2, 0, .2));
        check(dot(air, .9, 0, .7) == dot(empty, .9, 0, .7), "on a wall it has a pool");
        check(java.util.Arrays.equals(above, bare), "the pool lies on a floor far below");
        exact = false; byte[] other = picture(null, null, 6, 3, 1, 1, 0); exact = true; int apart = 0; for (int i = 0; i < W * H; i++) apart = Math.max(apart, Math.abs((other[i * 4] & 255) - (fire[i * 4] & 255))); check(apart < 12, "bodies and surfaces darken differently: " + apart);
        byte[] night = picture(null, null, 500, 3, 1, 1, 0), nights = picture(null, null, 500, 3, -1, 1, 0); double sky = 0; int many = 0; for (double x = -.3; x <= .3; x += .01) for (double y = 1.5; y < 2; y += .01) { many++; sky += dot(night, x, y, 0) / (double) dot(nights, x, y, 0); } System.out.printf("   against the sky %.2f bright%n", sky / many); check(sky / many < .35, "no fire against the sky");
        // as smooth as the cloud itself: neighbouring dots on the pool hardly differ
        int worst = 0; for (double x = -1.7; x < 1.7; x += .01) for (double z = .2; z < 1.6; z += .05) { org.joml.Vector3f at = m(P).mul(m(V)).transformProject((float) x, 0, (float) z, new org.joml.Vector3f()); int i = (int) ((at.y * .5 + .5) * H) * W + (int) ((at.x * .5 + .5) * W); if (Math.abs(at.x) < .98 && Math.abs(at.y) < .98 && (empty[i * 4] & 255) == (empty[i * 4 + 4] & 255)) worst = Math.max(worst, Math.abs((calm[i * 4] & 255) - (calm[i * 4 + 4] & 255))); }
        check(worst < 14, "the pool isn't smooth: " + worst + " of 255 between neighbours"); System.out.println("   pool: at most " + worst + " of 255 from one dot to the next");
        // the layers move alike: the outer one does 0.1 s later what the next one did, so the whole is another picture, but never jumps
        byte[] later = picture(null, null, 6, 3 + 1 / 60., 1, 1, 0); long sum = 0; for (int i = 0; i < W * H; i++) sum += Math.abs((fire[i * 4] & 255) - (later[i * 4] & 255)); double step = sum / (double) (W * H); System.out.printf("   moves %.2f of 255 a picture at 60 a second%n", step); check(step > .05 && step < 4, "it stands still or jumps");
        // from close by, 1080p: what it costs
        W = 1920; H = 1080; camera(1.6, 1.3, 1.3, 1.3); picture(null, null, 6, 3, 1, 1, 0);
        double none = 9, with = 9; for (int i = 0; i < 3; i++) { picture(null, null, 6, 3, -1, 1, 0); none = Math.min(none, took); picture(null, null, 6, 3, 1, 1, 0); with = Math.min(with, took); }
        System.out.printf("   close by at 1920 x 1080: %.2f ms a picture, %.2f without a Mimic, on %s%n", with, none, glGetString(GL_RENDERER)); check(with - none < 2.5, "too slow");
        Thread.sleep(600); var f = look.getClass().getDeclaredField("told"); f.setAccessible(true); check(System.nanoTime() - f.getLong(null) > 500_000_000L, "silence");
        System.out.println(bad == 0 ? "   the fire and the pool draw as they should" : "   " + bad + " problems");
        System.exit(bad == 0 ? 0 : 1);
    }
    static Object value(String name) { told.put(name, new float[name.matches("mimic(Size|Body.*|Head.*)") ? 4 : 3]); return java.lang.reflect.Proxy.newProxyInstance(DrawCheck.class.getClassLoader(), new Class<?>[] { ShaderValue.class }, (p, m, x) -> { if (((float[]) x[0]).length != told.get(name).length) throw new IllegalArgumentException(name); told.put(name, ((float[]) x[0]).clone()); return p; }); }

    static void scene() throws Exception {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(System.getenv("SCENE"))))) {
            int poses = in.readInt(), rows = in.readInt(); W = in.readInt(); H = in.readInt(); P = new float[16]; V = new float[16];
            for (int i = 0; i < 16; i++) P[i] = in.readFloat(); for (int i = 0; i < 16; i++) V[i] = in.readFloat(); high = in.readFloat(); far = in.readFloat(); in.readFloat();
            BufferedImage out = new BufferedImage(W * poses, H * rows, BufferedImage.TYPE_INT_RGB);
            for (int L = 0; L < rows; L++) for (int k = 0; k < poses; k++) {
                byte[] c = new byte[W * H * 4]; in.readFully(c); float[] z = new float[W * H]; for (int i = 0; i < z.length; i++) z[i] = in.readFloat(); float t = in.readFloat();
                byte[] r = picture(c, z, 3, t, 1, 1, 0);
                for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int i = ((H - 1 - y) * W + x) * 4; out.setRGB(k * W + x, L * H + y, (r[i] & 255) << 16 | (r[i + 1] & 255) << 8 | r[i + 2] & 255); }
            }
            javax.imageio.ImageIO.write(out, "png", new File(System.getenv("OUT"))); System.out.println("drawn: " + System.getenv("OUT"));
        }
    }
}
