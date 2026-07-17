package com.outofbounds;

import android.content.SharedPreferences;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class GameControllerTest {
    @Test
    public void finalLevelDisablesNextEvenInDeveloperMode() {
        GameProgress progress = new GameProgress(new InMemorySharedPreferences());
        GameController controller = new GameController(
                Arrays.asList(
                        new Puzzle(1, "first", ConditionType.APP_RETURNED, "done", "hint"),
                        new Puzzle(2, "last", ConditionType.APP_RETURNED, "done", "hint")
                ),
                progress,
                new FreeHintRewardGateway(),
                () -> 100L
        );

        progress.setDeveloperMode(true);
        controller.next();

        assertEquals(1, controller.currentIndex());
        assertTrue(controller.isFinalLevel());
        assertFalse(controller.canGoNext());
    }

    @Test
    public void completionAppearsOnlyAfterFinalLevelIsSolved() {
        GameController controller = new GameController(
                Arrays.asList(new Puzzle(1, "final", ConditionType.APP_RETURNED, "done", "hint")),
                new GameProgress(new InMemorySharedPreferences()),
                new FreeHintRewardGateway(),
                () -> 100L
        );
        DeviceSignals signals = new DeviceSignals();

        assertFalse(controller.isGameComplete());
        assertFalse(controller.evaluate(signals));
        assertFalse(controller.isGameComplete());

        signals.appReturnToken = 1L;
        assertTrue(controller.evaluate(signals));
        assertTrue(controller.isGameComplete());
        assertFalse(controller.canGoNext());
    }

    @Test
    public void resetClearsHintsSolvedStateDeveloperModeAndCompletion() {
        GameProgress progress = new GameProgress(new InMemorySharedPreferences());
        GameController controller = new GameController(
                Arrays.asList(new Puzzle(1, "final", ConditionType.APP_RETURNED, "done", "hint")),
                progress,
                new FreeHintRewardGateway(),
                () -> 100L
        );
        DeviceSignals signals = new DeviceSignals();
        signals.appReturnToken = 1L;

        controller.requestHint(() -> { });
        progress.setDeveloperMode(true);
        assertTrue(controller.evaluate(signals));
        assertTrue(controller.isGameComplete());

        controller.reset();

        assertFalse(controller.isGameComplete());
        assertFalse(controller.isCurrentSolved());
        assertFalse(progress.developerMode());
        assertEquals(0, controller.hintStage());
    }

    private static final class InMemorySharedPreferences implements SharedPreferences {
        private final Map<String, Object> values = new HashMap<>();

        @Override
        public Map<String, ?> getAll() {
            return new HashMap<>(values);
        }

        @Override
        public String getString(String key, String defValue) {
            Object value = values.get(key);
            return value instanceof String ? (String) value : defValue;
        }

        @Override
        @SuppressWarnings("unchecked")
        public Set<String> getStringSet(String key, Set<String> defValues) {
            Object value = values.get(key);
            return value instanceof Set ? new HashSet<>((Set<String>) value) : defValues;
        }

        @Override
        public int getInt(String key, int defValue) {
            Object value = values.get(key);
            return value instanceof Integer ? (Integer) value : defValue;
        }

        @Override
        public long getLong(String key, long defValue) {
            Object value = values.get(key);
            return value instanceof Long ? (Long) value : defValue;
        }

        @Override
        public float getFloat(String key, float defValue) {
            Object value = values.get(key);
            return value instanceof Float ? (Float) value : defValue;
        }

        @Override
        public boolean getBoolean(String key, boolean defValue) {
            Object value = values.get(key);
            return value instanceof Boolean ? (Boolean) value : defValue;
        }

        @Override
        public boolean contains(String key) {
            return values.containsKey(key);
        }

        @Override
        public Editor edit() {
            return new MemoryEditor();
        }

        @Override
        public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        }

        @Override
        public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        }

        private final class MemoryEditor implements Editor {
            @Override
            public Editor putString(String key, String value) {
                values.put(key, value);
                return this;
            }

            @Override
            public Editor putStringSet(String key, Set<String> value) {
                values.put(key, new HashSet<>(value));
                return this;
            }

            @Override
            public Editor putInt(String key, int value) {
                values.put(key, value);
                return this;
            }

            @Override
            public Editor putLong(String key, long value) {
                values.put(key, value);
                return this;
            }

            @Override
            public Editor putFloat(String key, float value) {
                values.put(key, value);
                return this;
            }

            @Override
            public Editor putBoolean(String key, boolean value) {
                values.put(key, value);
                return this;
            }

            @Override
            public Editor remove(String key) {
                values.remove(key);
                return this;
            }

            @Override
            public Editor clear() {
                values.clear();
                return this;
            }

            @Override
            public boolean commit() {
                return true;
            }

            @Override
            public void apply() {
            }
        }
    }
}
