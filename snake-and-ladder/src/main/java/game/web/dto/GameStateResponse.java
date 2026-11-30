package game.web.dto;

import java.util.List;

import game.model.GameState;
import game.service.GameService;

/**
 * EVERYTHING the frontend needs to draw one game. Spring turns it into JSON.
 *
 * version          -> goes up by 1 on every change, so a page that asks again and again
 *                     can skip redrawing when nothing changed.
 * availableColors  -> pawn colors nobody has taken yet (the join page shows only these).
 * lastTurn         -> GameService.TurnResult of the last roll (dice value, from/to square,
 *                     NONE/SNAKE/LADDER/OVERSHOOT), null before the first roll.
 * winnerName       -> null until the game is FINISHED.
 *
 * EXPANSION: if the frontend team needs another field, add it here and fill it
 * in GameSession.toResponse(). Nothing else has to change.
 */
public record GameStateResponse(
        String gameId,
        GameState state,
        long version,
        int maxPlayers,
        BoardResponse board,
        List<PlayerResponse> players,
        String currentPlayerName,
        String winnerName,
        List<String> ranking,
        List<String> availableColors,
        GameService.TurnResult lastTurn) {
}
