# CosNinja 飛鏢達人 / CosNinja Darts Master

[![Android CI](https://github.com/lsteng/cosninja-app/actions/workflows/android.yml/badge.svg)](https://github.com/lsteng/cosninja-app/actions/workflows/android.yml) ・ 作品入口 / Portfolio: [https://lsteng.github.io/](https://lsteng.github.io/)

[繁體中文](#繁體中文) | [English](#english)

---

## 繁體中文

以 Kotlin 與 Jetpack Compose 打造的單一 App 多模式忍者飛鏢遊戲，支援雙人連線對戰、**301 / 501 賽制（單人挑戰／單人 vs 電腦 AI／雙人對戰）**、繁體中文／English 即時語系切換，以及依裝置類型強制執行之 **Android TV 專屬主機模式**與跨平台大螢幕支援。

### 裝置類型偵測與能力矩陣
系統透過 `DeviceTypeClassifier` 以 `UiModeManager`（`UI_MODE_TYPE_TELEVISION`）與／或 `PackageManager.FEATURE_LEANBACK` 判定 Android TV（不以缺少觸控螢幕作為 TV 判斷條件，避免誤判 Chromebook、桌面裝置或 Google Play Games on PC）。

| 裝置類型 | 電視主機（TV Host） | 手機控制器（Phone Controller） | 301 / 501 本機賽場 | 說明 |
| --- | --- | --- | --- | --- |
| **Android TV** | 支援（強制僅限主機） | 停用（不可聚焦） | 停用（不可聚焦） | 僅支援主機顯示靶面；大廳仍可設定 301/501 單人／單人 vs 電腦／雙人，**真人投鏢一律經由手機控制器**，電腦 AI 由主機自動投鏢。即使透過狀態還原或深連結嘗試開啟非主機模式，亦會強制導回電視主機並顯示提示。 |
| **手機 / 平板** | 支援（可當主機） | 支援（預設推薦） | 支援 | 無模式限制，可自由切換主機、控制器與本機單人／AI／雙人賽局。 |
| **桌面 / Chromebook / Google Play Games on PC** | 支援 | 支援 | 支援（預設推薦） | 視為非 TV、無模式限制；支援滑鼠點擊、拖曳射鏢，以及鍵盤 `Space` / `Enter` 快速投鏢與按鈕操作。 |

#### Manifest 跨裝置相容性宣言
`AndroidManifest.xml` 已將非必要硬體設為 `android:required="false"`，包含 `android.software.leanback`、`android.hardware.touchscreen`、`android.hardware.faketouch`、`android.hardware.wifi`（支援純有線網路 Android TV 與 PC）與 `android.hardware.sensor.accelerometer`，並宣告 `android:resizeableActivity="true"`、`LEANBACK_LAUNCHER` 與 `android:banner="@drawable/tv_banner"`，確保 Android TV、手機、平板、Chromebook 與 Google Play Games on PC 皆可相容安裝。

### 語言切換與持久化
- **預設跟隨系統語言**，並於模式選擇畫面提供 `跟隨系統` / `繁體中文` / `English` 手動切換列（支援觸控、滑鼠與電視遙控器方向鍵焦點），選擇會自動持久化保存。
- 完整提供 `res/values/strings.xml`（英文，`CosNinja Darts Master`）與 `res/values-zh-rTW/strings.xml`（繁體中文，`CosNinja 飛鏢達人`），並搭配自適應縮放文字（`AdaptiveText`）與等高按鈕（`AutoButton` / `TvAutoButton`，停用項目自動略過焦點）避免雙語文字在手機直／橫向、桌面視窗與電視上切字、重疊或焦點卡死。

### 裝置與遊玩模式

#### 電視主機模式（TV Host）
- **Android TV 介面**：採用 Compose for TV（`androidx.tv:tv-material`）、支援 `LEANBACK_LAUNCHER`、TV Banner、遙控器方向鍵焦點操作，以及主機畫面常亮（`FLAG_KEEP_SCREEN_ON`）。
- **區域網路廣播與伺服器**：透過 Android NSD 廣播 `_cosninja._tcp` 服務，並啟動同時相容 WebSocket（RFC 6455）與 Raw TCP NDJSON 的伺服器；等待畫面同步顯示主機 IP 與連接埠供備援手動連線。
- **經典雙人 6 鏢對戰與 301 / 501 賽制**：
  - **雙人 6 鏢對戰（`versus_2p`）**：最多 2 位真人玩家連線加入（**P1 黑鏢**、**P2 紅鏢**），每人 6 鏢，結算顯示勝方或「平局」。
  - **301 / 501 賽制**：大廳可選局分 `301` 或 `501`，並選擇參賽模式：**單人挑戰（1P）**、**單人 vs 電腦（1P 真人 vs P2 電腦 AI，可選簡單／普通／困難）** 或 **雙人對戰（1P/2P 真人）**。Android TV 上真人投鏢一律經由手機控制器送出（AI 由主機自動投鏢）；若於手機／平板／桌面開啟主機模式，另可點選「本機開局」直接操作。

#### 手機控制器模式（Phone Controller）
- **主機探索與連線**：透過 NSD 自動掃描 `_cosninja._tcp` 主機，並支援手動輸入 IP 與連接埠連線。
- **體感與手勢射鏢**：向上滑動（Fling）射出飛鏢；水平位移控制左右落點 `x`、加速度計 Y 軸（仰角）控制上下落點 `y`、滑動速度控制飛行動畫速度 `speed`。
- **即時回合與狀態同步**：同步顯示目前賽制、雙方殘分／已射鏢數、輪到你投鏢／電腦回合／對手回合鎖定提示，以及勝敗結算與再玩／結束操作。

#### 301 / 501 本機賽場（免連線單機模式）
- 適用於手機、平板、Chromebook 與桌面裝置：無需電視主機即可進行 **301 / 501** 賽局，支援開始前與隨時透過設定選擇 **單人挑戰／單人 vs 電腦 AI（簡單／普通／困難）／雙人本機輪流對戰**，同時支援向上滑動發射、滑鼠／觸控直接點擊靶面射鏢，以及鍵盤 `Space` / `Enter` 投鏢。

### 電腦 AI 對手設計
- **三段難度（簡單／普通／困難）**：以策略目標點為中心進行二維常態分佈（Gaussian）隨機落點散佈（簡單誤差最大、普通中等、困難最精準），並限制於合法靶面範圍內。
- **純幾何計分與一致演出**：AI 落點必經實際靶面座標交由 `TargetScoring` 幾何分環計分，絕不直接亂數給分；與真人共用相同飛行動畫、落點標記與音效。
- **策略選點與防爆鏢**：高分時瞄準紅心（10 分），殘分可一鏢歸零時（10／8／5／2）直接瞄準對應分環，低分時選擇不會爆鏢或留下 1 分的安全落點鋪陳結鏢。
- **回合鎖定與任務取消**：AI 回合依序自然停頓投出最多 3 鏢（結鏢或爆鏢提早結束），期間鎖定真人輸入並顯示「電腦回合」；重開、離開、切換模式／難度或遊戲結束時立即取消未完成的 AI 投鏢協程。

### 遊戲規則
- **幾何分環計分**：`10`（紅心）／`8`／`5`／`2`／`1`／`0`（脫靶）。
- **雙人 6 鏢對戰（`versus_2p`）**：2 人對戰、每人 6 鏢、總分高者獲勝，同分顯示平局。
- **301 / 501 倒數賽制（`solo_301` / `solo_501`）**：起始 `301` 或 `501` 分、每回合 3 鏢、依命中分環扣分、恰好歸零獲勝；扣分後 `< 0` 或 `== 1` 判定爆鏢（Bust），該回合分數作廢並回復本回合起分，雙人／對戰電腦模式隨即換手。

### 專案結構
- `com.cosninja.darts.analytics`：Firebase Analytics／Crashlytics 啟動時原始 Android ID（SSAID）`userId` 綁定（`FirebaseIdentityBinder`）
- `com.cosninja.darts.device`：裝置類型分類與模式權限政策（`DeviceTypeClassifier`）
- `com.cosninja.darts.i18n`：語言持久化管理（`AppLanguageManager`）與語系感知文字封裝（`UiText`）
- `com.cosninja.darts.model`：裝置模式、遊戲模式（`versus_2p`／`solo_301`／`solo_501`）、參賽模式（`CountdownMatchType`）與 AI 難度（`AiDifficulty`）
- `com.cosninja.darts.game`：幾何分環計分（`TargetScoring`）、301/501 倒數引擎（`SoloCountdownEngine`／`CountdownMatchEngine`）與高斯幾何電腦 AI（`DartAiOpponent`）
- `com.cosninja.darts.protocol`：8 種 JSON 協定訊息定義（向後相容 additive 擴充）與無反射 Moshi 編解碼器
- `com.cosninja.darts.network`：NSD 廣播／探索、雙協定伺服器（WebSocket / TCP）與 WebSocket 客戶端
- `com.cosninja.darts.sensor`：加速度計 Y 軸即時瞄準追蹤
- `com.cosninja.darts.audio`：程式合成飛鏢與命中音效引擎
- `com.cosninja.darts.ui`：模式選擇、電視主機、手機控制器、301/501 本機賽場、自適應文字／等高按鈕與忍者靶面元件

### Firebase 設定與建置（方案 B）
- 本儲存庫**不包含** `google-services.json`（已由 `.gitignore` 排除 `app/google-services.json` 與根目錄 `google-services.json`）。
- **本機建置**：Clone 專案後，請自備對應 Firebase 專案（`cosninjaapp` / `com.cosninja.darts`）之 `google-services.json` 放置於 `app/google-services.json`，再執行 `./gradlew testDebugUnitTest assembleDebug`。
- **GitHub Actions CI**：由 Repository Secret **`GOOGLE_SERVICES_JSON_B64`** 於建置前解碼注入 `app/google-services.json`，並自動印出 SHA-256 雜湊值與驗證 `project_id`／`package_name`（Secret 缺失或驗證不符即明確 fail）。

### 隱私權與遙測資料揭露
- 本 App 整合 **Firebase Analytics** 與 **Firebase Crashlytics**（Google LLC），僅用於**應用程式使用分析與當機診斷**（不含廣告，亦不埋設自訂事件、自訂使用者屬性或自訂 Crashlytics log/key）。
- 收集並傳送至 Google 的資料包含：**裝置 ID（Android ID / SSAID 原始值作為 `userId`）**、**當機紀錄**、**診斷資料**、**App 互動**、**大概位置**與**廣告 ID（`AD_ID` 權限）**。區域網路對局資料與加速度計感測器皆僅於本地處理、不上傳外部伺服器。詳見 [`PRIVACY.md`](PRIVACY.md) 與 [`docs/privacy.md`](docs/privacy.md)。

### 完整文件（OKF Docs）
- [`docs/overview.md`](docs/overview.md)｜[`docs/architecture.md`](docs/architecture.md)｜[`docs/data-sources.md`](docs/data-sources.md)｜[`docs/protocol.md`](docs/protocol.md)｜[`docs/privacy.md`](docs/privacy.md)｜[`docs/release.md`](docs/release.md)｜[`CODING_STYLE.md`](CODING_STYLE.md)｜[`PRIVACY.md`](PRIVACY.md)

### Play 商店視覺素材清單（`store-assets/`）
涵蓋手機、Android TV、Chromebook / 桌面與 Google Play Games on PC（繁體中文 `zh-TW` 與英文 `en-US`）；除 Google Play Games 電腦版 Logo（`600 × 400`）為透明背景 8-bit sRGBA PNG 外，其餘均為不透明 8-bit sRGB PNG：

| 檔名 | 尺寸（px） | 語系 | 用途 |
| --- | --- | --- | --- |
| `store-assets/icon-512.png` | `512 × 512` | 共用 | 滿版高解析應用程式圖示（主體佔比約 94.1%） |
| `store-assets/feature-1024x500.png` | `1024 × 500` | `zh-TW` | Play 商店置頂宣傳圖 |
| `store-assets/feature-en-1024x500.png` | `1024 × 500` | `en-US` | Play Store Feature Graphic |
| `store-assets/phone-01.png` ～ `phone-06.png`（共 6 張） | `1080 × 1920` | `zh-TW` | 手機直向截圖：01 模式選擇、02 301/501 本機賽場、03 電腦對手難度、04 手機控制器、05 計分結算、06 中英切換 |
| `store-assets/phone-en-01.png` ～ `phone-en-06.png`（6 images） | `1080 × 1920` | `en-US` | Phone Portrait Screenshots: 01 Mode Selection, 02 301/501 Local Arena, 03 AI Difficulty, 04 Phone Controller, 05 Score Settlement, 06 Language Switch |
| `store-assets/tv-01.png` ～ `tv-06.png`（共 6 張） | `1920 × 1080` | `zh-TW` | Android TV 主機截圖：01 等待連線、02 電腦對手、03 靶面對戰、04 301/501、05 結算、06 模式選擇 |
| `store-assets/tv-en-01.png` ～ `tv-en-06.png`（6 images） | `1920 × 1080` | `en-US` | Android TV Host Screenshots: 01 Waiting Lobby, 02 AI Opponent, 03 Target Battle, 04 301/501, 05 Settlement, 06 Mode Selection |
| `store-assets/tv-banner-1280x720.png` | `1280 × 720` | `zh-TW` | Android TV 橫幅 Banner |
| `store-assets/tv-banner-en-1280x720.png` | `1280 × 720` | `en-US` | Android TV Banner |
| `store-assets/desktop-01.png`, `desktop-02.png` | `1920 × 1080` | `zh-TW` | Chromebook / 桌面 / Play Games on PC 橫向截圖 |
| `store-assets/desktop-en-01.png`, `desktop-en-02.png` | `1920 × 1080` | `en-US` | Desktop / Chromebook / Play Games on PC Screenshots |
| `store-assets/pc-logo-600x400.png` | `600 × 400` | `zh-TW` | Google Play Games 電腦版透明背景 Logo（含「CosNinja 飛鏢達人」） |
| `store-assets/pc-logo-en-600x400.png` | `600 × 400` | `en-US` | Google Play Games on PC Transparent Logo (`CosNinja Darts Master`) |
| `store-assets/pc-feature-1920x1080.png` | `1920 × 1080` | `zh-TW` | Google Play Games on PC 宣傳圖 |
| `store-assets/pc-feature-en-1920x1080.png` | `1920 × 1080` | `en-US` | Google Play Games on PC Feature Graphic |

---

## English

A single Android app built with Kotlin and Jetpack Compose offering multi-mode motion ninja darts—supporting LAN 2-player battles, **301 / 501 Countdown modes (Solo / 1P vs Computer AI / 2P Versus)**, instant Traditional Chinese / English switching, and device-aware **Android TV host-only enforcement** alongside full phone, tablet, Chromebook, and PC support.

### Device Detection & Mode Capability Matrix
`DeviceTypeClassifier` detects Android TV strictly via `UiModeManager` (`UI_MODE_TYPE_TELEVISION`) and/or `PackageManager.FEATURE_LEANBACK`—never using `!FEATURE_TOUCHSCREEN`—so non-touch Chromebooks, desktops, and Google Play Games on PC are accurately classified as desktop/non-TV devices.

| Device Category | TV Host Mode | Phone Controller Mode | 301 / 501 Local Arena | Behavior |
| --- | --- | --- | --- | --- |
| **Android TV** | Allowed (Host-only) | Disabled (non-focusable) | Disabled (non-focusable) | Strictly acts as the big-screen target host. The lobby still supports 301/501 Solo, 1P vs AI, and 2P setups; **human throws always come from Phone Controllers** while AI throws automatically on the TV host. Restored state or deep links targeting non-host modes are redirected to TV Host with a notice. |
| **Phone / Tablet** | Allowed | Allowed (Recommended) | Allowed | Unrestricted access to TV Host, Phone Controller, and offline 301/501 Arena. |
| **Desktop / Chromebook / Google Play Games on PC** | Allowed | Allowed | Allowed (Recommended) | Treated as non-TV with full mode access; supports mouse clicks, drag-to-throw, and keyboard `Space` / `Enter` throwing. |

#### Manifest Multi-Form-Factor Compatibility
`AndroidManifest.xml` declares optional (`android:required="false"`) features for `android.software.leanback`, `android.hardware.touchscreen`, `android.hardware.faketouch`, `android.hardware.wifi` (enabling Ethernet-only TVs and PCs), and `android.hardware.sensor.accelerometer`, together with `android:resizeableActivity="true"`, `LEANBACK_LAUNCHER`, and `android:banner="@drawable/tv_banner"`.

### Language Switching & Persistence
- Defaults to **System language**, with an in-app **System / 繁體中文 / English** switcher on the Mode Selector screen (supporting touch, mouse, and Android TV D-pad focus) persisted locally across launches.
- Complete string localization across `res/values/strings.xml` (English, `CosNinja Darts Master`) and `res/values-zh-rTW/strings.xml` (Traditional Chinese, `CosNinja 飛鏢達人`), paired with auto-shrinking `AdaptiveText` and uniform-height `AutoButton` / `TvAutoButton` controls (with disabled buttons excluded from D-pad focus).

### Device & Play Modes

#### TV Host Mode
- **Android TV Native UX**: Built with Compose for TV (`androidx.tv:tv-material`), `LEANBACK_LAUNCHER`, TV banner, D-pad focus navigation, and `FLAG_KEEP_SCREEN_ON`.
- **LAN Broadcast & Dual-Protocol Server**: Advertises `_cosninja._tcp` via Android NSD and runs a unified server supporting both WebSocket (RFC 6455) and Raw TCP NDJSON, with host IP and port shown in the lobby for manual fallback.
- **Classic 2P 6-Dart & 301 / 501 Countdown**:
  - **2P 6-Dart (`versus_2p`)**: Up to 2 human players (**P1 Black Dart** and **P2 Red Dart**), 6 darts each, winner or Draw settlement.
  - **301 / 501 Countdown**: Choose `301` or `501` in the lobby and pick **Solo (1P)**, **1P vs AI** (Easy / Normal / Hard), or **2P Versus**. On Android TV, human players always throw via Phone Controllers and AI throws automatically on the TV host; on non-TV devices running Host mode, local play is also available.

#### Phone Controller Mode
- **Discovery & Connection**: Auto-discovers `_cosninja._tcp` hosts over LAN via NSD with manual IP/port fallback.
- **Motion & Gesture Throwing**: Swipe up (fling) to launch a dart; horizontal swipe displacement maps to normalized `x`, accelerometer Y-axis pitch maps to `y`, and fling velocity controls animation `speed`.
- **Live Turn & State Sync**: Displays active mode, both players' remaining scores, turn indicators (`Your Turn`, `Computer's Turn`, `Opponent's Turn`), bust alerts, and settlement actions.

#### 301 / 501 Local Arena (Offline Phone / Tablet / Desktop)
- Play **301 / 501** directly without a TV host on phones, tablets, Chromebooks, or desktops—choosing **Solo (1P)**, **1P vs Computer AI (Easy / Normal / Hard)**, or **2P Local Versus**—with upward-fling throwing, direct tap/click targeting, keyboard `Space` / `Enter` throwing, and responsive portrait/landscape layouts.

### Computer AI Opponent
- **Three Difficulty Levels (Easy / Normal / Hard)**: Uses 2D Gaussian dispersion around strategic target points (widest spread on Easy, moderate on Normal, tightest on Hard) clamped to valid board bounds.
- **Pure Geometric Scoring & Identical Presentation**: Every AI throw lands on actual board coordinates scored strictly via `TargetScoring.calculatePoints(x, y)` (never random score rolls) and reuses the exact same dart flight animation, board markers, and sound effects as human players.
- **Strategic Targeting & Anti-Bust Logic**: Aims for Bullseye (`10`) on high scores, targets exact checkout rings (`10`, `8`, `5`, `2`) when within 1-dart finish range, and selects safe setup rings on low scores to avoid busting (`< 0` or `== 1`).
- **Turn Lock & Coroutine Cancellation**: Throws up to 3 darts sequentially with natural delays (stopping early on bust or checkout) while locking human input with a `"Computer's Turn"` banner. Pending AI throws are cancelled immediately on restart, exit, setup/mode/difficulty switch, or match end.

### Game Rules
- **Geometric Ring Scoring**: `10` (Bullseye) / `8` / `5` / `2` / `1` / `0` (Miss).
- **2P 6-Dart (`versus_2p`)**: 2 players, 6 darts each, highest total score wins (ties display Draw).
- **301 / 501 Countdown (`solo_301` / `solo_501`)**: Start at `301` or `501`, 3 darts per round, deduct ring points per dart, reach exact `0` to win; scoring `< 0` or `== 1` triggers a **Bust**, reverting the round score and switching turns immediately in 1P vs AI and 2P modes.

### Firebase Setup & Build (Plan B)
- This repository **does not commit** `google-services.json` (`app/google-services.json` and root `google-services.json` are excluded via `.gitignore`).
- **Local Build**: After cloning, place your own `google-services.json` (for `cosninjaapp` / `com.cosninja.darts`) at `app/google-services.json` before running `./gradlew testDebugUnitTest assembleDebug`.
- **GitHub Actions CI**: Injects `app/google-services.json` from Repository Secret **`GOOGLE_SERVICES_JSON_B64`**, logs its SHA-256 checksum (never file contents), and verifies `project_id` and `package_name` (failing fast if missing or mismatched).

### Privacy & Telemetry Disclosure
- CosNinja integrates **Firebase Analytics** and **Firebase Crashlytics** (Google LLC) strictly for **analytics and crash diagnostics** (no ads, no custom Analytics events or user properties, and no custom Crashlytics logs/keys).
- Data collected and transmitted to Google includes **Device ID (raw Android ID / SSAID set as `userId`)**, **crash logs**, **diagnostics**, **app interactions**, **approximate location**, and **Advertising ID (`AD_ID` permission)**. LAN gameplay traffic and accelerometer readings stay strictly local. See [`PRIVACY.md`](PRIVACY.md) and [`docs/privacy.md`](docs/privacy.md) for full details.

### Play Store Assets Inventory (`store-assets/`)
Covers Phone, Android TV, Desktop/Chromebook, and Google Play Games on PC across both `zh-TW` and `en-US`: Google Play Games on PC logos (`600 × 400`) are transparent 8-bit sRGBA PNGs, and all other assets are opaque 8-bit sRGB PNGs (see table above for exact filenames and dimensions).

### Documentation Index (OKF Docs)
- [`docs/overview.md`](docs/overview.md) · [`docs/architecture.md`](docs/architecture.md) · [`docs/data-sources.md`](docs/data-sources.md) · [`docs/protocol.md`](docs/protocol.md) · [`docs/privacy.md`](docs/privacy.md) · [`docs/release.md`](docs/release.md) · [`CODING_STYLE.md`](CODING_STYLE.md) · [`PRIVACY.md`](PRIVACY.md)
