package game.web;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import game.web.dto.GameSummaryResponse;

/**
 * Keeps ALL games that run on the web server at the same time.
 *
 * @Service -> Spring creates exactly ONE GameSessionManager when the app starts and passes it
 *             to every class that needs it (GameController gets it in its constructor).
 * ConcurrentHashMap -> a Map that stays correct when many requests use it at the same moment.
 *
 * EXPANSION (suggestion): only one game for the whole class -> create one game at startup
 * and let every player join that code.
 */
@Service
public class GameSessionManager {

    private static final int MIN_PLAYERS = 2;
    private static final int MAX_PLAYERS = GameSession.COLORS.size(); // one color per player = 4

    // Short codes are easy to share ("Join game K7Q2M"). No 0/O and 1/I, they look alike.
    private static final String CODE_LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 5;

    // Games nobody touched for this long are deleted by removeIdleGames().
    private static final long IDLE_TIMEOUT_MILLIS = 2 * 60 * 60 * 1000L; // 2 hours

    private final Map<String, GameSession> games = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public GameSession createGame(Integer maxPlayers) {
        int max = maxPlayers == null ? MAX_PLAYERS : maxPlayers;
        if (max < MIN_PLAYERS || max > MAX_PLAYERS) {
            throw new IllegalArgumentException(
                    "Max players must be between " + MIN_PLAYERS + " and " + MAX_PLAYERS + ".");
        }
        while (true) {
            String code = newCode();
            GameSession session = new GameSession(code, max);
            // putIfAbsent is atomic: two games can never get the same code
            if (games.putIfAbsent(code, session) == null) {
                return session;
            }
        }
    }

    public GameSession getGame(String gameId) {
        GameSession session = gameId == null ? null : games.get(gameId.toUpperCase());
        if (session == null) {
            throw new GameNotFoundException("Game " + gameId + " does not exist.");
        }
        return session;
    }

    public List<GameSummaryResponse> listGames() {
        List<GameSummaryResponse> list = new ArrayList<>();
        for (GameSession g : games.values()) {
            list.add(new GameSummaryResponse(
                    g.getId(), g.getState(), g.getPlayerCount(), g.getMaxPlayers(), g.availableColors()));
        }
        list.sort(Comparator.comparing(GameSummaryResponse::gameId));
        return list;
    }

    /** Called after a player leaves: a game with nobody in it is deleted. */
    public void removeIfEmpty(GameSession session) {
        if (session.isEmpty()) {
            games.remove(session.getId(), session);
        }
    }

    /**
     * @Scheduled -> Spring calls this method by itself every 10 minutes
     * (works because SnakeAndLadderApplication has @EnableScheduling).
     * Deletes games nobody used for 2 hours, e.g. when players just closed the browser.
     */
    @Scheduled(fixedRate = 10 * 60 * 1000)
    public void removeIdleGames() {
        long now = System.currentTimeMillis();
        games.values().removeIf(g -> now - g.getLastActivityMillis() > IDLE_TIMEOUT_MILLIS);
    }

    private String newCode() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CODE_LETTERS.charAt(random.nextInt(CODE_LETTERS.length())));
        }
        return code.toString();
    }
}
