package com.outofbounds;

import android.content.SharedPreferences;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

final class GameProgress {
    private static final String KEY_CURRENT_INDEX = "current_index";
    private static final String KEY_SOLVED = "solved";
    private static final String KEY_HINT_PREFIX = "hint_";
    private static final String KEY_BASELINE_EPOCH_DAY = "baseline_epoch_day";
    private static final String KEY_DEVELOPER_MODE = "developer_mode";

    private final SharedPreferences preferences;

    GameProgress(SharedPreferences preferences) {
        this.preferences = preferences;
        if (!preferences.contains(KEY_BASELINE_EPOCH_DAY)) {
            preferences.edit()
                    .putLong(KEY_BASELINE_EPOCH_DAY, LocalDate.now().toEpochDay())
                    .apply();
        }
    }

    int currentIndex() {
        return preferences.getInt(KEY_CURRENT_INDEX, 0);
    }

    void setCurrentIndex(int index) {
        preferences.edit().putInt(KEY_CURRENT_INDEX, Math.max(0, index)).apply();
    }

    long baselineEpochDay() {
        return preferences.getLong(KEY_BASELINE_EPOCH_DAY, LocalDate.now().toEpochDay());
    }

    boolean developerMode() {
        return preferences.getBoolean(KEY_DEVELOPER_MODE, false);
    }

    void setDeveloperMode(boolean enabled) {
        preferences.edit().putBoolean(KEY_DEVELOPER_MODE, enabled).apply();
    }

    Set<Integer> solvedIds() {
        Set<String> raw = preferences.getStringSet(KEY_SOLVED, new HashSet<>());
        HashSet<Integer> result = new HashSet<>();
        for (String id : raw) {
            try {
                result.add(Integer.parseInt(id));
            } catch (NumberFormatException ignored) {
            }
        }
        return result;
    }

    void markSolved(int id) {
        Set<String> raw = new HashSet<>(preferences.getStringSet(KEY_SOLVED, new HashSet<>()));
        raw.add(Integer.toString(id));
        preferences.edit().putStringSet(KEY_SOLVED, raw).apply();
    }

    int hintStage(int puzzleId) {
        return preferences.getInt(KEY_HINT_PREFIX + puzzleId, 0);
    }

    void setHintStage(int puzzleId, int stage) {
        preferences.edit().putInt(KEY_HINT_PREFIX + puzzleId, Math.max(0, stage)).apply();
    }

    void resetAll() {
        long today = LocalDate.now().toEpochDay();
        preferences.edit()
                .clear()
                .putLong(KEY_BASELINE_EPOCH_DAY, today)
                .apply();
    }
}
