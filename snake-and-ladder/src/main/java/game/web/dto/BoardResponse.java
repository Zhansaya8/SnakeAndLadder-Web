package game.web.dto;

import java.util.List;

/**
 * The board of one game, exactly as the team's Board generated it (random per game).
 * Every player of that game receives the same positions. Numbering is the same as the
 * Swing BoardPanel: square 1 bottom-left, rows go left-to-right then right-to-left, 100 top-left.
 */
public record BoardResponse(
        int gridSize,
        int firstSquare,
        int lastSquare,
        List<SnakeResponse> snakes,
        List<LadderResponse> ladders) {
}
