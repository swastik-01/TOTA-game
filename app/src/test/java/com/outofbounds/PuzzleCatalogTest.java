package com.outofbounds;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PuzzleCatalogTest {
    @Test
    public void catalogHasEnoughShippableLevels() {
        assertTrue(PuzzleCatalog.create().size() >= 16);
    }

    @Test
    public void puzzleIdsAreUniqueAndHintsArePresent() {
        List<Puzzle> puzzles = PuzzleCatalog.create();
        Set<Integer> ids = new HashSet<>();
        for (Puzzle puzzle : puzzles) {
            assertTrue("Duplicate id " + puzzle.id, ids.add(puzzle.id));
            assertFalse("Missing clue for " + puzzle.id, puzzle.clue.trim().isEmpty());
            assertFalse("Missing success line for " + puzzle.id, puzzle.successLine.trim().isEmpty());
            assertTrue("Each puzzle should have staged hints", puzzle.hints.size() >= 2);
        }
    }

    @Test
    public void sensorlessCatalogRemovesShakeLevel() {
        List<Puzzle> puzzles = PuzzleCatalog.create(new DeviceCapabilities(false));
        for (Puzzle puzzle : puzzles) {
            assertFalse("Sensorless devices cannot receive shake puzzles", puzzle.conditionType == ConditionType.SHAKE);
        }
    }

    @Test
    public void completionQuotePoolHasLaunchDepth() {
        assertTrue("Quote pool should stay varied for repeated clears", CompletionQuotes.count() >= 50);
    }

    @Test
    public void completionQuotesCycleBeforeRepeating() {
        CompletionQuotes.resetForTests();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < CompletionQuotes.count(); i++) {
            String quote = CompletionQuotes.random();
            assertFalse("Quote should not be blank", quote.trim().isEmpty());
            assertTrue("Quote should not repeat inside one cycle", seen.add(quote));
        }
    }
}
