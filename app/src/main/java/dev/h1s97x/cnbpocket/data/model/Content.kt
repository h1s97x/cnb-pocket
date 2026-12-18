package dev.h1s97x.cnbpocket.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TreeEntry(
    @SerialName("name") val name: String = "",
    @SerialName("path") val path: String = "",
    @SerialName("sha") val sha: String = "",
    @SerialName("type") val type: String = "",
) {
    val isDirectory: Boolean get() = type == "tree"
}

/** `git/contents` 的原始响应：目录给 entries，文件给 base64 的 content。 */
@Serializable
data class RepoContent(
    @SerialName("type") val type: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("path") val path: String = "",
    @SerialName("sha") val sha: String = "",
    @SerialName("size") val size: Long = 0,
    @SerialName("encoding") val encoding: String? = null,
    @SerialName("content") val content: String? = null,
    @SerialName("entries") val entries: List<TreeEntry> = emptyList(),
    @SerialName("lfs_size") val lfsSize: Long? = null,
) {
    val isDirectory: Boolean get() = type == "tree"
}

@Serializable
data class Branch(
    @SerialName("name") val name: String = "",
    @SerialName("locked") val locked: Boolean = false,
    @SerialName("protected") val isProtected: Boolean = false,
)

/** 解码后的文件预览：text 为 null 时看 unsupportedReason。 */
data class RepoFile(
    val path: String,
    val size: Long,
    val text: String?,
    val truncated: Boolean = false,
    val unsupportedReason: String? = null,
)

data class RepoReadme(
    val directory: RepoContent,
    val file: RepoFile?,
)

fun RepoContent.readmeEntry(): TreeEntry? = entries
    .filter { !it.isDirectory && it.name.substringBefore('.').equals("README", ignoreCase = true) }
    .sortedWith(compareBy<TreeEntry> {
        when (it.name.lowercase()) {
            "readme.md" -> 0
            "readme.markdown" -> 1
            "readme" -> 2
            "readme.txt" -> 3
            else -> 4
        }
    }.thenBy { it.name.lowercase() })
    .firstOrNull()

@Serializable
data class PostIssueForm(
    @SerialName("title") val title: String,
    @SerialName("body") val body: String? = null,
)

/** 部分更新：null 字段不会被编码，CNB 只改给出的字段。 */
@Serializable
data class PatchIssueForm(
    @SerialName("title") val title: String? = null,
    @SerialName("body") val body: String? = null,
    @SerialName("state") val state: String? = null,
    @SerialName("state_reason") val stateReason: String? = null,
)

@Serializable
data class PostIssueCommentForm(
    @SerialName("body") val body: String,
)

@Serializable
data class PatchIssueCommentForm(
    @SerialName("body") val body: String,
)
