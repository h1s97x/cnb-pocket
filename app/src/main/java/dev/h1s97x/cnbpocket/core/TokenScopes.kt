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
        "代码与提交" to setOf("repo-code:r"),
        "提交状态" to setOf("repo-commit-status:r"),
        "构建历史" to setOf("repo-cnb-history:r"),
        "构建状态与阶段日志" to setOf("repo-cnb-trigger:r"),
        "云原生开发" to setOf("repo-cnb-detail:r"),
        "Release 与附件" to setOf("repo-release:r"),
        "仓库设置" to setOf("repo-manage:r"),
        "仓库安全" to setOf("repo-security:r"),
        "NPC" to setOf("repo-npc-start:r"),
        "组织与成员" to setOf("group-manage:r", "group-resource:r"),
        "制品库" to setOf("registry-manage:r", "registry-package:r", "registry-security:r"),
        "任务集" to setOf("mission-manage:r"),
        "邮箱" to setOf("account-email:r"),
    )

    val all: Set<String> = core + features.values.flatten().toSet()

    val labels: Map<String, String> = mapOf(
        "account-profile" to "账号资料",
        "account-engage" to "仓库列表与 Star",
        "account-email" to "邮箱",
        "repo-basic-info" to "仓库信息与热榜",
        "repo-issue" to "Issue",
        "repo-notes" to "Issue / PR 评论",
        "repo-pr" to "Pull request",
        "repo-code" to "代码与提交",
        "repo-commit-status" to "提交状态",
        "repo-cnb-history" to "构建历史",
        "repo-cnb-trigger" to "构建状态与日志",
        "repo-cnb-detail" to "云原生开发",
        "repo-release" to "Release 与附件",
        "repo-manage" to "仓库设置",
        "repo-security" to "仓库安全",
        "repo-npc-start" to "NPC",
        "group-manage" to "组织成员与设置",
        "group-resource" to "组织资源",
        "registry-manage" to "制品库管理",
        "registry-package" to "制品包",
        "registry-security" to "制品安全",
        "mission-manage" to "任务集",
    )
}
