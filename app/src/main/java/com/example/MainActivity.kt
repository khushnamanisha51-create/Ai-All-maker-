package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.export.ApkPackager
import com.example.data.export.ProjectExporter
import com.example.data.model.ProjectItem
import com.example.localization.stringsForLanguage
import com.example.ui.MainViewModel
import com.example.ui.components.AccountLoginDialog
import com.example.ui.components.ErrorDiagnosticsDialog
import com.example.ui.components.ExportProjectDialog
import com.example.ui.components.VersionHistoryDialog
import com.example.ui.screens.CreateProjectScreen
import com.example.ui.screens.EditProjectScreen
import com.example.ui.screens.GenerationScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProjectPreviewScreen
import com.example.ui.screens.SavedProjectsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.AiAllMakerTheme

object Routes {
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val SAVED = "saved"
    const val CREATE = "create"
    const val GENERATION = "generation"
    const val PREVIEW = "preview"
    const val EDIT = "edit"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()

            AiAllMakerTheme(darkTheme = prefs.darkTheme) {
                AiAllMakerApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun AiAllMakerApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedType.collectAsStateWithLifecycle()
    val draftName by viewModel.draftName.collectAsStateWithLifecycle()
    val draftDescription by viewModel.draftDescription.collectAsStateWithLifecycle()
    val editInstruction by viewModel.editInstruction.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val activeVersions by viewModel.activeProjectVersions.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val apkPackagingState by viewModel.apkPackagingState.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val strings = remember(prefs.languageCode) { stringsForLanguage(prefs.languageCode) }

    var showAccountDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var exportDialogProject by remember { mutableStateOf<ProjectItem?>(null) }
    var editUpdateTriggered by remember { mutableStateOf(false) }
    var pendingExportProject by remember { mutableStateOf<ProjectItem?>(null) }
    var pendingApkProject by remember { mutableStateOf<ProjectItem?>(null) }

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val target = pendingExportProject
        if (uri != null && target != null) {
            viewModel.exportProject(context, target, uri)
        }
        pendingExportProject = null
    }

    val exportApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ApkPackager.APK_MIME_TYPE)
    ) { uri ->
        val target = pendingApkProject
        if (uri != null && target != null) {
            viewModel.packageAndDownloadApk(context, target, uri)
        }
        pendingApkProject = null
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(context, uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackup(context, uri)
        }
    }

    fun launchProjectDownload(project: ProjectItem) {
        pendingExportProject = project
        exportDocumentLauncher.launch(ProjectExporter.suggestedFileName(project))
    }

    fun launchApkDownload(project: ProjectItem) {
        pendingApkProject = project
        exportApkLauncher.launch(ApkPackager.suggestedApkFileName(project))
    }

    fun launchApkShare(project: ProjectItem) {
        viewModel.packageAndShareApk(context, project) { shareIntent ->
            context.startActivity(Intent.createChooser(shareIntent, strings.shareApkLabel))
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    if (showAccountDialog) {
        AccountLoginDialog(
            activeName = prefs.activeAccountName,
            activeEmail = prefs.activeAccountEmail,
            savedAccounts = accounts,
            strings = strings,
            onDismiss = { showAccountDialog = false },
            onSignIn = { name, email -> viewModel.signInOrCreateAccount(name, email) },
            onSignOut = { viewModel.signOutToGuest() }
        )
    }

    if (showHistoryDialog) {
        VersionHistoryDialog(
            versions = activeVersions,
            strings = strings,
            onDismiss = { showHistoryDialog = false },
            onRestore = { version -> viewModel.restoreVersion(version) }
        )
    }

    if (showDiagnosticsDialog) {
        ErrorDiagnosticsDialog(
            diagnostics = diagnostics,
            strings = strings,
            onDismiss = { showDiagnosticsDialog = false },
            onAutoFix = { viewModel.autoFixActiveProject() }
        )
    }

    exportDialogProject?.let { targetProject ->
        ExportProjectDialog(
            project = targetProject,
            strings = strings,
            onDismiss = { exportDialogProject = null },
            onDownloadApk = { launchApkDownload(targetProject) },
            onShareApk = { launchApkShare(targetProject) },
            onExportSource = { launchProjectDownload(targetProject) }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.WELCOME
            ) {
                composable(Routes.WELCOME) {
                    WelcomeScreen(
                        initialCountryCode = prefs.countryCode,
                        initialLanguageCode = prefs.languageCode,
                        activeAccountName = prefs.activeAccountName,
                        onOpenAccountDialog = { showAccountDialog = true },
                        onContinue = { country, language ->
                            viewModel.setCountryAndLanguage(country, language, completedWelcome = true)
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.WELCOME) { inclusive = false }
                            }
                        }
                    )
                }

                composable(Routes.HOME) {
                    HomeScreen(
                        strings = strings,
                        countryCode = prefs.countryCode,
                        languageCode = prefs.languageCode,
                        accountName = prefs.activeAccountName,
                        savedProjects = savedProjects,
                        onCreateProject = { type ->
                            viewModel.prepareCreate(type)
                            navController.navigate(Routes.CREATE)
                        },
                        onOpenProject = { project ->
                            viewModel.openProject(project)
                            navController.navigate(Routes.PREVIEW)
                        },
                        onOpenSavedProjects = {
                            navController.navigate(Routes.SAVED)
                        },
                        onOpenAccountDialog = { showAccountDialog = true },
                        onOpenWelcomeSettings = {
                            navController.navigate(Routes.WELCOME)
                        },
                        onToggleTheme = { viewModel.toggleDarkTheme() }
                    )
                }

                composable(Routes.SAVED) {
                    SavedProjectsScreen(
                        projects = savedProjects,
                        autoSaveEnabled = prefs.autoSaveEnabled,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                        onToggleAutoSave = { viewModel.toggleAutoSave(it) },
                        onExportBackup = {
                            exportBackupLauncher.launch("ai_all_maker_backup.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                        onOpenProject = { project ->
                            viewModel.openProject(project)
                            navController.navigate(Routes.PREVIEW)
                        },
                        onDeleteProject = { project ->
                            viewModel.deleteProject(project.id)
                        },
                        onRenameProject = { project, newName ->
                            viewModel.renameProject(project.id, newName)
                        },
                        onViewHistory = { project ->
                            viewModel.openProject(project)
                            showHistoryDialog = true
                        }
                    )
                }

                composable(Routes.CREATE) {
                    CreateProjectScreen(
                        selectedType = selectedType,
                        projectName = draftName,
                        projectDescription = draftDescription,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                        onSelectType = { viewModel.updateDraftType(it) },
                        onNameChange = { viewModel.updateDraftName(it) },
                        onDescriptionChange = { viewModel.updateDraftDescription(it) },
                        onGenerate = { simulateFailure ->
                            viewModel.startGeneration(simulateFailure = simulateFailure)
                            navController.navigate(Routes.GENERATION)
                        }
                    )
                }

                composable(Routes.GENERATION) {
                    GenerationScreen(
                        projectType = selectedType,
                        generationState = generationState,
                        exportState = exportState,
                        apkPackagingState = apkPackagingState,
                        strings = strings,
                        onBack = { navController.popBackStack() },
                        onRetry = { viewModel.retryLastGeneration() },
                        onOpen = { project ->
                            viewModel.openProject(project)
                            navController.navigate(Routes.PREVIEW)
                        },
                        onSave = { viewModel.saveActiveProject("Saved from generation") },
                        onDownload = { project -> launchProjectDownload(project) },
                        onDownloadApk = { project -> launchApkDownload(project) },
                        onShareApk = { project -> launchApkShare(project) },
                        onDismissApkBanner = { viewModel.resetApkPackagingState() },
                        onCheckErrors = { project ->
                            viewModel.inspectProjectErrors(project)
                            showDiagnosticsDialog = true
                        }
                    )
                }

                composable(Routes.PREVIEW) {
                    val project = activeProject
                    if (project != null) {
                        ProjectPreviewScreen(
                            project = project,
                            exportState = exportState,
                            apkPackagingState = apkPackagingState,
                            strings = strings,
                            onBack = { navController.popBackStack() },
                            onEdit = {
                                editUpdateTriggered = false
                                viewModel.updateEditInstruction("")
                                viewModel.resetExportState()
                                navController.navigate(Routes.EDIT)
                            },
                            onDownload = { exportDialogProject = project },
                            onShareApk = { launchApkShare(project) },
                            onDismissApkBanner = { viewModel.resetApkPackagingState() },
                            onViewHistory = { showHistoryDialog = true },
                            onCheckErrors = {
                                viewModel.inspectProjectErrors(project)
                                showDiagnosticsDialog = true
                            },
                            onCodeCopied = {
                                viewModel.showMessage("Source code copied to clipboard")
                            }
                        )
                    }
                }

                composable(Routes.EDIT) {
                    val project = activeProject
                    if (project != null) {
                        EditProjectScreen(
                            project = project,
                            editInstruction = editInstruction,
                            generationState = generationState,
                            exportState = exportState,
                            apkPackagingState = apkPackagingState,
                            hasCompletedUpdate = editUpdateTriggered,
                            strings = strings,
                            onBack = { navController.popBackStack() },
                            onInstructionChange = { viewModel.updateEditInstruction(it) },
                            onGenerateUpdate = {
                                editUpdateTriggered = true
                                viewModel.startEditUpdate()
                            },
                            onRetry = { viewModel.retryLastGeneration() },
                            onOpen = { updated ->
                                viewModel.openProject(updated)
                                navController.popBackStack()
                            },
                            onSave = { viewModel.saveActiveProject("Saved after edit") },
                            onDownload = { updated -> launchProjectDownload(updated) },
                            onDownloadApk = { updated -> launchApkDownload(updated) },
                            onShareApk = { updated -> launchApkShare(updated) },
                            onDismissApkBanner = { viewModel.resetApkPackagingState() }
                        )
                    }
                }
            }
        }
    }
}
