package dev.h1s97x.cnbpocket

import android.app.Application
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.oauth.OAuthClient
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.session.SessionScope
import dev.h1s97x.cnbpocket.core.store.ActivityReadStore
import dev.h1s97x.cnbpocket.core.store.ActivityWatchStore
import dev.h1s97x.cnbpocket.core.store.DownloadRecordStore
import dev.h1s97x.cnbpocket.core.store.IssueDraftStore
import dev.h1s97x.cnbpocket.core.store.PullViewedStore
import dev.h1s97x.cnbpocket.core.store.ReadingPositionStore
import dev.h1s97x.cnbpocket.core.store.RecentRepoStore
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import dev.h1s97x.cnbpocket.data.repo.ActivityRepository
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.DownloadManager
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.data.repo.ReleaseAssetDownloader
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
    val sessions = SessionManager(settings, tokens)
    private val oauth = OAuthClient()
    private val clients = CnbClientFactory(app, sessions, oauth)
    private val readStore = ActivityReadStore(app)
    val activityWatch = ActivityWatchStore(app)
    val recentRepos = RecentRepoStore(app)
    val readingPositions = ReadingPositionStore(app)

    /** 会话变更、客户端/缓存失效与账号级数据清理的统一入口。 */
    val scope = SessionScope(
        sessions = sessions,
        clients = clients,
        clearAccountData = { hostId, username ->
            recentRepos.clearForAccount(hostId, username)
            readingPositions.clearForAccount(hostId, username)
        },
    )

    val auth = AuthRepository(settings, tokens, scope, clients, oauth)
    val feed = FeedRepository(clients)
    val repos = RepoRepository(clients)
    val downloads = DownloadManager(ReleaseAssetDownloader(app, clients), DownloadRecordStore(app), sessions)
    val activity = ActivityRepository(clients, readStore, activityWatch)
    val issueDrafts = IssueDraftStore(app)
    val pullViewed = PullViewedStore(app)
}
