package com.nerdius.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.nerdius.game.audio.LocalSound
import com.nerdius.game.audio.Music
import com.nerdius.game.audio.Sfx
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nerdius.game.data.model.GameData
import com.nerdius.game.data.model.ItemCatalog
import com.nerdius.game.data.model.ItemSlot
import com.nerdius.game.data.model.PlaceholderQuestions
import com.nerdius.game.data.model.UserSettings
import com.nerdius.game.ui.components.*
import com.nerdius.game.ui.screens.*
import com.nerdius.game.ui.theme.DarkBackground
import com.nerdius.game.ui.theme.NerdiusTheme
import com.nerdius.game.ui.viewmodel.ForgeUiState
import com.nerdius.game.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            NerdiusTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DarkBackground
                ) {
                    CompositionLocalProvider(LocalSound provides viewModel.sound) {
                        NerdiusApp(viewModel = viewModel)
                    }
                }
            }
        }
    }

    // Music pauses while the app is in the background.
    override fun onStart() {
        super.onStart()
        viewModel.sound.setForeground(true)
    }

    override fun onStop() {
        viewModel.sound.setForeground(false)
        super.onStop()
    }
}

private object Routes {
    const val AUTH = "auth"
    const val HOME = "home"
    const val EXPEDITIONS = "expeditions"
    const val MAP = "map/{expeditionId}"
    const val BATTLE = "battle/{expeditionId}/{chapter}"
    const val BAZAAR = "bazaar"
    const val INVENTORY = "inventory"
    const val SETTINGS = "settings"

    fun map(expeditionId: String) = "map/$expeditionId"
    fun battle(expeditionId: String, chapter: Int) = "battle/$expeditionId/$chapter"
}

@Composable
fun NerdiusApp(viewModel: GameViewModel) {
    val navController = rememberNavController()
    val gameData by viewModel.gameData.collectAsState()
    val userSettings by viewModel.userSettings.collectAsState()
    val forgeState by viewModel.forgeState.collectAsState()
    val summonRewards by viewModel.summonRewards.collectAsState()
    val signedIn by viewModel.signedIn.collectAsState()

    var showForgeDialog by remember { mutableStateOf(false) }
    val sound = viewModel.sound
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(userSettings) {
        sound.applySettings(userSettings.sfxVolume, userSettings.sfxMuted, userSettings.musicVolume, userSettings.musicMuted)
    }

    // Background music follows the current screen: battle music in battle (boss track on an
    // expedition's last island), the menu theme everywhere else.
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val battleExpedition = backStackEntry?.arguments?.getString("expeditionId")
    val battleChapter = backStackEntry?.arguments?.getInt("chapter")
    LaunchedEffect(route, battleExpedition, battleChapter) {
        if (route == null) return@LaunchedEffect
        val music = if (route == Routes.BATTLE) {
            val last = gameData.expeditions.firstOrNull { it.id == battleExpedition }?.regions?.maxOfOrNull { it.chapter }
            if (last != null && last > 1 && battleChapter == last) Music.Boss else Music.Battle
        } else {
            Music.Menu
        }
        sound.setMusic(music)
    }

    // Door transition into battle: shut the doors, load the battle art behind them, then open.
    WarmUpBattleDoors()
    val doors = remember { Animatable(0f) }
    var doorsActive by remember { mutableStateOf(false) }
    fun enterBattle(expeditionId: String, chapter: Int) {
        val target = Routes.battle(expeditionId, chapter)
        if (doorsActive) return
        if (userSettings.reduceMotion) {
            navController.navigate(target)
            return
        }
        doorsActive = true
        scope.launch {
            try {
                sound.play(Sfx.Whoosh)
                doors.animateTo(1f, tween(520, easing = FastOutLinearInEasing))
                sound.play(Sfx.Thud)
                val started = System.currentTimeMillis()
                preloadBattleArt(context)
                delay((1100 - (System.currentTimeMillis() - started)).coerceAtLeast(0))
                navController.navigate(target)
                delay(250) // let the battle draw its first frame behind the doors
                sound.play(Sfx.Flip)
                doors.animateTo(0f, tween(600, easing = FastOutSlowInEasing))
            } finally {
                doors.snapTo(0f)
                doorsActive = false
            }
        }
    }

    // Leave the game for the sign-in screen whenever the player signs out.
    val startDestination = remember { if (signedIn) Routes.HOME else Routes.AUTH }
    LaunchedEffect(signedIn) {
        val onAuth = navController.currentDestination?.route == Routes.AUTH
        if (signedIn && onAuth) {
            navController.navigate(Routes.HOME) { popUpTo(Routes.AUTH) { inclusive = true } }
        } else if (!signedIn && !onAuth && navController.currentDestination != null) {
            navController.navigate(Routes.AUTH) { popUpTo(navController.graph.id) { inclusive = true } }
        }
    }

    fun selectTab(tab: NavTab) {
        val route = when (tab) {
            NavTab.Hub -> Routes.HOME
            NavTab.Expedition -> Routes.EXPEDITIONS
            NavTab.Bazaar -> Routes.BAZAAR
            NavTab.Bag -> Routes.INVENTORY
        }
        navController.navigate(route) {
            popUpTo(Routes.HOME) { inclusive = tab == NavTab.Hub }
            launchSingleTop = true
        }
    }

    @Composable
    fun Shell(
        tab: NavTab,
        backdrop: (@Composable () -> Unit)? = null,
        overlayHeader: Boolean = false,
        content: @Composable () -> Unit,
    ) = GameShell(
        tab = tab,
        gameData = gameData,
        settings = userSettings,
        backdrop = backdrop,
        overlayHeader = overlayHeader,
        onSelectTab = ::selectTab,
        onOpenProfile = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
        content = content,
    )

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.AUTH) {
            AuthScreen(
                onSignIn = viewModel::signIn,
                onSignUp = viewModel::signUp,
                onGuest = viewModel::continueAsGuest,
            )
        }

        composable(Routes.HOME) {
            Shell(NavTab.Hub, backdrop = { TavernBackdrop() }) {
                HomeScreen(
                    gameData = gameData,
                    forgeState = forgeState,
                    onOpenForgeDialog = { showForgeDialog = true },
                    onContinue = { expedition, region -> enterBattle(expedition.id, region.chapter) },
                    onSelectExpedition = { navController.navigate(Routes.map(it.id)) },
                    onViewAll = { selectTab(NavTab.Expedition) },
                )
            }
        }

        composable(Routes.EXPEDITIONS) {
            Shell(NavTab.Expedition, backdrop = { TavernBackdrop() }) {
                ExpeditionsScreen(
                    gameData = gameData,
                    onBack = { navController.backOrHome() },
                    onSelectExpedition = { navController.navigate(Routes.map(it.id)) },
                )
            }
        }

        composable(
            Routes.MAP,
            arguments = listOf(navArgument("expeditionId") { type = NavType.StringType }),
        ) { entry ->
            val id = entry.arguments?.getString("expeditionId")
            val expedition = gameData.expeditions.firstOrNull { it.id == id } ?: gameData.expeditions.firstOrNull()
            Shell(NavTab.Expedition, overlayHeader = true) {
                if (expedition != null) {
                    ExpeditionMapScreen(
                        expedition = expedition,
                        bestScores = gameData.bestScores,
                        onBack = { navController.backOrHome() },
                        onSelectRegion = { exp, region -> enterBattle(exp.id, region.chapter) },
                    )
                }
            }
        }

        composable(
            Routes.BATTLE,
            arguments = listOf(
                navArgument("expeditionId") { type = NavType.StringType },
                navArgument("chapter") { type = NavType.IntType },
            ),
        ) { entry ->
            val expeditionId = entry.arguments?.getString("expeditionId") ?: "tutorial"
            val chapter = entry.arguments?.getInt("chapter") ?: 1
            val expedition = gameData.expeditions.firstOrNull { it.id == expeditionId }
            val region = expedition?.regions?.firstOrNull { it.chapter == chapter }
            // Questions are fixed for the life of this screen so saving rewards doesn't reshuffle them.
            val questions = remember(expeditionId, chapter) {
                region?.questionBank?.takeIf { it.isNotEmpty() } ?: PlaceholderQuestions.forChapter(expeditionId, chapter)
            }
            LaunchedEffect(expeditionId, chapter) { viewModel.markAdventureStarted(expeditionId, chapter) }
            val potion = gameData.equipped[ItemSlot.Potion.name]
                ?.takeIf { it in gameData.inventory }
                ?.let(ItemCatalog::find)

            BattleScreen(
                questions = questions,
                sourceLabel = listOfNotNull(expedition?.displayTitle(), region?.let { "Chapter ${it.chapter}: ${it.title}" })
                    .joinToString(" · "),
                potion = potion,
                onUsePotion = viewModel::consumeEquippedPotion,
                onFinished = { correct, total, passed ->
                    viewModel.recordBattle(expeditionId, chapter, correct, total, passed)
                },
                onExit = { navController.backOrHome() },
            )
        }

        composable(Routes.BAZAAR) {
            Shell(NavTab.Bazaar, backdrop = { BazaarBackdrop() }) {
                BazaarScreen(gems = gameData.gems, onPerformSummon = viewModel::performSummon)
            }
        }

        composable(Routes.INVENTORY) {
            Shell(NavTab.Bag, backdrop = { MeadowBackdrop() }, overlayHeader = true) {
                InventoryScreen(gameData = gameData, onToggleEquip = viewModel::toggleEquip)
            }
        }

        composable(Routes.SETTINGS) {
            val accountEmail = remember { viewModel.accountEmail() }
            Box(Modifier.fillMaxSize()) {
                TavernBackdrop()
                SettingsScreen(
                    settings = userSettings,
                    accountEmail = accountEmail,
                    onUpdate = viewModel::updateSettings,
                    onSignOut = viewModel::signOut,
                    onBack = { navController.backOrHome() },
                )
            }
        }
    }

    if (summonRewards.isNotEmpty()) {
        SummonRevealOverlay(
            rewards = summonRewards,
            reduceMotion = userSettings.reduceMotion,
            onDone = viewModel::clearSummonRewards,
        )
    }

    if (showForgeDialog) {
        fun close() {
            showForgeDialog = false
            if (forgeState !is ForgeUiState.Forging) viewModel.resetForgeState()
        }
        ForgeDialog(
            forgeState = forgeState,
            needsApiKey = !viewModel.hasBuiltInApiKey,
            onUploadPdf = viewModel::uploadPdfForge,
            onOpenNewExpedition = {
                gameData.expeditions.lastOrNull()?.let { navController.navigate(Routes.map(it.id)) }
                close()
            },
            onDismiss = ::close,
        )
    }

    if (doorsActive) {
        BattleDoorTransition(progress = { doors.value })
    }
}

private fun NavHostController.backOrHome() {
    if (!popBackStack()) navigate(Routes.HOME)
}

/**
 * The shell shared by the tab pages (web: .app with backdrop, PlayerHeader and .navbar).
 * The navbar floats over the page; with [overlayHeader] the header floats over the content too.
 */
@Composable
private fun GameShell(
    tab: NavTab,
    gameData: GameData,
    settings: UserSettings,
    backdrop: (@Composable () -> Unit)?,
    overlayHeader: Boolean,
    onSelectTab: (NavTab) -> Unit,
    onOpenProfile: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        backdrop?.invoke()
        val header = @Composable {
            PlayerHeader(
                name = settings.playerName,
                xp = gameData.xp,
                gold = gameData.gold,
                gems = gameData.gems,
                modifier = Modifier.statusBarsPadding(),
                onPressProfile = onOpenProfile,
            )
        }
        if (overlayHeader) {
            Box(Modifier.fillMaxSize()) { content() }
            header()
        } else {
            Column(Modifier.fillMaxSize()) {
                header()
                Box(Modifier.weight(1f)) { content() }
            }
        }
        GameNavBar(
            selected = tab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
            onSelect = onSelectTab,
        )
    }
}
