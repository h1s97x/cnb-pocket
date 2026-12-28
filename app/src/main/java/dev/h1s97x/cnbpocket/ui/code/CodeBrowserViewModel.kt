package dev.h1s97x.cnbpocket.ui.code

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.Branch
import dev.h1s97x.cnbpocket.core.model.RepoContent
import dev.h1s97x.cnbpocket.core.model.RepoFile
import dev.h1s97x.cnbpocket.core.model.RepoReadme
import dev.h1s97x.cnbpocket.core.model.TreeEntry
import dev.h1s97x.cnbpocket.core.model.readmeEntry
import dev.h1s97x.cnbpocket.data.repo.DIRECTORY_FILE_REASON
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CodeBrowserUiState(
    val ref: String? = null,
    val branches: UiState<List<Branch>> = UiState.Loading,
    val branchQuery: String = "",
    val branchHasMore: Boolean = false,
    val branchLoadingMore: Boolean = false,
    val branchLoadMoreFailed: Boolean = false,
    val path: String = "",
    val directory: UiState<RepoContent> = UiState.Loading,
    val directoryQuery: String = "",
    val filePath: String? = null,
    val file: UiState<RepoFile>? = null,
    val fileRefreshError: CnbException? = null,
    val readme: UiState<RepoFile>? = null,
)

data class SavedScrollPosition(val index: Int, val offset: Int)

class CodeBrowserViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val repositories: RepoRepository,
    initialReadme: RepoReadme? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(CodeBrowserUiState())
    val state = _state.asStateFlow()
    private val branchRequests = RequestExecutor(viewModelScope)
    private val directoryRequests = RequestExecutor(viewModelScope)
    private val fileRequests = RequestExecutor(viewModelScope)
    private val readmeRequests = RequestExecutor(viewModelScope)
    private var branchQueryJob: Job? = null
    private var branchPage = 1
    private val scrollPositions = mutableMapOf<String, SavedScrollPosition>()

    init {
        loadBranches()
        if (initialReadme == null) {
            loadDirectory("")
        } else {
            _state.update {
                it.copy(directory = UiState.Ready(initialReadme.directory), readme = initialReadme.file?.let { file -> UiState.Ready(file) })
            }
        }
    }

    fun selectRef(ref: String?) {
        val current = _state.value
        if (ref == current.ref) return
        switchRef(ref, current.path, current.filePath)
    }

    fun setBranchQuery(query: String) {
        if (query == _state.value.branchQuery) return
        branchQueryJob?.cancel()
        branchRequests.cancel()
        _state.update {
            it.copy(
                branchQuery = query,
                branches = UiState.Loading,
                branchHasMore = false,
                branchLoadingMore = false,
                branchLoadMoreFailed = false,
            )
        }
        branchQueryJob = viewModelScope.launch {
            delay(BRANCH_SEARCH_DEBOUNCE_MS)
            loadBranches()
        }
    }

    fun retryBranches() {
        branchQueryJob?.cancel()
        loadBranches()
    }

    fun loadMoreBranches() {
        val current = _state.value
        if (current.branchLoadingMore || !current.branchHasMore) return
        if (current.branches !is UiState.Ready) return
        val query = current.branchQuery.trim().ifBlank { null }
        val nextPage = branchPage + 1
        _state.update { it.copy(branchLoadingMore = true, branchLoadMoreFailed = false) }
        branchRequests.execute(
            block = { repositories.branches(session, repoPath, page = nextPage, query = query) },
            onResult = { result ->
                if (query != _state.value.branchQuery.trim().ifBlank { null }) return@execute
                result.fold(
                    onSuccess = { pageItems ->
                        branchPage = nextPage
                        val loaded = (_state.value.branches as? UiState.Ready)?.value.orEmpty()
                        _state.update {
                            it.copy(
                                branches = UiState.Ready((loaded + pageItems).distinctBy { branch -> branch.name }),
                                branchHasMore = pageItems.size >= BRANCH_PAGE_SIZE,
                                branchLoadingMore = false,
                                branchLoadMoreFailed = false,
                            )
                        }
                    },
                    onFailure = {
                        _state.update { it.copy(branchLoadingMore = false, branchLoadMoreFailed = true) }
                    },
                )
            },
        )
    }

    fun setDirectoryQuery(query: String) {
        _state.update { it.copy(directoryQuery = query) }
    }

    fun open(entry: TreeEntry) {
        if (entry.isDirectory) openDirectory(entry.path) else openFile(entry.path)
    }

    /** 面包屑可直接跳到任意祖先目录；当前目录下打开文件时只收起文件，保留目录状态和位置。 */
    fun openDirectory(path: String) {
        val current = _state.value
        if (path == current.path) {
            if (current.filePath != null) closeFile()
            return
        }
        loadDirectory(path)
    }

    fun goRoot() {
        val current = _state.value
        if (current.path.isEmpty()) {
            if (current.filePath != null) closeFile()
            return
        }
        loadDirectory("")
    }

    fun openFile(path: String) {
        val ref = _state.value.ref
        _state.update { it.copy(filePath = path, file = UiState.Loading, fileRefreshError = null) }
        fileRequests.execute(
            block = { repositories.file(session, repoPath, path, ref) },
            onResult = { result -> _state.update { it.copy(file = result.toUiState()) } },
        )
    }

    fun openLink(path: String, isDirectory: Boolean) {
        openLinkInRef(_state.value.ref, path, isDirectory)
    }

    /** Markdown 相对链接的原生跳转入口；目录链接若按文件返回会回退为目录加载。 */
    fun openLinkInRef(ref: String?, path: String, isDirectory: Boolean) {
        val clean = path.trim('/')
        if (isDirectory || clean.isEmpty()) {
            if (ref == _state.value.ref) openDirectory(clean) else switchRef(ref, clean, null)
            return
        }
        val parent = clean.substringBeforeLast('/', "")
        val current = _state.value
        if (ref == current.ref && parent == current.path) {
            val entries = (current.directory as? UiState.Ready)?.value?.entries
            val entry = entries?.firstOrNull { it.path == clean || it.name == clean.substringAfterLast('/') }
            if (entry != null) {
                open(entry)
                return
            }
        }
        switchRef(ref, parent, clean, fallbackDirectory = true)
    }

    fun closeFile() {
        fileRequests.cancel()
        _state.update { it.copy(filePath = null, file = null, fileRefreshError = null) }
    }

    /** 返回 true 表示页面内已消费这次返回。 */
    fun goUp(): Boolean {
        val current = _state.value
        if (current.file != null) {
            closeFile()
            return true
        }
        if (current.path.isEmpty()) return false
        loadDirectory(current.path.substringBeforeLast('/', ""))
        return true
    }

    fun refresh() {
        val current = _state.value
        val filePath = current.filePath
        if (filePath != null) {
            refreshFile(filePath)
        } else {
            branchQueryJob?.cancel()
            loadBranches()
            loadDirectory(current.path)
        }
    }

    fun savedScroll(key: String): SavedScrollPosition? = scrollPositions[key]

    fun saveScroll(key: String, index: Int, offset: Int) {
        scrollPositions[key] = SavedScrollPosition(index, offset)
    }

    private fun switchRef(
        ref: String?,
        path: String,
        filePath: String?,
        fallbackDirectory: Boolean = false,
    ) {
        fileRequests.cancel()
        readmeRequests.cancel()
        directoryRequests.cancel()
        _state.update {
            it.copy(
                ref = ref,
                path = path,
                directory = UiState.Loading,
                directoryQuery = "",
                filePath = filePath,
                file = filePath?.let { UiState.Loading },
                fileRefreshError = null,
                readme = null,
            )
        }
        directoryRequests.execute(
            block = { repositories.contents(session, repoPath, path, ref) },
            onResult = { result ->
                _state.update { it.copy(directory = result.toUiState()) }
                if (path.isEmpty()) {
                    result.getOrNull()?.readmeEntry()?.let { loadReadme(it.path) }
                }
            },
        )
        if (filePath != null) {
            fileRequests.execute(
                block = { repositories.file(session, repoPath, filePath, ref) },
                onResult = { result ->
                    val file = result.getOrNull()
                    if (fallbackDirectory && file != null && file.text == null && file.unsupportedReason == DIRECTORY_FILE_REASON) {
                        loadDirectory(filePath)
                    } else {
                        _state.update { it.copy(file = result.toUiState()) }
                    }
                },
            )
        }
    }

    private fun refreshFile(path: String) {
        val current = _state.value
        val ref = current.ref
        if (current.file !is UiState.Ready) {
            _state.update { it.copy(file = UiState.Loading, fileRefreshError = null) }
        }
        fileRequests.execute(
            block = { repositories.file(session, repoPath, path, ref) },
            onResult = { result ->
                result.fold(
                    onSuccess = { file ->
                        _state.update { it.copy(file = UiState.Ready(file), fileRefreshError = null) }
                    },
                    onFailure = { error ->
                        val failure = error as? CnbException ?: CnbException.Network(error)
                        _state.update { it.copy(fileRefreshError = failure) }
                    },
                )
            },
        )
    }

    private fun loadBranches() {
        val query = _state.value.branchQuery.trim().ifBlank { null }
        branchPage = 1
        _state.update {
            it.copy(
                branches = UiState.Loading,
                branchHasMore = false,
                branchLoadingMore = false,
                branchLoadMoreFailed = false,
            )
        }
        branchRequests.execute(
            block = { repositories.branches(session, repoPath, page = 1, query = query) },
            onResult = { result ->
                if (query != _state.value.branchQuery.trim().ifBlank { null }) return@execute
                _state.update {
                    it.copy(
                        branches = result.toUiState(),
                        branchHasMore = (result.getOrNull()?.size ?: 0) >= BRANCH_PAGE_SIZE,
                    )
                }
            },
        )
    }

    private fun loadDirectory(path: String) {
        val ref = _state.value.ref
        fileRequests.cancel()
        readmeRequests.cancel()
        _state.update {
            it.copy(
                path = path,
                directoryQuery = "",
                filePath = null,
                file = null,
                fileRefreshError = null,
                readme = null,
                directory = UiState.Loading,
            )
        }
        directoryRequests.execute(
            block = { repositories.contents(session, repoPath, path, ref) },
            onResult = { result ->
                _state.update { it.copy(directory = result.toUiState()) }
                if (path.isEmpty()) {
                    result.getOrNull()?.readmeEntry()?.let { loadReadme(it.path) }
                }
            },
        )
    }

    private fun loadReadme(path: String) {
        val ref = _state.value.ref
        _state.update { it.copy(readme = UiState.Loading) }
        readmeRequests.execute(
            block = { repositories.file(session, repoPath, path, ref) },
            onResult = { result -> _state.update { it.copy(readme = result.toUiState()) } },
        )
    }

    companion object {
        const val BRANCH_PAGE_SIZE = 50
        const val BRANCH_SEARCH_DEBOUNCE_MS = 300L
    }
}
