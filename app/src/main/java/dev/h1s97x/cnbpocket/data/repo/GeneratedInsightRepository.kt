package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.api.generated.apis.ActivitiesApi
import dev.h1s97x.cnbpocket.api.generated.apis.ChargeApi
import dev.h1s97x.cnbpocket.api.generated.apis.RunnersApi
import dev.h1s97x.cnbpocket.api.generated.apis.SearchApi
import dev.h1s97x.cnbpocket.api.generated.apis.SecurityApi
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession

class GeneratedInsightRepository(private val clients: CnbClientFactory) {
    suspend fun quota(session: CnbSession, slug: String): List<String> = cnbCall {
        val api = clients.generatedApi(session, ChargeApi::class.java)
        val quota = api.getQuota(slug)
        val used = api.getVolume(slug)
        listOf(
            "CI 已用/额度：${used.ciInSec ?: 0} / ${quota.ciInSec?.total ?: "不限"} 秒",
            "云原生开发已用/额度：${used.devInSec ?: 0} / ${quota.devInSec?.total ?: "不限"} 秒",
            "存储已用/额度：${used.gitInByte ?: 0} / ${quota.gitInByte?.total ?: "不限"} 字节",
        )
    }

    suspend fun security(session: CnbSession, repo: String): List<String> = cnbCall {
        val overview = clients.generatedApi(session, SecurityApi::class.java).getRepoSecurityOverview(repo)
        listOf(
            "敏感信息高危：${overview.codeSensitive?.highCount ?: 0}",
            "严重/高危漏洞：${overview.codeVulnerability?.criticalVulOpenCnt ?: 0} / ${overview.codeVulnerability?.highVulOpenCnt ?: 0}",
            "高风险 License：${overview.codeLicense?.highRiskCnt ?: 0}",
        )
    }

    suspend fun runners(session: CnbSession, slug: String): List<String> = cnbCall {
        clients.generatedApi(session, RunnersApi::class.java).listRunners(slug, pageSize = 50)
            .items.orEmpty().map { "${it.name ?: it.hostname.orEmpty()} · ${it.os.orEmpty()} · 活跃=${it.isActive == true}" }
    }

    suspend fun searchPublic(session: CnbSession, key: String): List<String> = cnbCall {
        clients.generatedApi(session, SearchApi::class.java).listPublicRepos(key = key, topN = 20)
            .mapNotNull { it.path ?: it.name }
    }

    suspend fun calendar(session: CnbSession, username: String): List<String> = cnbCall {
        clients.generatedApi(session, ActivitiesApi::class.java).getUserCalendar(username)
            .toSortedMap().map { (date, value) ->
                "$date · 提交 ${value.commitCount ?: 0} · Issue ${value.issuesCount ?: 0} · PR ${value.prCount ?: 0}"
            }.takeLast(30)
    }
}
