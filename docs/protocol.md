# CosNinja 飛鏢達人通訊協定規格

## 服務探索（NSD）

- **Service Type**：`_cosninja._tcp.`（顯示名稱 `_cosninja._tcp`）
- **預設連接埠**：`8989`（若連接埠被佔用則由系統自動分配並透過 NSD 與主機畫面公告）
- **連線備援**：手機控制器除 NSD 自動探索外，亦可手動輸入電視主機畫面顯示的區域網路 IPv4 位址與連接埠連線。

## 傳輸層

電視主機伺服器於同一連接埠自動偵測並同時支援兩種連線方式：

1. **WebSocket（RFC 6455）**：手機控制器使用 `ws://<host>:<port>/cosninja` 建立連線，每則訊息為單一 UTF-8 Text Frame。
2. **Raw TCP（NDJSON）**：直接以 UTF-8 編碼之單行 JSON 字串並以 `\n` 分隔。

## 座標與計分模型

- **正規化落點座標**：
  - `x` 範圍 `0.0`～`1.0`（`0.0` 最左、`0.5` 中心、`1.0` 最右），由手機水平滑動位移決定。
  - `y` 範圍 `0.0`～`1.0`（`0.0` 最上、`0.5` 中心、`1.0` 最下），由手機加速度計 Y 軸仰角決定。
  - `speed` 範圍 `0.0`～`1.0`（`0.0` 最慢、`1.0` 最快），由向上滑動速度決定，對應電視端飛鏢飛行動畫時長 `720ms`～`220ms`。
- **幾何分環計分**（以中心 `(0.5, 0.5)` 之歐氏距離 `d = hypot(x - 0.5, y - 0.5)` 計算）：
  - `d <= 0.06`：`10` 分（紅心）
  - `d <= 0.14`：`8` 分
  - `d <= 0.24`：`5` 分
  - `d <= 0.34`：`2` 分
  - `d <= 0.44`：`1` 分
  - `d > 0.44`：`0` 分（脫靶）

## JSON 訊息格式

所有訊息皆以 `type` 欄位識別。

### 1. `launched`（主機 → 控制器）
控制器連線成功時，由主機宣告對戰房資訊。

```json
{
  "type": "launched",
  "hostName": "CosNinja-TV",
  "maxPlayers": 2,
  "dartsPerPlayer": 6
}
```

### 2. `player_joined`（雙向）
控制器送出加入 `P1` 或 `P2` 席位請求；主機驗證後廣播最新席位狀態。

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

若席位已被佔用，主機回傳 `accepted: false` 並附上 `reason`。

### 3. `started`（主機 → 控制器）
雙方就緒並由主機啟動對戰時廣播。

```json
{
  "type": "started",
  "dartsPerPlayer": 6,
  "p1Name": "Pixel (P1)",
  "p2Name": "Galaxy (P2)"
}
```

### 4. `shot`（控制器 → 主機）
玩家向上滑動射出飛鏢時傳送正規化參數。

```json
{
  "type": "shot",
  "player": "P1",
  "x": 0.52,
  "y": 0.48,
  "speed": 0.85
}
```

### 5. `score_sync`（主機 → 控制器）
主機於連線初始化、席位變動、每次射鏢計分或重開局後廣播權威狀態。

```json
{
  "type": "score_sync",
  "p1Score": 18,
  "p2Score": 10,
  "p1Shots": 2,
  "p2Shots": 1,
  "dartsPerPlayer": 6,
  "phase": "playing",
  "p1Joined": true,
  "p2Joined": true,
  "p1Name": "Pixel (P1)",
  "p2Name": "Galaxy (P2)",
  "lastPlayer": "P1",
  "lastPoints": 10,
  "lastX": 0.52,
  "lastY": 0.48
}
```

`phase` 值為 `lobby`、`playing` 或 `game_over`。

### 6. `game_over`（主機 → 控制器）
當雙方皆射滿 6 鏢時由主機結算並廣播勝負。

```json
{
  "type": "game_over",
  "winner": "P1",
  "p1Score": 44,
  "p2Score": 36,
  "p1Shots": 6,
  "p2Shots": 6
}
```

`winner` 值為 `P1`、`P2` 或 `DRAW`（平局）。

### 7. `restart`（雙向）
任一方請求再玩一局；主機重置分數與靶面後廣播 `restart`、`started` 與 `score_sync`。

```json
{
  "type": "restart",
  "requestedBy": "HOST"
}
```

### 8. `exit`（雙向）
玩家離場或主機關閉對戰時通知另一端結束連線。

```json
{
  "type": "exit",
  "requestedBy": "HOST",
  "reason": "host_exited"
}
```
