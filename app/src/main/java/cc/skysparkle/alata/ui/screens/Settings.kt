package cc.skysparkle.alata.ui.screens

import cc.skysparkle.alata.ui.theme.Ph

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.skysparkle.alata.BuildConfig
import cc.skysparkle.alata.R
import cc.skysparkle.alata.data.AppRelease
import cc.skysparkle.alata.data.SettingsRepo
import cc.skysparkle.alata.data.UserSettings
import cc.skysparkle.alata.ui.LocalApp
import cc.skysparkle.alata.ui.components.Avatar
import cc.skysparkle.alata.ui.openUrl
import cc.skysparkle.alata.ui.theme.Nx
import kotlinx.coroutines.launch

const val SOURCE_URL = "https://github.com/kalarina-bit/alata-android"

class SettingsActions(
    val back: () -> Unit, val setMature: (Boolean) -> Unit, val setServer: (String) -> Unit, val setKey: (String) -> Unit,
    val login: () -> Unit = {}, val register: () -> Unit = {}, val signOut: () -> Unit = {},
    val setPersonalized: (Boolean) -> Unit = {}, val clearHistory: () -> Unit = {},
    val setAutoUpdate: (String) -> Unit = {}, val setDownloadNetwork: (String) -> Unit = {}, val setUpdateNotify: (Boolean) -> Unit = {},
    val clearSearches: () -> Unit = {},
    val setAutoCleanup: (Boolean) -> Unit = {}, val setCheckHours: (Int) -> Unit = {},
    val cleanup: () -> Unit = {}, val cacheBytes: () -> Long = { 0L },
    val setInstallMode: (String) -> Unit = {}, val setCurrentUserOnly: (Boolean) -> Unit = {}, val trimCaches: () -> Unit = {},
)

/** Общие действия для меню аккаунта и настроек */
@Composable
private fun rememberSettingsActions(back: () -> Unit, login: () -> Unit, register: () -> Unit): SettingsActions {
    val app = LocalApp.current!!
    val scope = rememberCoroutineScope()
    return remember(back, login, register) {
        SettingsActions(
            back = back, login = login, register = register,
            signOut = { scope.launch { signOut(app) } },
            setMature = { v -> scope.launch { app.settings.setMature(v); app.api.clearCache() } },
            setServer = { v -> scope.launch { app.settings.setServer(v); app.api.clearCache() } },
            setKey = { v -> scope.launch { app.settings.setApiKey(v); app.api.clearCache() } },
            setPersonalized = { v -> scope.launch { enableRecs(app, v) } },
            setAutoUpdate = { v -> scope.launch { app.settings.setAutoUpdate(v) } },
            setDownloadNetwork = { v -> scope.launch { app.settings.setDownloadNetwork(v) } },
            setUpdateNotify = { v -> scope.launch { app.settings.setUpdateNotify(v) } },
            setAutoCleanup = { v -> scope.launch { app.settings.setAutoCleanup(v) } },
            setCheckHours = { v -> scope.launch { app.settings.setCheckHours(v); cc.skysparkle.alata.data.Updates.schedule(app, app.settings.state.value) } },
            cacheBytes = { app.library.cacheBytes() },
            setCurrentUserOnly = { v -> scope.launch { app.settings.setCurrentUserOnly(v) } },
            setInstallMode = { v ->
                scope.launch {
                    val toast = { id: Int -> android.widget.Toast.makeText(app, app.getString(id), android.widget.Toast.LENGTH_LONG).show() }
                    when (v) {
                        cc.skysparkle.alata.data.Privileged.MODE_SHIZUKU -> when {
                            !cc.skysparkle.alata.data.Privileged.shizukuRunning() -> toast(R.string.shizuku_not_running)
                            !cc.skysparkle.alata.data.Privileged.shizukuGranted() -> { cc.skysparkle.alata.data.Privileged.requestShizuku(); app.settings.setInstallMode(v) }
                            else -> app.settings.setInstallMode(v)
                        }
                        cc.skysparkle.alata.data.Privileged.MODE_ROOT ->
                            if (kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { cc.skysparkle.alata.data.Privileged.rootAvailable() }) app.settings.setInstallMode(v) else toast(R.string.root_missing)
                        else -> app.settings.setInstallMode(v)
                    }
                }
            },
            trimCaches = {
                scope.launch {
                    val ok = cc.skysparkle.alata.data.Privileged.trimAllCaches(app.settings.state.value.installMode)
                    val err = if (app.settings.state.value.installMode == "shizuku") R.string.shizuku_not_running else R.string.root_missing
                    android.widget.Toast.makeText(app, app.getString(if (ok) R.string.caches_trimmed else err), android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            cleanup = {
                scope.launch {
                    val freed = app.library.cleanup()
                    android.widget.Toast.makeText(app, app.getString(R.string.cleaned, android.text.format.Formatter.formatShortFileSize(app, freed)), android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            clearSearches = {
                scope.launch {
                    app.settings.clearSearches()
                    android.widget.Toast.makeText(app, app.getString(R.string.search_history_cleared), android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            clearHistory = {
                scope.launch {
                    if (app.settings.state.value.signedIn) runCatching { app.api.clearHistory() } else app.settings.ensureClientId(reset = true)
                    app.api.clearCache()
                    android.widget.Toast.makeText(app, app.getString(R.string.history_cleared), android.widget.Toast.LENGTH_SHORT).show()
                }
            },
        )
    }
}

/* ======================= Меню аккаунта (по нажатию на аватар) ======================= */

class AccountActions(
    val close: () -> Unit, val settings: () -> Unit, val library: () -> Unit,
    val login: () -> Unit, val register: () -> Unit, val signOut: () -> Unit, val setPersonalized: (Boolean) -> Unit,
    val notifications: () -> Unit = {}, val reviews: () -> Unit = {},
)

@Composable
fun AccountScreen(
    close: () -> Unit, openSettings: () -> Unit, openLibrary: () -> Unit, login: () -> Unit, register: () -> Unit,
    openNotifications: () -> Unit = {}, openReviews: () -> Unit = {},
) {
    val app = LocalApp.current!!
    val s by app.settings.state.collectAsState()
    val sa = rememberSettingsActions(close, login, register)
    AccountContent(s, AccountActions(close, openSettings, openLibrary, login, register, { sa.signOut(); close() }, sa.setPersonalized, openNotifications, openReviews))
}

@Composable
fun AccountContent(s: UserSettings, a: AccountActions) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().background(Nx.Bg3).verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 32.dp)) {
        // шапка: аккаунт по центру, крестик справа
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
            Row(Modifier.align(Alignment.Center).padding(horizontal = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                if (s.signedIn) Avatar(s.avatarUrl, s.displayName.ifBlank { s.username }, 30.dp)
                else Icon(Ph.AccountCircle, null, tint = Nx.Muted, modifier = Modifier.size(30.dp))
                Text(
                    if (s.signedIn) s.displayName.ifBlank { s.username } else stringResource(R.string.not_signed_in),
                    style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp),
                )
            }
            IconButton(onClick = a.close, modifier = Modifier.align(Alignment.CenterEnd)) { Icon(Ph.Close, stringResource(R.string.close)) }
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (s.signedIn) {
                Pill(Ph.AccountCircle, stringResource(R.string.my_profile), "@${s.username}") { ctx.openUrl("${s.server}/u/${s.username}") }
            } else {
                // кнопки во всю ширину: подписи не обрезаются
                Text(
                    stringResource(R.string.sign_in), style = MaterialTheme.typography.titleSmall, color = Nx.Bg, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clip(CircleShape).background(Nx.Rose).clickable(onClick = a.login).padding(vertical = 16.dp),
                )
                Text(
                    stringResource(R.string.create_account), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clip(CircleShape).border(1.dp, Nx.Line2, CircleShape).clickable(onClick = a.register).padding(vertical = 16.dp),
                )
            }
            Group {
                MenuRow(Ph.Notifications, stringResource(R.string.notifications_title), onClick = a.notifications)
                MenuRow(Ph.RateReview, stringResource(R.string.reviews), onClick = a.reviews)
            }
            Group {
            }
            Group {
                MenuRow(Ph.Settings, stringResource(R.string.settings), onClick = a.settings)
                MenuRow(Ph.HelpOutline, stringResource(R.string.help_feedback)) { ctx.openUrl("$SOURCE_URL/issues") }
                if (s.signedIn) MenuRow(Ph.Logout, stringResource(R.string.sign_out), onClick = a.signOut)
            }
        }
    }
}

@Composable
private fun Pill(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(Nx.Bg).clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Nx.Text, modifier = Modifier.size(24.dp))
        Column(Modifier.padding(start = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
        }
    }
}

/** Группа пунктов: скруглённая сверху и снизу, пункты разделены тонкой щелью — как в меню аккаунта Play */
@Composable
private fun Group(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, value: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Nx.Bg).clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Nx.Text, modifier = Modifier.size(24.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 18.dp).weight(1f))
        if (value != null) Text(value, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
    }
}

/* ======================= Настройки: раскрывающиеся разделы ======================= */

@Composable
fun SettingsScreen(back: () -> Unit, login: () -> Unit = {}, register: () -> Unit = {}) {
    val app = LocalApp.current!!
    val s by app.settings.state.collectAsState()
    var release by remember { mutableStateOf<AppRelease?>(null) }
    LaunchedEffect(s.server) { release = app.api.appRelease()?.takeIf { it.versionCode > BuildConfig.VERSION_CODE } }
    SettingsContent(s, rememberSettingsActions(back, login, register), release)
}

@Composable
fun SettingsContent(s: UserSettings, a: SettingsActions, release: AppRelease? = null, open: Set<String> = emptySet()) {
    val ctx = LocalContext.current
    var ask by remember { mutableStateOf(false) }
    var choose by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 32.dp)) {
        Row(Modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = a.back) { Icon(Ph.ArrowBack, stringResource(R.string.back)) }
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 6.dp))
        }
        if (release != null) Row(
            Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Nx.Bg2)
                .clickable { ctx.openUrl(release.url.let { u -> if (u.startsWith("/")) s.server + u else u }.ifBlank { s.server }) }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.app_update), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.app_update_text, release.version), style = MaterialTheme.typography.bodySmall)
            }
            Text(stringResource(R.string.download), style = MaterialTheme.typography.labelLarge, color = Nx.RoseSoft)
        }
        Section("general", stringResource(R.string.general), stringResource(R.string.general_sub), open) {
            if (s.signedIn) {
                Item(s.displayName.ifBlank { s.username }, "@${s.username}") { ctx.openUrl("${s.server}/u/${s.username}") }
                Item(stringResource(R.string.sign_out), "") { a.signOut() }
            } else {
                Item(stringResource(R.string.sign_in), "") { a.login() }
                Item(stringResource(R.string.create_account), "") { a.register() }
            }
            ToggleItem(stringResource(R.string.notifications), stringResource(R.string.notif_updates_desc), s.updateNotify) { a.setUpdateNotify(it) }
            ToggleItem(stringResource(R.string.interests), stringResource(R.string.recs_desc), s.personalized) { a.setPersonalized(it) }
            if (s.personalized) Item(stringResource(R.string.recs_clear), "") { a.clearHistory() }
            if (s.searches.isNotEmpty()) Item(stringResource(R.string.clear_search_history), "") { a.clearSearches() }
        }
        Section("network", stringResource(R.string.network_prefs), stringResource(R.string.network_sub), open) {
            ToggleItem(stringResource(R.string.wifi_only), stringResource(R.string.wifi_only_desc), s.downloadNetwork == "wifi") { a.setDownloadNetwork(if (it) "wifi" else "any") }
            ToggleItem(stringResource(R.string.auto_update_apps), stringResource(R.string.auto_update_desc), s.autoUpdate != "off") { a.setAutoUpdate(if (it) "wifi" else "off") }
            if (s.autoUpdate != "off") ToggleItem(stringResource(R.string.auto_wifi), stringResource(R.string.auto_wifi_desc), s.autoUpdate == "wifi") { a.setAutoUpdate(if (it) "wifi" else "any") }
            Item(stringResource(R.string.check_every), pluralStringResource(R.plurals.every_hours, s.checkHours, s.checkHours)) {
                val next = listOf(3, 6, 12, 24); a.setCheckHours(next[(next.indexOf(s.checkHours) + 1) % next.size])
            }
        }
        Section("storage", stringResource(R.string.storage), stringResource(R.string.storage_sub), open) {
            var bytes by remember { mutableStateOf(a.cacheBytes()) }
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Nx.Bg2).padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(android.text.format.Formatter.formatShortFileSize(ctx, bytes), style = MaterialTheme.typography.headlineMedium)
                    Text(stringResource(R.string.downloads_size), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
                }
                Text(
                    stringResource(R.string.clean_now), style = MaterialTheme.typography.labelLarge, color = Nx.Bg,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (bytes > 0) Nx.Rose2 else Nx.Line2).clickable(enabled = bytes > 0) { a.cleanup(); bytes = 0 }.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
            ToggleItem(stringResource(R.string.auto_cleanup), stringResource(R.string.auto_cleanup_desc), s.autoCleanup) { a.setAutoCleanup(it) }
            if (s.installMode != "system") {
                Item(stringResource(R.string.trim_caches), stringResource(R.string.trim_caches_desc)) { a.trimCaches() }
                JunkItems(s.installMode)
            }
        }
        Section("install", stringResource(R.string.install_section), stringResource(R.string.install_section_sub), open) {
            // чем ставить: системный установщик, Shizuku или root (как в Orion)
            listOf("system" to R.string.installer_system, "shizuku" to R.string.installer_shizuku, "root" to R.string.installer_root).forEach { (k, label) ->
                Row(Modifier.fillMaxWidth().clickable { a.setInstallMode(k) }.padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(s.installMode == k, { a.setInstallMode(k) }, colors = RadioButtonDefaults.colors(selectedColor = Nx.Rose2))
                    Column(Modifier.padding(start = 10.dp)) {
                        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(when (k) { "shizuku" -> R.string.installer_shizuku_desc; "root" -> R.string.installer_root_desc; else -> R.string.installer_system_desc }),
                            style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
                    }
                }
            }
            if (s.installMode != "system") ToggleItem(stringResource(R.string.current_user_only), stringResource(R.string.current_user_only_desc), s.currentUserOnly) { a.setCurrentUserOnly(it) }
        }
        Section("content", stringResource(R.string.age_content), stringResource(R.string.age_content_sub), open) {
            ToggleItem(stringResource(R.string.show_mature), stringResource(R.string.show_mature_desc), s.mature) { if (it) ask = true else a.setMature(false) }
        }
        Section("about", stringResource(R.string.about), stringResource(R.string.about_sub), open) {
            Item(stringResource(R.string.version), stringResource(R.string.app_name) + " ${BuildConfig.VERSION_NAME}") {}
            Item(stringResource(R.string.source_code), SOURCE_URL.removePrefix("https://")) { ctx.openUrl(SOURCE_URL) }
            Item(stringResource(R.string.license), "GPL-3.0-or-later") { ctx.openUrl("$SOURCE_URL/blob/main/LICENSE") }
            Item(s.server.removePrefix("https://"), stringResource(R.string.open_in_browser)) { ctx.openUrl(s.server) }
        }
    }
    // выбор варианта, как в настройках Play: список с переключателями
    choose?.let { which ->
        val opts = if (which == "auto") listOf("any" to R.string.net_any, "wifi" to R.string.net_wifi, "off" to R.string.auto_off)
        else listOf("any" to R.string.net_any, "wifi" to R.string.net_wifi)
        val cur = if (which == "auto") s.autoUpdate else s.downloadNetwork
        AlertDialog(
            onDismissRequest = { choose = null },
            title = { Text(stringResource(if (which == "auto") R.string.auto_update else R.string.download_pref)) },
            text = {
                Column {
                    opts.forEach { (v, label) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                if (which == "auto") a.setAutoUpdate(v) else a.setDownloadNetwork(v); choose = null
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(cur == v, null, colors = RadioButtonDefaults.colors(selectedColor = Nx.Rose2))
                            Text(stringResource(label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choose = null }) { Text(stringResource(R.string.cancel)) } },
            containerColor = Nx.Bg3,
        )
    }
    if (ask) AlertDialog(
        onDismissRequest = { ask = false },
        title = { Text(stringResource(R.string.age_title)) },
        text = { Text(stringResource(R.string.age_text)) },
        confirmButton = { TextButton(onClick = { ask = false; a.setMature(true) }) { Text(stringResource(R.string.age_yes), color = Nx.RoseSoft) } },
        dismissButton = { TextButton(onClick = { ask = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Nx.Line2, focusedBorderColor = Nx.Rose2, focusedLabelColor = Nx.Text, cursorColor = Nx.Rose2)

/** Раздел с подписью и стрелкой; нажатие раскрывает пункты */
@Composable
private fun Section(key: String, title: String, sub: String, open: Set<String>, content: @Composable () -> Unit) {
    var expanded by rememberSaveable(key) { mutableStateOf(key in open) }
    val rot by animateFloatAsState(if (expanded) 180f else 0f, label = "chev")
    Column {
        Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 24.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(sub, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(top = 2.dp))
            }
            Icon(Ph.ExpandMore, null, tint = Nx.Muted, modifier = Modifier.graphicsLayer { rotationZ = rot })
        }
        AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) { Column(Modifier.padding(bottom = 8.dp)) { content() } }
        Box(Modifier.padding(horizontal = 24.dp).fillMaxWidth().height(1.dp).background(Nx.Line))
    }
}

@Composable
private fun Item(title: String, sub: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
    }
}

@Composable
private fun ToggleItem(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
        }
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Nx.Rose2, checkedThumbColor = Nx.Bg, checkedBorderColor = Nx.Rose2))
    }
}



/** Мусор в общей памяти — виден только через Shizuku/root: старые установщики и миниатюры */
@Composable
private fun JunkItems(mode: String) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val kinds = cc.skysparkle.alata.data.Privileged.Junk.entries
    var sizes by remember(mode) { mutableStateOf<Map<cc.skysparkle.alata.data.Privileged.Junk, Pair<Int, Long>>>(emptyMap()) }
    var confirm by remember { mutableStateOf<cc.skysparkle.alata.data.Privileged.Junk?>(null) }
    LaunchedEffect(mode) { sizes = kinds.associateWith { cc.skysparkle.alata.data.Privileged.scan(mode, it) } }
    kinds.forEach { k ->
        val (n, b) = sizes[k] ?: (0 to 0L)
        val title = stringResource(if (k == cc.skysparkle.alata.data.Privileged.Junk.INSTALLERS) R.string.junk_installers else R.string.junk_thumbs)
        Item(title, if (sizes.isEmpty()) "…" else "${pluralStringResource(R.plurals.files_n, n, n)} · ${android.text.format.Formatter.formatShortFileSize(ctx, b)}") { if (n > 0) confirm = k }
    }
    confirm?.let { k ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(stringResource(R.string.junk_delete_title)) },
            text = { Text(stringResource(if (k == cc.skysparkle.alata.data.Privileged.Junk.INSTALLERS) R.string.junk_installers_desc else R.string.junk_thumbs_desc)) },
            confirmButton = { TextButton(onClick = {
                confirm = null
                scope.launch { cc.skysparkle.alata.data.Privileged.clean(mode, k); sizes = sizes + (k to cc.skysparkle.alata.data.Privileged.scan(mode, k)) }
            }) { Text(stringResource(R.string.delete), color = Nx.Rose2) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.cancel), color = Nx.Muted) } },
        )
    }
}
