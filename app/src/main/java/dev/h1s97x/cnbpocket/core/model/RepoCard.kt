package dev.h1s97x.cnbpocket.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RepoCard(
    @SerialName("path") val path: String,
    @SerialName("name") val name: String,
    @SerialName("description") val description: String? = null,
    @SerialName("language") val language: String? = null,
    @SerialName("topics") val topics: String? = null,
    @SerialName("license") val license: String? = null,
    @SerialName("star_count") val starCount: Int = 0,
    @SerialName("fork_count") val forkCount: Int = 0,
    @SerialName("open_issue_count") val openIssueCount: Int = 0,
    @SerialName("open_pull_request_count") val openPullRequestCount: Int = 0,
    @SerialName("visibility_level") val visibilityLevel: String? = null,
    @SerialName("web_url") val webUrl: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("last_update_username") val lastUpdateUsername: String? = null,
    @SerialName("last_updated_at") val lastUpdatedAt: NullTime? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("stared") val stared: Boolean = false,
    @SerialName("pinned") val pinned: Boolean = false,
    @SerialName("increase_star") val increaseStar: Int? = null,
    @SerialName("increase_fork") val increaseFork: Int? = null,
) {
    val isPrivate: Boolean get() = visibilityLevel == "Private" || visibilityLevel == "Secret"

    val ownerSegment: String get() = path.substringBeforeLast('/', path)

    val nameSegment: String get() = path.substringAfterLast('/', name)
}

@Serializable
data class RankResult(
    @SerialName("rank_list") val rankList: List<RepoCard> = emptyList(),
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class RankLanguageList(
    @SerialName("language") val languages: List<String> = emptyList(),
    @SerialName("date") val date: String? = null,
    @SerialName("rank_type") val rankType: String? = null,
)
