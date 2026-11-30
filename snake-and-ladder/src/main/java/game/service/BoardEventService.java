package game.service;

import game.model.Board;
import game.model.Ladder;
import game.model.Snake;
import game.model.TurnEvent;

/* Can be expanded/changed:
check of event square type and event type
*/

//Checks what happens in the game
//when a player lands on a square
public class BoardEventService {
//check if the player landed on a snake or ladder
    public EventResult resolve(Board board, int position) {

        // Board calculates the final destination
        int destination = board.applyBoardEvent(position);

        //If the position did not change ->
        // there is no event(no ladder or snake)
        if(destination == position) {
            return new EventResult(position, TurnEvent.NONE);
        }
        //Check whether the event was a ladder
        for(Ladder ladder : board.getLadders()) {
            if(ladder.startsAt(position)) {
                return new EventResult(destination, TurnEvent.LADDER);
            }
        }
        //Checks whether the event was a snake
        for (Snake snake : board.getSnakes()) {
            if (snake.startsAt(position)) {
                return new EventResult(destination, TurnEvent.SNAKE);
            }
        }
        //For error catching if Board has bugs
        throw new IllegalStateException("Position changed but no snake or ladder starts at " + position); 
    }

    //create an object that will be the result of board event check: new position, reason
    public record EventResult(int finalPosition, TurnEvent eventType){
    }
}
