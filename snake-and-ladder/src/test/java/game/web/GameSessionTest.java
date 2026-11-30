package game.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Tests the web layer of one game without starting Spring:
 * chosen colors, names, tokens and "only the current player may roll".
 */
class GameSessionTest {

    @Test
    void playerChoosesColorAndItIsNoLongerAvailable() {
        GameSession game = new GameSession("TEST1", 4);
        assertEquals(List.of("blue", "red", "green", "yellow"), game.availableColors());

        game.join("Ana", "green");

        assertEquals("green", game.toResponse().players().get(0).color());
        assertEquals(List.of("blue", "red", "yellow"), game.availableColors());
    }

    @Test
    void colorIsRequiredAndMustBeFree() {
        GameSession game = new GameSession("TEST2", 4);
        game.join("Ana", "red");

        assertThrows(IllegalArgumentException.class, () -> game.join("Bo", null));     // no color
        assertThrows(IllegalArgumentException.class, () -> game.join("Bo", "RED"));    // taken
        assertThrows(IllegalArgumentException.class, () -> game.join("Bo", "purple")); // unknown
        assertEquals(1, game.getPlayerCount());
    }

    @Test
    void colorIsFreeAgainAfterLeaving() {
        GameSession game = new GameSession("TEST3", 4);
        String ana = game.join("Ana", "blue");
        game.leave(ana);

        assertEquals(List.of("blue", "red", "green", "yellow"), game.availableColors());
    }

    @Test
    void nameFollowsTheSameRuleAsTheSwingJoinPanel() {
        GameSession game = new GameSession("TEST4", 4);

        assertThrows(IllegalArgumentException.class, () -> game.join("  ", "blue"));
        assertThrows(IllegalArgumentException.class, () -> game.join("a:b", "blue"));
        assertThrows(IllegalArgumentException.class, () -> game.join("x".repeat(25), "blue"));
        game.join("지은", "blue"); // Korean names are fine
    }

    @Test
    void onlyTheCurrentPlayerCanRoll() {
        GameSession game = new GameSession("TEST5", 4);
        String ana = game.join("Ana", "blue");
        String bo = game.join("Bo", "red");
        game.start(ana);

        // Ana joined first, so it is Ana's turn: Bo is refused and nothing changes
        assertThrows(IllegalStateException.class, () -> game.roll(bo));
        assertEquals(1, game.toResponse().players().get(1).position());

        game.roll(ana);
        assertEquals("Bo", game.toResponse().currentPlayerName());
    }

    @Test
    void unknownTokenIsRefused() {
        GameSession game = new GameSession("TEST6", 4);
        game.join("Ana", "blue");

        assertThrows(InvalidPlayerTokenException.class, () -> game.start("not-a-real-token"));
    }
}
