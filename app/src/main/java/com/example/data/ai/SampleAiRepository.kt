package com.example.data.ai

import com.example.data.model.CodeDiagnostic
import com.example.data.model.GenerationProgress
import com.example.data.model.ProjectItem
import com.example.data.model.ProjectType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.UUID

class SampleAiRepository : AiRepository {
    override val isUsingSamplePlaceholder: Boolean = true

    override fun generateProject(
        ownerEmail: String,
        name: String,
        type: ProjectType,
        description: String,
        languageCode: String,
        simulateFailure: Boolean
    ): Flow<AiStreamEvent> = flow {
        val logs = mutableListOf<String>()
        val cleanName = name.trim().ifBlank { "Untitled ${type.label}" }

        suspend fun emitStep(fraction: Float, stage: String, log: String) {
            logs.add(log)
            emit(AiStreamEvent.Progress(GenerationProgress(fraction, stage, logs.toList())))
            delay(360L)
        }

        emitStep(0.18f, "Understanding prompt...", "[Sample AI] Parsing requirements for \"$cleanName\"")
        emitStep(0.42f, "Designing architecture...", "[Builder] Selecting ${type.label} component graph")

        if (simulateFailure) {
            delay(300L)
            throw IllegalStateException("Sample AI connection interrupted. Tap Retry to resume generation.")
        }

        emitStep(0.68f, "Generating source code...", "[Codegen] Writing interactive UI, logic, and styles")

        val previewHtml: String
        val sourceCode: String
        val secondaryCode: String

        when (type) {
            ProjectType.WEBSITE -> {
                previewHtml = ProjectTemplates.buildWebsiteHtml(cleanName, description)
                sourceCode = previewHtml
                secondaryCode = "/* Responsive CSS & Vanilla JS bundled in index.html */"
            }
            ProjectType.GAME -> {
                previewHtml = ProjectTemplates.buildGameHtml(cleanName, description)
                sourceCode = previewHtml
                secondaryCode = "// HTML5 2D Canvas Game Loop (60 FPS)"
            }
            ProjectType.ANDROID_APP -> {
                previewHtml = ProjectTemplates.buildAndroidPreviewHtml(cleanName, description)
                sourceCode = ProjectTemplates.buildAndroidKotlinCode(cleanName, description)
                secondaryCode = buildGradleSnippet(cleanName)
            }
        }

        emitStep(0.88f, "Running error detection...", "[Check] Verifying tags, braces, and mobile viewport")
        val now = System.currentTimeMillis()
        val initialProject = ProjectItem(
            id = UUID.randomUUID().toString(),
            ownerEmail = ownerEmail,
            name = cleanName,
            type = type,
            description = description.trim(),
            previewHtml = previewHtml,
            sourceCode = sourceCode,
            secondaryCode = secondaryCode,
            currentVersion = 1,
            createdAt = now,
            updatedAt = now,
            detectedIssueCount = 0
        )
        val (fixedProject, _) = CodeDiagnosticsEngine.autoFix(initialProject)

        emitStep(1.0f, "Build ready!", "[Done] Sample ${type.label} packaged for preview & export")
        emit(AiStreamEvent.Completed(fixedProject, "Initial sample generation for $cleanName"))
    }

    override fun updateProject(
        existingProject: ProjectItem,
        editInstruction: String,
        languageCode: String
    ): Flow<AiStreamEvent> = flow {
        val logs = mutableListOf<String>()
        suspend fun emitStep(fraction: Float, stage: String, log: String) {
            logs.add(log)
            emit(AiStreamEvent.Progress(GenerationProgress(fraction, stage, logs.toList())))
            delay(320L)
        }

        emitStep(0.22f, "Reading existing project...", "[Context] Loaded ${existingProject.name} (v${existingProject.currentVersion})")
        emitStep(0.54f, "Applying requested changes...", "[Update] Preserving existing features while adding: ${editInstruction.take(60)}")

        val lower = editInstruction.lowercase()
        val useLightMode = lower.contains("light") || lower.contains("white")
        val accent = when {
            lower.contains("red") || lower.contains("coral") -> "#EF4444"
            lower.contains("green") || lower.contains("emerald") -> "#10B981"
            lower.contains("purple") || lower.contains("violet") -> "#8B5CF6"
            lower.contains("gold") || lower.contains("amber") -> "#F59E0B"
            else -> when (existingProject.type) {
                ProjectType.ANDROID_APP -> "#10B981"
                ProjectType.WEBSITE -> "#3B82F6"
                ProjectType.GAME -> "#F97316"
            }
        }
        val speedBoost = if (lower.contains("fast") || lower.contains("hard") || lower.contains("speed")) 1.4 else 1.0
        val featureTag = editInstruction.trim().take(70)
        val combinedFeatures = listOf(featureTag)

        val updatedHtml: String
        val updatedSource: String

        when (existingProject.type) {
            ProjectType.WEBSITE -> {
                updatedHtml = ProjectTemplates.buildWebsiteHtml(
                    projectName = existingProject.name,
                    description = "${existingProject.description} | Updated: $featureTag",
                    accentHex = accent,
                    darkMode = !useLightMode,
                    extraFeatures = combinedFeatures
                )
                updatedSource = updatedHtml
            }
            ProjectType.GAME -> {
                updatedHtml = ProjectTemplates.buildGameHtml(
                    projectName = existingProject.name,
                    description = existingProject.description,
                    accentHex = accent,
                    speedMultiplier = speedBoost,
                    extraFeatures = combinedFeatures
                )
                updatedSource = updatedHtml
            }
            ProjectType.ANDROID_APP -> {
                updatedHtml = ProjectTemplates.buildAndroidPreviewHtml(
                    projectName = existingProject.name,
                    description = "${existingProject.description} • Updated: $featureTag",
                    accentHex = accent,
                    extraFeatures = combinedFeatures
                )
                updatedSource = ProjectTemplates.buildAndroidKotlinCode(
                    projectName = existingProject.name,
                    description = existingProject.description,
                    extraFeatures = combinedFeatures
                )
            }
        }

        emitStep(0.85f, "Verifying updated build...", "[Check] Preserved core structure & validated output")
        val updated = existingProject.copy(
            previewHtml = updatedHtml,
            sourceCode = updatedSource,
            updatedAt = System.currentTimeMillis()
        )
        val (fixed, _) = CodeDiagnosticsEngine.autoFix(updated)
        emitStep(1.0f, "Update complete!", "[Done] Ready to Open, Save, or Download")
        emit(AiStreamEvent.Completed(fixed, "Update: $featureTag"))
    }

    override fun inspectErrors(project: ProjectItem): List<CodeDiagnostic> =
        CodeDiagnosticsEngine.inspect(project)

    override fun autoFixErrors(project: ProjectItem): Pair<ProjectItem, List<String>> =
        CodeDiagnosticsEngine.autoFix(project)

    private fun buildGradleSnippet(appName: String): String = """
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.example.generated"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.example.${appName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "app" }}"
        minSdk = 24
        targetSdk = 35
    }
}
    """.trimIndent()
}
