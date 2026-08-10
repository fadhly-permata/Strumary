package fp.strumary.ui.components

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
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import fp.strumary.ui.theme.*
import fp.strumary.util.ChordFretboardData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrumaryTopAppBar(
    title: String = "STRUMARY",
    stageModeEnabled: Boolean = false,
    onToggleStageMode: () -> Unit = {},
    onMetronomeClick: () -> Unit = {},
    isEditorScreen: Boolean = false,
    onSaveClick: () -> Unit = {}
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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

                if (isEditorScreen) {
                    Button(
                        onClick = onSaveClick,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPink),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("top_bar_save_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = "Simpan",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Simpan",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StrumaryBottomNavigation(
    currentRoute: String,
    appLanguage: fp.strumary.util.AppLanguage = fp.strumary.util.AppLanguage.INDONESIAN,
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
                label = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.NAV_HOME, appLanguage),
                icon = Icons.Outlined.Home,
                selectedIcon = Icons.Filled.Home,
                isSelected = currentRoute == "home",
                testTag = "nav_home",
                onClick = { onNavigate("home") }
            )
            NavTabItem(
                label = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.NAV_CREATE, appLanguage),
                icon = Icons.Outlined.AddCircle,
                selectedIcon = Icons.Filled.AddCircle,
                isSelected = currentRoute == "create",
                testTag = "nav_create",
                onClick = { onNavigate("create") }
            )
            NavTabItem(
                label = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.NAV_SETLISTS, appLanguage),
                icon = Icons.Outlined.LibraryMusic,
                selectedIcon = Icons.Filled.LibraryMusic,
                isSelected = currentRoute == "setlists",
                testTag = "nav_setlists",
                onClick = { onNavigate("setlists") }
            )
            NavTabItem(
                label = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.NAV_PROFILE, appLanguage),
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

@Composable
fun ChordTelaSearchResultsDialog(
    searchResults: List<fp.strumary.util.ChordTelaSearchResult>?,
    isSearching: Boolean,
    appLanguage: fp.strumary.util.AppLanguage = fp.strumary.util.AppLanguage.INDONESIAN,
    onSelectResult: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("chordtela_search_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PrimaryPink.copy(alpha = 0.15f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = PrimaryPink)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.AUTO_IMPORT_CHORDTELA, appLanguage),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.YOUTUBE_SEARCH_DIALOG_DESC, appLanguage),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.CLOSE, appLanguage),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Body
                if (isSearching) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = PrimaryPink, strokeWidth = 3.dp)
                            Text(
                                text = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.SEARCHING_YOUTUBE, appLanguage),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                } else if (searchResults.isNullOrEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.SEARCH_NO_RESULTS_TITLE, appLanguage),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.SEARCH_NO_RESULTS_DESC, appLanguage),
                            style = MaterialTheme.typography.bodySmall.copy(
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(searchResults) { result ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectResult(result.url) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = PrimaryPink,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = result.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (result.artist != "ChordTela") result.artist else fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.UNKNOWN_ARTIST, appLanguage),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = PrimaryPink,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.CLOSE, appLanguage),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChordTelaWebViewDialog(
    initialUrl: String,
    appLanguage: fp.strumary.util.AppLanguage = fp.strumary.util.AppLanguage.INDONESIAN,
    onSongExtracted: (fp.strumary.util.ChordTelaSongResult) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(if (initialUrl.isNotBlank()) initialUrl else "https://www.chordtela.com") }
    var pageTitle by remember { mutableStateOf(fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.CHORDTELA_BROWSER_TITLE, appLanguage)) }
    var isLoading by remember { mutableStateOf(true) }

    val extractChord = {
        webViewRef?.evaluateJavascript("(function() { return document.documentElement.outerHTML; })();") { htmlJson ->
            if (htmlJson != null && htmlJson != "null") {
                val rawHtml = try {
                    org.json.JSONTokener(htmlJson).nextValue() as? String ?: htmlJson
                } catch (e: Exception) {
                    htmlJson.trim('"').replace("\\\"", "\"").replace("\\n", "\n")
                }

                coroutineScope.launch {
                    val result = fp.strumary.util.ChordTelaScraper.scrapeFromHtml(rawHtml, currentUrl)
                    if (result != null && result.chordProContent.isNotBlank()) {
                        fp.strumary.util.AppLogger.s("ChordTelaWebView", "Berhasil mengekstrak chord dari WebView! Title='${result.title}'")
                        Toast.makeText(context, "${result.title}", Toast.LENGTH_SHORT).show()
                        onSongExtracted(result)
                    } else {
                        fp.strumary.util.AppLogger.w("ChordTelaWebView", "Gagal mengekstrak chord dari WebView di $currentUrl")
                        Toast.makeText(context, fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.SEARCH_NO_RESULTS_DESC, appLanguage), Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(6.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Bar
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.CHORDTELA_BROWSER_TITLE, appLanguage),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = pageTitle,
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.CLOSE, appLanguage)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { webViewRef?.reload() }) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.REFRESH, appLanguage)
                            )
                        }
                        Button(
                            onClick = { extractChord() },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPink),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.padding(end = 8.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.IMPORT, appLanguage),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                )

                if (isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = PrimaryPink
                    )
                }

                // WebView Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.databaseEnabled = true
                                settings.userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"

                                val cookieManager = CookieManager.getInstance()
                                cookieManager.setAcceptCookie(true)
                                cookieManager.setAcceptThirdPartyCookies(this, true)

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                        super.onPageStarted(view, url, favicon)
                                        isLoading = true
                                        url?.let { currentUrl = it }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        isLoading = false
                                        url?.let { currentUrl = it }
                                        pageTitle = view?.title ?: "ChordTela"
                                    }
                                }

                                loadUrl(if (initialUrl.isNotBlank()) initialUrl else "https://www.chordtela.com")
                                webViewRef = this
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Bottom Control Bar
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = { extractChord() },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPink),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.IMPORT_CHORD_FROM_PAGE, appLanguage),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun YouTubeSearchDialog(
    searchResults: List<fp.strumary.util.YouTubeSearchResult>,
    isSearching: Boolean,
    appLanguage: fp.strumary.util.AppLanguage = fp.strumary.util.AppLanguage.INDONESIAN,
    onSearch: (String) -> Unit,
    onSelectVideo: (fp.strumary.util.YouTubeSearchResult) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("youtube_search_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFF0000).copy(alpha = 0.15f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFFFF0000))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.YOUTUBE_SEARCH_DIALOG_TITLE, appLanguage),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.YOUTUBE_SEARCH_DIALOG_DESC, appLanguage),
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.CLOSE, appLanguage),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.TYPE_KEYWORD_HINT, appLanguage)) },
                    trailingIcon = {
                        IconButton(onClick = { if (searchQuery.isNotBlank()) onSearch(searchQuery) }) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.SEARCH_ICON_DESC, appLanguage)
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (isSearching) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = PrimaryPink, strokeWidth = 3.dp)
                            Text(
                                fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.SEARCHING_YOUTUBE, appLanguage),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else if (searchResults.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.NO_YOUTUBE_RESULTS, appLanguage),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(searchResults) { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectVideo(item) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color(0xFFFF0000))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Video ID: ${item.videoId}", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                                    }
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = fp.strumary.util.Localization.getString(fp.strumary.util.StringKey.SELECT_LANGUAGE, appLanguage),
                                        tint = PrimaryPink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

