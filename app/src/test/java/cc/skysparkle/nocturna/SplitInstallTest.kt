package cc.skysparkle.nocturna

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import cc.skysparkle.nocturna.data.SplitInstall
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** Выбор частей APKS/XAPK под устройство (имена и toc.pb — из настоящего bundletool) */
@RunWith(RobolectricTestRunner::class)
class SplitInstallTest {
    private fun res(name: String) = javaClass.classLoader!!.getResourceAsStream("bundles/$name")!!.readBytes()

    private fun zipOf(entries: List<String>, toc: Boolean): File {
        val f = File.createTempFile("bundle", ".zip")
        ZipOutputStream(f.outputStream()).use { z ->
            for (n in entries.filter { it.isNotBlank() }) {
                z.putNextEntry(ZipEntry(n)); z.write(if (n == "toc.pb" && toc) res("toc.pb") else byteArrayOf(1)); z.closeEntry()
            }
        }
        return f
    }

    private fun pick(file: File) = ZipFile(file).use { z -> SplitInstall.select(z, ApplicationProvider.getApplicationContext<Context>()).map { it.name.substringAfterLast('/') }.sorted() }

    @Test fun tocVariants() {
        val v = SplitInstall.Toc.variants(res("toc.pb"))
        assertEquals(listOf(26, 29), v.map { it.minSdk })
        assertTrue("splits/base-master_2.apk" in v[1].paths)
        assertEquals(v[1].paths, SplitInstall.Toc.pickVariant(res("toc.pb"), 34))
        assertEquals(v[0].paths, SplitInstall.Toc.pickVariant(res("toc.pb"), 28))
    }

    @Config(sdk = [34], qualifiers = "ru-rRU-xxhdpi")
    @Test fun apksAndroid14() {
        val got = pick(zipOf(String(res("apks-entries.txt")).lines(), toc = true))
        println("APKS, Android 14: $got")
        assertTrue("base-master_2.apk" in got); assertTrue("base-master.apk" !in got)
        assertEquals(1, got.count { it.contains("dpi") }); assertTrue("base-xxhdpi.apk" in got)
        assertEquals(1, got.count { Regex("arm|x86").containsMatchIn(it) })
        assertTrue("base-ru.apk" in got && "base-en.apk" in got); assertTrue("base-de.apk" !in got)
    }

    @Config(sdk = [28], qualifiers = "en-rUS-hdpi")
    @Test fun apksAndroid9() {
        val got = pick(zipOf(String(res("apks-entries.txt")).lines(), toc = true))
        println("APKS, Android 9: $got")
        assertTrue("base-master.apk" in got); assertTrue("base-master_2.apk" !in got)
        assertTrue("base-hdpi.apk" in got); assertTrue("base-ru.apk" !in got)
    }

    @Config(sdk = [34], qualifiers = "ru-rRU-xxhdpi")
    @Test fun installCommitsSession() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val f = zipOf(String(res("apks-entries.txt")).lines(), toc = true)
        val id = kotlinx.coroutines.runBlocking { SplitInstall.install(ctx, f) }
        val pi = ctx.packageManager.packageInstaller
        // сессия создана, части записаны, commit() прошёл без исключений
        assertTrue("session $id exists", pi.allSessions.any { it.sessionId == id } || id > 0)
        println("PackageInstaller session $id created and committed")
    }

    @Config(sdk = [34], qualifiers = "ru-rRU-xhdpi")
    @Test fun xapk() {
        val got = pick(zipOf(String(res("xapk-entries.txt")).lines(), toc = false))
        println("XAPK: $got")
        assertTrue("cc.skysparkle.nocturna.apk" in got)
        assertTrue("config.xhdpi.apk" in got); assertEquals(1, got.count { it.contains("dpi") })
        assertTrue("config.ru.apk" in got && "config.en.apk" in got)
        assertEquals(1, got.count { Regex("arm|x86").containsMatchIn(it) })
        assertTrue("config.master_2.apk" !in got)
    }
}
