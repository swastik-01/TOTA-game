package com.outofbounds;

import java.util.List;
import java.util.Set;
import java.util.function.LongSupplier;

final class GameController {
    private final List<Puzzle> puzzles;
    private final GameProgress progress;
    private final RewardGateway rewardGateway;
    private final LongSupplier realtimeClock;
    private long lastSolveRealtimeMs;
    private int lastClearedPuzzleId = -1;
    private String lastClearQuote = "";

    GameController(List<Puzzle> puzzles, GameProgress progress, RewardGateway rewardGateway) {
        this(puzzles, progress, rewardGateway, android.os.SystemClock::elapsedRealtime);
    }

    GameController(
            List<Puzzle> puzzles,
            GameProgress progress,
            RewardGateway rewardGateway,
            LongSupplier realtimeClock
    ) {
        this.puzzles = puzzles;
        this.progress = progress;
        this.rewardGateway = rewardGateway;
        this.realtimeClock = realtimeClock;
        clampCurrentIndex();
    }

    Puzzle currentPuzzle() {
        return puzzles.get(progress.currentIndex());
    }

    int currentIndex() {
        return progress.currentIndex();
    }

    int count() {
        return puzzles.size();
    }

    int solvedCount() {
        return progress.solvedIds().size();
    }

    boolean isCurrentSolved() {
        return progress.solvedIds().contains(currentPuzzle().id);
    }

    boolean canGoNext() {
        return progress.currentIndex() < puzzles.size() - 1
                && (progress.developerMode() || isCurrentSolved() || progress.currentIndex() < unlockedMaxIndex());
    }

    boolean canGoPrevious() {
        return progress.currentIndex() > 0;
    }

    int hintStage() {
        return progress.hintStage(currentPuzzle().id);
    }

    long lastSolveRealtimeMs() {
        return lastSolveRealtimeMs;
    }

    boolean hasFreshClearMessage() {
        return currentPuzzle().id == lastClearedPuzzleId && !lastClearQuote.isEmpty();
    }

    boolean isGameComplete() {
        return isFinalLevel() && isCurrentSolved();
    }

    boolean isFinalLevel() {
        return progress.currentIndex() == puzzles.size() - 1;
    }

    String freshClearQuote() {
        return hasFreshClearMessage() ? lastClearQuote : "";
    }

    boolean evaluate(DeviceSignals signals) {
        Puzzle puzzle = currentPuzzle();
        if (!progress.solvedIds().contains(puzzle.id)
                && PuzzleEvaluator.isSolved(puzzle, signals, progress.baselineEpochDay())) {
            progress.markSolved(puzzle.id);
            lastSolveRealtimeMs = realtimeClock.getAsLong();
            lastClearedPuzzleId = puzzle.id;
            lastClearQuote = CompletionQuotes.random();
            return true;
        }
        return false;
    }

    void previous() {
        if (canGoPrevious()) {
            clearTransientCompletion();
            progress.setCurrentIndex(progress.currentIndex() - 1);
        }
    }

    void next() {
        int nextIndex = progress.currentIndex() + 1;
        if (nextIndex < puzzles.size() && canGoNext()) {
            clearTransientCompletion();
            progress.setCurrentIndex(nextIndex);
        }
    }

    void requestHint(Runnable onChanged) {
        Puzzle puzzle = currentPuzzle();
        int currentStage = progress.hintStage(puzzle.id);
        if (currentStage >= puzzle.hints.size()) {
            return;
        }
        rewardGateway.requestReward(() -> {
            int latest = progress.hintStage(puzzle.id);
            progress.setHintStage(puzzle.id, Math.min(puzzle.hints.size(), latest + 1));
            onChanged.run();
        });
    }

    String visibleHint() {
        Puzzle puzzle = currentPuzzle();
        int stage = progress.hintStage(puzzle.id);
        if (stage <= 0) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        int safeStage = Math.min(stage, puzzle.hints.size());
        for (int i = 0; i < safeStage; i++) {
            if (i > 0) {
                builder.append("\n");
            }
            builder.append(i + 1).append(". ").append(puzzle.hints.get(i));
        }
        return builder.toString();
    }

    String nextHintLabel() {
        if (isGameComplete()) {
            return "ROADMAP";
        }
        int next = hintStage() + 1;
        int total = currentPuzzle().hints.size();
        if (next > total) {
            return "NO MORE HINTS";
        }
        return "HINT " + next + "/" + total;
    }

    boolean canRequestHint() {
        return !isGameComplete() && hintStage() < currentPuzzle().hints.size();
    }

    void reset() {
        progress.resetAll();
        lastSolveRealtimeMs = 0L;
        clearTransientCompletion();
        clampCurrentIndex();
    }

    void toggleDeveloperMode() {
        progress.setDeveloperMode(!progress.developerMode());
    }

    boolean developerMode() {
        return progress.developerMode();
    }

    private int unlockedMaxIndex() {
        Set<Integer> solved = progress.solvedIds();
        int unlocked = 0;
        for (int i = 0; i < puzzles.size(); i++) {
            if (i == 0 || solved.contains(puzzles.get(i - 1).id)) {
                unlocked = i;
            } else {
                break;
            }
        }
        return unlocked;
    }

    private void clampCurrentIndex() {
        int index = progress.currentIndex();
        int max = progress.developerMode() ? puzzles.size() - 1 : unlockedMaxIndex();
        if (index < 0 || index > max) {
            progress.setCurrentIndex(Math.max(0, Math.min(max, index)));
        }
    }

    private void clearTransientCompletion() {
        lastClearedPuzzleId = -1;
        lastClearQuote = "";
    }
}
