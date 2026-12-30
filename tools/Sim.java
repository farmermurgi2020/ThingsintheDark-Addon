// Runs the mod's Lua in the game's own Lua engine (Kahlua, from projectzomboid.jar) against a pretend map, no game needed.
// First compiles every Lua file of the mod (syntax check), then runs tools/sim/sim.lua. Started by tools/sim/run.sh.
import java.io.*;
import java.nio.file.*;
import java.util.*;
import se.krka.kahlua.j2se.J2SEPlatform;
import se.krka.kahlua.luaj.compiler.LuaCompiler;
import se.krka.kahlua.vm.*;

public class Sim {
    public static void main(String[] args) throws Exception {
        Path lua = Path.of(args[0]);
        J2SEPlatform platform = J2SEPlatform.getInstance();
        KahluaTable env = platform.newEnvironment();
        KahluaThread thread = new KahluaThread(platform, env);
        zombie.Lua.LuaManager.thread = thread;
        List<Path> files = new ArrayList<>();
        try (var s = Files.walk(lua)) { s.filter(p -> p.toString().endsWith(".lua")).sorted().forEach(files::add); }
        String part = args.length > 2 ? args[2] : null;         // angels, mimic or stage2: that part of the checks only
        if (part != null) env.rawset("PART", part);
        for (Path p : files) { load(p, env); if (part == null || "angels".equals(part)) System.out.println("syntax ok: " + lua.relativize(p)); }
        env.rawset("print", (JavaFunction) (f, n) -> { System.out.println(n > 0 ? String.valueOf(f.get(0)) : ""); return 0; });
        env.rawset("runFile", (JavaFunction) (f, n) -> {
            try { thread.call(load(lua.resolve((String) f.get(0)), env), new Object[0]); } catch (IOException e) { throw new RuntimeException(e); }
            return 0;
        });
        Object[] r = thread.pcall(load(Path.of(args[1]), env), new Object[0]);
        if (r[0] != Boolean.TRUE) { System.out.println("SIM ERROR: " + Arrays.toString(r)); System.exit(1); }
        System.exit(r.length > 1 && r[1] instanceof Double d && d > 0 ? 1 : 0);
    }
    static LuaClosure load(Path p, KahluaTable env) throws IOException {
        try (Reader in = Files.newBufferedReader(p)) { return LuaCompiler.loadis(in, p.getFileName().toString(), env); }
    }
}
