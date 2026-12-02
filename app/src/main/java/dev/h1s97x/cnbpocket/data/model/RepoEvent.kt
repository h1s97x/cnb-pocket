package dev.h1s97x.cnbpocket.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RepoEvent(
    @SerialName("id") val id: Long,
    @SerialName("type") val type: String,
    @SerialName("actor") val actor: EventActor,
    @SerialName("repo") val repo: EventRepo,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("action") val action: String? = null,
    @SerialName("issue") val issue: EventIssue? = null,
    @SerialName("comment") val comment: EventComment? = null,
    @SerialName("pull_request") val pullRequest: EventPullRequest? = null,
    @SerialName("number") val number: Long? = null,
    @SerialName("ref") val ref: String? = null,
    @SerialName("ref_type") val refType: String? = null,
    @SerialName("head") val head: String? = null,
    @SerialName("before") val before: String? = null,
    @SerialName("distinct_size") val distinctSize: Int? = null,
    @SerialName("commits") val commits: List<EventCommit> = emptyList(),
    @SerialName("release") val release: EventRelease? = null,
) {
    val key: String get() = "$type:$id"
}

@Serializable
data class EventActor(
    @SerialName("id") val id: Long = 0,
    @SerialName("username") val username: String = "",
    @SerialName("nickname") val nickname: String = "",
    @SerialName("url") val url: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
) {
    val displayName: String get() = nickname.ifBlank { username }
}

@Serializable
data class EventRepo(
    @SerialName("id") val id: Long = 0,
    @SerialName("path") val path: String,
    @SerialName("url") val url: String? = null,
)

@Serializable
data class EventIssue(
    @SerialName("id") val id: Long = 0,
    @SerialName("number") val number: Long,
    @SerialName("state") val state: String = "",
    @SerialName("title") val title: String,
    @SerialName("body") val body: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
)

@Serializable
data class EventComment(
    @SerialName("id") val id: Long = 0,
    @SerialName("body") val body: String,
    @SerialName("user") val user: EventActor? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
)

@Serializable
data class EventPullRequest(
    @SerialName("id") val id: Long = 0,
    @SerialName("number") val number: Long,
    @SerialName("state") val state: String = "",
    @SerialName("title") val title: String,
    @SerialName("body") val body: String? = null,
    @SerialName("user") val user: EventActor? = null,
    @SerialName("merged_at") val mergedAt: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
)

@Serializable
data class EventCommit(
    @SerialName("sha") val sha: String,
    @SerialName("message") val message: String,
    @SerialName("distinct") val distinct: Boolean = true,
)

@Serializable
data class EventRelease(
    @SerialName("id") val id: Long = 0,
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("body") val body: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
)

enum class EventTargetKind { REPO, ISSUE, PULL }

data class EventTarget(
    val kind: EventTargetKind,
    val repoPath: String,
    val number: String? = null,
)

fun RepoEvent.target(): EventTarget? = when (type) {
    "IssueEvent", "IssueCommentEvent" -> issue?.let {
        EventTarget(EventTargetKind.ISSUE, repo.path, it.number.toString())
    }

    "PullRequestEvent", "PullRequestReviewEvent", "PullRequestReviewCommentEvent" -> {
        val pullNumber = pullRequest?.number?.toString() ?: number?.toString()
        pullNumber?.let { EventTarget(EventTargetKind.PULL, repo.path, it) }
    }

    else -> EventTarget(EventTargetKind.REPO, repo.path)
}
