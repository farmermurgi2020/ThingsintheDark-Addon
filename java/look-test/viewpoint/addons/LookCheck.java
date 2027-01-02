package viewpoint.addons;

import java.nio.file.*;
import viewpoint.addons.graph.ClassSource;

/** Asks the installed Viewpoint itself, on this PC, whether it would take our add-on: the description, the piece of shader, the JAR. Nothing of it is ours or shipped. */
public class LookCheck {
    public static void main(String[] a) throws Exception {
        Path dir = Path.of(a[0]);
        int bad = 0;
        Descriptor d = Descriptor.parse(Kind.ADDON, dir.getFileName().toString(), Files.readString(dir.resolve("addon.properties")));
        for (String p : d.problems()) { bad++; System.out.println("!! addon.properties: " + p); }
        for (String p : d.unknown()) { bad++; System.out.println("!! addon.properties: unknown " + p); }
        if (d.incompatible() != null) { bad++; System.out.println("!! " + d.incompatible()); }
        for (String n : new String[] { "mimic", "surface", "body" }) { String text = Files.readString(Path.of(a[1], n + ".glsl")); for (String p : SnippetCheck.problems(text)) { bad++; System.out.println("!! " + n + ".glsl: " + p); } System.out.println("   " + n + ".glsl: " + text.length() + " of 16384"); }
        if (!SnippetCheck.programs(viewpoint.api.render.SnippetPoint.GBUFFER_END).containsAll(java.util.List.of("model", "vehicle", "grass", "snow layer", "snow layer tessellated", "snow wake")) || !SnippetCheck.programs(viewpoint.api.render.SnippetPoint.SURFACE).contains("gbuffer")) { bad++; System.out.println("!! something is not open to add-ons any more"); }
        ClassLoader all = LookCheck.class.getClassLoader();
        var scan = new viewpoint.addons.scan.Scanner(AllowListFile.read(all), ClassSource.of(all)).scan(Files.readAllBytes(dir.resolve(d.get("jar"))));
        for (var r : scan.refusals()) { bad++; System.out.println("!! JAR refused: " + r); }
        for (var f : scan.findings()) { bad++; System.out.println("!! JAR marked " + f); }
        if (scan.exports().size() != 3) { bad++; System.out.println("!! Lua sees " + scan.exports()); }
        bad += viewpoint.addons.lua.LuaCheck.run(scan.shims(), dir.resolve(d.get("jar")), "Viewpoint/Addons/titd-mimic-look/TitDMimicLook");
        System.out.println(bad == 0 ? "   Viewpoint takes the add-on: no marks, " + scan.exports().size() + " calls for Lua" : "   " + bad + " problems");
        System.exit(bad == 0 ? 0 : 1);
    }
}
