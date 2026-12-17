package cc.skysparkle.nocturna.ui

import cc.skysparkle.nocturna.ui.screens.AuthScreen
import cc.skysparkle.nocturna.ui.components.LoginSheet
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.animation.core.spring
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.AnimatedContentTransitionScope
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.ui.screens.BrowseInit
import cc.skysparkle.nocturna.ui.screens.BrowseScreen
import cc.skysparkle.nocturna.ui.screens.DeveloperScreen
import cc.skysparkle.nocturna.ui.screens.DevlogScreen
import cc.skysparkle.nocturna.ui.screens.DevlogsScreen
import cc.skysparkle.nocturna.ui.screens.DiscoverActions
import cc.skysparkle.nocturna.ui.screens.DiscoverScreen
import cc.skysparkle.nocturna.ui.screens.GameActions
import cc.skysparkle.nocturna.ui.screens.GameScreen
import cc.skysparkle.nocturna.ui.screens.LibraryScreen
import cc.skysparkle.nocturna.ui.screens.SettingsScreen
import cc.skysparkle.nocturna.ui.theme.Nx

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private val TABS = listOf(
    Tab("discover", R.string.nav_discover, Icons.Rounded.SportsEsports),
    Tab("browse", R.string.nav_browse, Icons.Rounded.Search),
    Tab("devlogs", R.string.nav_devlogs, Icons.AutoMirrored.Rounded.Article),
    Tab("library", R.string.nav_library, Icons.Rounded.Inventory2),
)

private fun enc(s: String) = Uri.encode(s)

@Composable
fun NocturnaRoot(deepLink: Uri?) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route.orEmpty()
    // вкладка текущего раздела; на внутренних экранах (игра, профиль, девлог, настройки) — та, откуда пришли
    // Подсвечиваем вкладку, которая лежит под текущим экраном в стеке навигации
    // (настройки, открытые с «Обзора», — это «Обзор»; игра из девлога — «Девлоги»)
    val stack by nav.currentBackStack.collectAsState()
    val tabRoute = stack.asReversed().firstNotNullOfOrNull { e -> TABS.firstOrNull { e.destination.route?.startsWith(it.route) == true }?.route } ?: "discover"
    // https://nocturna.skysparkle.cc/g/slug и /u/name открываются сразу на нужном экране
    LaunchedEffect(deepLink) {
        val seg = deepLink?.pathSegments.orEmpty()
        if (seg.size < 2) return@LaunchedEffect
        // ждём, пока NavHost построит граф, иначе navigate() падает
        nav.currentBackStackEntryFlow.first()
        if (seg.size >= 2 && seg[0] == "g") nav.navigate("game/${enc(seg[1])}")
        if (seg.size >= 2 && seg[0] == "u") nav.navigate("dev/${enc(seg[1])}")
    }
    var askLogin by remember { mutableStateOf(false) }
    val login: () -> Unit = { askLogin = true }
    if (askLogin) LoginSheet(
        onDismiss = { askLogin = false },
        onLogin = { askLogin = false; nav.navigate("auth?register=0") },
        onRegister = { askLogin = false; nav.navigate("auth?register=1") },
    )
    val game: (String) -> Unit = { nav.navigate("game/${enc(it)}") }
    val dev: (String) -> Unit = { nav.navigate("dev/${enc(it)}") }
    val devlog: (Int) -> Unit = { nav.navigate("devlog/$it") }

    Scaffold(
        containerColor = Nx.Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        // нажатие на подсвеченную вкладку (в т.ч. со страницы игры) возвращает к её началу
        bottomBar = { if (!route.startsWith("auth")) FloatingNav(tabRoute) { t -> if (tabRoute == t) nav.popToTabTop(t) else nav.switchTab(t) } },
    ) { pad ->
        // внутренние экраны выезжают справа; вкладки сменяются затуханием
        val inner = { r: String? -> r != null && (r.startsWith("game/") || r.startsWith("dev/") || r.startsWith("devlog/") || r == "settings" || r == "top" || r.startsWith("auth")) }
        NavHost(
            nav, startDestination = "discover", modifier = Modifier.fillMaxSize().padding(pad),
            enterTransition = {
                if (inner(targetState.destination.route)) slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(320, easing = FastOutSlowInEasing)) + fadeIn(tween(200))
                else fadeIn(tween(220)) + scaleIn(tween(260), initialScale = .985f)
            },
            exitTransition = {
                if (inner(targetState.destination.route)) slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(320, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(220))
                else fadeOut(tween(160))
            },
            popEnterTransition = {
                if (inner(initialState.destination.route)) slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(320, easing = FastOutSlowInEasing)) { it / 5 } + fadeIn(tween(220))
                else fadeIn(tween(220))
            },
            popExitTransition = {
                if (inner(initialState.destination.route)) slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(300, easing = FastOutSlowInEasing)) + fadeOut(tween(200))
                else fadeOut(tween(160))
            },
        ) {
            composable("discover") {
                Box(Modifier.statusBarsPadding()) {
                    DiscoverScreen(DiscoverActions(
                        openGame = game,
                        openGenre = { g -> nav.switchTab("browse?genre=${enc(g)}") },
                        openBrowse = { sort, platform -> nav.switchTab("browse?sort=$sort&platform=$platform") },
                        openDevlog = devlog,
                        openDevlogs = { nav.switchTab("devlogs") },
                        openSearch = { nav.switchTab("browse?focus=1") },
                        openSettings = { nav.navigate("settings") },
                        openTag = { t -> nav.switchTab("browse?tag=${enc(t)}") },
                        openTop = { nav.navigate("top") },
                    ))
                }
            }
            composable(
                "browse?q={q}&sort={sort}&genre={genre}&platform={platform}&focus={focus}&tag={tag}",
                arguments = listOf("q", "sort", "genre", "platform", "focus", "tag").map { n -> navArgument(n) { type = NavType.StringType; defaultValue = if (n == "sort") "updated" else "" } },
            ) { e ->
                val a = e.arguments
                Box(Modifier.statusBarsPadding()) {
                    BrowseScreen(BrowseInit(a?.getString("q").orEmpty(), a?.getString("sort") ?: "updated", a?.getString("genre").orEmpty(), a?.getString("platform").orEmpty(), a?.getString("focus") == "1", a?.getString("tag").orEmpty()), game)
                }
            }
            composable("top") { cc.skysparkle.nocturna.ui.screens.TopScreen(back = { nav.popBackStack() }, openGame = game) }
            composable("devlogs") { Box(Modifier.statusBarsPadding()) { DevlogsScreen(devlog) } }
            composable("library") { Box(Modifier.statusBarsPadding()) { LibraryScreen(game) } }
            composable("settings") {
                SettingsScreen(back = { nav.popBackStack() }, login = { nav.navigate("auth?register=0") }, register = { nav.navigate("auth?register=1") })
            }
            composable("auth?register={register}", arguments = listOf(navArgument("register") { type = NavType.StringType; defaultValue = "0" })) { e ->
                AuthScreen(register = e.arguments?.getString("register") == "1", done = { nav.popBackStack() })
            }
            composable("game/{slug}", arguments = listOf(navArgument("slug") { type = NavType.StringType })) { e ->
                GameScreen(e.arguments?.getString("slug").orEmpty(), GameActions(
                    back = { nav.popBackStack() }, openDeveloper = dev, openDevlog = devlog,
                    openTag = { t -> nav.switchTab("browse?tag=${enc(t)}") },
                    openSimilar = game,
                    login = login,
                ))
            }
            composable("dev/{name}", arguments = listOf(navArgument("name") { type = NavType.StringType })) { e ->
                DeveloperScreen(e.arguments?.getString("name").orEmpty(), back = { nav.popBackStack() }, openGame = game, login = login)
            }
            composable("devlog/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { e ->
                DevlogScreen(e.arguments?.getInt("id") ?: 0, back = { nav.popBackStack() }, openGame = game)
            }
        }
    }
}

/** Повторное нажатие на текущую вкладку: убрать внутренние экраны поверх неё */
private fun NavHostController.popToTabTop(route: String) {
    while (currentBackStackEntry?.destination?.route?.startsWith(route) == false && previousBackStackEntry != null) popBackStack()
    // вкладки в стеке не оказалось (например, открыли игру по ссылке) — просто переходим на неё
    if (currentBackStackEntry?.destination?.route?.startsWith(route) == false) switchTab(route)
}

/** Переход между вкладками: вкладка всегда открывается с начала, без старых страниц игр поверх */
private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id)
        launchSingleTop = true
    }
}

/** Плавающее меню: скруглённая панель, у активной вкладки — подсветка с подписью */
@Composable
private fun FloatingNav(selected: String, onSelect: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().background(Nx.Bg).navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 10.dp)) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).shadow(18.dp, RoundedCornerShape(26.dp), spotColor = Nx.Rose.copy(alpha = .4f))
                .clip(RoundedCornerShape(26.dp)).background(Nx.Bg3).border(1.dp, Nx.Line, RoundedCornerShape(26.dp)).padding(6.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            TABS.forEach { t ->
                val on = selected == t.route
                val bg by animateColorAsState(if (on) Nx.Rose.copy(alpha = .22f) else Color.Transparent, label = "navbg")
                val tint by animateColorAsState(if (on) Nx.Text else Nx.Muted, label = "navtint")
                Row(
                    Modifier.weight(if (on) 1.6f else 1f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(bg)
                        .clickable { onSelect(t.route) }.animateContentSize(spring(dampingRatio = .8f, stiffness = 600f)),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(t.icon, stringResource(t.label), tint = tint, modifier = Modifier.size(22.dp))
                    AnimatedVisibility(on, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
                        Text(stringResource(t.label), style = MaterialTheme.typography.labelLarge, color = tint, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }
}
