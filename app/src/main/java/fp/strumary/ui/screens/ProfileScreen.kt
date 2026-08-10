package fp.strumary.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fp.strumary.R
import fp.strumary.ui.theme.*
import fp.strumary.ui.viewmodel.SongViewModel

import fp.strumary.util.AppLanguage
import fp.strumary.util.Localization
import fp.strumary.util.StringKey

@Composable
fun ProfileScreen(
    viewModel: SongViewModel,
    onOpenLogs: () -> Unit = {}
) {
    val allSongs by viewModel.allSongs.collectAsState()
    val setlists by viewModel.allSetlists.collectAsState()
    val favoriteSongs by viewModel.favoriteSongs.collectAsState()
    val stageModeEnabled by viewModel.stageModeEnabled.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()

    var showLanguageDropdown by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Musician Avatar & Info Header
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_profile_avatar),
                        contentDescription = "Profile Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Alex Strummer",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp
                            )
                        )
                        Text(
                            text = "Acoustic Musician & Performer",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = CircleShape,
                            color = MintGreen.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = Localization.getString(StringKey.PRO_MEMBER_OFFLINE, appLanguage),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MintGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Stats Bento Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = Localization.getString(StringKey.STAT_SONGS, appLanguage),
                    value = "${allSongs.size}",
                    icon = Icons.Default.MusicNote,
                    color = PrimaryPink,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = Localization.getString(StringKey.STAT_SETLISTS, appLanguage),
                    value = "${setlists.size}",
                    icon = Icons.Default.QueueMusic,
                    color = SecondaryPurple,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = Localization.getString(StringKey.STAT_FAVORITES, appLanguage),
                    value = "${favoriteSongs.size}",
                    icon = Icons.Default.Favorite,
                    color = TertiaryBlue,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Settings Section
        item {
            Text(
                text = Localization.getString(StringKey.PREFERENCES_TITLE, appLanguage),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                )
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    // Stage OLED Dark Mode Toggle Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (stageModeEnabled) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                tint = PrimaryPink
                            )
                            Column {
                                Text(
                                    text = Localization.getString(
                                        if (stageModeEnabled) StringKey.THEME_DARK_STAGE else StringKey.THEME_LIGHT,
                                        appLanguage
                                    ),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = Localization.getString(
                                        if (stageModeEnabled) StringKey.THEME_DARK_DESC else StringKey.THEME_LIGHT_DESC,
                                        appLanguage
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        Switch(
                            checked = stageModeEnabled,
                            onCheckedChange = { viewModel.toggleStageMode() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PrimaryPink
                            ),
                            modifier = Modifier.testTag("stage_mode_switch")
                        )
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Multi-Language Selection Row
                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showLanguageDropdown = true }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = TertiaryBlue)
                                Column {
                                    Text(
                                        text = Localization.getString(StringKey.APP_LANGUAGE_TITLE, appLanguage),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = Localization.getString(StringKey.APP_LANGUAGE_DESC, appLanguage),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(appLanguage.flagEmoji, fontSize = 14.sp)
                                    Text(
                                        text = appLanguage.nativeName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryPink
                                        )
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = PrimaryPink)
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = showLanguageDropdown,
                            onDismissRequest = { showLanguageDropdown = false },
                            modifier = Modifier.width(260.dp)
                        ) {
                            Text(
                                text = Localization.getString(StringKey.SELECT_LANGUAGE, appLanguage),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                            Divider()
                            fp.strumary.util.LocaleManager.getLanguageRepository().forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(lang.flagEmoji, fontSize = 16.sp)
                                            Column {
                                                Text(lang.nativeName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text(lang.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    },
                                    onClick = {
                                        viewModel.setAppLanguage(lang)
                                        showLanguageDropdown = false
                                    },
                                    trailingIcon = {
                                        if (lang == appLanguage) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = PrimaryPink, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Keep Screen Awake
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, tint = SecondaryPurple)
                            Column {
                                Text(
                                    text = Localization.getString(StringKey.KEEP_SCREEN_AWAKE, appLanguage),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = Localization.getString(StringKey.KEEP_SCREEN_AWAKE_DESC, appLanguage),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        Switch(
                            checked = true,
                            onCheckedChange = {},
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PrimaryPink
                            )
                        )
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Room Local Storage Info
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Storage, contentDescription = null, tint = TertiaryBlue)
                            Column {
                                Text(
                                    text = Localization.getString(StringKey.LOCAL_DATABASE, appLanguage),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = Localization.getString(StringKey.LOCAL_DATABASE_DESC, appLanguage),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        Text("Offline", color = MintGreen, fontWeight = FontWeight.Bold)
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Log Dog / System Log Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenLogs() }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.BugReport, contentDescription = null, tint = PrimaryPink)
                            Column {
                                Text(Localization.getString(StringKey.SYSTEM_LOGS, appLanguage), fontWeight = FontWeight.Bold)
                                Text(
                                    Localization.getString(StringKey.SYSTEM_LOG_DESC, appLanguage),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        IconButton(onClick = onOpenLogs, modifier = Modifier.testTag("open_logs_button")) {
                            Icon(Icons.Default.ChevronRight, contentDescription = Localization.getString(StringKey.SYSTEM_LOGS, appLanguage), tint = PrimaryPink)
                        }
                    }
                }
            }
        }

        // App Footer Badge
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Strumary v1.0.0",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPink
                    )
                )
                Text(
                    text = Localization.getString(StringKey.APP_SUBTITLE, appLanguage),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp
                )
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            )
        }
    }
}
