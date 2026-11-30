package com.example.data.model

enum class ProjectType(
    val id: String,
    val label: String,
    val exportExtension: String,
    val exportMimeType: String
) {
    ANDROID_APP(
        id = "ANDROID_APP",
        label = "AI Android App",
        exportExtension = "zip",
        exportMimeType = "application/zip"
    ),
    WEBSITE(
        id = "WEBSITE",
        label = "AI Website",
        exportExtension = "html",
        exportMimeType = "text/html"
    ),
    GAME(
        id = "GAME",
        label = "AI Game",
        exportExtension = "html",
        exportMimeType = "text/html"
    );

    companion object {
        fun fromId(id: String): ProjectType =
            entries.firstOrNull { it.id == id } ?: WEBSITE
    }
}

data class UserAccount(
    val email: String,
    val displayName: String,
    val countryCode: String,
    val languageCode: String,
    val createdAt: Long
)

data class ProjectVersion(
    val id: Long = 0,
    val projectId: String,
    val versionNumber: Int,
    val summary: String,
    val previewHtml: String,
    val sourceCode: String,
    val secondaryCode: String,
    val createdAt: Long
)

data class ProjectItem(
    val id: String,
    val ownerEmail: String,
    val name: String,
    val type: ProjectType,
    val description: String,
    val previewHtml: String,
    val sourceCode: String,
    val secondaryCode: String,
    val currentVersion: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val detectedIssueCount: Int = 0
)

enum class DiagnosticSeverity { INFO, WARNING, ERROR }

data class CodeDiagnostic(
    val severity: DiagnosticSeverity,
    val title: String,
    val detail: String,
    val autoFixable: Boolean
)

data class GenerationProgress(
    val fraction: Float,
    val stageTitle: String,
    val logs: List<String>
)

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Running(val progress: GenerationProgress) : GenerationUiState
    data class Success(val project: ProjectItem, val summary: String) : GenerationUiState
    data class Error(val message: String, val canRetry: Boolean = true) : GenerationUiState
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progress: Float, val fileName: String) : ExportUiState
    data class Completed(val fileName: String) : ExportUiState
    data class Failed(val message: String) : ExportUiState
}

data class ApkBuildConfig(
    val packageName: String,
    val appName: String,
    val versionCode: Int,
    val versionName: String,
    val fileName: String
)

data class ApkPackageResult(
    val fileName: String,
    val packageName: String,
    val versionCode: Int,
    val versionName: String,
    val sizeBytes: Long,
    val entryCount: Int,
    val signatureScheme: String
)

sealed interface ApkPackagingState {
    data object Idle : ApkPackagingState
    data class Packaging(val progress: Float, val stage: String, val fileName: String) : ApkPackagingState
    data class Ready(val result: ApkPackageResult, val cachedFileName: String) : ApkPackagingState
    data class Failed(val message: String) : ApkPackagingState
}
