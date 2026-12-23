package nihvostain.wordle_backend.game.personal.services;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

/**
 * Chooses which position of the target word a clue reveals.
 * The random source is injected so tests can use a seeded generator.
 */
@Component
public class CluePositionPicker {

    private final RandomGenerator random;

    public CluePositionPicker(RandomGenerator random) {
        this.random = random;
    }

    /** Returns a random position that is not known yet, or empty when every position is known. */
    public OptionalInt pick(int wordLength, Set<Integer> knownPositions) {
        List<Integer> available = IntStream.range(0, wordLength)
                .filter(position -> !knownPositions.contains(position))
                .boxed()
                .toList();

        if (available.isEmpty()) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(available.get(random.nextInt(available.size())));
    }
}
