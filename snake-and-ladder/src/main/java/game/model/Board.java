package game.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/* Can be expanded/changed:
grid size
last square
snakes number
ladders number
range where ladders/snakes can be generated
results of event, snake-tail, ladder-top
*/


// Stores the snakes and ladders used by the game and the GUI.
// Landing on square and which event happens
public class Board {
    public static final int GRID_SIZE = 10;
    public static final int FIRST_SQUARE = 1;
    public static final int LAST_SQUARE = 100;
    public static final int SNAKE_NUM = 5;
    public static final int LADDER_NUM = 5;

    private static final int MIN_ROW_GAP = 1;
    private static final int NO_ROW = -1;

    //list references never change, only copied
    private final List<Snake> snakes = new ArrayList<>();
    private final List<Ladder> ladders = new ArrayList<>();
    private final Random random = new Random();

    //new board is new random layout
    public Board() {
        setupDefaultEvents();
    }

    // Generate five ladders and five snakes on distinct squares.
    private void setupDefaultEvents() {
        //to avoid collisions between ladders and snakes
        Set<Integer> usedSquares = new HashSet<>(); 

        for (int i = 0; i < LADDER_NUM; i++) {
            int first = nextUnusedSquare(usedSquares, NO_ROW); 
            int second = nextUnusedSquare(usedSquares, rowOf(first));
            //smaller one is bottom, bigger one is top
            ladders.add(new Ladder(Math.min(first, second), Math.max(first, second)));
        }

        for (int i = 0; i < SNAKE_NUM; i++) {
            int first = nextUnusedSquare(usedSquares, NO_ROW);
            int second = nextUnusedSquare(usedSquares, rowOf(first));
            //bigger one is head, smaller one is tail
            snakes.add(new Snake(Math.max(first, second), Math.min(first, second)));
        }
    }

    // Keep start and finish clear and prevent overlapping event endpoints by using not used squares
    private int nextUnusedSquare(Set<Integer> usedSquares, int rowToAvoid) {
        int square;
        do {
            square = random.nextInt(LAST_SQUARE - FIRST_SQUARE - 1) + FIRST_SQUARE + 1; //2-99
        } while (usedSquares.contains(square) || !isFarEnough(square, rowToAvoid)); //Set cannot have repetitions, so check if contains

        usedSquares.add(square);
        return square;
    }

    //check the gap between start and end of snake/ladder
    private boolean isFarEnough(int square, int otherRow){
        if(otherRow == NO_ROW) {
            return true; //no restrictions for the start
        }
        //distance between rows
        return Math.abs(rowOf(square) - otherRow) >= MIN_ROW_GAP;
    }

    //find row of square to make sure start and end of snake/ladder are 1 layer apart
    private int rowOf(int square){
        return (square - 1) / GRID_SIZE;
    }

    // Return the destination if an event starts here, otherwise just stay
    public int applyBoardEvent(int position) {
        for (Ladder ladder : ladders) {
            if (ladder.startsAt(position)) {
                return ladder.getTop();
            }
        }
        for (Snake snake : snakes) {
            if (snake.startsAt(position)) {
                return snake.getTail();
            }
        }
        return position;
    }

    //copies of lists for GUI and services, read-only
    public List<Snake> getSnakes() {
        return List.copyOf(snakes);
    }

    public List<Ladder> getLadders() {
        return List.copyOf(ladders);
    }
}
