package dev.h1s97x.cnbpocket.core.session

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CnbSession(val host: CnbHost, val generation: Long)

class SessionManager(
    private val settings: SettingsStore,
    private val tokens: SecureTokenStore,
) {
    private var generation = 0L
    private val _session = MutableStateFlow(restore())

    val session = _session.asStateFlow()

    @Synchronized
    fun current(): CnbSession? = _session.value

    @Synchronized
    fun isCurrent(session: CnbSession): Boolean = _session.value == session

    @Synchronized
    fun activate(host: CnbHost): CnbSession {
        settings.saveHost(host)
        return CnbSession(host, ++generation).also { _session.value = it }
    }

    @Synchronized
    fun invalidate(hostId: String, generation: Long? = null) {
        val current = _session.value ?: return
        if (current.host.id == hostId && (generation == null || current.generation == generation)) {
            this.generation++
            _session.value = null
        }
    }

    private fun restore(): CnbSession? {
        val host = settings.host()
        return if (tokens.session(host.id)?.isUsable == true) CnbSession(host, 0L) else null
    }
}
