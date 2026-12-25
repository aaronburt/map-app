package uk.co.aaronburt.mapapp.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseTest {
    private val base = "https://github.com/aaronburt/map-app/releases/download/v0.10"

    private fun response(apk: String = "$base/MapApp-0.10.apk") = """
        {"tag_name":"v0.10",
         "body":"Signing certificate SHA-256: ab\n\n## What's Changed\r\n* Add miles by @someone in https://github.com/aaronburt/map-app/pull/1\r\n",
         "assets":[
           {"name":"MapApp-0.10.apk","browser_download_url":"$apk"},
           {"name":"MapApp-0.10.apk.sha256","browser_download_url":"$base/MapApp-0.10.apk.sha256"}]}
    """

    @Test
    fun readsTheLatestRelease() {
        val release = Release.parse(response())!!
        assertEquals("0.10", release.version)
        assertEquals(listOf("Add miles"), release.notes)
        assertEquals("$base/MapApp-0.10.apk", release.apk)
    }

    @Test
    fun comparesVersionsByNumber() {
        val release = Release.parse(response())!!
        assertTrue(release.isNewerThan("0.9"))
        assertFalse(release.isNewerThan("0.10"))
        assertFalse(release.isNewerThan("1.0"))
    }

    @Test
    fun refusesDownloadsFromElsewhere() {
        assertNull(Release.parse(response("https://example.com/MapApp-0.10.apk")))
        assertNull(Release.parse("{}"))
        assertNull(Release.parse("nonsense"))
    }

    @Test
    fun hashesBytes() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Release.sha256("abc".toByteArray()))
    }
}
