package game.web.dto;

import game.service.GameService;

/**
 * Answer of POST /api/games/{gameId}/roll:
 * turn = what happened in this roll (GameService.TurnResult, for a dice animation),
 * game = the new full state (to redraw the pawns).
 */
public record RollResponse(GameService.TurnResult turn, GameStateResponse game) {
}
