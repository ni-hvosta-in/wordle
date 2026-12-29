package nihvostain.wordle_backend.game.personal.exception;

public class ClueNotAllowedException extends RuntimeException {
    public ClueNotAllowedException(String message) {
        super(message);
    }
}
