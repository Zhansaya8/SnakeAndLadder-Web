package game.web.dto;

/** A snake: landing on head moves the player down to tail. */
public record SnakeResponse(int head, int tail) {
}
