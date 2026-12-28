package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.RankLanguageList
import dev.h1s97x.cnbpocket.core.model.RankResult
import dev.h1s97x.cnbpocket.core.model.RepoCard

/** M0 只读数据源：我的仓库 + 热榜。Issue/PR/流水线在 M1~M3 接入。 */
class FeedRepository(
    private val clients: CnbClientFactory,
) {

    suspend fun myRepos(
        session: CnbSession,
        page: Int = 1,
        pageSize: Int = 30,
        search: String? = null,
        role: String = "Owner",
        orderBy: String = "last_updated_at",
        desc: Boolean = true,
    ): List<RepoCard> = cnbCall {
        clients.api(session).myRepos(
            page = page,
            pageSize = pageSize,
            search = search,
            role = role,
            orderBy = orderBy,
            desc = desc,
        )
    }

    suspend fun starredRepos(
        session: CnbSession,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<RepoCard> = cnbCall { clients.api(session).starredRepos(page = page, pageSize = pageSize) }

    suspend fun rank(
        session: CnbSession,
        period: RankPeriod,
        topN: Int = 30,
        language: String? = null,
    ): RankResult = cnbCall {
        val api = clients.api(session)
        when (period) {
            RankPeriod.DAILY -> api.rankDaily(topN = topN, language = language)
            RankPeriod.WEEKLY -> api.rankWeekly(topN = topN, language = language)
        }
    }

    suspend fun rankLanguages(
        session: CnbSession,
        period: RankPeriod = RankPeriod.DAILY,
    ): RankLanguageList = cnbCall {
        clients.api(session).rankLanguages(rankType = period.name.lowercase())
    }

    enum class RankPeriod { DAILY, WEEKLY }
}
