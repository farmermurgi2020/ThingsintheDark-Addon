package viewpoint.addons.lua;

import java.lang.invoke.MethodHandles;
import java.nio.file.*;
import java.util.*;
import se.krka.kahlua.j2se.J2SEPlatform;
import se.krka.kahlua.vm.*;

/** Lets the installed Viewpoint file our add-on's calls for Lua, as it does in the game, and looks for them where ThingsintheDarkAddonLook.lua does. A name in lua.globals is
 *  no way in: it is refused whenever Viewpoint can't read the Lua of every other mod in time (owner's game with Project A-Life, 2027-01-02). */
public class LuaCheck {
    /** shims: what the scan of our JAR found; where: the way to them in Lua. Returns how many things are wrong. */
    public static int run(List<viewpoint.addons.scan.Shim> shims, Path jar, String where) throws Exception {
        ClassLoader all = new java.net.URLClassLoader(new java.net.URL[] { jar.toUri().toURL() }, LuaCheck.class.getClassLoader());
        var plan = ExportPlan.of(shims, all);
        var lua = new J2SEPlatform().newTable();
        Thread me = Thread.currentThread();
        var in = new LuaExports.Inputs("titd-mimic-look", Set.of(), Map.of(), t -> false, new ExportHandles("titd-mimic-look"), () -> new J2SEPlatform().newTable(), () -> me, (x, y) -> System.out.println("!! stopped: " + x + " " + y));
        Class<?> look = Class.forName("titd.look.Look", true, all);
        var out = LuaExports.bind(in, plan, MethodHandles.privateLookupIn(look, MethodHandles.lookup()));
        out.install(lua);
        List<String> wrong = new ArrayList<>(plan.refusals());
        wrong.addAll(out.refusals());
        Object t = lua;
        for (String k : where.split("/")) t = t instanceof KahluaTable q ? q.rawget(k) : null;
        for (String k : new String[] { "on", "camera", "body" }) if (!(t instanceof KahluaTable q) || q.rawget(k) == null) wrong.add(where + "/" + k + " is not there");
        show(lua, "");
        for (String w : wrong) System.out.println("!! Lua: " + w);
        System.out.println(wrong.isEmpty() ? "   Lua finds the add-on at " + where : "   " + wrong.size() + " problems");
        return wrong.size();
    }
    private static void show(KahluaTable t, String at) {
        for (var i = t.iterator(); i.advance(); ) if (i.getValue() instanceof KahluaTable q) show(q, at + i.getKey() + "/"); else if (System.getenv("SHOW") != null) System.out.println("   " + at + i.getKey());
    }
}
