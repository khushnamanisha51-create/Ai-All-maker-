package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.AiStreamEvent
import com.example.data.ai.SampleAiRepository
import com.example.data.export.ApkPackager
import com.example.data.export.ProjectExporter
import com.example.data.local.AppDatabase
import com.example.data.local.ProjectRepository
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.UserPrefs
import com.example.data.model.ApkPackagingState
import com.example.data.model.CodeDiagnostic
import com.example.data.model.ExportUiState
import com.example.data.model.GenerationUiState
import com.example.data.model.ProjectItem
import com.example.data.model.ProjectType
import com.example.data.model.ProjectVersion
import com.example.data.model.UserAccount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsStore = UserPreferencesDataStore(application)
    private val repository = ProjectRepository(AppDatabase.getInstance(application).projectDao())
    val aiRepository: AiRepository = SampleAiRepository()

    val prefs: StateFlow<UserPrefs> = prefsStore.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPrefs()
    )

    val savedProjects: StateFlow<List<ProjectItem>> = prefs
        .flatMapLatest { repository.observeProjects(it.activeAccountEmail) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<UserAccount>> = repository.observeAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedType = MutableStateFlow(ProjectType.ANDROID_APP)
    val selectedType: StateFlow<ProjectType> = _selectedType.asStateFlow()

    private val _draftName = MutableStateFlow("")
    val draftName: StateFlow<String> = _draftName.asStateFlow()

    private val _draftDescription = MutableStateFlow("")
    val draftDescription: StateFlow<String> = _draftDescription.asStateFlow()

    private val _editInstruction = MutableStateFlow("")
    val editInstruction: StateFlow<String> = _editInstruction.asStateFlow()

    private val _activeProject = MutableStateFlow<ProjectItem?>(null)
    val activeProject: StateFlow<ProjectItem?> = _activeProject.asStateFlow()

    val activeProjectVersions: StateFlow<List<ProjectVersion>> = _activeProject
        .flatMapLatest { project ->
            if (project == null) flowOf(emptyList()) else repository.observeVersions(project.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _apkPackagingState = MutableStateFlow<ApkPackagingState>(ApkPackagingState.Idle)
    val apkPackagingState: StateFlow<ApkPackagingState> = _apkPackagingState.asStateFlow()

    private val _diagnostics = MutableStateFlow<List<CodeDiagnostic>>(emptyList())
    val diagnostics: StateFlow<List<CodeDiagnostic>> = _diagnostics.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var generationJob: Job? = null
    private var lastWasEdit: Boolean = false

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun showMessage(message: String) {
        _statusBanner.value = message
    }

    fun resetExportState() {
        _exportState.value = ExportUiState.Idle
        _apkPackagingState.value = ApkPackagingState.Idle
    }

    fun resetApkPackagingState() {
        _apkPackagingState.value = ApkPackagingState.Idle
    }

    fun setCountryAndLanguage(countryCode: String, languageCode: String, completedWelcome: Boolean = true) {
        viewModelScope.launch {
            prefsStore.setCountryAndLanguage(countryCode, languageCode, completedWelcome)
        }
    }

    fun toggleAutoSave(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setAutoSave(enabled) }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch { prefsStore.setDarkTheme(!prefs.value.darkTheme) }
    }

    fun signInOrCreateAccount(name: String, email: String) {
        val cleanEmail = email.trim().lowercase()
        val cleanName = name.trim().ifBlank { cleanEmail.substringBefore("@") }
        if (cleanEmail.isBlank()) return
        viewModelScope.launch {
            val account = UserAccount(
                email = cleanEmail,
                displayName = cleanName,
                countryCode = prefs.value.countryCode,
                languageCode = prefs.value.languageCode,
                createdAt = System.currentTimeMillis()
            )
            repository.saveAccount(account)
            prefsStore.setActiveAccount(cleanEmail, cleanName)
            _statusBanner.value = "Signed in as $cleanName"
        }
    }

    fun signOutToGuest() {
        viewModelScope.launch {
            prefsStore.setActiveAccount("guest@local.studio", "Creator Guest")
            _statusBanner.value = "Switched to Local Creator Guest"
        }
    }

    fun prepareCreate(type: ProjectType) {
        _selectedType.value = type
        _draftName.value = ""
        _draftDescription.value = ""
        _generationState.value = GenerationUiState.Idle
    }

    fun updateDraftType(type: ProjectType) {
        _selectedType.value = type
    }

    fun updateDraftName(name: String) {
        _draftName.value = name
    }

    fun updateDraftDescription(desc: String) {
        _draftDescription.value = desc
    }

    fun updateEditInstruction(text: String) {
        _editInstruction.value = text
    }

    fun startGeneration(simulateFailure: Boolean = false) {
        lastWasEdit = false
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _generationState.value = GenerationUiState.Idle
            _exportState.value = ExportUiState.Idle
            try {
                aiRepository.generateProject(
                    ownerEmail = prefs.value.activeAccountEmail,
                    name = _draftName.value,
                    type = _selectedType.value,
                    description = _draftDescription.value,
                    languageCode = prefs.value.languageCode,
                    simulateFailure = simulateFailure
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Progress -> {
                            _generationState.value = GenerationUiState.Running(event.value)
                        }
                        is AiStreamEvent.Completed -> {
                            val finalProject = if (prefs.value.autoSaveEnabled) {
                                repository.saveProjectWithVersion(event.project, event.summary)
                            } else {
                                event.project
                            }
                            _activeProject.value = finalProject
                            _generationState.value = GenerationUiState.Success(finalProject, event.summary)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _generationState.value = GenerationUiState.Error(
                    e.localizedMessage ?: "Generation failed. Please retry."
                )
            }
        }
    }

    fun startEditUpdate() {
        val current = _activeProject.value ?: return
        val instruction = _editInstruction.value.trim()
        if (instruction.isBlank()) return
        lastWasEdit = true
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _exportState.value = ExportUiState.Idle
            try {
                aiRepository.updateProject(
                    existingProject = current,
                    editInstruction = instruction,
                    languageCode = prefs.value.languageCode
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Progress -> {
                            _generationState.value = GenerationUiState.Running(event.value)
                        }
                        is AiStreamEvent.Completed -> {
                            val finalProject = if (prefs.value.autoSaveEnabled) {
                                repository.saveProjectWithVersion(event.project, event.summary)
                            } else {
                                event.project.copy(currentVersion = current.currentVersion + 1)
                            }
                            _activeProject.value = finalProject
                            _generationState.value = GenerationUiState.Success(finalProject, event.summary)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _generationState.value = GenerationUiState.Error(
                    e.localizedMessage ?: "Update failed. Please retry."
                )
            }
        }
    }

    fun retryLastGeneration() {
        if (lastWasEdit) startEditUpdate() else startGeneration(simulateFailure = false)
    }

    fun saveActiveProject(summary: String = "Manual save") {
        val current = _activeProject.value ?: return
        viewModelScope.launch {
            val saved = repository.saveProjectWithVersion(current, summary)
            _activeProject.value = saved
            _statusBanner.value = "Saved \"${saved.name}\" (v${saved.currentVersion})"
        }
    }

    fun openProject(project: ProjectItem) {
        _activeProject.value = project
        _editInstruction.value = ""
        _exportState.value = ExportUiState.Idle
        _apkPackagingState.value = ApkPackagingState.Idle
        _diagnostics.value = aiRepository.inspectErrors(project)
    }

    fun renameProject(projectId: String, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renameProject(projectId, newName)
            if (_activeProject.value?.id == projectId) {
                _activeProject.value = _activeProject.value?.copy(name = newName.trim())
            }
            _statusBanner.value = "Renamed to \"${newName.trim()}\""
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            if (_activeProject.value?.id == projectId) {
                _activeProject.value = null
            }
            _statusBanner.value = "Project deleted"
        }
    }

    fun restoreVersion(version: ProjectVersion) {
        val current = _activeProject.value ?: return
        viewModelScope.launch {
            val restored = repository.restoreVersion(current, version)
            _activeProject.value = restored
            _statusBanner.value = "Restored v${version.versionNumber} as v${restored.currentVersion}"
        }
    }

    fun inspectProjectErrors(project: ProjectItem) {
        _diagnostics.value = aiRepository.inspectErrors(project)
    }

    fun autoFixActiveProject() {
        val current = _activeProject.value ?: return
        viewModelScope.launch {
            val (fixed, fixes) = aiRepository.autoFixErrors(current)
            val saved = if (prefs.value.autoSaveEnabled) {
                repository.saveProjectWithVersion(
                    fixed,
                    if (fixes.isEmpty()) "Verified clean" else "Auto-fix: ${fixes.joinToString()}"
                )
            } else {
                fixed
            }
            _activeProject.value = saved
            _diagnostics.value = aiRepository.inspectErrors(saved)
            _statusBanner.value = if (fixes.isEmpty()) "No issues needed fixing" else "Fixed ${fixes.size} issue(s)"
        }
    }

    fun exportProject(context: Context, project: ProjectItem, uri: Uri) {
        viewModelScope.launch {
            ProjectExporter.exportToUri(context, project, uri)
                .catch { e ->
                    _exportState.value = ExportUiState.Failed(e.localizedMessage ?: "Export failed")
                }
                .collect { state ->
                    _exportState.value = state
                }
        }
    }

    fun packageAndDownloadApk(context: Context, project: ProjectItem, uri: Uri) {
        viewModelScope.launch {
            ApkPackager.packageToUri(context, project, uri)
                .catch { e ->
                    _apkPackagingState.value = ApkPackagingState.Failed(
                        e.localizedMessage ?: "APK packaging failed"
                    )
                }
                .collect { state ->
                    _apkPackagingState.value = state
                }
        }
    }

    fun packageAndShareApk(
        context: Context,
        project: ProjectItem,
        onShareIntentReady: (Intent) -> Unit
    ) {
        viewModelScope.launch {
            ApkPackager.packageToCacheFile(context, project)
                .catch { e ->
                    _apkPackagingState.value = ApkPackagingState.Failed(
                        e.localizedMessage ?: "APK packaging failed"
                    )
                }
                .collect { state ->
                    _apkPackagingState.value = state
                    if (state is ApkPackagingState.Ready) {
                        val file = ApkPackager.getCachedApkFile(context, state.cachedFileName)
                        val shareIntent = ApkPackager.createShareApkIntent(context, file, project.name)
                        onShareIntentReady(shareIntent)
                    }
                }
        }
    }

    fun exportBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val json = repository.exportBackupJson(savedProjects.value)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    }
                }
                _statusBanner.value = "Backup exported (${savedProjects.value.size} projects)"
            } catch (e: Exception) {
                _statusBanner.value = "Backup failed: ${e.localizedMessage}"
            }
        }
    }

    fun importBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Cannot read backup file")
                }
                val count = repository.importBackupJson(json, prefs.value.activeAccountEmail)
                _statusBanner.value = "Restored $count project(s) from backup"
            } catch (e: Exception) {
                _statusBanner.value = "Restore failed: ${e.localizedMessage}"
            }
        }
    }
}
