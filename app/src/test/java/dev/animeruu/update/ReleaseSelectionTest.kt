package dev.animeruu.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseSelectionTest {

    private fun asset(
        name: String,
        url: String = "https://github.com/Rosyidputrar/animeru-apk/releases/download/v2.2.0/$name",
        digest: String? = "sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        size: Long = 2_985_246,
    ) = GhAsset(name = name, browser_download_url = url, digest = digest, size = size)

    private fun release(vararg assets: GhAsset, tag: String = "v2.2.0", draft: Boolean = false, pre: Boolean = false) =
        GhRelease(
            tag_name = tag,
            name = "Animeruu 2.2.0",
            body = "notes",
            draft = draft,
            prerelease = pre,
            assets = assets.toList(),
        )

    @Test
    fun picksUniversalApkWithGithubDigest() {
        val info = release(
            asset("Animeruu-2.2.0-arm64-v8a.apk"),
            asset("Animeruu-2.2.0-universal.apk"),
        ).toInfo()!!
        assertEquals("Animeruu-2.2.0-universal.apk", info.apkName)
        assertEquals("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", info.sha256)
        assertEquals("2.2.0", info.version)
    }

    @Test
    fun fallsBackToAnimeruuNamedApk() {
        val info = release(asset("weird-name.apk"), asset("Animeruu-2.2.0.apk")).toInfo()!!
        assertEquals("Animeruu-2.2.0.apk", info.apkName)
    }

    @Test
    fun rejectsNonGithubDownloadHost() {
        assertNull(release(asset("Animeruu-2.2.0.apk", url = "https://evil.example/Animeruu.apk")).toInfo())
    }

    @Test
    fun rejectsAssetWithoutDigest() {
        assertNull(release(asset("Animeruu-2.2.0.apk", digest = null)).toInfo())
    }

    @Test
    fun rejectsAssetWithNonSha256Digest() {
        assertNull(release(asset("Animeruu-2.2.0.apk", digest = "md5:deadbeef")).toInfo())
    }

    @Test
    fun rejectsDraftAndPrerelease() {
        assertNull(release(asset("Animeruu-2.2.0.apk"), draft = true).toInfo())
        assertNull(release(asset("Animeruu-2.2.0.apk"), pre = true).toInfo())
    }

    @Test
    fun rejectsInvalidTag() {
        assertNull(release(asset("Animeruu-2.2.0.apk"), tag = "latest").toInfo())
    }
}
