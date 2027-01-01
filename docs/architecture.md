# 系統架構設計 / System Architecture

[繁體中文](#繁體中文) | [English](#english)

---

## 繁體中文

### 分層與套件結構（`com.cosninja.darts`）
| 套件 | 核心類別 | 職責說明 |
| --- | --- | --- |
| `com.cosninja.darts` | `CosNinjaApplication`、`MainActivity` | App 啟動生命週期、語系 context 包裝、裝置權限守門與根部模式路由 |
| `analytics` | `FirebaseIdentityBinder` | 啟動時讀取 `Settings.Secure.ANDROID_ID` 原始值並綁定至 Firebase Analytics 與 Crashlytics 的 `userId`（零自訂事件／屬性） |
| `device` | `DeviceTypeClassifier` | 裝置分類（`ANDROID_TV`／`PHONE`／`TABLET`／`DESKTOP_OR_OTHER`）與 Android TV 硬性主機限制策略 |
| `game` | `TargetScoring`、`SoloCountdownEngine`、`CountdownMatchEngine`、`DartAiOpponent` | 幾何分環計分（10/8/5/2/1/0）、301/501 倒數與爆鏢邏輯、電腦 AI 策略選點與二維高斯落點計算 |
| `model` | `AppMode`、`GameMode`、`CountdownMatchType`、`AiDifficulty`、`DartHit` | 領域資料模型與賽制常數 |
| `protocol` | `GameMessage`、`GameMessageCodec` | 8 種向後相容（additive）JSON 協定訊息與無反射 Moshi 編解碼 |
| `network` | `NsdHelper`、`CosNinjaHostServer`、`CosNinjaWebSocketClient`、`NetworkUtils` | `_cosninja._tcp` NSD 服務廣播／探索，與同埠相容 WebSocket（RFC 6455）／Raw TCP NDJSON 雙協定伺服器 |
| `sensor` | `AimTiltTracker` | 手機加速度計 Y 軸即時仰角平滑追蹤 |
| `audio` | `DartSoundEngine` | 程式合成射鏢、命中、爆鏢與結算音效 |
| `i18n` | `AppLanguageManager`、`UiText` | 語系持久化管理與多語系嵌套格式化文字封裝 |
| `ui` | `ModeSelectorScreen`、`TvHostScreen`、`PhoneControllerScreen`、`SoloPracticeScreen`、`AdaptiveControls` | Compose / Compose for TV 介面、自適應縮放文字、等高按鈕與動畫靶面 |

### Android TV 硬性主機鎖定機制
1. **分類判定**：`DeviceTypeClassifier.classify()` 僅在 `UI_MODE_TYPE_TELEVISION` 或 `PackageManager.FEATURE_LEANBACK` 為真時判定 `ANDROID_TV`；不以無觸控螢幕作為 TV 指標，確保 Chromebook／Desktop／Play Games on PC 歸類為 `DESKTOP_OR_OTHER`。
2. **入口與焦點防呆**：Android TV 上停用控制器與本機賽場卡片並設 `focusProperties { canFocus = false }`，防止遙控器 D-pad 焦點落於不可用元件。
3. **狀態與深連結導回**：`MainActivity` 於啟動 Intent、深連結及 `rememberSaveable` 還原路徑皆執行 `DeviceTypeClassifier.enforceAllowedMode()`，非 `TV_HOST` 模式立即導回主機並顯示中英提示。
4. **主機本機投鏢封鎖**：`TvHostViewModel` 在 `isAndroidTvHost == true` 時隱藏並拒絕 `startSoloStandalone()` 與 `canFireLocalTvDart`，確保真人投鏢僅來自手機控制器，AI 則由主機協程自動投出。

### 電腦 AI 幾何引擎與協程安全
- `DartAiOpponent` 先依殘分決定安全目標點（高分瞄準紅心 10、可一鏢結鏢瞄準 10/8/5/2、低分避開爆鏢與剩 1 分），再施加三段難度二維常態分佈（`easy = 0.145`、`normal = 0.075`、`hard = 0.032`）並夾限於 `[0.04, 0.96]`。
- 實際得分一律經由 `TargetScoring.calculatePoints(x, y)` 計算，與真人共用相同飛行動畫與音效。
- AI 回合透過單一 `aiTurnJob` + `matchGeneration` 世代計數器控制；重開、離開、切換模式／難度或結算時立即取消任務，避免競態與幽靈計分。

### Firebase Analytics + Crashlytics 整合（方案 B）
- 透過 Gradle Firebase BoM 引入 `firebase-analytics` 與 `firebase-crashlytics` 並套用 `google-services` 與 `firebase-crashlytics` 外掛。
- `CosNinjaApplication.onCreate()` 呼叫 `FirebaseIdentityBinder.bindFromContext(this)`，原樣傳遞 `ANDROID_ID`（SSAID）給 `FirebaseAnalytics.setUserId` 與 `FirebaseCrashlytics.setUserId`；空值安全略過且不影響啟動。
- `app/google-services.json` 採方案 B 不納入 Git 版本控制，由本機開發環境或 CI Secret `GOOGLE_SERVICES_JSON_B64` 注入。

---

## English

### Package Structure (`com.cosninja.darts`)
| Package | Key Types | Responsibility |
| --- | --- | --- |
| `com.cosninja.darts` | `CosNinjaApplication`, `MainActivity` | App startup lifecycle, locale context wrapping, device policy guard, root mode routing |
| `analytics` | `FirebaseIdentityBinder` | Reads raw `Settings.Secure.ANDROID_ID` on startup and binds it verbatim to Firebase Analytics & Crashlytics `userId` (no custom events/properties) |
| `device` | `DeviceTypeClassifier` | Form-factor classification (`ANDROID_TV`, `PHONE`, `TABLET`, `DESKTOP_OR_OTHER`) and Android TV host-only enforcement |
| `game` | `TargetScoring`, `SoloCountdownEngine`, `CountdownMatchEngine`, `DartAiOpponent` | Geometric ring scoring (`10/8/5/2/1/0`), 301/501 countdown & bust engine, AI targeting & 2D Gaussian dispersion |
| `model` | `AppMode`, `GameMode`, `CountdownMatchType`, `AiDifficulty`, `DartHit` | Core domain models and match rules |
| `protocol` | `GameMessage`, `GameMessageCodec` | 8 backward-compatible (additive) JSON message types and reflection-free Moshi codec |
| `network` | `NsdHelper`, `CosNinjaHostServer`, `CosNinjaWebSocketClient`, `NetworkUtils` | `_cosninja._tcp` NSD discovery and dual-protocol WebSocket (RFC 6455) / Raw TCP NDJSON host server |
| `sensor` | `AimTiltTracker` | Real-time smoothed accelerometer Y-axis vertical aim tracker |
| `audio` | `DartSoundEngine` | Synthesized throw, hit, bust, and victory audio feedback |
| `i18n` | `AppLanguageManager`, `UiText` | Persistent language preferences and locale-aware nested string formatting |
| `ui` | `ModeSelectorScreen`, `TvHostScreen`, `PhoneControllerScreen`, `SoloPracticeScreen`, `AdaptiveControls` | Compose / Compose for TV screens, auto-scaling text, uniform-height buttons, and animated dartboard |

### Android TV Host-Only Enforcement
1. **Strict Detection**: `DeviceTypeClassifier.classify()` marks `ANDROID_TV` strictly from `UI_MODE_TYPE_TELEVISION` and/or `PackageManager.FEATURE_LEANBACK`, never from missing touchscreens (so non-touch desktops, Chromebooks, and Google Play Games on PC stay unrestricted).
2. **UI & D-pad Safety**: On Android TV, Phone Controller and Local Arena cards are visually disabled with `focusProperties { canFocus = false }` so D-pad focus never traps on disabled items.
3. **State & Deep-Link Guard**: `MainActivity` applies `DeviceTypeClassifier.enforceAllowedMode()` on launch intents, deep links, and restored state, redirecting disallowed modes to `TV_HOST` with a dismissible notice.
4. **Local Throw Lock**: `TvHostViewModel` blocks `startSoloStandalone()` and sets `canFireLocalTvDart = false` when `isAndroidTvHost == true`—human players always throw via Phone Controllers while AI throws automatically on the host.

### Computer AI & Coroutine Cancellation
- `DartAiOpponent` selects strategic coordinates (Bullseye `10` when `>= 12`, exact checkout ring `10/8/5/2`, anti-bust setup rings for low scores), adds 2D Gaussian noise (`easy = 0.145`, `normal = 0.075`, `hard = 0.032`) clamped to `[0.04, 0.96]`, and scores strictly through `TargetScoring.calculatePoints(x, y)`.
- Pending AI turns run under a single `aiTurnJob` guarded by `matchGeneration` and are cancelled immediately on restart, exit, setup/mode/difficulty switch, or match completion.

### Firebase Analytics & Crashlytics (Plan B)
- Uses Firebase BoM with only `firebase-analytics` and `firebase-crashlytics` plus `google-services` and `firebase-crashlytics` Gradle plugins.
- `CosNinjaApplication.onCreate()` calls `FirebaseIdentityBinder.bindFromContext(this)` to forward raw `ANDROID_ID` (SSAID) verbatim to both SDKs while safely skipping null/blank IDs.
- Under Plan B, `app/google-services.json` is gitignored and supplied locally or injected in CI via `GOOGLE_SERVICES_JSON_B64`.
