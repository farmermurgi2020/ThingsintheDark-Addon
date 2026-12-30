package titd.addon;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Records what you say near your Mimic's copy, and plays it from there once you are silent, as if through a walkie-talkie (Radio). Keeps the last few for
// your taken body (pack).
// Knows nothing of the game, so it can be tested alone.
// PRIVACY (owner, 2026-12-30): recordings are only ever in memory, never on disk. They leave your PC only when the Mimic takes your body (Lua asks for pack), and
// are overwritten and dropped here right after, or when your Mimic is gone, or when nobody can say any more that they are still needed (wipe, unsure).
public class Echo {
    public interface Out {
        void place(float x, float y, float z, float volume);     // volume 0 to 1
        void play(byte[] pcm, int length);
        void silence();
        void log(String text);
    }
    record Spot(float x, float y, float z, long delay, float reach, long at) {}
    static class Clip {
        byte[] pcm;              // null until Radio is done with it
        long due, ms;
        boolean dropped;
        synchronized void done(byte[] made) { if (dropped) Arrays.fill(made, (byte) 0); else pcm = made; }
        synchronized void drop() { dropped = true; if (pcm != null) Arrays.fill(pcm, (byte) 0); pcm = null; }
    }

    static final long FRESH = 1000, UNSURE = 60000;          // ms without word from Lua: until the copy counts as gone; until everything is deleted
    static final long SILENT = 800, RELEASED = 400;          // ms: this long nothing loud, or nothing at all (key let go) = you are done
    static final long LONGEST = 45000, SHORTEST = 150;       // ms of one recording; ms of loud speech it needs, or it was only a noise
    static final long TAIL = 300;                            // ms after playing in which it doesn't listen
    static final int KEPT = 5;                               // what the copy has said, for the taken body: the last five, and at most a minute
    static final long KEPT_MS = 60000;
    static final double QUIETEST = -48, LOUDEST = -35, ABOVE = 9;      // dB: speech is this much above the background, within these two

    private final java.util.concurrent.Executor work;
    private Spot spot;
    private final ArrayList<byte[]> pieces = new ArrayList<>();      // being recorded, or the last 200 ms before you begin
    private boolean recording;
    private int bytes, rate = 24000;
    private long lastLoud, lastPiece, loudBytes, wanted, deafUntil;
    private double background = -60, loudest;
    private final ArrayDeque<Clip> waiting = new ArrayDeque<>();
    private final ArrayList<Clip> kept = new ArrayList<>();
    private Clip now;
    private Play play;
    private List<String> packed = List.of();
    public int played;

    public Echo(java.util.concurrent.Executor work) { this.work = work; }

    // --- from Lua ---
    public synchronized void at(float x, float y, float z, long delay, float reach, long t) {
        spot = new Spot(x, y, z, Math.max(0, Math.min(10000, delay)), reach, t);
        wanted = t;
    }
    public synchronized void gone() { spot = null; }
    public synchronized void needed(long t) { wanted = t; }

    private Spot current(long t) { Spot s = spot; return s != null && t - s.at <= FRESH ? s : null; }
    static float far(Spot s, float x, float y, float z) { return Play.far(s.x, s.y, s.z, x, y, z); }
    static double level(byte[] pcm, int length) {
        double sum = 0;
        for (int i = 0; i + 1 < length; i += 2) { double v = (short) (pcm[i] & 255 | pcm[i + 1] << 8) / 32768.0; sum += v * v; }
        return 10 * Math.log10(sum / Math.max(1, length / 2) + 1e-10);
    }
    private long ms(long b) { return b * 500 / rate; }

    // A piece of what you send to the voice chat, you at x, y, z. While it speaks it doesn't listen, so loudspeakers can't make it repeat itself.
    public synchronized boolean hear(byte[] pcm, int length, int rate, float x, float y, float z, long t) {
        Spot s = current(t);
        length = Math.min(length, pcm.length);
        if (s == null || length <= 0 || now != null || t < deafUntil || far(s, x, y, z) > s.reach) return false;
        if (rate != this.rate) { forgetPieces(); this.rate = rate; }
        double db = level(pcm, length);
        background += (db < background ? 0.3 : 0.002) * (db - background);
        boolean loud = db > Math.max(QUIETEST, Math.min(LOUDEST, background + ABOVE));
        lastPiece = t;
        if (loud) {
            if (!recording) { recording = true; loudBytes = 0; loudest = -99; }
            lastLoud = t;
            loudBytes += length;
            loudest = Math.max(loudest, db);
        }
        if (recording && ms(bytes) >= LONGEST) return true;
        pieces.add(Arrays.copyOf(pcm, length));
        bytes += length;
        while (!recording && ms(bytes) > 200) { byte[] old = pieces.remove(0); bytes -= old.length; Arrays.fill(old, (byte) 0); }
        return true;
    }

    private void forgetPieces() {
        for (byte[] p : pieces) Arrays.fill(p, (byte) 0);
        pieces.clear();
        bytes = 0;
        recording = false;
    }

    private void finish(Spot s, long t, Out out) {
        if (ms(loudBytes) < SHORTEST) { forgetPieces(); return; }
        byte[] all = new byte[bytes];
        int n = 0;
        for (byte[] p : pieces) { System.arraycopy(p, 0, all, n, p.length); n += p.length; }
        long since = Math.max(0, lastPiece - lastLoud - 200);        // the silence at the end
        int length = (int) Math.max(2, n - since * rate / 500) & ~1;
        Clip c = new Clip();
        c.due = lastLoud + s.delay;
        c.ms = ms(length);
        out.log(String.format("recorded %.1f s, loudest %.0f dB, background %.0f dB", c.ms / 1000.0, loudest, background));
        forgetPieces();
        waiting.add(c);
        int r = rate;
        long seed = t;
        work.execute(() -> {
            byte[] words = Arrays.copyOf(all, length);
            Arrays.fill(all, (byte) 0);
            c.done(Radio.through(words, r, seed));
            Arrays.fill(words, (byte) 0);
        });
    }

    private void stop(Out out) {
        if (now != null && !kept.contains(now)) now.drop();
        if (now != null) out.silence();
        now = null;
        play = null;
    }

    // Often: ends the recording when you are silent, plays what is due. Nothing there to speak: silence; what the copy said or
    // was about to say is kept for the taken body until needed() stops or wipe().
    public synchronized void tick(float x, float y, float z, long t, Out out) {
        unsure(t, out);
        Spot s = current(t);
        if (s == null) {
            if (now != null) keep(now);              // it changes: not heard to the end, but your last words are kept for the taken body
            stop(out);
            forgetPieces();
            for (Clip c : waiting) if (c.pcm != null) keep(c); else c.drop();
            waiting.clear();
            return;
        }
        if (recording && (t - lastLoud >= SILENT || t - lastPiece >= RELEASED)) finish(s, t, out);
        if (now == null && !recording && t >= deafUntil) {           // never while you talk
            Clip c = waiting.peek();
            if (c != null && c.pcm != null && t >= c.due) start(waiting.poll(), t, out);
        }
        if (now == null) return;
        out.place(s.x, s.y, s.z, Play.volume(far(s, x, y, z), s.reach));          // it goes along with whoever speaks
        if (play.go(t, out)) {
            Clip c = now;
            played++;
            keep(c);
            stop(out);
            deafUntil = t + TAIL;
        }
    }
    private void start(Clip c, long t, Out out) {
        now = c;
        play = new Play(c.pcm, rate, t);
        forgetPieces();
        out.log(String.format("the copy plays %.1f s", c.ms / 1000.0));
    }
    private void keep(Clip c) {
        kept.add(c);
        long all = 0;
        for (Clip k : kept) all += k.ms;
        while (kept.size() > KEPT || (all > KEPT_MS && kept.size() > 1)) { Clip old = kept.remove(0); all -= old.ms; old.drop(); }
    }

    // What your taken body will say, as text for the server. Returns the number of pieces, 0 = nothing recorded.
    public synchronized int pack() {
        List<String> all = new ArrayList<>();
        for (int i = 0; i < kept.size(); i++) all.addAll(Post.pack(i, kept.get(i).pcm, rate));
        packed = all;
        return all.size();
    }
    public synchronized String piece(int i) { return i < 0 || i >= packed.size() ? null : packed.get(i); }
    public synchronized int clips() { return kept.size(); }
    public synchronized double seconds(int clip) { return clip < 0 || clip >= kept.size() ? 0 : kept.get(clip).ms / 1000.0; }

    // Everything goes, overwritten first.
    public synchronized int wipe(String why, Out out) {
        int n = kept.size() + waiting.size() + (recording ? 1 : 0) + (now != null && !kept.contains(now) ? 1 : 0);
        stop(out);
        forgetPieces();
        for (Clip c : waiting) c.drop();
        for (Clip c : kept) c.drop();
        waiting.clear();
        kept.clear();
        packed = List.of();
        if (n > 0) out.log("deleted " + n + " recording" + (n == 1 ? "" : "s") + ": " + why);
        return n;
    }
    public synchronized void unsure(long t, Out out) { if (t - wanted > UNSURE) wipe("nobody needed them for a minute", out); }
    // Everything still held, for the checks.
    public synchronized int held() { return kept.size() + waiting.size() + pieces.size() + (now != null ? 1 : 0); }
    synchronized Clip firstKept() { return kept.isEmpty() ? null : kept.get(0); }
}
