package org.telegram.messenger.chromecast;

import java.io.File;
import java.util.Objects;

/**
 * FOSS stub for the Google Cast integration.
 * Casting is not supported in the FOSS build, so this controller never casts anything.
 */
public class ChromecastController {
    private static final ChromecastController INSTANCE = new ChromecastController();

    public static ChromecastController getInstance() {
        return INSTANCE;
    }

    public boolean isCasting() {
        return false;
    }

    public void setCurrentMediaAndCastIfNeeded(ChromecastMediaVariations newMedia) {
    }

    public String setCover(File file) {
        return null;
    }

    public boolean isPlaying(ChromecastMediaVariations media) {
        return false;
    }

    public static boolean eq(ChromecastMediaVariations a, ChromecastMediaVariations b) {
        return Objects.equals(a, b);
    }

    public static boolean eq(ChromecastMedia a, ChromecastMedia b) {
        return Objects.equals(a, b);
    }

    public void onDestroy() {
    }
}
