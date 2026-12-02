package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import dev.h1s97x.cnbpocket.data.model.CnbUser
import dev.h1s97x.cnbpocket.data.model.TokenInfo

/**
 * 现在只有「访问令牌」一条登录路径：CNB 的 OAuth 应用要官方审核登记，
 * 而且文档里没出现 PKCE。将来接上 OAuth 时，只需在这里新增一个实现，
 * UI 层通过本类的接口拿用户信息，不受影响。
 */
class AuthRepository(
    private val settings: SettingsStore,
    private val tokens: SecureTokenStore,
    private val clients: CnbClientFactory,
) {

    val host: CnbHost get() = settings.host()

    fun hasToken(): Boolean = tokens.token(host.id) != null

    /** 令牌尾 4 位，用于设置页展示，绝不返回完整令牌。 */
    fun tokenTail(): String? = tokens.token(host.id)?.takeLast(4)

    suspend fun signIn(host: CnbHost, token: String): Result<CnbUser> {
        settings.saveHost(host)
        tokens.save(host.id, token)
        clients.invalidate()
        return runCatching {
            cnbCall { clients.api(host).currentUser() }
        }.onFailure {
            // 校验失败就不要把无效令牌留在设备上，否则后续每个请求都白跑一趟
            if (it is CnbException.Unauthorized) tokens.clear(host.id)
        }
    }

    suspend fun currentUser(): Result<CnbUser> = runCatching {
        cnbCall { clients.api(host).currentUser() }
    }

    /** 登录后自检授权范围，缺 scope 时 UI 直接告诉用户该勾哪一项。 */
    suspend fun tokenInfo(): TokenInfo? = runCatching {
        cnbCall { clients.api(host).tokenInfo() }
    }.getOrNull()

    fun signOut() {
        tokens.clear(host.id)
        clients.invalidate()
    }
}
