# 隐私说明

CNB Pocket 是 CNB（cnb.cool）的第三方安卓客户端。它只在你自己的设备上保存数据，不做统计、不接广告、不上报崩溃。

## 应用做什么

- 用你的 CNB 令牌代你访问 CNB OpenAPI，页面上的内容全部来自你配置的 CNB 实例。
- 网络请求只发往登录页配置的实例地址（默认 `https://api.cnb.cool/` 与 `https://cnb.cool`），不向任何第三方服务器发请求。
- OAuth 授权在系统浏览器里完成，应用不接触你的 CNB 账号密码；APK 内不含 Client Secret。

## 本机保存的数据

| 数据 | 位置 | 加密 |
|------|------|------|
| 访问令牌、刷新令牌、待完成的授权 state | `EncryptedSharedPreferences` | 是（AES256_SIV 键 / AES256_GCM 值） |
| 实例地址、OAuth Client ID | `SharedPreferences` | 否（非敏感配置） |
| 动态已读、关注的仓库、Issue 草稿、PR 已读文件、下载记录 | `SharedPreferences` | 否 |
| 下载的 Release 附件 | 应用私有目录（外部文件目录，不足时退回 `filesDir`） | 否 |

导出附件时使用系统文件选择器，应用只往你选定的位置写文件。

## 不做的事

- 只申请 `INTERNET` 权限，不申请存储、位置、通讯录等权限。
- 不集成统计、崩溃上报、广告或推送 SDK。
- 不开启云备份与设备迁移：`allowBackup=false`，`dataExtractionRules` 与 `fullBackupContent` 全量排除。
- 调试构建会打印 HTTP 基本日志（`Authorization` 头已脱敏）；发布构建不打印请求日志。

## 删除数据

- 退出登录会清除本机令牌；使用 OAuth 时还会尝试撤销 CNB 上的访问令牌与刷新令牌。手动令牌需要到 CNB 的访问令牌设置里自行删除。
- 「设置 → 下载记录与清理」可删除已下载的文件。
- 卸载应用会删除全部本机数据。

## 第三方组件

依赖与字体的许可见 [NOTICE.md](NOTICE.md)，应用内入口在「设置 → 关于与许可」。
