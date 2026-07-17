package com.outofbounds;

import java.util.Arrays;
import java.util.List;

final class Puzzle {
    final int id;
    final String clue;
    final ConditionType conditionType;
    final String successLine;
    final List<String> hints;

    Puzzle(int id, String clue, ConditionType conditionType, String successLine, String... hints) {
        this.id = id;
        this.clue = clue;
        this.conditionType = conditionType;
        this.successLine = successLine;
        this.hints = Arrays.asList(hints);
    }
}
