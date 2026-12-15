package org.telegram.ui;

import android.content.Context;
import android.media.AudioManager;

import org.telegram.messenger.ApplicationLoader;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * FOSS stub for Google Cast playback synchronization.
 * Casting is not supported in the FOSS build, so every method is a safe no-op.
 */
public class CastSync {
    public static final int TYPE_PHOTOVIEWER = 0;
    public static final int TYPE_MUSIC = 1;

    public static int type;
    public static final AtomicInteger pending = new AtomicInteger();

    public static void check(int type) {
        CastSync.type = type;
    }

    public static void stop() {
    }

    public static boolean isActive() {
        return false;
    }

    public static long getPosition() {
        return 0;
    }

    public static void seekTo(long position) {
    }

    public static void syncPosition(long position) {
    }

    public static void setPlaying(boolean play) {
    }

    public static boolean isPlaying() {
        return false;
    }

    public static void setSpeed(float speed) {
    }

    public static float getSpeed() {
        return 1f;
    }

    public static boolean isUpdatePending() {
        return false;
    }

    public static float getVolume() {
        return 1f;
    }

    public static float getDeviceVolume() {
        try {
            Context context = ApplicationLoader.applicationContext;
            AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (audioManager == null) {
                return 1f;
            }
            int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            if (max <= 0) {
                return 1f;
            }
            return audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) max;
        } catch (Throwable ignore) {
            return 1f;
        }
    }

    public static void syncInterface() {
    }
}
