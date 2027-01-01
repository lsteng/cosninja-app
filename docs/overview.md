# CosNinja 專案總覽 / Project Overview

[繁體中文](#繁體中文) | [English](#english)

---

## 繁體中文

### 產品定位
**CosNinja 飛鏢達人（CosNinja Darts Master）**（套件名稱：`com.cosninja.darts`）是一款以單一 Android App 整合多端體驗的體感忍者飛鏢遊戲，將經典雙端飛鏢玩法現代化為 Kotlin + Jetpack Compose 跨裝置應用：
- **客廳雙端體驗**：Android TV 作為大螢幕靶面主機，手機透過區域網路（NSD + WebSocket／TCP）化身無線體感飛鏢控制器，向上甩動並配合加速度計傾角射出飛鏢。
- **完整賽制與電腦 AI**：內建「雙人 6 鏢對戰」以及「301 / 501 倒數歸零賽制」（支援 **單人挑戰 1P**、**單人 vs 電腦 AI（簡單／普通／困難）**、**雙人對戰 1P/2P**）。
- **跨裝置適配與 TV 鎖主機**：Android TV 採硬性主機限定（真人投鏢一律由手機控制器送出、AI 由主機自動投鏢）；手機、平板、Chromebook、桌面與 Google Play Games on PC 開放全部模式，並支援滑鼠與鍵盤操作。
- **即時中英雙語**：預設跟隨系統語系，支援 App 內隨時切換並持久化保存「繁體中文 / English」。

### 支援裝置與模式矩陣
| 裝置類型 | 電視主機（TV Host） | 手機控制器（Phone Controller） | 301 / 501 本機賽場 | 操作方式 |
| --- | --- | --- | --- | --- |
| Android TV | 強制僅限主機 | 停用（不可聚焦，導回主機） | 停用（不可聚焦，導回主機） | 遙控器設定大廳；真人經手機控制器投鏢，AI 自動投鏢 |
| 手機 / 平板 | 開放 | 開放（預設推薦） | 開放 | 觸控滑動、點擊靶面、加速度計仰角瞄準 |
| Chromebook / 桌面 / Google Play Games on PC | 開放 | 開放 | 開放（預設推薦） | 滑鼠點擊／拖曳、鍵盤 `Space` / `Enter` 投鏢 |

### 相關文件導覽（OKF Docs）
- [`docs/architecture.md`](architecture.md)：模組架構、TV 硬限制、AI 高斯落點引擎與 Firebase 整合方式
- [`docs/data-sources.md`](data-sources.md)：本地資料、區域網路通訊、感測器與 Firebase 遙測來源
- [`docs/protocol.md`](protocol.md)：NSD 與 WebSocket／TCP JSON 雙端通訊協定規格
- [`docs/privacy.md`](privacy.md) / [`PRIVACY.md`](../PRIVACY.md)：隱私權政策與資料安全揭露
- [`docs/release.md`](release.md)：CI Secret 注入驗證、建置發布流程與 Play 商店雙語素材清單

---

## English

### Product Summary
**CosNinja Darts Master** (package ID: `com.cosninja.darts`) is a unified multi-mode Android motion darts game built with Kotlin and Jetpack Compose:
- **Living-Room Dual-Screen Play**: Run TV Host on Android TV as the big-screen dartboard while phones connect over LAN (NSD + WebSocket/TCP) as wireless motion dart controllers using upward flings and accelerometer pitch.
- **Game Modes & Computer AI**: Includes Classic **2P 6-Dart Versus** and **301 / 501 Countdown** supporting **Solo (1P)**, **1P vs Computer AI (Easy / Normal / Hard)**, and **2P Versus**.
- **Form-Factor Policy & TV Host Lock**: Android TV is strictly restricted to TV Host mode (human throws always come from Phone Controllers; AI throws automatically on the TV host). Phones, tablets, Chromebooks, desktops, and Google Play Games on PC have unrestricted access to all modes with touch, mouse, and keyboard support.
- **Bilingual Localization**: Follows system language by default with persistent in-app switching between Traditional Chinese (`zh-TW`) and English (`en`).

### Supported Platforms & Mode Matrix
| Device Category | TV Host | Phone Controller | 301 / 501 Local Arena | Controls |
| --- | --- | --- | --- | --- |
| Android TV | Host-only (enforced) | Disabled (non-focusable, redirects to host) | Disabled (non-focusable, redirects to host) | D-pad lobby setup; human throws via Phone Controller, AI throws on TV |
| Phone / Tablet | Allowed | Allowed (Recommended) | Allowed | Touch fling, tap-to-throw, accelerometer vertical aim |
| Chromebook / Desktop / Play Games on PC | Allowed | Allowed | Allowed (Recommended) | Mouse click/drag, keyboard `Space` / `Enter` throw |

### Documentation Index (OKF Docs)
- [`docs/architecture.md`](architecture.md): Module architecture, TV host lock, AI engine, and Firebase integration
- [`docs/data-sources.md`](data-sources.md): Local storage, LAN channels, sensors, and Firebase telemetry sources
- [`docs/protocol.md`](protocol.md): NSD & WebSocket/TCP JSON protocol specification
- [`docs/privacy.md`](privacy.md) / [`PRIVACY.md`](../PRIVACY.md): Privacy policy and Play Data Safety mapping
- [`docs/release.md`](release.md): CI secret injection & verification, release workflow, and Play Store asset inventory
