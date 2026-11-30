package game.model;

//Represents a snake on the board,
//Snake drops the player from the high position to the lower one
public class Snake {
    //head -  higher square
    private final int head;

    //tail - lower square
    private final int tail;

    //create a snake
    public Snake(int head, int tail) {
        if (head <= tail) {
            throw new IllegalArgumentException("Snake head must be higher than its tail!");
        }

        this.head = head;
        this.tail = tail;
    }
    
    public int getHead() { 
        return head;
    }
    public int getTail() {
        return tail;
    }

    //Checks if the player landed on the snake's head
    public boolean startsAt(int position) {
        return position == head;
    }
}