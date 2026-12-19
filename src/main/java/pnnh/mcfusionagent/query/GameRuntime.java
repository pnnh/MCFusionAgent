package pnnh.mcfusionagent.query;

/**
 * Flags set by the real game lifecycle so unit tests never probe Minecraft client classes.
 */
public final class GameRuntime {
    private static volatile boolean client;
    private static volatile boolean server;

    private GameRuntime() {}

    public static void markClient() {
        client = true;
    }

    public static void markServer() {
        server = true;
    }

    public static void clearServer() {
        server = false;
    }

    public static boolean clientAvailable() {
        return client;
    }

    public static boolean serverAvailable() {
        return server;
    }

    public static boolean available() {
        return client || server;
    }
}
