# CosNinja 飛鏢達人 / CosNinja Darts Master

[![Android CI](https://github.com/lsteng/cosninja-app/actions/workflows/android.yml/badge.svg)](https://github.com/lsteng/cosninja-app/actions/workflows/android.yml) ・ 作品入口 / Portfolio: [https://lsteng.github.io/](https://lsteng.github.io/)

[繁體中文](#繁體中文) | [English](#english)

---

## 繁體中文

以 Kotlin 與 Jetpack Compose 打造的單一 App 多模式忍者飛鏢遊戲，支援雙人連線對戰、單人 301 / 501 積分挑戰與繁體中文／English 即時語系切換。啟動時依裝置類型自動推薦對應模式（Android TV 預設為電視主機、手機預設為控制器），並可隨時切換或進入單機練習。

### 語言切換與持久化
- **預設跟隨系統語言**，並於模式選擇畫面提供 `跟隨系統` / `繁體中文` / `English` 手動切換列（支援觸控與電視遙控器方向鍵焦點），選擇會自動持久化保存。
- 完整提供 `res/values/strings.xml`（英文，`CosNinja Darts Master`）與 `res/values-zh-rTW/strings.xml`（繁體中文，`CosNinja 飛鏢達人`），並搭配自適應縮放文字（`AdaptiveText`）與等高按鈕（`AutoButton` / `TvAutoButton`）避免雙語文字切字或擠壓。

### 裝置與遊玩模式

#### 電視主機模式（TV Host）
- **Android TV 介面**：採用 Compose for TV（`androidx.tv:tv-material`）、支援 `LEANBACK_LAUNCHER`、TV Banner、遙控器方向鍵焦點操作，以及主機畫面常亮（`FLAG_KEEP_SCREEN_ON`）。
- **區域網路廣播與伺服器**：透過 Android NSD 廣播 `_cosninja._tcp` 服務，並啟動同時相容 WebSocket（RFC 6455）與 Raw TCP NDJSON 的伺服器；等待畫面同步顯示主機 IP 與連接埠供備援手動連線。
- **雙人對戰與單人 301 / 501**：
  - **雙人對戰**：最多 2 位玩家加入（**P1 黑鏢**、**P2 紅鏢**），每人 6 鏢，結算顯示勝方或「平局」。
  - **單人積分挑戰（301 / 501）**：大廳可選 `301` 或 `501`，可由手機連線加入 **P1 黑鏢** 射鏢，或直接點擊「電視單機開局」使用遙控器方向鍵瞄準準星並按確定鍵／點擊靶面單機射鏢。

#### 手機控制器模式（Phone Controller）
- **主機探索與連線**：透過 NSD 自動掃描 `_cosninja._tcp` 主機，並支援手動輸入 IP 與連接埠連線。
- **體感與手勢射鏢**：向上滑動（Fling）射出飛鏢；水平位移控制左右落點 `x`、加速度計 Y 軸（仰角）控制上下落點 `y`、滑動速度控制飛行動畫速度 `speed`。
- **即時同步與結算**：同步顯示目前模式、已射鏢數或回合／剩餘分數／爆鏢提示、結算與再玩／結束操作。

#### 手機單機練習模式（Solo Practice）
- 無需電視主機即可在手機遊玩單人 **301 / 501** 積分挑戰，同時支援向上滑動體感發射與直接點擊靶面射鏢。

### 遊戲規則
- **幾何分環計分**：`10`（紅心）／`8`／`5`／`2`／`1`／`0`（脫靶）。
- **雙人對戰（`versus_2p`）**：2 人對戰、每人 6 鏢、總分高者獲勝，同分顯示平局。
- **單人積分挑戰（`solo_301` / `solo_501`）**：起始 `301` 或 `501` 分、每回合 3 鏢、依命中分環扣分、恰好歸零獲勝；若扣分後 `< 0` 或 `== 1` 判定爆鏢（Bust），該回合分數作廢並回復本回合起分。

### 專案結構
- `com.cosninja.darts.i18n`：語言持久化管理（`AppLanguageManager`）與語系感知文字封裝（`UiText`）
- `com.cosninja.darts.model`：裝置模式、遊戲模式（`versus_2p`／`solo_301`／`solo_501`）與常數
- `com.cosninja.darts.game`：幾何分環計分、飛行時間、雙人勝負判定與單人 301/501 引擎（`SoloCountdownEngine`）
- `com.cosninja.darts.protocol`：8 種 JSON 協定訊息定義與無反射 Moshi 編解碼器
- `com.cosninja.darts.network`：NSD 廣播／探索、雙協定伺服器（WebSocket / TCP）與 WebSocket 客戶端
- `com.cosninja.darts.sensor`：加速度計 Y 軸即時瞄準追蹤
- `com.cosninja.darts.audio`：程式合成飛鏢與命中音效引擎
- `com.cosninja.darts.ui`：模式選擇、電視主機、手機控制器、單機練習、自適應文字／等高按鈕與忍者靶面元件

---

## English

A single Android app built with Kotlin and Jetpack Compose offering multi-mode motion ninja darts—supporting LAN 2-player battles, solo 301/501 countdown challenges, and instant Traditional Chinese / English language switching. On launch, the app automatically recommends the matching mode by device type (TV Host on Android TV, Phone Controller on handheld devices) while allowing manual switching and offline solo practice at any time.

### Language Switching & Persistence
- Defaults to **System language**, with an in-app **System / 繁體中文 / English** switcher on the Mode Selector screen (supporting both touch and Android TV D-pad focus) persisted locally across launches.
- Complete string localization across `res/values/strings.xml` (English, `CosNinja Darts Master`) and `res/values-zh-rTW/strings.xml` (Traditional Chinese, `CosNinja 飛鏢達人`), paired with auto-shrinking `AdaptiveText` and uniform-height `AutoButton` / `TvAutoButton` components to prevent clipping or cramped layouts on both phone and TV screens.

### Device & Play Modes

#### TV Host Mode
- **Android TV Native UX**: Built with Compose for TV (`androidx.tv:tv-material`), `LEANBACK_LAUNCHER`, TV banner, D-pad focus navigation, and `FLAG_KEEP_SCREEN_ON`.
- **LAN Broadcast & Dual-Protocol Server**: Advertises `_cosninja._tcp` via Android NSD and runs a unified server supporting both WebSocket (RFC 6455) and Raw TCP NDJSON, with host IP and port shown in the lobby for manual fallback.
- **2P Versus & Solo 301 / 501**:
  - **2P Versus**: Up to 2 players (**P1 Black Dart** and **P2 Red Dart**), 6 darts each, winner or Draw settlement.
  - **Solo 301 / 501 Countdown**: Choose `301` or `501` in the lobby; play via connected Phone Controller (P1) or tap **Play Solo on TV** to aim with D-pad/touch and throw directly on the TV.

#### Phone Controller Mode
- **Discovery & Connection**: Auto-discovers `_cosninja._tcp` hosts over LAN via NSD with manual IP/port fallback.
- **Motion & Gesture Throwing**: Swipe up (fling) to launch a dart; horizontal swipe displacement maps to normalized `x`, accelerometer Y-axis pitch maps to `y`, and fling velocity controls animation `speed`.
- **Live Sync & Settlement**: Displays real-time match mode, dart progress or solo remaining score / round / bust alerts, and settlement actions.

#### Solo Practice Mode (Offline Phone)
- Play **Solo 301 / 501** directly on a phone without a TV host, supporting both upward-fling throwing and direct target taps.

### Game Rules
- **Geometric Ring Scoring**: `10` (Bullseye) / `8` / `5` / `2` / `1` / `0` (Miss).
- **2P Versus (`versus_2p`)**: 2 players, 6 darts each, highest total score wins (ties display Draw).
- **Solo Countdown (`solo_301` / `solo_501`)**: Start at `301` or `501`, 3 darts per round, deduct ring points per dart, reach exact `0` to win; scoring `< 0` or `== 1` triggers a **Bust**, voiding the round and reverting to the round's starting score.

### Protocol Documentation
See [`docs/protocol.md`](docs/protocol.md) for the complete bilingual specification covering NSD discovery, transport framing, normalized coordinates, 301/501 bust rules, and JSON message schemas.
