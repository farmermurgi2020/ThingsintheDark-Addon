package titd.look;

import java.util.concurrent.atomic.AtomicReferenceArray;
import viewpoint.api.Addon;
import viewpoint.api.AddonContext;
import viewpoint.api.lua.LuaExport;
import viewpoint.api.render.DrawPoint;
import viewpoint.api.render.FrameView;
import viewpoint.api.render.ShaderValue;
import viewpoint.api.render.ShaderValues;
import viewpoint.api.render.SnippetPoint;
import viewpoint.api.render.ValueKind;

/** The Mimic's look in Project Viewpoint (owner, 2027-01-02): its own eyes and teeth shine and flames move on its skin (mimic.glsl, for bodies); the large fire behind it, in layers, and
 *  the pool under it darken whatever lies there (dark.glsl, for everything solid; against the sky Fire draws it). tools/make-glsl.js puts the texts into the class Glsl.
 *  Where the Mimics are, the Lua side asks the main mod. */
@LuaExport(name = "TitDMimicLook")
public final class Look implements Addon {
    static final double UP = 2.4494896;          // one floor, in tiles
    private static final String[] NUMBERS = { "One", "Two", "Three" };
    private static Look now;
    /** What the Lua side said last, read while drawing. Per Mimic: where it stands (height in floors), its pool, its head, how visible it is. */
    static final AtomicReferenceArray<double[]> stands = new AtomicReferenceArray<>(3);
    static volatile double clock;
    static volatile long told;
    /** Viewpoint's camera in the last picture. Values for the shaders may be set only on the game's main thread, so the Lua side's calls do it. */
    static volatile FrameView view;
    private ShaderValue size, eye, ahead, right, up;
    private final ShaderValue[] bodies = new ShaderValue[3], heads = new ShaderValue[3];

    @Override
    public void enable(AddonContext context) throws Exception {
        ShaderValues values = context.shaders().values();
        size = values.declare("mimicSize", ValueKind.VEC4);          // the picture's width and height, the tangent of half the angle of view, a clock
        eye = values.declare("mimicEye", ValueKind.VEC3);
        ahead = values.declare("mimicAhead", ValueKind.VEC3);
        right = values.declare("mimicRight", ValueKind.VEC3);
        up = values.declare("mimicUp", ValueKind.VEC3);
        for (int i = 0; i < 3; i++) {
            bodies[i] = values.declare("mimicBody" + NUMBERS[i], ValueKind.VEC4);
            heads[i] = values.declare("mimicHead" + NUMBERS[i], ValueKind.VEC4);
            stands.set(i, null);
        }
        context.shaders().snippets().add(SnippetPoint.GBUFFER_END, "mimic", Glsl.MIMIC, "model");
        context.shaders().snippets().add(SnippetPoint.GBUFFER_END, "mimic-dark", Glsl.BODY, "model", "vehicle", "grass", "snow layer", "snow layer tessellated", "snow wake");
        context.shaders().snippets().add(SnippetPoint.SURFACE, "mimic-dark-surface", Glsl.SURFACE, "gbuffer");
        context.render().draw(DrawPoint.AFTER_OPAQUE, new Fire());
        now = this;
    }

    @Override
    public void disable() {
        now = null;
        view = null;
    }

    /** Is it switched on and has it drawn a picture? */
    @LuaExport
    public static boolean on() {
        return now != null && view != null;
    }

    /** Every picture while there is a Mimic: a clock in seconds. */
    @LuaExport
    public static void clock(double seconds) {
        clock = seconds;
        told = System.nanoTime();
        FrameView f = view;
        if (now == null || f == null) return;
        float[] v = f.view();
        now.size.set(f.frameWidth(), f.frameHeight(), 1 / f.projection()[5], (float) seconds);
        now.eye.set((float) f.eye().x(), (float) f.eye().y(), (float) f.eye().z());
        now.right.set(v[0], v[4], v[8]);
        now.up.set(v[1], v[5], v[9]);
        now.ahead.set(-v[2], -v[6], -v[10]);
    }

    /** Mimic 1 to 3, in the world, heights in floors: where it stands, how much of its pool there is (0 to 1, and 2 more without the fire behind it; below 0: no Mimic), the middle of its head, how visible it is (0 to 1). */
    @LuaExport
    public static void body(int i, double x, double y, double z, double pool, double hx, double hy, double hz, double seen) {
        if (i < 1 || i > 3) return;
        stands.set(i - 1, pool < 0 ? null : new double[] { x, y, z, pool, hx, hy, hz, seen });
        FrameView f = view;
        if (now == null || f == null) return;
        now.bodies[i - 1].set(pool < 0 ? new float[4] : Fire.scene(f, x, y, z, 1 + pool));
        now.heads[i - 1].set(pool < 0 ? new float[4] : Fire.scene(f, hx, hy, hz, seen));
    }
}
