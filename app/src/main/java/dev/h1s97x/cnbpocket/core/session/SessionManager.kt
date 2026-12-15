package dev.h1s97x.cnbpocket.core.session

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import dev.h1s97x.cnbpocket.core.store.StoredTokens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CnbSession(val host: CnbHost, val generation: Long)

class SessionSnapshot internal constructor(
    val session: CnbSession,
    val tokens: StoredTokens,
    val revision: Long,
)

class SessionManager internal constructor(
    initialHost: CnbHost,
    initialTokens: StoredTokens?,
    private val persist: (CnbHost, StoredTokens) -> Unit,
    private val clear: (String) -> Unit,
) {
    constructor(settings: SettingsStore, tokens: SecureTokenStore) : this(
        initialHost = settings.host(),
        initialTokens = tokens.session(settings.host().id),
        persist = { host, stored ->
            tokens.saveTokens(host.id, stored)
            settings.saveHost(host)
        },
        clear = tokens::clear,
    )

    private var generation = 0L
    private var loginAttempt = 0L
    private var active = initialTokens?.takeIf { it.isUsable }?.let {
        SessionSnapshot(CnbSession(initialHost, generation), it, 0L)
    }
    private val _session = MutableStateFlow(active?.session)
    val session = _session.asStateFlow()
    private val _snapshot = MutableStateFlow(active)
    val snapshotState = _snapshot.asStateFlow()

    @Synchronized
    fun current(): CnbSession? = active?.session

    @Synchronized
    fun isCurrent(session: CnbSession): Boolean = active?.session == session

    @Synchronized
    fun snapshot(): SessionSnapshot? = active

    @Synchronized
    fun snapshot(session: CnbSession): SessionSnapshot? = active?.takeIf { it.session == session }

    @Synchronized
    fun beginLogin(): Long = ++loginAttempt

    @Synchronized
    fun activate(host: CnbHost, tokens: StoredTokens, attempt: Long): CnbSession? {
        if (attempt != loginAttempt) return null
        persist(host, tokens)
        loginAttempt++
        val session = CnbSession(host, ++generation)
        active = SessionSnapshot(session, tokens, 0L)
        _snapshot.value = active
        _session.value = session
        return session
    }

    @Synchronized
    fun replaceTokens(expected: SessionSnapshot, tokens: StoredTokens): SessionSnapshot? {
        if (active !== expected) return null
        persist(expected.session.host, tokens)
        return SessionSnapshot(expected.session, tokens, expected.revision + 1).also {
            active = it
            _snapshot.value = it
        }
    }

    @Synchronized
    fun recordUsername(session: CnbSession, username: String): Boolean {
        val current = active?.takeIf { it.session == session } ?: return false
        if (current.tokens.username == username) return true
        val stored = current.tokens.copy(username = username)
        persist(session.host, stored)
        active = SessionSnapshot(session, stored, current.revision + 1)
        _snapshot.value = active
        return true
    }

    @Synchronized
    fun invalidate(expected: SessionSnapshot): Boolean {
        if (active !== expected) return false
        clear(expected.session.host.id)
        active = null
        generation++
        _snapshot.value = null
        _session.value = null
        return true
    }

    @Synchronized
    fun signOut(): SessionSnapshot? {
        loginAttempt++
        val previous = active
        if (previous != null) clear(previous.session.host.id)
        active = null
        generation++
        _snapshot.value = null
        _session.value = null
        return previous
    }
}
