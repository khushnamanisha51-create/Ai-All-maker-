package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.export.ApkPackager
import com.example.data.export.ProjectExporter
import com.example.data.model.CodeDiagnostic
import com.example.data.model.DiagnosticSeverity
import com.example.data.model.ProjectItem
import com.example.data.model.ProjectVersion
import com.example.data.model.UserAccount
import com.example.localization.UiStrings
import com.example.ui.theme.ActionDeleteRed
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.WarningAmber
import java.text.DateFormat
import java.util.Date

@Composable
fun DeleteConfirmDialog(
    project: ProjectItem,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.deleteConfirmTitle, fontWeight = FontWeight.Bold) },
        text = {
            Text("${strings.deleteConfirmMessage}\n\n\"${project.name}\"")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = ActionDeleteRed),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(strings.confirmDeleteBtn)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_button")
            ) {
                Text(strings.cancelBtn)
            }
        }
    )
}

@Composable
fun RenameProjectDialog(
    currentName: String,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.renameBtn, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.projectNameLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_project_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onRename(name) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_rename_button")
            ) {
                Text(strings.saveBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}

@Composable
fun AccountLoginDialog(
    activeName: String,
    activeEmail: String,
    savedAccounts: List<UserAccount>,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignOut: () -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Person, contentDescription = strings.accountLabel) },
        title = { Text(strings.accountSignInTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Active: $activeName ($activeEmail)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_name_input")
                )
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Email Address") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_email_input")
                )
                if (savedAccounts.isNotEmpty()) {
                    Text("Switch Account", style = MaterialTheme.typography.labelMedium)
                    savedAccounts.take(3).forEach { acc ->
                        OutlinedButton(
                            onClick = {
                                onSignIn(acc.displayName, acc.email)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${acc.displayName} • ${acc.email}")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSignIn(nameInput, emailInput)
                    onDismiss()
                },
                enabled = emailInput.contains("@"),
                modifier = Modifier.testTag("account_signin_button")
            ) {
                Text(strings.signInBtn)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (activeEmail != "guest@local.studio") {
                    TextButton(onClick = {
                        onSignOut()
                        onDismiss()
                    }) {
                        Text(strings.signOutBtn)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(strings.cancelBtn)
                }
            }
        }
    )
}

@Composable
fun VersionHistoryDialog(
    versions: List<ProjectVersion>,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onRestore: (ProjectVersion) -> Unit
) {
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.History, contentDescription = strings.versionHistoryTitle) },
        title = { Text(strings.versionHistoryTitle, fontWeight = FontWeight.Bold) },
        text = {
            if (versions.isEmpty()) {
                Text("No version snapshots yet.")
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(versions, key = { it.id }) { ver ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "v${ver.versionNumber}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = formatter.format(Date(ver.createdAt)),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(ver.summary, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        onRestore(ver)
                                        onDismiss()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(strings.restoreVersionBtn)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun ErrorDiagnosticsDialog(
    diagnostics: List<CodeDiagnostic>,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onAutoFix: () -> Unit
) {
    val hasFixable = diagnostics.any { it.autoFixable }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Build, contentDescription = strings.errorCheckBtn) },
        title = { Text("Error Detection & Fix", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(diagnostics) { item ->
                    val (icon, tint) = when (item.severity) {
                        DiagnosticSeverity.INFO -> Icons.Filled.CheckCircle to AndroidGreen
                        DiagnosticSeverity.WARNING -> Icons.Filled.Warning to WarningAmber
                        DiagnosticSeverity.ERROR -> Icons.Filled.Error to ActionDeleteRed
                    }
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(icon, contentDescription = item.title, tint = tint)
                            Column {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(item.detail, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (hasFixable) {
                Button(
                    onClick = {
                        onAutoFix()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("auto_fix_button")
                ) {
                    Text(strings.autoFixBtn)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun ExportProjectDialog(
    project: ProjectItem,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onDownloadApk: () -> Unit,
    onShareApk: () -> Unit,
    onExportSource: () -> Unit
) {
    val apkConfig = remember(project) { ApkPackager.buildConfig(project) }
    val sourceFile = remember(project) { ProjectExporter.suggestedFileName(project) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Android, contentDescription = strings.downloadApkLabel, tint = AndroidGreen) },
        title = { Text(strings.exportOptionsTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Package: ${apkConfig.packageName} (v${apkConfig.versionName})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        onDismiss()
                        onDownloadApk()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AndroidGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_download_apk_button")
                ) {
                    Icon(Icons.Filled.Android, contentDescription = strings.downloadApkLabel)
                    Spacer(Modifier.width(8.dp))
                    Text("${strings.downloadApkLabel} (${apkConfig.fileName})", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onShareApk()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_share_apk_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = strings.shareApkLabel)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.shareApkLabel)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onExportSource()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_export_source_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = strings.exportSourceLabel)
                    Spacer(Modifier.width(8.dp))
                    Text("${strings.exportSourceLabel} ($sourceFile)")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}
