package org.ushastoe.fluffy.utils;

import android.content.SharedPreferences;

/**
 * JSON restores numbers that fit in 32 bits as ints. SharedPreferences.getLong
 * crashes with ClassCastException if that value was originally a long.
 */
public final class PreferenceLongs {

    private PreferenceLongs() {
    }

    public static long get(SharedPreferences preferences, String key, long defaultValue) {
        if (preferences == null) {
            return defaultValue;
        }
        try {
            return preferences.getLong(key, defaultValue);
        } catch (ClassCastException ignored) {
            int stored;
            try {
                stored = preferences.getInt(key, (int) defaultValue);
            } catch (ClassCastException ignoredAgain) {
                return defaultValue;
            }
            preferences.edit().putLong(key, stored).apply();
            return stored;
        }
    }
}
