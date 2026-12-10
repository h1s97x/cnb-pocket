package dev.h1s97x.cnbpocket.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PullCommit(
    @SerialName("sha") val sha: String = "",
    @SerialName("author") val author: UserInfo? = null,
    @SerialName("commit") val commit: PullCommitDetail? = null,
)

@Serializable
data class PullCommitDetail(
    @SerialName("message") val message: String? = null,
    @SerialName("author") val author: PullSignature? = null,
)

@Serializable
data class PullSignature(
    @SerialName("name") val name: String? = null,
    @SerialName("date") val date: String? = null,
)

@Serializable
data class CommitStatuses(
    @SerialName("sha") val sha: String = "",
    @SerialName("state") val state: String? = null,
    @SerialName("statuses") val statuses: List<CommitStatus> = emptyList(),
)

@Serializable
data class CommitStatus(
    @SerialName("context") val context: String = "",
    @SerialName("state") val state: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("target_url") val targetUrl: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class PullReview(
    @SerialName("id") val id: String = "",
    @SerialName("body") val body: String? = null,
    @SerialName("state") val state: String? = null,
    @SerialName("author") val author: UserInfo? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class PostPullCommentForm(
    @SerialName("body") val body: String,
    @SerialName("work_mode") val workMode: Boolean = false,
)

/** 行级评论先不接：comments 字段省略，由服务端按空处理。 */
@Serializable
data class PostPullReviewForm(
    @SerialName("event") val event: String,
    @SerialName("body") val body: String? = null,
    @SerialName("work_mode") val workMode: Boolean = false,
)

/** 故意不带 force：绕过分支保护只能在网页端由所有者或管理员操作。 */
@Serializable
data class MergePullForm(
    @SerialName("merge_style") val mergeStyle: String,
)

@Serializable
data class MergePullResult(
    @SerialName("merged") val merged: Boolean = false,
    @SerialName("message") val message: String? = null,
    @SerialName("sha") val sha: String? = null,
)
