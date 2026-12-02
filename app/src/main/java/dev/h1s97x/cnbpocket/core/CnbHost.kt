package dev.h1s97x.cnbpocket.core

/**
 * CNB 实例地址。公有云之外，CNB 有企业/私有化部署，因此 base url 必须可配置。
 *
 * @param apiBase OpenAPI 服务地址，末尾必须带 `/`
 * @param webBase 站点地址，末尾不带 `/`，用于拼 Issue/PR 的分享链接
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
            // 手打公有云地址时归一到 CNB_COOL，否则同一实例会因为 id 不同
            // 而存出两份令牌、设置页也会显示成两个账号。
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
