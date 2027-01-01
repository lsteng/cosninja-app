# 隱私權與資料安全說明 / Privacy & Data Safety Specification

[繁體中文](#繁體中文) | [English](#english)

---

## 繁體中文

本文件對應根目錄 [`PRIVACY.md`](../PRIVACY.md) 與 Google Play 資料安全（Data Safety）表單申報內容，反映本 App 目前實際 SDK 與權限配置。

### 使用之第三方 SDK
- **Firebase Analytics（Google Analytics for Firebase）**：僅啟用預設自動統計，不埋設自訂事件或自訂使用者屬性。
- **Firebase Crashlytics**：僅啟用預設當機收集，不寫入自訂 log 或自訂 key。
- 資料接收對象：**Google LLC（Firebase）**，傳輸過程全程加密（HTTPS/TLS）。

### 資料收集對照表（Play Data Safety）
| 資料類型 | 是否收集 | 是否傳送至 Google | 使用用途 | 實作細節 |
| --- | --- | --- | --- | --- |
| **裝置或其他 ID（Device ID）** | 是 | 是 | 分析、當機診斷 | App 啟動時由 `FirebaseIdentityBinder` 讀取 `Settings.Secure.ANDROID_ID`（SSAID）原始值（不雜湊、不加工），直接呼叫 `FirebaseAnalytics.setUserId` 與 `FirebaseCrashlytics.setUserId`；空值略過，不另收集其他硬體 ID |
| **當機紀錄（Crash logs）** | 是 | 是 | 當機診斷 | Firebase Crashlytics 自動回報例外堆疊與當機資訊 |
| **診斷資料（Diagnostics）** | 是 | 是 | 當機診斷、分析 | Firebase Crashlytics／Analytics 基礎穩定度與系統環境資訊 |
| **App 互動（App interactions）** | 是 | 是 | 分析 | Firebase Analytics 預設自動工作階段與互動事件 |
| **大概位置（Approximate location）** | 是 | 是 | 分析 | Firebase Analytics 依 IP 推估之粗略地區（無 GPS 權限） |
| **廣告 ID（Advertising ID）** | 是 | 是 | 分析 | `AndroidManifest.xml` 宣告 `com.google.android.gms.permission.AD_ID` 供 Firebase Analytics 使用（本 App 不含廣告版位） |

### 不上傳之本地資料
- 區域網路對局資料（NSD、射鏢座標、分數）僅於同區域網路裝置之間傳送。
- 加速度計傾角僅在手機端即時計算瞄準位置，不記錄也不上傳。
- App 語系選擇僅存於本機 `SharedPreferences`。

---

## English

This document mirrors the root [`PRIVACY.md`](../PRIVACY.md) and Google Play Data Safety disclosures, reflecting the current SDK and permission configuration.

### Third-Party SDKs
- **Firebase Analytics (Google Analytics for Firebase)**: Default automatic analytics only; no custom events or custom user properties.
- **Firebase Crashlytics**: Default crash reporting only; no custom logs or custom keys.
- **Data Recipient**: Transmitted over encrypted connections (HTTPS/TLS) to **Google LLC (Firebase)**.

### Data Safety Mapping
| Data Type | Collected | Sent to Google | Purpose | Implementation Detail |
| --- | --- | --- | --- | --- |
| **Device or other IDs (Device ID)** | Yes | Yes | Analytics, crash diagnostics | On startup, `FirebaseIdentityBinder` reads raw `Settings.Secure.ANDROID_ID` (SSAID) verbatim (unhashed, unmodified) and passes it to `FirebaseAnalytics.setUserId` and `FirebaseCrashlytics.setUserId` (skipped safely if unavailable/blank; no other identifiers collected) |
| **Crash logs** | Yes | Yes | Crash diagnostics | Automatic stack traces and crash snapshots via Firebase Crashlytics |
| **Diagnostics** | Yes | Yes | Crash diagnostics, analytics | Basic stability and OS/device diagnostics |
| **App interactions** | Yes | Yes | Analytics | Automatic Firebase Analytics session and interaction telemetry |
| **Approximate location** | Yes | Yes | Analytics | IP-derived coarse region via Firebase Analytics (no GPS permissions) |
| **Advertising ID** | Yes | Yes | Analytics | `com.google.android.gms.permission.AD_ID` declared in `AndroidManifest.xml` for Firebase Analytics (app displays no ads) |

### Local-Only Data
- LAN gameplay traffic (NSD, shot coordinates, scores) remains strictly inside the local network.
- Accelerometer readings are computed locally in real time and never stored or uploaded.
- Language preference is stored only in local `SharedPreferences`.
