package titd.addon;

import fmod.FMODSoundData;
import fmod.javafmod;
import fmod.javafmodJNI;
import java.lang.reflect.Field;
import me.zed_0xff.zombie_buddy.Patch;
import se.krka.kahlua.integration.annotations.LuaMethod;
import zombie.characters.IsoPlayer;
import zombie.core.Core;
import zombie.core.raknet.VoiceManager;
import zombie.input.GameKeyboard;
import zombie.input.KeybindId;
import zombie.network.GameClient;

// The game's side (42.23.0): VoiceManager.UpdateVMClient reads the microphone with javafmod.FMOD_Sound_GetData and sends each piece you mean to send. We copy
// the same pieces there and play them on the same thread, the way the game plays other players' voices (VoiceManager.getUserPlaySound). In single player the
// game doesn't read the microphone, so there is nothing to echo.
public class Voice implements Echo.Out {
    static final Echo echo = new Echo();
    static final Voice out = new Voice();
    static volatile boolean broken;
    private static long lastHeard, firstHeard;
    private static int pieces, bytes, peak, before;
    private long sound, channel;
    private int soundRate;

    // --- Lua: ThingsInTheDarkAddonEcho(x, y, z, delay in ms, reach in tiles), at least once a second; ThingsInTheDarkAddonSilence() ---
    @LuaMethod(name = "ThingsInTheDarkAddonEcho", global = true)
    public static boolean echoFrom(double x, double y, double z, double delay, double reach) {
        if (broken) return false;
        echo.at((float) x, (float) y, (float) z, (long) delay, (float) reach, System.currentTimeMillis());
        return true;
    }
    @LuaMethod(name = "ThingsInTheDarkAddonSilence", global = true)
    public static void silent() { echo.gone(); }

    static void fail(String where, Throwable t) {
        broken = true;
        echo.gone();
        System.out.println("[ThingsintheDarkAddon] error in " + where + ", the echo is off until the game is restarted: " + t);
    }

    // What the game itself asks before it sends a piece.
    static boolean sending(FMODSoundData d) {
        int mode = Core.getInstance().getOptionVoiceMode();
        return mode == VoiceManager.modePPT ? GameKeyboard.isKeyDown(KeybindId.ENABLE_VOICE_TRANSMIT) : mode == VoiceManager.modeVAD && d.vad != 0L;
    }

    public static void heard(byte[] buffer, FMODSoundData d, int result) {
        if (broken || result != 0 || buffer == null || d == null || !GameClient.client || GameClient.connection == null) return;
        try {
            IsoPlayer me = IsoPlayer.getInstance();
            if (me == null || me.isDead() || !sending(d)) return;
            long now = System.currentTimeMillis();
            int length = (int) Math.min(d.size, buffer.length);
            if (!echo.hear(buffer, length, me.getX(), me.getY(), me.getZ(), now)) return;
            if (pieces == 0) { firstHeard = now; before = echo.played; }
            pieces++;
            bytes += length;
            lastHeard = now;
            for (int i = 0; i + 1 < length; i += 2) peak = Math.max(peak, Math.abs((short) (buffer[i] & 255 | buffer[i + 1] << 8)));
        } catch (Throwable t) { fail("hearing", t); }
    }

    public static void tick() {
        if (broken) return;
        try {
            IsoPlayer me = IsoPlayer.getInstance();
            if (!GameClient.client || me == null) echo.gone();
            long now = System.currentTimeMillis();
            echo.tick(me == null ? 0 : me.getX(), me == null ? 0 : me.getY(), me == null ? 0 : me.getZ(), now, out);
            if (pieces > 0 && echo.waiting() == 0 && now - lastHeard > 500) {
                System.out.println(String.format("[ThingsintheDarkAddon] you spoke for %d ms: %d pieces, %d bytes, loudest %d of 32767; %d pieces played back at %d Hz",
                    lastHeard - firstHeard, pieces, bytes, peak, echo.played - before, out.soundRate));
                pieces = bytes = peak = 0;
            }
        } catch (Throwable t) { fail("playing", t); }
    }

    private static Object of(String name) throws ReflectiveOperationException {
        Field f = VoiceManager.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(VoiceManager.instance);
    }
    private void open() {
        try {
            int rate = (Integer) of("sampleRate");          // the server's setting; another one after joining another server
            if (channel != 0 && rate == soundRate) return;
            close();
            soundRate = rate;
            sound = javafmod.FMOD_System_CreateRAWPlaySound(1170, 2L, rate);     // 1170: heard from a place; 2: 16 bit
            channel = sound == 0 ? 0 : javafmod.FMOD_System_PlaySound(sound, false);
            if (channel == 0) throw new IllegalStateException("no sound channel");
            javafmod.FMOD_Channel_SetVolume(channel, 0);
            javafmod.FMOD_Channel_SetPriority(channel, 0);
            javafmod.FMOD_Channel_Set3DMinMaxDistance(channel, 100, 1000);       // how loud it is we work out ourselves (Echo.tick); this leaves the direction
            long group = (Long) of("fmodChannelGroup");
            if (group != 0) javafmod.FMOD_Channel_SetChannelGroup(channel, group);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
    private void close() {
        if (channel != 0) javafmod.FMOD_Channel_Stop(channel);
        if (sound != 0) javafmod.FMOD_RAWPlaySound_Release(sound);
        sound = channel = 0;
    }
    @Override public void place(float x, float y, float z, float volume) {
        open();
        IsoPlayer me = IsoPlayer.getInstance();
        float near = me == null ? 1 : (float) Math.min(1, Math.hypot(me.getX() - x, me.getY() - y) / 2);     // right beside you: from all around
        javafmodJNI.FMOD_Channel_Set3DLevel(channel, near);
        javafmod.FMOD_Channel_Set3DAttributes(channel, x, y, z, 0, 0, 0);
        javafmod.FMOD_Channel_SetVolume(channel, volume * Math.min(1, Core.getInstance().getOptionVoiceVolumePlayers() / 12f));       // the game's own slider and scale
    }
    @Override public void play(byte[] pcm, int length) { javafmod.FMOD_System_RAWPlayData(sound, pcm, length); }
    @Override public void silence() { close(); }

    @Patch(className = "fmod.javafmod", methodName = "FMOD_Sound_GetData", warmUp = true)
    public static class Microphone {
        @Patch.OnExit
        // all arguments at once: ZombieBuddy takes byte[] for byte and then skips the method without a word (tested by HookTest)
        public static void exit(@Patch.AllArguments Object[] all, @Patch.Return int result) { Voice.heard((byte[]) all[1], (FMODSoundData) all[2], result); }
    }
    @Patch(className = "zombie.core.raknet.VoiceManager", methodName = "UpdateVMClient", warmUp = true)
    public static class Round {
        @Patch.OnExit
        public static void exit() { Voice.tick(); }
    }
}
