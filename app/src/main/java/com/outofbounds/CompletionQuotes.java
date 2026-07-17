package com.outofbounds;

import java.util.Random;

final class CompletionQuotes {
    private static final Random RANDOM = new Random();

    private static final String[] QUOTES = {
            "Clean solve. No notes.",
            "That move had main character energy.",
            "Puzzle got outplayed.",
            "You saw the angle nobody else saw.",
            "Tiny clue. Massive brain.",
            "That was smooth enough to leave fingerprints.",
            "The app blinked first.",
            "You cooked that one.",
            "Low-key elite move.",
            "The room changed because you did.",
            "That solve had receipts.",
            "Brain unlocked a side quest.",
            "Rules bent. You stayed calm.",
            "That was not luck. That was pattern sense.",
            "You found the door in the wall.",
            "Certified outside-the-box behavior.",
            "The clue tried to hide. You found it anyway.",
            "Soft flex, hard solve.",
            "That answer came from another dimension.",
            "You made the phone part of the puzzle.",
            "The system got used as a tool. Respect.",
            "That was a clean little reality hack.",
            "Your instincts passed the vibe check.",
            "You solved it without asking the obvious question.",
            "The puzzle had one job. You ruined it beautifully.",
            "That was a rare brain tap.",
            "You turned confusion into progress.",
            "The answer was outside. You went there.",
            "Subtle clue, sharp finish.",
            "That was clever in public.",
            "You made minimalism look loud.",
            "The phone understood the assignment.",
            "You did not force it. You noticed it.",
            "Another boundary removed.",
            "That solve had quiet confidence.",
            "You turned the device into a key.",
            "The obvious path was bait. You skipped it.",
            "You found the cheat code without cheating.",
            "That was a neat bit of chaos.",
            "Signal read. Move made. Level cleared.",
            "You just made the UI lose an argument.",
            "The puzzle folded first.",
            "Your brain took the scenic route and won.",
            "Small action. Big reveal.",
            "That was a premium-grade hunch.",
            "You caught the clue in 4K.",
            "Clean hands, clever mind.",
            "You gave the puzzle zero breathing room.",
            "That was sharper than it needed to be.",
            "The level tried mystery. You chose clarity.",
            "You did the weird thing and it worked.",
            "Reality became the controller.",
            "The clue left the app. You followed.",
            "You understood the silence between the words.",
            "That one deserved a tiny victory lap.",
            "You solved the screen by leaving the screen.",
            "The phone was the map all along.",
            "You made the hint unnecessary.",
            "No panic. Just precision.",
            "That was a tasteful little mind flip.",
            "The level thought it was safe. It was not.",
            "You read the device like a second language.",
            "Clean hit. Next wall.",
            "Your curiosity just paid rent.",
            "That was oddly satisfying.",
            "The outside world did the final click.",
            "You made the puzzle look dramatic.",
            "That solve had no wasted motion.",
            "You stepped out and came back with the answer.",
            "The boundary was fake. You proved it."
    };

    private static final int[] ORDER = new int[QUOTES.length];
    private static int cursor = ORDER.length;
    private static int lastQuoteIndex = -1;

    static {
        for (int i = 0; i < ORDER.length; i++) {
            ORDER[i] = i;
        }
    }

    private CompletionQuotes() {
    }

    static synchronized String random() {
        if (cursor >= ORDER.length) {
            shuffleOrder();
            cursor = 0;
            if (ORDER.length > 1 && ORDER[0] == lastQuoteIndex) {
                swap(0, 1);
            }
        }
        int quoteIndex = ORDER[cursor++];
        lastQuoteIndex = quoteIndex;
        return QUOTES[quoteIndex];
    }

    static int count() {
        return QUOTES.length;
    }

    static synchronized void resetForTests() {
        for (int i = 0; i < ORDER.length; i++) {
            ORDER[i] = i;
        }
        cursor = ORDER.length;
        lastQuoteIndex = -1;
    }

    private static void shuffleOrder() {
        for (int i = ORDER.length - 1; i > 0; i--) {
            swap(i, RANDOM.nextInt(i + 1));
        }
    }

    private static void swap(int first, int second) {
        int value = ORDER[first];
        ORDER[first] = ORDER[second];
        ORDER[second] = value;
    }
}
