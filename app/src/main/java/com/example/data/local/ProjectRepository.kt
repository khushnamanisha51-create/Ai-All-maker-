package com.example.data.local

import com.example.data.model.ProjectItem
import com.example.data.model.ProjectType
import com.example.data.model.ProjectVersion
import com.example.data.model.UserAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class ProjectRepository(private val dao: ProjectDao) {

    fun observeProjects(ownerEmail: String): Flow<List<ProjectItem>> =
        dao.observeProjectsForOwner(ownerEmail).map { list -> list.map { it.toDomain() } }

    fun observeVersions(projectId: String): Flow<List<ProjectVersion>> =
        dao.observeVersionsForProject(projectId).map { list -> list.map { it.toDomain() } }

    fun observeAccounts(): Flow<List<UserAccount>> =
        dao.observeAccounts().map { list -> list.map { it.toDomain() } }

    suspend fun saveAccount(account: UserAccount) {
        dao.upsertAccount(
            AccountEntity(
                email = account.email,
                displayName = account.displayName,
                countryCode = account.countryCode,
                languageCode = account.languageCode,
                createdAt = account.createdAt
            )
        )
    }

    suspend fun saveProjectWithVersion(
        project: ProjectItem,
        versionSummary: String
    ): ProjectItem {
        val existing = dao.getProjectById(project.id)
        val nextVersion = if (existing == null) 1 else existing.currentVersion + 1
        val now = System.currentTimeMillis()
        val finalProject = project.copy(
            currentVersion = if (existing == null) project.currentVersion.coerceAtLeast(1) else nextVersion,
            updatedAt = now
        )
        dao.upsertProject(finalProject.toEntity())
        dao.insertVersion(
            ProjectVersionEntity(
                projectId = finalProject.id,
                versionNumber = finalProject.currentVersion,
                summary = versionSummary,
                previewHtml = finalProject.previewHtml,
                sourceCode = finalProject.sourceCode,
                secondaryCode = finalProject.secondaryCode,
                createdAt = now
            )
        )
        return finalProject
    }

    suspend fun restoreVersion(project: ProjectItem, version: ProjectVersion): ProjectItem {
        return saveProjectWithVersion(
            project = project.copy(
                previewHtml = version.previewHtml,
                sourceCode = version.sourceCode,
                secondaryCode = version.secondaryCode
            ),
            versionSummary = "Restored from v${version.versionNumber}: ${version.summary}"
        )
    }

    suspend fun renameProject(projectId: String, newName: String) {
        dao.renameProject(projectId, newName.trim(), System.currentTimeMillis())
    }

    suspend fun deleteProject(projectId: String) {
        dao.deleteProjectById(projectId)
    }

    suspend fun exportBackupJson(projects: List<ProjectItem>): String {
        val root = JSONObject()
        root.put("app", "AI All Maker")
        root.put("exportedAt", System.currentTimeMillis())
        val projectsArray = JSONArray()
        for (p in projects) {
            val pObj = JSONObject().apply {
                put("id", p.id)
                put("ownerEmail", p.ownerEmail)
                put("name", p.name)
                put("typeId", p.type.id)
                put("description", p.description)
                put("previewHtml", p.previewHtml)
                put("sourceCode", p.sourceCode)
                put("secondaryCode", p.secondaryCode)
                put("currentVersion", p.currentVersion)
                put("createdAt", p.createdAt)
                put("updatedAt", p.updatedAt)
                put("detectedIssueCount", p.detectedIssueCount)
            }
            val versions = dao.getVersionsForProjectOnce(p.id)
            val vArray = JSONArray()
            for (v in versions) {
                vArray.put(
                    JSONObject().apply {
                        put("versionNumber", v.versionNumber)
                        put("summary", v.summary)
                        put("previewHtml", v.previewHtml)
                        put("sourceCode", v.sourceCode)
                        put("secondaryCode", v.secondaryCode)
                        put("createdAt", v.createdAt)
                    }
                )
            }
            pObj.put("versions", vArray)
            projectsArray.put(pObj)
        }
        root.put("projects", projectsArray)
        return root.toString(2)
    }

    suspend fun importBackupJson(jsonText: String, targetOwnerEmail: String): Int {
        val root = JSONObject(jsonText)
        val projectsArray = root.getJSONArray("projects")
        var importedCount = 0
        for (i in 0 until projectsArray.length()) {
            val pObj = projectsArray.getJSONObject(i)
            val projectId = pObj.getString("id")
            val entity = ProjectEntity(
                id = projectId,
                ownerEmail = targetOwnerEmail,
                name = pObj.getString("name"),
                typeId = ProjectType.fromId(pObj.getString("typeId")).id,
                description = pObj.optString("description", ""),
                previewHtml = pObj.getString("previewHtml"),
                sourceCode = pObj.getString("sourceCode"),
                secondaryCode = pObj.optString("secondaryCode", ""),
                currentVersion = pObj.optInt("currentVersion", 1),
                createdAt = pObj.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = System.currentTimeMillis(),
                detectedIssueCount = pObj.optInt("detectedIssueCount", 0)
            )
            dao.upsertProject(entity)
            val vArray = pObj.optJSONArray("versions")
            if (vArray != null) {
                for (j in 0 until vArray.length()) {
                    val vObj = vArray.getJSONObject(j)
                    dao.insertVersion(
                        ProjectVersionEntity(
                            projectId = projectId,
                            versionNumber = vObj.optInt("versionNumber", 1),
                            summary = vObj.optString("summary", "Imported version"),
                            previewHtml = vObj.getString("previewHtml"),
                            sourceCode = vObj.getString("sourceCode"),
                            secondaryCode = vObj.optString("secondaryCode", ""),
                            createdAt = vObj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            importedCount++
        }
        return importedCount
    }
}
