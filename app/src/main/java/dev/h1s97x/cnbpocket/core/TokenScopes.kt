package dev.h1s97x.cnbpocket.core

fun List<String>.grants(requiredScope: String): Boolean {
    val requiredName = requiredScope.substringBefore(':')
    val requiresWrite = requiredScope.substringAfter(':', "r").contains('w')
    return any { granted ->
        val grantedName = granted.substringBefore(':')
        val grantedAccess = granted.substringAfter(':', "r")
        granted == "*" || (
            grantedName == requiredName &&
                (!requiresWrite || grantedAccess.contains('w') || grantedAccess.contains('*'))
            )
    }
}

object TokenScopes {
    val core: Set<String> = setOf(
        "account-profile:r",
        "account-engage:r",
        "repo-basic-info:r",
    )

    val features: Map<String, Set<String>> = linkedMapOf(
        "Issue" to setOf("repo-issue:r"),
        "评论" to setOf("repo-notes:r"),
        "Pull request" to setOf("repo-pr:r"),
        "构建历史" to setOf("repo-cnb-history:r"),
        "构建状态与阶段日志" to setOf("repo-cnb-trigger:r"),
        "Release 与附件" to setOf("repo-release:r"),
    )

    val all: Set<String> = core + features.values.flatten().toSet()

    val labels: Map<String, String> = mapOf(
        "account-profile" to "账号资料",
        "account-engage" to "仓库列表与 Star",
        "repo-basic-info" to "仓库信息与热榜",
        "repo-issue" to "Issue",
        "repo-notes" to "Issue / PR 评论",
        "repo-pr" to "Pull request",
        "repo-cnb-history" to "构建历史",
        "repo-cnb-trigger" to "构建状态与日志",
        "repo-release" to "Release 与附件",
    )
}
