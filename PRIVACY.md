# CosNinja 飛鏢達人 隱私權政策 / Privacy Policy

[繁體中文](#繁體中文) | [English](#english)

---

## 繁體中文

最後更新：2027-01-01

CosNinja 飛鏢達人（套件名稱：`com.cosninja.darts`）是一款跨裝置忍者飛鏢遊戲，支援 Android TV 主機、手機控制器區域網路對戰，以及 301 / 501 單人／對戰電腦 AI／雙人賽制。本 App 無需註冊帳號，亦不含第三方廣告版位，但整合 **Firebase Analytics（Google Analytics for Firebase）** 與 **Firebase Crashlytics** 以提供使用分析與當機穩定度診斷。

### 收集與傳送之資料項目
為進行應用程式分析與當機診斷，本 App 透過 Google 提供的 **Firebase Analytics** 與 **Firebase Crashlytics** SDK 收集下列資料並傳送至 **Google（Google LLC）**：

| 資料類別 | 具體內容與取得方式 | 使用目的 |
| --- | --- | --- |
| **裝置 ID（Device ID）** | App 啟動時讀取系統 Android ID（`Settings.Secure.ANDROID_ID`，SSAID）原始值，並設為 Firebase Analytics 與 Firebase Crashlytics 的 `userId`（若無法取得或為空則略過，不另收集其他硬體識別碼） | 分析與當機診斷（關聯工作階段與當機回報） |
| **當機紀錄（Crash logs）** | Firebase Crashlytics 自動回報之例外堆疊、執行緒狀態與當機快照 | 當機診斷與品質改善 |
| **診斷資料（Diagnostics）** | App 穩定度、效能與作業系統／機型等基礎環境診斷資訊 | 當機診斷與相容性改善 |
| **App 互動（App interactions）** | Firebase Analytics 預設自動收集之工作階段與畫面互動（本 App 不額外埋設自訂事件或自訂使用者屬性） | 應用程式使用分析 |
| **大概位置（Approximate location）** | Firebase Analytics 依連線 IP 推估之粗略地區／國家資訊（本 App 不請求 GPS 或精確定位權限） | 應用程式使用分析 |
| **廣告 ID（Advertising ID）** | 依 Firebase Analytics 預設功能宣告 `com.google.android.gms.permission.AD_ID` 權限所取得之廣告識別碼（本 App 不投放廣告，亦不作為跨 App 廣告行銷用途） | 應用程式使用分析（Google Analytics 統計） |

### 僅於本地裝置處理之資料
- **區域網路對局通訊**：電視主機與手機控制器透過同區域網路 NSD（`_cosninja._tcp`）與 WebSocket／TCP 交換加入、射鏢落點與分數同步訊息；對局內容僅在區域網路裝置間傳輸，不傳送至外部伺服器。
- **加速度計感測器**：手機控制器僅於裝置本地即時讀取加速度計 Y 軸決定瞄準仰角，不記錄、不上傳或分享感測器原始數據。
- **語言偏好**：App 內繁體中文／English 語系設定僅儲存於本機 `SharedPreferences`。

### 第三方服務與資料傳送
本 App 使用 Google LLC 營運之 **Firebase Analytics** 與 **Firebase Crashlytics**，上述遙測與當機診斷資料將透過 HTTPS 加密傳送至 Google 伺服器，並受 [Google 隱私權政策](https://policies.google.com/privacy) 與 [Firebase 資料隱私與安全性說明](https://firebase.google.com/support/privacy) 規範。

### 聯絡方式
如對本隱私權政策有任何疑問，請聯絡：`reson.teng@gmail.com`。

---

## English

Last updated: 2027-01-01

CosNinja Darts Master (package ID: `com.cosninja.darts`) is a cross-device ninja darts game supporting Android TV Host, Phone Controller LAN matches, and 301 / 501 Solo, 1P vs Computer AI, and 2P modes. The app requires no user account and displays no ads, and integrates **Firebase Analytics** and **Firebase Crashlytics** (Google LLC) for analytics and crash diagnostics.

### Data Collected & Transmitted
Through **Firebase Analytics** and **Firebase Crashlytics**, the app collects and transmits the following categories of data to **Google (Google LLC)** strictly for **app analytics and crash diagnostics**:

| Data Category | Details | Purpose |
| --- | --- | --- |
| **Device ID** | On startup, reads the raw Android ID (`Settings.Secure.ANDROID_ID`, SSAID) verbatim and assigns it as `userId` in Firebase Analytics and Firebase Crashlytics (skipped safely if unavailable or blank; no other hardware identifiers are collected) | Analytics & crash diagnostics |
| **Crash logs** | Automatic stack traces, exception records, and crash state via Firebase Crashlytics | Crash diagnostics & stability |
| **Diagnostics** | Basic app stability, OS version, and device diagnostics | Crash diagnostics & compatibility |
| **App interactions** | Default automatic session/interaction telemetry via Firebase Analytics (no custom events or custom user properties are logged) | App analytics |
| **Approximate location** | Coarse region/country derived from IP address by Firebase Analytics (no GPS or precise location permissions are requested) | App analytics |
| **Advertising ID** | Declared via `com.google.android.gms.permission.AD_ID` for Firebase Analytics measurement (the app shows no ads and does not use Advertising ID for advertising) | App analytics |

### Local-Only Processing
- **LAN Match Traffic**: NSD discovery (`_cosninja._tcp`) and WebSocket/TCP match messages (join, dart coordinates, score sync) stay strictly within your local network and are never sent to external servers.
- **Accelerometer Sensor**: Used solely in real time on the device to aim dart throws; raw sensor readings are never stored or uploaded.
- **Language Preference**: Stored locally in `SharedPreferences`.

### Third-Party Services
Analytics and crash diagnostic data are transmitted over encrypted connections to **Google LLC** (Firebase Analytics and Firebase Crashlytics) in accordance with the [Google Privacy Policy](https://policies.google.com/privacy) and [Firebase Privacy and Security](https://firebase.google.com/support/privacy).

### Contact
For privacy questions, please contact `reson.teng@gmail.com`.
