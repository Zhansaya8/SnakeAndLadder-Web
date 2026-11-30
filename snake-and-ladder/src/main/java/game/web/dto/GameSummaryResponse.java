package game.web.dto;

import java.util.List;

import game.model.GameState;

/** Short info about one game, for a lobby list (GET /api/games). */
public record GameSummaryResponse(
        String gameId,
        GameState state,
        int playerCount,
        int maxPlayers,
        List<String> availableColors) {
}
