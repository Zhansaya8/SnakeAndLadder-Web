package game.web;

/** The game id does not exist. ApiExceptionHandler answers with 404 Not Found. */
public class GameNotFoundException extends RuntimeException {
    public GameNotFoundException(String message) {
        super(message);
    }
}
