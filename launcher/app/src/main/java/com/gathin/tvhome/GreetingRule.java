package com.gathin.tvhome;

import android.view.KeyEvent;

/**
 * When the greeting may show: once when the TV wakes onto Home, and once after IDLE_MS on Home without a key. Each
 * showing uses up the idle one until the remote is used again. No clock and no views in here, so the JVM tests run it.
 */
final class GreetingRule {
    static final int OFF = 0, ON_WAKE = 1, ALWAYS = 2;
    static final long IDLE_MS = 30_000L;
    /** Home has to be in front this soon after the TV wakes; later it was opened from an app or an input. */
    static final long WAKE_WINDOW_MS = 10_000L;

    private final int level;
    private long wokeAt = -1;
    private boolean armed = true;

    GreetingRule(int level) {
        this.level = level;
    }

    /** The screen came on (or the TV booted) at this time. */
    void wake(long now) {
        if (level >= ON_WAKE) wokeAt = now;
    }

    /** A real key on the remote: the wake's greeting is no longer due, and the idle one may show again. */
    void key() {
        wokeAt = -1;
        armed = true;
    }

    /** True while a wake is waiting for Home to come to the front. */
    boolean wakeDue(long now) {
        return wokeAt >= 0 && now - wokeAt <= WAKE_WINDOW_MS;
    }

    boolean idleDue() {
        return level >= ALWAYS && armed;
    }

    /** The greeting is on screen, for either reason. */
    void shown() {
        wokeAt = -1;
        armed = false;
    }

    /** The keys that keep doing their own work while they also end the greeting; every other key only ends it. */
    static boolean passes(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_HOME:
            case KeyEvent.KEYCODE_POWER:
            case KeyEvent.KEYCODE_SLEEP:
            case KeyEvent.KEYCODE_WAKEUP:
            case KeyEvent.KEYCODE_VOLUME_UP:
            case KeyEvent.KEYCODE_VOLUME_DOWN:
            case KeyEvent.KEYCODE_VOLUME_MUTE:
            case KeyEvent.KEYCODE_MUTE:
                return true;
            default:
                return keyCode == KeyEvent.KEYCODE_TV_INPUT
                        || (keyCode >= KeyEvent.KEYCODE_TV_INPUT_HDMI_1 && keyCode <= KeyEvent.KEYCODE_TV_INPUT_VGA_1);
        }
    }
}
