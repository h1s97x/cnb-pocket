# TODO

## OAuth / OIDC 授权端到端
- [x] OIDC 本地接入：discovery、PKCE S256、`state`/`nonce`、RS256 `id_token` 与 JWKS 校验，相关单元测试通过（未用真实 Client ID 验证）
- [x] 核查 CNB「OIDC 接入」真实机制：`/.well-known/openid-configuration` 属于 OAuth/OIDC 授权服务器；公开文档的 OIDC 免密集成仅是流水线 `POST /{repo}/-/id_token`（仅流水线 token，不能用于移动端用户登录）；未提供自助/动态 OIDC 客户端登记
- [ ] `cnb/feedback#5701` 已关闭，管理员回复「暂不开放 OAuth 授权申请，后续建议使用 OIDC 接入」但没有给出申请入口与所需信息；需向平台确认：面向第三方移动应用的 OIDC 客户端如何登记（入口/审核流程）、是否签发公共 `client_id`、允许的回调 URI（是否支持 `cnbpocket://oauth/callback`）、可申请 scope 与 API 权限映射、是否需要应用官网/Logo 等材料
- [ ] 拿到 Client ID 后执行 `-PcnbOAuthClientId=<id>` 重打 APK，完成授权、刷新、撤销的端到端验证；确认 `openid offline_access` 与实际权限范围是否符合预期
- [ ] 若 CNB 不接受自定义 scheme，调整 Manifest intent-filter 与 `OAuthCallbackParser`
- [ ] 若平台只开放流水线 OIDC 而不开放第三方客户端登记，保持访问令牌为默认登录方式，并继续寻找平台认可的免手动复制令牌方案

## 真机走查与问题修复
- [ ] 用补齐核心 scope（`account-profile:r`、`account-engage:r`、`repo-basic-info:r`）的令牌复测登录、仓库、探索（403 引导已改进于 `cbfb0d9`）
- [ ] 逐页真机走查：首页、仓库详情、代码浏览、Issue/PR、构建、Release 下载、动态、账号与授权、云原生开发环境、组织与平台、管理页；按 trace 修复问题
- [ ] 复核深浅色、大字号、无障碍标签与返回栈

## 签名与发布
- [ ] 配置发布签名密钥与 Release 通道（当前仅 Debug APK 已签名，Release APK 未签名）
- [x] README 状态与登录说明已同步到 OIDC 接入后的当前实现

## CI 与质量门禁
- [ ] `main` 分支保护已生效（required status checks + 1 人评审 + PR 推送 + 禁止强推/删除）；`required_commit_signatures` 服务端未生效，GPG 状态由 CNB 平台原生显示
- [ ] 可选：接入 `testing:coverage` 覆盖率徽章、SCA/SBOM 安全扫描、成功构建上传 Debug APK 附件

## API 能力对齐
- [ ] 官方 283 个 operation 已全量生成到 `api/generated/`；已接入账号、云原生开发、Issue/PR 标签指派与创建 PR、提交记录与状态、最新 Release、构建触发/停止、组织/成员/制品库/任务集、额度/安全/Runner/搜索/活跃日历、后台管理写入
- [ ] 剩余低频管理能力的原生界面按功能闭环逐项补齐（知识库问答、NPC 调用记录、徽章读取、贡献者趋势、分支保护编辑等）
