# Coding Style & Documentation Sync Rules / 開發規範與文件同步規則

[繁體中文](#繁體中文) | [English](#english)

---

## 繁體中文

### Kotlin 與 Jetpack Compose 規範
- 採用 Kotlin 與 Jetpack Compose（Android TV 使用 Compose for TV `androidx.tv:tv-material`），遵循官方 Kotlin 命名與 4 空格縮排慣例。
- 狀態管理統一使用 `ViewModel` + `MutableStateFlow` / `collectAsStateWithLifecycle`；UI 元件保持無狀態並透過 callback 向上傳遞事件。
- 套件名稱固定為 `com.cosninja.darts`，依職責分包：`analytics`、`audio`、`device`、`game`、`i18n`、`model`、`network`、`protocol`、`sensor`、`ui`。
- 所有使用者可見文字一律放在 `res/values/strings.xml`（英文）與 `res/values-zh-rTW/strings.xml`（繁體中文），禁止於 Kotlin 介面程式碼中硬編碼中文字串；使用 `AdaptiveText` 與 `AutoButton` / `TvAutoButton` 避免切字、擠壓與焦點卡死。
- 裝置偵測與模式限制統一透過 `DeviceTypeClassifier`（僅以 `UI_MODE_TYPE_TELEVISION`／`FEATURE_LEANBACK` 判定 Android TV，確保 TV 僅限主機模式、非 TV 裝置全模式開放）。

### Firebase 與機密管理規範（方案 B）
- 本專案僅啟用 **Firebase Analytics** 與 **Firebase Crashlytics**（由 Firebase BoM 管理）：
  - 不埋設自訂 Analytics 事件（`logEvent`）與自訂使用者屬性（`setUserProperty`）。
  - 不加入自訂 Crashlytics `log()` 或 `setCustomKey()`。
  - 啟動時透過 `FirebaseIdentityBinder` 讀取 `Settings.Secure.ANDROID_ID`（SSAID）原始值直接設定為 `userId`（空值安全略過），不收集其他額外識別碼。
- **方案 B（Repo 不放原檔）**：`app/google-services.json` 與根目錄 `google-services.json` 必須列於 `.gitignore`，嚴禁提交至 GitHub 或在文件／回報中貼出其內容與 API key；CI 一律由 GitHub Actions Secret `GOOGLE_SERVICES_JSON_B64` 解碼注入並驗證 SHA-256、`project_id` 與 `package_name`。

### 文件同步規則（強制）
只要變更涉及 **功能行為、UI 字串／語系、網路協定、隱私／資料收集行為、版本設定或發布素材**，必須於同一輪變更中同步更新下列中英雙語文件：
1. **`README.md`**：功能說明、裝置能力表、Firebase 方案 B 建置步驟、隱私摘要、素材清單與標題列作品入口 `https://lsteng.github.io/`。
2. **`PRIVACY.md`** 與 **`docs/privacy.md`**：資料收集項目、權限（如 `AD_ID`）、第三方接收者與本地處理說明。
3. **`docs/` OKF 文件與協定規格**：`docs/overview.md`、`docs/architecture.md`、`docs/data-sources.md`、`docs/release.md`、`docs/privacy.md`、`docs/protocol.md`。
4. **商店文案與視覺素材清單**：若功能、UI 或隱私宣稱改變，必須同步修正 `store-assets/` 與相關商店文案文件，確保無過期宣稱（例如「不收集資料」）。
5. 文件保持**繁體中文＋English 雙語一致**，且不記錄商店審查或送審狀態。

### 測試與建置檢查
- 計分、301/501 引擎、電腦 AI、裝置分類、協定編解碼與 Firebase `setUserId` 綁定皆須具備單元測試或 Robolectric 測試。
- 提交前必須通過 `./gradlew testDebugUnitTest assembleDebug`。

---

## English

### Kotlin & Jetpack Compose Conventions
- Use Kotlin and Jetpack Compose (Compose for TV `androidx.tv:tv-material` on TV) following standard Kotlin naming and 4-space indentation.
- Manage UI state with `ViewModel` + `StateFlow` / `collectAsStateWithLifecycle`; keep composables stateless with hoisted callbacks.
- Package root is `com.cosninja.darts`, modularized by domain: `analytics`, `audio`, `device`, `game`, `i18n`, `model`, `network`, `protocol`, `sensor`, `ui`.
- Externalize all user-facing copy into `res/values/strings.xml` (English) and `res/values-zh-rTW/strings.xml` (Traditional Chinese); use `AdaptiveText` and `AutoButton` / `TvAutoButton` to prevent clipping, overlap, and D-pad focus traps.
- Centralize device form-factor detection and Android TV host-only enforcement in `DeviceTypeClassifier` (detecting TV strictly via `UI_MODE_TYPE_TELEVISION` / `FEATURE_LEANBACK`).

### Firebase & Secret Hygiene (Plan B)
- Only **Firebase Analytics** and **Firebase Crashlytics** (via Firebase BoM) are enabled:
  - No custom Analytics events (`logEvent`), no `setUserProperty`, and no custom Crashlytics logs or keys.
  - On startup, `FirebaseIdentityBinder` passes raw `Settings.Secure.ANDROID_ID` (SSAID) verbatim to both `FirebaseAnalytics.setUserId` and `FirebaseCrashlytics.setUserId` (safely skipping null/blank values); no other identifiers are collected.
- **Plan B (No config file in repo)**: `app/google-services.json` and root `google-services.json` are gitignored and must never be committed or pasted into docs/logs. CI injects the file from GitHub Actions Secret `GOOGLE_SERVICES_JSON_B64` and verifies its SHA-256 hash, `project_id`, and `package_name`.

### Mandatory Documentation Sync Rules
Whenever changes affect **features, UI strings/localization, LAN protocol, privacy/telemetry behavior, versioning, or store assets**, the same change set must synchronously update (in both Traditional Chinese and English):
1. **`README.md`** (retaining the portfolio link `https://lsteng.github.io/` in the header).
2. **`PRIVACY.md`** and **`docs/privacy.md`** (keeping privacy disclosures and Play Data Safety items accurate).
3. **OKF & Protocol docs under `docs/`**: `overview.md`, `architecture.md`, `data-sources.md`, `release.md`, `privacy.md`, and `protocol.md`.
4. **Store copy & asset listings**: update `store-assets/` and any store descriptions so no outdated privacy or feature claims remain.
5. Keep all repo docs bilingual (Traditional Chinese + English) and free of store review/submission status.

### Testing & Verification
- Maintain JVM unit and Robolectric tests for scoring, 301/501 countdown rules, AI dispersion, device classification, JSON protocol serialization, localization, and Firebase `setUserId` startup binding.
- Verify `./gradlew testDebugUnitTest assembleDebug` succeeds before committing.
