package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.ApkPackagingState
import com.example.data.model.ExportUiState
import com.example.data.model.ProjectItem
import com.example.localization.UiStrings
import com.example.ui.components.ApkPackagingBanner
import com.example.ui.components.ExportProgressBanner
import com.example.ui.components.FirebaseSampleNoticeBanner

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectPreviewScreen(
    project: ProjectItem,
    exportState: ExportUiState,
    apkPackagingState: ApkPackagingState,
    strings: UiStrings,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDownload: () -> Unit,
    onShareApk: () -> Unit,
    onDismissApkBanner: () -> Unit,
    onViewHistory: () -> Unit,
    onCheckErrors: () -> Unit,
    onCodeCopied: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Live Preview, 1 = Source Code
    val clipboard = LocalClipboardManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("preview_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backBtn)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "${project.type.label} • v${project.currentVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onViewHistory,
                        modifier = Modifier.testTag("preview_history_button")
                    ) {
                        Icon(Icons.Filled.History, contentDescription = strings.historyBtn)
                    }
                    IconButton(
                        onClick = onCheckErrors,
                        modifier = Modifier.testTag("preview_errors_button")
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = strings.errorCheckBtn)
                    }
                    IconButton(
                        onClick = onDownload,
                        modifier = Modifier.testTag("preview_download_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = strings.downloadBtn)
                    }
                    Button(
                        onClick = onEdit,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("preview_edit_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = strings.editBtn, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.editBtn, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FirebaseSampleNoticeBanner(text = strings.firebaseNoticeShort)
            ExportProgressBanner(exportState = exportState)
            ApkPackagingBanner(
                apkState = apkPackagingState,
                readyTitle = strings.apkReadyTitle,
                installHint = strings.apkInstallHint,
                shareLabel = strings.shareApkLabel,
                onShareApk = onShareApk,
                onDismiss = onDismissApkBanner
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text(strings.previewTabLabel) },
                    leadingIcon = {
                        Icon(Icons.Filled.PlayArrow, contentDescription = strings.previewTabLabel, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("preview_tab_live")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text(strings.codeTabLabel) },
                    leadingIcon = {
                        Icon(Icons.Filled.Code, contentDescription = strings.codeTabLabel, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("preview_tab_code")
                )
            }

            if (activeTab == 0) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 2.dp
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { context ->
                            WebView(context).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                webViewClient = WebViewClient()
                                tag = project.previewHtml
                                loadDataWithBaseURL(
                                    "https://localhost/",
                                    project.previewHtml,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }
                        },
                        update = { webView ->
                            if (webView.tag != project.previewHtml) {
                                webView.tag = project.previewHtml
                                webView.loadDataWithBaseURL(
                                    "https://localhost/",
                                    project.previewHtml,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }
                        }
                    )
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Generated Code (v${project.currentVersion})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(project.sourceCode))
                                    onCodeCopied()
                                }
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Code", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy")
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = project.sourceCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
