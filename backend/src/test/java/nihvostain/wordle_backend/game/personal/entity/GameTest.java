package nihvostain.wordle_backend.game.personal.entity;

import nihvostain.wordle_backend.game.common.util.Level;
import nihvostain.wordle_backend.game.personal.exception.ClueNotAllowedException;
import nihvostain.wordle_backend.game.personal.model.GameStatus;
import nihvostain.wordle_backend.game.personal.model.Mode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameTest {

    @ParameterizedTest
    @EnumSource(value = Mode.class, names = "PERSONAL", mode = EnumSource.Mode.EXCLUDE)
    void shouldRejectClues_whenModeIsNotPersonal(Mode mode) {
        Game game = gameInMode(mode);

        assertThrows(ClueNotAllowedException.class, game::ensureCluesAllowed);
    }

    @Test
    void shouldAllowClues_whenModeIsPersonal() {
        Game game = gameInMode(Mode.PERSONAL);

        assertDoesNotThrow(game::ensureCluesAllowed);
    }

    private static Game gameInMode(Mode mode) {
        return new Game(null, "APPLE", mode, Level.A1, GameStatus.IN_PROGRESS);
    }
}
