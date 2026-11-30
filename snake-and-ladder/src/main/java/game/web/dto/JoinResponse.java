package game.web.dto;

/**
 * Answer after a player joins.
 *
 * token -> SECRET. The frontend keeps it and sends it in the "X-Player-Token" header
 *          for start / roll / leave, so the server knows which player is asking.
 * game  -> the full game state, so the page can draw right away.
 */
public record JoinResponse(String gameId, String playerName, String color, String token, GameStateResponse game) {
}
