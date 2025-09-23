  1. 獨立代理伺服器（ViaProxy） - 推薦

  # 編譯專案並執行 ViaProxy
  ./gradlew runViaProxy

  2. 手動編譯執行

  # 編譯專案
  ./gradlew build

  # JAR 檔案會生成在 build/libs/ 目錄
  # 可下載最新的 ViaProxy 開發版本並載入此模組

  3. 作為 Fabric 模組使用

  - 下載 ViaFabricPlus 開發版本
  - 將 ViaBedrock 作為依賴載入

  ⚠️ 注意事項

  - 專案仍在早期開發階段，不建議日常使用
  - 許多功能尚未實現（如物品欄、方塊破壞/放置等）
  - 需要 Java 17 或更高版本
  - 支援資源包轉換時會啟動 HTTP 伺服器（預設設定）

  🔧 配置選項

  專案使用 ViaBedrockConfig 管理配置，包含：
  - 資源包轉換設定
  - HTTP 伺服器主機與端口設定
  - 其他協議相關配置