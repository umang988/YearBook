package com.bdaycal.app

import android.app.Application
import com.bdaycal.app.data.GitHubReleases
import com.bdaycal.app.data.Release
import com.bdaycal.app.data.Releases
import com.bdaycal.app.data.isNewer
import com.bdaycal.app.data.parseRelease
import com.bdaycal.app.ui.settings.UpdateState
import com.bdaycal.app.ui.settings.UpdateViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

/** Finding a newer version on GitHub, downloading it, and what Settings shows on the way. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class UpdateTest {
    @get:Rule val tmp = TemporaryFolder()

    /** Trimmed from a real api.github.com/repos/…/releases/latest answer. */
    private fun releaseJson(tag: String = "v1.7", assetName: String = "birthdays-1.7.apk", body: String? = "\"- Update from Settings\\r\\n- Pink box\"") = """
        {
          "tag_name": "$tag",
          "name": "Birthdays 1.7 (build 8)",
          "draft": false,
          "prerelease": false,
          "body": $body,
          "assets": [
            {"name": "checksums.txt", "size": 80, "browser_download_url": "https://github.com/umang988/YearBook/releases/download/$tag/checksums.txt"},
            {"name": "$assetName", "size": 1843544, "content_type": "application/vnd.android.package-archive",
             "browser_download_url": "https://github.com/umang988/YearBook/releases/download/$tag/$assetName"}
          ]
        }
    """.trimIndent()

    @Test fun readsTheApkOfTheLatestRelease() {
        val release = parseRelease(releaseJson())!!
        assertEquals("1.7", release.version)
        assertEquals("https://github.com/umang988/YearBook/releases/download/v1.7/birthdays-1.7.apk", release.apkUrl)
        assertEquals(1843544L, release.apkSize)
        assertEquals("- Update from Settings\n- Pink box", release.notes)
    }

    @Test fun releaseWithoutNotesOrApk() {
        assertEquals("", parseRelease(releaseJson(body = "null"))!!.notes)
        assertNull("no APK attached", parseRelease(releaseJson(assetName = "source.zip")))
        assertNull("not a version tag", parseRelease(releaseJson(tag = "latest")))
    }

    @Test fun comparesVersionsAsNumbers() {
        assertTrue(isNewer("1.7", "1.6"))
        assertTrue(isNewer("1.10", "1.9"))
        assertTrue(isNewer("1.7.1", "1.7"))
        assertTrue(isNewer("2.0", "1.12.4"))
        assertFalse(isNewer("1.7", "1.7"))
        assertFalse(isNewer("1.7.0", "1.7"))
        assertFalse(isNewer("1.6", "1.7"))
        assertFalse(isNewer("v1.7", "1.7"))
    }

    private val v18 = Release("1.8", "https://example.invalid/birthdays-1.8.apk", 1_900_000)

    private class FakeReleases(var latest: Release?, var fail: Boolean = false) : Releases {
        var downloads = 0
        var cleared = false
        override suspend fun latest(): Release? = if (fail) throw IOException("offline") else latest
        override suspend fun download(release: Release, onProgress: (Float) -> Unit): File {
            downloads++
            if (fail) throw IOException("offline")
            onProgress(0.5f)
            return File("birthdays-${release.version}.apk")
        }
        override suspend fun clear() {
            cleared = true
        }
    }

    @Test fun offersANewerVersionAndHandsItToTheInstaller() {
        val releases = FakeReleases(v18)
        val vm = UpdateViewModel(releases, currentVersion = "1.7")
        assertEquals(UpdateState.Available(v18), vm.state)
        assertNull("nothing to install before the tap", vm.install)

        vm.onTap()
        val apk = File("birthdays-1.8.apk")
        assertEquals(UpdateState.Downloaded(v18, apk), vm.state)
        assertEquals(apk, vm.install)
        vm.installerOpened()
        assertNull(vm.install)

        // The installer was closed by mistake: tapping again reopens it without downloading again.
        vm.onTap()
        assertEquals(apk, vm.install)
        assertEquals(1, releases.downloads)
    }

    @Test fun sameOrOlderVersionIsUpToDate() {
        val releases = FakeReleases(Release("1.7", v18.apkUrl, 0))
        val vm = UpdateViewModel(releases, currentVersion = "1.7")
        assertEquals(UpdateState.UpToDate, vm.state)
        assertTrue("the APK of an update already installed is deleted", releases.cleared)

        assertEquals(UpdateState.UpToDate, UpdateViewModel(FakeReleases(latest = null), "1.7").state)
    }

    @Test fun offlineCheckAndDownloadCanBeTriedAgain() {
        val releases = FakeReleases(v18, fail = true)
        val vm = UpdateViewModel(releases, currentVersion = "1.7")
        val failed = vm.state as UpdateState.Failed
        assertNull(failed.release)
        assertTrue(failed.message.startsWith("Couldn't reach GitHub"))

        releases.fail = false
        vm.onTap()
        assertEquals(UpdateState.Available(v18), vm.state)

        releases.fail = true
        vm.onTap()
        assertEquals("a failed download keeps the release, so the next tap downloads", v18, (vm.state as UpdateState.Failed).release)
        releases.fail = false
        vm.onTap()
        assertTrue(vm.state is UpdateState.Downloaded)
    }

    private var server: ServerSocket? = null

    @After fun stopServer() {
        server?.close()
    }

    /** A local stand-in for GitHub: [routes] maps a path to its status and body. Returns the base URL. */
    private fun serve(vararg routes: Pair<String, Pair<Int, ByteArray>>): String {
        val socket = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
        server = socket
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                client.use {
                    val request = client.getInputStream().bufferedReader()
                    val path = request.readLine().orEmpty().split(' ').getOrElse(1) { "/" }
                    // Read the headers too: closing with them unread can reset the connection before the answer arrives.
                    while (!request.readLine().isNullOrEmpty()) Unit
                    val (code, body) = routes.toMap()[path] ?: (404 to ByteArray(0))
                    val out = client.getOutputStream()
                    out.write("HTTP/1.1 $code X\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray())
                    out.write(body)
                    out.flush()
                }
            }
        }
        return "http://127.0.0.1:${socket.localPort}"
    }

    @Test fun downloadsTheApkIntoTheCache() = runBlocking {
        val apkBytes = ByteArray(200_000) { (it % 251).toByte() }
        val base = serve(
            "/latest" to (200 to releaseJson().toByteArray()),
            "/apk" to (200 to apkBytes),
        )
        val cache = tmp.newFolder("cache")
        val releases = GitHubReleases(cache, "test", latestUrl = "$base/latest", work = Dispatchers.Unconfined)
        assertEquals("1.7", releases.latest()!!.version)

        val progress = mutableListOf<Float>()
        val apk = releases.download(Release("1.7", "$base/apk", apkBytes.size.toLong())) { progress += it }
        assertArrayEquals(apkBytes, apk.readBytes())
        assertEquals(File(cache, "updates/birthdays-1.7.apk"), apk)
        assertEquals(1f, progress.last())
        assertEquals("no half-finished file is left", listOf(apk.name), apk.parentFile!!.list()!!.toList())

        releases.clear()
        assertFalse(apk.exists())
    }

    @Test fun nothingPublishedAndBrokenDownloads() = runBlocking {
        val base = serve("/missing" to (404 to ByteArray(0)), "/short" to (200 to ByteArray(1000)))
        val cache = tmp.newFolder("cache")
        assertNull(GitHubReleases(cache, "test", latestUrl = "$base/missing", work = Dispatchers.Unconfined).latest())

        val releases = GitHubReleases(cache, "test", work = Dispatchers.Unconfined)
        try {
            // GitHub said 5000 bytes but only 1000 came.
            releases.download(Release("1.7", "$base/short", 5000)) {}
            fail("a cut-off download is not kept")
        } catch (_: IOException) {
        }
        assertEquals(emptyList<String>(), File(cache, "updates").list()!!.toList())
    }
}
