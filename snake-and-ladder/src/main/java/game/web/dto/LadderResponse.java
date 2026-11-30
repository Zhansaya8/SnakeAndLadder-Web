package game.web.dto;

/** A ladder: landing on bottom moves the player up to top. */
public record LadderResponse(int bottom, int top) {
}
