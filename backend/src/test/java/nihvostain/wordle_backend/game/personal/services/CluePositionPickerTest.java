package nihvostain.wordle_backend.game.personal.services;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CluePositionPickerTest {

    private static final int WORD_LENGTH = 5;
    private static final long SEED = 42;

    @Test
    void shouldPickEveryPositionOnce_whenAllCluesAreTaken() {
        List<Integer> picked = takeAll(new CluePositionPicker(new Random(SEED)), new HashSet<>());

        assertEquals(WORD_LENGTH, picked.size());
        assertEquals(Set.of(0, 1, 2, 3, 4), new HashSet<>(picked));
    }

    @Test
    void shouldPickSameSequence_whenSeedIsTheSame() {
        List<Integer> first = takeAll(new CluePositionPicker(new Random(SEED)), new HashSet<>());
        List<Integer> second = takeAll(new CluePositionPicker(new Random(SEED)), new HashSet<>());

        assertEquals(first, second);
    }

    @Test
    void shouldNeverPickKnownPositions() {
        CluePositionPicker picker = new CluePositionPicker(new Random(SEED));
        Set<Integer> known = Set.of(0, 2);

        for (int i = 0; i < 100; i++) {
            int position = picker.pick(WORD_LENGTH, known).orElseThrow();
            assertFalse(known.contains(position), "picked known position " + position);
        }
    }

    @Test
    void shouldReturnEmpty_whenAllPositionsAreKnown() {
        CluePositionPicker picker = new CluePositionPicker(new Random(SEED));

        assertTrue(picker.pick(WORD_LENGTH, Set.of(0, 1, 2, 3, 4)).isEmpty());
    }

    /** Takes clues one by one, as a player would, until no position is left. */
    private static List<Integer> takeAll(CluePositionPicker picker, Set<Integer> known) {
        List<Integer> picked = new ArrayList<>();
        OptionalInt next;
        while ((next = picker.pick(WORD_LENGTH, known)).isPresent()) {
            picked.add(next.getAsInt());
            known.add(next.getAsInt());
        }
        return picked;
    }
}
