# CosNinja 飛鏢達人通訊協定規格 / Protocol Specification

[繁體中文](#繁體中文) | [English](#english)

---

## 繁體中文

### 服務探索（NSD）
- **Service Type**：`_cosninja._tcp.`（顯示名稱 `_cosninja._tcp`）
- **預設連接埠**：`8989`（若連接埠被佔用則由系統自動分配並透過 NSD 與主機畫面公告）
- **連線備援**：手機控制器除 NSD 自動探索外，亦可手動輸入電視主機畫面顯示的區域網路 IPv4 位址與連接埠連線。

### 傳輸層
電視主機伺服器於同一連接埠自動偵測並同時支援兩種連線方式：
1. **WebSocket（RFC 6455）**：手機控制器使用 `ws://<host>:<port>/cosninja` 建立連線，每則訊息為單一 UTF-8 Text Frame。
2. **Raw TCP（NDJSON）**：直接以 UTF-8 編碼之單行 JSON 字串並以 `\n` 分隔。

### 遊戲模式（`gameMode`）與 301 / 501 參賽設定（`matchType` / `aiDifficulty`）

| `gameMode` | `matchType`（Additive） | 玩家席位 | 規則摘要 |
| --- | --- | --- | --- |
| `versus_2p` | —（預設略過） | `P1`（黑鏢）、`P2`（紅鏢） | 每人 6 鏢，累加總分高者勝，同分顯示 `DRAW` |
| `solo_301` / `solo_501` | `solo` | `P1`（黑鏢） | 單人挑戰：起始 301/501 分、每回合 3 鏢、恰好歸零獲勝 |
| `solo_301` / `solo_501` | `vs_ai` | `P1`（真人）、`P2`（電腦 AI） | 單人 vs 電腦：1P/AI 輪流 3 鏢，AI 難度 `easy`／`normal`／`hard` |
| `solo_301` / `solo_501` | `vs_human` | `P1`（真人）、`P2`（真人） | 雙人 301/501 對戰：1P/2P 輪流 3 鏢、各自計殘分、先歸零者勝 |

> 所有 301 / 501 參賽模式（單人／單人 vs 電腦／雙人對戰）均支援「手機控制器＋電視主機」連線遊玩。**Android TV 裝置採硬性主機限定模式**：僅作為大螢幕靶面主機，真人投鏢一律經由手機控制器送出、電腦 AI 由主機自動投鏢，不提供 TV 本機直接投鏢或控制器入口。手機、平板、Chromebook 與桌面／Google Play Games on PC 則不限制模式，可自由切換主機（含本機開局）、控制器與 301/501 本機賽場。

### 座標、計分、電腦 AI 高斯落點與爆鏢模型
- **正規化落點座標**：
  - `x`：`0.0`～`1.0`（`0.0` 最左、`0.5` 中心、`1.0` 最右），由手機水平滑動位移決定。
  - `y`：`0.0`～`1.0`（`0.0` 最上、`0.5` 中心、`1.0` 最下），由手機加速度計 Y 軸仰角決定。
  - `speed`：`0.0`～`1.0`（`0.0` 最慢、`1.0` 最快），對應電視端飛鏢飛行動畫時長 `720ms`～`220ms`。
- **幾何分環計分**（以中心 `(0.5, 0.5)` 之歐氏距離 `d = hypot(x - 0.5, y - 0.5)` 計算）：
  - `d <= 0.06`：`10` 分（紅心）
  - `d <= 0.14`：`8` 分
  - `d <= 0.24`：`5` 分
  - `d <= 0.34`：`2` 分
  - `d <= 0.44`：`1` 分
  - `d > 0.44`：`0` 分（脫靶）
- **電腦 AI 高斯落點模型（`DartAiOpponent`）**：
  - 依殘分挑選策略目標點：殘分 `>= 12` 瞄準紅心 `10`；可一鏢歸零（`10/8/5/2`）瞄準對應分環；低分（`11/9/7/6/4/3`）選擇不爆鏢且不留 1 分的安全落點。
  - 以目標點為中心施加二維常態分佈誤差（標準差 `easy = 0.145`、`normal = 0.075`、`hard = 0.032`），落點夾限於 `[0.04, 0.96]`，並完全透過 `TargetScoring.calculatePoints(x, y)` 幾何計算得分。
- **301 / 501 扣分、輪替與爆鏢（Bust）規則**：
  - 每回合最多 `dartsPerRound = 3` 鏢，回合開始時記錄 `roundStartScore`。
  - 每次命中計算 `candidate = remainingScore - points`：
    - `candidate == 0`：立即歸零獲勝（`lastCheckout = true`），進入 `game_over`（`winner = "P1"` 或 `"P2"`）。
    - `candidate < 0` 或 `candidate == 1`：判定爆鏢（`lastBust = true`），`bustCount += 1`，`remainingScore` 回復為 `roundStartScore`，本回合立即結束並推進回合；若為 `vs_ai` 或 `vs_human` 則立即換手（更新 `activeTurn`）。
    - 其他情況（`candidate >= 2`）：更新 `remainingScore = candidate`；射滿 3 鏢時推進回合，雙人／對戰電腦模式切換 `activeTurn`。

### 錯誤與拒絕代碼（多語系本地化）
主機在協定訊息中回傳語系無關的標準代碼（`player_joined.reason` 為 `"slot_taken"`、`"solo_p1_only"` 或 `"ai_p2_reserved"`），由手機控制器端依當前 App 語系（繁體中文／English）對應至在地化錯誤提示。

---

## English

### Service Discovery (NSD)
- **Service Type**: `_cosninja._tcp.` (displayed as `_cosninja._tcp`)
- **Default Port**: `8989` (falls back to an OS-assigned ephemeral port if occupied and advertises it via NSD and the TV lobby)
- **Manual Fallback**: Phone controllers can also connect directly by entering the LAN IPv4 address and port displayed on the TV Host screen.

### Transport Layer
The TV Host server automatically inspects each incoming socket on the same port and supports:
1. **WebSocket (RFC 6455)**: Phone controllers connect to `ws://<host>:<port>/cosninja` with one UTF-8 JSON object per Text Frame.
2. **Raw TCP (NDJSON)**: Single-line UTF-8 JSON objects terminated by `\n`.

### Game Modes (`gameMode`) & 301 / 501 Match Options (`matchType` / `aiDifficulty`)

| `gameMode` | `matchType` (Additive) | Slots | Rules Summary |
| --- | --- | --- | --- |
| `versus_2p` | — (omitted/ignored) | `P1` (Black Dart), `P2` (Red Dart) | 6 darts per player, highest total wins (`DRAW` on tie) |
| `solo_301` / `solo_501` | `solo` | `P1` (Black Dart) | Solo challenge: start 301/501, 3 darts/round, exact 0 wins |
| `solo_301` / `solo_501` | `vs_ai` | `P1` (Human), `P2` (Computer AI) | 1P vs AI: alternating 3-dart turns, `aiDifficulty` in `easy` / `normal` / `hard` |
| `solo_301` / `solo_501` | `vs_human` | `P1` (Human), `P2` (Human) | 2P 301/501: alternating 3-dart turns, independent scores, first to exact 0 wins |

> **Device Role Policy**: Android TV devices (detected via `UI_MODE_TYPE_TELEVISION` / `FEATURE_LEANBACK`) operate strictly as **TV Host** displays—all human throws must arrive from connected Phone Controllers via `shot` messages while Computer AI throws execute automatically on the host. Phones, tablets, Chromebooks, desktops, and Google Play Games on PC have unrestricted access to TV Host (including local play), Phone Controller, and the offline 301/501 Arena.

### Coordinates, Ring Scoring, AI Gaussian Dispersion & Bust Rules
- **Normalized Coordinates**:
  - `x` in `[0.0, 1.0]` (`0.0` left, `0.5` center, `1.0` right) from horizontal swipe delta.
  - `y` in `[0.0, 1.0]` (`0.0` top, `0.5` center, `1.0` bottom) from accelerometer Y-axis pitch.
  - `speed` in `[0.0, 1.0]` mapped inversely to TV dart flight duration `720ms`–`220ms`.
- **Geometric Rings** (`d = hypot(x - 0.5, y - 0.5)`): `<= 0.06 -> 10`, `<= 0.14 -> 8`, `<= 0.24 -> 5`, `<= 0.34 -> 2`, `<= 0.44 -> 1`, `> 0.44 -> 0`.
- **Computer AI Dispersion (`DartAiOpponent`)**:
  - Chooses strategic geometric targets: Bullseye (`10`) for remaining `>= 12`, exact checkout ring (`10/8/5/2`) for 1-dart finishes, and anti-bust setup rings for low scores (`11/9/7/6/4/3`) so remaining never drops `< 0` or `== 1`.
  - Applies 2D Gaussian dispersion (`easy = 0.145`, `normal = 0.075`, `hard = 0.032`) clamped to `[0.04, 0.96]`; points are always computed geometrically via `TargetScoring.calculatePoints(x, y)`.
- **301 / 501 Countdown, Turn Rotation & Bust**:
  - Each turn allows `dartsPerRound = 3` darts and records `roundStartScore`.
  - On hit (`candidate = remainingScore - points`):
    - `candidate == 0`: Immediate checkout win (`lastCheckout = true`, `game_over` with `winner = "P1"` or `"P2"`).
    - `candidate < 0` or `candidate == 1`: Bust (`lastBust = true`, `bustCount += 1`), score reverts to `roundStartScore`, turn ends immediately and switches `activeTurn` in `vs_ai` / `vs_human`.
    - Otherwise (`candidate >= 2`): Score updates to `candidate`; after 3 darts, advances round and switches `activeTurn` in `vs_ai` / `vs_human`.

### Locale-Neutral Rejection Codes
Host rejection reasons (`player_joined.reason`: `"slot_taken"`, `"solo_p1_only"`, or `"ai_p2_reserved"`) use machine-readable codes so clients localize errors in the user's selected language (Traditional Chinese or English).

---

## JSON Message Schemas / JSON 訊息格式

All messages are keyed by `type`. All new 301/501 participant and AI fields are **additive and optional**, defaulting cleanly (`gameMode = "versus_2p"`, `matchType = "solo"`, `aiDifficulty = "normal"`, `activeTurn = "P1"`, P2 countdown fields = `0`/`1`) so legacy clients remain fully compatible.

### 1. `launched` (Host → Controller)
```json
{
  "type": "launched",
  "hostName": "CosNinja-TV",
  "maxPlayers": 1,
  "dartsPerPlayer": 6,
  "gameMode": "solo_301",
  "startingScore": 301,
  "dartsPerRound": 3,
  "matchType": "vs_ai",
  "aiDifficulty": "normal"
}
```

### 2. `player_joined` (Bidirectional)
```json
{
  "type": "player_joined",
  "slot": "P1",
  "playerName": "Pixel (P1)",
  "p1Joined": true,
  "p2Joined": false,
  "p1Name": "Pixel (P1)",
  "p2Name": "",
  "accepted": true
}
```
Rejected requests return `"accepted": false` with `"reason": "slot_taken"`, `"solo_p1_only"`, or `"ai_p2_reserved"`.

### 3. `started` (Host → Controller)
```json
{
  "type": "started",
  "dartsPerPlayer": 6,
  "p1Name": "Pixel (P1)",
  "p2Name": "AI (normal)",
  "gameMode": "solo_301",
  "startingScore": 301,
  "dartsPerRound": 3,
  "matchType": "vs_ai",
  "aiDifficulty": "normal"
}
```

### 4. `shot` (Controller → Host)
```json
{
  "type": "shot",
  "player": "P1",
  "x": 0.52,
  "y": 0.48,
  "speed": 0.85
}
```

### 5. `score_sync` (Host → Controller)
`phase` is one of `lobby`, `playing`, or `game_over`.
```json
{
  "type": "score_sync",
  "p1Score": 271,
  "p2Score": 285,
  "p1Shots": 3,
  "p2Shots": 2,
  "dartsPerPlayer": 6,
  "phase": "playing",
  "p1Joined": true,
  "p2Joined": false,
  "p1Name": "Pixel (P1)",
  "p2Name": "",
  "lastPlayer": "P2",
  "lastPoints": 8,
  "lastX": 0.60,
  "lastY": 0.50,
  "gameMode": "solo_301",
  "startingScore": 301,
  "remainingScore": 271,
  "roundStartScore": 271,
  "roundNumber": 2,
  "dartInRound": 0,
  "dartsPerRound": 3,
  "totalDartsThrown": 3,
  "bustCount": 0,
  "lastBust": false,
  "lastCheckout": false,
  "matchType": "vs_ai",
  "aiDifficulty": "normal",
  "activeTurn": "P2",
  "p2RemainingScore": 285,
  "p2RoundStartScore": 301,
  "p2RoundNumber": 1,
  "p2DartInRound": 2,
  "p2TotalDartsThrown": 2,
  "p2BustCount": 0
}
```

### 6. `game_over` (Host → Controller)
`winner` is `P1`, `P2`, or `DRAW`.
```json
{
  "type": "game_over",
  "winner": "P2",
  "p1Score": 44,
  "p2Score": 0,
  "p1Shots": 30,
  "p2Shots": 31,
  "gameMode": "solo_301",
  "startingScore": 301,
  "totalRounds": 11,
  "totalDartsThrown": 31,
  "bustCount": 1,
  "matchType": "vs_ai",
  "aiDifficulty": "normal"
}
```

### 7. `restart` (Bidirectional)
```json
{
  "type": "restart",
  "requestedBy": "HOST",
  "gameMode": "solo_501",
  "matchType": "vs_ai",
  "aiDifficulty": "hard"
}
```

### 8. `exit` (Bidirectional)
```json
{
  "type": "exit",
  "requestedBy": "HOST",
  "reason": "host_exited"
}
```
