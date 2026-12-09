package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.RankLanguageList
import dev.h1s97x.cnbpocket.data.model.RankResult
import dev.h1s97x.cnbpocket.data.model.RepoCard

/** M0 只读数据源：我的仓库 + 热榜。Issue/PR/流水线在 M1~M3 接入。 */
class FeedRepository(
    private val clients: CnbClientFactory,
) {

    suspend fun myRepos(
        session: CnbSession,
        page: Int = 1,
        pageSize: Int = 30,
        search: String? = null,
    ): List<RepoCard> = cnbCall { clients.api(session.host, session).myRepos(page = page, pageSize = pageSize, search = search) }

    suspend fun rank(
        session: CnbSession,
        period: RankPeriod,
        topN: Int = 30,
        language: String? = null,
    ): RankResult = cnbCall {
        val api = clients.api(session.host, session)
        when (period) {
            RankPeriod.DAILY -> api.rankDaily(topN = topN, language = language)
            RankPeriod.WEEKLY -> api.rankWeekly(topN = topN, language = language)
        }
    }

    suspend fun rankLanguages(session: CnbSession): RankLanguageList =
        cnbCall { clients.api(session.host, session).rankLanguages() }

    enum class RankPeriod { DAILY, WEEKLY }
}
