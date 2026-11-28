package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ParaReaderScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.theme.NoorQuranTheme
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.ParaReaderViewModel
import com.example.ui.viewmodel.PrayerTimesViewModel
import com.example.ui.viewmodel.SearchViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.SurahReaderViewModel
import kotlinx.coroutines.launch

object AppRoutes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val PRAYER = "prayer"
    const val SETTINGS = "settings"
    const val SURAH_READER = "surah/{surahNumber}/{ayahNumber}"
    const val PARA_READER = "para/{paraNumber}"

    fun surahReader(surahNumber: Int, ayahNumber: Int = 1): String =
        "surah/$surahNumber/$ayahNumber"

    fun paraReader(paraNumber: Int): String =
        "para/$paraNumber"
}

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as NoorQuranApp).container

        setContent {
            val prefs by container.preferences.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = com.example.data.local.UserPreferences()
            )
            val isDark = when (prefs.themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }

            NoorQuranTheme(darkTheme = isDark) {
                NoorQuranRoot(container = container)
            }
        }
    }
}

@Composable
private fun NoorQuranRoot(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val audioState by container.audioPlayer.state.collectAsStateWithLifecycle()

    val destinations = remember {
        listOf(
            TopLevelDestination(
                route = AppRoutes.HOME,
                labelRes = R.string.nav_quran,
                selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
                unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
                testTag = "nav_quran"
            ),
            TopLevelDestination(
                route = AppRoutes.SEARCH,
                labelRes = R.string.nav_search,
                selectedIcon = Icons.Filled.Search,
                unselectedIcon = Icons.Outlined.Search,
                testTag = "nav_search"
            ),
            TopLevelDestination(
                route = AppRoutes.PRAYER,
                labelRes = R.string.nav_prayer,
                selectedIcon = Icons.Filled.AccessTimeFilled,
                unselectedIcon = Icons.Outlined.AccessTime,
                testTag = "nav_prayer"
            ),
            TopLevelDestination(
                route = AppRoutes.SETTINGS,
                labelRes = R.string.nav_settings,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_settings"
            )
        )
    }

    val isTopLevelRoute = destinations.any { it.route == currentRoute }

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(container.quranRepository, container.preferences)
    )
    val searchViewModel: SearchViewModel = viewModel(
        factory = SearchViewModel.Factory(
            container.quranRepository,
            container.preferences,
            container.audioPlayer
        )
    )
    val prayerViewModel: PrayerTimesViewModel = viewModel(
        factory = PrayerTimesViewModel.Factory(container.prayerRepository, container.preferences)
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(container.preferences, container.audioPlayer)
    )

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showSnackbar: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                Column {
                    MiniAudioPlayerBar(
                        audioState = audioState,
                        canSkipPrev = container.audioPlayer.canSkipPrevious(),
                        canSkipNext = container.audioPlayer.canSkipNext(),
                        onTogglePlayPause = { container.audioPlayer.togglePlayPause() },
                        onSkipPrev = { container.audioPlayer.playPrevious() },
                        onSkipNext = { container.audioPlayer.playNext() },
                        onStop = { container.audioPlayer.stop() },
                        modifier = if (!isTopLevelRoute || useNavigationRail) {
                            Modifier.navigationBarsPadding()
                        } else {
                            Modifier
                        }
                    )
                    if (isTopLevelRoute && !useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val label = stringResource(dest.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(dest.testTag)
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
                if (isTopLevelRoute && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.HOME
                    ) {
                        composable(AppRoutes.HOME) {
                            val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
                            HomeScreen(
                                uiState = homeState,
                                onSurahClick = { surah ->
                                    navController.navigate(AppRoutes.surahReader(surah.number, 1))
                                },
                                onParaClick = { para ->
                                    navController.navigate(AppRoutes.paraReader(para.number))
                                },
                                onBrowseModeChange = homeViewModel::setBrowseMode,
                                onContinueReadingClick = { surahNum, ayahNum ->
                                    navController.navigate(AppRoutes.surahReader(surahNum, ayahNum))
                                },
                                onOpenGlobalSearch = { navigateTopLevel(AppRoutes.SEARCH) },
                                onFilterQueryChange = homeViewModel::updateFilterQuery,
                                onRevelationFilterChange = homeViewModel::setRevelationFilter,
                                onShowSnackbar = showSnackbar,
                                onRetry = homeViewModel::refreshSurahs
                            )
                        }

                        composable(AppRoutes.SEARCH) {
                            val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()
                            SearchScreen(
                                uiState = searchState,
                                onQueryChange = searchViewModel::updateQuery,
                                onLanguageSelect = searchViewModel::selectLanguage,
                                onExecuteSearch = searchViewModel::executeSearch,
                                onSuggestionClick = searchViewModel::searchSuggestion,
                                onOpenSurah = { surahNum, ayahNum ->
                                    navController.navigate(AppRoutes.surahReader(surahNum, ayahNum))
                                },
                                onOpenPara = { paraNum ->
                                    navController.navigate(AppRoutes.paraReader(paraNum))
                                },
                                onPlayResult = searchViewModel::playSearchResult,
                                onShowSnackbar = showSnackbar
                            )
                        }

                        composable(AppRoutes.PRAYER) {
                            val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
                            PrayerTimesScreen(
                                uiState = prayerState,
                                onPermissionResult = prayerViewModel::onPermissionResult,
                                onRefreshLocation = prayerViewModel::refreshNow,
                                onCitySelected = prayerViewModel::loadCity,
                                onMethodSelected = prayerViewModel::setCalculationMethod,
                                onSchoolSelected = prayerViewModel::setJuristicSchool
                            )
                        }

                        composable(AppRoutes.SETTINGS) {
                            val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
                            SettingsScreen(
                                uiState = settingsState,
                                onReciterSelected = settingsViewModel::setReciter,
                                onPlaySample = settingsViewModel::playReciterSample,
                                onShowHindiChange = settingsViewModel::setShowHindi,
                                onShowEnglishChange = settingsViewModel::setShowEnglish,
                                onArabicFontSizeChange = settingsViewModel::setArabicFontSize,
                                onTranslationFontSizeChange = settingsViewModel::setTranslationFontSize,
                                onAutoPlayNextChange = settingsViewModel::setAutoPlayNext,
                                onPrayerMethodChange = settingsViewModel::setPrayerMethod,
                                onPrayerSchoolChange = settingsViewModel::setPrayerSchool,
                                onThemeModeChange = settingsViewModel::setThemeMode,
                                onShowSnackbar = showSnackbar
                            )
                        }

                        composable(
                            route = AppRoutes.SURAH_READER,
                            arguments = listOf(
                                navArgument("surahNumber") { type = NavType.IntType },
                                navArgument("ayahNumber") { type = NavType.IntType }
                            )
                        ) { entry ->
                            val surahNumber = entry.arguments?.getInt("surahNumber") ?: 1
                            val ayahNumber = entry.arguments?.getInt("ayahNumber") ?: 1
                            val readerViewModel: SurahReaderViewModel = viewModel(
                                key = "surah_reader_$surahNumber",
                                factory = SurahReaderViewModel.Factory(
                                    surahNumber = surahNumber,
                                    repository = container.quranRepository,
                                    preferencesDataStore = container.preferences,
                                    audioPlayer = container.audioPlayer
                                )
                            )
                            val readerState by readerViewModel.uiState.collectAsStateWithLifecycle()
                            SurahReaderScreen(
                                uiState = readerState,
                                initialAyahNumber = ayahNumber,
                                onBack = { navController.popBackStack() },
                                onPlayVerse = readerViewModel::playVerse,
                                onReciterChange = readerViewModel::setReciter,
                                onShowHindiChange = readerViewModel::setShowHindi,
                                onShowEnglishChange = readerViewModel::setShowEnglish,
                                onArabicFontSizeChange = readerViewModel::setArabicFontSize,
                                onTranslationFontSizeChange = readerViewModel::setTranslationFontSize,
                                onAutoPlayNextChange = readerViewModel::setAutoPlayNext,
                                onMarkLastRead = readerViewModel::markLastReadAyah,
                                onShowSnackbar = showSnackbar,
                                onRetry = readerViewModel::loadSurah
                            )
                        }

                        composable(
                            route = AppRoutes.PARA_READER,
                            arguments = listOf(
                                navArgument("paraNumber") { type = NavType.IntType }
                            )
                        ) { entry ->
                            val paraNumber = entry.arguments?.getInt("paraNumber") ?: 1
                            val paraViewModel: ParaReaderViewModel = viewModel(
                                key = "para_reader_$paraNumber",
                                factory = ParaReaderViewModel.Factory(
                                    paraNumber = paraNumber,
                                    repository = container.quranRepository,
                                    preferencesDataStore = container.preferences,
                                    audioPlayer = container.audioPlayer
                                )
                            )
                            val paraState by paraViewModel.uiState.collectAsStateWithLifecycle()
                            ParaReaderScreen(
                                uiState = paraState,
                                paraNumber = paraNumber,
                                onBack = { navController.popBackStack() },
                                onNavigatePara = { targetPara ->
                                    navController.navigate(AppRoutes.paraReader(targetPara)) {
                                        popUpTo(AppRoutes.PARA_READER) { inclusive = true }
                                    }
                                },
                                onPlayVerse = paraViewModel::playVerse,
                                onReciterChange = paraViewModel::setReciter,
                                onShowHindiChange = paraViewModel::setShowHindi,
                                onShowEnglishChange = paraViewModel::setShowEnglish,
                                onArabicFontSizeChange = paraViewModel::setArabicFontSize,
                                onTranslationFontSizeChange = paraViewModel::setTranslationFontSize,
                                onAutoPlayNextChange = paraViewModel::setAutoPlayNext,
                                onShowSnackbar = showSnackbar,
                                onRetry = paraViewModel::loadPara
                            )
                        }
                    }
                }
            }
        }
    }
}
