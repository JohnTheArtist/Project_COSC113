import java.nio.file.Path;

// Keeps the palette and locally bundled font paths consistent between the windows.
final class DemoLook {
    static final String BLACK = "#000000";
    static final String DARK = "#101014";
    static final String IVORY = "#f7f1e6";
    static final String INK = "#18171a";
    static final String GOLD = "#ffce00";
    static final String RULE = "#625e63";
    static final String MUTED = "#d0c8b9";
    static final String LILAC = "#e9d6ee";
    static final String STARTUP_LOGO = "bowie-state-official-black.png";
    static final String STARTUP_MESSAGE = "Loading BowieConnect…";
    static final int STARTUP_LOGO_WIDTH = 246;
    static final int STARTUP_MIN_MILLIS = 1400;
    static final int STARTUP_FADE_MILLIS = 420;

    private DemoLook() { }

    static Path asset(String name) {
        return Path.of(System.getProperty("bowie.assets"), name);
    }

    // Starts and ends at zero so a new sweep begins without a visible jump.
    static double reflection(double phase) {
        return Math.sin(Math.PI * phase);
    }
}
