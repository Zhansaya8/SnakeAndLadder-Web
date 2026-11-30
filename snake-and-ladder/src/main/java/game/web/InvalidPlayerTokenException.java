package game.web;

/** The X-Player-Token header is missing or wrong. ApiExceptionHandler answers with 403 Forbidden. */
public class InvalidPlayerTokenException extends RuntimeException {
    public InvalidPlayerTokenException(String message) {
        super(message);
    }
}
