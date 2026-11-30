package game.model;

/* Can be expanded:
new player characteristics (name for case the win) 
-> new private final field, add into constructor, and make setter getters
*/

//Represents one player in the game, stores only player data
public class Player{
    //Player name
    private final String name;

    //Color of the player
    private final String color;

    //The player's current position(the game starts from square 1)
    private int position;

    //Let's create a new player
    public Player(String name, String color) {
        if (name == null || name.isBlank()) { //name validation
            throw new IllegalArgumentException("Player name cannot be empty!");
        }

        if (color == null) { // color validation
            throw new IllegalArgumentException("Color cannot be empty!");
        }

        this.name = name;
        this.color = color;
        this.position = Board.FIRST_SQUARE;
    }

    public String getName(){
        return name;
    }
    public String getColor(){
        return color;
    }
    public int getPosition(){
        return position;
    }

    //Let's change the player's position(range 1 to 100)
    public void moveTo(int newPosition) {
        if(newPosition < Board.FIRST_SQUARE || newPosition > Board.LAST_SQUARE) {
            throw new IllegalArgumentException("Position must be between 1 ~ 100");
        }

        this.position = newPosition;
    }
}