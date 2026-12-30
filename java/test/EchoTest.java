import java.util.*;
import titd.addon.Echo;
public class EchoTest {
    static int n, bad;
    static void check(boolean ok, String what) { n++; if (!ok) { bad++; System.out.println("FAILED: " + what); } }
    static class Fake implements Echo.Out {
        List<String> said = new ArrayList<>(); float volume = -1, x; int silences;
        public void place(float x, float y, float z, float v) { this.x = x; volume = v; }
        public void play(byte[] p, int l) { said.add(p[0] + "/" + l); }
        public void silence() { silences++; }
    }
    public static void main(String[] a) throws Exception {
        Echo e = new Echo(); Fake f = new Fake(); byte[] b = new byte[2048];
        check(!e.hear(b, 640, 0, 0, 0, 0), "no copy: nothing kept");
        e.at(5, 0, 0, 500, 10, 1000); b[0] = 7;
        check(e.hear(b, 640, 0, 0, 0, 1000), "a copy 5 tiles off: kept"); b[0] = 9;
        e.tick(0, 0, 0, 1499, f); check(f.said.isEmpty(), "not before the delay");
        e.tick(0, 0, 0, 1500, f); check(f.said.equals(List.of("7/640")), "after 500 ms, as it was said: " + f.said); check(f.x == 5 && f.volume > 0.5 && f.volume < 1, "from the copy's place, softer: " + f.volume);
        for (int i = 0; i < 50; i++) { long t = 2000 + i * 20; e.at(5 + i, 0, 0, 500, 100, t); b[0] = (byte) i; e.hear(b, 640, 0, 0, 0, t); e.tick(0, 0, 0, t, f); }
        for (long t = 3000; t < 3600; t += 10) { e.at(54, 0, 0, 500, 100, t); e.tick(0, 0, 0, t, f); }
        boolean order = f.said.size() == 51; for (int i = 0; i < 50 && order; i++) order = f.said.get(i + 1).equals(i + "/640");
        check(order, "all of a sentence, in order, while the copy walks: " + f.said.size()); check(f.x == 54, "the voice goes along with it");
        e.at(11, 0, 0, 500, 10, 4000); check(!e.hear(b, 640, 0, 0, 0, 4000), "11 tiles off with a reach of 10: nothing");
        e.at(1, 0, 1, 500, 10, 4000); check(e.hear(b, 640, 0, 0, 0, 4000), "one floor up counts as 3 tiles");
        e.tick(30, 0, 0, 4100, f); check(f.volume == 0, "you walk far away: silent");
        int was = f.said.size(); e.gone(); e.tick(0, 0, 0, 4600, f); check(f.said.size() == was && f.silences == 1 && e.waiting() == 0, "it changes or dies: the rest is never said");
        e.tick(0, 0, 0, 4700, f); check(f.silences == 1, "silenced once");
        e.at(1, 0, 0, 500, 10, 5000); e.hear(b, 640, 0, 0, 0, 5000); e.tick(0, 0, 0, 6001, f); check(f.said.size() == was, "no word from Lua for a second: gone");
        e.at(1, 0, 0, 0, 10, 7000); e.hear(b, 9999, 0, 0, 0, 7000); e.tick(0, 0, 0, 7000, f); check(f.said.get(was).endsWith("/2048") && f.volume == 1, "no delay, and never past the buffer");
        // the places in the game we hang on to: gone after an update = say so here
        Class<?> d = Class.forName("fmod.FMODSoundData", false, EchoTest.class.getClassLoader()), v = Class.forName("zombie.core.raknet.VoiceManager", false, EchoTest.class.getClassLoader());
        var g = Arrays.stream(Class.forName("fmod.javafmod", false, EchoTest.class.getClassLoader()).getDeclaredMethods()).filter(m -> m.getName().equals("FMOD_Sound_GetData")).toList();
        check(g.size() == 1 && Arrays.equals(g.get(0).getParameterTypes(), new Class<?>[] { long.class, byte[].class, d }) && g.get(0).getReturnType() == int.class && !java.lang.reflect.Modifier.isNative(g.get(0).getModifiers()), "FMOD_Sound_GetData is as it was");
        check(Arrays.stream(v.getDeclaredMethods()).filter(m -> m.getName().equals("UpdateVMClient")).count() == 1, "UpdateVMClient is there");
        check(v.getDeclaredField("sampleRate").getType() == int.class && v.getDeclaredField("fmodChannelGroup").getType() == long.class, "VoiceManager's fields are as they were");
        System.out.println(n + " checks, " + bad + " failed"); if (bad > 0) System.exit(1);
    }
}
