# 資料來源與儲存說明 / Data Sources & Storage

[繁體中文](#繁體中文) | [English](#english)

---

## 繁體中文

### 資料來源總覽
| 來源 / 儲存層 | 位置 | 內容 | 生命週期與傳輸範圍 |
| --- | --- | --- | --- |
| **本機偏好設定** | `SharedPreferences`（`AppLanguageManager`） | 使用者語系選擇（`SYSTEM`／`ZH_TW`／`ENGLISH`） | 持久保存於本機，不上傳外部伺服器 |
| **對局記憶體狀態** | `TvHostViewModel`／`PhoneControllerViewModel`／`SoloPracticeViewModel` | 目前賽制、雙方分數、已射鏢落點、回合與 AI 狀態 | 單次對局記憶體狀態，結束即清除 |
| **區域網路即時通道** | NSD（`_cosninja._tcp`）＋ WebSocket／TCP | 服務探索資訊、加入請求、射鏢正規化座標（`x/y/speed`）、分數同步與結算 | 僅於同區域網路裝置間即時傳送，不經過雲端 |
| **裝置感測器** | Android `SensorManager`（加速度計） | 手機傾角 Y 軸仰角數值 | 僅在本地即時計算投鏢 `y` 落點，不儲存不上傳 |
| **Firebase 遙測與診斷** | Firebase Analytics 與 Firebase Crashlytics（Google LLC） | 裝置 ID（`Settings.Secure.ANDROID_ID` 原始值作為 `userId`）、當機紀錄、診斷、App 互動、大概位置、廣告 ID（`AD_ID`） | 透過 HTTPS 傳送至 Google，用於分析與當機診斷 |

### Firebase 組態檔管理（方案 B）
- **專案識別**：Firebase 專案 ID 為 `cosninjaapp`，Android 套件為 `com.cosninja.darts`。
- **不進版控**：`app/google-services.json` 與根目錄 `google-services.json` 皆列於 `.gitignore`，不隨 GitHub 同步。
- **本機開發**：Clone 專案後，請將所屬 Firebase 專案之 `google-services.json` 放置於 `app/google-services.json` 再建置。
- **CI 注入**：GitHub Actions（`.github/workflows/android.yml`）於建置前自 Repository Secret **`GOOGLE_SERVICES_JSON_B64`** 解碼注入 `app/google-services.json`，並執行 SHA-256 雜湊印出、`project_id` 與 `package_name` 驗證。

---

## English

### Data Source Inventory
| Source / Storage | Location | Contents | Lifecycle & Scope |
| --- | --- | --- | --- |
| **Local Preferences** | `SharedPreferences` (`AppLanguageManager`) | Selected UI language (`SYSTEM` / `ZH_TW` / `ENGLISH`) | Persistent on-device only; never uploaded |
| **In-Memory Match State** | `TvHostViewModel`, `PhoneControllerViewModel`, `SoloPracticeViewModel` | Active mode, scores, landed hits, turns, and AI state | Ephemeral session state in memory |
| **LAN Real-Time Channel** | NSD (`_cosninja._tcp`) + WebSocket / TCP | Host discovery, join events, normalized dart shots (`x/y/speed`), score sync, game over | Strictly local network device-to-device; no cloud relay |
| **Device Sensors** | Android `SensorManager` (Accelerometer) | Real-time pitch Y-axis values | Computed locally for vertical aim only; never stored or uploaded |
| **Firebase Telemetry & Crash Diagnostics** | Firebase Analytics & Firebase Crashlytics (Google LLC) | Device ID (raw `Settings.Secure.ANDROID_ID` as `userId`), crash logs, diagnostics, app interactions, approximate location, Advertising ID (`AD_ID`) | Transmitted over HTTPS to Google for analytics and crash diagnostics |

### Firebase Configuration Management (Plan B)
- **Target Project**: Firebase `project_id = cosninjaapp`, Android `package_name = com.cosninja.darts`.
- **Excluded from Git**: `app/google-services.json` and root `google-services.json` are excluded in `.gitignore` and never committed to GitHub.
- **Local Development**: After cloning, place your `google-services.json` at `app/google-services.json` before building.
- **CI Injection**: GitHub Actions (`.github/workflows/android.yml`) decodes Repository Secret **`GOOGLE_SERVICES_JSON_B64`** into `app/google-services.json` prior to build, prints its SHA-256 digest (without printing file contents), and verifies `project_id` and `package_name`.
