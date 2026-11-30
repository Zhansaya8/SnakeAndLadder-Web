package game.model;

//Represents the current state of the game
public enum GameState {
    //Players are joining the room
    WAITING,

    //The game is currently running
    PLAYING,

    //n-1 players reached 100
    FINISHED
}