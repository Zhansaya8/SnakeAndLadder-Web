package game.model;

/* Can be expanded:
new game board rules -> new event 
*/

//events that can happen during the turn

//needed for valid values of the events
public enum TurnEvent{
            NONE, // normal move, landed on the empty square
            LADDER, 
            SNAKE,
            OVERSHOOT // player would go further than 100, so just stays on the same place
    }