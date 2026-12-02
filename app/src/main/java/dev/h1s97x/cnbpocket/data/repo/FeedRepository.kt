package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import dev.h1s97x.cnbpocket.data.model.RankLanguageList
import dev.h1s97x.cnbpocket.data.model.RankResult
import dev.h1s97x.cnbpocket.data.model.RepoCard

/** M0 只读数据源：我的仓库 + 热榜。Issue/PR/流水线在 M1~M3 接入。 */
class FeedRepository(
    private val settings: SettingsStore,
    private val clients: CnbClientFactory,
) {

    private val api get() = clients.api(settings.host())

    suspend fun myRepos(page: Int = 1, pageSize: Int = 30, search: String? = null): List<RepoCard> =
        cnbCall { api.myRepos(page = page, pageSize = pageSize, search = search) }

    suspend fun rank(period: RankPeriod, topN: Int = 30, language: String? = null): RankResult =
        cnbCall {
            when (period) {
                RankPeriod.DAILY -> api.rankDaily(topN = topN, language = language)
                RankPeriod.WEEKLY -> api.rankWeekly(topN = topN, language = language)
            }
        }

    suspend fun rankLanguages(): RankLanguageList = cnbCall { api.rankLanguages() }

    enum class RankPeriod { DAILY, WEEKLY }
}
