"use strict";

const $ = id => document.getElementById(id);

const COLORS = {
    blue: "#5598c2",
    red: "#cb4f5d",
    green: "#6b9e73",
    yellow: "#cba431"
};

const STORAGE_KEY = "team7.web.player";

let selectedColor = "blue";
let identity = null;
let gameState = null;
let busy = false;
let pollTimer = null;
let diceTimer = null;
let notificationTimer = null;

const canvas = $("board");
const ctx = canvas.getContext("2d");

// --------------------------------------------------
// Small UI helpers
// --------------------------------------------------

function colorOf(name) {
    return COLORS[name] || COLORS.blue;
}

function pawnSVG(color) {
    const fill = colorOf(color);

    return `
    <svg viewBox="0 0 64 76" aria-hidden="true">
      <ellipse cx="32" cy="70" rx="23" ry="4"
               fill="#304136" opacity=".13"/>
      <path d="M23 28
               C18 30 8 41 7 47
               C6 52 11 55 15 51
               L23 44
               L17 64
               C15 71 23 74 27 67
               L32 56
               L37 67
               C41 74 49 71 47 64
               L41 44
               L49 51
               C53 55 58 52 57 47
               C56 41 46 30 41 28 Z"
            fill="${fill}" stroke="#304136"
            stroke-opacity=".5" stroke-width="2"/>
      <circle cx="32" cy="18" r="13"
              fill="${fill}" stroke="#304136"
              stroke-opacity=".5" stroke-width="2"/>
      <path d="M25 16 Q26 9 33 9"
            fill="none" stroke="white"
            stroke-opacity=".4" stroke-width="3"
            stroke-linecap="round"/>
    </svg>`;
}

function makeDie(element, value) {
    const patterns = {
        0: [],
        1: [4],
        2: [0, 8],
        3: [0, 4, 8],
        4: [0, 2, 6, 8],
        5: [0, 2, 4, 6, 8],
        6: [0, 2, 3, 5, 6, 8]
    };

    element.replaceChildren();

    for (let i = 0; i < 9; i++) {
        const pip = document.createElement("span");
        pip.className = "pip";

        if ((patterns[value] || []).includes(i)) {
            pip.classList.add("visible");
        }

        element.append(pip);
    }

    element.setAttribute(
        "aria-label",
        value ? `Rolled ${value}` : "Waiting for a roll"
    );
}

function notify(message) {
    clearTimeout(notificationTimer);

    $("notification").textContent = message;
    $("notification").hidden = false;

    notificationTimer = setTimeout(() => {
        $("notification").hidden = true;
    }, 5000);
}

function logMove(message) {
    const item = document.createElement("li");
    item.textContent = message;
    $("moveList").append(item);

    while ($("moveList").children.length > 80) {
        $("moveList").firstElementChild.remove();
    }

    $("moveList").scrollTop = $("moveList").scrollHeight;
}

function myPlayer() {
    return gameState?.players.find(
        player => player.name === identity?.name
    );
}

function hasFinished(player) {
    return Boolean(
        player &&
        (player.position >= 100 || player.rank != null)
    );
}

function rememberIdentity() {
    try {
        if (identity) {
            sessionStorage.setItem(
                STORAGE_KEY,
                JSON.stringify(identity)
            );
        } else {
            sessionStorage.removeItem(STORAGE_KEY);
        }
    } catch {
        // Playing still works if browser storage is unavailable.
    }
}

// --------------------------------------------------
// Requests to the existing Spring Boot controller
// --------------------------------------------------

async function request(path, method = "GET", body, authenticated = false) {
    const headers = {
        Accept: "application/json"
    };

    if (body !== undefined) {
        headers["Content-Type"] = "application/json";
    }

    if (authenticated && identity) {
        headers["X-Player-Token"] = identity.token;
    }

    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 10000);

    try {
        const response = await fetch(path, {
            method,
            headers,
            body: body === undefined ? undefined : JSON.stringify(body),
            signal: controller.signal
        });

        const text = await response.text();
        let data = null;

        if (text) {
            try {
                data = JSON.parse(text);
            } catch {
                data = text;
            }
        }

        if (!response.ok) {
            const message =
                typeof data === "string"
                    ? data
                    : data?.message || data?.detail || data?.error;

            throw new Error(message || `Request failed (${response.status}).`);
        }

        return data;
    } catch (error) {
        if (error.name === "AbortError") {
            throw new Error("The server took too long to respond. Try again.");
        }

        throw error;
    } finally {
        clearTimeout(timeout);
    }
}

function gameURL(suffix = "") {
    return `/api/games/${encodeURIComponent(identity.gameId)}${suffix}`;
}

// --------------------------------------------------
// Setup and room list
// --------------------------------------------------

function buildAvatarChoices() {
    for (const color of Object.keys(COLORS)) {
        const button = document.createElement("button");
        button.type = "button";
        button.className = "avatar";
        button.dataset.color = color;
        button.setAttribute("aria-label", `Choose ${color} pawn`);
        button.innerHTML = pawnSVG(color);

        const label = document.createElement("span");
        label.textContent = color;
        button.append(label);

        button.addEventListener("click", () => {
            selectedColor = color;
            updateAvatarSelection();
        });

        $("avatarChoices").append(button);
    }

    updateAvatarSelection();
}

function updateAvatarSelection() {
    for (const button of $("avatarChoices").children) {
        button.setAttribute(
            "aria-pressed",
            String(button.dataset.color === selectedColor)
        );
    }
}

function updateMode() {
    const joining = $("mode").value === "join";

    $("roomField").hidden = !joining;
    $("roomCode").required = joining;

    $("joinButton").textContent =
        joining ? "Join the table →" : "Create the table →";
}

async function loadRooms() {
    $("refreshRooms").disabled = true;
    $("roomList").textContent = "Loading…";

    try {
        const rooms = await request("/api/games");
        const openRooms = rooms.filter(room =>
            room.state === "WAITING" &&
            room.playerCount < room.maxPlayers
        );

        $("roomList").replaceChildren();

        if (!openRooms.length) {
            $("roomList").textContent =
                "No open tables yet. Create one for your friends.";
        }

        for (const room of openRooms) {
            const button = document.createElement("button");
            button.type = "button";
            button.className = "room-entry";

            const title = document.createElement("strong");
            title.textContent = `Room ${room.gameId}`;

            const detail = document.createElement("small");
            detail.textContent =
                `${room.playerCount}/${room.maxPlayers} players · ` +
                `Available: ${room.availableColors.join(", ")}`;

            button.append(title, detail);

            button.addEventListener("click", () => {
                $("mode").value = "join";
                $("roomCode").value = room.gameId;
                updateMode();

                if (!room.availableColors.includes(selectedColor)) {
                    selectedColor = room.availableColors[0] || "blue";
                    updateAvatarSelection();
                }

                $("playerName").focus();
            });

            $("roomList").append(button);
        }
    } catch (error) {
        $("roomList").textContent =
            `Cannot load rooms. ${error.message}`;
    } finally {
        $("refreshRooms").disabled = false;
    }
}

$("joinForm").addEventListener("submit", async event => {
    event.preventDefault();

    if (busy) return;

    const name = $("playerName").value.trim();

    if (!name || name.length > 24 || /[|,:\r\n]/.test(name)) {
        $("setupMessage").textContent =
            "Use 1–24 characters without | , or :.";
        return;
    }

    busy = true;
    $("joinButton").disabled = true;
    $("setupMessage").textContent = "Connecting…";

    try {
        let gameId = $("roomCode").value.trim();

        if ($("mode").value === "create") {
            const created = await request(
                "/api/games",
                "POST",
                { maxPlayers: 4 }
            );

            gameId = created.gameId;

            // Keep the new room available if the join request needs retrying.
            $("mode").value = "join";
            $("roomCode").value = gameId;
            updateMode();
        }

        const joined = await request(
            `/api/games/${encodeURIComponent(gameId)}/players`,
            "POST",
            {
                name,
                color: selectedColor
            }
        );

        identity = {
            gameId: joined.gameId,
            name: joined.playerName,
            color: joined.color,
            token: joined.token
        };

        rememberIdentity();
        gameState = null;
        $("moveList").replaceChildren();
        $("setupMessage").textContent = "";

        applyState(joined.game);
        beginPolling();
    } catch (error) {
        $("setupMessage").textContent = error.message;
    } finally {
        busy = false;
        $("joinButton").disabled = false;
    }
});

// --------------------------------------------------
// State updates and polling
// --------------------------------------------------

function turnMessage(turn) {
    let message =
        `${turn.playerName} rolled ${turn.diceValue} · ` +
        `${turn.oldPosition} → ${turn.finalPosition}`;

    const events = {
        LADDER: "Climbed a ladder!",
        SNAKE: "Slid down a snake.",
        OVERSHOOT: "Exact roll needed."
    };

    if (events[turn.eventType]) {
        message += ` · ${events[turn.eventType]}`;
    }

    if (
        turn.diceValue === 6 &&
        turn.nextPlayerName === turn.playerName &&
        turn.gameState === "PLAYING"
    ) {
        message += " · Roll again!";
    }

    return message;
}

function applyState(next) {
    if (!identity || next.gameId !== identity.gameId) return;

    const previous = gameState;

    if (previous && next.version <= previous.version) {
        return;
    }

    const newMatch =
        previous &&
        next.state === "PLAYING" &&
        previous.state !== "PLAYING" &&
        next.lastTurn === null;

    if (newMatch) {
        closeDice();
        $("moveList").replaceChildren();
        logMove(`Game started · ${next.currentPlayerName} goes first.`);
    }

    const lastTurnChanged =
        next.lastTurn &&
        (
            !previous ||
            JSON.stringify(next.lastTurn) !==
            JSON.stringify(previous.lastTurn) ||
            (
                next.version > previous.version &&
                next.state === "PLAYING" &&
                JSON.stringify(next.players) ===
                JSON.stringify(previous.players)
            )
        );

    gameState = next;

    if (lastTurnChanged) {
        logMove(turnMessage(next.lastTurn));
    }

    if (previous) {
        for (const player of next.players) {
            const before = previous.players.find(
                oldPlayer => oldPlayer.name === player.name
            );

            if (
                before &&
                before.rank == null &&
                player.rank != null &&
                player.position === 100
            ) {
                notify(
                    `🎉 Congratulations, ${player.name}! Finished #${player.rank}.`
                );
            }
        }

        if (
            next.state === "FINISHED" &&
            previous.state !== "FINISHED"
        ) {
            closeDice();
            notify(`🏆 Congratulations, ${next.winnerName}!`);
        }
    }

    $("setup").hidden = true;
    $("game").hidden = false;

    render();
}

function beginPolling() {
    clearTimeout(pollTimer);
    pollTimer = setTimeout(poll, 900);
}

async function poll() {
    const currentIdentity = identity;

    if (!currentIdentity) return;

    try {
        if (!busy) {
            const next = await request(gameURL());

            if (identity === currentIdentity) {
                applyState(next);
                $("connectionStatus").textContent = "Connected · updates automatically.";
            }
        }
    } catch (error) {
        $("connectionStatus").textContent =
            `Connection issue: ${error.message} Retrying…`;
    } finally {
        if (identity === currentIdentity) {
            beginPolling();
        }
    }
}

// --------------------------------------------------
// Lobby, players, controls and results
// --------------------------------------------------

function render() {
    const state = gameState;
    const me = myPlayer();
    const waiting = state.state === "WAITING";
    const finished = state.state === "FINISHED";

    $("roomLabel").textContent =
        `ROOM ${state.gameId} · Playing as ${identity.name}`;

    $("lobby").hidden = !waiting;
    $("boardSection").hidden = waiting;

    renderPlayers();

    if (waiting) {
        renderLobby();
        return;
    }

    drawBoard();

    if (state.lastTurn) {
        makeDie($("smallDie"), state.lastTurn.diceValue);
        $("lastMove").textContent = turnMessage(state.lastTurn);
    } else {
        makeDie($("smallDie"), 0);
        $("lastMove").textContent = "Land exactly on 100.";
    }

    const mine =
        state.state === "PLAYING" &&
        state.currentPlayerName === identity.name &&
        !hasFinished(me);

    $("rollButton").disabled = busy || !mine;

    if (finished) {
        $("turnLabel").textContent = `${state.winnerName} wins!`;
        $("turnLabel").style.color = colorOf(
            state.players.find(p => p.name === state.winnerName)?.color
        );
        $("rollButton").textContent = "Match complete";
    } else if (hasFinished(me)) {
        $("turnLabel").textContent = "You finished · enjoy the match!";
        $("turnLabel").style.color = colorOf(identity.color);
        $("rollButton").textContent = "Spectating";
    } else {
        $("turnLabel").textContent = mine
            ? "Your turn · roll the dice!"
            : `${state.currentPlayerName} to roll`;

        $("turnLabel").style.color = colorOf(
            state.players.find(p => p.current)?.color
        );

        $("rollButton").textContent = mine
            ? "Roll dice →"
            : "Waiting…";
    }

    $("finalResults").hidden = !finished;

    if (finished) {
        $("winnerTitle").textContent =
            `🏆 ${state.winnerName} wins!`;

        $("rankingList").replaceChildren();

        for (const name of state.ranking) {
            const item = document.createElement("li");
            item.textContent =
                name + (name === identity.name ? " (you)" : "");
            $("rankingList").append(item);
        }

        $("rematchButton").disabled =
            busy || state.players.length < 2;
    }
}

function renderPlayers() {
    $("playerList").replaceChildren();

    for (const player of gameState.players) {
        const row = document.createElement("div");
        row.className = "player";

        if (player.current) row.classList.add("current");

        const name = document.createElement("strong");
        name.className = "player-name";
        name.style.color = colorOf(player.color);
        name.textContent =
            `P${player.number}  ${player.name}` +
            (player.name === identity.name ? " (you)" : "");

        const progress = document.createElement("div");
        progress.className = "progress";

        const fill = document.createElement("span");
        fill.style.width = `${Math.max(1, Math.min(100, player.position))}%`;
        fill.style.background = colorOf(player.color);
        progress.append(fill);

        const detail = document.createElement("small");
        detail.textContent =
            `Square ${player.position} / 100` +
            (player.rank != null ? ` · #${player.rank}` : "") +
            (player.current ? " · Current turn" : "");

        row.append(name, progress, detail);
        $("playerList").append(row);
    }
}

function renderLobby() {
    $("lobbyPawns").replaceChildren();

    for (const player of gameState.players) {
        const person = document.createElement("div");
        person.className = "lobby-person";
        person.innerHTML = pawnSVG(player.color);

        const label = document.createElement("p");
        label.textContent =
            player.name +
            (player.name === identity.name ? " · YOU" : "");

        person.append(label);
        $("lobbyPawns").append(person);
    }

    const count = gameState.players.length;

    $("lobbyMessage").textContent =
        `${count} / ${gameState.maxPlayers} players · ` +
        (count < 2
            ? "Waiting for at least one more player."
            : "Start once everyone has joined.");

    $("startButton").disabled = busy || count < 2;
}

async function startMatch() {
    if (busy || !identity) return;

    busy = true;
    render();

    try {
        const state = await request(
            gameURL("/start"),
            "POST",
            undefined,
            true
        );

        applyState(state);
    } catch (error) {
        notify(error.message);
    } finally {
        busy = false;
        render();
    }
}

// --------------------------------------------------
// Large dice: only opened by this browser's Roll click
// --------------------------------------------------

function closeDice() {
    clearInterval(diceTimer);
    diceTimer = null;

    $("diceOverlay").hidden = true;
    $("largeDie").classList.remove("rolling");

    if (gameState) render();
}

async function rollDice() {
    const me = myPlayer();

    if (
        busy ||
        !identity ||
        gameState?.state !== "PLAYING" ||
        gameState.currentPlayerName !== identity.name ||
        hasFinished(me)
    ) {
        return;
    }

    busy = true;
    render();

    clearInterval(diceTimer);

    $("diceOverlay").hidden = false;
    $("diceTitle").textContent = "Your dice is rolling…";
    $("diceDetail").textContent = "A little luck goes a long way.";
    $("countdown").textContent = "";
    $("continueButton").disabled = true;
    makeDie($("largeDie"), 0);
    $("largeDie").classList.add("rolling");

    try {
        const result = await request(
            gameURL("/roll"),
            "POST",
            undefined,
            true
        );

        applyState(result.game);

        $("largeDie").classList.remove("rolling");

        // Finished players return directly to the board.
        if (
            hasFinished(myPlayer()) ||
            gameState.state === "FINISHED"
        ) {
            closeDice();
            return;
        }

        makeDie($("largeDie"), result.turn.diceValue);

        $("diceTitle").textContent =
            `You rolled ${result.turn.diceValue}.`;

        $("diceDetail").textContent = turnMessage(result.turn);
        $("continueButton").disabled = false;

        let seconds = 3;

        $("countdown").textContent =
            `Returning to the board in ${seconds}…`;

        diceTimer = setInterval(() => {
            seconds--;

            if (seconds <= 0) {
                closeDice();
            } else {
                $("countdown").textContent =
                    `Returning to the board in ${seconds}…`;
            }
        }, 1000);
    } catch (error) {
        closeDice();
        notify(error.message);
    } finally {
        busy = false;
        render();
    }
}

// --------------------------------------------------
// Board drawing
// Numbering: 1 bottom-left, 100 top-left.
// All positions come from the server.
// --------------------------------------------------

function squareCenter(square) {
    const row = Math.floor((square - 1) / 10);
    const offset = (square - 1) % 10;
    const column = row % 2 === 0 ? offset : 9 - offset;

    return {
        x: column * 100 + 50,
        y: (9 - row) * 100 + 50
    };
}

function line(x1, y1, x2, y2, color, width) {
    ctx.beginPath();
    ctx.moveTo(x1, y1);
    ctx.lineTo(x2, y2);
    ctx.strokeStyle = color;
    ctx.lineWidth = width;
    ctx.stroke();
}

function drawBoard() {
    ctx.clearRect(0, 0, 1000, 1000);

    const tiles = ["#f9f6ea", "#e5a096", "#b3cdd5", "#bfccaa"];

    for (let square = 1; square <= 100; square++) {
        const p = squareCenter(square);
        const x = p.x - 50;
        const y = p.y - 50;

        ctx.fillStyle = tiles[(square - 1) % tiles.length];
        ctx.fillRect(x, y, 100, 100);

        ctx.strokeStyle = "#ffffff70";
        ctx.lineWidth = 1;
        ctx.strokeRect(x, y, 100, 100);

        ctx.fillStyle = "#304136";
        ctx.font = "bold 16px Arial";
        ctx.textAlign = "left";
        ctx.fillText(String(square), x + 8, y + 19);

        const row = Math.floor((square - 1) / 10);

        ctx.fillStyle = "#30413655";
        ctx.font = "23px Arial";
        ctx.fillText(row % 2 === 0 ? "→" : "←", x + 72, y + 88);

        if (square === 1 || square === 100) {
            ctx.strokeStyle = "#5d7358";
            ctx.lineWidth = 2;
            ctx.strokeRect(x + 4, y + 4, 92, 92);

            ctx.fillStyle = "#304136";
            ctx.font = "bold 10px Arial";
            ctx.fillText(
                square === 1 ? "START" : "FINISH",
                x + 8,
                y + 90
            );
        }
    }

    for (const ladder of gameState.board.ladders) {
        drawLadder(ladder);
    }

    gameState.board.snakes.forEach((snake, index) => {
        drawSnake(snake, index);
    });

    const occupants = new Map();

    for (const player of gameState.players) {
        const square = player.position;

        if (!occupants.has(square)) occupants.set(square, []);
        occupants.get(square).push(player);
    }

    for (const [square, players] of occupants) {
        const center = squareCenter(square);

        players.forEach((player, index) => {
            let x = center.x;
            let y = center.y + 2;
            let scale = 0.78;

            if (players.length > 1) {
                const offsets = [
                    [-23, -19],
                    [23, -19],
                    [-23, 25],
                    [23, 25]
                ];

                x += offsets[index % 4][0];
                y += offsets[index % 4][1];
                scale = 0.53;
            }

            drawPawn(player, x, y, scale);
        });
    }
}

function drawLadder(ladder) {
    const bottom = squareCenter(ladder.bottom);
    const top = squareCenter(ladder.top);
    const length = Math.hypot(top.x - bottom.x, top.y - bottom.y);

    ctx.save();
    ctx.translate(bottom.x, bottom.y);
    ctx.rotate(Math.atan2(top.y - bottom.y, top.x - bottom.x));
    ctx.lineCap = "round";

    for (const side of [-12, 12]) {
        line(0, side, length, side, "#816b48", 8);
        line(0, side, length, side, "#d8b786", 4);
    }

    const steps = Math.max(2, Math.floor(length / 28));

    for (let i = 1; i < steps; i++) {
        const x = length * i / steps;

        line(x, -12, x, 12, "#816b48", 7);
        line(x, -12, x, 12, "#d8b786", 3);
    }

    ctx.restore();
}

function drawSnake(snake, index) {
    const head = squareCenter(snake.head);
    const tail = squareCenter(snake.tail);
    const palette = ["#cf8083", "#72a95d", "#a181b1", "#d2b345", "#65b3c4"];

    const dx = tail.x - head.x;
    const dy = tail.y - head.y;
    const length = Math.max(1, Math.hypot(dx, dy));
    const bend = Math.min(140, length * 0.22);
    const direction = index % 2 === 0 ? 1 : -1;

    const nx = -dy / length * bend * direction;
    const ny = dx / length * bend * direction;

    const c1 = {
        x: head.x + dx * 0.33 + nx,
        y: head.y + dy * 0.33 + ny
    };

    const c2 = {
        x: head.x + dx * 0.67 - nx,
        y: head.y + dy * 0.67 - ny
    };

    function path() {
        ctx.beginPath();
        ctx.moveTo(head.x, head.y);
        ctx.bezierCurveTo(
            c1.x, c1.y,
            c2.x, c2.y,
            tail.x, tail.y
        );
    }

    ctx.save();
    ctx.lineCap = "round";

    path();
    ctx.strokeStyle = "#52604d";
    ctx.lineWidth = 24;
    ctx.stroke();

    path();
    ctx.strokeStyle = palette[index % palette.length];
    ctx.lineWidth = 21;
    ctx.stroke();

    ctx.setLineDash([5, 19]);
    ctx.lineCap = "butt";

    path();
    ctx.strokeStyle = "#ffffff80";
    ctx.lineWidth = 17;
    ctx.stroke();

    ctx.setLineDash([]);

    // The head points away from the body.
    const angle = Math.atan2(head.y - c1.y, head.x - c1.x);

    ctx.translate(head.x, head.y);
    ctx.rotate(angle);

    ctx.fillStyle = palette[index % palette.length];
    ctx.beginPath();
    ctx.ellipse(0, 0, 19, 15, 0, 0, Math.PI * 2);
    ctx.fill();

    for (const y of [-7, 7]) {
        ctx.fillStyle = "#fffefa";
        ctx.beginPath();
        ctx.arc(6, y, 5.5, 0, Math.PI * 2);
        ctx.fill();

        ctx.fillStyle = "#304136";
        ctx.beginPath();
        ctx.arc(8, y, 2.5, 0, Math.PI * 2);
        ctx.fill();
    }

    ctx.strokeStyle = "#c95264";
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(18, 0);
    ctx.lineTo(29, 0);
    ctx.lineTo(34, -5);
    ctx.moveTo(29, 0);
    ctx.lineTo(34, 5);
    ctx.stroke();

    ctx.restore();
}

function drawPawn(player, x, y, scale) {
    const mine = player.name === identity.name;

    ctx.save();
    ctx.translate(x, y);
    ctx.scale(scale, scale);

    if (mine || player.current) {
        ctx.strokeStyle = mine ? "#ad3044" : "#52664e";
        ctx.lineWidth = mine ? 6 : 3;
        ctx.beginPath();
        ctx.arc(0, -5, 31, 0, Math.PI * 2);
        ctx.stroke();
    }

    ctx.fillStyle = "#30413625";
    ctx.beginPath();
    ctx.ellipse(0, 28, 25, 5, 0, 0, Math.PI * 2);
    ctx.fill();

    ctx.fillStyle = colorOf(player.color);
    ctx.strokeStyle = "#30413690";
    ctx.lineWidth = 2;

    ctx.beginPath();
    ctx.moveTo(-10, -9);
    ctx.bezierCurveTo(-18, -4, -29, 9, -25, 14);
    ctx.quadraticCurveTo(-22, 18, -12, 7);
    ctx.lineTo(-20, 27);
    ctx.quadraticCurveTo(-15, 36, -8, 26);
    ctx.lineTo(0, 13);
    ctx.lineTo(8, 26);
    ctx.quadraticCurveTo(15, 36, 20, 27);
    ctx.lineTo(12, 7);
    ctx.quadraticCurveTo(22, 18, 25, 14);
    ctx.bezierCurveTo(29, 9, 18, -4, 10, -9);
    ctx.closePath();
    ctx.fill();
    ctx.stroke();

    ctx.beginPath();
    ctx.arc(0, -19, 12, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();

    ctx.strokeStyle = "#ffffff70";
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.arc(0, -19, 8, Math.PI, Math.PI * 1.5);
    ctx.stroke();

    ctx.textAlign = "center";
    ctx.font = "bold 13px Arial";

    if (mine) {
        ctx.fillStyle = "#fffefa";
        ctx.fillRect(-22, 32, 44, 17);
        ctx.fillStyle = "#ad3044";
        ctx.fillText("YOU", 0, 45);
    } else {
        ctx.fillStyle = "#304136";
        ctx.fillText(`P${player.number}`, 0, 45);
    }

    ctx.restore();
}

// --------------------------------------------------
// Invite, leave and page initialization
// --------------------------------------------------

$("copyInvite").addEventListener("click", async () => {
    const url = new URL(window.location.href);
    url.search = "";
    url.searchParams.set("room", identity.gameId);
    url.hash = "";

    try {
        await navigator.clipboard.writeText(url.toString());
        notify("Invite copied. Send it to your friends!");
    } catch {
        window.prompt("Copy this invite:", url.toString());
    }
});

$("leaveButton").addEventListener("click", async () => {
    if (busy || !identity) return;

    busy = true;

    try {
        await request(
            gameURL("/players/me"),
            "DELETE",
            undefined,
            true
        );

        clearTimeout(pollTimer);
        closeDice();

        identity = null;
        gameState = null;
        rememberIdentity();

        $("game").hidden = true;
        $("setup").hidden = false;
        $("setupMessage").textContent = "";
        $("moveList").replaceChildren();

        loadRooms();
    } catch (error) {
        notify(error.message);
    } finally {
        busy = false;
    }
});

$("mode").addEventListener("change", updateMode);
$("refreshRooms").addEventListener("click", loadRooms);
$("startButton").addEventListener("click", startMatch);
$("rematchButton").addEventListener("click", startMatch);
$("rollButton").addEventListener("click", rollDice);
$("continueButton").addEventListener("click", closeDice);

async function initialize() {
    buildAvatarChoices();
    makeDie($("smallDie"), 0);
    makeDie($("largeDie"), 0);

    const inviteRoom = new URLSearchParams(
        window.location.search
    ).get("room");

    if (inviteRoom) {
        $("mode").value = "join";
        $("roomCode").value = inviteRoom;
    }

    updateMode();

    try {
        const saved = sessionStorage.getItem(STORAGE_KEY);

        if (saved) {
            const parsed = JSON.parse(saved);

            if (
                parsed.gameId &&
                parsed.name &&
                parsed.token &&
                (!inviteRoom || inviteRoom === parsed.gameId)
            ) {
                identity = parsed;

                try {
                    const state = await request(gameURL());

                    if (state.players.some(p => p.name === identity.name)) {
                        applyState(state);
                        beginPolling();
                        return;
                    }
                } catch {
                    // Show the setup page if the old room no longer exists.
                }

                identity = null;
                rememberIdentity();
            }
        }
    } catch {
        identity = null;
    }

    loadRooms();
}

initialize();
