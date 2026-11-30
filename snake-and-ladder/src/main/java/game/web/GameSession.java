package game.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import game.model.Board;
import game.model.GameState;
import game.model.Ladder;
import game.model.Player;
import game.model.Snake;
import game.service.BoardEventService;
import game.service.DiceService;
import game.service.GameService;
import game.web.dto.BoardResponse;
import game.web.dto.GameStateResponse;
import game.web.dto.LadderResponse;
import game.web.dto.PlayerResponse;
import game.web.dto.SnakeResponse;

/**
 * ONE game on the web server. A plain Java class (no Spring annotation):
 * GameSessionManager creates one per game with "new".
 *
 * All game rules stay in the team's GameService and are NOT changed here
 * (dice, movement, snakes, ladders, overshoot, ranking, winner).
 * GameSession only adds what a web request needs:
 *   - a secret token per player, so the server knows WHO sent a request
 *   - checking the request before passing it to GameService
 *   - turning the game into GameStateResponse (JSON for the frontend)
 *
 * The methods are "synchronized" because many browsers call the same game at the same
 * time (different threads); two fast "Roll" clicks are handled one after the other.
 */
public class GameSession {

    // The pawn colors a player can choose (the same as the Swing JoinPanel).
    // EXPANSION: more players -> add a color here and in the web join page.
    public static final List<String> COLORS = List.of("blue", "red", "green", "yellow");

    // Same name rule as the Swing JoinPanel.
    private static final int MAX_NAME_LENGTH = 24;
    private static final String FORBIDDEN_NAME_CHARS = ".*[|,:\\r\\n].*";

    private final String id;
    private final int maxPlayers;
    private final GameService game; // the team's game logic, used as it is

    // token -> player. Only the server and that player's browser know the token.
    private final Map<String, Player> playersByToken = new LinkedHashMap<>();

    private GameService.TurnResult lastTurn;
    private long version;
    private long lastActivityMillis = System.currentTimeMillis();

    public GameSession(String id, int maxPlayers) {
        this.id = id;
        this.maxPlayers = maxPlayers;
        // new Board() = the team's random board, a new one for every game.
        // The GameService constructor with 4 parameters already exists in the team's code.
        this.game = new GameService(new Board(), new DiceService(), new BoardEventService(), maxPlayers);
    }

    public String getId() {
        return id;
    }

    /**
     * Adds a player with the name they typed and the color they chose.
     * Returns the secret token. GameService.addPlayer still does its own checks
     * (game not started, not full, name and color not used).
     */
    public synchronized String join(String name, String color) {
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty() || cleanName.length() > MAX_NAME_LENGTH
                || cleanName.matches(FORBIDDEN_NAME_CHARS)) {
            throw new IllegalArgumentException("Use 1–24 characters without | , or :.");
        }
        if (color == null || color.isBlank()) {
            throw new IllegalArgumentException("Choose your pawn color: " + availableColors() + ".");
        }
        String chosenColor = color.trim().toLowerCase(Locale.ROOT);
        if (!availableColors().contains(chosenColor)) {
            throw new IllegalArgumentException(
                    "That pawn is unavailable. Choose another color: " + availableColors() + ".");
        }

        Player player = new Player(cleanName, chosenColor);
        game.addPlayer(player);

        String token = UUID.randomUUID().toString();
        playersByToken.put(token, player);
        changed();
        return token;
    }

    /** The player with this token leaves. Uses GameService.removePlayer as it is. */
    public synchronized void leave(String token) {
        Player player = requirePlayer(token);
        game.removePlayer(player);
        playersByToken.remove(token);
        changed();
    }

    /**
     * Starts the game. GameService.startGame decides if it is allowed
     * (at least 2 players, not already playing; after FINISHED it starts a rematch).
     * EXPANSION (suggestion): only the first player ("host") may start -> compare
     * player with game.getPlayers().get(0) here and throw IllegalStateException otherwise.
     */
    public synchronized void start(String token) {
        requirePlayer(token);
        game.startGame();
        lastTurn = null;
        changed();
    }

    /**
     * Rolls the dice for the player with this token.
     *
     * The web check: GameService.playTurn() always plays for the current player, so before
     * calling it the server makes sure the REQUEST comes from that player. The dice value,
     * movement, snakes, ladders and winner are then decided by GameService, never by the browser.
     */
    public synchronized GameService.TurnResult roll(String token) {
        Player player = requirePlayer(token);
        if (game.getState() != GameState.PLAYING) {
            throw new IllegalStateException("The game is not currently playing.");
        }
        Player current = game.getCurrentPlayer();
        if (current != player) {
            throw new IllegalStateException("It is not your turn. It is " + current.getName() + "'s turn.");
        }
        GameService.TurnResult result = game.playTurn();
        lastTurn = result;
        changed();
        return result;
        // EXPANSION (suggestion): a turn timer -> remember when the turn started and let a
        // @Scheduled method skip a player who does not roll within 30 seconds.
    }

    /** Colors nobody in this game has taken yet, in the COLORS order. */
    public synchronized List<String> availableColors() {
        List<String> free = new ArrayList<>(COLORS);
        for (Player p : game.getPlayers()) {
            free.remove(p.getColor().toLowerCase(Locale.ROOT));
        }
        return free;
    }

    /** Builds the full state for the frontend from the team's GameService getters. */
    public synchronized GameStateResponse toResponse() {
        List<Player> players = game.getPlayers();
        List<Player> ranking = game.getRanking();
        boolean playing = game.getState() == GameState.PLAYING;
        Player current = playing ? game.getCurrentPlayer() : null;

        List<PlayerResponse> playerResponses = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            int rankIndex = ranking.indexOf(p);
            playerResponses.add(new PlayerResponse(
                    i + 1,
                    p.getName(),
                    p.getColor(),
                    p.getPosition(),
                    p == current,
                    rankIndex == -1 ? null : rankIndex + 1));
        }

        List<String> rankingNames = new ArrayList<>();
        for (Player p : ranking) {
            rankingNames.add(p.getName());
        }

        Player winner = game.getWinner();

        return new GameStateResponse(
                id,
                game.getState(),
                version,
                maxPlayers,
                boardResponse(game.getBoard()),
                playerResponses,
                current == null ? null : current.getName(),
                winner == null ? null : winner.getName(),
                rankingNames,
                availableColors(),
                lastTurn);
    }

    public synchronized GameState getState() {
        return game.getState();
    }

    public synchronized int getPlayerCount() {
        return game.getPlayers().size();
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public synchronized boolean isEmpty() {
        return playersByToken.isEmpty();
    }

    public synchronized long getLastActivityMillis() {
        return lastActivityMillis;
    }

    // ------------------------------------------------------------------ helpers

    private Player requirePlayer(String token) {
        Player player = token == null ? null : playersByToken.get(token);
        if (player == null) {
            throw new InvalidPlayerTokenException("You are not a player in game " + id + ".");
        }
        return player;
    }

    private static BoardResponse boardResponse(Board board) {
        List<SnakeResponse> snakes = new ArrayList<>();
        for (Snake s : board.getSnakes()) {
            snakes.add(new SnakeResponse(s.getHead(), s.getTail()));
        }
        List<LadderResponse> ladders = new ArrayList<>();
        for (Ladder l : board.getLadders()) {
            ladders.add(new LadderResponse(l.getBottom(), l.getTop()));
        }
        return new BoardResponse(Board.GRID_SIZE, Board.FIRST_SQUARE, Board.LAST_SQUARE, snakes, ladders);
    }

    private void changed() {
        version++;
        lastActivityMillis = System.currentTimeMillis();
    }
}
