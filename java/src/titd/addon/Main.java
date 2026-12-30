package titd.addon;

// ThingsintheDark-Addon, Java side: loaded by ZombieBuddy, on players' games only (the JAR lies in media/java/client).
public class Main {
    public static final String VERSION = "0.2.0";       // the mod's version at the last Java change: a new JAR has to be approved again

    public static void main(String[] args) {
        System.out.println("[ThingsintheDarkAddon] Java " + VERSION + " loaded");
        // ZombieBuddy adds Lua functions only when Lua starts; a JAR that comes with a server's mod list is later than that (found out in FMG-RNGesus)
        try {
            if (zombie.Lua.LuaManager.exposer != null && zombie.Lua.LuaManager.env != null) zombie.Lua.LuaManager.exposer.exposeGlobalFunctions(new Voice());
        } catch (Throwable t) { System.out.println("[ThingsintheDarkAddon] error, Lua functions not added: " + t); }
    }
}
