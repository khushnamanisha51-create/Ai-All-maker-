package com.example.data.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.ApkBuildConfig
import com.example.data.model.ApkPackageResult
import com.example.data.model.ApkPackagingState
import com.example.data.model.ProjectItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File

/**
 * Service / helper object responsible for packaging a generated [ProjectItem]
 * structure into a signed, downloadable `.apk` file ready for device installation.
 */
object ApkPackager {

    const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun suggestedApkFileName(project: ProjectItem): String {
        val slug = projectSlug(project.name)
        val version = project.currentVersion.coerceAtLeast(1)
        return "${slug}_v${version}.apk"
    }

    fun buildConfig(project: ProjectItem): ApkBuildConfig {
        val slug = projectSlug(project.name).replace("_", "")
            .ifBlank { "app" }
            .let { if (it.first().isDigit()) "app$it" else it }
            .take(32)
        val version = project.currentVersion.coerceAtLeast(1)
        return ApkBuildConfig(
            packageName = "com.aistudio.generated.$slug",
            appName = project.name.trim().ifBlank { "Generated App" }.take(30),
            versionCode = version,
            versionName = "$version.0",
            fileName = suggestedApkFileName(project)
        )
    }

    /**
     * Packages the generated project into a signed `.apk` byte array and returns both
     * the APK binary and packaging metadata.
     */
    fun buildApkBytes(
        project: ProjectItem,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): Pair<ByteArray, ApkPackageResult> {
        val config = buildConfig(project)

        onProgress(0.15f, "Compiling binary AndroidManifest.xml...")
        val manifestBytes = BinaryManifestBuilder.buildBinaryManifest(
            packageName = config.packageName,
            appName = config.appName,
            versionCode = config.versionCode,
            versionName = config.versionName
        )

        onProgress(0.32f, "Building resources.arsc table...")
        val resourcesArscBytes = BinaryManifestBuilder.buildResourcesArsc(
            packageName = config.packageName,
            appName = config.appName
        )

        onProgress(0.50f, "Generating Dalvik classes.dex runtime...")
        val dexBytes = MinimalDexBuilder.buildRuntimeDex()

        onProgress(0.66f, "Bundling generated app assets & source...")
        val metadataJson = """
            {
              "id": "${escapeJson(project.id)}",
              "name": "${escapeJson(config.appName)}",
              "type": "${escapeJson(project.type.id)}",
              "packageName": "${escapeJson(config.packageName)}",
              "versionCode": ${config.versionCode},
              "versionName": "${escapeJson(config.versionName)}",
              "description": "${escapeJson(project.description)}",
              "packagedAt": ${System.currentTimeMillis()}
            }
        """.trimIndent()

        val entries = listOf(
            ApkSigner.ApkZipEntryInput("AndroidManifest.xml", manifestBytes),
            ApkSigner.ApkZipEntryInput("resources.arsc", resourcesArscBytes, storeUncompressed = true),
            ApkSigner.ApkZipEntryInput("classes.dex", dexBytes),
            ApkSigner.ApkZipEntryInput("assets/index.html", project.previewHtml.toByteArray(Charsets.UTF_8)),
            ApkSigner.ApkZipEntryInput("assets/project_metadata.json", metadataJson.toByteArray(Charsets.UTF_8)),
            ApkSigner.ApkZipEntryInput("assets/source/MainActivity.kt", project.sourceCode.toByteArray(Charsets.UTF_8)),
            ApkSigner.ApkZipEntryInput("assets/source/build.gradle.kts", project.secondaryCode.toByteArray(Charsets.UTF_8)),
            ApkSigner.ApkZipEntryInput(
                "assets/source/README.md",
                "# ${config.appName}\n\nPackage: ${config.packageName}\nVersion: ${config.versionName}\n\n${project.description}\n"
                    .toByteArray(Charsets.UTF_8)
            )
        )

        onProgress(0.84f, "Signing APK (JAR v1 + APK Signature Scheme v2)...")
        val signedApkBytes = ApkSigner.buildSignedApk(entries)

        val result = ApkPackageResult(
            fileName = config.fileName,
            packageName = config.packageName,
            versionCode = config.versionCode,
            versionName = config.versionName,
            sizeBytes = signedApkBytes.size.toLong(),
            entryCount = entries.size + 3, // + META-INF/{MANIFEST.MF, CERT.SF, CERT.RSA}
            signatureScheme = "APK v2 + JAR v1 (RSA-2048)"
        )
        return signedApkBytes to result
    }

    /**
     * Packages the generated project and streams the signed `.apk` directly to a
     * user-selected SAF destination [Uri] (e.g. from `CreateDocument`).
     */
    fun packageToUri(
        context: Context,
        project: ProjectItem,
        destinationUri: Uri
    ): Flow<ApkPackagingState> = flow {
        val config = buildConfig(project)
        emit(ApkPackagingState.Packaging(0.10f, "Preparing APK structure...", config.fileName))
        delay(120L)

        var lastProgress = 0.10f
        val (apkBytes, result) = buildApkBytes(project) { progress, stage ->
            lastProgress = progress
        }
        emit(ApkPackagingState.Packaging(lastProgress.coerceAtLeast(0.85f), "Writing signed APK to device...", config.fileName))

        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            val chunkSize = 4096
            var offset = 0
            while (offset < apkBytes.size) {
                val len = minOf(chunkSize, apkBytes.size - offset)
                out.write(apkBytes, offset, len)
                offset += len
                val frac = 0.85f + (0.13f * offset / apkBytes.size.coerceAtLeast(1))
                emit(ApkPackagingState.Packaging(frac.coerceAtMost(0.98f), "Saving ${config.fileName}...", config.fileName))
            }
            out.flush()
        } ?: throw IllegalStateException("Unable to open destination file for APK.")

        // Also cache a copy for immediate Share / Export actions
        writeCacheCopy(context, config.fileName, apkBytes)

        delay(100L)
        emit(ApkPackagingState.Ready(result = result, cachedFileName = config.fileName))
    }.flowOn(Dispatchers.IO)

    /**
     * Packages the generated project into the app's cache directory (`cacheDir/apks/`)
     * so it can be shared or opened via [FileProvider].
     */
    fun packageToCacheFile(
        context: Context,
        project: ProjectItem
    ): Flow<ApkPackagingState> = flow {
        val config = buildConfig(project)
        emit(ApkPackagingState.Packaging(0.15f, "Packaging ${config.fileName}...", config.fileName))
        delay(100L)

        val (apkBytes, result) = buildApkBytes(project)
        emit(ApkPackagingState.Packaging(0.90f, "Finalizing APK signature...", config.fileName))
        writeCacheCopy(context, config.fileName, apkBytes)

        emit(ApkPackagingState.Ready(result = result, cachedFileName = config.fileName))
    }.flowOn(Dispatchers.IO)

    fun getCachedApkFile(context: Context, fileName: String): File {
        val dir = File(context.cacheDir, "apks").apply { mkdirs() }
        return File(dir, fileName)
    }

    fun createShareApkIntent(context: Context, apkFile: File, appName: String): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = APK_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$appName APK")
            putExtra(Intent.EXTRA_TEXT, "Installable APK packaged with AI All Maker: ${apkFile.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun writeCacheCopy(context: Context, fileName: String, apkBytes: ByteArray): File {
        val file = getCachedApkFile(context, fileName)
        file.writeBytes(apkBytes)
        return file
    }

    private fun projectSlug(name: String): String = name.lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .ifBlank { "ai_project" }

    private fun escapeJson(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }
}
