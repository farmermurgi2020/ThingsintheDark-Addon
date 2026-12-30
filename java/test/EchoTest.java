package titd.addon;
import java.util.*;

public class EchoTest {
    static int n, bad;
    static void check(boolean ok, String what) { n++; if (!ok) { bad++; System.out.println("FAILED: " + what); } }
    static class Fake implements Echo.Out {
        java.io.ByteArrayOutputStream said = new java.io.ByteArrayOutputStream(); float volume = -1, x; int silences; List<String> log = new ArrayList<>(); long first = -1, last;
        public void place(float x, float y, float z, float v) { this.x = x; volume = v; }
        public void play(byte[] p, int l) { if (said.size() == 0) first = T; last = T; said.write(p, 0, l); }
        public void silence() { silences++; }
        public void log(String t) { log.add(t); }
        double seconds() { return said.size() / 48000.0; }
        void clear() { said.reset(); first = -1; log.clear(); }
    }
    static long T; static Echo e; static Fake f; static float mx; static boolean there = true; static float cx = 5;
    static final Random dice = new Random(1);
    // ms of the game: a piece every 10 ms when the voice key is down; amplitude 0 to 1
    static void go(int ms, boolean key, double loud) {
        for (int i = 0; i < ms / 10; i++) {
            T += 10;
            if (there) e.at(cx, 0, 0, 500, 10, T);
            if (key) { byte[] b = new byte[2048]; for (int k = 0; k < 240; k++) { int v = (int) (loud * 20000 * Math.sin(k * 0.13) + dice.nextGaussian() * 15); b[2 * k] = (byte) v; b[2 * k + 1] = (byte) (v >> 8); } e.hear(b, 480, 24000, mx, 0, 0, T); }
            e.tick(mx, 0, 0, T, f);
        }
    }
    static final double RADIO = (Radio.BEFORE + Radio.AFTER) / 1000.0;
    // 1 = the same; up to 8 samples apart, a filter comes a little late
    static double like(byte[] a, byte[] b) {
        double best = 0;
        for (int late = 0; late <= 8; late++) {
            double ab = 0, aa = 0, bb = 0;
            for (int i = 0; i + 1 < a.length && i + 1 + 2 * late < b.length; i += 2) { double x = (short) (a[i] & 255 | a[i + 1] << 8), y = (short) (b[i + 2 * late] & 255 | b[i + 1 + 2 * late] << 8); ab += x * y; aa += x * x; bb += y * y; }
            best = Math.max(best, ab / Math.sqrt(aa * bb + 1));
        }
        return best;
    }
    public static void main(String[] a) throws Exception {
        e = new Echo(Runnable::run); f = new Fake(); T = 100000;
        there = false; go(1000, true, 1); check(e.held() == 0, "no copy: nothing recorded");
        there = true; go(1000, true, 0); check(f.log.isEmpty(), "key down but silent: no recording");
        go(3000, true, 0.5); check(f.said.size() == 0, "nothing while you talk"); long end = T;
        go(6000, false, 0); check(f.first - end >= 390 && f.first - end <= 520, "key let go: it begins half a second later: " + (f.first - end));
        check(Math.abs(f.seconds() - 3.2 - RADIO) < 0.05, "all of it, with 200 ms before it: " + f.seconds()); check(f.last - f.first > 2900, "at the pace of speech: " + (f.last - f.first)); check(f.silences == 1 && f.x == 5 && f.volume > 0.5 && f.volume < 1, "from the copy's place, softer: " + f.volume);
        f.clear(); go(2000, true, 0.5); end = T; go(700, true, 0); check(f.said.size() == 0, "key still down, silent for 0.7 s: it waits"); go(4000, true, 0); check(f.first - end >= 790 && f.first - end <= 830, "after 0.8 s of silence it speaks, key down or not: " + (f.first - end)); check(Math.abs(f.seconds() - 2.2 - RADIO) < 0.05, "without the silence at the end: " + f.seconds());
        f.clear(); go(1000, true, 0.5); go(500, true, 0); go(1000, true, 0.5); go(5000, false, 0); check(f.log.stream().filter(x -> x.startsWith("recorded")).count() == 1, "a pause of half a second doesn't cut it");
        f.clear(); go(80, true, 0.5); go(3000, false, 0); check(f.said.size() == 0 && e.held() == 3, "a knock of 80 ms isn't speech: held " + e.held());
        f.clear(); go(1000, true, 0.02); go(3000, false, 0); check(f.said.size() > 0, "quiet speech counts");
        // loudspeakers: what it says goes back into an open microphone
        f.clear(); go(2000, true, 0.5); go(800, true, 0); go(1500, true, 0.5); int during = f.said.size(); check(during > 0, "it speaks"); go(1100, true, 0.5); go(20000, true, 0); check(f.log.stream().filter(x -> x.startsWith("the copy plays")).count() <= 2, "it doesn't listen while it speaks: " + f.log);
        // the true form
        f.clear(); go(2000, true, 0.5); go(1200, false, 0); int was = f.said.size(), quiet = f.silences; check(was > 0, "speaking"); there = false; go(1100, false, 0); int stop = f.said.size(); go(3000, true, 0.5); check(f.silences == quiet + 1 && f.said.size() == stop, "its true form: cut off, nothing recorded");
        int kept = e.held(); check(kept > 0 && kept <= Echo.KEPT && kept == e.clips(), "what the copy said is kept, the last words too: " + kept);
        // it takes the body: packed, sent, unpacked in another player's game
        for (int k = 0; k < 9; k++) { e.needed(T); go(500, false, 0); }
        int n1 = e.pack(); check(n1 > 0 && e.piece(n1) == null && e.piece(-1) == null, "packed in pieces: " + n1); long text = 0; double secs = 0; for (int k = 0; k < n1; k++) { check(e.piece(k).length() <= Post.PIECE + 3, "short enough"); text += e.piece(k).length(); } for (int k = 0; k < e.clips(); k++) secs += e.seconds(k) + RADIO;
        check(text / secs < 8300, "about 8 KB a second: " + Math.round(text / secs));
        Fake near = new Fake(); Bodies b = new Bodies(() -> near); for (int k = 0; k < n1; k++) check(b.load("x", e.piece(k)), "piece " + k);
        byte[] real = e.firstKept().pcm; T += 1000; check(!b.say("x", 0, 24000, T), "it doesn't know where the body is: silent"); b.at("x", 4, 0, 0, 10, T); check(b.say("x", 0, 24000, T) && !b.say("y", 0, 24000, T) && !b.say("x", 4 + 5, 24000, T), "it speaks");
        for (int k = 0; k < 1500 && near.silences == 0; k++) { T += 10; b.at("x", 4, 0, 0, 10, T); b.tick(0, 0, 0, T); }
        byte[] heard = near.said.toByteArray(); check(near.silences == 1 && Math.abs(heard.length - real.length) < 100 && near.x == 4 && near.volume > 0.5, "all of it, from its place: " + heard.length + " of " + real.length);
        check(like(real, heard) > 0.93, "it sounds like the recording: " + like(real, heard));
        b.at("x", 4, 0, 0, 10, T); b.say("x", 0, 24000, T); b.tick(30, 0, 0, T); check(near.volume == 0, "26 tiles off: silent"); b.tick(0, 0, 0, T + 1500); check(near.silences == 2, "the body isn't here any more: it stops");
        check(b.drop("x") == e.clips() && b.drop("x") == 0 && !b.say("x", 0, 24000, T), "killed: all of them deleted");
        check(!b.load("x", "") && !b.load("x", "911AAAA") && !b.load("x", "011@@@") && !b.load("x", "\u0000") && b.load("x", "001") | true, "nonsense from the network does no harm"); b.drop(null);
        // deleting
        Echo.Clip c = e.firstKept(); byte[] sound = c.pcm; check(sound != null && sound.length > 1000, "there is something to delete");
        f.clear(); e.wipe("test", f); boolean zero = true; for (byte o : sound) zero &= o == 0; check(zero && c.pcm == null && e.held() == 0 && e.piece(0) == null && e.pack() == 0 && f.log.size() == 1, "overwritten with zeros and gone: " + f.log); there = true; go(60000, false, 0); check(f.said.size() == 0, "nothing left to say");
        // forgotten by Lua: a minute
        go(2000, true, 0.5); go(5000, false, 0); check(e.held() == 1, "one kept"); there = false; go(50000, false, 0); check(e.held() == 1, "still there after 50 s"); go(12000, false, 0); check(e.held() == 0, "nobody needs it for a minute: deleted");
        there = true; go(2000, true, 0.5); go(5000, false, 0); there = false; for (int i = 0; i < 40; i++) { e.needed(T); go(5000, false, 0); } check(e.held() == 1, "needed: kept"); e.wipe("test", f);
        // wiped while Radio is still working on it
        List<Runnable> jobs = new ArrayList<>(); e = new Echo(jobs::add); there = true; go(2000, true, 0.5); go(1000, false, 0); check(jobs.size() == 1 && e.held() > 0, "being worked on"); e.wipe("test", f); jobs.get(0).run(); f.clear(); go(3000, false, 0); check(f.said.size() == 0 && e.held() == 0, "wiped in the middle of the work: never heard");
        e = new Echo(Runnable::run); for (int i = 0; i < 9; i++) { go(1000, true, 0.5); go(4000, false, 0); } check(e.held() == Echo.KEPT, "the last five are kept: " + e.held());
        e = new Echo(Runnable::run); f.clear(); go(60000, true, 0.5); go(60000, false, 0); check(Math.abs(f.seconds() - 45 - RADIO) < 0.3, "45 s at most: " + f.seconds());
        f.clear(); mx = 30; go(2000, true, 0.5); go(2000, false, 0); check(f.said.size() == 0, "25 tiles off: not recorded"); mx = 0; go(1000, true, 0.5); go(600, false, 0); mx = 30; go(300, false, 0); check(f.volume == 0, "you walk far away: silent");
        byte[] r = Radio.through(new byte[4800], 8000, 1); check(r.length == 4800 + 2 * 8000 * (Radio.BEFORE + Radio.AFTER) / 1000, "the radio at 8000 Hz");
        // the places in the game we hang on to: gone after an update = say so here
        Class<?> d = Class.forName("fmod.FMODSoundData", false, EchoTest.class.getClassLoader()), v = Class.forName("zombie.core.raknet.VoiceManager", false, EchoTest.class.getClassLoader());
        var g = Arrays.stream(Class.forName("fmod.javafmod", false, EchoTest.class.getClassLoader()).getDeclaredMethods()).filter(m -> m.getName().equals("FMOD_Sound_GetData")).toList();
        check(g.size() == 1 && Arrays.equals(g.get(0).getParameterTypes(), new Class<?>[] { long.class, byte[].class, d }) && g.get(0).getReturnType() == int.class && !java.lang.reflect.Modifier.isNative(g.get(0).getModifiers()), "FMOD_Sound_GetData is as it was");
        check(Arrays.stream(v.getDeclaredMethods()).filter(m -> m.getName().equals("UpdateVMClient")).count() == 1, "UpdateVMClient is there");
        check(v.getDeclaredField("sampleRate").getType() == int.class && v.getDeclaredField("fmodChannelGroup").getType() == long.class, "VoiceManager's fields are as they were");
        System.out.println(n + " checks, " + bad + " failed"); if (bad > 0) System.exit(1);
    }
}
