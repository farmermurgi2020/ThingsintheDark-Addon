package titd.addon;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

// The voices of taken bodies near you, anybody's: the server sends the recordings, says which one to play when, and when to delete them. Memory only.
public class Bodies {
    static final int MOST = 5, LONGEST = 1000000;           // recordings of one body; characters of one recording
    private static class Body {
        final StringBuilder[] coming = new StringBuilder[MOST];
        final byte[][] pcm = new byte[MOST][];
        Echo.Out out;
        Play now;
        float x, y, z, reach;
        long at;
    }
    private final Map<String, Body> all = new HashMap<>();
    private final Supplier<Echo.Out> channel;
    public Bodies(Supplier<Echo.Out> channel) { this.channel = channel; }

    // A piece from the server (Post). False: not one of ours.
    public synchronized boolean load(String id, String piece) {
        try {
            int number = piece.charAt(0) - '0', thin = piece.charAt(2) - '0';
            if (number < 0 || number >= MOST || thin < 1 || thin > 2) return false;
            Body b = all.computeIfAbsent(id, k -> new Body());
            if (b.coming[number] == null) b.coming[number] = new StringBuilder();
            if (b.coming[number].length() + piece.length() > LONGEST) return false;
            b.coming[number].append(piece, 3, piece.length());
            if (piece.charAt(1) == '1') {
                String text = b.coming[number].toString();
                b.coming[number] = null;
                b.pcm[number] = Post.unpack(text, thin);
            }
            return true;
        } catch (RuntimeException e) { return false; }
    }
    // Where it is, at least once a second.
    public synchronized void at(String id, float x, float y, float z, float reach, long t) {
        Body b = all.get(id);
        if (b != null) { b.x = x; b.y = y; b.z = z; b.reach = reach; b.at = t; }
    }
    public synchronized boolean say(String id, int number, int rate, long t) {
        Body b = all.get(id);
        if (b == null || number < 0 || number >= MOST || b.pcm[number] == null || t - b.at > Echo.FRESH) return false;
        stop(b);
        if (b.out == null) b.out = channel.get();
        b.now = new Play(b.pcm[number], rate, t);
        return true;
    }
    public synchronized void tick(float x, float y, float z, long t) {
        for (Body b : all.values()) {
            if (b.now == null) continue;
            if (t - b.at > Echo.FRESH) { stop(b); continue; }
            b.out.place(b.x, b.y, b.z, Play.volume(Play.far(b.x, b.y, b.z, x, y, z), b.reach));
            if (b.now.go(t, b.out)) stop(b);
        }
    }
    private void stop(Body b) {
        if (b.now != null) b.out.silence();
        b.now = null;
    }
    // Deletes one body's voice, or everybody's (id null). Returns how many recordings.
    public synchronized int drop(String id) {
        int n = 0;
        for (var it = all.entrySet().iterator(); it.hasNext();) {
            var e = it.next();
            if (id != null && !id.equals(e.getKey())) continue;
            Body b = e.getValue();
            stop(b);
            for (byte[] p : b.pcm) if (p != null) { Arrays.fill(p, (byte) 0); n++; }
            for (StringBuilder s : b.coming) if (s != null) { s.setLength(0); n++; }
            it.remove();
        }
        return n;
    }
}
