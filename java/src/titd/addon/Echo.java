package titd.addon;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;

// Records what you say near your Mimic's copy or near your taken body, and plays it from there once you are silent, as if through a walkie-talkie (Radio).
// Knows nothing of the game, so it can be tested alone.
// PRIVACY (owner, 2026-12-30): recordings are only ever in memory, on your own PC, never on disk, never sent. They are overwritten and dropped as soon as the
// taken body is killed, and whenever nobody can say any more that they are still needed (wipe, watch).
public class Echo {
    public interface Out {
        void place(float x, float y, float z, float volume);     // volume 0 to 1
        void play(byte[] pcm, int length);
        void silence();
        void log(String text);
    }
    record Spot(float x, float y, float z, long delay, float reach, boolean taken, long at) {}
    static class Clip {
        byte[] pcm;              // null until Radio is done with it
        long due, ms;
        boolean dropped, keep;
        synchronized void done(byte[] made) { if (dropped) Arrays.fill(made, (byte) 0); else pcm = made; }
        synchronized void drop() { dropped = true; if (pcm != null) Arrays.fill(pcm, (byte) 0); pcm = null; }
    }

    static final long FRESH = 1000, UNSURE = 60000;          // ms without word from Lua: until the copy counts as gone; until everything is deleted
    static final long SILENT = 800, RELEASED = 400;          // ms: this long nothing loud, or nothing at all (key let go) = you are done
    static final long LONGEST = 45000, SHORTEST = 150;       // ms of one recording; ms of loud speech it needs, or it was only a noise
    static final long LEAD = 150, TAIL = 300;                // ms handed over ahead of time; ms after playing in which it doesn't listen
    static final int KEPT = 5;                               // what the copy has said, for the taken body: the last five, and at most a minute
    static final long KEPT_MS = 60000, AGAIN_MIN = 8000, AGAIN_MORE = 12000;
    static final double QUIETEST = -48, LOUDEST = -35, ABOVE = 9;      // dB: speech is this much above the background, within these two

    private final java.util.concurrent.Executor work;
    private final java.util.Random dice = new java.util.Random();
    private Spot spot;
    private final ArrayList<byte[]> pieces = new ArrayList<>();      // being recorded, or the last 200 ms before you begin
    private boolean recording;
    private int bytes, rate = 24000;
    private long lastLoud, lastPiece, loudBytes, wanted, deafUntil, next;
    private double background = -60, loudest;
    private final ArrayDeque<Clip> waiting = new ArrayDeque<>();
    private final ArrayList<Clip> kept = new ArrayList<>();
    private Clip now;
    private int pos;
    private long began;
    public int played;

    public Echo(java.util.concurrent.Executor work) { this.work = work; }

    // --- from Lua ---
    public synchronized void at(float x, float y, float z, long delay, float reach, boolean taken, long t) {
        if (spot == null || spot.taken != taken) next = t + 3000;
        spot = new Spot(x, y, z, Math.max(0, Math.min(10000, delay)), reach, taken, t);
        wanted = t;
    }
    public synchronized void gone() { spot = null; }
    public synchronized void needed(long t) { wanted = t; }

    private Spot current(long t) { Spot s = spot; return s != null && t - s.at <= FRESH ? s : null; }
    static float far(Spot s, float x, float y, float z) { return (float) Math.sqrt((s.x - x) * (s.x - x) + (s.y - y) * (s.y - y) + 9 * (s.z - z) * (s.z - z)); }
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
        c.keep = !s.taken;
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
    }

    // Often: ends the recording when you are silent, plays what is due. Nothing there to speak: what waits is deleted; what the copy said is kept for the
    // taken body until needed() stops or wipe().
    public synchronized void tick(float x, float y, float z, long t, Out out) {
        unsure(t, out);
        Spot s = current(t);
        if (s == null) {
            stop(out);
            forgetPieces();
            for (Clip c : waiting) c.drop();
            waiting.clear();
            return;
        }
        if (recording && (t - lastLoud >= SILENT || t - lastPiece >= RELEASED)) finish(s, t, out);
        float off = far(s, x, y, z), near = s.reach / 3, volume = off <= near ? 1 : Math.max(0, 1 - (off - near) / (s.reach * 1.1f - near));
        if (now == null && !recording && t >= deafUntil) {           // never while you talk
            Clip c = waiting.peek();
            if (c != null && c.pcm != null && t >= c.due) start(waiting.poll(), t, out);
            else if (c == null && s.taken && !kept.isEmpty() && t >= next && off <= s.reach) start(kept.get(dice.nextInt(kept.size())), t, out);
        }
        if (now == null) return;
        out.place(s.x, s.y, s.z, volume);          // it goes along with whoever speaks
        byte[] pcm = now.pcm;
        int piece = rate / 100 * 2;
        while (pos < pcm.length && ms(pos) < t - began + LEAD) {
            byte[] p = Arrays.copyOfRange(pcm, pos, Math.min(pcm.length, pos + piece));
            out.play(p, p.length);
            pos += p.length;
        }
        if (pos >= pcm.length && t - began >= ms(pcm.length) + LEAD) {
            Clip c = now;
            played++;
            if (c.keep && !kept.contains(c)) keep(c);
            stop(out);
            deafUntil = t + TAIL;
            next = t + AGAIN_MIN + dice.nextInt((int) AGAIN_MORE);
        }
    }
    private void start(Clip c, long t, Out out) {
        now = c;
        pos = 0;
        began = t;
        forgetPieces();
        out.log(String.format("%s plays %.1f s", spot.taken ? kept.contains(c) ? "the taken body, something from before," : "the taken body" : "the copy", c.ms / 1000.0));
    }
    private void keep(Clip c) {
        kept.add(c);
        long all = 0;
        for (Clip k : kept) all += k.ms;
        while (kept.size() > KEPT || (all > KEPT_MS && kept.size() > 1)) { Clip old = kept.remove(0); all -= old.ms; old.drop(); }
    }

    // Everything goes, overwritten first.
    public synchronized int wipe(String why, Out out) {
        int n = kept.size() + waiting.size() + (recording ? 1 : 0) + (now != null && !kept.contains(now) ? 1 : 0);
        stop(out);
        forgetPieces();
        for (Clip c : waiting) c.drop();
        for (Clip c : kept) c.drop();
        waiting.clear();
        kept.clear();
        if (n > 0) out.log("deleted " + n + " recording" + (n == 1 ? "" : "s") + ": " + why);
        return n;
    }
    public synchronized void unsure(long t, Out out) { if (t - wanted > UNSURE) wipe("nobody needed them for a minute", out); }
    // Everything still held, for the checks.
    public synchronized int held() { return kept.size() + waiting.size() + pieces.size() + (now != null ? 1 : 0); }
    synchronized Clip firstKept() { return kept.isEmpty() ? null : kept.get(0); }
}
