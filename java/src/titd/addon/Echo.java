package titd.addon;

import java.util.ArrayDeque;

// Keeps what you say for the delay, then hands it on to be played from where the copy stands. Knows nothing of the game, so it can be tested alone.
// Nothing is written to disk or sent anywhere.
public class Echo {
    public interface Out {
        void place(float x, float y, float z, float volume);     // volume 0 to 1
        void play(byte[] pcm, int length);
        void silence();
    }
    record Spot(float x, float y, float z, long delay, float reach, long at) {}
    record Piece(byte[] pcm, long due) {}

    static final long FRESH = 1000, LONGEST = 10000;     // ms without word from Lua until the copy counts as gone; ms of delay at most
    private volatile Spot spot;
    private final ArrayDeque<Piece> waiting = new ArrayDeque<>();
    private boolean placed;
    public int kept, played;

    public void at(float x, float y, float z, long delay, float reach, long now) { spot = new Spot(x, y, z, Math.max(0, Math.min(LONGEST, delay)), reach, now); }
    public void gone() { spot = null; }
    private Spot current(long now) { Spot s = spot; return s != null && now - s.at <= FRESH ? s : null; }
    static float far(Spot s, float x, float y, float z) { return (float) Math.sqrt((s.x - x) * (s.x - x) + (s.y - y) * (s.y - y) + 9 * (s.z - z) * (s.z - z)); }

    // A piece of your speech, you at x, y, z. False: no copy near enough.
    public synchronized boolean hear(byte[] pcm, int length, float x, float y, float z, long now) {
        Spot s = current(now);
        if (s == null || length <= 0 || far(s, x, y, z) > s.reach) return false;
        waiting.add(new Piece(java.util.Arrays.copyOf(pcm, Math.min(length, pcm.length)), now + s.delay));
        kept++;
        return true;
    }

    // Often: plays what is due. The copy gone, or no longer a copy: the rest is dropped.
    public synchronized void tick(float x, float y, float z, long now, Out out) {
        Spot s = current(now);
        if (s == null) {
            waiting.clear();
            if (placed) { placed = false; out.silence(); }
            return;
        }
        // full to a third of the reach, then falling off to nothing just past it
        float off = far(s, x, y, z), near = s.reach / 3, volume = off <= near ? 1 : Math.max(0, 1 - (off - near) / (s.reach * 1.1f - near));
        if (waiting.isEmpty() && !placed) return;
        placed = true;
        out.place(s.x, s.y, s.z, volume);
        while (!waiting.isEmpty() && waiting.peek().due <= now) {
            Piece p = waiting.poll();
            out.play(p.pcm, p.pcm.length);
            played++;
        }
    }
    public synchronized int waiting() { return waiting.size(); }
}
