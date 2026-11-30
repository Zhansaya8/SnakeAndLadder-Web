package game.web.dto;

/**
 * JSON body of POST /api/games/{gameId}/players, for example
 *     {"name": "Saya", "color": "red"}
 * Both are required: the player types the name and chooses the pawn color
 * (blue, red, green or yellow).
 */
public record JoinRequest(String name, String color) {
}
