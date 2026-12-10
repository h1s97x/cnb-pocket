package dev.h1s97x.cnbpocket.ui.pull

enum class DiffLineType { CONTEXT, ADD, DELETE }

data class DiffLine(val type: DiffLineType, val text: String)

data class DiffHunk(val header: String, val lines: List<DiffLine>)

/** 只保留 @@ 之后的差异块；补丁头（--- / +++）和 "\ No newline" 行不渲染。 */
fun parsePatch(patch: String): List<DiffHunk> {
    val hunks = mutableListOf<DiffHunk>()
    var header: String? = null
    var lines = mutableListOf<DiffLine>()

    fun flush() {
        header?.let { hunks += DiffHunk(it, lines) }
        header = null
        lines = mutableListOf()
    }

    patch.replace("\r\n", "\n").split('\n').forEach { line ->
        when {
            line.startsWith("@@") -> {
                flush()
                header = line
            }
            header == null || line.startsWith("\\") -> Unit
            line.startsWith("+") -> lines += DiffLine(DiffLineType.ADD, line)
            line.startsWith("-") -> lines += DiffLine(DiffLineType.DELETE, line)
            else -> lines += DiffLine(DiffLineType.CONTEXT, line)
        }
    }
    flush()
    return hunks
}
