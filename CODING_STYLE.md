# Coding Style

## Kotlin / Compose
- Kotlin + Jetpack Compose（電視模式使用 Compose for TV），遵循官方 Kotlin 命名與格式慣例（4 空格縮排）。
- UI 狀態以 ViewModel + StateFlow 管理；畫面元件保持無狀態，事件向上傳遞。
- 套件名稱 com.cosninja.darts，依功能分包：audio、game、model、network、protocol、sensor、ui。
- 網路協定訊息集中在 protocol 套件，JSON 欄位變更必須同步 docs/protocol.md。

## 文件同步規則
- 功能、協定或隱私行為變更時，同一個 commit 必須同步更新 README.md、docs/ 相關文件與 PRIVACY.md（如適用）。
- README 標題列保留作品入口連結 https://lsteng.github.io/ 。
- 文件不寫版本號或審查狀態。

## 測試
- 計分與協定邏輯需有單元測試；提交前執行 ./gradlew testDebugUnitTest assembleDebug。
