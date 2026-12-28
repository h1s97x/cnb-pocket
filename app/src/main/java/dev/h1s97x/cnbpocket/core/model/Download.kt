package dev.h1s97x.cnbpocket.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class DownloadStatus { Running, Completed, Failed, Cancelled }

/** 接口没给校验值或算法不支持时都是未校验，界面不能声称文件安全。 */
@Serializable
enum class Verification { NotProvided, Unsupported, Matched }

@Serializable
data class DownloadTask(
    val id: String,
    val hostId: String,
    val username: String,
    val repoPath: String,
    val releaseId: String,
    val asset: ReleaseAsset,
    val downloaded: Long = 0,
    val total: Long = 0,
    val status: DownloadStatus,
    val error: String? = null,
    val filePath: String? = null,
    val bytes: Long = 0,
    val verification: Verification = Verification.NotProvided,
    val createdAt: Long = 0,
) {
    val assetId: String get() = asset.id.ifBlank { asset.name }
}
