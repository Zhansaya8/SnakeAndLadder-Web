package game.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import game.service.GameService;
import game.web.dto.CreateGameRequest;
import game.web.dto.GameStateResponse;
import game.web.dto.GameSummaryResponse;
import game.web.dto.JoinRequest;
import game.web.dto.JoinResponse;
import game.web.dto.PlayerResponse;
import game.web.dto.RollResponse;

/**
 * The game endpoints: the URLs the frontend calls with fetch().
 *
 * @RestController       -> Spring creates this class and sends every method's return value
 *                          back to the browser as JSON.
 * @RequestMapping(...)  -> every URL in this class starts with /api/games.
 * @GetMapping / @PostMapping / @DeleteMapping -> which HTTP method + URL runs which Java method.
 * @PathVariable         -> takes a part of the URL, e.g. K7Q2M from /api/games/K7Q2M.
 * @RequestBody          -> turns the JSON the browser sent into a Java record.
 * @RequestHeader        -> reads a header, here the player's secret token.
 * @ResponseStatus       -> the HTTP status to send on success (201 Created, 204 No Content).
 *
 * The controller holds NO game rules: it passes each request on to GameSession,
 * which uses the team's GameService.
 */
@RestController
@RequestMapping("/api/games")
public class GameController {

    private static final String TOKEN_HEADER = "X-Player-Token";

    private final GameSessionManager sessions;

    // Constructor injection: Spring sees this constructor and passes in its GameSessionManager.
    public GameController(GameSessionManager sessions) {
        this.sessions = sessions;
    }

    /** GET /api/games -> all games, for a lobby page. */
    @GetMapping
    public List<GameSummaryResponse> listGames() {
        return sessions.listGames();
    }

    /** POST /api/games  body {"maxPlayers": 4} (optional) -> new game with a new random board. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GameStateResponse createGame(@RequestBody(required = false) CreateGameRequest request) {
        GameSession session = sessions.createGame(request == null ? null : request.maxPlayers());
        return session.toResponse();
    }

    /** GET /api/games/{gameId} -> board, players, positions, current turn, last roll, winner. */
    @GetMapping("/{gameId}")
    public GameStateResponse getGame(@PathVariable("gameId") String gameId) {
        return sessions.getGame(gameId).toResponse();
    }

    /** POST /api/games/{gameId}/players  body {"name": "Serenita", "color": "red"} -> join. */
    @PostMapping("/{gameId}/players")
    @ResponseStatus(HttpStatus.CREATED)
    public JoinResponse join(@PathVariable("gameId") String gameId, @RequestBody JoinRequest request) {
        GameSession session = sessions.getGame(gameId);
        String token = session.join(request.name(), request.color());
        GameStateResponse state = session.toResponse();

        // The new player is the last one in the list
        PlayerResponse me = state.players().get(state.players().size() - 1);
        return new JoinResponse(session.getId(), me.name(), me.color(), token, state);
    }

    /** DELETE /api/games/{gameId}/players/me  (header X-Player-Token) -> leave the game. */
    @DeleteMapping("/{gameId}/players/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@PathVariable("gameId") String gameId,
                      @RequestHeader(value = TOKEN_HEADER, required = false) String token) {
        GameSession session = sessions.getGame(gameId);
        session.leave(token);
        sessions.removeIfEmpty(session);
    }

    /** POST /api/games/{gameId}/start  (header X-Player-Token) -> start, or rematch after a finished game. */
    @PostMapping("/{gameId}/start")
    public GameStateResponse start(@PathVariable("gameId") String gameId,
                                   @RequestHeader(value = TOKEN_HEADER, required = false) String token) {
        GameSession session = sessions.getGame(gameId);
        session.start(token);
        return session.toResponse();
    }

    /**
     * POST /api/games/{gameId}/roll  (header X-Player-Token) -> roll the dice.
     * The browser sends NO dice value or position: the team's GameService decides everything.
     */
    @PostMapping("/{gameId}/roll")
    public RollResponse roll(@PathVariable("gameId") String gameId,
                             @RequestHeader(value = TOKEN_HEADER, required = false) String token) {
        GameSession session = sessions.getGame(gameId);
        GameService.TurnResult turn = session.roll(token);
        return new RollResponse(turn, session.toResponse());
    }

    // EXPANSION (suggestion): GET /api/games/{gameId}/board only for the board,
    // if the frontend wants to load it once and then ask only for player positions.
}