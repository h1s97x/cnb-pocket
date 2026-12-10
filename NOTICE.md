# 第三方组件与许可

本项目自身代码的许可尚未决定。以下是随 APK 分发的第三方组件。

## 运行时依赖（Apache License 2.0）

| 组件 | 版本 | 用途 |
|------|------|------|
| AndroidX core-ktx | 1.19.1 | 基础扩展 |
| AndroidX activity-compose | 1.13.0 | Compose 入口 |
| AndroidX lifecycle（runtime-ktx / runtime-compose / viewmodel-compose） | 2.11.1 | 生命周期与 ViewModel |
| Jetpack Compose BOM（ui / ui-graphics / ui-tooling-preview / material3 / material-icons-core） | 2026.11.01 | 界面 |
| AndroidX navigation-compose | 2.10.2 | 导航 |
| AndroidX security-crypto | 1.1.0 | 令牌加密存储 |
| Kotlin 标准库 | 2.4.10 | 语言运行时 |
| kotlinx-coroutines | 1.11.0 | 异步 |
| kotlinx-serialization-json | 1.13.0 | JSON |
| Retrofit | 2.11.0 | HTTP 客户端 |
| retrofit2-kotlinx-serialization-converter | 1.0.0 | Retrofit 与 kotlinx-serialization 桥接 |
| OkHttp / logging-interceptor | 4.12.0 | HTTP 传输与调试日志 |
| Okio | 3.6.0 | OkHttp 的 IO 依赖 |
| Error Prone annotations | 2.36.0 | 编译期注解 |

Apache-2.0 全文：`app/src/main/assets/licenses/Apache-2.0.txt`。

## 字体（SIL Open Font License 1.1）

| 字体 | 版权 | 许可文本 |
|------|------|----------|
| Nunito | The Nunito Project Authors | `app/src/main/assets/licenses/OFL-Nunito.txt` |
| Geist Mono | The Geist Project Authors | `app/src/main/assets/licenses/OFL-Geist.txt` |

## 仅测试使用（不进入 APK）

- JUnit 4.13.2 — Eclipse Public License 1.0

## 仅构建期使用（不进入 APK）

- Android Gradle Plugin 9.1.0、Kotlin Gradle Plugin 2.4.10 — Apache-2.0

## 视觉参考

界面风格参考 `komi-store/komi-store`（Apache-2.0）的 Classic 主题，只借鉴配色、圆角与字体搭配，未复制其代码与 Logo。
