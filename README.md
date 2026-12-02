# CNB Pocket

CNB（cnb.cool）的第三方安卓客户端。参考 GitHub 移动端的信息架构，做成「自己的仓库 + 社区热榜 + Issue/PR + 流水线」的手机端入口。

**当前状态：M0 骨架、M1 只读功能与 M1.5 动态页已写完，debug、release（R8）构建、8 个单元测试与 `lintDebug` 均通过。** 已接入仓库详情、Issue/评论、PR/diff、构建历史与阶段日志；动态页按小时聚合最近活跃仓库的 Issue/PR/评论/评审事件，并保存本地已读状态。尚未完成模拟器/真机界面验证，也未使用真实令牌验证接口。debug APK 约 16 MB，未签名的 release APK 约 2 MB。

---

## 1. 目录结构

```
app/src/main/java/dev/h1s97x/cnbpocket/
├── CnbApp.kt                  Application + AppContainer（手写 DI，M0 不上 Hilt）
├── MainActivity.kt             Compose 入口
├── core/
│   ├── CnbHost.kt              实例地址（公有云 / 企业私有化），base url 可配置
│   ├── json/CnbJson.kt         kotlinx-serialization 配置（忽略未知字段）
│   ├── net/CnbApi.kt           M0 + M1 + M1.5 用到的 19 个端点
│   ├── net/CnbClientFactory.kt 按实例缓存 Retrofit + OkHttp 磁盘缓存
│   ├── net/AuthInterceptor.kt  每次请求实时读令牌注入 Bearer
│   ├── net/ApiCall.kt          cnbCall：切 IO 线程 + HTTP 错误翻译
│   ├── net/CnbException.kt     面向用户可行动的异常（带 trace_id / 缺失 scope）
│   └── store/                  SettingsStore / SecureTokenStore / ActivityReadStore
├── data/
│   ├── model/                  Api / User / RepoCard / WorkItem / Build / RepoEvent
│   └── repo/                   Auth / Feed / Repo / Activity Repository
└── ui/
    ├── UiState.kt              Loading / Failed / Ready 三态
    ├── nav/AppNavHost.kt       login → home → repository → work/build
    ├── components/             AsyncContent、RepoCardItem、详情共用组件
    ├── login/                  粘贴访问令牌登录
    ├── home/                   我的仓库 / 热榜 两个 Tab
    ├── repository/             原生仓库详情与功能入口
    ├── work/                   Issue / PR 列表、详情、评论与 diff
    ├── build/                  构建历史、流水线状态与阶段日志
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

## 3. 为什么登录方式是「粘贴令牌」

- CNB 的 OpenAPI **所有端点都要带 token**，公开仓库榜单也一样（不带就 401 `errcode:16`）→ **没有游客模式**，首屏必须登录。
- OAuth 应用登记要 CNB 官方审核，文档里也没出现 PKCE。
- 所以 M0 走 `个人设置 → 访问令牌` 粘贴的路子，但接口收在 `AuthRepository` 里，之后接 OAuth 只改这一层，UI 不动。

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

生成全量接口客户端（加 Issue/PR/流水线接口时优先用这个，别手抄）：

```bash
npx @openapitools/openapi-generator-cli generate \
  -i https://api.cnb.cool/swagger.json \
  -g kotlin --library jvm-retrofit2 \
  -o build/cnb-api --additional-properties=serializationLibrary=kotlinx
```

## 5. 复用结论（不重复造轮子）

- **没有可直接照搬的工程**：成熟的 GitHub 安卓客户端（OpenHub、FastHub、Gitling、GitRehub、MyGitHub）几乎都是 **GPL-3.0**，fork 之后要开源整个衍生代码；而且它们的业务层全是 GitHub 语义（PR review、Checks、Notifications），搬到 CNB 改写的量不小于新写。
- **UI 风格 donor：`komi-store/komi-store`（Apache-2.0，社区活跃）**。本项目参考它当前 main 的 Classic 主题：深色 tonal 表面、16dp 卡片、胶囊分段控件、Nunito + Geist Mono 字体；只借鉴视觉系统，不复制 Logo 和业务代码。
- **合法代码 donor**：`slapperwan/gh4a`（Apache-2.0，仍在维护）。要参考实现细节（如 Issue 编辑、Markdown 渲染、图片选择）从它这里抄，许可干净。
- **字体**：Nunito / Geist Mono 均为 OFL-1.1，字体放在 `app/src/main/res/font/`，许可文本放在 `app/src/main/assets/licenses/`。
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
| M4 | Releases 浏览与资产下载、制品库、后台同步/系统通知 | 待做 |
| M5 | 公开化：签名、release 通道、隐私说明、可选 OAuth | 待做 |

自用阶段的判断标准：M1+M2 用一周不用回网页，就可以考虑放出来。

## 7. 签名与发布

`release` 构建开了 `minify` + `shrinkResources`，**签名未配置**（`app/build.gradle.kts` 里留了注释）。自用直接装 debug 包即可；要分发先本地生成 keystore 并把密钥放进 `~/.gradle/gradle.properties`，不要提交进仓库。

## 8. 已知待办

- 已有权限判断单元测试，但登录后的首页、仓库、Issue/PR、构建与动态页仍需在模拟器/真机上走查。
- 启动界面与图标尚未制作生产版本。
- `security-crypto` 的 `MasterKey` / `EncryptedSharedPreferences` 已标记弃用，当前仍可用；后续评估迁移方案。
- ETag / 条件请求是否真的免配额、CNB 实际限流阈值：都还没实测（需要用户授权后拿真实令牌验证）。
