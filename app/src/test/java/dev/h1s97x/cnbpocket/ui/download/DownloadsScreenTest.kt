package dev.h1s97x.cnbpocket.ui.download

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.DownloadStatus
import dev.h1s97x.cnbpocket.data.model.DownloadTask
import dev.h1s97x.cnbpocket.data.model.Release
import dev.h1s97x.cnbpocket.data.model.ReleaseAsset
import dev.h1s97x.cnbpocket.data.repo.DownloadManager
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.release.ReleaseDetailScreen
import dev.h1s97x.cnbpocket.ui.release.ReleaseDetailUiState
import dev.h1s97x.cnbpocket.ui.release.ReleaseDetailViewModel
import dev.h1s97x.cnbpocket.ui.theme.CnbPocketTheme
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DownloadsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val session = CnbSession(CnbHost.CNB_COOL, 1)
    private val active = mutableStateOf(session)
    private val username = mutableStateOf("alice")
    private val downloads = mock(DownloadManager::class.java)
    private val completed = DownloadTask(
        "completed", session.host.id, "alice", "group/repo", "release-1",
        ReleaseAsset(id = "asset-1", name = "archive.bin"),
        status = DownloadStatus.Completed, filePath = "/test-only/archive.bin", bytes = 1024, createdAt = 2,
    )
    private val failed = completed.copy(
        id = "failed", asset = ReleaseAsset(id = "asset-2", name = "failed.bin"),
        status = DownloadStatus.Failed, filePath = null, bytes = 0, createdAt = 1,
    )
    private val running = failed.copy(id = "running", status = DownloadStatus.Running, createdAt = 3)
    private val other = failed.copy(id = "other", username = "bob", asset = ReleaseAsset(name = "bob.bin"))
    private val selected = listOf(completed, failed)
    private val tasks = MutableStateFlow(listOf(completed, failed, running, other))

    private fun show(fontScale: Float = 1f) {
        `when`(downloads.tasks).thenReturn(tasks)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                CnbPocketTheme(dynamicColor = false) {
                    DownloadsScreen(active.value, username.value, downloads, onBack = {})
                }
            }
        }
    }

    private fun capture(name: String) {
        val bitmap = compose.onNode(isDialog()).captureToImage().asAndroidBitmap()
        val directory = File("build/p0-screenshots").apply { mkdirs() }
        val output = File(directory, "$name.png")
        output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun cleanupPreviewsOnlyCurrentAccountsEndedTasksAndCancelDoesNothing() {
        show()
        compose.onNodeWithText("清理已结束的任务").performClick()
        compose.onNodeWithText("将删除当前账号的 2 条已结束任务记录。").assertIsDisplayed()
        compose.onNodeWithText("同时删除应用内的 1 个下载文件，约 1.0 KiB。").assertIsDisplayed()
        capture("download-cleanup-confirmation")
        compose.onNode(hasText("取消") and hasAnyAncestor(isDialog())).performClick()

        compose.onNodeWithText("删除下载记录？").assertDoesNotExist()
        verify(downloads, never()).remove(session, selected)
    }

    @Test
    fun cleanupOnlyExecutesAfterExplicitConfirmation() {
        `when`(downloads.remove(session, selected)).thenReturn(2)
        show()
        compose.onNodeWithText("清理已结束的任务").performClick()
        verify(downloads, never()).remove(session, selected)

        compose.onNodeWithText("删除记录和文件").performClick()

        verify(downloads).remove(session, selected)
        compose.onNodeWithText("删除下载记录？").assertDoesNotExist()
    }

    @Test
    fun individualDeleteShowsFilenameAndRequiresConfirmation() {
        tasks.value = listOf(completed)
        `when`(downloads.remove(session, listOf(completed))).thenReturn(1)
        show()
        compose.onNodeWithText("删除").performScrollTo().performClick()
        compose.onNodeWithText("将删除当前账号的 1 条已结束任务记录。").assertIsDisplayed()
        verify(downloads, never()).remove(session, listOf(completed))

        compose.onNodeWithText("删除记录和文件").performClick()

        verify(downloads).remove(session, listOf(completed))
    }

    @Test
    fun failedRecordWithoutFileClearlyUsesRecordOnlyDeletion() {
        tasks.value = listOf(failed)
        show()
        compose.onNodeWithText("删除").performScrollTo().performClick()

        compose.onNodeWithText("这些记录没有关联的已下载文件。").assertIsDisplayed()
        compose.onNodeWithText("删除记录").assertIsDisplayed()
        compose.onNodeWithText("删除记录和文件").assertDoesNotExist()
    }

    @Test
    fun changingAccountDismissesAnUnconfirmedDeletion() {
        show()
        compose.onNodeWithText("清理已结束的任务").performClick()
        compose.onNodeWithText("删除下载记录？").assertIsDisplayed()

        compose.runOnIdle {
            active.value = CnbSession(session.host, 2)
            username.value = "bob"
        }

        compose.onNodeWithText("删除下载记录？").assertDoesNotExist()
        compose.onNodeWithText("bob.bin").assertIsDisplayed()
        verify(downloads, never()).remove(session, selected)
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp")
    fun smallScreenAndLargeFontKeepDestructiveConfirmationReachable() {
        tasks.value = listOf(completed)
        `when`(downloads.remove(session, listOf(completed))).thenReturn(1)
        show(fontScale = 1.5f)
        compose.onNodeWithText("清理已结束的任务").performScrollTo().performClick()
        compose.onNodeWithText("删除记录和文件").assertIsDisplayed()
        capture("download-cleanup-small-large-font")

        compose.onNodeWithText("删除记录和文件").performClick()

        verify(downloads).remove(session, listOf(completed))
    }

    @Test
    fun releaseDetailUsesTheSameConfirmedDeletionFlow() {
        val model = mock(ReleaseDetailViewModel::class.java)
        val release = Release("release-1", tagName = "v1", assets = listOf(completed.asset))
        `when`(model.state).thenReturn(MutableStateFlow(ReleaseDetailUiState(UiState.Ready(release))))
        `when`(downloads.tasks).thenReturn(MutableStateFlow(listOf(completed)))
        `when`(downloads.remove(session, listOf(completed))).thenReturn(1)
        compose.setContent {
            CnbPocketTheme(dynamicColor = false) {
                ReleaseDetailScreen(
                    session, "group/repo", "release-1", mock(RepoRepository::class.java), downloads,
                    "alice", onBack = {}, viewModel = model,
                )
            }
        }
        compose.onNodeWithText("删除").performScrollTo().performClick()
        compose.onNodeWithText("删除下载记录？").assertIsDisplayed()
        verify(downloads, never()).remove(session, listOf(completed))

        compose.onNodeWithText("删除记录和文件").performClick()

        verify(downloads).remove(session, listOf(completed))
    }
}
