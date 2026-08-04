package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.*
import com.example.util.ChordFretboardData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrumaryTopAppBar(
    title: String = "STRUMARY",
    stageModeEnabled: Boolean = false,
    onToggleStageMode: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "Strumary Logo",
                    tint = PrimaryPink,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = PrimaryPink,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(
                    onClick = onToggleStageMode,
                    modifier = Modifier.testTag("stage_mode_toggle")
                ) {
                    Icon(
                        imageVector = if (stageModeEnabled) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                        contentDescription = "Theme Toggle",
                        tint = if (stageModeEnabled) PrimaryPink else SoftYellow
                    )
                }
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun StrumaryBottomNavigation(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItem(
                label = "Home",
                icon = Icons.Outlined.Home,
                selectedIcon = Icons.Filled.Home,
                isSelected = currentRoute == "home",
                testTag = "nav_home",
                onClick = { onNavigate("home") }
            )
            NavTabItem(
                label = "Create",
                icon = Icons.Outlined.AddCircle,
                selectedIcon = Icons.Filled.AddCircle,
                isSelected = currentRoute == "create",
                testTag = "nav_create",
                onClick = { onNavigate("create") }
            )
            NavTabItem(
                label = "Setlists",
                icon = Icons.Outlined.LibraryMusic,
                selectedIcon = Icons.Filled.LibraryMusic,
                isSelected = currentRoute == "setlists",
                testTag = "nav_setlists",
                onClick = { onNavigate("setlists") }
            )
            NavTabItem(
                label = "Profile",
                icon = Icons.Outlined.Person,
                selectedIcon = Icons.Filled.Person,
                isSelected = currentRoute == "profile",
                testTag = "nav_profile",
                onClick = { onNavigate("profile") }
            )
        }
    }
}

@Composable
private fun NavTabItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) PrimaryContainer else Color.Transparent,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isSelected) selectedIcon else icon,
                contentDescription = label,
                tint = if (isSelected) OnPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            if (isSelected) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = OnPrimaryContainer
                    )
                )
            }
        }
    }
}

@Composable
fun ChordDiagramDialog(
    chordName: String,
    onDismiss: () -> Unit
) {
    val diagram = ChordFretboardData.getDiagram(chordName)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 12.dp,
            modifier = Modifier
                .width(280.dp)
                .padding(16.dp)
                .testTag("chord_diagram_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chord $chordName",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = PrimaryPink,
                            fontWeight = FontWeight.Black
                        )
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Fretboard Drawing Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(
                            width = 2.dp,
                            color = SecondaryPurple.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(16.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height

                        val stringCount = 6
                        val fretCount = 4

                        val stringSpacing = canvasWidth / (stringCount - 1)
                        val fretSpacing = canvasHeight / fretCount

                        // Draw Fret lines
                        for (f in 0..fretCount) {
                            val y = f * fretSpacing
                            drawLine(
                                color = if (f == 0) Color.DarkGray else Color.LightGray,
                                start = Offset(0f, y),
                                end = Offset(canvasWidth, y),
                                strokeWidth = if (f == 0) 6f else 2f
                            )
                        }

                        // Draw Strings
                        for (s in 0 until stringCount) {
                            val x = s * stringSpacing
                            drawLine(
                                color = Color.Gray.copy(alpha = 0.6f),
                                start = Offset(x, 0f),
                                end = Offset(x, canvasHeight),
                                strokeWidth = (1f + (stringCount - 1 - s) * 0.5f) // Thicker for low E
                            )
                        }

                        // Draw Finger positions
                        diagram.positions.forEach { pos ->
                            val x = pos.stringIndex * stringSpacing
                            when (pos.fret) {
                                -1 -> {
                                    // Draw 'X' for muted string
                                    drawLine(
                                        color = Color.Red,
                                        start = Offset(x - 8f, -14f),
                                        end = Offset(x + 8f, -2f),
                                        strokeWidth = 3f
                                    )
                                    drawLine(
                                        color = Color.Red,
                                        start = Offset(x + 8f, -14f),
                                        end = Offset(x - 8f, -2f),
                                        strokeWidth = 3f
                                    )
                                }
                                0 -> {
                                    // Draw 'O' for open string
                                    drawCircle(
                                        color = MintGreen,
                                        radius = 6f,
                                        center = Offset(x, -8f)
                                    )
                                }
                                else -> {
                                    // Draw dot on fret
                                    val y = (pos.fret - 0.5f) * fretSpacing
                                    drawCircle(
                                        color = PrimaryPink,
                                        radius = 12f,
                                        center = Offset(x, y)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Finger Positioning Chart",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
fun WebScraperProgressDialog(
    message: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("scraper_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CircularProgressIndicator(
                    color = PrimaryPink,
                    strokeWidth = 4.dp,
                    modifier = Modifier.size(48.dp)
                )

                Text(
                    text = "On-Demand Web Scraper",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = PrimaryPink,
                        fontWeight = FontWeight.Bold
                    )
                )

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                LinearProgressIndicator(
                    color = PrimaryPink,
                    trackColor = PrimaryContainer.copy(alpha = 0.3f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                )
            }
        }
    }
}
