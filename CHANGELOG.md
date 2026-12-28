# Changelog

## Unreleased

### Added
- 登录流程按 OIDC 准备：读取 discovery 文档并校验端点，授权请求带 PKCE S256、`nonce` 与 `state`，换取令牌后强制校验 RS256 `id_token`（JWKS、`iss`、`sub`、`aud`/`azp`、`exp`、`nonce`）。
- 新增 OIDC 身份令牌校验与 PKCE 回归测试。

### Changed
- CNB 当前暂不开放第三方 OAuth 应用登记；未注入 Client ID 时，登录页直接展示访问令牌登录并说明原因，不再把唯一可用的登录方式折叠在“高级方式”里。
- README 与 TODO 同步 CNB 平台登录现状：文档中的“OIDC 免密集成”为流水线身份令牌，不能替代移动端用户登录；当前默认使用访问令牌。
- 仓库远端地址更新为 `https://cnb.cool/h1s97x/apps/cnb-pocket.git`。
