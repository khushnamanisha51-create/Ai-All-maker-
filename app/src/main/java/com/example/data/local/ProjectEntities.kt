package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.ProjectItem
import com.example.data.model.ProjectType
import com.example.data.model.ProjectVersion
import com.example.data.model.UserAccount

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val ownerEmail: String,
    val name: String,
    val typeId: String,
    val description: String,
    val previewHtml: String,
    val sourceCode: String,
    val secondaryCode: String,
    val currentVersion: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val detectedIssueCount: Int
) {
    fun toDomain(): ProjectItem = ProjectItem(
        id = id,
        ownerEmail = ownerEmail,
        name = name,
        type = ProjectType.fromId(typeId),
        description = description,
        previewHtml = previewHtml,
        sourceCode = sourceCode,
        secondaryCode = secondaryCode,
        currentVersion = currentVersion,
        createdAt = createdAt,
        updatedAt = updatedAt,
        detectedIssueCount = detectedIssueCount
    )
}

fun ProjectItem.toEntity(): ProjectEntity = ProjectEntity(
    id = id,
    ownerEmail = ownerEmail,
    name = name,
    typeId = type.id,
    description = description,
    previewHtml = previewHtml,
    sourceCode = sourceCode,
    secondaryCode = secondaryCode,
    currentVersion = currentVersion,
    createdAt = createdAt,
    updatedAt = updatedAt,
    detectedIssueCount = detectedIssueCount
)

@Entity(
    tableName = "project_versions",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class ProjectVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: String,
    val versionNumber: Int,
    val summary: String,
    val previewHtml: String,
    val sourceCode: String,
    val secondaryCode: String,
    val createdAt: Long
) {
    fun toDomain(): ProjectVersion = ProjectVersion(
        id = id,
        projectId = projectId,
        versionNumber = versionNumber,
        summary = summary,
        previewHtml = previewHtml,
        sourceCode = sourceCode,
        secondaryCode = secondaryCode,
        createdAt = createdAt
    )
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val email: String,
    val displayName: String,
    val countryCode: String,
    val languageCode: String,
    val createdAt: Long
) {
    fun toDomain(): UserAccount = UserAccount(
        email = email,
        displayName = displayName,
        countryCode = countryCode,
        languageCode = languageCode,
        createdAt = createdAt
    )
}
