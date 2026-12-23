package nihvostain.wordle_backend.game.personal.exception;

public class NoActiveGameException extends RuntimeException {
    public NoActiveGameException(String message) {
        super(message);
    }
}
