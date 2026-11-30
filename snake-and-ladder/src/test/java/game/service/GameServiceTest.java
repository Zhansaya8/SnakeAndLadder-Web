package game.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import game.model.Board;
import game.model.GameState;
import game.model.Ladder;
import game.model.Player;
import game.model.Snake;
import game.model.TurnEvent;

/**
 * Checks that the team's game logic works the same inside the web project.
 * Nothing in GameService or Board is changed: the board is random, so each test first
 * LOOKS at where this board's snake or ladder is, places the player a few squares before it,
 * and gives GameService a dice that rolls exactly that number.
 * Run with: right-click -> Run As -> JUnit Test
 */
class GameServiceTest {

    // A dice that returns the given values in order (instead of random numbers).
    private static DiceService dice(int... values) {
        return new DiceService() {
            private int next = 0;

            @Override
            public int roll() {
                return values[next++];
            }
        };
    }

    private static GameService startedGame(Board board, DiceService dice, Player ana, Player bo) {
        GameService game = new GameService(board, dice, new BoardEventService(), 4);
        game.addPlayer(ana);
        game.addPlayer(bo);
        game.startGame();
        return game;
    }

    // How far before the target square to start: 1 to 6 (a dice value), never below square 1.
    private static int stepsBefore(int target) {
        return Math.min(6, target - Board.FIRST_SQUARE);
    }

    @Test
    void ladderMovesPlayerUp() {
        Board board = new Board(); // random, like in a real game
        Ladder ladder = board.getLadders().get(0);
        int steps = stepsBefore(ladder.getBottom());

        Player ana = new Player("Ana", "blue");
        Player bo = new Player("Bo", "red");
        GameService game = startedGame(board, dice(steps), ana, bo);
        ana.moveTo(ladder.getBottom() - steps); // stand just before the ladder

        GameService.TurnResult result = game.playTurn(); // Ana lands on the bottom -> climbs

        assertEquals(TurnEvent.LADDER, result.eventType());
        assertEquals(ladder.getTop(), ana.getPosition());
        assertEquals("Bo", result.nextPlayerName());
    }

    @Test
    void snakeMovesPlayerDown() {
        Board board = new Board();
        Snake snake = board.getSnakes().get(0);
        int steps = stepsBefore(snake.getHead());

        Player ana = new Player("Ana", "blue");
        Player bo = new Player("Bo", "red");
        GameService game = startedGame(board, dice(steps), ana, bo);
        ana.moveTo(snake.getHead() - steps); // stand just before the snake's head

        GameService.TurnResult result = game.playTurn(); // Ana lands on the head -> slides down

        assertEquals(TurnEvent.SNAKE, result.eventType());
        assertEquals(snake.getTail(), ana.getPosition());
    }

    @Test
    void rollOverHundredStaysAndExactHundredWins() {
        Player ana = new Player("Ana", "blue");
        Player bo = new Player("Bo", "red");
        GameService game = startedGame(new Board(), dice(5, 1, 3), ana, bo);
        ana.moveTo(97); // close to the finish (100 itself never has a snake or ladder)

        GameService.TurnResult over = game.playTurn(); // Ana: 97 + 5 = 102 -> stays
        assertEquals(TurnEvent.OVERSHOOT, over.eventType());
        assertEquals(97, ana.getPosition());

        game.playTurn();                               // Bo moves 1 (wherever the board sends him)
        GameService.TurnResult win = game.playTurn();  // Ana: 97 + 3 = 100 exactly

        assertEquals(100, ana.getPosition());
        assertEquals(GameState.FINISHED, win.gameState());
        assertEquals(ana, game.getWinner());
        assertEquals(List.of(ana, bo), game.getRanking());
    }

    @Test
    void cannotJoinAfterStart() {
        Player ana = new Player("Ana", "blue");
        Player bo = new Player("Bo", "red");
        GameService game = startedGame(new Board(), dice(1), ana, bo);

        assertThrows(IllegalStateException.class, () -> game.addPlayer(new Player("Cy", "green")));
    }
}
