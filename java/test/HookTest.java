import java.lang.instrument.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
// Lets ZombieBuddy's own engine put our hooks into the game's classes and looks whether they are in the changed code. Runs as a Java agent (build-java.sh).
public class HookTest {
    static Instrumentation tool;
    public static void premain(String a, Instrumentation i) { tool = i; }
    public static void main(String[] a) throws Exception {
        var f = Class.forName("me.zed_0xff.zombie_buddy.Loader", false, HookTest.class.getClassLoader()).getDeclaredField("g_instrumentation");
        f.setAccessible(true); f.set(null, tool);
        me.zed_0xff.zombie_buddy.PatchEngine.applyPatches("titd.addon", HookTest.class.getClassLoader());
        Map<String, Boolean> in = new TreeMap<>();
        tool.addTransformer(new ClassFileTransformer() {
            @Override public byte[] transform(ClassLoader l, String name, Class<?> c, java.security.ProtectionDomain d, byte[] code) {
                if (name.equals("fmod/javafmod") || name.equals("zombie/core/raknet/VoiceManager")) in.put(name, new String(code, StandardCharsets.ISO_8859_1).contains("titd/addon/Voice"));
                return null;
            }
        }, true);
        for (String n : new String[] { "fmod.javafmod", "zombie.core.raknet.VoiceManager" }) tool.retransformClasses(Class.forName(n, false, HookTest.class.getClassLoader()));
        System.out.println("hooks: " + in);
        System.exit(in.size() == 2 && !in.containsValue(false) ? 0 : 1);
    }
}
