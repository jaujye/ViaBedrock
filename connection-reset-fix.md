# Connection Reset 錯誤解決方案

## 1. 調整配置設定
編輯 `run/viaproxy.yml`：

```yaml
# 增加連線逾時時間
connect-timeout: 15000  # 從 8000 增加到 15000

# 忽略協議轉換錯誤（臨時解決方案）
ignore-protocol-translation-errors: true

# 抑制客戶端協議錯誤
suppress-client-protocol-errors: true
```

## 2. 檢查伺服器黑名單
如果伺服器可能有反作弊系統，編輯 `run/ViaLoader/viabedrock.yml`：

```yaml
# 禁用伺服器黑名單檢查
disable-server-blacklist: true
```

## 3. 網路診斷
執行以下命令檢查網路連線：

```bash
# 測試伺服器連線
ping jpb.mcfallout.net

# 檢查端口是否開放
telnet jpb.mcfallout.net 19132
```

## 4. 嘗試其他 Bedrock 伺服器
測試其他伺服器以確認是否為特定伺服器問題：

```yaml
# 在 viaproxy.yml 中更改目標伺服器
target-address: play.inpvp.net:19132  # 測試用公開伺服器
```

## 5. 啟用詳細日誌
在程式碼中添加更多日誌以追蹤問題：

```java
// 在 BedrockProtocol.java 中啟用詳細日誌
Via.getManager().getLogger().log(Level.INFO, "Connection details: " + user.getChannel());
```

## 6. 檢查 Xbox Live 驗證
確保 Xbox Live 帳號已正確配置：

```yaml
# 在 viaproxy.yml
proxy-online-mode: true
auth-method: ACCOUNT
minecraft-account-index: 0  # 確保索引正確
```

## 7. 更新依賴
確保所有依賴都是最新版本：

```bash
./gradlew clean build --refresh-dependencies
```

## 8. 臨時解決方案 - 自動重連
如果問題持續，可以實現自動重連機制，在連線斷開時自動重試。

## 推薦順序：
1. 先嘗試調整配置（步驟 1、2）
2. 測試其他伺服器（步驟 4）
3. 檢查網路和驗證（步驟 3、6）
4. 如果問題持續，啟用詳細日誌追蹤（步驟 5）