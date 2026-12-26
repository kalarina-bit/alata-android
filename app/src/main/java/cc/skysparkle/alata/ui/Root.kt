package cc.skysparkle.alata.ui

import cc.skysparkle.alata.ui.theme.CardShape
import cc.skysparkle.alata.ui.theme.Pill
import cc.skysparkle.alata.ui.theme.Ph

import cc.skysparkle.alata.ui.screens.AuthScreen
import cc.skysparkle.alata.ui.components.LoginSheet
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import cc.skysparkle.alata.R
import cc.skysparkle.alata.ui.screens.BrowseInit
import cc.skysparkle.alata.ui.screens.BrowseScreen
import cc.skysparkle.alata.ui.screens.DeveloperScreen
import cc.skysparkle.alata.ui.screens.DevlogScreen
import cc.skysparkle.alata.ui.screens.DevlogsScreen
import cc.skysparkle.alata.ui.screens.DiscoverActions
import cc.skysparkle.alata.ui.screens.DiscoverScreen
import cc.skysparkle.alata.ui.screens.GameActions
import cc.skysparkle.alata.ui.screens.GameScreen
import cc.skysparkle.alata.ui.screens.LibraryScreen
import cc.skysparkle.alata.ui.screens.SettingsScreen
import cc.skysparkle.alata.ui.theme.Nx

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private val TABS = listOf(
    Tab("discover", R.string.nav_discover, Ph.SportsEsports),
    Tab("apps", R.string.nav_apps, Ph.Apps),
    Tab("browse", R.string.nav_browse, Ph.Search),
    Tab("library", R.string.nav_library, Ph.Inventory2),
)

private fun enc(s: String) = Uri.encode(s)

@Composable
fun AlataRoot(deepLink: Uri?, startTab: String? = null) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route.orEmpty()
    // вкладка текущего раздела; на внутренних экранах (игра, профиль, девлог, настройки) — та, откуда пришли
    // Подсвечиваем вкладку, которая лежит под текущим экраном в стеке навигации
    // (настройки, открытые с «Обзора», — это «Обзор»; игра из девлога — «Девлоги»)
    // (без закрытого API навигации: запоминаем последнюю открытую вкладку)
    var lastTab by rememberSaveable { mutableStateOf("discover") }
    val current = TABS.firstOrNull { route.startsWith(it.route) }?.route
    val tabRoute = current ?: lastTab
    androidx.compose.runtime.SideEffect { if (current != null && current != lastTab) lastTab = current }
    // https://alata.skysparkle.cc/g/slug и /u/name открываются сразу на нужном экране
    LaunchedEffect(deepLink) {
        val seg = deepLink?.pathSegments.orEmpty()
        if (seg.size < 2) return@LaunchedEffect
        // ждём, пока NavHost построит граф, иначе navigate() падает
        nav.currentBackStackEntryFlow.first()
        if (seg.size >= 2 && seg[0] == "g") nav.navigate("game/${enc(seg[1])}")
        if (seg.size >= 2 && seg[0] == "u") nav.navigate("dev/${enc(seg[1])}")
        if (seg.size >= 2 && seg[0] == "review") seg[1].toIntOrNull()?.let { nav.navigate("review/$it") }
    }
    // из уведомления об обновлениях — сразу в библиотеку
    LaunchedEffect(startTab) {
        if (startTab == null) return@LaunchedEffect
        nav.currentBackStackEntryFlow.first()
        nav.switchTab(startTab)
    }
    var askLogin by remember { mutableStateOf(false) }
    val login: () -> Unit = { askLogin = true }
    if (askLogin) LoginSheet(
        onDismiss = { askLogin = false },
        onLogin = { askLogin = false; nav.navigate("auth?register=0") },
        onRegister = { askLogin = false; nav.navigate("auth?register=1") },
    )
    val game: (String) -> Unit = { s -> if (!s.startsWith("repo:")) nav.navigate("game/${enc(s)}") }
    val dev: (String) -> Unit = { nav.navigate("dev/${enc(it)}") }
    val devlog: (Int) -> Unit = { nav.navigate("devlog/$it") }

    val wideNav = LocalConfiguration.current.screenWidthDp >= 600
    val showNav = !route.startsWith("auth") && route != "account"
    val onTab: (String) -> Unit = { t -> if (tabRoute == t) nav.popToTabTop(t) else nav.switchTab(t) }
    Scaffold(
        containerColor = Nx.Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        // нажатие на подсвеченную вкладку (в т.ч. со страницы игры) возвращает к её началу
        bottomBar = { if (showNav && !wideNav) FloatingNav(tabRoute, onTab) },
    ) { pad ->
      Row(Modifier.fillMaxSize().padding(pad)) {
        // планшет: вкладки слева, как в Google Play
        if (showNav && wideNav) SideNav(tabRoute, onTab)
        // без нижней панели содержимое не должно уходить под системные кнопки
        Box(Modifier.weight(1f).fillMaxHeight().then(if (wideNav || !showNav) Modifier.navigationBarsPadding() else Modifier)) {
        // внутренние экраны выезжают справа; вкладки сменяются затуханием
        val inner = { r: String? -> r != null && (r.startsWith("game/") || r.startsWith("filter") || r.startsWith("dev/") || r.startsWith("devlog/") || r == "settings" || r.startsWith("top") || r == "account" || r == "notifications" || r == "reviews" || r.startsWith("review") || r.startsWith("auth")) }
        NavHost(
            nav, startDestination = "discover", modifier = Modifier.fillMaxSize(),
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
                        openAccount = { nav.navigate("account") },
                        openTag = { t -> nav.switchTab("browse?tag=${enc(t)}") },
                        openTop = { nav.navigate("top") },
                        openReview = { nav.navigate("review") },
                    ))
                }
            }
            composable("apps") {
                Box(Modifier.statusBarsPadding()) {
                    DiscoverScreen(DiscoverActions(
                        openGame = game,
                        openGenre = { g -> nav.switchTab("browse?genre=${enc(g)}&kind=app") },
                        openBrowse = { sort, platform -> nav.switchTab("browse?sort=$sort&platform=$platform&kind=app") },
                        openDevlog = devlog,
                        openDevlogs = { nav.switchTab("devlogs") },
                        openSearch = { nav.switchTab("browse?focus=1") },
                        openSettings = { nav.navigate("settings") },
                        openAccount = { nav.navigate("account") },
                        openTag = { t -> nav.switchTab("browse?tag=${enc(t)}") },
                        openTop = { nav.navigate("top?kind=app") },
                        openReview = { nav.navigate("review") },
                    ), kind = "app")
                }
            }
            composable(
                "browse?q={q}&sort={sort}&genre={genre}&platform={platform}&focus={focus}&tag={tag}&kind={kind}&label={label}&adult={adult}",
                arguments = listOf("q", "sort", "genre", "platform", "focus", "tag", "kind", "label", "adult").map { n -> navArgument(n) { type = NavType.StringType; defaultValue = if (n == "sort") "updated" else "" } },
            ) { e ->
                val a = e.arguments
                Box(Modifier.statusBarsPadding()) {
                    BrowseScreen(BrowseInit(a?.getString("q").orEmpty(), a?.getString("sort") ?: "updated", a?.getString("genre").orEmpty(), a?.getString("platform").orEmpty(), a?.getString("focus") == "1", a?.getString("tag").orEmpty(), a?.getString("kind").orEmpty(), a?.getString("label").orEmpty(), a?.getString("adult") == "1"), game)
                }
            }
            // те же результаты поверх страницы игры: стрелка и «Назад» возвращают к игре
            composable(
                "filter?q={q}&sort={sort}&genre={genre}&platform={platform}&focus={focus}&tag={tag}&kind={kind}&label={label}&adult={adult}",
                arguments = listOf("q", "sort", "genre", "platform", "focus", "tag", "kind", "label", "adult").map { n -> navArgument(n) { type = NavType.StringType; defaultValue = if (n == "sort") "updated" else "" } },
            ) { e ->
                val a = e.arguments
                Box(Modifier.statusBarsPadding()) {
                    BrowseScreen(BrowseInit(a?.getString("q").orEmpty(), a?.getString("sort") ?: "updated", a?.getString("genre").orEmpty(), a?.getString("platform").orEmpty(), a?.getString("focus") == "1", a?.getString("tag").orEmpty(), a?.getString("kind").orEmpty(), a?.getString("label").orEmpty(), a?.getString("adult") == "1"), game, back = { nav.popBackStack() })
                }
            }
            composable("account") {
                Readable {
                cc.skysparkle.alata.ui.screens.AccountScreen(
                    close = { nav.popBackStack() },
                    openSettings = { nav.navigate("settings") },
                    openLibrary = { nav.switchTab("library") },
                    login = { nav.navigate("auth?register=0") },
                    register = { nav.navigate("auth?register=1") },
                    openNotifications = { nav.navigate("notifications") },
                    openReviews = { nav.navigate("reviews") },
                )
                }
            }
            composable("notifications") {
                Readable {
                cc.skysparkle.alata.ui.screens.NotificationsScreen(back = { nav.popBackStack() }, openGame = game, openDevlog = devlog, openLibrary = { nav.switchTab("library") })
                }
            }
            composable("reviews") {
                Readable {
                cc.skysparkle.alata.ui.screens.ReviewsScreen(back = { nav.popBackStack() }, openGame = game, login = { nav.navigate("auth?register=0") })
                }
            }
            composable("top?kind={kind}", arguments = listOf(navArgument("kind") { type = NavType.StringType; defaultValue = "game" })) { e ->
                Readable {
                cc.skysparkle.alata.ui.screens.TopScreen(back = { nav.popBackStack() }, openGame = game, kind = e.arguments?.getString("kind") ?: "game")
                }
            }
            composable("review") {
                Readable {
                cc.skysparkle.alata.ui.screens.SubmissionsScreen(back = { nav.popBackStack() }, open = { nav.navigate("review/$it") })
                }
            }
            composable("review/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { e ->
                Readable {
                cc.skysparkle.alata.ui.screens.SubmissionScreen(e.arguments?.getInt("id") ?: 0, back = { nav.popBackStack() }, login = { nav.navigate("auth?register=0") })
                }
            }
            composable("devlogs") { Readable { Box(Modifier.statusBarsPadding()) { DevlogsScreen(devlog) } } }
            composable("library") { Readable(900) { Box(Modifier.statusBarsPadding()) { LibraryScreen(game) } } }
            composable("settings") {
                Readable {
                SettingsScreen(back = { nav.popBackStack() }, login = { nav.navigate("auth?register=0") }, register = { nav.navigate("auth?register=1") })
                }
            }
            composable("auth?register={register}", arguments = listOf(navArgument("register") { type = NavType.StringType; defaultValue = "0" })) { e ->
                Readable {
                AuthScreen(register = e.arguments?.getString("register") == "1", done = { nav.popBackStack() })
                }
            }
            composable("game/{slug}", arguments = listOf(navArgument("slug") { type = NavType.StringType })) { e ->
                GameScreen(e.arguments?.getString("slug").orEmpty(), GameActions(
                    back = { nav.popBackStack() }, openDeveloper = dev, openDevlog = devlog,
                    openTag = { t -> nav.navigate("filter?tag=${enc(t)}") },
                    openGenre = { g, kind -> nav.navigate("filter?genre=${enc(g)}" + if (kind == "app") "&kind=app" else "") },
                    openLabel = { l -> nav.navigate("filter?label=${enc(l)}") },
                    openAdult = { nav.navigate("filter?adult=1") },
                    openSimilar = game,
                    login = login,
                ))
            }
            composable("dev/{name}", arguments = listOf(navArgument("name") { type = NavType.StringType })) { e ->
                DeveloperScreen(e.arguments?.getString("name").orEmpty(), back = { nav.popBackStack() }, openGame = game, login = login)
            }
            composable("devlog/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { e ->
                Readable {
                DevlogScreen(e.arguments?.getInt("id") ?: 0, back = { nav.popBackStack() }, openGame = game, openDevlog = devlog)
                }
            }
        }
        // подложка под строкой состояния: прокрученный текст не налезает на часы и значки
        if (!route.startsWith("game/") && !route.startsWith("dev/"))
            Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Nx.Bg))
        }
      }
    }
}

/** На широком экране — содержимое колонкой по центру, чтобы строки не растягивались на весь планшет */
@Composable
private fun Readable(max: Int = 760, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Nx.Bg), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = max.dp).fillMaxSize()) { content() }
    }
}

/** Боковая панель вкладок для планшетов */
@Composable
private fun SideNav(selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxHeight()) {
        Column(
            Modifier.fillMaxHeight().width(96.dp).background(Nx.Panel).statusBarsPadding().navigationBarsPadding().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Spacer(Modifier.height(48.dp))
            TABS.forEach { t ->
                val on = selected == t.route
                val bg by animateColorAsState(if (on) Nx.AccentSoft else Color.Transparent, label = "railbg")
                val tint by animateColorAsState(if (on) Nx.AccentText else Nx.Muted, label = "railtint")
                Column(
                    Modifier.width(80.dp).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onSelect(t.route) }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(width = 56.dp, height = 32.dp).clip(Pill).background(bg), contentAlignment = Alignment.Center) {
                        Icon(t.icon, stringResource(t.label), tint = tint, modifier = Modifier.size(22.dp))
                    }
                    Text(stringResource(t.label), style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        Box(Modifier.fillMaxHeight().width(1.dp).background(Nx.Line))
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

/** Нижняя панель: у выбранной вкладки — подложка и подпись, у остальных только значок (подписи — для TalkBack) */
@Composable
internal fun FloatingNav(selected: String, onSelect: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Nx.Bg))).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).clip(CardShape).background(Nx.Panel).border(1.dp, Nx.Line, CardShape).padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TABS.forEach { t ->
                val on = selected == t.route
                val bg by animateColorAsState(if (on) Nx.AccentSoft else Color.Transparent, label = "navbg")
                val tint by animateColorAsState(if (on) Nx.AccentText else Nx.Muted, label = "navtint")
                val label = stringResource(t.label)
                Row(
                    (if (on) Modifier.weight(1f, fill = false) else Modifier.width(46.dp)).height(48.dp).clip(Pill).background(bg)
                        .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onSelect(t.route) }
                        .semantics { contentDescription = label; this.selected = on }.padding(horizontal = if (on) 11.dp else 0.dp).animateContentSize(spring(stiffness = 500f)),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(t.icon, null, tint = tint, modifier = Modifier.size(25.dp))
                    // размер подписи не растёт вместе со шрифтом системы, чтобы влезали все четыре вкладки
                    if (on) Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = with(LocalDensity.current) { 13.5.dp.toSp() }), color = tint, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 7.dp))
                }
            }
        }
    }
}
