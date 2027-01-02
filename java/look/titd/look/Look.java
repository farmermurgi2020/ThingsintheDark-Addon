package titd.look;

import viewpoint.api.Addon;
import viewpoint.api.AddonContext;
import viewpoint.api.lua.LuaExport;
import viewpoint.api.render.DrawPoint;
import viewpoint.api.render.ShaderValue;
import viewpoint.api.render.ShaderValues;
import viewpoint.api.render.SnippetPoint;
import viewpoint.api.render.ValueKind;

/** The Mimic's look in Project Viewpoint (owner, 2027-01-02): its own eyes and teeth shine, the flames on its skin and its pool move. All of it happens in
 *  mimic.glsl (tools/build-look.sh puts its text into the class Glsl); this class only tells it where the camera and the Mimics are, which the Lua side asks the main mod for. */
@LuaExport(name = "TitDMimicLook")
public final class Look implements Addon {
    private static final String[] NUMBERS = { "One", "Two", "Three" };
    private static volatile int wide, high;            // the picture being drawn, in dots
    private static Look now;
    private ShaderValue size, ahead, right, up;
    private final ShaderValue[] bodies = new ShaderValue[3], heads = new ShaderValue[3];

    @Override
    public void enable(AddonContext context) throws Exception {
        ShaderValues values = context.shaders().values();
        size = values.declare("mimicSize", ValueKind.VEC2);
        ahead = values.declare("mimicAhead", ValueKind.VEC3);
        right = values.declare("mimicRight", ValueKind.VEC4);
        up = values.declare("mimicUp", ValueKind.VEC4);
        for (int i = 0; i < 3; i++) {
            bodies[i] = values.declare("mimicBody" + NUMBERS[i], ValueKind.VEC4);
            heads[i] = values.declare("mimicHead" + NUMBERS[i], ValueKind.VEC3);
        }
        context.shaders().snippets().add(SnippetPoint.GBUFFER_END, "mimic", Glsl.MIMIC, "model");
        context.render().draw(DrawPoint.AFTER_OPAQUE, c -> { wide = c.width(); high = c.height(); });
        now = this;
    }

    @Override
    public void disable() {
        now = null;
    }

    /** Is it switched on and has it drawn a picture? */
    @LuaExport
    public static boolean on() {
        return now != null && wide > 1;
    }

    /** The camera: ahead, right, up in tiles, the tangent of half its angle of view, a clock in seconds. */
    @LuaExport
    public static void camera(double ax, double ay, double az, double rx, double ry, double ux, double uy, double uz, double tan, double clock) {
        if (now == null) return;
        now.size.set(wide, high);
        now.ahead.set((float) ax, (float) ay, (float) az);
        now.right.set((float) rx, (float) ry, 0, (float) clock);
        now.up.set((float) ux, (float) uy, (float) uz, (float) tan);
    }

    /** Mimic 1 to 3, seen from the camera: where it stands, how much of its pool there is (0 to 1, and 2 more without the blaze behind it; below 0: no Mimic), the middle of its head. */
    @LuaExport
    public static void body(int i, double x, double y, double z, double pool, double hx, double hy, double hz) {
        if (now == null || i < 1 || i > 3) return;
        now.bodies[i - 1].set((float) x, (float) y, (float) z, pool < 0 ? 0 : (float) (1 + pool));
        now.heads[i - 1].set((float) hx, (float) hy, (float) hz);
    }
}
