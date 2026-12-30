package titd.addon;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

// Recordings as text for the game's Lua commands: half the samples, 4 bits each (IMA ADPCM), base64, in pieces. 24000 Hz: 8 KB a second.
// A piece: number of the recording, 1 if it is that one's last piece, by how much the samples were thinned, then base64.
class Post {
    static final int PIECE = 3000;
    private static final int[] STEP = new int[89], MOVE = { -1, -1, -1, -1, 2, 4, 6, 8 };
    static { double s = 7; for (int i = 0; i < 89; i++) { STEP[i] = (int) Math.min(32767, s); s *= 1.1; } }

    private int value, index;           // the coder's memory
    private int decode(int code) {
        int step = STEP[index], d = step >> 3;
        if ((code & 4) != 0) d += step;
        if ((code & 2) != 0) d += step >> 1;
        if ((code & 1) != 0) d += step >> 2;
        value = Math.max(-32768, Math.min(32767, (code & 8) != 0 ? value - d : value + d));
        index = Math.max(0, Math.min(88, index + MOVE[code & 7]));
        return value;
    }
    private int encode(int sample) {
        int step = STEP[index], d = sample - value, code = 0;
        if (d < 0) { code = 8; d = -d; }
        if (d >= step) { code |= 4; d -= step; }
        if (d >= step >> 1) { code |= 2; d -= step >> 1; }
        if (d >= step >> 2) code |= 1;
        decode(code);
        return code;
    }

    static List<String> pack(int number, byte[] pcm, int rate) {
        int thin = rate >= 16000 ? 2 : 1, n = pcm.length / 2;
        double[] v = new double[n];
        for (int i = 0; i < n; i++) v[i] = (short) (pcm[2 * i] & 255 | pcm[2 * i + 1] << 8);
        if (thin == 2) v = Radio.filter(Radio.filter(v, rate * 0.2, rate, 1, 0.54, 0), rate * 0.2, rate, 1, 1.3, 0);
        Post p = new Post();
        byte[] codes = new byte[(n / thin + 1) / 2];
        for (int i = 0; i / 2 < codes.length && i * thin < n; i++) codes[i / 2] |= (byte) (p.encode((int) Math.max(-32768, Math.min(32767, v[i * thin]))) << (i % 2 * 4));
        String text = Base64.getEncoder().encodeToString(codes);
        Arrays.fill(codes, (byte) 0);
        Arrays.fill(v, 0);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < text.length(); i += PIECE) {
            int end = Math.min(text.length(), i + PIECE);
            out.add("" + (char) ('0' + number) + (end == text.length() ? '1' : '0') + thin + text.substring(i, end));
        }
        return out;
    }

    // The base64 of one recording back to sound.
    static byte[] unpack(String text, int thin) {
        byte[] codes = Base64.getDecoder().decode(text);
        Post p = new Post();
        ByteArrayOutputStream out = new ByteArrayOutputStream(codes.length * 4 * thin);
        int last = 0;
        for (int i = 0; i < codes.length * 2; i++) {
            int s = p.decode(codes[i / 2] >> (i % 2 * 4) & 15);
            if (thin == 2) { int half = (last + s) / 2; out.write(half); out.write(half >> 8); }
            out.write(s);
            out.write(s >> 8);
            last = s;
        }
        Arrays.fill(codes, (byte) 0);
        return out.toByteArray();
    }
}
