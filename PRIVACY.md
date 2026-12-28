# 隐私说明

CNB Pocket 是 CNB（cnb.cool）的第三方安卓客户端。它只在你自己的设备上保存数据，不做统计、不接广告、不上报崩溃。

## 应用做什么

- 用你的 CNB 令牌代你访问 CNB OpenAPI，页面上的内容全部来自你配置的 CNB 实例。
- 应用自身的 API 请求只发往登录页配置的实例地址（默认 `https://api.cnb.cool/` 与 `https://cnb.cool`），不集成第三方统计、广告或崩溃上报。
- OAuth 授权在系统浏览器里完成，应用不接触你的 CNB 账号密码；APK 内不含 Client Secret。
- README 图片不会自动加载，只显示替代文本与目标域名或仓库内路径占位；普通外部链接只有在你点击后才会交给系统浏览器打开。

## 应用内网页

- 应用内 WebView 只打开 `cnb.cool` 与 `docs.cnb.cool` 的公开 HTTPS 页面；其他 HTTPS 链接需要你确认后交给系统浏览器打开，不安全或不支持的协议会被拦截。
- 应用不向 WebView 注入访问令牌或登录 Cookie。WebView 本身会像浏览器一样加载所访问网页引用的资源（已禁用第三方 Cookie）；离开应用内网页页面时会清除 WebView 的 Cookie 与本地存储，避免残留登录态，清除应用数据或卸载应用时也会一并删除。

## 本机保存的数据

| 数据 | 位置 | 加密 |
|------|------|------|
| 访问令牌、刷新令牌、待完成的 OAuth state、Issue 草稿 | `EncryptedSharedPreferences` | 是（AES256_SIV 键 / AES256_GCM 值） |
| 实例地址、OAuth Client ID | `SharedPreferences` | 否（非敏感配置） |
| 动态已读、关注的仓库、PR 已阅文件、下载记录、最近浏览仓库、阅读位置 | `SharedPreferences` | 否（非敏感，按实例与账号隔离） |
| HTTP 响应缓存 | 应用私有 `cacheDir/http`（按实例分区） | 否（每个实例最多 10 MiB） |
| 下载的 Release 附件 | 应用私有目录（外部文件目录，不足时退回 `filesDir`） | 否 |

导出附件时使用系统文件选择器，应用只往你选定的位置写文件。

## 不做的事

- 只申请 `INTERNET` 权限，不申请存储、位置、通讯录等权限。
- 不集成统计、崩溃上报、广告或推送 SDK。
- 不开启云备份与设备迁移：`allowBackup=false`，`dataExtractionRules` 与 `fullBackupContent` 全量排除。
- 调试构建会打印 HTTP 基本日志（`Authorization` 头已脱敏）；发布构建不打印请求日志。

## 删除数据

- 退出登录会清除本机令牌、当前账号的最近浏览与阅读位置记录，并清空 HTTP 响应缓存；使用 OAuth 时还会尝试撤销 CNB 上的访问令牌与刷新令牌。手动令牌需要到 CNB 的访问令牌设置里自行删除。
- 切换账号时同样会清空旧账号的 HTTP 缓存，避免下一个账号读到上一个账号的缓存响应。
- 「设置 → 下载记录与清理」可删除已下载的文件。
- 清除应用数据或卸载应用会删除全部本机数据（包括 WebView 保存的网页数据）。

## 第三方组件

依赖与字体的许可见 [NOTICE.md](NOTICE.md)，应用内入口在「设置 → 关于与许可」。
