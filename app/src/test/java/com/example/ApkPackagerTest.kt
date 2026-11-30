package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.ApkPackager
import com.example.data.model.ProjectItem
import com.example.data.model.ProjectType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.Adler32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ApkPackagerTest {

    private fun sampleProject(type: ProjectType = ProjectType.ANDROID_APP) = ProjectItem(
        id = "proj-101",
        ownerEmail = "creator@local.studio",
        name = "Habit Spark 2026",
        type = type,
        description = "Daily habit tracker with streak cards",
        previewHtml = "<!DOCTYPE html><html><head></head><body><h1>Habit Spark</h1></body></html>",
        sourceCode = "package com.example.generated\nclass MainActivity {}",
        secondaryCode = "android { compileSdk = 35 }",
        currentVersion = 3,
        createdAt = 1000L,
        updatedAt = 2000L
    )

    @Test
    fun `buildConfig derives valid android package name and apk filename`() {
        val config = ApkPackager.buildConfig(sampleProject())
        assertEquals("com.aistudio.generated.habitspark2026", config.packageName)
        assertEquals("habit_spark_2026_v3.apk", config.fileName)
        assertEquals(3, config.versionCode)
        assertEquals("3.0", config.versionName)
    }

    @Test
    fun `buildApkBytes produces signed APK with binary manifest, resources, dex, and v2 sig block`() {
        val project = sampleProject()
        val (apkBytes, result) = ApkPackager.buildApkBytes(project)

        assertTrue(apkBytes.size > 2048)
        assertEquals("habit_spark_2026_v3.apk", result.fileName)
        assertEquals("com.aistudio.generated.habitspark2026", result.packageName)
        assertEquals(11, result.entryCount)

        // Verify APK Signature Scheme v2 magic exists before Central Directory
        val apkString = String(apkBytes, Charsets.ISO_8859_1)
        assertTrue(apkString.contains("APK Sig Block 42"))

        // Verify ZIP entries and headers
        val entries = mutableMapOf<String, Pair<ZipEntry, ByteArray>>()
        ZipInputStream(ByteArrayInputStream(apkBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = entry to zis.readBytes()
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val expectedPaths = listOf(
            "AndroidManifest.xml",
            "resources.arsc",
            "classes.dex",
            "assets/index.html",
            "assets/project_metadata.json",
            "assets/source/MainActivity.kt",
            "assets/source/build.gradle.kts",
            "assets/source/README.md",
            "META-INF/MANIFEST.MF",
            "META-INF/CERT.SF",
            "META-INF/CERT.RSA"
        )
        expectedPaths.forEach { path ->
            assertTrue("Missing entry $path", entries.containsKey(path))
        }

        // Verify AXML magic header (RES_XML_TYPE = 0x0003)
        val manifestBytes = entries.getValue("AndroidManifest.xml").second
        val manifestHeader = ByteBuffer.wrap(manifestBytes, 0, 4).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(0x0003.toShort(), manifestHeader.short)

        // Verify resources.arsc is STORED and starts with RES_TABLE_TYPE (0x0002)
        val (arscEntry, arscBytes) = entries.getValue("resources.arsc")
        assertEquals(ZipEntry.STORED, arscEntry.method)
        val arscHeader = ByteBuffer.wrap(arscBytes, 0, 4).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(0x0002.toShort(), arscHeader.short)

        // Verify classes.dex magic and Adler-32 checksum
        val dexBytes = entries.getValue("classes.dex").second
        assertEquals("dex\n035\u0000", String(dexBytes, 0, 8, Charsets.US_ASCII))
        val storedAdler = ByteBuffer.wrap(dexBytes, 8, 4).order(ByteOrder.LITTLE_ENDIAN).int
        val computedAdler = Adler32().apply { update(dexBytes, 12, dexBytes.size - 12) }.value.toInt()
        assertEquals(computedAdler, storedAdler)

        // Verify embedded HTML and metadata
        val html = String(entries.getValue("assets/index.html").second, Charsets.UTF_8)
        assertTrue(html.contains("Habit Spark"))
    }

    @Test
    fun `packaged APK share intent resolves through FileProvider`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val project = sampleProject(ProjectType.GAME)
        val (apkBytes, result) = ApkPackager.buildApkBytes(project)

        val cachedFile: File = ApkPackager.getCachedApkFile(context, result.fileName)
        cachedFile.writeBytes(apkBytes)

        val intent = ApkPackager.createShareApkIntent(context, cachedFile, project.name)
        assertEquals(ApkPackager.APK_MIME_TYPE, intent.type)
        assertNotNull(intent.getParcelableExtra(android.content.Intent.EXTRA_STREAM))
    }
}
