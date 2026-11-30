package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ProjectItem
import com.example.data.model.ProjectType
import com.example.localization.SUPPORTED_COUNTRIES
import com.example.localization.UiStrings
import com.example.ui.components.CompactSavedProjectsList
import com.example.ui.components.FirebaseSampleNoticeBanner
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.AndroidGreenDeep
import com.example.ui.theme.GameCoral
import com.example.ui.theme.GameCoralDeep
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.WebsiteBlue
import com.example.ui.theme.WebsiteBlueDeep

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    strings: UiStrings,
    countryCode: String,
    languageCode: String,
    accountName: String,
    savedProjects: List<ProjectItem>,
    onCreateProject: (ProjectType) -> Unit,
    onOpenProject: (ProjectItem) -> Unit,
    onOpenSavedProjects: () -> Unit,
    onOpenAccountDialog: () -> Unit,
    onOpenWelcomeSettings: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val countryFlag = SUPPORTED_COUNTRIES.firstOrNull { it.code == countryCode }?.flag ?: "🌐"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$countryFlag ${languageCode.uppercase()} • $accountName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenWelcomeSettings,
                        modifier = Modifier.testTag("home_region_button")
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = strings.selectCountry)
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("home_theme_button")
                    ) {
                        Icon(Icons.Filled.Brightness6, contentDescription = "Toggle theme")
                    }
                    IconButton(
                        onClick = onOpenAccountDialog,
                        modifier = Modifier.testTag("home_account_button")
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = strings.accountLabel)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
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
                        onClick = onOpenSavedProjects,
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_projects_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderSpecial,
                            contentDescription = strings.saveProjectsBtn,
                            tint = Color.White
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${strings.saveProjectsBtn} (${savedProjects.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = strings.homeSubtitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                FirebaseSampleNoticeBanner(text = strings.firebaseNoticeShort)

                CreationOptionCard(
                    title = strings.createAndroidApp,
                    description = strings.createAndroidAppDesc,
                    icon = Icons.Filled.Android,
                    gradientColors = listOf(AndroidGreen, AndroidGreenDeep),
                    testTag = "create_android_app_card",
                    onClick = { onCreateProject(ProjectType.ANDROID_APP) }
                )

                CreationOptionCard(
                    title = strings.createWebsite,
                    description = strings.createWebsiteDesc,
                    icon = Icons.Filled.Language,
                    gradientColors = listOf(WebsiteBlue, WebsiteBlueDeep),
                    testTag = "create_website_card",
                    onClick = { onCreateProject(ProjectType.WEBSITE) }
                )

                CreationOptionCard(
                    title = strings.createGame,
                    description = strings.createGameDesc,
                    icon = Icons.Filled.SportsEsports,
                    gradientColors = listOf(GameCoral, GameCoralDeep),
                    testTag = "create_game_card",
                    onClick = { onCreateProject(ProjectType.GAME) }
                )

                if (savedProjects.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.recentProjectsTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.tapToRevisit,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = onOpenSavedProjects,
                            modifier = Modifier.testTag("home_view_all_projects_button")
                        ) {
                            Text(strings.viewAllBtn)
                        }
                    }

                    CompactSavedProjectsList(
                        projects = savedProjects.take(5),
                        strings = strings,
                        onOpenProject = onOpenProject
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun CreationOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    testTag: String,
    onClick: () -> Unit
) {
    val accent = gradientColors.first()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.16f),
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .border(
                width = 1.dp,
                color = accent.copy(alpha = 0.45f),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onClick)
            .padding(18.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(gradientColors)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = title,
            tint = accent
        )
    }
}
