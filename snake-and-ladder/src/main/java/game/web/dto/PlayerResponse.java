package game.web.dto;
/**
 * One player as the frontend sees it.
 *
 * number  -> 1, 2, 3, 4 (the "P1" label under the pawn)
 * current -> true for the player whose turn it is
 * rank    -> null while playing, 1 for the winner, 2 for second ... after reaching 100
 */
public record PlayerResponse(
        int number,
        String name,
        String color,
        int position,
        boolean current,
        Integer rank) {
}
