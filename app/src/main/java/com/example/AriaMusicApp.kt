package com.example

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Fallback high-fidelity music catalog for immediate out-of-the-box streaming and offline fallbacks
val FALLBACK_CATALOG = listOf(
    Song(
        id = "1",
        title = "Dreaming Awake",
        artist = "Lofi Hour",
        audio_url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
        cover_url = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=400&q=80",
        duration = "6:12",
        genre = "Lofi",
        created_at = "2026-05-20T10:00:00Z"
    ),
    Song(
        id = "2",
        title = "Midnight Cruise",
        artist = "Synthwave Odyssey",
        audio_url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
        cover_url = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=400&q=80",
        duration = "7:05",
        genre = "Synthwave",
        created_at = "2026-05-22T10:00:00Z"
    ),
    Song(
        id = "3",
        title = "Ascent Journey",
        artist = "Ambient Trails",
        audio_url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
        cover_url = "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=400&q=80",
        duration = "5:02",
        genre = "Ambient",
        created_at = "2026-05-18T10:00:00Z"
    ),
    Song(
        id = "4",
        title = "Chill Coffee Shop",
        artist = "Acoustic Brew",
        audio_url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3",
        cover_url = "https://images.unsplash.com/photo-1447752875215-b2761acb3c5d?w=400&q=80",
        duration = "5:38",
        genre = "Acoustic",
        created_at = "2026-05-25T10:00:00Z"
    ),
    Song(
        id = "5",
        title = "Neon Tokyo Skyline",
        artist = "Tokyo Rewind",
        audio_url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-10.mp3",
        cover_url = "https://images.unsplash.com/photo-1540039155733-5bb30b53aa14?w=400&q=80",
        duration = "8:41",
        genre = "Synthwave",
        created_at = "2026-05-27T10:00:00Z"
    )
)

enum class MusicTab {
    HOME, SEARCH, LIBRARY
}

@Composable
fun AriaMusicApp(
    playerManager: AudioPlayerManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Load Supabase cached configuration
    LaunchedEffect(Unit) {
        SupabaseConfig.initialize(context)
    }

    val supabaseUrl by SupabaseConfig.urlState.collectAsState()
    val supabaseAnonKey by SupabaseConfig.anonKeyState.collectAsState()

    // Dual theme state
    var isDarkTheme by remember { mutableStateOf(true) }

    // Navigation and tab states
    var selectedTab by remember { mutableStateOf(MusicTab.HOME) }
    var searchQuery by remember { mutableStateOf("") }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Song Lists and Fetch states
    val songsState = remember { mutableStateOf<List<Song>>(FALLBACK_CATALOG) }
    var isFetchingSongs by remember { mutableStateOf(false) }
    var usingSupabase by remember { mutableStateOf(false) }

    // Sync current song queue to music player
    LaunchedEffect(songsState.value) {
        playerManager.setQueue(songsState.value)
    }

    // Supabase song fetching task
    val fetchSongsFromSupabase: suspend () -> Unit = {
        if (SupabaseConfig.isConfigured()) {
            isFetchingSongs = true
            try {
                val fetched = SupabaseClient.getSongs(
                    url = SupabaseConfig.urlState.value,
                    anonKey = SupabaseConfig.anonKeyState.value
                )
                if (fetched.isNotEmpty()) {
                    songsState.value = fetched
                    usingSupabase = true
                    Toast.makeText(context, "Successfully synced ${fetched.size} songs from Supabase!", Toast.LENGTH_SHORT).show()
                } else {
                    songsState.value = FALLBACK_CATALOG
                    usingSupabase = false
                    Toast.makeText(context, "Supabase 'songs' table returned empty. Loaded fallback demo beats.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                songsState.value = FALLBACK_CATALOG
                usingSupabase = false
                Toast.makeText(context, "Supabase connection failed: ${e.localizedMessage}. Loading premium fallback beats.", Toast.LENGTH_LONG).show()
            } finally {
                isFetchingSongs = false
            }
        } else {
            songsState.value = FALLBACK_CATALOG
            usingSupabase = false
        }
    }

    // Trigger fetch on start if configured
    LaunchedEffect(supabaseUrl, supabaseAnonKey) {
        if (SupabaseConfig.isConfigured()) {
            fetchSongsFromSupabase()
        } else {
            songsState.value = FALLBACK_CATALOG
            usingSupabase = false
        }
    }

    // Adaptive sizing classes
    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp >= 600

    // Theme values matching requirements
    val backgroundBrush = if (isDarkTheme) {
        // Deep Space-Navy background matching bg-[#010816] from design specifications
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF010816),
                Color(0xFF050E22),
                Color(0xFF01040D)
            )
        )
    } else {
        // Clean frosted-glass white over a soft pastel sky-blue ambient gradient background
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFD4E2F6),
                Color(0xFFEAF0F9),
                Color(0xFFFFFFFF)
            )
        )
    }

    val contentColor = if (isDarkTheme) Color.White else Color(0xFF1E283A)
    val subTextColor = if (isDarkTheme) Color(0xFF90A4AE) else Color(0xFF64748B)
    val glassBg = if (isDarkTheme) Color(0x0DFFFFFF) else Color(0xB3FFFFFF) // white/5 in dark theme
    val glassBorderColor = if (isDarkTheme) Color(0x1AFFFFFF) else Color(0x26000000) // white/10 in dark theme

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
        ) {
            // Animated background floating blur blobs
            BackgroundBlobs(isDarkTheme = isDarkTheme)

            // Scaffold-equivalent with padding
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopMusicAppBar(
                        isDarkTheme = isDarkTheme,
                        usingSupabase = usingSupabase,
                        onThemeToggle = { isDarkTheme = !isDarkTheme },
                        onSettingsClick = { showSettingsDialog = true },
                        onRefreshClick = {
                            coroutineScope.launch { fetchSongsFromSupabase() }
                        }
                    )
                },
                bottomBar = {
                    // Mobile navigation bar
                    if (!isTablet) {
                        MobileBottomBar(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                            isDarkTheme = isDarkTheme
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Desktop / Tablet Sidebar Navigation
                    if (isTablet) {
                        DesktopSidebar(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier
                                .width(220.dp)
                                .fillMaxHeight()
                                .padding(16.dp)
                        )
                    }

                    // Main Area & Player
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        // Main Tab Views
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            when (selectedTab) {
                                MusicTab.HOME -> HomeScreenView(
                                    songs = songsState.value,
                                    currentTrack = playerManager.currentTrack.collectAsState().value,
                                    isPlaying = playerManager.isPlaying.collectAsState().value,
                                    isLoading = playerManager.isLoading.collectAsState().value,
                                    isFetchingSongs = isFetchingSongs,
                                    isDarkTheme = isDarkTheme,
                                    onTrackSelect = { song ->
                                        playerManager.playSong(song)
                                    }
                                )
                                MusicTab.SEARCH -> SearchScreenView(
                                    songs = songsState.value,
                                    searchQuery = searchQuery,
                                    onSearchQueryChanged = { searchQuery = it },
                                    currentTrack = playerManager.currentTrack.collectAsState().value,
                                    isPlaying = playerManager.isPlaying.collectAsState().value,
                                    isLoading = playerManager.isLoading.collectAsState().value,
                                    onTrackSelect = { song -> playerManager.playSong(song) },
                                    isDarkTheme = isDarkTheme
                                )
                                MusicTab.LIBRARY -> LibraryScreenView(
                                    songs = songsState.value,
                                    currentTrack = playerManager.currentTrack.collectAsState().value,
                                    isPlaying = playerManager.isPlaying.collectAsState().value,
                                    isDarkTheme = isDarkTheme,
                                    usingSupabase = usingSupabase,
                                    onTrackSelect = { song -> playerManager.playSong(song) },
                                    onManageSupabaseClick = { showSettingsDialog = true }
                                )
                            }
                        }

                        // Bottom sticky player (Desktop) or compact bar expanding to full Now Playing (Mobile)
                        NowPlayingInterface(
                            playerManager = playerManager,
                            isTablet = isTablet,
                            isDarkTheme = isDarkTheme
                        )
                    }
                }
            }

            // Supabase Config form Dialog
            if (showSettingsDialog) {
                SupabaseConfigDialog(
                    onDismiss = { showSettingsDialog = false },
                    onSave = { url, key ->
                        SupabaseConfig.saveConfig(context, url, key)
                        showSettingsDialog = false
                        coroutineScope.launch { fetchSongsFromSupabase() }
                    },
                    onClear = {
                        SupabaseConfig.clearConfig(context)
                        songsState.value = FALLBACK_CATALOG
                        usingSupabase = false
                        showSettingsDialog = false
                    },
                    currentUrl = supabaseUrl,
                    currentKey = supabaseAnonKey,
                    isDarkTheme = isDarkTheme
                )
            }
        }
    }
}

// Global Custom Glass Card component
@Composable
fun GlassCard(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glassBg = if (isDarkTheme) Color(0x0DFFFFFF) else Color(0xCCFFFFFF) // Precision white/5 frosted glass base
    val glassBorderColor = if (isDarkTheme) Color(0x1AFFFFFF) else Color(0x33000000) // Precision white/10 frosted border

    val cardModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClick() }
            .background(glassBg)
            .border(1.dp, glassBorderColor, RoundedCornerShape(22.dp))
    } else {
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(glassBg)
            .border(1.dp, glassBorderColor, RoundedCornerShape(22.dp))
    }

    Column(
        modifier = cardModifier
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(22.dp),
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.4f),
                spotColor = Color.Black.copy(alpha = 0.4f)
            )
            .padding(16.dp),
        content = content
    )
}

// App Header Bar
@Composable
fun TopMusicAppBar(
    isDarkTheme: Boolean,
    usingSupabase: Boolean,
    onThemeToggle: () -> Unit,
    onSettingsClick: () -> Unit,
    onRefreshClick: () -> Unit
) {
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1E283A)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.MusicVideo,
                contentDescription = null,
                tint = if (isDarkTheme) Color(0xFF00F2FE) else Color(0xFF33CFFF),
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Aria Music",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Spacer(modifier = Modifier.width(10.dp))
            // Supabase Active Indicator Status Pill
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (usingSupabase) Color(0x2310B981) else Color(0x1964748B)
                    )
                    .border(
                        1.dp,
                        if (usingSupabase) Color(0xFF10B981) else Color(0xFF64748B),
                        CircleShape
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (usingSupabase) "Supabase Active" else "Demo Library",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (usingSupabase) Color(0xFF34D399) else Color(0xFF64748B)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // Sync / Refresh if Database configured
            if (usingSupabase) {
                IconButton(onClick = onRefreshClick) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh from Supabase",
                        tint = textColor
                    )
                }
            }

            // Theme Toggle Slider-Pencil button
            IconButton(onClick = onThemeToggle) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "Toggle Theme",
                    tint = textColor
                )
            }

            // Settings/Database Credentials config
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.testTag("app_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Supabase Credentials",
                    tint = textColor
                )
            }
        }
    }
}

// Mobile navigation bottom bar
@Composable
fun MobileBottomBar(
    selectedTab: MusicTab,
    onTabSelected: (MusicTab) -> Unit,
    isDarkTheme: Boolean
) {
    val barBg = if (isDarkTheme) Color(0xD2050B18) else Color(0xE1FFFFFF)
    val borderCol = if (isDarkTheme) Color(0x11FFFFFF) else Color(0x1A000000)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .background(barBg)
            .border(width = 0.5.dp, color = borderCol)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MobileTabItem(
            tab = MusicTab.HOME,
            selected = selectedTab == MusicTab.HOME,
            icon = Icons.Default.Home,
            label = "Listen",
            onSelect = onTabSelected,
            isDarkTheme = isDarkTheme
        )
        MobileTabItem(
            tab = MusicTab.SEARCH,
            selected = selectedTab == MusicTab.SEARCH,
            icon = Icons.Default.Search,
            label = "Search",
            onSelect = onTabSelected,
            isDarkTheme = isDarkTheme
        )
        MobileTabItem(
            tab = MusicTab.LIBRARY,
            selected = selectedTab == MusicTab.LIBRARY,
            icon = Icons.Default.LibraryMusic,
            label = "Library",
            onSelect = onTabSelected,
            isDarkTheme = isDarkTheme
        )
    }
}

@Composable
fun MobileTabItem(
    tab: MusicTab,
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onSelect: (MusicTab) -> Unit,
    isDarkTheme: Boolean
) {
    val activeColor = if (isDarkTheme) Color(0xFF00F2FE) else Color(0xFF1E283A)
    val inactiveColor = if (isDarkTheme) Color(0x9990A4AE) else Color(0x9964748B)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onSelect(tab) }
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) activeColor else inactiveColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeColor else inactiveColor
        )
    }
}

// Tablet sidebar navigation panel
@Composable
fun DesktopSidebar(
    selectedTab: MusicTab,
    onTabSelected: (MusicTab) -> Unit,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    GlassCard(
        isDarkTheme = isDarkTheme,
        modifier = modifier
    ) {
        Text(
            text = "ARIASPORT",
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            color = if (isDarkTheme) Color(0xFF00F2FE) else Color(0xFF0083B0),
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        SidebarNavItem(
            selected = selectedTab == MusicTab.HOME,
            icon = Icons.Default.Home,
            label = "Listen Now",
            onClick = { onTabSelected(MusicTab.HOME) },
            isDarkTheme = isDarkTheme
        )
        SidebarNavItem(
            selected = selectedTab == MusicTab.SEARCH,
            icon = Icons.Default.Search,
            label = "Search Engine",
            onClick = { onTabSelected(MusicTab.SEARCH) },
            isDarkTheme = isDarkTheme
        )
        SidebarNavItem(
            selected = selectedTab == MusicTab.LIBRARY,
            icon = Icons.Default.LibraryMusic,
            label = "Your Library",
            onClick = { onTabSelected(MusicTab.LIBRARY) },
            isDarkTheme = isDarkTheme
        )

        Spacer(modifier = Modifier.weight(1f))

        // Dynamic visual audio-bar aesthetic
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Equalizer,
                contentDescription = null,
                tint = if (isDarkTheme) Color(0xFF00F2FE) else Color(0xFF0083B0),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Dynamic Acoustics",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDarkTheme) Color(0x99FFFFFF) else Color(0x991E283A)
            )
        }
    }
}

@Composable
fun SidebarNavItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    isDarkTheme: Boolean
) {
    val activeColor = if (isDarkTheme) Color(0xFF00F2FE) else Color(0xFF1E283A)
    val inactiveColor = if (isDarkTheme) Color(0xCCFFFFFF) else Color(0x991E283A)
    val bgTint = if (selected) {
        if (isDarkTheme) Color(0x19FFFFFF) else Color(0x12000000)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgTint)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) activeColor else inactiveColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) activeColor else inactiveColor
        )
    }
}

// Segment 1: HOME VIEW SCREEN - Spotlight release and scrolling cards
@Composable
fun HomeScreenView(
    songs: List<Song>,
    currentTrack: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    isFetchingSongs: Boolean,
    isDarkTheme: Boolean,
    onTrackSelect: (Song) -> Unit
) {
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1E283A)
    val subColor = if (isDarkTheme) Color(0xFF90A4AE) else Color(0xFF64748B)
    val featuredSong = songs.firstOrNull() ?: FALLBACK_CATALOG.first()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // Dynamic loading skeleton state for fetched Supabase songs
        if (isFetchingSongs) {
            item {
                Text(
                    text = "Spotlight Horizon",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                SkeletonReleaseCard(isDarkTheme = isDarkTheme)
            }
            item {
                Text(
                    text = "Synchronizing Rows",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 140.dp),
                    modifier = Modifier.height(280.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(4) {
                        SkeletonGridItem(isDarkTheme = isDarkTheme)
                    }
                }
            }
        } else {
            // Spotlight release hero layout
            item {
                Text(
                    text = "Spotlight Horizon",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                GlassCard(
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            AsyncImage(
                                model = featuredSong.cover_url,
                                contentDescription = featuredSong.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (isDarkTheme) Color(0x3300F2FE) else Color(0x330083B0)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "FEATURED TRACK",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (isDarkTheme) Color(0xFF00F2FE) else Color(0xFF0083B0)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = featuredSong.title,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = featuredSong.artist,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = subColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))

                        val isCurrentFeatured = currentTrack?.id == featuredSong.id

                        // Smooth floating scale button on click
                        IconButton(
                            onClick = { onTrackSelect(featuredSong) },
                            modifier = Modifier
                                .shadow(8.dp, CircleShape)
                                .background(
                                    if (isDarkTheme) Color(0xFF00F2FE) else Color(0xFF1E283A),
                                    CircleShape
                                )
                                .size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isCurrentFeatured && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play Spotlight",
                                tint = if (isDarkTheme) Color.Black else Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Grid Layout of songs
            item {
                Text(
                    text = "Acoustic Streams",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.padding(top = 10.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Custom grid of album items
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val chunks = songs.chunked(2)
                    chunks.forEach { rowSongs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            rowSongs.forEach { song ->
                                Box(modifier = Modifier.weight(1f)) {
                                    GridSongItem(
                                        song = song,
                                        isCurrent = currentTrack?.id == song.id,
                                        isPlaying = isPlaying,
                                        isDarkTheme = isDarkTheme,
                                        onClick = { onTrackSelect(song) }
                                    )
                                }
                            }
                            if (rowSongs.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

// Skeleton State UI implementations
@Composable
fun SkeletonReleaseCard(isDarkTheme: Boolean) {
    val shimmerColor = if (isDarkTheme) Color(0x19FFFFFF) else Color(0x33000000)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(128.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(shimmerColor)
    )
}

@Composable
fun SkeletonGridItem(isDarkTheme: Boolean) {
    val shimmerColor = if (isDarkTheme) Color(0x19FFFFFF) else Color(0x33000000)
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(shimmerColor)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .width(100.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(shimmerColor)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(60.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(shimmerColor)
        )
    }
}

@Composable
fun GridSongItem(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDarkTheme: Boolean,
    onClick: () -> Unit
) {
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1E283A)
    val subColor = if (isDarkTheme) Color(0xFF90A4AE) else Color(0xFF64748B)

    GlassCard(
        isDarkTheme = isDarkTheme,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("song_item_card_${song.id}")
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
            ) {
                AsyncImage(
                    model = song.cover_url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Playing animation overlay
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        EqualizerWave(isPlaying = isPlaying, tint = Color(0xFF00F2FE))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = song.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent && isDarkTheme) Color(0xFF00F2FE) else textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = song.artist,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// Segment 2: SEARCH SCREEN VIEW
@Composable
fun SearchScreenView(
    songs: List<Song>,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    currentTrack: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    onTrackSelect: (Song) -> Unit,
    isDarkTheme: Boolean
) {
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1E283A)
    val inputBg = if (isDarkTheme) Color(0x2EFFFFFF) else Color(0x19000000)

    var selectedGenre by remember { mutableStateOf("All") }
    
    // Sort options: 
    // - "default"
    // - "title_asc"
    // - "title_desc"
    // - "date_newest"
    // - "date_oldest"
    var sortBy by remember { mutableStateOf("default") }
    
    // Dynamically scan genres
    val availableGenres = remember(songs) {
        val list = songs.map { it.genre?.trim() ?: "Uncategorized" }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
        listOf("All") + list
    }

    val filteredSongs = remember(songs, searchQuery, selectedGenre, sortBy) {
        var result = songs.filter { song ->
            val queryMatches = searchQuery.isBlank() || 
                    song.title.contains(searchQuery, ignoreCase = true) || 
                    song.artist.contains(searchQuery, ignoreCase = true)
            
            val songGenre = song.genre?.trim() ?: "Uncategorized"
            val genreMatches = selectedGenre == "All" || songGenre.equals(selectedGenre, ignoreCase = true)
            
            queryMatches && genreMatches
        }

        result = when (sortBy) {
            "title_asc" -> result.sortedBy { it.title.lowercase() }
            "title_desc" -> result.sortedByDescending { it.title.lowercase() }
            "date_newest" -> result.sortedWith { a, b ->
                val dateA = a.created_at ?: ""
                val dateB = b.created_at ?: ""
                dateB.compareTo(dateA) // Newest first
            }
            "date_oldest" -> result.sortedWith { a, b ->
                val dateA = a.created_at ?: ""
                val dateB = b.created_at ?: ""
                dateA.compareTo(dateB) // Oldest first
            }
            else -> result
        }

        result
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            text = "Explore & Search",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        // Glassmorphic styled search input field
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(inputBg)
                .border(
                    1.dp,
                    if (isDarkTheme) Color(0x1AFFFFFF) else Color(0x1A000000),
                    RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 14.dp, vertical = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            TextField(
                value = searchQuery,
                onValueChange = onSearchQueryChanged,
                placeholder = {
                    Text(
                        if (selectedGenre == "All") "Search all track titles, artists, beats..." else "Search within $selectedGenre...",
                        color = if (isDarkTheme) Color(0x9AFFFFFF) else Color(0x9A1E283A),
                        fontSize = 15.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = if (isDarkTheme) Color(0xCCFFFFFF) else Color(0xCC1E283A)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear",
                                tint = if (isDarkTheme) Color.White else Color.Black
                            )
                        }
                    }
                },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input_field")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Advanced Filter By Genre Section
        Text(
            text = "Filter by Genre",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDarkTheme) Color(0xB2FFFFFF) else Color(0xB21E283A),
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(availableGenres) { genre ->
                val isSelected = selectedGenre == genre
                val itemBgColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (isDarkTheme) Color(0xFF8B5CF6) else Color(0xFF1E283A)
                    } else {
                        if (isDarkTheme) Color(0x0DFFFFFF) else Color(0x0D000000)
                    },
                    label = "GenreBg"
                )
                val itemTextColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        Color.White
                    } else {
                        if (isDarkTheme) Color(0xB3FFFFFF) else Color(0xB31E283A)
                    },
                    label = "GenreText"
                )
                val itemBorderColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (isDarkTheme) Color(0xFF8B5CF6) else Color(0xFF1E283A)
                    } else {
                        if (isDarkTheme) Color(0x1AFFFFFF) else Color(0x1A000000)
                    },
                    label = "GenreBorder"
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(itemBgColor)
                        .border(1.dp, itemBorderColor, RoundedCornerShape(20.dp))
                        .clickable {
                            selectedGenre = genre
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("genre_pill_$genre"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = genre,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = itemTextColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Advanced Sort Section
        Text(
            text = "Sort Tracks",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDarkTheme) Color(0xB2FFFFFF) else Color(0xB21E283A),
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )

        val sortOptions = remember {
            listOf(
                Triple("default", "Default", Icons.Default.FilterList),
                Triple("title_asc", "Title (A-Z)", Icons.Default.SortByAlpha),
                Triple("title_desc", "Title (Z-A)", Icons.Default.SortByAlpha),
                Triple("date_newest", "Newest First", Icons.Default.Schedule),
                Triple("date_oldest", "Oldest First", Icons.Default.CalendarToday)
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(sortOptions) { (key, label, icon) ->
                val isSelected = sortBy == key
                val itemBgColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (isDarkTheme) Color(0xFF2563EB) else Color(0xFF475569)
                    } else {
                        if (isDarkTheme) Color(0x0DFFFFFF) else Color(0x0D000000)
                    },
                    label = "SortBg"
                )
                val itemTextColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        Color.White
                    } else {
                        if (isDarkTheme) Color(0xB3FFFFFF) else Color(0xB31E283A)
                    },
                    label = "SortText"
                )
                val itemBorderColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (isDarkTheme) Color(0xFF2563EB) else Color(0xFF475569)
                    } else {
                        if (isDarkTheme) Color(0x1AFFFFFF) else Color(0x1A000000)
                    },
                    label = "SortBorder"
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(itemBgColor)
                        .border(1.dp, itemBorderColor, RoundedCornerShape(20.dp))
                        .clickable {
                            sortBy = key
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("sort_pill_$key"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = itemTextColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = itemTextColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Results Summary & Clear Action Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filteredSongs.size} tracks found",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDarkTheme) Color(0x99FFFFFF) else Color(0x991E283A)
            )
            
            if (selectedGenre != "All" || sortBy != "default" || searchQuery.isNotEmpty()) {
                Text(
                    text = "Reset parameters",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkTheme) Color(0xFF60A5FA) else Color(0xFF2563EB),
                    modifier = Modifier
                        .clickable {
                            selectedGenre = "All"
                            sortBy = "default"
                            onSearchQueryChanged("")
                        }
                        .testTag("reset_search_parameters")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (filteredSongs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = if (isDarkTheme) Color(0x3BFFFFFF) else Color(0x3B000000),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No tracks fit your search or filters.",
                        color = if (isDarkTheme) Color(0xFF90A4AE) else Color(0xFF64748B),
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                items(filteredSongs) { song ->
                    ListSongItem(
                        song = song,
                        isCurrent = currentTrack?.id == song.id,
                        isPlaying = isPlaying,
                        onClick = { onTrackSelect(song) },
                        isDarkTheme = isDarkTheme
                    )
                }
            }
        }
    }
}

// Segment 3: LIBRARY SCREEN VIEW
@Composable
fun LibraryScreenView(
    songs: List<Song>,
    currentTrack: Song?,
    isPlaying: Boolean,
    isDarkTheme: Boolean,
    usingSupabase: Boolean,
    onTrackSelect: (Song) -> Unit,
    onManageSupabaseClick: () -> Unit
) {
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1E283A)
    val subColor = if (isDarkTheme) Color(0xFF90A4AE) else Color(0xFF64748B)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            Text(
                text = "My Music Horizon",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            // Connection card banner for Supabase configuration
            GlassCard(
                isDarkTheme = isDarkTheme,
                onClick = onManageSupabaseClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(
                                if (usingSupabase) Color(0x1910B981) else Color(0x1900F2FE)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (usingSupabase) Icons.Default.CloudQueue else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = if (usingSupabase) Color(0xFF10B981) else Color(0xFF00F2FE),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (usingSupabase) "Supabase Connection Online" else "Connect Supabase Database",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (usingSupabase) "Synced and streaming live song schemas" else "Enter project API credentials to play custom catalog files",
                            fontSize = 12.sp,
                            color = subColor
                        )
                    }
                    IconButton(onClick = onManageSupabaseClick) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Configure connection",
                            tint = textColor
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Currently In Queue (${songs.size} tracks)",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        items(songs) { song ->
            ListSongItem(
                song = song,
                isCurrent = currentTrack?.id == song.id,
                isPlaying = isPlaying,
                onClick = { onTrackSelect(song) },
                isDarkTheme = isDarkTheme
            )
        }
    }
}

// Row-based List Song Item reusable component
@Composable
fun ListSongItem(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    isDarkTheme: Boolean
) {
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1E283A)
    val subColor = if (isDarkTheme) Color(0xFF90A4AE) else Color(0xFF64748B)

    GlassCard(
        isDarkTheme = isDarkTheme,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                AsyncImage(
                    model = song.cover_url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrent && isDarkTheme) Color(0xFF00F2FE) else textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = song.artist,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isCurrent) {
                EqualizerWave(isPlaying = isPlaying, tint = Color(0xFF00F2FE))
                Spacer(modifier = Modifier.width(12.dp))
            }

            Text(
                text = song.duration,
                fontSize = 12.sp,
                color = subColor,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// Animated Equalizer Visualizer Component
@Composable
fun EqualizerWave(isPlaying: Boolean, tint: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .height(18.dp)
            .width(22.dp)
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "EqualizerTransition")

        // 4 active bars animating with different speeds and phase offsets
        val ratios = listOf(1400, 900, 1600, 1100).mapIndexed { idx, duration ->
            if (isPlaying) {
                infiniteTransition.animateFloat(
                    initialValue = 0.15f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(duration, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "bar_$idx"
                ).value
            } else {
                0.2f
            }
        }

        ratios.forEach { ratio ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(ratio)
                    .background(tint, RoundedCornerShape(2.dp))
            )
        }
    }
}

// Collapsible Now Playing Interface supporting slide-ups on mobile, and horizontal base decks on desktop
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun NowPlayingInterface(
    playerManager: AudioPlayerManager,
    isTablet: Boolean,
    isDarkTheme: Boolean
) {
    val currentSong by playerManager.currentTrack.collectAsState()
    val isPlaying by playerManager.isPlaying.collectAsState()
    val isLoading by playerManager.isLoading.collectAsState()
    val progress by playerManager.progress.collectAsState()
    val currentMs by playerManager.currentPositionMs.collectAsState()
    val durationMs by playerManager.durationMs.collectAsState()
    val volume by playerManager.volume.collectAsState()
    val isMuted by playerManager.isMuted.collectAsState()
    val isShuffle by playerManager.isShuffleEnabled.collectAsState()
    val isRepeat by playerManager.isRepeatEnabled.collectAsState()

    var isMobilePlayerExpanded by remember { mutableStateOf(false) }

    val activeTrack = currentSong ?: return // Hide completely if no song is loaded

    // Desktop/Tablet sticky horizontal player deck
    if (isTablet) {
        StickyDeckPlayer(
            song = activeTrack,
            isPlaying = isPlaying,
            isLoading = isLoading,
            progress = progress,
            currentMs = currentMs,
            durationMs = durationMs,
            volume = volume,
            isMuted = isMuted,
            isShuffle = isShuffle,
            isRepeat = isRepeat,
            onPlayPauseToggle = { playerManager.togglePlayPause() },
            onNext = { playerManager.nextTrack() },
            onPrevious = { playerManager.previousTrack() },
            onSeek = { playerManager.seekTo(it) },
            onVolumeChange = { playerManager.setVolume(it) },
            onMuteToggle = { playerManager.toggleMute() },
            onShuffleToggle = { playerManager.toggleShuffle() },
            onRepeatToggle = { playerManager.toggleRepeat() },
            isDarkTheme = isDarkTheme
        )
    } else {
        // Mobile layout: Compact bar expanding into a beautiful full-screen iOS-style glass bottom sheet
        AnimatedContent(
            targetState = isMobilePlayerExpanded,
            transitionSpec = {
                slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
                ) with slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                )
            },
            label = "MobileNowPlayingExpansion"
        ) { expanded ->
            if (expanded) {
                FullScreenMobilePlayer(
                    song = activeTrack,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    progress = progress,
                    currentMs = currentMs,
                    durationMs = durationMs,
                    volume = volume,
                    isMuted = isMuted,
                    isShuffle = isShuffle,
                    isRepeat = isRepeat,
                    onPlayPauseToggle = { playerManager.togglePlayPause() },
                    onNext = { playerManager.nextTrack() },
                    onPrevious = { playerManager.previousTrack() },
                    onSeek = { playerManager.seekTo(it) },
                    onVolumeChange = { playerManager.setVolume(it) },
                    onMuteToggle = { playerManager.toggleMute() },
                    onShuffleToggle = { playerManager.toggleShuffle() },
                    onRepeatToggle = { playerManager.toggleRepeat() },
                    onCollapse = { isMobilePlayerExpanded = false },
                    isDarkTheme = isDarkTheme
                )
            } else {
                CompactMobilePlayer(
                    song = activeTrack,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    progress = progress,
                    onPlayPauseToggle = { playerManager.togglePlayPause() },
                    onNext = { playerManager.nextTrack() },
                    onClick = { isMobilePlayerExpanded = true },
                    isDarkTheme = isDarkTheme
                )
            }
        }
    }
}

// Helper formats milliseconds (e.g. 195000 -> "3:15")
fun formatTime(ms: Int): String {
    val totalSecs = ms / 1000
    val minutes = totalSecs / 60
    val seconds = totalSecs % 60
    return String.format("%d:%02d", minutes, seconds)
}

// Base Sticky Deck Horizontal Player (Desktop/Tablet)
@Composable
fun StickyDeckPlayer(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    progress: Float,
    currentMs: Int,
    durationMs: Int,
    volume: Float,
    isMuted: Boolean,
    isShuffle: Boolean,
    isRepeat: Boolean,
    onPlayPauseToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onMuteToggle: () -> Unit,
    onShuffleToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    isDarkTheme: Boolean
) {
    val deckBg = if (isDarkTheme) Color(0xDD0D162B) else Color(0xEEFFFFFF)
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1E283A)
    val subColor = if (isDarkTheme) Color(0xFF90A4AE) else Color(0xFF64748B)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(deckBg)
            .border(
                1.dp,
                if (isDarkTheme) Color(0x19FFFFFF) else Color(0x1A000000),
                RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
            .shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Track Artwork & Metadata
        Row(
            modifier = Modifier.weight(1.5f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                AsyncImage(
                    model = song.cover_url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = song.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = song.artist,
                    fontSize = 12.sp,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Center Controller (Play/Pause, Slider progress, times)
        Column(
            modifier = Modifier.weight(3f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Shuffle Button with Active Glow/Indicator
                IconButton(onClick = onShuffleToggle) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffle) Color(0xFF00F2FE) else subColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Prev
                IconButton(onClick = onPrevious) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous Track",
                        tint = textColor,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Large Circular Toggle with Loading Skeleton indicator
                Box(contentAlignment = Alignment.Center) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color(0xFF00F2FE),
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    IconButton(
                        onClick = onPlayPauseToggle,
                        modifier = Modifier
                            .background(
                                if (isDarkTheme) Color(0x3BFFFFFF) else Color(0x0C000000),
                                CircleShape
                            )
                            .size(46.dp)
                            .testTag("desktop_play_pause")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = textColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Next
                IconButton(onClick = onNext) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next Track",
                        tint = textColor,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Repeat
                IconButton(onClick = onRepeatToggle) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = "Repeat",
                        tint = if (isRepeat) Color(0xFF00F2FE) else subColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Time Scrubber Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatTime(currentMs),
                    fontSize = 11.sp,
                    color = subColor,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.End
                )

                // Drag Slider Seek scrubber
                Slider(
                    value = progress,
                    onValueChange = onSeek,
                    colors = SliderDefaults.colors(
                        thumbColor = if (isDarkTheme) Color(0xFF00F2FE) else Color(0xFF1E283A),
                        activeTrackColor = if (isDarkTheme) Color(0xFF00F2FE) else Color(0xFF1E283A),
                        inactiveTrackColor = if (isDarkTheme) Color(0x3BFFFFFF) else Color(0x19000000)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("scrubber_slider")
                )

                Text(
                    text = if (durationMs > 0) formatTime(durationMs) else song.duration,
                    fontSize = 11.sp,
                    color = subColor,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.Start
                )
            }
        }

        // Right volume panel controls
        Row(
            modifier = Modifier.weight(1.5f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onMuteToggle) {
                Icon(
                    imageVector = when {
                        isMuted || volume == 0f -> Icons.Default.VolumeMute
                        volume < 0.5f -> Icons.Default.VolumeDown
                        else -> Icons.Default.VolumeUp
                    },
                    contentDescription = "Volume State",
                    tint = textColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Slider(
                value = if (isMuted) 0f else volume,
                onValueChange = onVolumeChange,
                colors = SliderDefaults.colors(
                    thumbColor = textColor,
                    activeTrackColor = textColor,
                    inactiveTrackColor = if (isDarkTheme) Color(0x2EFFFFFF) else Color(0x1D000000)
                ),
                modifier = Modifier
                    .width(100.dp)
                    .testTag("volume_slider")
            )
        }
    }
}

// Compact Mobile Bottom Player Row (Expanded Swipe Trigger)
@Composable
fun CompactMobilePlayer(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    progress: Float,
    onPlayPauseToggle: () -> Unit,
    onNext: () -> Unit,
    onClick: () -> Unit,
    isDarkTheme: Boolean
) {
    val barBg = if (isDarkTheme) Color(0xF20B1324) else Color(0xF6FFFFFF)
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1E283A)
    val subColor = if (isDarkTheme) Color(0xFF90A4AE) else Color(0xFF64748B)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(barBg)
            .border(
                0.5.dp,
                if (isDarkTheme) Color(0x1CFFFFFF) else Color(0x19000000),
                RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            )
            .clickable { onClick() }
            .padding(bottom = 8.dp) // Cushion above bottom hardware panel
    ) {
        // Micro miniature linear progress top line of the player
        Box(
            modifier = Modifier
                .fillMaxWidth()
                    .height(2.dp)
                    .background(if (isDarkTheme) Color(0x19FFFFFF) else Color(0x19000000))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .background(Color(0xFF00F2FE))
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                AsyncImage(
                    model = song.cover_url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = song.artist,
                    fontSize = 11.sp,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Circular controls HUD
            Box(contentAlignment = Alignment.Center) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color(0xFF00F2FE),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(
                    onClick = onPlayPauseToggle,
                    modifier = Modifier.testTag("mobile_compact_play_pause")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = textColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            IconButton(onClick = onNext) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next",
                    tint = textColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

// Full-screen iOS Apple Music style sliding bottom sheet (Mobile Playing Panel)
@Composable
fun FullScreenMobilePlayer(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    progress: Float,
    currentMs: Int,
    durationMs: Int,
    volume: Float,
    isMuted: Boolean,
    isShuffle: Boolean,
    isRepeat: Boolean,
    onPlayPauseToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onMuteToggle: () -> Unit,
    onShuffleToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    onCollapse: () -> Unit,
    isDarkTheme: Boolean
) {
    val barBg = if (isDarkTheme) Color(0xFA040B18) else Color(0xFAF4F7FC)
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1E283A)
    val subColor = if (isDarkTheme) Color(0xFF90A4AE) else Color(0xFF64748B)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(barBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top drag notch bar identifier
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(5.dp)
                .clip(CircleShape)
                .background(if (isDarkTheme) Color(0x2BFFFFFF) else Color(0x1F000000))
                .clickable { onCollapse() }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCollapse) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Close player dashboard",
                    tint = textColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "NOW PLAYING",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                color = subColor
            )
            IconButton(onClick = {}) {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = "More details",
                    tint = textColor
                )
            }
        }

        Spacer(modifier = Modifier.weight(0.4f))

        // Large high-res cover art panel
        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .aspectRatio(1f)
                .shadow(24.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
        ) {
            AsyncImage(
                model = song.cover_url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.weight(0.4f))

        // Song Title artist names labels
        Column(
            modifier = Modifier.fillMaxWidth(0.9f),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = song.artist,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF00F2FE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = {}) {
                    Icon(
                        imageVector = Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = textColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Time seek bar tracks
        Column(modifier = Modifier.fillMaxWidth(0.9f)) {
            Slider(
                value = progress,
                onValueChange = onSeek,
                colors = SliderDefaults.colors(
                    thumbColor = textColor,
                    activeTrackColor = Color(0xFF00F2FE),
                    inactiveTrackColor = if (isDarkTheme) Color(0x1EFFFFFF) else Color(0x19000000)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mobile_scrubber_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime(currentMs),
                    fontSize = 12.sp,
                    color = subColor,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (durationMs > 0) formatTime(durationMs) else song.duration,
                    fontSize = 12.sp,
                    color = subColor,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.weight(0.5f))

        // Controllers HUD array
        Row(
            modifier = Modifier.fillMaxWidth(0.95f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = onShuffleToggle) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (isShuffle) Color(0xFF00F2FE) else subColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(onClick = onPrevious) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Previous Track",
                    tint = textColor,
                    modifier = Modifier.size(44.dp)
                )
            }

            Box(contentAlignment = Alignment.Center) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color(0xFF00F2FE),
                        strokeWidth = 4.dp,
                        modifier = Modifier.size(76.dp)
                    )
                }
                IconButton(
                    onClick = onPlayPauseToggle,
                    modifier = Modifier
                        .shadow(12.dp, CircleShape)
                        .background(
                            if (isDarkTheme) Color(0x15FFFFFF) else Color(0x0C050B18),
                            CircleShape
                        )
                        .border(
                            1.dp,
                            if (isDarkTheme) Color(0x22FFFFFF) else Color(0x1C050B18),
                            CircleShape
                        )
                        .size(72.dp)
                        .testTag("mobile_full_play_pause")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = textColor,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            IconButton(onClick = onNext) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next Track",
                    tint = textColor,
                    modifier = Modifier.size(44.dp)
                )
            }

            IconButton(onClick = onRepeatToggle) {
                Icon(
                    imageVector = Icons.Default.Repeat,
                    contentDescription = "Repeat",
                    tint = if (isRepeat) Color(0xFF00F2FE) else subColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(0.5f))

        // Mobile Sound HUD slider Volume Control Slider with a mute/unmute toggle icon.
        Row(
            modifier = Modifier.fillMaxWidth(0.85f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMuteToggle) {
                Icon(
                    imageVector = when {
                        isMuted || volume == 0f -> Icons.Default.VolumeMute
                        volume < 0.5f -> Icons.Default.VolumeDown
                        else -> Icons.Default.VolumeUp
                    },
                    contentDescription = "Mute icon toggle",
                    tint = subColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Slider(
                value = if (isMuted) 0f else volume,
                onValueChange = onVolumeChange,
                colors = SliderDefaults.colors(
                    thumbColor = textColor,
                    activeTrackColor = textColor,
                    inactiveTrackColor = if (isDarkTheme) Color(0x19FFFFFF) else Color(0x1F000000)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("mobile_volume_slider")
            )

            Icon(
                imageVector = Icons.Default.VolumeUp,
                contentDescription = null,
                tint = subColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.weight(0.4f))
    }
}

// Dialog popup to input Supabase Endpoint details
@Composable
fun SupabaseConfigDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onClear: () -> Unit,
    currentUrl: String,
    currentKey: String,
    isDarkTheme: Boolean
) {
    var urlVal by remember { mutableStateOf(currentUrl) }
    var keyVal by remember { mutableStateOf(currentKey) }

    val textColor = if (isDarkTheme) Color.White else Color(0xFF1E283A)
    val cardBg = if (isDarkTheme) Color(0xFF0B1220) else Color(0xFFFFFFFF)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.SettingsInputComponent,
                    contentDescription = null,
                    tint = Color(0xFF00F2FE),
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Supabase Connect",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Provide your Supabase URL & Anon Key to fetch your songs table dynamically.",
                    fontSize = 12.sp,
                    color = if (isDarkTheme) Color(0xFF90A4AE) else Color(0xFF64748B),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Endpoint URL Field
                OutlinedTextField(
                    value = urlVal,
                    onValueChange = { urlVal = it },
                    label = { Text("Supabase URL") },
                    placeholder = { Text("https://xxx.supabase.co") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedLabelColor = Color(0xFF00F2FE),
                        focusedBorderColor = Color(0xFF00F2FE)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("supabase_url_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Anon key field
                OutlinedTextField(
                    value = keyVal,
                    onValueChange = { keyVal = it },
                    label = { Text("Anon Service Key") },
                    placeholder = { Text("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedLabelColor = Color(0xFF00F2FE),
                        focusedBorderColor = Color(0xFF00F2FE)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("supabase_key_input")
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Reset credentials
                    OutlinedButton(
                        onClick = onClear,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("supabase_clear_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Reset Demo")
                    }

                    // Save / Connect
                    Button(
                        onClick = {
                            onSave(urlVal, keyVal)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00F2FE),
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("supabase_connect_save_button")
                    ) {
                        Text("Connect", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
