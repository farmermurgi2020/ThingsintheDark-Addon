package viewpoint.platform;

import java.lang.reflect.Proxy;
import java.util.*;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.*;
import viewpoint.api.*;
import viewpoint.api.render.*;

/** Switches our add-on on with a pretend Viewpoint around it, takes the pieces of shader it registers, and lets the installed Viewpoint put them into its real shaders and link those on this
 *  PC's graphics card, as it does in the game. Nothing of Viewpoint is ours or shipped. */
public class LinkCheck {
    static final List<StageSnippets.Value> values = new ArrayList<>();
    static final List<Object[]> pieces = new ArrayList<>();

    @SuppressWarnings("unchecked")
    static <T> T pretend(Class<T> c) {
        return (T) Proxy.newProxyInstance(LinkCheck.class.getClassLoader(), new Class<?>[] { c }, (p, m, a) -> {
            if (m.getName().equals("declare")) { values.add(new StageSnippets.Value((String) a[0], ((ValueKind) a[1]).name().toLowerCase(), "addon_titd_" + a[0])); return pretend(ShaderValue.class); }
            if (m.getName().equals("add")) { pieces.add(a); return null; }
            return m.getReturnType().isInterface() ? pretend(m.getReturnType()) : null;
        });
    }

    public static void main(String[] a) throws Exception {
        GLFW.glfwInit(); GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, 0);
        long w = GLFW.glfwCreateWindow(64, 64, "", 0, 0); GLFW.glfwMakeContextCurrent(w); GL.createCapabilities();
        ((Addon) Class.forName("titd.look.Look").getConstructor().newInstance()).enable(pretend(AddonContext.class));
        String[][] all = { { "gbuffer", "mesh.vert", "gbuffer.frag" }, { "model", "model.vert", "model_gbuffer.frag" }, { "vehicle", "model.vert", "vehicle_gbuffer.frag" }, { "grass", "grass.vert", "grass.frag" }, { "snow layer", "snow_layer.vert", "snow_layer.frag" }, { "snow layer tessellated", "snow_layer_tess.vert", "snow_layer.tesc", "snow_layer.tese", "snow_layer.frag" }, { "snow wake", "snow_wake.vert", "snow_wake.frag" } };
        int bad = 0, linked = 0;
        for (String look : a.length > 0 ? a : new String[] { ShaderPacks.DEFAULT }) {
            ShaderPacks.useBuiltIn(look);
            for (String[] p : all) {
                StageSnippets.publish(List.of());
                GlProgram with = p.length == 3 ? GlProgram.create(p[0], p[1], p[2]) : GlProgram.tessellated(p[0], p[1], p[2], p[3], p[4]);
                if (with.id() == 0) { bad++; System.out.println("!! " + p[0] + " doesn't link even without us (the test, not the add-on): " + GlProgram.lastError()); continue; }
                List<StageSnippets.Snippet> mine = new ArrayList<>();
                int n = 0;
                for (Object[] s : pieces) { Set<String> to = new HashSet<>(Arrays.asList((String[]) s[3])); mine.add(new StageSnippets.Snippet("titd-mimic-look", "addon_titd_" + n++, ((SnippetPoint) s[0]).id(), (String) s[2], to, values)); }
                StageSnippets.publish(mine);
                Boolean again = with.relink();          // as in the game: first linked without, then once more with the pieces
                StageSnippets.Failure f = StageSnippets.takeFailure();
                with.use();
                boolean there = with.has("addon_titd_mimicBodyTwo");
                if (f != null || Boolean.FALSE.equals(again) || with.id() == 0 || !there) { bad++; System.out.println("!! " + look + ", " + p[0] + ": " + (f != null ? f : with.id() == 0 ? GlProgram.lastError() : "our piece is not in it")); } else linked++;
            }
        }
        System.out.println("   " + linked + " of Viewpoint's shaders link with our pieces in them, " + bad + " problems");
        System.exit(bad == 0 ? 0 : 1);
    }
}
