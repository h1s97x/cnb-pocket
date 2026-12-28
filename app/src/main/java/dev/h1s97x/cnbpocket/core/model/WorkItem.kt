package dev.h1s97x.cnbpocket.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserInfo(
    @SerialName("username") val username: String = "",
    @SerialName("nickname") val nickname: String = "",
    @SerialName("avatar") val avatar: String? = null,
) {
    val displayName: String get() = nickname.ifBlank { username }
}

@Serializable
data class Label(
    @SerialName("id") val id: String = "",
    @SerialName("name") val name: String,
    @SerialName("color") val color: String? = null,
    @SerialName("description") val description: String? = null,
)

@Serializable
data class Issue(
    @SerialName("number") val number: String,
    @SerialName("title") val title: String,
    @SerialName("state") val state: String,
    @SerialName("body") val body: String? = null,
    @SerialName("author") val author: UserInfo? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("closed_at") val closedAt: String? = null,
    @SerialName("comment_count") val commentCount: Int = 0,
    @SerialName("priority") val priority: String? = null,
    @SerialName("state_reason") val stateReason: String? = null,
    @SerialName("labels") val labels: List<Label> = emptyList(),
    @SerialName("assignees") val assignees: List<UserInfo> = emptyList(),
    /** 只有跨仓库的「我的 Issue」会带所属仓库，仓库内列表为空。 */
    @SerialName("repo") val repo: RepoRef? = null,
)

@Serializable
data class IssueComment(
    @SerialName("id") val id: String,
    @SerialName("body") val body: String,
    @SerialName("author") val author: UserInfo? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class RepoRef(
    @SerialName("id") val id: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("path") val path: String = "",
    @SerialName("web_url") val webUrl: String? = null,
)

@Serializable
data class PullRef(
    @SerialName("ref") val ref: String? = null,
    @SerialName("sha") val sha: String? = null,
    @SerialName("repo") val repo: RepoRef? = null,
)

@Serializable
data class PullReviewer(
    @SerialName("review_state") val reviewState: String? = null,
    @SerialName("user") val user: UserInfo? = null,
)

@Serializable
data class PullRequest(
    @SerialName("number") val number: String,
    @SerialName("title") val title: String,
    @SerialName("state") val state: String,
    @SerialName("body") val body: String? = null,
    @SerialName("author") val author: UserInfo? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("closed_at") val closedAt: String? = null,
    @SerialName("comment_count") val commentCount: Int = 0,
    @SerialName("review_count") val reviewCount: Int = 0,
    @SerialName("head") val head: PullRef? = null,
    @SerialName("base") val base: PullRef? = null,
    @SerialName("mergeable_state") val mergeableState: String? = null,
    @SerialName("blocked_on") val blockedOn: String? = null,
    @SerialName("is_merged") val isMerged: Boolean = false,
    @SerialName("is_force_merged") val isForceMerged: Boolean = false,
    @SerialName("is_wip") val isWip: Boolean = false,
    @SerialName("merged_by") val mergedBy: UserInfo? = null,
    @SerialName("labels") val labels: List<Label> = emptyList(),
    @SerialName("assignees") val assignees: List<UserInfo> = emptyList(),
    @SerialName("reviewers") val reviewers: List<PullReviewer> = emptyList(),
)

@Serializable
data class PullFile(
    @SerialName("filename") val filename: String,
    @SerialName("status") val status: String,
    @SerialName("additions") val additions: Int = 0,
    @SerialName("deletions") val deletions: Int = 0,
    @SerialName("patch") val patch: String? = null,
    @SerialName("sha") val sha: String? = null,
)
