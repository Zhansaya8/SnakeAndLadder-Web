package game.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * The team's classes already throw exceptions with clear messages
 * ("color already used", "At least 2 players are required." ...).
 *
 * @RestControllerAdvice -> this class watches ALL controllers.
 * @ExceptionHandler(X)  -> when a controller method throws X, Spring calls this method instead
 *                          of showing an error page, and sends back e.g.
 *                          409  {"error": "It is not your turn. It is Ana's turn."}
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    // Bad input: empty name, used color ... -> 400 Bad Request
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return error(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    // Right input at the wrong moment: not your turn, game already started, game full -> 409 Conflict
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> conflict(IllegalStateException e) {
        return error(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(GameNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(GameNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(InvalidPlayerTokenException.class)
    public ResponseEntity<Map<String, String>> forbidden(InvalidPlayerTokenException e) {
        return error(HttpStatus.FORBIDDEN, e.getMessage());
    }

    // The request body is missing or is not valid JSON
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> unreadable(HttpMessageNotReadableException e) {
        return error(HttpStatus.BAD_REQUEST, "Request body is missing or is not valid JSON.");
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(Map.of("error", message == null ? status.getReasonPhrase() : message));
    }
}