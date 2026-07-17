package com.outofbounds;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class PuzzleCatalog {
    private PuzzleCatalog() {
    }

    static List<Puzzle> create() {
        return create(DeviceCapabilities.allSupportedForTests());
    }

    static List<Puzzle> create(DeviceCapabilities capabilities) {
        ArrayList<Puzzle> levels = new ArrayList<>();
        levels.add(new Puzzle(
                1,
                "It's too bright in here.",
                ConditionType.BRIGHTNESS_LOW,
                "The screen finally whispers.",
                "The room is not the problem.",
                "Pull down quick settings.",
                "Lower the device brightness to the minimum."
        ));
        levels.add(new Puzzle(
                2,
                "Cut the signal.",
                ConditionType.AIRPLANE_ON,
                "No bars. No borders.",
                "The app is asking for silence from the network.",
                "Look for the setting with wings.",
                "Turn Airplane mode on."
        ));
        levels.add(new Puzzle(
                3,
                "I'm starving.",
                ConditionType.CHARGING,
                "Power changes everything.",
                "It needs more than attention.",
                "Feed the device, not the game.",
                "Plug the phone into a charger."
        ));
        levels.add(new Puzzle(
                4,
                "Look away. Give me some privacy.",
                ConditionType.APP_RETURNED,
                "You left. It noticed.",
                "Staring will not help.",
                "Leave the app and come back.",
                "Press Home or Recents, then reopen TOTA."
        ));
        levels.add(new Puzzle(
                5,
                "Turn it up to 11.",
                ConditionType.VOLUME_MAX,
                "Louder than the rules.",
                "This clue has a physical button.",
                "Use the volume controls.",
                "Raise media volume to maximum."
        ));
        levels.add(new Puzzle(
                6,
                "We need to go back.",
                ConditionType.DATE_YESTERDAY,
                "Yesterday was the key.",
                "The answer is not in this minute.",
                "The calendar is part of the level.",
                "Set the device date to yesterday, then return."
        ));
        if (capabilities.accelerometerAvailable()) {
            levels.add(new Puzzle(
                    7,
                    "Shake it off.",
                    ConditionType.SHAKE,
                    "The device moved before the idea did.",
                    "The words are not metaphorical.",
                    "Motion matters.",
                    "Shake the device sharply."
            ));
        }
        levels.add(new Puzzle(
                8,
                "Join the dark side.",
                ConditionType.DARK_MODE,
                "The system changed its mind.",
                "The app wants the whole phone to change tone.",
                "Look for display appearance.",
                "Turn on system Dark mode."
        ));
        levels.add(new Puzzle(
                9,
                "Total silence.",
                ConditionType.VOLUME_MIN,
                "Quiet enough to pass through.",
                "The opposite of level five.",
                "Make media silent.",
                "Lower media volume to zero."
        ));
        levels.add(new Puzzle(
                10,
                "Sideways thinking.",
                ConditionType.LANDSCAPE,
                "The answer rotated into view.",
                "The phone may understand geometry better than text.",
                "Turn the device.",
                "Rotate the phone to landscape."
        ));
        levels.add(new Puzzle(
                11,
                "Hold that thought.",
                ConditionType.ROTATION_LOCK_ON,
                "Fixed in place.",
                "The previous trick should now be forbidden.",
                "The control often lives in quick settings.",
                "Turn rotation lock on."
        ));
        levels.add(new Puzzle(
                12,
                "Let the world move again.",
                ConditionType.ROTATION_LOCK_OFF,
                "The boundary loosened.",
                "Undo the lock you just made.",
                "Find the same quick setting.",
                "Turn rotation lock off."
        ));
        levels.add(new Puzzle(
                13,
                "Show me everything.",
                ConditionType.BRIGHTNESS_HIGH,
                "Nothing left hidden.",
                "This is the opposite of the first test.",
                "The answer is in display brightness.",
                "Raise brightness to maximum."
        ));
        levels.add(new Puzzle(
                14,
                "Come back online.",
                ConditionType.AIRPLANE_OFF,
                "The outside world returned.",
                "Undo the signal cut.",
                "The winged setting must be off.",
                "Turn Airplane mode off."
        ));
        levels.add(new Puzzle(
                15,
                "Face forward.",
                ConditionType.PORTRAIT,
                "Upright again.",
                "The answer is not sideways this time.",
                "Hold the phone normally.",
                "Rotate the phone to portrait."
        ));
        levels.add(new Puzzle(
                16,
                "Bring back the light.",
                ConditionType.LIGHT_MODE,
                "The system stepped out of the dark.",
                "Undo the dark-side choice.",
                "Appearance settings are outside the app.",
                "Turn system Dark mode off."
        ));
        return Collections.unmodifiableList(levels);
    }
}
