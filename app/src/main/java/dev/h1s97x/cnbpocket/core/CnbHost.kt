package dev.h1s97x.cnbpocket.core

/**
 * CNB 实例地址，支持公有云与企业私有化部署。
 *
 * @param apiBase OpenAPI 地址，必须以 `/` 结尾
 * @param webBase 站点地址，不以 `/` 结尾，用于拼接分享链接
 */
data class CnbHost(
    val id: String,
    val label: String,
    val apiBase: String,
    val webBase: String,
) {
    fun issueUrl(slug: String, number: Int) = "$webBase/$slug/-/issues/$number"

    fun pullUrl(slug: String, number: Int) = "$webBase/$slug/-/pulls/$number"

    companion object {
        val CNB_COOL = CnbHost(
            id = "cnb.cool",
            label = "cnb.cool（公有云）",
            apiBase = "https://api.cnb.cool/",
            webBase = "https://cnb.cool",
        )

        fun custom(apiBase: String, webBase: String): CnbHost {
            val normalizedApi = apiBase.trimEnd('/') + "/"
            val normalizedWeb = webBase.trimEnd('/')
            // 公有云地址归一到 CNB_COOL，避免同一实例生成两份令牌与设置项。
            if (normalizedApi == CNB_COOL.apiBase && normalizedWeb == CNB_COOL.webBase) return CNB_COOL
            return CnbHost(
                id = normalizedApi,
                label = normalizedApi.removePrefix("https://api.").removePrefix("https://"),
                apiBase = normalizedApi,
                webBase = normalizedWeb,
            )
        }
    }
}
