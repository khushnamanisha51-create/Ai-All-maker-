package com.example.data.ai

import com.example.data.model.CodeDiagnostic
import com.example.data.model.GenerationProgress
import com.example.data.model.ProjectItem
import com.example.data.model.ProjectType
import kotlinx.coroutines.flow.Flow

sealed interface AiStreamEvent {
    data class Progress(val value: GenerationProgress) : AiStreamEvent
    data class Completed(val project: ProjectItem, val summary: String) : AiStreamEvent
}

interface AiRepository {
    val isUsingSamplePlaceholder: Boolean

    fun generateProject(
        ownerEmail: String,
        name: String,
        type: ProjectType,
        description: String,
        languageCode: String,
        simulateFailure: Boolean = false
    ): Flow<AiStreamEvent>

    fun updateProject(
        existingProject: ProjectItem,
        editInstruction: String,
        languageCode: String
    ): Flow<AiStreamEvent>

    fun inspectErrors(project: ProjectItem): List<CodeDiagnostic>

    fun autoFixErrors(project: ProjectItem): Pair<ProjectItem, List<String>>
}
