package titd.addon;

import java.util.Arrays;

// One recording being played: handed over at the pace of speech, a little ahead of time.
class Play {
    static final long LEAD = 150;
    final byte[] pcm;
    private final int rate;
    private final long began;
    private int pos;
    Play(byte[] pcm, int rate, long t) { this.pcm = pcm; this.rate = rate; began = t; }
    private long ms(long b) { return b * 500 / rate; }
    // True when all of it has been heard.
    boolean go(long t, Echo.Out out) {
        int piece = rate / 100 * 2;
        while (pos < pcm.length && ms(pos) < t - began + LEAD) {
            byte[] p = Arrays.copyOfRange(pcm, pos, Math.min(pcm.length, pos + piece));
            out.play(p, p.length);
            pos += p.length;
        }
        return pos >= pcm.length && t - began >= ms(pcm.length) + LEAD;
    }
    // Full to a third of the reach, then falling off to nothing just past it. A floor counts as 3 tiles.
    static float far(float ax, float ay, float az, float x, float y, float z) { return (float) Math.sqrt((ax - x) * (ax - x) + (ay - y) * (ay - y) + 9 * (az - z) * (az - z)); }
    static float volume(float off, float reach) { float near = reach / 3; return off <= near ? 1 : Math.max(0, 1 - (off - near) / (reach * 1.1f - near)); }
}
