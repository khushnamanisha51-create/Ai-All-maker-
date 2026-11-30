package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ApkPackagingState
import com.example.data.model.ExportUiState
import com.example.data.model.GenerationUiState
import com.example.data.model.ProjectItem
import com.example.data.model.ProjectType
import com.example.localization.UiStrings
import com.example.ui.components.ApkPackagingBanner
import com.example.ui.components.ExportProgressBanner
import com.example.ui.components.FirebaseSampleNoticeBanner
import com.example.ui.components.OrbitalGenerationAnimation
import com.example.ui.components.ProjectTypeBadge
import com.example.ui.components.accentColor
import com.example.ui.theme.ActionOpenGreen
import com.example.ui.theme.AndroidGreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProjectScreen(
    project: ProjectItem,
    editInstruction: String,
    generationState: GenerationUiState,
    exportState: ExportUiState,
    apkPackagingState: ApkPackagingState,
    hasCompletedUpdate: Boolean,
    strings: UiStrings,
    onBack: () -> Unit,
    onInstructionChange: (String) -> Unit,
    onGenerateUpdate: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (ProjectItem) -> Unit,
    onSave: () -> Unit,
    onDownload: (ProjectItem) -> Unit,
    onDownloadApk: (ProjectItem) -> Unit,
    onShareApk: (ProjectItem) -> Unit,
    onDismissApkBanner: () -> Unit
) {
    val accent = project.type.accentColor()
    val suggestions = remember(project.type) {
        when (project.type) {
            ProjectType.WEBSITE -> listOf(
                "Switch to clean light theme with emerald accent",
                "Add a newsletter signup & feedback section",
                "Use purple gradient hero header"
            )
            ProjectType.GAME -> listOf(
                "Increase game speed and difficulty",
                "Change ship accent color to gold",
                "Add bonus combo wave challenge"
            )
            ProjectType.ANDROID_APP -> listOf(
                "Add a dark analytics dashboard card",
                "Add quick export & notifications module",
                "Use purple Material 3 accent theme"
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("edit_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backBtn)
                    }
                },
                title = {
                    Text(
                        text = "${strings.editBtn}: ${project.name}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (generationState !is GenerationUiState.Running) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    tonalElevation = 8.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = onGenerateUpdate,
                            enabled = editInstruction.isNotBlank(),
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("generate_update_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = strings.generateUpdateBtn, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.generateUpdateBtn,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProjectTypeBadge(type = project.type)
                    Text(
                        text = "Current: v${project.currentVersion}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = strings.editTitlePrompt,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = editInstruction,
                    onValueChange = onInstructionChange,
                    placeholder = { Text(strings.editDescPlaceholder) },
                    minLines = 5,
                    maxLines = 9,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_instruction_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    suggestions.forEach { chipText ->
                        AssistChip(
                            onClick = { onInstructionChange(chipText) },
                            label = { Text(chipText) }
                        )
                    }
                }

                when (generationState) {
                    is GenerationUiState.Running -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OrbitalGenerationAnimation(
                                accentColor = accent,
                                progress = generationState.progress.fraction
                            )
                            Text(
                                text = generationState.progress.stageTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            LinearProgressIndicator(
                                progress = { generationState.progress.fraction },
                                color = accent,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    is GenerationUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = generationState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Button(onClick = onRetry) {
                                    Icon(Icons.Filled.Refresh, contentDescription = strings.retryBtn)
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.retryBtn)
                                }
                            }
                        }
                    }

                    is GenerationUiState.Success -> if (hasCompletedUpdate) {
                        val updated = generationState.project
                        val downloadLabel = when (updated.type) {
                            ProjectType.WEBSITE -> strings.downloadHtmlLabel
                            ProjectType.ANDROID_APP -> strings.downloadAndroidLabel
                            ProjectType.GAME -> strings.downloadGameLabel
                        }

                        FirebaseSampleNoticeBanner(text = strings.firebaseNoticeShort)
                        ExportProgressBanner(exportState = exportState)
                        ApkPackagingBanner(
                            apkState = apkPackagingState,
                            readyTitle = strings.apkReadyTitle,
                            installHint = strings.apkInstallHint,
                            shareLabel = strings.shareApkLabel,
                            onShareApk = { onShareApk(updated) },
                            onDismiss = onDismissApkBanner
                        )

                        Button(
                            onClick = { onOpen(updated) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ActionOpenGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("edit_open_button")
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = strings.openBtn)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.openBtn, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { onDownloadApk(updated) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AndroidGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("edit_download_apk_button")
                        ) {
                            Icon(Icons.Filled.Android, contentDescription = strings.downloadApkLabel)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.downloadApkLabel, fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSave,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("edit_save_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = strings.saveBtn, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.saveBtn)
                            }
                            OutlinedButton(
                                onClick = { onDownload(updated) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("edit_download_button")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = downloadLabel, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(downloadLabel, maxLines = 1)
                            }
                        }
                    }

                    GenerationUiState.Idle -> Unit
                }
            }
        }
    }
}
