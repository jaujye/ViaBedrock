# Litematica 協定支援開發指引

## 概述

本文檔分析 Litematica 模組的協定需求，並評估 ViaBedrock 的現有支援狀況，同時提供完整的開發路線圖以實現 Litematica 相容性。

## Litematica 模組簡介

Litematica 是一個強大的客戶端藍圖模組，主要功能包括：
- 藍圖貼上與區域複製
- 精確的創造模式建築工具
- 高級方塊放置功能（Easy Place）
- 與伺服器端模組的整合（Carpet、Servux、PCA）

## 協定需求分析

### 核心協定需求

#### 1. 方塊放置系統
- **精確方塊放置**：支援正確的方向和屬性
- **方塊狀態同步**：處理複雜方塊的屬性資料
- **批量操作**：高效的多方塊放置機制

#### 2. 指令執行系統
- **個別方塊指令**：`/setblock` 用於單一方塊放置
- **批量填充指令**：`/fill` 用於大區域操作
- **複製指令**：`/clone` 用於區域複製
- **指令權限檢查**：確保使用者有適當權限

#### 3. 伺服器模組整合
- **Carpet 模組檢測**：透過 `carpet:hello` 封包
- **Servux 協定**：V3 版本用於直接藍圖操作
- **PCA 擴展**：背包資料同步功能

### 協定版本與相容性

#### Easy Place 協定版本
- **版本 2**：支援所有方塊旋轉和方向（需要 Carpet Extra）
- **版本 3**：支援所有方塊旋轉和方向（需要 Litemoretica）
- **自動模式**：根據伺服器能力自動選擇協定版本
- **僅半磚模式**：降級相容性模式

## ViaBedrock 現況評估

### ✅ 已實現功能

#### 1. 指令系統 (`ChatPackets.java`)
```java
// 位置：src/main/java/net/raphimc/viabedrock/protocol/packet/ChatPackets.java:275-276
protocol.registerServerbound(ServerboundPackets1_21_6.CHAT_COMMAND, ServerboundBedrockPackets.COMMAND_REQUEST, CHAT_COMMAND_HANDLER);
```
- 完整的指令處理和轉譯
- 指令補全和建議系統
- Brigadier 參數解析整合

#### 2. 自訂封包支援 (`PlayPackets.java`)
```java
// 位置：src/main/java/net/raphimc/viabedrock/protocol/packet/PlayPackets.java:78
protocol.registerServerbound(ServerboundPackets1_21_6.CUSTOM_PAYLOAD, null, MultiStatePackets.CUSTOM_PAYLOAD_HANDLER);
```
- `CUSTOM_PAYLOAD` 封包處理
- 插件訊息基礎設施

#### 3. 容器操作 (`ItemStackRequestTranslator.java`)
```java
// 位置：src/main/java/net/raphimc/viabedrock/protocol/util/ItemStackRequestTranslator.java
- 完整的 ItemStackRequest 系統
- Bedrock ↔ Java 槽位映射
- Take/Place/Swap/Drop 操作支援
```

### ❌ 缺失的關鍵功能

#### 1. Carpet 協定支援
- **缺失**：`carpet:hello` 封包檢測
- **影響**：無法自動協定版本切換
- **位置**：需要新增至 `CustomPayloadHandler`

#### 2. 精確方塊放置協定
- **缺失**：協定版本 2 & 3 支援
- **影響**：無法處理方塊方向資料
- **位置**：需要擴展 `ClientPlayerPackets.java`

#### 3. Servux 整合
- **缺失**：V3 協定支援
- **影響**：無法進行伺服器端藍圖操作
- **位置**：需要新增專用封包處理器

#### 4. 配方放置協定
- **缺失**：`ServerboundPlaceRecipe` 實現
- **現況**：僅基本合成確認
- **位置**：`ItemStackRequestTranslator.java:181-195`

## 開發路線圖

### 🔴 階段一：基礎協定支援（高優先級）

#### 1.1 Carpet 協定檢測
**目標**：實現 `carpet:hello` 封包處理

**實現位置**：
```
src/main/java/net/raphimc/viabedrock/protocol/packet/MultiStatePackets.java
```

**開發任務**：
- [ ] 新增 Carpet 協定檢測處理器
- [ ] 實現協定版本自動切換邏輯
- [ ] 新增 `CarpetProtocolStorage` 儲存類別

**程式碼架構**：
```java
public class CarpetProtocolStorage extends StorableObject {
    private boolean carpetDetected = false;
    private int protocolVersion = 0;
    // 協定版本管理邏輯
}
```

#### 1.2 增強方塊放置協定
**目標**：實現精確方塊放置

**實現位置**：
```
src/main/java/net/raphimc/viabedrock/protocol/packet/ClientPlayerPackets.java
```

**開發任務**：
- [ ] 擴展 `USE_ITEM_ON` 封包處理
- [ ] 新增方塊方向資料解析
- [ ] 實現協定版本 2/3 支援

#### 1.3 配方封包支援
**目標**：完成 `ServerboundPlaceRecipe` 實現

**實現位置**：
```
src/main/java/net/raphimc/viabedrock/protocol/util/ItemStackRequestTranslator.java
```

**開發任務**：
- [ ] 完善 `translateCraftRecipeAction` 方法
- [ ] 實現配方網路 ID 轉換
- [ ] 新增配方快取機制

### 🟡 階段二：進階功能支援（中優先級）

#### 2.1 Servux V3 協定整合
**目標**：支援直接藍圖操作

**實現位置**：
```
src/main/java/net/raphimc/viabedrock/protocol/packet/ServuxPackets.java (新檔案)
```

**開發任務**：
- [ ] 新增 Servux 封包處理器
- [ ] 實現藍圖資料同步
- [ ] 支援實體資料同步

#### 2.2 進階方塊屬性處理
**目標**：增強方塊狀態同步

**實現位置**：
```
src/main/java/net/raphimc/viabedrock/protocol/rewriter/BlockStateRewriter.java
```

**開發任務**：
- [ ] 擴展方塊屬性映射
- [ ] 實現複雜方塊狀態轉換
- [ ] 新增方塊資料驗證

#### 2.3 自訂封包擴展
**目標**：Litematica 專用封包處理

**實現位置**：
```
src/main/java/net/raphimc/viabedrock/protocol/packet/LitematicaPackets.java (新檔案)
```

**開發任務**：
- [ ] 新增 Litematica 專用協定處理
- [ ] 實現自訂封包路由
- [ ] 建立協定相容性檢查

### 🟢 階段三：最佳化與進階功能（低優先級）

#### 3.1 PCA 協定支援
**目標**：背包資料同步

**開發任務**：
- [ ] 實現 `pcaSyncProtocol` 支援
- [ ] 新增背包資料序列化
- [ ] 支援藍圖中的物品資料

#### 3.2 效能最佳化
**目標**：提升批量操作效能

**開發任務**：
- [ ] 最佳化指令批次處理
- [ ] 實現非同步操作支援
- [ ] 新增操作進度回饋

## 實現指引原則

### 程式碼組織原則

#### 1. 模組化設計
- 每個協定功能獨立實現
- 使用介面定義協定契約
- 保持向後相容性

#### 2. 錯誤處理
```java
// 統一的錯誤處理模式
try {
    // 協定操作
} catch (Exception e) {
    ViaBedrock.getPlatform().getLogger().log(Level.WARNING,
        "Litematica protocol error: " + e.getMessage(), e);
    return false;
}
```

#### 3. 設定管理
```java
// 在 GameSessionStorage 中新增 Litematica 設定
public class GameSessionStorage {
    private boolean litematicaEnabled = false;
    private int easyPlaceProtocolVersion = 0;
    // 其他設定...
}
```

### 測試策略

#### 1. 單元測試
- 測試個別協定封包解析
- 驗證方塊狀態轉換
- 檢查指令轉譯正確性

#### 2. 整合測試
- 測試與 Carpet 模組的整合
- 驗證 Servux 協定相容性
- 測試完整的藍圖操作流程

#### 3. 相容性測試
- 測試不同版本的 Litematica
- 驗證各種伺服器環境
- 確保降級相容性

### 開發優先順序指引

#### 🔴 立即開始（第 1-2 週）
1. Carpet 協定檢測實現
2. 基本方塊放置協定

#### 🟡 短期目標（第 3-6 週）
1. 完整 Easy Place 支援
2. Servux 基礎整合
3. 配方系統完善

#### 🟢 長期目標（第 7+ 週）
1. PCA 協定完整支援
2. 效能最佳化
3. 進階功能實現

## 參考資料

### 相關檔案位置
- 指令處理：`src/main/java/net/raphimc/viabedrock/protocol/packet/ChatPackets.java`
- 方塊互動：`src/main/java/net/raphimc/viabedrock/protocol/packet/ClientPlayerPackets.java`
- 容器操作：`src/main/java/net/raphimc/viabedrock/protocol/util/ItemStackRequestTranslator.java`
- 自訂封包：`src/main/java/net/raphimc/viabedrock/protocol/packet/PlayPackets.java`

### 外部資源
- [Litematica GitHub](https://github.com/maruohon/litematica)
- [Carpet 模組文檔](https://github.com/gnembon/fabric-carpet/wiki)
- [Servux 協定規範](https://github.com/maruohon/servux)

## 結論

ViaBedrock 目前具備約 40-50% 的 Litematica 協定支援基礎。透過本開發指引的分階段實現，可以達到完整的 Litematica 相容性，為使用者提供完整的藍圖模組體驗。

建議從高優先級功能開始實現，確保基本功能穩定後再進行進階功能開發。