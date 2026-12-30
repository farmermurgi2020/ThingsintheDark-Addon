package titd.addon;

// Makes speech sound as if it came through a walkie-talkie: narrow, squashed, a little overdriven, with hiss, a click at the start and a burst of noise at
// the end. All of it is computed; tuned by numbers on a radio recording the owner chose (loudest at 1000 to 2200 Hz, 8.5 dB from average to peak).
public class Radio {
    static final double LOUD = 0.24, HISS = 0.022;      // average level of the voice; the hiss under it
    static final int BEFORE = 140, AFTER = 240;         // ms of noise before and after the words

    // One second-order filter: kind 0 lets the high through, 1 the low, 2 lifts what is around f by gain dB.
    static double[] filter(double[] x, double f, double rate, int kind, double q, double gain) {
        f = Math.min(f, rate * 0.45);
        double w = 2 * Math.PI * f / rate, c = Math.cos(w), al = Math.sin(w) / (2 * q), g = Math.pow(10, gain / 40);
        double b0, b1, b2, a0 = 1 + al, a1 = -2 * c, a2 = 1 - al;
        if (kind == 0) { b0 = b2 = (1 + c) / 2; b1 = -(1 + c); }
        else if (kind == 1) { b0 = b2 = (1 - c) / 2; b1 = 1 - c; }
        else { b0 = 1 + al * g; b1 = a1; b2 = 1 - al * g; a0 = 1 + al / g; a2 = 1 - al / g; }
        double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
        double[] y = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            double o = (b0 * x[i] + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2) / a0;
            x2 = x1; x1 = x[i]; y2 = y1; y1 = o;
            y[i] = o;
        }
        return y;
    }

    // 16 bit in, 16 bit out, longer by BEFORE and AFTER.
    public static byte[] through(byte[] pcm, int rate, long seed) {
        int n = pcm.length / 2, before = rate * BEFORE / 1000, after = rate * AFTER / 1000;
        double[] v = new double[n];
        for (int i = 0; i < n; i++) v[i] = (short) (pcm[2 * i] & 255 | pcm[2 * i + 1] << 8) / 32768.0;
        double[] raw = v;
        v = filter(filter(v, 560, rate, 0, 0.7, 0), 380, rate, 0, 0.7, 0);
        v = filter(v, 1700, rate, 2, 0.6, 8);
        // every word about as loud: follows the level within 5 ms up and 120 ms down, and leaves the pauses quiet
        double up = 1 - Math.exp(-1 / (0.005 * rate)), down = 1 - Math.exp(-1 / (0.12 * rate)), level = 0, most = 0;
        double[] env = new double[n];
        for (int i = 0; i < n; i++) {
            double a = Math.abs(v[i]);
            level += (a > level ? up : down) * (a - level);
            env[i] = level;
            most = Math.max(most, level);
        }
        double floor = Math.max(most * 0.12, 1e-4);
        for (int i = 0; i < n; i++) v[i] = Math.tanh(v[i] / Math.max(env[i], floor) * 1.7);
        v = filter(filter(v, 3900, rate, 1, 0.6, 0), 7500, rate, 1, 0.7, 0);
        double sum = 0;
        int loud = 0;
        for (int i = 0; i < n; i++) if (env[i] > floor) { sum += v[i] * v[i]; loud++; }
        double gain = loud == 0 ? 0 : LOUD / Math.max(1e-6, Math.sqrt(sum / loud));

        java.util.Random dice = new java.util.Random(seed);
        double[] all = new double[before + n + after], hiss = new double[all.length];
        for (int i = 0; i < hiss.length; i++) hiss[i] = dice.nextGaussian();
        hiss = filter(filter(hiss, 500, rate, 0, 0.7, 0), 3800, rate, 1, 0.7, 0);
        for (int i = 0; i < all.length; i++) {
            int k = i - before, end = i - before - n;
            double h = HISS * (k < 0 ? 2.2 : end >= 0 ? 4.5 * Math.pow(1 - (double) end / after, 1.5) : 1);
            all[i] = hiss[i] * h + (k >= 0 && end < 0 ? v[k] * gain : 0);
        }
        click(all, 0, rate, 0.55);
        click(all, before + n, rate, 0.4);
        byte[] out = new byte[all.length * 2];
        for (int i = 0; i < all.length; i++) {
            int s = (int) Math.round(32000 * Math.tanh(all[i]));
            out[2 * i] = (byte) s;
            out[2 * i + 1] = (byte) (s >> 8);
        }
        for (double[] one : new double[][] { raw, v, env, all }) java.util.Arrays.fill(one, 0);         // nothing of the voice stays behind
        return out;
    }
    private static void click(double[] x, int at, int rate, double size) {
        for (int i = 0; i < rate * 14 / 1000 && at + i < x.length; i++) {
            double t = (double) i / rate;
            x[at + i] += size * Math.exp(-t * 420) * Math.sin(2 * Math.PI * 1150 * t);
        }
    }
}
