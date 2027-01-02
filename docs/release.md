# 建置、CI 與發布流程 / Build, CI & Release Guide

[繁體中文](#繁體中文) | [English](#english)

---

## 繁體中文

### 本機建置與 Firebase 方案 B 設定
本專案採用 **Firebase 方案 B**（`google-services.json` 不提交至 GitHub）：
1. Clone 儲存庫後，請先從 Firebase 主控台（專案 `cosninjaapp`，套件 `com.cosninja.darts`）下載 `google-services.json`，放入 `app/google-services.json`。
2. 確認 `.gitignore` 與 `app/.gitignore` 已排除 `google-services.json`，避免金鑰外洩。
3. 執行本機驗證：
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

### GitHub Actions CI（`.github/workflows/android.yml`）
CI 建置步驟：
1. **注入與驗證 Firebase 設定檔**：
   - 讀取 Repository Secret **`GOOGLE_SERVICES_JSON_B64`**（將 `google-services.json` 以 Base64 單行編碼後設定於 GitHub Actions Secrets）。
   - 若 Secret 缺失或為空，工作流程**立即明確失敗並輸出錯誤提示**（絕不靜默略過）。
   - 解碼寫入 `app/google-services.json` 後，輸出檔案 **SHA-256 雜湊值** 供人工核對（嚴禁印出檔案內容或 API key）。
   - 以 Python 腳本驗證 JSON 結構：`project_info.project_id == "cosninjaapp"` 且 `client[].client_info.android_client_info.package_name` 包含 `"com.cosninja.darts"`；不符立即失敗。
2. **產生 Debug Keystore 與執行建置測試**：執行 `./gradlew testDebugUnitTest assembleDebug`。

### 簽章與發布檢查清單
- Release 簽章由環境變數 `KEYSTORE_PATH`、`STORE_PASSWORD`、`KEY_PASSWORD` 注入（`keyAlias = "upload"`）。
- `AndroidManifest.xml` 保持多裝置可選硬體宣告（`leanback`、`touchscreen`、`faketouch`、`wifi`、`accelerometer` 皆為 `required="false"`）、`resizeableActivity="true"`、`LEANBACK_LAUNCHER`、`tv_banner` 與 `com.google.android.gms.permission.AD_ID`。
- 發布前確認 `PRIVACY.md`、`docs/privacy.md` 與商店資料安全表單一致揭露 Firebase Analytics 與 Crashlytics 資料收集項目。

### Play 商店視覺素材清單（`store-assets/`）
涵蓋 `zh-TW` 與 `en-US`；除 Google Play Games 電腦版 Logo（`600 × 400`）為透明背景 sRGBA PNG 外，其餘均為不透明 8-bit sRGB PNG：

| 檔名 | 尺寸（px） | 語系 | 用途 |
| --- | --- | --- | --- |
| `icon-512.png` | `512 × 512` | 共用 | 滿版高解析應用程式圖示 |
| `feature-1024x500.png` / `feature-en-1024x500.png` | `1024 × 500` | `zh-TW` / `en-US` | Play 商店置頂宣傳圖 |
| `phone-01.png` ～ `phone-06.png` / `phone-en-01.png` ～ `phone-en-06.png`（各 6 張） | `1080 × 1920` | `zh-TW` / `en-US` | 手機直向截圖（01 模式選擇、02 301/501 本機賽場、03 電腦對手難度、04 手機控制器、05 計分結算、06 中英切換） |
| `tv-01.png` ～ `tv-06.png` / `tv-en-01.png` ～ `tv-en-06.png`（各 6 張） | `1920 × 1080` | `zh-TW` / `en-US` | Android TV 主機截圖（01 等待連線、02 電腦對手、03 靶面對戰、04 301/501、05 結算、06 模式選擇） |
| `tv-banner-1280x720.png` / `tv-banner-en-1280x720.png` | `1280 × 720` | `zh-TW` / `en-US` | Android TV 橫幅 Banner |
| `desktop-01.png`, `desktop-02.png` / `desktop-en-01.png`, `desktop-en-02.png` | `1920 × 1080` | `zh-TW` / `en-US` | Chromebook / 桌面 / Play Games on PC 截圖 |
| `pc-logo-600x400.png` / `pc-logo-en-600x400.png` | `600 × 400` | `zh-TW` / `en-US` | Google Play Games 電腦版透明背景 Logo（PNG32 RGBA） |
| `pc-feature-1920x1080.png` / `pc-feature-en-1920x1080.png` | `1920 × 1080` | `zh-TW` / `en-US` | Google Play Games on PC 宣傳圖 |

---

## English

### Local Build & Firebase Plan B Setup
This repository follows **Firebase Plan B** (`google-services.json` is excluded from Git):
1. After cloning, obtain `google-services.json` for Firebase project `cosninjaapp` (`com.cosninja.darts`) and place it at `app/google-services.json`.
2. Ensure `.gitignore` and `app/.gitignore` keep `google-services.json` untracked.
3. Run local tests and debug APK build:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

### GitHub Actions CI (`.github/workflows/android.yml`)
1. **Inject & Verify Firebase Config**:
   - Reads Repository Secret **`GOOGLE_SERVICES_JSON_B64`** (Base64-encoded `google-services.json`).
   - Fails fast with an explicit error message if the secret is missing or empty (never silently skipped).
   - Decodes into `app/google-services.json`, prints its **SHA-256 digest** (without printing file contents or API keys), and runs a Python check asserting `project_id == "cosninjaapp"` and `package_name == "com.cosninja.darts"`.
2. **Test & Build**: Generates a CI debug keystore and executes `./gradlew testDebugUnitTest assembleDebug`.

### Release Checklist
- Release signing uses environment variables `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` (`keyAlias = "upload"`).
- Verify `AndroidManifest.xml` keeps optional hardware features (`leanback`, `touchscreen`, `faketouch`, `wifi`, `accelerometer` all `required="false"`), `resizeableActivity="true"`, `LEANBACK_LAUNCHER`, `tv_banner`, and `com.google.android.gms.permission.AD_ID`.
- Keep `PRIVACY.md`, `docs/privacy.md`, and store Data Safety declarations aligned with Firebase Analytics and Crashlytics telemetry.

### Play Store Assets Inventory (`store-assets/`)
All 37 assets cover `zh-TW` and `en-US` (including 6 portrait phone screenshots and 6 widescreen Android TV screenshots per locale): Google Play Games on PC logos (`600 × 400`) are transparent 8-bit sRGBA PNGs, while all other screenshots, banners, feature graphics, and icons are opaque 8-bit sRGB PNGs (see exact dimensions in the table above).
