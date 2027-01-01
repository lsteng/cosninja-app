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

### 遊戲模式識別碼（`gameMode`）

| `gameMode` | 說明 | 玩家席位 | 規則摘要 |
| --- | --- | --- | --- |
| `versus_2p` | 雙人對戰 | `P1`（黑鏢）、`P2`（紅鏢） | 每人 6 鏢，累加總分高者勝，同分顯示 `DRAW` |
| `solo_301` | 單人 301 積分挑戰 | `P1`（黑鏢） | 起始 301 分、每回合 3 鏢、依分環扣分、恰好歸零獲勝 |
| `solo_501` | 單人 501 積分挑戰 | `P1`（黑鏢） | 起始 501 分、每回合 3 鏢、依分環扣分、恰好歸零獲勝 |

> 單人 301 / 501 除「手機控制器＋電視主機」連線遊玩外，亦支援電視主機單機模式（遙控器／觸控）與手機單機練習模式（不建立網路連線）。

### 座標、計分與 301 / 501 爆鏢模型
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
- **單人 301 / 501 扣分與爆鏢（Bust）規則**：
  - 每回合最多 `dartsPerRound = 3` 鏢，回合開始時記錄 `roundStartScore`。
  - 每次命中計算 `candidate = remainingScore - points`：
    - `candidate == 0`：立即歸零獲勝（`lastCheckout = true`），進入 `game_over`（`winner = "P1"`）。
    - `candidate < 0` 或 `candidate == 1`：判定爆鏢（`lastBust = true`），`bustCount += 1`，`remainingScore` 回復為 `roundStartScore`，本回合立即結束並進入下一回合（`roundNumber += 1`、`dartInRound = 0`）。
    - 其他情況（`candidate >= 2`）：更新 `remainingScore = candidate`；射滿 3 鏢時自動進入下一回合（`roundNumber += 1`、`dartInRound = 0`、`roundStartScore = candidate`）。

### 錯誤與拒絕代碼（多語系本地化）
主機在協定訊息中回傳語系無關的標準代碼（例如 `player_joined.reason` 為 `"slot_taken"` 或 `"solo_p1_only"`），由手機控制器端依當前 App 語系（繁體中文／English）對應至在地化錯誤提示。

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

### Game Modes (`gameMode`)

| `gameMode` | Description | Slots | Rules Summary |
| --- | --- | --- | --- |
| `versus_2p` | 2P Versus | `P1` (Black Dart), `P2` (Red Dart) | 6 darts per player, highest total wins (`DRAW` on tie) |
| `solo_301` | Solo 301 Countdown | `P1` (Black Dart) | Start at 301, 3 darts/round, ring deduction, exact 0 wins |
| `solo_501` | Solo 501 Countdown | `P1` (Black Dart) | Start at 501, 3 darts/round, ring deduction, exact 0 wins |

### Coordinates, Ring Scoring & Bust Rules
- **Normalized Coordinates**:
  - `x` in `[0.0, 1.0]` (`0.0` left, `0.5` center, `1.0` right) from horizontal swipe delta.
  - `y` in `[0.0, 1.0]` (`0.0` top, `0.5` center, `1.0` bottom) from accelerometer Y-axis pitch.
  - `speed` in `[0.0, 1.0]` mapped inversely to TV dart flight duration `720ms`–`220ms`.
- **Geometric Rings** (`d = hypot(x - 0.5, y - 0.5)`): `<= 0.06 -> 10`, `<= 0.14 -> 8`, `<= 0.24 -> 5`, `<= 0.34 -> 2`, `<= 0.44 -> 1`, `> 0.44 -> 0`.
- **301 / 501 Countdown & Bust**:
  - Each round allows `dartsPerRound = 3` darts and records `roundStartScore`.
  - On hit (`candidate = remainingScore - points`):
    - `candidate == 0`: Immediate checkout win (`lastCheckout = true`, `game_over` with `winner = "P1"`).
    - `candidate < 0` or `candidate == 1`: Bust (`lastBust = true`, `bustCount += 1`), score reverts to `roundStartScore`, round ends immediately (`roundNumber += 1`, `dartInRound = 0`).
    - Otherwise (`candidate >= 2`): Score updates to `candidate`; after 3 darts, advances to next round (`roundStartScore = candidate`).

### Locale-Neutral Rejection Codes
Host rejection reasons (such as `player_joined.reason`: `"slot_taken"` or `"solo_p1_only"`) use machine-readable codes so clients localize errors in the user's selected language (Traditional Chinese or English).

---

## JSON Message Schemas / JSON 訊息格式

All messages are keyed by `type`. Optional solo fields default cleanly (`gameMode = "versus_2p"`, `startingScore = 0`, `dartsPerRound = 3`) for backward compatibility.

### 1. `launched` (Host → Controller)
```json
{
  "type": "launched",
  "hostName": "CosNinja-TV",
  "maxPlayers": 2,
  "dartsPerPlayer": 6,
  "gameMode": "solo_301",
  "startingScore": 301,
  "dartsPerRound": 3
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
Rejected requests return `"accepted": false` with `"reason": "slot_taken"` or `"solo_p1_only"`.

### 3. `started` (Host → Controller)
```json
{
  "type": "started",
  "dartsPerPlayer": 6,
  "p1Name": "Pixel (P1)",
  "p2Name": "",
  "gameMode": "solo_301",
  "startingScore": 301,
  "dartsPerRound": 3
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
  "p1Score": 281,
  "p2Score": 0,
  "p1Shots": 2,
  "p2Shots": 0,
  "dartsPerPlayer": 6,
  "phase": "playing",
  "p1Joined": true,
  "p2Joined": false,
  "p1Name": "Pixel (P1)",
  "p2Name": "",
  "lastPlayer": "P1",
  "lastPoints": 10,
  "lastX": 0.52,
  "lastY": 0.48,
  "gameMode": "solo_301",
  "startingScore": 301,
  "remainingScore": 281,
  "roundStartScore": 301,
  "roundNumber": 1,
  "dartInRound": 2,
  "dartsPerRound": 3,
  "totalDartsThrown": 2,
  "bustCount": 0,
  "lastBust": false,
  "lastCheckout": false
}
```

### 6. `game_over` (Host → Controller)
`winner` is `P1`, `P2`, or `DRAW`.
```json
{
  "type": "game_over",
  "winner": "P1",
  "p1Score": 0,
  "p2Score": 0,
  "p1Shots": 33,
  "p2Shots": 0,
  "gameMode": "solo_301",
  "startingScore": 301,
  "totalRounds": 11,
  "totalDartsThrown": 33,
  "bustCount": 1
}
```

### 7. `restart` (Bidirectional)
```json
{
  "type": "restart",
  "requestedBy": "HOST",
  "gameMode": "solo_501"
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
