package dev.h1s97x.cnbpocket

import android.app.Application
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.store.ActivityReadStore
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import dev.h1s97x.cnbpocket.data.repo.ActivityRepository
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.data.repo.RepoRepository

class CnbApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/**
 * 手写的依赖容器，M0 只有三四个对象，不值得引入 Hilt 的编译期开销。
 * 对象数量再多就该换成 Hilt 或 AppScope 了。
 */
class AppContainer(app: Application) {
    val settings = SettingsStore(app)
    private val tokens = SecureTokenStore(app)
    private val clients = CnbClientFactory(app, tokens)
    private val readStore = ActivityReadStore(app)

    val auth = AuthRepository(settings, tokens, clients)
    val feed = FeedRepository(settings, clients)
    val repos = RepoRepository(settings, clients)
    val activity = ActivityRepository(settings, clients)
    val activityReads = readStore
}
