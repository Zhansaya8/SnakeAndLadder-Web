<div align="center">

# 🐍🎲 Snakes & Ladders is now on the Web 🪜✨

### *by Team 7 — **No Game No Life***
*Our Java Snakes & Ladders, now in the browser: a Spring Boot server running the game rules, with an HTML + JavaScript front end.*

<!-- ✏️ Replace with a screenshot of the WEB version (this link is the Swing screenshot) -->
<img width="720" alt="gameplay" src="https://github.com/user-attachments/assets/04d6329d-0732-4d33-921d-37a67bba46a9" />

---

## 🌸 Table of Contents

- [What is this?](#-what-is-this)
- [Features](#-features)
- [How to Play](#-how-to-play)
- [Getting Started](#-getting-started)
- [How It Works](#-how-it-works)
- [REST API](#-rest-api)
- [Testing](#-testing)
- [Bumps Along the Way](#-bumps-along-the-way)
- [Meet the Team](#-meet-the-team)

---

## 🎀 What is this?

This is the **web version** of our team project for **Java Programming Lab 2 (자바프로그래밍실습 2)**.
<!-- ✏️ Link the Swing version here, e.g. [Swing version](https://github.com/EyLnC/No-Game-No-Life---Group-Project) -->

The Swing version runs as a desktop app and connects players with sockets.
Here, anyone can join from a **web browser**:

- 🌐 **Create a room** and share a 5-letter code or an invite link
- 🙋 Friends **join from their own browser**. No install needed, just the address.
- 🧠 The **same game rules** as the Swing version: we reused our `GameService`, `Board` and model classes

---

## ✨ Features

| | Feature | |
|---|---|---|
| 🎲 | **Classic rules** | Roll the dice, climb ladders 🪜, slide down snakes 🐍 |
| 👯 | **2–4 players** | Each with their own pawn colour 🔴🟡🟢🔵 |
| 🔑 | **Room codes** | Short 5-letter codes like `K7Q2M` (no confusing `0/O` or `1/I`) |
| 🔗 | **Invite link** | One click copies a link that opens the join form with the code filled in |
| 📋 | **Open rooms list** | See the rooms on the server and how many seats are free |
| 🎰 | **Random board** | A new layout of 5 ladders and 5 snakes every game |
| 🔁 | **Rematch** | "Play again" without leaving the room |
| 🏅 | **Final ranking** | Everyone keeps playing until the last place is decided |
| 🔄 | **Refresh-safe** | Reload the page and you're still in your room |
| 🧹 | **Self-cleaning** | Empty rooms are removed, and rooms nobody used for 2 hours are cleaned up |

---

## 🎮 How to Play

1. 🚪 Open the game, type your name and pick a pawn.
2. 🏠 Choose **Create a room**, or **Join a room** with your friend's code.
3. 🔗 Press **Copy invite** and send the link to your friends.
4. 🛋️ When everyone's in, press **Start game**.
5. 🎲 On your turn, press **Roll dice**. Your pawn moves that many squares.
6. 🪜 Land at the bottom of a ladder? **Climb up!**
7. 🐍 Land on a snake's head? **Slide down…** 😭
8. 🏆 First to reach square **100** wins, and the others play on for 2nd, 3rd and 4th place!

## Rules
!!! Must get an exact dice roll to get to 100 !!!
If your roll would take you past 100, you stay where you are.

---

## 🚀 Getting Started

### 🧺 What you need

- ☕ **Java 21** (JDK)
- 🌐 A web browser
- 📦 Nothing else: the project includes the **Gradle wrapper** (`gradlew`), which downloads Gradle and the libraries the first time it runs

### 🏃 Run it

```bash
git clone https://github.com/<your-username>/SnakeAndLadder-Web.git   # ✏️ put the real repo URL here
cd SnakeAndLadder-Web/snake-and-ladder
```

**macOS / Linux**

```bash
chmod +x gradlew      # only needed once
./gradlew bootRun
```

**Windows**

```bat
gradlew.bat bootRun
```

Then open **http://localhost:8080** in your browser. 🎉

### 📦 Make a runnable jar

```bash
./gradlew bootJar                  # Windows: gradlew.bat bootJar
java -jar build/libs/snake-and-ladder-0.0.1-SNAPSHOT.jar
```

### 🌐 Playing with friends

1. 👑 One person runs the server on their computer.
2. 🙋 Friends on the **same Wi-Fi** open `http://<that computer's IP>:8080` in their browser.
3. 🔌 The server uses port **8080**. If friends can't connect, allow it in the host's firewall and avoid guest Wi-Fi.

---

## 🧩 How It Works

</div>

```mermaid
flowchart LR
    A["🌐 Browser 1<br/>HTML + JS"] <-->|HTTP / JSON| S
    B["🌐 Browser 2<br/>HTML + JS"] <-->|HTTP / JSON| S
    C["🌐 Browser 3<br/>HTML + JS"] <-->|HTTP / JSON| S
    S["🖥️ Spring Boot<br/>port 8080<br/>GameController"] --> M["🗂️ GameSessionManager<br/>all rooms"]
    M --> G["🎲 GameSession<br/>+ team's GameService"]
```

**The server is still the boss 👑.** The browser never sends a dice value or a position. It only asks "roll for me", and the team's `GameService` decides everything. Each browser asks the server for the latest state about **once a second** (polling), so everyone sees the same board.

**Who are you?** When you join, the server gives your browser a secret **player token**. Every action (start, roll, leave) sends it in the `X-Player-Token` header, so nobody can roll for someone else.

### 📁 Project structure

```text
snake-and-ladder/
├── build.gradle                 ⚙️ Spring Boot + Java 21
└── src/main/
    ├── java/game/
    │   ├── SnakeAndLadderApplication.java   🚪 starts the web server
    │   ├── model/       🧱 Board, Player, Snake, Ladder (from the Swing version)
    │   ├── service/     🎲 GameService, DiceService, BoardEventService (from the Swing version)
    │   └── web/         🌐 GameController, GameSessionManager, GameSession, error handling
    │       └── dto/     📨 the JSON shapes sent to the browser (records)
    └── resources/
        └── static/      🎨 index.html, app.js, style.css
```

### 🪄 Design ideas we used

| Idea | Where | Why it's cute 💡 |
|---|---|---|
| **MVC** | `GameService` (model) · `GameController` (controller) · `index.html` + `app.js` (view) | The controller holds **no game rules**, it just passes requests on |
| **Reuse** | `model/` + `service/` | The **same rules** as the Swing version, nothing rewritten |
| **Dependency Injection** | `GameController(GameSessionManager)` | Spring creates one `GameSessionManager` and hands it in |
| **DTOs (records)** | `web/dto/` | The browser gets clean JSON, never our internal objects |
| **One place for errors** | `ApiExceptionHandler` (`@RestControllerAdvice`) | Every error becomes `{"error": "..."}` with the right HTTP status |
| **Thread safety** | `synchronized` in `GameSession`, `ConcurrentHashMap` in `GameSessionManager` | Two fast "Roll" clicks are handled one after the other |

---

## 📡 REST API

All game URLs start with `/api/games`. Actions that need to know who you are send the `X-Player-Token` header.

| Method | URL | What it does |
|---|---|---|
| `GET` | `/api/games` | List all rooms |
| `POST` | `/api/games` | Create a room with a new random board |
| `GET` | `/api/games/{code}` | Board, players, positions, whose turn, last roll, ranking |
| `POST` | `/api/games/{code}/players` | Join with `{"name": "...", "color": "red"}` → returns your token |
| `POST` | `/api/games/{code}/start` | Start, or rematch after a finished game 🔑 |
| `POST` | `/api/games/{code}/roll` | Roll the dice on your turn 🔑 |
| `DELETE` | `/api/games/{code}/players/me` | Leave the room 🔑 |

🔑 = needs `X-Player-Token`

Errors come back as JSON:

| Status | When |
|---|---|
| `400` Bad Request | Empty or too-long name, colour taken, invalid JSON |
| `403` Forbidden | Missing or wrong player token |
| `404` Not Found | That room code doesn't exist |
| `409` Conflict | Not your turn, game already started, room full |

---

## 🧪 Testing

```bash
./gradlew test        # Windows: gradlew.bat test
```

What we test:
- 🪜 ladders move you up, 🐍 snakes move you down
- 💯 rolling past 100 keeps you in place, exactly 100 wins
- 🚫 nobody can join after the game started
- 🎨 a chosen colour is no longer available (and is free again after leaving)
- 👤 the same name rules as the Swing version
- 🙅 only the current player can roll
- 🔑 an unknown token is refused

---

## 🩹 Bumps Along the Way

<!-- ✏️ Fill this in with real problems you hit while building the web version -->

| 😵 Problem | 🔍 Cause | ✅ Fix |
|---|---|---|
| | | |

---

## 💖 Meet the Team

<div align="center">

<table>
  <tr>
    <td align="center">
      <img width="100" alt="Eya" src="https://github.com/user-attachments/assets/d68bf139-b442-4609-a17d-030de93e1a34" /><br/>
      <b>Eya</b><br/>
      DB 담당 (Database 및 Networking)<br/>
      <a href="https://github.com/EyLnC">@EyLnC</a>
    </td>
    <td align="center">
      <img width="100" alt="Anastasiya" src="https://github.com/user-attachments/assets/11dfd2e4-70ee-4976-9e6f-fda1be14fde3" /><br/>
      <b>Anastasiya</b><br/>
      테스트/문서화 담당 (QA, 발표자료, API 문서)<br/>
      <a href="https://github.com/inoyashii">@inoyashii</a>
    </td>
    <td align="center">
      <img width="100" alt="Zhansaya" src="https://github.com/user-attachments/assets/c84b1295-8b7d-435d-a1e2-1b176d2a8381" /><br/>
      <b>Zhansaya</b><br/>
      메인로직 담당<br/>
      <a href="https://github.com/Zhansaya8">@Zhansaya8</a>
    </td>
    <td align="center">
      <img width="100" alt="Sarah" src="https://github.com/user-attachments/assets/d6510c95-4fed-466f-8f65-7e4298b0da48" /><br/>
      <b>Sarah</b><br/>
       View 담당 (프론트엔드 및 GUI)<br/>
      <a href="https://github.com/fatinsaraaa">@fatinsaraaa</a>
    </td>
  </tr>
</table>

</div>

<!-- ✏️ If roles were different for the web version, update them above -->

### 🤖 About AI use

We used AI tools as a helper for debugging, design discussions and translation (Korean to English).
Every design decision was made by the team, and each of us can explain our own part of the code.

---

<div align="center">

Made with ☕, 🎲 and a lot of 🐍 by **Team 7 — No Game No Life**

*Java Programming Lab 2 · 2026*

⭐ *If you made it to square 100, leave us a star!* ⭐

</div>
