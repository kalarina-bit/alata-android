package cc.skysparkle.nocturna.ui.screens

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.runtime.LaunchedEffect
import cc.skysparkle.nocturna.ui.components.Avatar
import cc.skysparkle.nocturna.data.AppRelease
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cc.skysparkle.nocturna.BuildConfig
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.SettingsRepo
import cc.skysparkle.nocturna.data.UserSettings
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.openUrl
import cc.skysparkle.nocturna.ui.theme.Nx
import kotlinx.coroutines.launch

const val SOURCE_URL = "https://github.com/kalarina-bit/nocturna-android"

class SettingsActions(
    val back: () -> Unit, val setMature: (Boolean) -> Unit, val setServer: (String) -> Unit, val setKey: (String) -> Unit,
    val login: () -> Unit = {}, val register: () -> Unit = {}, val signOut: () -> Unit = {},
    val setPersonalized: (Boolean) -> Unit = {}, val clearHistory: () -> Unit = {},
)

@Composable
fun SettingsScreen(back: () -> Unit, login: () -> Unit = {}, register: () -> Unit = {}) {
    val app = LocalApp.current!!
    val scope = rememberCoroutineScope()
    val s by app.settings.state.collectAsState()
    var release by remember { mutableStateOf<AppRelease?>(null) }
    LaunchedEffect(s.server) { release = app.api.appRelease()?.takeIf { it.versionCode > BuildConfig.VERSION_CODE } }
    SettingsContent(s, SettingsActions(
        back = back, login = login, register = register,
        signOut = { scope.launch { signOut(app) } },
        setMature = { v -> scope.launch { app.settings.setMature(v); app.api.clearCache() } },
        setServer = { v -> scope.launch { app.settings.setServer(v); app.api.clearCache() } },
        setKey = { v -> scope.launch { app.settings.setApiKey(v); app.api.clearCache() } },
        setPersonalized = { v ->
            scope.launch {
                // гостю — новый id установки, старая история на сервере больше ни с чем не связана; аккаунту — выключаем на сервере
                enableRecs(app, v)
            }
        },
        clearHistory = {
            scope.launch {
                if (app.settings.state.value.signedIn) runCatching { app.api.clearHistory() } else app.settings.ensureClientId(reset = true)
                app.api.clearCache()
                android.widget.Toast.makeText(app, app.getString(R.string.history_cleared), android.widget.Toast.LENGTH_SHORT).show()
            }
        },
    ), release)
}

@Composable
fun SettingsContent(s: UserSettings, a: SettingsActions, release: AppRelease? = null) {
    val ctx = LocalContext.current
    var ask by remember { mutableStateOf(false) }
    var server by remember(s.server) { mutableStateOf(s.server) }
    var key by remember(s.apiKey) { mutableStateOf(s.apiKey) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 32.dp)) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = a.back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge)
        }
        release?.let { r ->
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(Nx.Rose.copy(alpha = .14f)).clickable { ctx.openUrl(r.url.let { u -> if (u.startsWith("/")) s.server + u else u }.ifBlank { s.server }) }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.app_update), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.app_update_text, r.version), style = MaterialTheme.typography.bodySmall)
                }
                Text(stringResource(R.string.download), style = MaterialTheme.typography.labelLarge, color = Nx.RoseSoft)
            }
        }
        Group(stringResource(R.string.account)) {
            if (s.signedIn) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s.avatarUrl, s.displayName.ifBlank { s.username }, 48.dp)
                    Column(Modifier.padding(start = 14.dp).weight(1f)) {
                        Text(s.displayName.ifBlank { s.username }, style = MaterialTheme.typography.titleMedium)
                        Text("@${s.username}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Item(stringResource(R.string.open_profile), s.server.removePrefix("https://") + "/u/" + s.username) { ctx.openUrl("${s.server}/u/${s.username}") }
                Item(stringResource(R.string.sign_out), "") { a.signOut() }
            } else {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.login_text), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
                    Row(Modifier.padding(top = 12.dp)) {
                        Button(onClick = a.login, colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg), modifier = Modifier.weight(1f)) { Text(stringResource(R.string.sign_in)) }
                        Spacer(Modifier.width(10.dp))
                        OutlinedButton(onClick = a.register, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.create_account), color = Nx.Text, maxLines = 1) }
                    }
                }
            }
        }
        Group(stringResource(R.string.content)) {
            Row(Modifier.fillMaxWidth().clickable { if (s.mature) a.setMature(false) else ask = true }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(stringResource(R.string.show_mature), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.show_mature_desc), style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = s.mature, onCheckedChange = { if (it) ask = true else a.setMature(false) },
                    colors = SwitchDefaults.colors(checkedTrackColor = Nx.Rose2, checkedThumbColor = Nx.Bg, checkedBorderColor = Nx.Rose2),
                )
            }
        }
        Group(stringResource(R.string.recommendations)) {
            Row(Modifier.fillMaxWidth().clickable { a.setPersonalized(!s.personalized) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(stringResource(R.string.recommended_for_you), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.recs_desc), style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = s.personalized, onCheckedChange = { a.setPersonalized(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = Nx.Rose2, checkedThumbColor = Nx.Bg, checkedBorderColor = Nx.Rose2),
                )
            }
            if (s.personalized) Item(stringResource(R.string.recs_clear), "") { a.clearHistory() }
        }
        Group(stringResource(R.string.server)) {
            Column(Modifier.padding(16.dp)) {
                OutlinedTextField(server, { server = it }, label = { Text(stringResource(R.string.server_desc)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(key, { key = it }, label = { Text(stringResource(R.string.api_key)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                Text(stringResource(R.string.api_key_desc), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                val dirty = SettingsRepo.normalizeServer(server) != s.server || key.trim() != s.apiKey
                TextButton(onClick = { a.setServer(server); a.setKey(key) }, enabled = dirty, modifier = Modifier.padding(top = 4.dp)) { Text(stringResource(R.string.save)) }
            }
        }
        Group(stringResource(R.string.about)) {
            Item("Nocturna ${BuildConfig.VERSION_NAME}", "GPL-3.0-or-later") {}
            Item(stringResource(R.string.source_code), SOURCE_URL.removePrefix("https://")) { ctx.openUrl(SOURCE_URL) }
            Item(s.server.removePrefix("https://"), stringResource(R.string.open_in_browser)) { ctx.openUrl(s.server) }
        }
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
private fun Group(title: String, content: @Composable () -> Unit) {
    Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = Nx.Muted, modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 8.dp))
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Nx.Bg2)) { content() }
}

@Composable
private fun Item(title: String, sub: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall)
    }
}
