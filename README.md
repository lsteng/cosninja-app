# CosNinja 飛鏢達人

[![Android CI](https://github.com/lsteng/cosninja-app/actions/workflows/android.yml/badge.svg)](https://github.com/lsteng/cosninja-app/actions/workflows/android.yml) ・ 作品入口：[https://lsteng.github.io/](https://lsteng.github.io/)

以 Kotlin 與 Jetpack Compose 打造的單一 App 雙模式忍者飛鏢派對遊戲。啟動時依裝置類型自動推薦對應模式（Android TV 預設為電視主機、手機預設為控制器），並可隨時手動切換。

## 雙模式功能

### 電視主機模式（TV Host）
- **Android TV 介面**：採用 Compose for TV（`androidx.tv:tv-material`）、支援 `LEANBACK_LAUNCHER`、TV Banner、遙控器方向鍵焦點操作，以及主機畫面常亮（`FLAG_KEEP_SCREEN_ON`）。
- **區域網路廣播與伺服器**：透過 Android NSD 廣播 `_cosninja._tcp` 服務，並啟動同時相容 WebSocket（RFC 6455）與 Raw TCP NDJSON 的伺服器；等待畫面同步顯示主機 IP 與連接埠供備援手動連線。
- **對戰與計分**：
  - 最多支援 2 位玩家加入：**P1 黑鏢**、**P2 紅鏢**。
  - 每人 6 鏢，由主機依幾何分環即時計算分數（中心 `10` → `8` → `5` → `2` → `1`，靶外 `0` 分脫靶）。
  - 依控制器傳入的正規化座標 `(x, y)` 與投擲速度 `speed` 播放飛鏢弧線飛行動畫與合成音效。
  - 雙方皆完成 6 鏢後進入結算畫面，顯示勝方或「平局」，支援「再玩一局」與「結束對戰」。

### 手機控制器模式（Phone Controller）
- **主機探索與連線**：透過 NSD 自動掃描區域網路內 `_cosninja._tcp` 主機，並提供手動輸入 IP 與連接埠的備援連線方式。
- **席位加入**：連線後選擇加入 **P1 黑鏢** 或 **P2 紅鏢**，即時同步席位狀態。
- **體感與手勢射鏢**：
  - **向上滑動（Fling）** 射出飛鏢。
  - **水平滑動位移** 決定左右落點 `x`（正規化 `0.0`～`1.0`）。
  - **加速度計 Y 軸（手機仰角）** 決定上下落點 `y`（正規化 `0.0`～`1.0`）；若裝置無加速度計則自動以觸控垂直滑動輔助。
  - **向上滑動速度** 決定飛鏢動畫速度 `speed`（正規化 `0.0`～`1.0`）。
- **即時同步與結算**：同步顯示已射鏢數、雙方分數、命中結果、勝敗／平局結算，以及「再玩一局」與「結束」操作。

## 對戰規則

- **人數**：2 人對戰（P1 黑鏢 vs P2 紅鏢）。
- **鏢數**：每人 6 鏢。
- **分環計分**：`10` / `8` / `5` / `2` / `1` / `0`（脫靶）。
- **勝負判定**：總分高者獲勝，同分顯示平局。

## 專案結構

- `com.cosninja.darts.model`：遊戲狀態模型與對戰常數
- `com.cosninja.darts.game`：幾何分環計分、飛行時間計算與勝負判定
- `com.cosninja.darts.protocol`：8 種 JSON 協定訊息定義與編解碼器
- `com.cosninja.darts.network`：NSD 廣播／探索、雙協定伺服器（WebSocket / TCP）與 WebSocket 客戶端
- `com.cosninja.darts.sensor`：加速度計 Y 軸即時瞄準追蹤
- `com.cosninja.darts.audio`：程式合成飛鏢與命中音效引擎
- `com.cosninja.darts.ui`：模式選擇、電視主機畫面、手機控制器畫面與程式繪製忍者靶面／手裏劍元件

## 協定文件

完整的服務探索方式、傳輸格式、正規化座標定義與 JSON 訊息規格請參閱 [`docs/protocol.md`](docs/protocol.md)。
