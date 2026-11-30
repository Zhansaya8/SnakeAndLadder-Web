package game.web.dto;

/**
 * JSON body of POST /api/games, for example {"maxPlayers": 4}.
 * maxPlayers is optional (2 to 4). Without it the game allows 4 players.
 *
 * A record = a small class that only holds data. Spring turns JSON into this
 * record automatically when a controller parameter has @RequestBody.
 */
public record CreateGameRequest(Integer maxPlayers) {
}
