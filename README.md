# CNB Pocket

CNB（cnb.cool）的第三方安卓客户端。参考 GitHub 移动端的信息架构，做成「自己的仓库 + 社区热榜 + Issue/PR + 流水线」的手机端入口。

**当前状态：M0 骨架、M1 只读功能、M1.5 动态页与 M4 的 Releases 只读功能已写完；浏览器 OAuth 已按 OIDC 准备（discovery、PKCE S256、nonce、RS256 id_token 与 JWKS 校验），但 CNB 目前暂不开放第三方 OAuth 应用登记，默认使用访问令牌登录，浏览器授权仅在构建注入 Client ID 后显示。会话所有权、请求取消与最新请求优先已统一；debug、release（R8）构建与 `lintDebug` 均通过（debug APK 约 15.5 MB，未签名的 release APK 约 2.2 MB）。** 已接入仓库详情、Issue/评论、PR/diff、构建历史与阶段日志、Releases 与附件下载；动态页按小时聚合最近活跃仓库的 Issue/PR/评论/评审事件，并保存本地已读状态。发布准备里不依赖签名与 OAuth 的部分已完成：自适应图标、启动页、深浅色、大字号适配、无障碍标签、隐私说明与第三方许可。OAuth 端到端仍需 CNB 审核登记的 Client ID；模拟器/真机界面验证尚未完成。手动令牌已在真机上发现并修复仓库时间解析、路径编码、榜单参数与权限提示问题，但修复后的界面尚未重新走查。

---

## 1. 目录结构

```
app/src/main/java/dev/h1s97x/cnbpocket/
├── CnbApp.kt                  Application + AppContainer（手写 DI，M0 不上 Hilt）
├── MainActivity.kt             Compose 入口
├── api/generated/              由 swagger.json 生成的传输层（34 个 API 接口 + 337 个 DTO）
├── core/
│   ├── CnbHost.kt              实例地址（公有云 / 企业私有化），base url 可配置
│   ├── json/CnbJson.kt         kotlinx-serialization 配置（忽略未知字段）
│   ├── net/CnbApi.kt           手写的 OpenAPI 端点
│   ├── net/CnbClientFactory.kt 按实例 + 会话代次缓存 Retrofit，退出/切换时回收旧客户端
│   ├── net/AuthInterceptor.kt  每次请求实时读令牌注入 Bearer
│   ├── net/OAuthAuthenticator.kt 401 时刷新 OAuth 令牌并重试一次
│   ├── oauth/                  浏览器授权、回调校验、刷新与撤销
│   ├── session/                SessionManager：当前实例、会话代次与失效
│   ├── net/ApiCall.kt          cnbCall：切 IO 线程 + HTTP 错误翻译
│   ├── net/CnbException.kt     面向用户可行动的异常（带 trace_id / 缺失 scope）
│   ├── model/                  Api / User / RepoCard / WorkItem / Build / Release / RepoEvent（DTO 与 core/net 契约同层）
│   └── store/                  SettingsStore / SecureTokenStore / ActivityReadStore
├── data/
│   └── repo/                   Auth / Feed / Repo / Activity / ReleaseAssetDownloader
└── ui/
    ├── UiState.kt              Loading / Failed / Ready 三态
    ├── RequestExecutor.kt      取消旧请求，只让最新请求写回 UI
    ├── nav/AppNavHost.kt       按会话代次重建 login → home → repository → work/build/release
    ├── components/             AsyncContent、RepoCardItem、详情共用组件
    ├── login/                  浏览器 OAuth 优先，手动令牌备用
    ├── home/                   我的仓库 / 热榜 两个 Tab
    ├── repository/             原生仓库详情与功能入口
    ├── work/                   Issue / PR 列表、详情、评论与 diff
    ├── build/                  构建历史、流水线状态与阶段日志
    ├── release/                Release 列表、详情与附件下载
    ├── settings/               账号、实例、令牌尾 4 位、授权范围、退出登录
    └── activity/               动态聚合、未读筛选、本地已读与原生详情跳转
```

## 2. 环境准备

```bash
# 1) 装命令行工具后补齐 SDK 组件（需要联网；包路径以 sdkmanager --list 为准）
export ANDROID_HOME="$LOCALAPPDATA/Android/Sdk"
sdkmanager --install "platform-tools" "platforms;android-37.0" "build-tools;36.0.0"

# 2) 构建
./gradlew :app:assembleDebug        # Windows: gradlew.bat :app:assembleDebug
./gradlew :app:installDebug         # 连着设备时直接装
```

已钉住的版本（`gradle/libs.versions.toml`）：AGP 9.1.0 / Kotlin 2.4.10 / Gradle 9.3.1 / compileSdk 37 / targetSdk 36 / minSdk 26 / JVM 17。AGP 9.1 官方测试到 compileSdk 36.1，使用 SDK 37 会提示不受支持警告，不影响当前构建。为兼容外部 Kotlin Android 插件，项目保留 `android.newDsl=false` 与 `android.builtInKotlin=false`。

## 3. 登录：访问令牌为当前默认，浏览器 OIDC 授权已就绪但受平台登记限制

- CNB 的 OpenAPI **所有端点都要带 token**，公开仓库榜单也一样（不带就 401 `errcode:16`）→ 没有游客模式，首屏使用已登录会话或进入公开项目的免登录只读入口。
- **平台现状**：`cnb/feedback#5701` 已关闭，管理员回复「暂不开放 OAuth 授权申请，后续建议使用 OIDC 接入」。公开文档里与用户登录相关的只有 OAuth 2.0 应用登记流程（仍需运营管理员审核）；CNB 的 `/.well-known/openid-configuration` 能访问，但没有提供自助 OIDC 客户端登记或动态注册入口。文档中的「OIDC 免密集成」是**流水线身份令牌**（`POST /{repo}/-/id_token`，仅流水线 token 可换取，用于云厂商/自有服务换短期凭证），不是用户登录，移动端无法用它换取用户访问权限。
- 因此当前版本**默认展示访问令牌登录**：在 CNB「个人设置 → 访问令牌」创建令牌后粘贴到应用；令牌加密保存在本机。浏览器授权按钮只在构建时通过 `-PcnbOAuthClientId=<id>` 注入（或同实例授权成功后记住）合法公共 Client ID 后出现。
- 浏览器 OAuth 代码已按 OIDC 准备待用：授权前读取 `${webBase}/.well-known/openid-configuration` 并校验 issuer 与端点；授权请求带 256 位随机 `state`、`nonce` 与 PKCE `code_challenge`（S256）。
- 回调会校验 scheme、host、path、state 后立即消费待授权记录，再用 `code_verifier` 换取 token；必须返回 `id_token`，并按 JWKS 校验 RS256 签名、`iss`、`sub`、`aud`/`azp`、`exp` 与 `nonce`，校验失败不会激活会话。
- 使用公共客户端认证方式 `none`，**APK 内不包含 Client Secret**；协议 scope 为 `openid offline_access`，实际 API 权限由 CNB 应用登记的授权范围决定（待真实 Client ID 验证）。
- 访问令牌有效期 8 小时，刷新令牌 180 天；接口返回 401 时自动刷新并重试一次。刷新与撤销端点来自 discovery，退出登录会尝试撤销访问令牌和刷新令牌。
- 目前尚未拿到 CNB 的 OIDC 客户端登记入口或 Client ID；在此之前访问令牌是唯一可用登录方式，**不需要用户填写 Client ID**。

会话与请求生命周期由 `SessionManager` 和 `RequestExecutor` 统一管理：Repository 方法显式接收 `CnbSession`，导航按会话代次重建，退出或切换账号会取消旧请求；OAuth 刷新只有在会话和令牌版本都未变化时才写回，避免旧账号令牌覆盖新账号。

当前只读功能所需的权限如下，均可只授予 `r`；`rw` 同样满足读权限，不需要 `repo-code`：

| 范围 | 用途 |
|------|------|
| `account-profile:r` | 登录校验与账号信息 |
| `account-engage:r` | 我的仓库、Star 仓库 |
| `repo-basic-info:r` | 仓库详情与热榜 |
| `repo-issue:r` | Issue 列表与详情 |
| `repo-notes:r` | Issue / PR 评论 |
| `repo-pr:r` | PR 列表、详情与文件 |
| `repo-cnb-history:r` | 构建历史 |
| `repo-cnb-trigger:r` | 构建状态与阶段日志 |
| `repo-release:r` | Release 列表、详情与附件 |

设置页按核心功能与可选功能分别提示缺失范围；`TokenScopesTest` 覆盖 `rw` 满足 `r`、通配符和范围不混淆等情况。

令牌存放：`EncryptedSharedPreferences`（AES256_SIV 键 / AES256_GCM 值），`allowBackup=false`，并通过 `dataExtractionRules` / `fullBackupContent` 同时排除 Android 12+ 的云备份、设备迁移及旧版备份，日志拦截器 `redactHeader("Authorization")`。

## 4. CNB API 事实速查（写代码时会踩的坑）

| 事项 | 结论 |
|------|------|
| OpenAPI 规格 | `https://api.cnb.cool/swagger.json`，实测 203 paths / 273 operations |
| 认证 | `Authorization: Bearer <token>`，`Accept: application/json` |
| 游客 | 不支持，全部接口需 token |
| 错误体 | `{ "errcode": 16, "errmsg": "..." }`（**不是** GitHub 的 `{message}`） |
| 排障 | 响应头 `X-Trace-Id`，报障时带上 |
| 分页 | `page` + `page_size`（后端 clamp 到 10..100），**没有 cursor** |
| 403 | 多为令牌没勾对应 scope（38 种细粒度范围，形如 `repo-code:r`） |
| Go `NullTime` | 仓库列表实际返回字符串，详情返回 `{"time":"...","valid":true}` 对象；`NullTimeSerializer` 同时兼容两种及空值 |
| 可见性 | `Private` / `Public` / `Secret` |
| 通知 | **没有** notifications/inbox/未读接口；M1.5 已用 `/events/{repo}/-/{date}` 做本地动态聚合与已读状态，按小时查询，按日查询有一天滞后 |
| 搜索 | 只有 `/search/public-repos`、`/search/npc`，Issue/PR 不能全局搜 |
| 私有化 | 存在企业实例（如 `cnb.woa.com`）→ 实例地址必须可配 |
| OIDC | `/.well-known/openid-configuration` 可访问，但仅用于已登记 OAuth/OIDC 客户端；流水线 `id_token` 走 `POST /{repo}/-/id_token`（仅流水线 token），不能用于移动端用户登录 |
| Release 附件 | `browser_download_url` 用于浏览器，`url` 用于带 Bearer 的程序化下载；旧响应可能拼成 `brower_download_url`，客户端兼容 |
| 附件落盘 | 下载前校验 URL 与当前 API 实例同源；流式写入应用私有外部目录，通过 FileProvider 授予临时读取权限，不申请存储权限 |

传输层由 `swagger.json` 生成，覆盖官方全部 283 个 operation；运行 `./scripts/generate-api.sh` 重新生成。生成物位于 `api/generated/`，认证、错误翻译、缓存等业务语义保留在 `core/net`，通过 `CnbClientFactory.generatedApi(session, service)` 复用会话客户端。

## 5. 复用结论（不重复造轮子）

- **没有可直接照搬的工程**：成熟的 GitHub 安卓客户端（OpenHub、FastHub、Gitling、GitRehub、MyGitHub）几乎都是 **GPL-3.0**，fork 之后要开源整个衍生代码；而且它们的业务层全是 GitHub 语义（PR review、Checks、Notifications），搬到 CNB 改写的量不小于新写。
- **UI 风格 donor：`komi-store/komi-store`（Apache-2.0，社区活跃）**。本项目参考它当前 main 的 Classic 主题：深色 tonal 表面、16dp 卡片、胶囊分段控件、Nunito + Geist Mono 字体；只借鉴视觉系统，不复制 Logo 和业务代码。
- **合法代码 donor**：`slapperwan/gh4a`（Apache-2.0，仍在维护）。要参考实现细节（如 Issue 编辑、Markdown 渲染、图片选择）从它这里抄，许可干净。
- **字体**：Nunito / Geist Mono 均为 OFL-1.1，字体放在 `app/src/main/res/font/`，许可文本放在 `app/src/main/assets/licenses/`；依赖的 Apache-2.0 全文也一并打包。
- **只作结构参考**（MIT）：`gitpoint/git-point`、`neutron42-jp/github-mobile-maxxing`、`oustery/GitYou`。
- **库级复用**：Retrofit + kotlinx-serialization converter + OkHttp + Compose Material3 + security-crypto，全是标准件，M0 已全部接上。
- 刻意没上：Paging3、Coil、Hilt —— M0 用不到，等列表真的长了再引入。

## 6. 路线图

| 阶段 | 内容 | 状态 |
|------|------|------|
| M0 | 骨架：登录、我的仓库、热榜、设置 | debug 构建通过，待界面验证 |
| M1 | 仓库详情 + Issue 列表/详情/评论 | debug 构建通过，待界面与真实令牌验证 |
| M2 | PR 列表/详情/diff 预览 + 合并 | 只读部分 debug 构建通过，合并待做 |
| M3 | 流水线（`.cnb.yml` 状态、`/build/logs`、stage 日志） | 只读部分 debug 构建通过，待真实令牌验证 |
| M1.5 | 动态/通知：按小时聚合仓库事件、本地已读、跳转原生详情 | debug 构建通过，待界面与真实令牌验证 |
| M4 | Releases 浏览与附件下载、制品库、后台同步/系统通知 | Releases 只读与附件下载 debug 构建通过，待真机验证；其余待做 |
| M5 | 公开化：签名、release 通道、隐私说明、后台同步 | 隐私说明与第三方许可已完成；签名与 release 通道待做，OIDC 本地接入已完成，OAuth 待 CNB 提供可用的 Client ID 登记渠道后实测 |

自用阶段的判断标准：M1+M2 用一周不用回网页，就可以考虑放出来。

## 7. 签名与发布

`release` 构建开了 `minify` + `shrinkResources`，**签名未配置**（`app/build.gradle.kts` 里留了注释）。自用直接装 debug 包即可；要分发先本地生成 keystore 并把密钥放进 `~/.gradle/gradle.properties`，不要提交进仓库。

## 8. 已知待办

- 已有权限判断、时间解析、OAuth 与 Release 附件单元测试，但登录后的首页、仓库、Issue/PR、构建、Releases 与动态页仍需在模拟器/真机上走查。
- OAuth 尚需 CNB 开放并审核通过公共应用 Client ID 才能完成真实授权、刷新与撤销的端到端验证；`openid offline_access` scope 与 CNB 返回的权限范围也待实测确认。当前平台暂停受理 OAuth 应用申请，管理员建议的 OIDC 接入尚未提供第三方客户端登记方式。
- 已按 OIDC 加入 PKCE S256、nonce 与 `id_token` 签名校验；自定义 scheme 回调是否被 CNB 接受仍待审核确认，公开前应优先评估 Android App Links 或 `private_key_jwt` 客户端认证。
- 图标、启动页、深浅色、大字号与无障碍标签只做了构建级验证，没有在真机或模拟器上看过实际效果。
- `security-crypto` 的 `MasterKey` / `EncryptedSharedPreferences` 已标记弃用，当前仍可用；后续评估迁移方案。
- ETag / 条件请求是否真的免配额、CNB 实际限流阈值：都还没实测（需要用户授权后拿真实令牌验证）。

## 9. 隐私与许可

- 隐私说明：[PRIVACY.md](PRIVACY.md)；第三方组件与许可：[NOTICE.md](NOTICE.md)。应用内入口在「设置 → 关于与许可」，许可全文随 APK 打包在 `app/src/main/assets/licenses/`。
- 本项目自身代码的许可尚未决定，公开前需要先定下来。
