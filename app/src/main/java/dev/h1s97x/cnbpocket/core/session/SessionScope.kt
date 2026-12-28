package dev.h1s97x.cnbpocket.core.session

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.store.StoredTokens
import kotlinx.coroutines.flow.StateFlow

/** 由网络层实现：会话身份变化后回收旧客户端与 HTTP 缓存分区。 */
interface ClientInvalidator {
    fun invalidateClients()
}

/**
 * 会话作用域：把「会话状态变更 → 客户端/缓存失效 → 账号数据清理」收敛到同一入口。
 * 所有会改变会话身份的操作都应经由此处，避免调用方遗漏客户端失效或本地数据清理。
 */
class SessionScope(
    val sessions: SessionManager,
    private val clients: ClientInvalidator? = null,
    private val clearAccountData: suspend (hostId: String, username: String?) -> Unit = { _, _ -> },
) {
    val snapshotState: StateFlow<SessionSnapshot?> = sessions.snapshotState

    fun current(): CnbSession? = sessions.current()
    fun snapshot(): SessionSnapshot? = sessions.snapshot()
    fun isCurrent(session: CnbSession): Boolean = sessions.isCurrent(session)
    fun beginLogin(): Long = sessions.beginLogin()
    fun recordUsername(session: CnbSession, username: String): Boolean = sessions.recordUsername(session, username)

    fun activate(host: CnbHost, tokens: StoredTokens, attempt: Long): CnbSession? {
        val session = sessions.activate(host, tokens, attempt) ?: return null
        clients?.invalidateClients()
        return session
    }

    fun invalidate(expected: SessionSnapshot): Boolean {
        if (!sessions.invalidate(expected)) return false
        clients?.invalidateClients()
        return true
    }

    suspend fun signOut(): SessionSnapshot? {
        val ended = sessions.signOut() ?: return null
        clients?.invalidateClients()
        val hostId = ended.session.host.id
        clearAccountData(hostId, ended.tokens.username)
        return ended
    }
}
