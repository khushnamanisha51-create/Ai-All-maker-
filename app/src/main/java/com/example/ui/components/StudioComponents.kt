package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ApkPackagingState
import com.example.data.model.ExportUiState
import com.example.data.model.ProjectType
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.CyanLight
import com.example.ui.theme.GameCoral
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.WebsiteBlue
import kotlin.math.cos
import kotlin.math.sin

fun ProjectType.accentColor(): Color = when (this) {
    ProjectType.ANDROID_APP -> AndroidGreen
    ProjectType.WEBSITE -> WebsiteBlue
    ProjectType.GAME -> GameCoral
}

fun ProjectType.icon(): ImageVector = when (this) {
    ProjectType.ANDROID_APP -> Icons.Filled.Android
    ProjectType.WEBSITE -> Icons.Filled.Language
    ProjectType.GAME -> Icons.Filled.SportsEsports
}

@Composable
fun ProjectTypeBadge(type: ProjectType, modifier: Modifier = Modifier) {
    val accent = type.accentColor()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = type.icon(),
            contentDescription = type.label,
            tint = accent,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = type.label,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun FirebaseSampleNoticeBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = "Sample AI Notice",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun OrbitalGenerationAnimation(
    accentColor: Color,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "orbit")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(modifier = modifier.size(164.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(164.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.43f
            val innerR = size.minDimension * 0.30f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.25f * pulse), Color.Transparent),
                    center = center,
                    radius = outerR * 1.15f
                ),
                radius = outerR * 1.15f,
                center = center
            )

            drawCircle(
                color = accentColor.copy(alpha = 0.2f),
                radius = outerR,
                center = center,
                style = Stroke(width = 6f)
            )

            drawArc(
                brush = Brush.sweepGradient(listOf(accentColor, CyanLight, IndigoLight, accentColor)),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = 10f, cap = StrokeCap.Round)
            )

            val rad1 = Math.toRadians(angle.toDouble())
            val rad2 = Math.toRadians((angle + 180f).toDouble())
            val sat1 = Offset(
                center.x + (cos(rad1) * innerR).toFloat(),
                center.y + (sin(rad1) * innerR).toFloat()
            )
            val sat2 = Offset(
                center.x + (cos(rad2) * outerR).toFloat(),
                center.y + (sin(rad2) * outerR).toFloat()
            )
            drawCircle(color = CyanLight, radius = 8f, center = sat1)
            drawCircle(color = accentColor, radius = 9f, center = sat2)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "Generating",
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
fun ExportProgressBanner(
    exportState: ExportUiState,
    modifier: Modifier = Modifier
) {
    when (exportState) {
        ExportUiState.Idle -> Unit
        is ExportUiState.Exporting -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Downloading ${exportState.fileName} (${(exportState.progress * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    LinearProgressIndicator(
                        progress = { exportState.progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        is ExportUiState.Completed -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = AndroidGreen.copy(alpha = 0.18f)
            ) {
                Text(
                    text = "Downloaded: ${exportState.fileName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = AndroidGreen,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        is ExportUiState.Failed -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = "Download failed: ${exportState.message}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
fun ApkPackagingBanner(
    apkState: ApkPackagingState,
    readyTitle: String,
    installHint: String,
    shareLabel: String,
    onShareApk: (() -> Unit)? = null,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    when (apkState) {
        ApkPackagingState.Idle -> Unit
        is ApkPackagingState.Packaging -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("apk_packaging_progress_banner"),
                shape = RoundedCornerShape(14.dp),
                color = AndroidGreen.copy(alpha = 0.14f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${apkState.stage} (${(apkState.progress * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = { apkState.progress },
                        color = AndroidGreen,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        is ApkPackagingState.Ready -> {
            val res = apkState.result
            val kb = "%.1f KB".format(res.sizeBytes / 1024.0)
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("apk_packaging_ready_banner"),
                shape = RoundedCornerShape(14.dp),
                color = AndroidGreen.copy(alpha = 0.16f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = readyTitle,
                                tint = AndroidGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$readyTitle: ${res.fileName} ($kb)",
                                style = MaterialTheme.typography.labelLarge,
                                color = AndroidGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "${res.packageName} • v${res.versionName} • ${res.signatureScheme}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = installHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (onShareApk != null) {
                        OutlinedButton(
                            onClick = onShareApk,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("share_packaged_apk_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = shareLabel,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(shareLabel)
                        }
                    }
                }
            }
        }
        is ApkPackagingState.Failed -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = "APK packaging failed: ${apkState.message}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
