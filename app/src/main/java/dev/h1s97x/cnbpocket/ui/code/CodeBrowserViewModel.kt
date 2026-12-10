package dev.h1s97x.cnbpocket.ui.code

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.Branch
import dev.h1s97x.cnbpocket.data.model.RepoContent
import dev.h1s97x.cnbpocket.data.model.RepoFile
import dev.h1s97x.cnbpocket.data.model.TreeEntry
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CodeBrowserUiState(
    val ref: String? = null,
    val branches: UiState<List<Branch>> = UiState.Loading,
    val path: String = "",
    val directory: UiState<RepoContent> = UiState.Loading,
    val filePath: String? = null,
    val file: UiState<RepoFile>? = null,
    val readme: UiState<RepoFile>? = null,
)

class CodeBrowserViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val repositories: RepoRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CodeBrowserUiState())
    val state = _state.asStateFlow()
    private val branchRequests = RequestExecutor(viewModelScope)
    private val directoryRequests = RequestExecutor(viewModelScope)
    private val fileRequests = RequestExecutor(viewModelScope)
    private val readmeRequests = RequestExecutor(viewModelScope)

    init {
        loadBranches()
        loadDirectory("")
    }

    fun selectRef(ref: String?) {
        if (ref == _state.value.ref) return
        _state.update { it.copy(ref = ref) }
        loadDirectory("")
    }

    fun open(entry: TreeEntry) {
        if (entry.isDirectory) loadDirectory(entry.path) else openFile(entry.path)
    }

    fun openFile(path: String) {
        val ref = _state.value.ref
        _state.update { it.copy(filePath = path, file = UiState.Loading) }
        fileRequests.execute(
            block = { repositories.file(session, repoPath, path, ref) },
            onResult = { result -> _state.update { it.copy(file = result.toUiState()) } },
        )
    }

    fun closeFile() {
        fileRequests.cancel()
        _state.update { it.copy(filePath = null, file = null) }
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
        loadBranches()
        loadDirectory(_state.value.path)
    }

    private fun loadBranches() {
        branchRequests.execute(
            block = { repositories.branches(session, repoPath) },
            onResult = { result -> _state.update { it.copy(branches = result.toUiState()) } },
        )
    }

    private fun loadDirectory(path: String) {
        val ref = _state.value.ref
        _state.update { it.copy(path = path, filePath = null, file = null, readme = null, directory = UiState.Loading) }
        directoryRequests.execute(
            block = { repositories.contents(session, repoPath, path, ref) },
            onResult = { result ->
                _state.update { it.copy(directory = result.toUiState()) }
                if (path.isEmpty()) {
                    result.getOrNull()?.entries
                        ?.firstOrNull { !it.isDirectory && it.name.startsWith("README", ignoreCase = true) }
                        ?.let { loadReadme(it.path) }
                }
            },
        )
    }

    private fun loadReadme(path: String) {
        val ref = _state.value.ref
        readmeRequests.execute(
            block = { repositories.file(session, repoPath, path, ref) },
            onResult = { result -> _state.update { it.copy(readme = result.toUiState()) } },
        )
    }
}
