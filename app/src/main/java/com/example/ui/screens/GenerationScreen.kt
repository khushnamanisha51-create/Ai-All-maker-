package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.ActionDeleteRed
import com.example.ui.theme.ActionOpenGreen
import com.example.ui.theme.AndroidGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenerationScreen(
    projectType: ProjectType,
    generationState: GenerationUiState,
    exportState: ExportUiState,
    apkPackagingState: ApkPackagingState,
    strings: UiStrings,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (ProjectItem) -> Unit,
    onSave: () -> Unit,
    onDownload: (ProjectItem) -> Unit,
    onDownloadApk: (ProjectItem) -> Unit,
    onShareApk: (ProjectItem) -> Unit,
    onDismissApkBanner: () -> Unit,
    onCheckErrors: (ProjectItem) -> Unit
) {
    val accent = projectType.accentColor()

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("generation_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backBtn)
                    }
                },
                title = { Text(projectType.label, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (generationState) {
                    GenerationUiState.Idle,
                    is GenerationUiState.Running -> {
                        val progress = (generationState as? GenerationUiState.Running)?.progress
                        val fraction = progress?.fraction ?: 0.08f
                        val stage = progress?.stageTitle ?: strings.generatingTitle
                        val logs = progress?.logs ?: listOf("Initializing AI studio pipeline...")

                        Spacer(Modifier.height(12.dp))
                        OrbitalGenerationAnimation(accentColor = accent, progress = fraction)
                        Text(
                            text = stage,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        LinearProgressIndicator(
                            progress = { fraction },
                            color = accent,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                logs.forEach { line ->
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is GenerationUiState.Error -> {
                        Spacer(Modifier.height(24.dp))
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = strings.generationFailedTitle,
                            tint = ActionDeleteRed,
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = strings.generationFailedTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = generationState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onRetry,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("retry_generation_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = strings.retryBtn)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.retryBtn, fontWeight = FontWeight.Bold)
                        }
                    }

                    is GenerationUiState.Success -> {
                        val project = generationState.project
                        val downloadLabel = when (project.type) {
                            ProjectType.WEBSITE -> strings.downloadHtmlLabel
                            ProjectType.ANDROID_APP -> strings.downloadAndroidLabel
                            ProjectType.GAME -> strings.downloadGameLabel
                        }

                        FirebaseSampleNoticeBanner(text = strings.firebaseNoticeShort)

                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProjectTypeBadge(type = project.type)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Ready",
                                            tint = ActionOpenGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "v${project.currentVersion} Ready",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ActionOpenGreen
                                        )
                                    }
                                }
                                Text(
                                    text = project.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = project.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        ExportProgressBanner(exportState = exportState)
                        ApkPackagingBanner(
                            apkState = apkPackagingState,
                            readyTitle = strings.apkReadyTitle,
                            installHint = strings.apkInstallHint,
                            shareLabel = strings.shareApkLabel,
                            onShareApk = { onShareApk(project) },
                            onDismiss = onDismissApkBanner
                        )

                        Button(
                            onClick = { onOpen(project) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ActionOpenGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("generation_open_button")
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = strings.openBtn)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.openBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { onDownloadApk(project) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AndroidGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("generation_download_apk_button")
                        ) {
                            Icon(Icons.Filled.Android, contentDescription = strings.downloadApkLabel)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.downloadApkLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                                    .height(50.dp)
                                    .testTag("generation_save_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = strings.saveBtn, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.saveBtn, fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = { onDownload(project) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(50.dp)
                                    .testTag("generation_download_button")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = downloadLabel, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(downloadLabel, maxLines = 1, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        OutlinedButton(
                            onClick = { onCheckErrors(project) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generation_error_check_button")
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = strings.errorCheckBtn, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.errorCheckBtn)
                        }
                    }
                }
            }
        }
    }
}
