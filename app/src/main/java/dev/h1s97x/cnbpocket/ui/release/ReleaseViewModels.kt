package dev.h1s97x.cnbpocket.ui.release

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.Release
import dev.h1s97x.cnbpocket.data.model.ReleaseAsset
import dev.h1s97x.cnbpocket.data.repo.ReleaseAssetDownloader
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ReleaseListUiState(
    val releases: UiState<List<Release>> = UiState.Loading,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val loadMoreError: String? = null,
)

class ReleaseListViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ReleaseListUiState())
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)
    private var page = 1

    init {
        refresh()
    }

    fun refresh() {
        page = 1
        _state.update { ReleaseListUiState() }
        requests.execute(
            block = { repositories.releases(session, repoPath, 1, PAGE_SIZE) },
            onResult = { result ->
                _state.update {
                    it.copy(
                        releases = result.toUiState(),
                        hasMore = result.getOrNull()?.size == PAGE_SIZE,
                    )
                }
            },
        )
    }

    fun loadMore() {
        val current = _state.value
        if (current.loadingMore || !current.hasMore || current.releases !is UiState.Ready) return
        val nextPage = page + 1
        _state.update { it.copy(loadingMore = true, loadMoreError = null) }
        requests.execute(
            block = { repositories.releases(session, repoPath, nextPage, PAGE_SIZE) },
            onResult = { result ->
                _state.update { state ->
                    val existing = (state.releases as? UiState.Ready)?.value.orEmpty()
                    state.copy(
                        releases = result.fold(
                            onSuccess = { UiState.Ready(existing + it) },
                            onFailure = { UiState.Ready(existing) },
                        ),
                        hasMore = if (result.isSuccess) result.getOrNull()?.size == PAGE_SIZE else state.hasMore,
                        loadingMore = false,
                        loadMoreError = result.exceptionOrNull()?.let(::errorMessage),
                    )
                }
                if (result.isSuccess) page = nextPage
            },
        )
    }

    private fun errorMessage(error: Throwable): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"

    private companion object {
        const val PAGE_SIZE = 30
    }
}

data class OpenedReleaseAsset(val uri: Uri, val mimeType: String)

data class ReleaseDetailUiState(
    val release: UiState<Release> = UiState.Loading,
    val downloadingAssetId: String? = null,
    val failedAsset: ReleaseAsset? = null,
    val downloadError: CnbException? = null,
    val openedAsset: OpenedReleaseAsset? = null,
)

class ReleaseDetailViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val releaseId: String,
    private val repositories: RepoRepository,
    private val downloader: ReleaseAssetDownloader,
) : ViewModel() {
    private val _state = MutableStateFlow(ReleaseDetailUiState())
    val state = _state.asStateFlow()
    private val releaseRequests = RequestExecutor(viewModelScope)
    private val downloadRequests = RequestExecutor(viewModelScope)

    init {
        refresh()
    }

    fun refresh() {
        _state.update { it.copy(release = UiState.Loading) }
        releaseRequests.execute(
            block = { repositories.release(session, repoPath, releaseId) },
            onResult = { result -> _state.update { it.copy(release = result.toUiState()) } },
        )
    }

    fun download(asset: ReleaseAsset) {
        if (_state.value.downloadingAssetId != null) return
        _state.update {
            it.copy(
                downloadingAssetId = asset.id.ifBlank { asset.name },
                failedAsset = null,
                downloadError = null,
            )
        }
        downloadRequests.execute(
            block = { downloader.download(session, repoPath, asset) },
            onResult = { result ->
                _state.update { state ->
                    result.fold(
                        onSuccess = {
                            state.copy(
                                downloadingAssetId = null,
                                openedAsset = OpenedReleaseAsset(downloader.uri(it), asset.mimeType),
                            )
                        },
                        onFailure = {
                            state.copy(
                                downloadingAssetId = null,
                                failedAsset = asset,
                                downloadError = it as? CnbException
                                    ?: CnbException.InvalidInput(it.message ?: "附件下载失败"),
                            )
                        },
                    )
                }
            },
        )
    }

    fun onFileOpened() {
        _state.update { it.copy(openedAsset = null) }
    }

    fun clearDownloadError() {
        _state.update { it.copy(failedAsset = null, downloadError = null) }
    }
}
