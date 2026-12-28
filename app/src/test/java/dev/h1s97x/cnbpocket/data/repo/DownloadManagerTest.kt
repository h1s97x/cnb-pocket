package dev.h1s97x.cnbpocket.data.repo

import android.app.Application
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.store.DownloadRecordStore
import dev.h1s97x.cnbpocket.core.store.StoredTokens
import dev.h1s97x.cnbpocket.core.model.DownloadStatus
import dev.h1s97x.cnbpocket.core.model.DownloadTask
import dev.h1s97x.cnbpocket.core.model.ReleaseAsset
import dev.h1s97x.cnbpocket.core.model.Verification
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class DownloadManagerTest {
    private val host = CnbHost.CNB_COOL
    private val context = RuntimeEnvironment.getApplication()
    private val records = DownloadRecordStore(context)
    private val downloader = mock(ReleaseAssetDownloader::class.java)
    private val sessions = SessionManager(
        host, StoredTokens("test-only-token", username = "alice"), { _, _ -> }, {},
    )
    private val session = requireNotNull(sessions.current())

    private fun task(
        assetId: String,
        username: String = "alice",
        hostId: String = host.id,
        status: DownloadStatus = DownloadStatus.Failed,
        file: File? = null,
    ) = DownloadTask(
        id = "$hostId|$username|group/repo|$assetId",
        hostId = hostId,
        username = username,
        repoPath = "group/repo",
        releaseId = "release-1",
        asset = ReleaseAsset(id = assetId, name = "$assetId.bin", size = 64),
        status = status,
        filePath = file?.absolutePath,
        bytes = file?.length() ?: 0,
        createdAt = 1,
    )

    private fun manager(vararg tasks: DownloadTask): DownloadManager {
        records.save(tasks.toList())
        return DownloadManager(downloader, records, sessions)
    }

    private fun downloadedFile(): File =
        File.createTempFile("download-test-", ".bin", context.cacheDir).apply { writeText("test-only-data") }

    private fun awaitSettled(downloads: DownloadManager, assetId: String): DownloadTask {
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            val task = downloads.tasks.value.firstOrNull {
                it.asset.id == assetId && it.status != DownloadStatus.Running
            }
            if (task != null) return task
            Thread.sleep(10)
        }
        error("下载任务没有在预期时间内结束：$assetId")
    }

    @Test
    fun retryRejectsAnotherAccountOnTheSameInstance() {
        val other = task("other", username = "bob")
        val downloads = manager(other)

        downloads.retry(session, other.id)

        assertEquals(listOf(other), downloads.tasks.value)
        verify(downloader, never()).directory(host.id, "bob", "group/repo")
        verify(downloader, never()).directory(host.id, "alice", "group/repo")
    }

    @Test
    fun retryRejectsAnotherInstance() {
        val other = task("other", hostId = "another-instance")
        val downloads = manager(other)

        downloads.retry(session, other.id)

        assertEquals(listOf(other), downloads.tasks.value)
        verify(downloader, never()).directory(host.id, "alice", "group/repo")
    }

    @Test
    fun staleSessionCannotRetryAfterAccountChange() {
        val previous = task("previous")
        val downloads = manager(previous)
        sessions.activate(host, StoredTokens("test-only-token-b", username = "bob"), sessions.beginLogin())

        downloads.retry(session, previous.id)
        downloads.retry(requireNotNull(sessions.current()), previous.id)

        assertEquals(listOf(previous), downloads.tasks.value)
        verify(downloader, never()).directory(host.id, "alice", "group/repo")
        verify(downloader, never()).directory(host.id, "bob", "group/repo")
    }

    @Test
    fun unknownIdentityAndSignOutCannotStartOrRetry() {
        val previous = task("previous")
        val downloads = manager(previous)
        val unknown = requireNotNull(sessions.activate(host, StoredTokens("test-only-token-b"), sessions.beginLogin()))

        downloads.retry(unknown, previous.id)
        downloads.start(unknown, "alice", previous.repoPath, previous.releaseId, previous.asset)
        sessions.signOut()
        downloads.retry(session, previous.id)
        downloads.start(session, "alice", previous.repoPath, previous.releaseId, previous.asset)

        assertEquals(listOf(previous), downloads.tasks.value)
        verify(downloader, never()).directory(host.id, "alice", "group/repo")
    }

    @Test
    fun currentAccountCanRetryItsFailedTask() {
        val previous = task("previous")
        val downloads = manager(previous)
        `when`(downloader.directory(host.id, "alice", "group/repo")).thenReturn(context.cacheDir)
        `when`(downloader.freeBytes(context.cacheDir)).thenReturn(0L)

        downloads.retry(session, previous.id)

        verify(downloader).directory(host.id, "alice", "group/repo")
        assertEquals(1, downloads.tasks.value.size)
        assertTrue(downloads.tasks.value.single().error.orEmpty().contains("设备剩余空间不足"))
    }

    @Test
    fun completedTaskCannotBeRetriedOrHaveItsFileRemovedByRetry() {
        val file = downloadedFile()
        val completed = task("completed", status = DownloadStatus.Completed, file = file)
        val downloads = manager(completed)

        downloads.retry(session, completed.id)

        assertTrue(file.isFile)
        assertEquals(listOf(completed), downloads.tasks.value)
        verify(downloader, never()).directory(host.id, "alice", "group/repo")
    }

    @Test
    fun deletionOnlyRemovesCurrentAccountsSelectedRecordsAndFiles() {
        val mineFile = downloadedFile()
        val otherFile = downloadedFile()
        val mine = task("mine", status = DownloadStatus.Completed, file = mineFile)
        val other = task("other", username = "bob", status = DownloadStatus.Completed, file = otherFile)
        val otherHost = task("other-host", hostId = "another-instance")
        val unselected = task("unselected")
        val downloads = manager(mine, other, otherHost, unselected)

        assertEquals(1, downloads.remove(session, listOf(mine, other, otherHost)))

        assertFalse(mineFile.exists())
        assertTrue(otherFile.isFile)
        assertEquals(listOf(other, otherHost, unselected), downloads.tasks.value)
        assertEquals(downloads.tasks.value, records.load())
    }

    @Test
    fun deletionRejectsStaleSessionAndAnotherAccountsConfirmation() {
        val file = downloadedFile()
        val mine = task("mine", status = DownloadStatus.Completed, file = file)
        val downloads = manager(mine)
        sessions.activate(host, StoredTokens("test-only-token-b", username = "bob"), sessions.beginLogin())

        assertEquals(0, downloads.remove(session, listOf(mine)))
        assertEquals(0, downloads.remove(requireNotNull(sessions.current()), listOf(mine)))

        assertTrue(file.isFile)
        assertEquals(listOf(mine), downloads.tasks.value)
    }

    @Test
    fun confirmationDoesNotDeleteTaskThatChangedAfterPreview() {
        val previous = task("previous")
        val downloads = manager(previous)
        `when`(downloader.directory(host.id, "alice", "group/repo")).thenReturn(context.cacheDir)
        `when`(downloader.freeBytes(context.cacheDir)).thenReturn(0L)
        downloads.retry(session, previous.id)
        val changed = downloads.tasks.value.single()

        assertEquals(0, downloads.remove(session, listOf(previous)))

        assertEquals(listOf(changed), downloads.tasks.value)
    }

    @Test
    fun failedFileDeletionKeepsTheRecordForAnotherAttempt() {
        val directory = File(context.cacheDir, "non-empty-download").apply { mkdirs() }
        File(directory, "test-only-data.bin").writeText("test-only-data")
        val previous = task("previous", file = directory)
        val downloads = manager(previous)

        assertEquals(0, downloads.remove(session, listOf(previous)))

        assertTrue(directory.isDirectory)
        assertEquals(listOf(previous), downloads.tasks.value)
        assertEquals(listOf(previous), records.load())
    }

    @Test
    fun unknownSizeDownloadStopsWhenProgressExceedsCapacityLimit() = runBlocking<Unit> {
        `when`(downloader.directory(host.id, "alice", "group/repo")).thenReturn(context.cacheDir)
        val asset = ReleaseAsset(id = "capped", name = "capped.bin", size = 0)
        `when`(
            downloader.download(
                anyNonNull(),
                anyNonNull(),
                anyNonNull(),
                anyNonNull(),
            ),
        ).thenAnswer { invocation ->
            val onProgress = invocation.getArgument<(Long, Long) -> Unit>(3)
            onProgress(DownloadManager.CAP_BYTES + 1, 0L)
            DownloadedAsset(File(context.cacheDir, "should-not-exist.bin"), 1, Verification.NotProvided)
        }
        val downloads = DownloadManager(downloader, records, sessions)

        downloads.start(session, "alice", "group/repo", "release-1", asset)
        val settled = awaitSettled(downloads, "capped")

        assertEquals(DownloadStatus.Failed, settled.status)
        assertTrue(settled.error.orEmpty().contains("容量上限"))
        assertNull(settled.filePath)
    }

    @Test
    fun unknownSizeDownloadStopsAndDeletesFileWhenReportedBytesExceedLimit() = runBlocking<Unit> {
        `when`(downloader.directory(host.id, "alice", "group/repo")).thenReturn(context.cacheDir)
        val asset = ReleaseAsset(id = "oversized", name = "oversized.bin", size = 0)
        val output = File(context.cacheDir, "oversized-output.bin").apply { writeText("x") }
        `when`(
            downloader.download(
                anyNonNull(),
                anyNonNull(),
                anyNonNull(),
                anyNonNull(),
            ),
        ).thenAnswer {
            DownloadedAsset(output, DownloadManager.CAP_BYTES + 1, Verification.NotProvided)
        }
        val downloads = DownloadManager(downloader, records, sessions)

        downloads.start(session, "alice", "group/repo", "release-1", asset)
        val settled = awaitSettled(downloads, "oversized")

        assertEquals(DownloadStatus.Failed, settled.status)
        assertTrue(settled.error.orEmpty().contains("容量上限"))
        assertNull(settled.filePath)
        assertFalse(output.exists())
    }

    @Test
    fun knownSizeDownloadNearCapStillUsesRuntimeRemainingCapacity() = runBlocking<Unit> {
        val completed = task("existing", status = DownloadStatus.Completed, file = downloadedFile())
        val existingSize = completed.bytes
        val asset = ReleaseAsset(id = "capped", name = "capped.bin", size = 0)
        `when`(downloader.directory(host.id, "alice", "group/repo")).thenReturn(context.cacheDir)
        `when`(
            downloader.download(
                anyNonNull(),
                anyNonNull(),
                anyNonNull(),
                anyNonNull(),
            ),
        ).thenAnswer { invocation ->
            val onProgress = invocation.getArgument<(Long, Long) -> Unit>(3)
            onProgress(DownloadManager.CAP_BYTES - existingSize + 1, 0L)
            DownloadedAsset(File(context.cacheDir, "should-not-exist.bin"), 1, Verification.NotProvided)
        }
        val downloads = manager(completed)

        downloads.start(session, "alice", "group/repo", "release-1", asset)
        val settled = awaitSettled(downloads, "capped")

        assertEquals(DownloadStatus.Failed, settled.status)
        assertTrue(settled.error.orEmpty().contains("容量上限"))
    }

@Suppress("UNCHECKED_CAST")
private fun <T> anyNonNull(): T {
    any<T>()
    return null as T
}
}
