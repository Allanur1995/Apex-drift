package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ads.AdMobBanner
import com.example.ads.AdMobManager
import com.example.audio.SoundEffectsEngine
import com.example.auth.findActivity
import com.example.auth.signOut
import com.example.data.GameRepository
import com.example.data.UserPreferences
import com.example.game.RaceScreen
import com.example.game.drawPlayerSupercar
import com.example.model.AchievementCatalog
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.CarCatalog
import com.example.model.CarSpec
import com.example.model.DailyBonusClock
import com.example.model.HudLayoutStyle
import com.example.model.LeaderboardEntry
import com.example.model.LocalizedStrings
import com.example.model.NeonCatalog
import com.example.model.NeonUnderglowPreset
import com.example.model.PlayerProfile
import com.example.model.RaceRun
import com.example.model.SynthTrack
import com.example.model.UiState
import com.example.model.UpgradeStat
import com.example.model.WeatherMode
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.CarbonMidnight
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NitroCrimson
import com.example.ui.theme.PitCardBorder
import com.example.ui.theme.PitSlate
import com.example.ui.theme.SteelGray
import java.util.Locale

enum class MainTab {
    RACE,
    GARAGE,
    TROPHIES,
    RANKS
}

private enum class GarageSubTab {
    CARS,
    TUNING,
    NEON
}

@Composable
fun MainAppScaffold(
    currentUserId: String,
    viewModel: GameViewModel,
    userPrefs: UserPreferences,
    soundEngine: SoundEffectsEngine,
    adMobManager: AdMobManager,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onWeatherModeChange: (WeatherMode) -> Unit,
    onSelectTrack: (SynthTrack) -> Unit,
    onHudLayoutChange: (HudLayoutStyle) -> Unit,
    onToggleGhost: (Boolean) -> Unit
) {
    val profileState by viewModel.profileState.collectAsState()
    val recentRunsState by viewModel.recentRunsState.collectAsState()
    val leaderboardState by viewModel.leaderboardState.collectAsState()
    val actionMessage by viewModel.actionMessage.collectAsState()
    val lastDailyClaim by viewModel.lastDailyClaim.collectAsState()
    val isRewardedReady by adMobManager.isRewardedReady.collectAsState()

    val strings = AppStrings.forLanguage(userPrefs.language)
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(MainTab.RACE) }
    var isRacing by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showDailyBonus by remember { mutableStateOf(false) }
    var autoPromptedDaily by remember(currentUserId) { mutableStateOf(false) }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearActionMessage()
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonMidnight),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonMidnight)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = NitroCrimson
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.ensureProfile() },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = CarbonMidnight)
                    ) {
                        Text(strings.retry)
                    }
                }
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CarbonMidnight),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            } else if (isRacing) {
                RaceScreen(
                    userId = currentUserId,
                    profile = profile,
                    language = userPrefs.language,
                    weatherMode = userPrefs.weatherMode,
                    synthTrack = SynthTrack.byIndex(userPrefs.synthTrackIndex),
                    musicEnabled = userPrefs.musicEnabled,
                    hudLayout = userPrefs.hudLayout,
                    ghostEnabled = userPrefs.ghostEnabled,
                    onToggleMusic = onToggleMusic,
                    onSelectTrack = onSelectTrack,
                    onHudLayoutChange = onHudLayoutChange,
                    onToggleGhost = onToggleGhost,
                    viewModel = viewModel,
                    soundEngine = soundEngine,
                    adMobManager = adMobManager,
                    onExitToLobby = { isRacing = false }
                )
            } else {
                LaunchedEffect(profile.lastDailyClaimDay) {
                    if (!autoPromptedDaily) {
                        autoPromptedDaily = true
                        if (profile.lastDailyClaimDay != DailyBonusClock.todayKey()) {
                            showDailyBonus = true
                        }
                    }
                }
                if (activeTab != MainTab.RACE) {
                    BackHandler { activeTab = MainTab.RACE }
                }

                val claimableAchievementsCount = remember(profile) {
                    AchievementCatalog.allAchievements.count {
                        it.isUnlocked(profile) && !profile.claimedAchievementIds.contains(it.id)
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp
                    Scaffold(
                        containerColor = CarbonMidnight,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (!useRail) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AsphaltDeep)
                                        .navigationBarsPadding()
                                ) {
                                    AdMobBanner()
                                    HorizontalDivider(color = PitCardBorder, thickness = 1.dp)
                                    NavigationBar(
                                        containerColor = AsphaltDeep,
                                        contentColor = IceWhite,
                                        windowInsets = WindowInsets(0, 0, 0, 0)
                                    ) {
                                        MainTab.entries.forEach { tab ->
                                            val selected = tab == activeTab
                                            val label = when (tab) {
                                                MainTab.RACE -> strings.tabRace
                                                MainTab.GARAGE -> strings.tabGarage
                                                MainTab.TROPHIES -> strings.tabTrophies
                                                MainTab.RANKS -> strings.tabRanks
                                            }
                                            val icon = when (tab) {
                                                MainTab.RACE -> if (selected) Icons.Rounded.Flag else Icons.Outlined.Flag
                                                MainTab.GARAGE -> if (selected) Icons.Rounded.DirectionsCar else Icons.Outlined.DirectionsCar
                                                MainTab.TROPHIES -> if (selected) Icons.Rounded.WorkspacePremium else Icons.Outlined.WorkspacePremium
                                                MainTab.RANKS -> if (selected) Icons.Rounded.EmojiEvents else Icons.Outlined.EmojiEvents
                                            }
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    soundEngine.playClick()
                                                    activeTab = tab
                                                },
                                                icon = {
                                                    if (tab == MainTab.TROPHIES && claimableAchievementsCount > 0) {
                                                        BadgedBox(
                                                            badge = {
                                                                Badge(
                                                                    containerColor = ChampionshipGold,
                                                                    contentColor = CarbonMidnight
                                                                ) {
                                                                    Text("$claimableAchievementsCount")
                                                                }
                                                            }
                                                        ) {
                                                            Icon(icon, contentDescription = label)
                                                        }
                                                    } else {
                                                        Icon(icon, contentDescription = label)
                                                    }
                                                },
                                                label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = CarbonMidnight,
                                                    selectedTextColor = ElectricCyan,
                                                    indicatorColor = ElectricCyan,
                                                    unselectedIconColor = SteelGray,
                                                    unselectedTextColor = SteelGray
                                                ),
                                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = AsphaltDeep,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .statusBarsPadding()
                                        .navigationBarsPadding()
                                ) {
                                    Spacer(Modifier.height(16.dp))
                                    MainTab.entries.forEach { tab ->
                                        val selected = tab == activeTab
                                        val label = when (tab) {
                                            MainTab.RACE -> strings.tabRace
                                            MainTab.GARAGE -> strings.tabGarage
                                            MainTab.TROPHIES -> strings.tabTrophies
                                            MainTab.RANKS -> strings.tabRanks
                                        }
                                        val icon = when (tab) {
                                            MainTab.RACE -> if (selected) Icons.Rounded.Flag else Icons.Outlined.Flag
                                            MainTab.GARAGE -> if (selected) Icons.Rounded.DirectionsCar else Icons.Outlined.DirectionsCar
                                            MainTab.TROPHIES -> if (selected) Icons.Rounded.WorkspacePremium else Icons.Outlined.WorkspacePremium
                                            MainTab.RANKS -> if (selected) Icons.Rounded.EmojiEvents else Icons.Outlined.EmojiEvents
                                        }
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = {
                                                soundEngine.playClick()
                                                activeTab = tab
                                            },
                                            icon = {
                                                if (tab == MainTab.TROPHIES && claimableAchievementsCount > 0) {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge(
                                                                containerColor = ChampionshipGold,
                                                                contentColor = CarbonMidnight
                                                            ) {
                                                                Text("$claimableAchievementsCount")
                                                            }
                                                        }
                                                    ) {
                                                        Icon(icon, contentDescription = label)
                                                    }
                                                } else {
                                                    Icon(icon, contentDescription = label)
                                                }
                                            },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    when (activeTab) {
                                        MainTab.RACE -> LobbyTab(
                                            profile = profile,
                                            strings = strings,
                                            language = userPrefs.language,
                                            weatherMode = userPrefs.weatherMode,
                                            ghostEnabled = userPrefs.ghostEnabled,
                                            isRewardedReady = isRewardedReady,
                                            onWeatherModeChange = { mode ->
                                                soundEngine.playClick()
                                                onWeatherModeChange(mode)
                                            },
                                            onToggleGhost = { enabled ->
                                                soundEngine.playClick()
                                                onToggleGhost(enabled)
                                            },
                                            onOpenDailyBonus = {
                                                soundEngine.playClick()
                                                showDailyBonus = true
                                            },
                                            onStartRace = {
                                                soundEngine.playClick()
                                                isRacing = true
                                            },
                                            onWatchBonusAd = {
                                                soundEngine.playClick()
                                                adMobManager.showRewardedAd(
                                                    activity = activity,
                                                    onRewardEarned = {
                                                        viewModel.grantAdCoins(250L)
                                                        soundEngine.playPowerup()
                                                    },
                                                    onNotReady = {
                                                        adMobManager.preloadRewarded()
                                                    }
                                                )
                                            },
                                            onOpenGarage = {
                                                soundEngine.playClick()
                                                activeTab = MainTab.GARAGE
                                            },
                                            onOpenSettings = {
                                                soundEngine.playClick()
                                                showSettings = true
                                            }
                                        )
                                        MainTab.GARAGE -> GarageTab(
                                            profile = profile,
                                            strings = strings,
                                            language = userPrefs.language,
                                            isRewardedReady = isRewardedReady,
                                            onCarAction = { car ->
                                                soundEngine.playClick()
                                                viewModel.unlockOrSelectCar(car, profile)
                                            },
                                            onUpgrade = { stat ->
                                                soundEngine.playClick()
                                                viewModel.upgradeStat(stat)
                                            },
                                            onNeonAction = { neon ->
                                                soundEngine.playClick()
                                                viewModel.unlockOrSelectNeon(neon)
                                            },
                                            onWatchBonusAd = {
                                                soundEngine.playClick()
                                                adMobManager.showRewardedAd(
                                                    activity = activity,
                                                    onRewardEarned = {
                                                        viewModel.grantAdCoins(250L)
                                                        soundEngine.playPowerup()
                                                    },
                                                    onNotReady = {
                                                        adMobManager.preloadRewarded()
                                                    }
                                                )
                                            },
                                            onOpenSettings = {
                                                soundEngine.playClick()
                                                showSettings = true
                                            }
                                        )
                                        MainTab.TROPHIES -> TrophiesTab(
                                            profile = profile,
                                            strings = strings,
                                            language = userPrefs.language,
                                            onClaimAchievement = { spec ->
                                                soundEngine.playPowerup()
                                                viewModel.claimAchievementReward(spec)
                                            },
                                            onEquipBadge = { badgeId ->
                                                soundEngine.playClick()
                                                viewModel.equipDriverBadge(badgeId)
                                            },
                                            onOpenSettings = {
                                                soundEngine.playClick()
                                                showSettings = true
                                            }
                                        )
                                        MainTab.RANKS -> RanksTab(
                                            currentUserId = currentUserId,
                                            profile = profile,
                                            leaderboardState = leaderboardState,
                                            recentRunsState = recentRunsState,
                                            strings = strings,
                                            language = userPrefs.language,
                                            onOpenSettings = {
                                                soundEngine.playClick()
                                                showSettings = true
                                            }
                                        )
                                    }
                                }
                                if (useRail) {
                                    AdMobBanner(modifier = Modifier.navigationBarsPadding())
                                }
                            }
                        }
                    }
                }

                if (showDailyBonus) {
                    DailyLoginBonusDialog(
                        profile = profile,
                        strings = strings,
                        language = userPrefs.language,
                        lastClaimResult = lastDailyClaim,
                        onClaim = {
                            soundEngine.playPowerup()
                            viewModel.claimDailyLoginBonus()
                        },
                        onDismiss = {
                            showDailyBonus = false
                            viewModel.clearDailyClaimBanner()
                        }
                    )
                }

                if (showSettings) {
                    SettingsDialog(
                        profile = profile,
                        prefs = userPrefs,
                        strings = strings,
                        onDismiss = { showSettings = false },
                        onToggleSound = onToggleSound,
                        onToggleMusic = onToggleMusic,
                        onToggleHaptics = onToggleHaptics,
                        onLanguageChange = onLanguageChange,
                        onSelectTrack = onSelectTrack,
                        onHudLayoutChange = onHudLayoutChange,
                        onToggleGhost = onToggleGhost,
                        onSaveName = { name ->
                            viewModel.updateDriverName(name) { showSettings = false }
                        },
                        onSignOut = {
                            showSettings = false
                            signOut(credentialManager, scope)
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun TopProfileBar(
    profile: PlayerProfile,
    language: AppLanguage = AppLanguage.TK,
    onOpenSettings: () -> Unit
) {
    val equippedBadge = remember(profile.equippedBadgeId) {
        if (profile.equippedBadgeId.isBlank()) null else AchievementCatalog.byId(profile.equippedBadgeId)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "APEX DRIFT",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
                letterSpacing = 2.sp
            )
            Text(
                text = profile.driverName,
                style = MaterialTheme.typography.headlineMedium,
                color = IceWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (equippedBadge != null) {
                val badgeTitle = if (language == AppLanguage.TK) equippedBadge.badgeTitleTk else equippedBadge.badgeTitleEn
                Spacer(modifier = Modifier.height(3.dp))
                Surface(
                    shape = CircleShape,
                    color = equippedBadge.tier.accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, equippedBadge.tier.accentColor.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MilitaryTech,
                            contentDescription = null,
                            tint = equippedBadge.tier.accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = badgeTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = equippedBadge.tier.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = PitSlate.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = ChampionshipGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "%,d".format(profile.coins),
                        style = MaterialTheme.typography.labelLarge,
                        color = IceWhite
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = PitSlate.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, PitCardBorder)
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = IceWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun LobbyTab(
    profile: PlayerProfile,
    strings: LocalizedStrings,
    language: AppLanguage,
    weatherMode: WeatherMode,
    ghostEnabled: Boolean,
    isRewardedReady: Boolean,
    onWeatherModeChange: (WeatherMode) -> Unit,
    onToggleGhost: (Boolean) -> Unit,
    onOpenDailyBonus: () -> Unit,
    onStartRace: () -> Unit,
    onWatchBonusAd: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val activeCar = remember(profile.selectedCarId) { CarCatalog.byId(profile.selectedCarId) }
    val activeNeon = remember(profile.neonColorId) { NeonCatalog.byId(profile.neonColorId) }
    var showcaseTime by remember { mutableFloatStateOf(0f) }

    val previewHeadlight = when (weatherMode) {
        WeatherMode.SUNSET -> 0.45f
        WeatherMode.NIGHT -> 1.0f
        WeatherMode.RAIN -> 0.92f
        WeatherMode.DYNAMIC -> 0.90f
    }
    val previewWetness = when (weatherMode) {
        WeatherMode.SUNSET -> 0.25f
        WeatherMode.NIGHT -> 0.40f
        WeatherMode.RAIN -> 1.0f
        WeatherMode.DYNAMIC -> 0.60f
    }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (last != 0L) {
                    showcaseTime += (nanos - last) / 1_000_000_000f
                }
                last = nanos
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_lobby_horizon_1797138163593),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CarbonMidnight.copy(alpha = 0.85f),
                            CarbonMidnight.copy(alpha = 0.35f),
                            CarbonMidnight.copy(alpha = 0.88f),
                            CarbonMidnight
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TopProfileBar(profile = profile, language = language, onOpenSettings = onOpenSettings)

            Spacer(modifier = Modifier.height(4.dp))

            // Career Telemetry Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LobbyStatCard(
                    label = strings.bestScore,
                    value = "%,d".format(profile.highScore),
                    accent = ChampionshipGold,
                    modifier = Modifier.weight(1f)
                )
                LobbyStatCard(
                    label = strings.totalRuns,
                    value = "${profile.totalRuns}",
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
                LobbyStatCard(
                    label = strings.distance,
                    value = String.format(Locale.US, "%.1f km", profile.totalDistanceKm),
                    accent = IceWhite,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            DailyStreakBannerCard(
                profile = profile,
                strings = strings,
                language = language,
                onClick = onOpenDailyBonus,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Active Supercar Studio Turntable Card
            val isShowcaseNitro = (showcaseTime % 6f) > 4.4f
            val showcaseTilt = kotlin.math.sin(showcaseTime * 1.15f) * 9.5f
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenGarage),
                shape = MaterialTheme.shapes.large,
                color = CarbonMidnight.copy(alpha = 0.86f),
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            activeNeon.color.copy(alpha = 0.80f),
                            PitCardBorder,
                            activeNeon.color.copy(alpha = 0.35f)
                        )
                    )
                )
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    PitSlate.copy(alpha = 0.90f),
                                    CarbonMidnight.copy(alpha = 0.96f)
                                )
                            )
                        )
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeCar.name.uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = IceWhite
                            )
                            Text(
                                text = if (language == AppLanguage.TK) activeCar.taglineTk else activeCar.taglineEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SteelGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = activeNeon.color.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, activeNeon.color.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "LV ${profile.engineLevel}/${profile.nitroLevel}/${profile.handlingLevel}/${profile.magnetLevel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = activeNeon.color,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        AsphaltDeep.copy(alpha = 0.55f),
                                        CarbonMidnight.copy(alpha = 0.95f)
                                    )
                                )
                            )
                            .border(1.dp, PitCardBorder.copy(alpha = 0.55f), MaterialTheme.shapes.medium),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Studio overhead twin spotlight cones
                            drawOval(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.14f),
                                        activeNeon.color.copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                ),
                                topLeft = Offset(size.width * 0.22f, -size.height * 0.2f),
                                size = androidx.compose.ui.geometry.Size(size.width * 0.56f, size.height * 1.1f)
                            )
                            // Carbon showroom floor grid lines
                            for (gx in 1..7) {
                                val x = size.width * (gx / 8f)
                                drawLine(
                                    color = IceWhite.copy(alpha = 0.045f),
                                    start = Offset(x, size.height * 0.2f),
                                    end = Offset(x, size.height),
                                    strokeWidth = 1f
                                )
                            }
                            for (gy in 1..4) {
                                val y = size.height * (0.28f + gy * 0.17f)
                                drawLine(
                                    color = IceWhite.copy(alpha = 0.05f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                            }
                            // Illuminated turntable ring
                            drawOval(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        activeNeon.color.copy(alpha = 0.36f),
                                        CarbonMidnight.copy(alpha = 0.65f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.5f, size.height * 0.58f),
                                    radius = size.minDimension * 0.58f
                                ),
                                topLeft = Offset(size.width * 0.14f, size.height * 0.16f),
                                size = androidx.compose.ui.geometry.Size(size.width * 0.72f, size.height * 0.78f)
                            )
                            drawOval(
                                color = activeNeon.color.copy(alpha = 0.32f),
                                topLeft = Offset(size.width * 0.18f, size.height * 0.24f),
                                size = androidx.compose.ui.geometry.Size(size.width * 0.64f, size.height * 0.64f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f)
                            )
                            drawPlayerSupercar(
                                car = activeCar,
                                centerX = size.width * 0.5f,
                                centerY = size.height * 0.56f,
                                carWidth = 74f,
                                carHeight = 148f,
                                tiltDegrees = showcaseTilt,
                                nitroActive = isShowcaseNitro,
                                shieldActive = false,
                                animTimeSec = showcaseTime,
                                neonColor = activeNeon.color,
                                headlightIntensity = previewHeadlight,
                                wetReflectionIntensity = previewWetness,
                                brakeFlare = (kotlin.math.abs(showcaseTilt) / 10f).coerceIn(0f, 0.85f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Dynamic Weather & Lighting Selector
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.medium,
                color = PitSlate.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, PitCardBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = strings.weatherLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        letterSpacing = 1.1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeatherMode.entries.forEach { mode ->
                            val selected = mode == weatherMode
                            val modeAccent = when (mode) {
                                WeatherMode.DYNAMIC -> ElectricCyan
                                WeatherMode.SUNSET -> Color(0xFFFF8A3D)
                                WeatherMode.NIGHT -> Color(0xFF90CAF9)
                                WeatherMode.RAIN -> EmeraldShield
                            }
                            val modeIcon = when (mode) {
                                WeatherMode.DYNAMIC -> Icons.Rounded.AutoAwesome
                                WeatherMode.SUNSET -> Icons.Rounded.WbSunny
                                WeatherMode.NIGHT -> Icons.Rounded.NightsStay
                                WeatherMode.RAIN -> Icons.Rounded.WaterDrop
                            }
                            Surface(
                                onClick = { onWeatherModeChange(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("weather_${mode.id}"),
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) modeAccent.copy(alpha = 0.22f) else AsphaltDeep,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) modeAccent else PitCardBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = modeIcon,
                                        contentDescription = AppStrings.weatherLabel(strings, mode),
                                        tint = if (selected) modeAccent else SteelGray,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = AppStrings.weatherLabel(strings, mode),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) IceWhite else SteelGray,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Personal Best Ghost Racer Mode Toggle
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.medium,
                color = PitSlate.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, if (ghostEnabled) ElectricCyan.copy(alpha = 0.45f) else PitCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.ghostModeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = if (profile.highScore > 0L) "${strings.bestScore}: %,d".format(profile.highScore) else strings.noGhostYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = ghostEnabled,
                        onCheckedChange = onToggleGhost,
                        modifier = Modifier.testTag("lobby_ghost_toggle")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Primary Start Race CTA + Rewarded Ad Bonus
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onStartRace,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("start_race_button"),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = CarbonMidnight
                    )
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.startRace,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                }

                OutlinedButton(
                    onClick = onWatchBonusAd,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("lobby_rewarded_ad_button"),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.2.dp, ChampionshipGold.copy(alpha = 0.75f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PitSlate.copy(alpha = 0.8f),
                        contentColor = ChampionshipGold
                    )
                ) {
                    Icon(Icons.Rounded.PlayCircle, null, tint = ChampionshipGold)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isRewardedReady) "${strings.dailyBonusAd} • ${strings.watchAdCoins}" else strings.adLoading,
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampionshipGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LobbyStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = PitSlate.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, PitCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SteelGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GarageTab(
    profile: PlayerProfile,
    strings: LocalizedStrings,
    language: AppLanguage,
    isRewardedReady: Boolean,
    onCarAction: (CarSpec) -> Unit,
    onUpgrade: (UpgradeStat) -> Unit,
    onNeonAction: (NeonUnderglowPreset) -> Unit,
    onWatchBonusAd: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedSubTab by remember { mutableStateOf(GarageSubTab.TUNING) }
    val activeCar = remember(profile.selectedCarId) { CarCatalog.byId(profile.selectedCarId) }
    val activeNeon = remember(profile.neonColorId) { NeonCatalog.byId(profile.neonColorId) }

    var previewTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (last != 0L) {
                    previewTime += (nanos - last) / 1_000_000_000f
                }
                last = nanos
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonMidnight),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_garage_bay_1797138164250),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    CarbonMidnight.copy(alpha = 0.85f),
                                    CarbonMidnight.copy(alpha = 0.40f),
                                    CarbonMidnight
                                )
                            )
                        )
                )
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    TopProfileBar(profile = profile, language = language, onOpenSettings = onOpenSettings)
                    Text(
                        text = strings.garageTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = IceWhite,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Live Pit-Bay Showcase with Custom Neon & Wet Floor Reflections
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = MaterialTheme.shapes.large,
                color = PitSlate,
                border = BorderStroke(1.2.dp, activeNeon.color.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 114.dp, height = 136.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(AsphaltDeep, CarbonMidnight)
                                )
                            )
                            .border(1.dp, activeNeon.color.copy(alpha = 0.55f), MaterialTheme.shapes.medium),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(activeNeon.color.copy(alpha = 0.30f), Color.Transparent),
                                    center = Offset(size.width * 0.5f, size.height * 0.56f),
                                    radius = size.minDimension * 0.52f
                                ),
                                radius = size.minDimension * 0.52f,
                                center = Offset(size.width * 0.5f, size.height * 0.56f)
                            )
                            drawPlayerSupercar(
                                car = activeCar,
                                centerX = size.width * 0.5f,
                                centerY = size.height * 0.54f,
                                carWidth = 48f,
                                carHeight = 94f,
                                tiltDegrees = kotlin.math.sin(previewTime * 1.4f) * 6f,
                                nitroActive = selectedSubTab == GarageSubTab.TUNING,
                                shieldActive = false,
                                animTimeSec = previewTime,
                                neonColor = activeNeon.color,
                                headlightIntensity = 0.9f,
                                wetReflectionIntensity = 0.85f,
                                brakeFlare = 0.55f
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = activeCar.name.uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = IceWhite
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(activeNeon.color)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (language == AppLanguage.TK) activeNeon.nameTk else activeNeon.nameEn,
                                style = MaterialTheme.typography.labelLarge,
                                color = activeNeon.color
                            )
                        }
                        val speedBonusPct = ((profile.engineLevel - 1) * 6 + ((activeCar.speedMultiplier - 1f) * 100f).toInt())
                        val gripBonusPct = ((profile.handlingLevel - 1) * 10 + ((activeCar.steerSpeedMultiplier - 1f) * 100f).toInt())
                        val nitroSec = 2.6f * activeCar.nitroDurationMultiplier + (profile.nitroLevel - 1) * 0.5f
                        StatBarRow(strings.speedStat, (activeCar.baseSpeedRating + profile.engineLevel * 0.5f) / 12.5f, ElectricCyan)
                        StatBarRow(strings.handlingStat, (activeCar.handlingRating + profile.handlingLevel * 0.5f) / 12.5f, EmeraldShield)
                        StatBarRow(strings.nitroStat, (activeCar.nitroRating + profile.nitroLevel * 0.5f) / 12.5f, ChampionshipGold)
                        Text(
                            text = "+${speedBonusPct}% SPD • +${gripBonusPct}% GRIP • ${String.format(Locale.US, "%.1fs", nitroSec)} NITRO",
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelGray
                        )
                    }
                }
            }
        }

        // Sub-tab switcher: Vehicles | Tuning | Neon Glow
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GarageSubTab.entries.forEach { tab ->
                    val selected = tab == selectedSubTab
                    val label = when (tab) {
                        GarageSubTab.CARS -> strings.garageSubCars
                        GarageSubTab.TUNING -> strings.garageSubTuning
                        GarageSubTab.NEON -> strings.garageSubNeon
                    }
                    val icon = when (tab) {
                        GarageSubTab.CARS -> Icons.Rounded.DirectionsCar
                        GarageSubTab.TUNING -> Icons.Rounded.Tune
                        GarageSubTab.NEON -> Icons.Rounded.Flare
                    }
                    val tabAccent = when (tab) {
                        GarageSubTab.CARS -> ElectricCyan
                        GarageSubTab.TUNING -> ChampionshipGold
                        GarageSubTab.NEON -> activeNeon.color
                    }
                    Surface(
                        onClick = { selectedSubTab = tab },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("garage_sub_${tab.name.lowercase()}"),
                        shape = MaterialTheme.shapes.small,
                        color = if (selected) tabAccent.copy(alpha = 0.22f) else PitSlate,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) tabAccent else PitCardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) tabAccent else SteelGray,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) IceWhite else SteelGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        when (selectedSubTab) {
            GarageSubTab.CARS -> {
                items(CarCatalog.allCars, key = { it.id }) { car ->
                    val isUnlocked = profile.unlockedCarIds.contains(car.id)
                    val isEquipped = profile.selectedCarId == car.id
                    val canAfford = profile.coins >= car.price

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = MaterialTheme.shapes.large,
                        color = PitSlate,
                        border = BorderStroke(
                            width = if (isEquipped) 1.5.dp else 1.dp,
                            color = if (isEquipped) ElectricCyan else PitCardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 76.dp, height = 104.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(AsphaltDeep)
                                    .border(1.dp, car.accentGlow.copy(alpha = 0.35f), MaterialTheme.shapes.medium),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawPlayerSupercar(
                                        car = car,
                                        centerX = size.width * 0.5f,
                                        centerY = size.height * 0.56f,
                                        carWidth = 40f,
                                        carHeight = 78f,
                                        tiltDegrees = 0f,
                                        nitroActive = false,
                                        shieldActive = false,
                                        animTimeSec = 1f,
                                        neonColor = if (isEquipped) activeNeon.color else car.accentGlow,
                                        headlightIntensity = 0.65f,
                                        wetReflectionIntensity = 0.45f
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = car.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = IceWhite
                                )
                                Text(
                                    text = if (language == AppLanguage.TK) car.taglineTk else car.taglineEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SteelGray,
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                StatBarRow(strings.speedStat, car.baseSpeedRating / 10f, ElectricCyan)
                                Spacer(modifier = Modifier.height(4.dp))
                                StatBarRow(strings.handlingStat, car.handlingRating / 10f, EmeraldShield)
                                Spacer(modifier = Modifier.height(4.dp))
                                StatBarRow(strings.nitroStat, car.nitroRating / 10f, ChampionshipGold)
                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = { onCarAction(car) },
                                    enabled = isEquipped || isUnlocked || canAfford,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("car_action_${car.id}"),
                                    shape = MaterialTheme.shapes.small,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            isEquipped -> EmeraldShield.copy(alpha = 0.2f)
                                            isUnlocked -> ElectricCyan
                                            else -> ChampionshipGold
                                        },
                                        contentColor = if (isEquipped) EmeraldShield else CarbonMidnight,
                                        disabledContainerColor = AsphaltDeep,
                                        disabledContentColor = SteelGray
                                    )
                                ) {
                                    when {
                                        isEquipped -> {
                                            Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.equipped, style = MaterialTheme.typography.labelLarge)
                                        }
                                        isUnlocked -> {
                                            Text(strings.equip, style = MaterialTheme.typography.labelLarge)
                                        }
                                        else -> {
                                            Icon(
                                                imageVector = if (canAfford) Icons.Rounded.MonetizationOn else Icons.Rounded.Lock,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (canAfford) "${strings.unlock} (${car.price})" else "${car.price} • ${strings.notEnoughCoins}",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            GarageSubTab.TUNING -> {
                item {
                    Text(
                        text = strings.upgradesTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = IceWhite,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    UpgradeCard(
                        title = strings.engineUpgrade,
                        telemetry = "+${(profile.engineLevel - 1) * 6}% (+6% / LV)",
                        level = profile.engineLevel,
                        coins = profile.coins,
                        icon = Icons.Rounded.Speed,
                        accent = ElectricCyan,
                        strings = strings,
                        testTag = "upgrade_engine_button",
                        onUpgrade = { onUpgrade(UpgradeStat.ENGINE) }
                    )
                    UpgradeCard(
                        title = strings.nitroUpgrade,
                        telemetry = "+${String.format(Locale.US, "%.1f", (profile.nitroLevel - 1) * 0.5f)}s (+0.5s / LV)",
                        level = profile.nitroLevel,
                        coins = profile.coins,
                        icon = Icons.Rounded.Bolt,
                        accent = NitroCrimson,
                        strings = strings,
                        testTag = "upgrade_nitro_button",
                        onUpgrade = { onUpgrade(UpgradeStat.NITRO) }
                    )
                    UpgradeCard(
                        title = strings.handlingUpgrade,
                        telemetry = "+${(profile.handlingLevel - 1) * 10}% (+10% / LV)",
                        level = profile.handlingLevel,
                        coins = profile.coins,
                        icon = Icons.Rounded.Build,
                        accent = EmeraldShield,
                        strings = strings,
                        testTag = "upgrade_handling_button",
                        onUpgrade = { onUpgrade(UpgradeStat.HANDLING) }
                    )
                    UpgradeCard(
                        title = strings.magnetUpgrade,
                        telemetry = "+${(profile.magnetLevel - 1) * 28}% (+28% / LV)",
                        level = profile.magnetLevel,
                        coins = profile.coins,
                        icon = Icons.Rounded.WifiTethering,
                        accent = ChampionshipGold,
                        strings = strings,
                        testTag = "upgrade_magnet_button",
                        onUpgrade = { onUpgrade(UpgradeStat.MAGNET) }
                    )
                }
            }

            GarageSubTab.NEON -> {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Text(
                            text = strings.neonTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = IceWhite
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.neonSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelGray
                        )
                    }
                }
                items(NeonCatalog.allNeons, key = { it.id }) { neon ->
                    val isRareStreak = neon.streakRewardDay != null
                    val isUnlocked = profile.unlockedNeonIds.contains(neon.id) || (neon.price == 0L && !isRareStreak)
                    val isEquipped = profile.neonColorId == neon.id
                    val canAfford = !isRareStreak && profile.coins >= neon.price

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = PitSlate,
                        border = BorderStroke(
                            width = if (isEquipped) 1.5.dp else 1.dp,
                            color = if (isEquipped) neon.color else PitCardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(neon.color.copy(alpha = 0.18f))
                                    .border(2.dp, neon.color, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(neon.color)
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (language == AppLanguage.TK) neon.nameTk else neon.nameEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IceWhite,
                                        modifier = Modifier.weight(1f, fill = false),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isRareStreak) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = ChampionshipGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = when {
                                        isEquipped -> strings.equipped
                                        isUnlocked -> strings.equip
                                        isRareStreak -> "${strings.rareStreakTag} ${neon.streakRewardDay}"
                                        else -> "${neon.price} COINS"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isEquipped || isRareStreak) neon.color else SteelGray
                                )
                            }

                            Button(
                                onClick = { onNeonAction(neon) },
                                enabled = isEquipped || isUnlocked || canAfford,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("neon_${neon.id}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        isEquipped -> neon.color.copy(alpha = 0.22f)
                                        isUnlocked -> neon.color
                                        else -> ChampionshipGold
                                    },
                                    contentColor = if (isEquipped) neon.color else CarbonMidnight,
                                    disabledContainerColor = AsphaltDeep,
                                    disabledContentColor = SteelGray
                                )
                            ) {
                                when {
                                    isEquipped -> {
                                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.equipped, style = MaterialTheme.typography.labelLarge)
                                    }
                                    isUnlocked -> {
                                        Text(strings.equip, style = MaterialTheme.typography.labelLarge)
                                    }
                                    isRareStreak -> {
                                        Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${strings.dailyDayLabel} ${neon.streakRewardDay}", style = MaterialTheme.typography.labelLarge)
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = if (canAfford) Icons.Rounded.MonetizationOn else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("${neon.price}", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onWatchBonusAd,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(52.dp)
                    .testTag("garage_rewarded_ad_button"),
                border = BorderStroke(1.2.dp, ChampionshipGold)
            ) {
                Icon(Icons.Rounded.PlayCircle, null, tint = ChampionshipGold)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isRewardedReady) "${strings.dailyBonusAd} • ${strings.watchAdCoins}" else strings.adLoading,
                    color = ChampionshipGold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun StatBarRow(label: String, fraction: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SteelGray,
            modifier = Modifier.width(72.dp)
        )
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(CircleShape),
            color = color,
            trackColor = AsphaltDeep
        )
    }
}

@Composable
private fun UpgradeCard(
    title: String,
    telemetry: String,
    level: Long,
    coins: Long,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    strings: LocalizedStrings,
    testTag: String,
    onUpgrade: () -> Unit
) {
    val isMax = level >= 5L
    val cost = GameRepository.upgradeCostForLevel(level)
    val canAfford = !isMax && coins >= cost

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        shape = MaterialTheme.shapes.medium,
        color = PitSlate,
        border = BorderStroke(1.dp, PitCardBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = accent)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                Text("LV $level / 5 • $telemetry", style = MaterialTheme.typography.labelSmall, color = accent)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (seg in 1L..5L) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(if (seg <= level) accent else AsphaltDeep)
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onUpgrade,
                enabled = canAfford,
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = CarbonMidnight,
                    disabledContainerColor = AsphaltDeep,
                    disabledContentColor = SteelGray
                )
            ) {
                if (isMax) {
                    Text(strings.maxLevel, style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(Icons.Rounded.Upgrade, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("$cost", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun RanksTab(
    currentUserId: String,
    profile: PlayerProfile,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    recentRunsState: UiState<List<RaceRun>>,
    strings: LocalizedStrings,
    language: AppLanguage,
    onOpenSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonMidnight),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            TopProfileBar(profile = profile, language = language, onOpenSettings = onOpenSettings)
            Text(
                text = strings.leaderboardTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = IceWhite,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        when (leaderboardState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            }
            is UiState.Error -> item {
                Text(
                    text = leaderboardState.message,
                    color = NitroCrimson,
                    modifier = Modifier.padding(16.dp)
                )
            }
            is UiState.Success -> {
                val entries = leaderboardState.data
                if (entries.isEmpty()) {
                    item {
                        Text(
                            text = strings.noRunsYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelGray,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    itemsIndexed(entries, key = { _, e -> e.userId }) { idx, entry ->
                        val isMe = entry.userId == currentUserId
                        val rankColor = when (idx) {
                            0 -> ChampionshipGold
                            1 -> Color(0xFFE0E6F2)
                            2 -> Color(0xFFFF8A65)
                            else -> SteelGray
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = MaterialTheme.shapes.medium,
                            color = if (isMe) ElectricCyan.copy(alpha = 0.14f) else PitSlate,
                            border = BorderStroke(1.dp, if (isMe) ElectricCyan else PitCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = rankColor,
                                    modifier = Modifier.width(42.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.driverName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IceWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = CarCatalog.byId(entry.carId).name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SteelGray
                                    )
                                }
                                Text(
                                    text = "%,d".format(entry.bestScore),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ChampionshipGold
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = strings.recentRunsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = IceWhite,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        when (recentRunsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            }
            is UiState.Error -> item {
                Text(recentRunsState.message, color = NitroCrimson, modifier = Modifier.padding(16.dp))
            }
            is UiState.Success -> {
                if (recentRunsState.data.isEmpty()) {
                    item {
                        Text(
                            text = strings.noRunsYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelGray,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    items(recentRunsState.data, key = { it.id }) { run ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = MaterialTheme.shapes.medium,
                            color = AsphaltDeep,
                            border = BorderStroke(1.dp, PitCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "%,d pts".format(run.score),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IceWhite
                                    )
                                    Text(
                                        text = "${CarCatalog.byId(run.carId).name} • x${run.maxCombo} • ${run.nearMisses} near",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SteelGray
                                    )
                                }
                                Text(
                                    text = "+${run.coinsEarned}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChampionshipGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    profile: PlayerProfile,
    prefs: UserPreferences,
    strings: LocalizedStrings,
    onDismiss: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSelectTrack: (SynthTrack) -> Unit,
    onHudLayoutChange: (HudLayoutStyle) -> Unit,
    onToggleGhost: (Boolean) -> Unit,
    onSaveName: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var nameInput by remember(profile.driverName) { mutableStateOf(profile.driverName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PitSlate,
        titleContentColor = IceWhite,
        textContentColor = SteelGray,
        title = {
            Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 24) nameInput = it },
                    label = { Text(strings.driverCallsign) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_name_input")
                )

                Button(
                    onClick = { onSaveName(nameInput) },
                    enabled = nameInput.trim().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = CarbonMidnight)
                ) {
                    Text(strings.saveName, fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(color = PitCardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.soundEffects, color = IceWhite, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = prefs.soundEnabled, onCheckedChange = onToggleSound)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.musicLabel, color = IceWhite, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = prefs.musicEnabled, onCheckedChange = onToggleMusic)
                }

                Text(strings.musicTrackLabel, color = IceWhite, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SynthTrack.entries.forEach { track ->
                        val selected = track.index == prefs.synthTrackIndex
                        OutlinedButton(
                            onClick = { onSelectTrack(track) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            border = BorderStroke(1.dp, if (selected) ElectricCyan else PitCardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
                                contentColor = if (selected) ElectricCyan else SteelGray
                            )
                        ) {
                            Text(
                                text = track.title.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.haptics, color = IceWhite, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = prefs.hapticsEnabled, onCheckedChange = onToggleHaptics)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.ghostModeLabel, color = IceWhite, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = prefs.ghostEnabled, onCheckedChange = onToggleGhost)
                }

                Text(strings.hudLayoutLabel, color = IceWhite, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudLayoutStyle.entries.forEach { style ->
                        val selected = style == prefs.hudLayout
                        OutlinedButton(
                            onClick = { onHudLayoutChange(style) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hud_style_${style.id}"),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            border = BorderStroke(1.dp, if (selected) ChampionshipGold else PitCardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) ChampionshipGold.copy(alpha = 0.16f) else Color.Transparent,
                                contentColor = if (selected) ChampionshipGold else SteelGray
                            )
                        ) {
                            Text(
                                text = AppStrings.hudLayoutLabel(strings, style),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Text(strings.languageLabel, color = IceWhite, style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = lang == prefs.language
                        OutlinedButton(
                            onClick = { onLanguageChange(lang) },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, if (selected) ElectricCyan else PitCardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
                                contentColor = if (selected) ElectricCyan else SteelGray
                            )
                        ) {
                            Text(lang.label)
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = AsphaltDeep,
                    border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = strings.admobGuideTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = ChampionshipGold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.admobGuideBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelGray
                        )
                    }
                }

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button"),
                    border = BorderStroke(1.dp, NitroCrimson.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = NitroCrimson)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut, color = NitroCrimson)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK", color = ElectricCyan)
            }
        }
    )
}
