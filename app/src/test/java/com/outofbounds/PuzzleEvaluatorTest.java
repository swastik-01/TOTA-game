package com.outofbounds;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PuzzleEvaluatorTest {
    @Test
    public void brightnessLowUsesStrictThreshold() {
        Puzzle puzzle = new Puzzle(1, "dark", ConditionType.BRIGHTNESS_LOW, "done", "hint");
        DeviceSignals signals = new DeviceSignals();
        signals.brightnessKnown = true;
        signals.brightnessPercent = 5;
        assertTrue(PuzzleEvaluator.isSolved(puzzle, signals, 100L));
        signals.brightnessPercent = 6;
        assertFalse(PuzzleEvaluator.isSolved(puzzle, signals, 100L));
    }

    @Test
    public void yesterdayRequiresDateBeforeBaseline() {
        Puzzle puzzle = new Puzzle(6, "back", ConditionType.DATE_YESTERDAY, "done", "hint");
        DeviceSignals signals = new DeviceSignals();
        signals.dateKnown = true;
        signals.localEpochDay = 99L;
        assertTrue(PuzzleEvaluator.isSolved(puzzle, signals, 100L));
        signals.localEpochDay = 100L;
        assertFalse(PuzzleEvaluator.isSolved(puzzle, signals, 100L));
    }

    @Test
    public void volumeMaxRequiresKnownMaxVolume() {
        Puzzle puzzle = new Puzzle(5, "loud", ConditionType.VOLUME_MAX, "done", "hint");
        DeviceSignals signals = new DeviceSignals();
        signals.volumeKnown = true;
        signals.mediaVolume = 15;
        signals.maxMediaVolume = 15;
        assertTrue(PuzzleEvaluator.isSolved(puzzle, signals, 100L));
        signals.volumeKnown = false;
        signals.maxMediaVolume = -1;
        assertFalse(PuzzleEvaluator.isSolved(puzzle, signals, 100L));
    }

    @Test
    public void unknownOffStatesDoNotAutoSolve() {
        DeviceSignals signals = new DeviceSignals();

        Puzzle airplaneOff = new Puzzle(14, "online", ConditionType.AIRPLANE_OFF, "done", "hint");
        signals.airplaneModeKnown = false;
        signals.airplaneModeOn = false;
        assertFalse(PuzzleEvaluator.isSolved(airplaneOff, signals, 100L));
        signals.airplaneModeKnown = true;
        assertTrue(PuzzleEvaluator.isSolved(airplaneOff, signals, 100L));

        Puzzle rotationOff = new Puzzle(12, "move", ConditionType.ROTATION_LOCK_OFF, "done", "hint");
        signals.rotationLockKnown = false;
        signals.rotationLockOn = false;
        assertFalse(PuzzleEvaluator.isSolved(rotationOff, signals, 100L));
        signals.rotationLockKnown = true;
        assertTrue(PuzzleEvaluator.isSolved(rotationOff, signals, 100L));
    }

    @Test
    public void shakeRequiresAccelerometer() {
        Puzzle puzzle = new Puzzle(7, "shake", ConditionType.SHAKE, "done", "hint");
        DeviceSignals signals = new DeviceSignals();
        signals.shakeToken = 1L;
        signals.accelerometerAvailable = false;
        assertFalse(PuzzleEvaluator.isSolved(puzzle, signals, 100L));
        signals.accelerometerAvailable = true;
        assertTrue(PuzzleEvaluator.isSolved(puzzle, signals, 100L));
    }
}
