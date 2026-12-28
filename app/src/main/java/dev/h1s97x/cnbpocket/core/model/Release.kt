package dev.h1s97x.cnbpocket.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReleaseAuthor(
    @SerialName("username") val username: String? = null,
    @SerialName("nickname") val nickname: String? = null,
) {
    val displayName: String get() = nickname?.takeIf { it.isNotBlank() } ?: username.orEmpty()
}

@Serializable
data class ReleaseAsset(
    @SerialName("id") val id: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("content_type") val contentType: String? = null,
    @SerialName("size") val size: Long = 0,
    @SerialName("browser_download_url") val browserDownloadUrl: String? = null,
    @SerialName("brower_download_url") val legacyBrowserDownloadUrl: String? = null,
    @SerialName("url") val url: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("hash_algo") val hashAlgo: String? = null,
    @SerialName("hash_value") val hashValue: String? = null,
) {
    val browserUrl: String? get() = browserDownloadUrl ?: legacyBrowserDownloadUrl
    val mimeType: String
        get() = contentType?.takeIf { it.contains('/') && !it.contains('\n') && !it.contains('\r') }
            ?: "application/octet-stream"
}

@Serializable
data class Release(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String? = null,
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("tag_commitish") val tagCommitish: String? = null,
    @SerialName("body") val body: String? = null,
    @SerialName("draft") val draft: Boolean = false,
    @SerialName("prerelease") val prerelease: Boolean = false,
    @SerialName("is_latest") val isLatest: Boolean = false,
    @SerialName("author") val author: ReleaseAuthor? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("assets") val assets: List<ReleaseAsset> = emptyList(),
) {
    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: tagName
}
