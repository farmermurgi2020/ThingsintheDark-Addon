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

// The game's side (42.23.0): VoiceManager.UpdateVMClient reads the microphone with javafmod.FMOD_Sound_GetData and sends each piece you mean to send. We hand
// the same pieces to Echo there, and it plays on the same thread, the way the game plays other players' voices (VoiceManager.getUserPlaySound). In single
// player the game doesn't read the microphone, so there is nothing to echo.
public class Voice implements Echo.Out {
    static final Echo echo = new Echo(work -> { Thread t = new Thread(work, "ThingsintheDarkAddon radio"); t.setDaemon(true); t.start(); });
    static final Voice out = new Voice();
    static final Bodies bodies = new Bodies(Voice::new);
    static volatile boolean broken;
    private static boolean watching;
    private long sound, channel;
    private int soundRate;

    // --- Lua. Your copy: Echo(x, y, z, delay in ms, reach in tiles) at least once a second while it can speak, Silence() when it can't; Keep() while the
    // recordings are still needed; Forget(why). To the server when your body is taken: Pack() = how many pieces, Piece(1..), Clips(), Seconds(1..).
    // Anybody's taken body: Load(id, piece), Body(id, x, y, z, reach) at least once a second, Say(id, 1..), Drop(id, why). All called ThingsInTheDarkAddon... ---
    @LuaMethod(name = "ThingsInTheDarkAddonEcho", global = true)
    public static boolean echoFrom(double x, double y, double z, double delay, double reach) {
        if (broken) return false;
        watch();
        echo.at((float) x, (float) y, (float) z, (long) delay, (float) reach, System.currentTimeMillis());
        return true;
    }
    @LuaMethod(name = "ThingsInTheDarkAddonSilence", global = true)
    public static void silent() { echo.gone(); }
    @LuaMethod(name = "ThingsInTheDarkAddonKeep", global = true)
    public static void keep() { echo.needed(System.currentTimeMillis()); }
    @LuaMethod(name = "ThingsInTheDarkAddonForget", global = true)
    public static void forget(String why) { echo.wipe(why, out); }

    @LuaMethod(name = "ThingsInTheDarkAddonPack", global = true)
    public static double pack() { return broken ? 0 : echo.pack(); }
    @LuaMethod(name = "ThingsInTheDarkAddonPiece", global = true)
    public static String piece(double i) { return echo.piece((int) i - 1); }
    @LuaMethod(name = "ThingsInTheDarkAddonClips", global = true)
    public static double clips() { return echo.clips(); }
    @LuaMethod(name = "ThingsInTheDarkAddonSeconds", global = true)
    public static double seconds(double clip) { return echo.seconds((int) clip - 1); }
    @LuaMethod(name = "ThingsInTheDarkAddonLoad", global = true)
    public static boolean load(String id, String piece) {
        if (broken || id == null || piece == null) return false;
        watch();
        return bodies.load(id, piece);
    }
    @LuaMethod(name = "ThingsInTheDarkAddonBody", global = true)
    public static void body(String id, double x, double y, double z, double reach) { bodies.at(id, (float) x, (float) y, (float) z, (float) reach, System.currentTimeMillis()); }
    @LuaMethod(name = "ThingsInTheDarkAddonSay", global = true)
    public static boolean say(String id, double clip) {
        try { return !broken && bodies.say(id, (int) clip - 1, (Integer) of("sampleRate"), System.currentTimeMillis()); }
        catch (Throwable t) { fail("speaking", t); return false; }
    }
    @LuaMethod(name = "ThingsInTheDarkAddonDrop", global = true)
    public static double drop(String id) { return bodies.drop(id); }

    // The game's voice thread sleeps once you have left a server, so the deleting doesn't depend on it.
    private static synchronized void watch() {
        if (watching) return;
        watching = true;
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(1000);
                    if (!GameClient.client || GameClient.connection == null) { echo.wipe("you left the server", out); bodies.drop(null); }
                    else echo.unsure(System.currentTimeMillis(), out);
                } catch (Throwable e) { fail("deleting", e); }
            }
        }, "ThingsintheDarkAddon privacy");
        t.setDaemon(true);
        t.start();
    }

    static void fail(String where, Throwable t) {
        if (!broken) System.out.println("[ThingsintheDarkAddon] error in " + where + ", the echo is off until the game is restarted: " + t);
        broken = true;
        echo.gone();
        try { echo.wipe("the echo is off", out); bodies.drop(null); } catch (Throwable again) { }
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
            echo.hear(buffer, (int) Math.min(d.size, buffer.length), (Integer) of("sampleRate"), me.getX(), me.getY(), me.getZ(), System.currentTimeMillis());
        } catch (Throwable t) { fail("hearing", t); }
    }

    public static void tick() {
        if (broken) return;
        try {
            IsoPlayer me = IsoPlayer.getInstance();
            if (!GameClient.client || me == null) echo.gone();
            long now = System.currentTimeMillis();
            float x = me == null ? 0 : me.getX(), y = me == null ? 0 : me.getY(), z = me == null ? 0 : me.getZ();
            echo.tick(x, y, z, now, out);
            bodies.tick(x, y, z, now);
        } catch (Throwable t) { fail("playing", t); }
    }

    private static Object of(String name) throws ReflectiveOperationException {
        Field f = VoiceManager.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(VoiceManager.instance);
    }
    private synchronized void open() {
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
    private synchronized void close() {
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
    @Override public void log(String text) { System.out.println("[ThingsintheDarkAddon] " + text); }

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
