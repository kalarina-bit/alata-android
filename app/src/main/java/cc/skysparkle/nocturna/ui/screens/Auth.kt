package cc.skysparkle.nocturna.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import cc.skysparkle.nocturna.NocturnaApp
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.ApiException
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.openUrl
import cc.skysparkle.nocturna.ui.theme.Nx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

/**
 * Защита от ботов при регистрации: подобрать nonce, чтобы SHA-256("challenge:nonce")
 * начинался с [bits] нулевых бит. На телефоне это доли секунды, для массовой регистрации — дорого.
 */
suspend fun solveChallenge(challenge: String, bits: Int): Long = withContext(Dispatchers.Default) {
    val md = MessageDigest.getInstance("SHA-256")
    val prefix = "$challenge:".toByteArray()
    var n = 0L
    while (true) {
        if (n and 0xFFF == 0L) coroutineContext.ensureActive()
        md.reset(); md.update(prefix); val h = md.digest(n.toString().toByteArray())
        if (leadingZeroBits(h) >= bits) return@withContext n
        n++
    }
    @Suppress("UNREACHABLE_CODE") n
}

fun leadingZeroBits(h: ByteArray): Int {
    var z = 0
    for (b in h) {
        val v = b.toInt() and 0xFF
        if (v == 0) { z += 8; continue }
        return z + Integer.numberOfLeadingZeros(v) - 24
    }
    return z
}

private fun device() = listOf(Build.MANUFACTURER.replaceFirstChar { it.uppercase() }, Build.MODEL).distinct().joinToString(" ").take(40)

/**
 * Вход и регистрация прямо в приложении — обычные поля, без встроенного браузера.
 * Сервер в ответ выдаёт ключ приложения (оценки, лайки, комментарии, подписки);
 * пароль на телефоне не сохраняется.
 */
@Composable
fun AuthScreen(register: Boolean, done: () -> Unit) {
    val app = LocalApp.current // null только в снимках экрана
    var reg by rememberSaveable { mutableStateOf(register) }
    BackHandler(onBack = done)
    Column(Modifier.fillMaxSize().background(Nx.Bg).statusBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = done) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Icon(painterResource(R.drawable.ic_moon), null, tint = Nx.Rose2, modifier = Modifier.size(40.dp))
            AnimatedContent(reg, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "authTitle") { r ->
                Text(stringResource(if (r) R.string.auth_title_register else R.string.auth_title_login), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 18.dp))
            }
            Segmented(
                listOf(stringResource(R.string.sign_in), stringResource(R.string.create_account)), if (reg) 1 else 0,
                Modifier.padding(top = 22.dp),
            ) { reg = it == 1 }
            Spacer(Modifier.height(18.dp))
            if (reg) RegisterForm(app, done) else LoginForm(app, done)
        }
    }
}

@Composable
private fun LoginForm(app: NocturnaApp?, done: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var login by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val msg = errorText()
    fun submit() {
        if (busy || login.isBlank() || password.isEmpty() || app == null) return
        focus.clearFocus(); busy = true; error = null
        scope.launch {
            try {
                val r = app.api.login(login.trim(), password, device())
                app.settings.signIn(r.token, r.user)
                app.api.clearCache()
                done()
            } catch (e: Exception) {
                error = msg(e); busy = false
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Field(login, { login = it; error = null }, stringResource(R.string.login_or_email), keyboard = KeyboardType.Email, auto = "username")
        PasswordField(password, { password = it; error = null }, stringResource(R.string.password), done = ::submit)
        if (error != null) Text(error!!, color = Nx.Err, style = MaterialTheme.typography.bodySmall)
        SubmitButton(stringResource(R.string.sign_in), busy, enabled = login.isNotBlank() && password.isNotEmpty(), onClick = ::submit)
        Text(
            stringResource(R.string.forgot_password), style = MaterialTheme.typography.labelLarge, color = Nx.Muted,
            modifier = Modifier.clip(CircleShape).clickable { app?.let { ctx.openUrl(it.api.server + "/forgot") } }.padding(horizontal = 4.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun RegisterForm(app: NocturnaApp?, done: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var developer by rememberSaveable { mutableStateOf(false) }
    var terms by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf<Int?>(null) } // null — не занято, иначе подпись кнопки
    var error by remember { mutableStateOf<String?>(null) }
    var fieldError by remember { mutableStateOf<Pair<String, String>?>(null) }
    val msg = errorText()
    val userOk = Regex("^[a-zA-Z0-9_-]{3,24}$").matches(username)
    val emailOk = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$").matches(email.trim())
    val ready = userOk && emailOk && password.length >= 8 && terms
    fun submit() {
        if (busy != null || !ready || app == null) return
        focus.clearFocus(); error = null; fieldError = null
        scope.launch {
            try {
                busy = R.string.checking
                val ch = app.api.challenge()
                val nonce = solveChallenge(ch.challenge, ch.bits)
                busy = R.string.creating
                val r = app.api.register(username.trim(), email.trim(), password, developer, ch.challenge, nonce, device())
                app.settings.signIn(r.token, r.user)
                app.api.clearCache()
                done()
            } catch (e: Exception) {
                val f = (e as? ApiException)?.field
                if (f != null) fieldError = f to msg(e) else error = msg(e)
                busy = null
            }
        }
    }
    fun errFor(f: String) = fieldError?.takeIf { it.first == f }?.second
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Segmented(listOf(stringResource(R.string.role_player), stringResource(R.string.role_developer)), if (developer) 1 else 0) { developer = it == 1 }
        Field(username, { username = it.trim(); fieldError = null }, stringResource(R.string.username), auto = "username",
            support = errFor("username") ?: stringResource(R.string.username_hint), isError = errFor("username") != null || (username.isNotEmpty() && !userOk))
        Field(email, { email = it; fieldError = null }, stringResource(R.string.email), keyboard = KeyboardType.Email,
            support = errFor("email"), isError = errFor("email") != null)
        PasswordField(password, { password = it; fieldError = null }, stringResource(R.string.password),
            support = errFor("password") ?: stringResource(R.string.password_hint), isError = errFor("password") != null, done = ::submit)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { terms = !terms }.padding(end = 8.dp)) {
            Checkbox(terms, { terms = it }, colors = CheckboxDefaults.colors(checkedColor = Nx.Rose2, checkmarkColor = Nx.Bg, uncheckedColor = Nx.Muted))
            Column {
                Text(stringResource(R.string.accept_terms), style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(stringResource(R.string.terms), style = MaterialTheme.typography.labelMedium, color = Nx.Muted, modifier = Modifier.clickable { app?.let { ctx.openUrl(it.api.server + "/terms") } }.padding(vertical = 2.dp))
                    Text(stringResource(R.string.rules), style = MaterialTheme.typography.labelMedium, color = Nx.Muted, modifier = Modifier.clickable { app?.let { ctx.openUrl(it.api.server + "/rules") } }.padding(vertical = 2.dp))
                }
            }
        }
        if (errFor("accept_terms") != null) Text(errFor("accept_terms")!!, color = Nx.Err, style = MaterialTheme.typography.bodySmall)
        if (error != null) Text(error!!, color = Nx.Err, style = MaterialTheme.typography.bodySmall)
        SubmitButton(busy?.let { stringResource(it) } ?: stringResource(R.string.create_account), busy != null, enabled = ready, onClick = ::submit)
    }
}

/** Понятный текст ошибки по коду сервера */
@Composable
private fun errorText(): (Exception) -> String {
    val m = mapOf(
        "wrong_credentials" to stringResource(R.string.err_wrong_credentials),
        "too_many_attempts" to stringResource(R.string.err_too_many),
        "too_many_signups" to stringResource(R.string.err_too_many),
        "rate_limited" to stringResource(R.string.err_too_many),
        "username_taken" to stringResource(R.string.err_username_taken),
        "email_taken" to stringResource(R.string.err_email_taken),
        "bad_username" to stringResource(R.string.username_hint),
        "reserved" to stringResource(R.string.err_reserved),
        "bad_email" to stringResource(R.string.err_bad_email),
        "short_password" to stringResource(R.string.password_hint),
        "signup_closed" to stringResource(R.string.err_signup_closed),
        "banned" to stringResource(R.string.err_banned),
    )
    val generic = stringResource(R.string.sign_in_failed)
    val net = stringResource(R.string.err_network)
    return { e -> if (e is ApiException) m[e.code] ?: e.message ?: generic else if (e is java.io.IOException) net else generic }
}

@Composable
private fun Segmented(items: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    Row(modifier.fillMaxWidth().clip(CircleShape).background(Nx.Bg2).border(1.dp, Nx.Line, CircleShape).padding(4.dp)) {
        items.forEachIndexed { i, t ->
            val on = i == selected
            Box(
                Modifier.weight(1f).height(40.dp).clip(CircleShape).background(if (on) Nx.Rose else Nx.Bg2).clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(t, style = MaterialTheme.typography.labelLarge, color = if (on) Nx.Bg else Nx.Muted) }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = Nx.Bg2, focusedContainerColor = Nx.Bg2, unfocusedBorderColor = Nx.Line2, focusedBorderColor = Nx.Rose2,
    focusedLabelColor = Nx.Text, cursorColor = Nx.Rose2,
)

@Composable
private fun Field(
    value: String, onChange: (String) -> Unit, label: String, keyboard: KeyboardType = KeyboardType.Text,
    auto: String? = null, support: String? = null, isError: Boolean = false,
) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true, isError = isError,
        supportingText = support?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next, autoCorrectEnabled = false),
        shape = RoundedCornerShape(16.dp), colors = fieldColors(), modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, label: String, support: String? = null, isError: Boolean = false, done: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true, isError = isError,
        supportingText = support?.let { { Text(it) } },
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { show = !show }) {
                Icon(if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, stringResource(R.string.show_password), tint = Nx.Muted)
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onDone = { done() }),
        shape = RoundedCornerShape(16.dp), colors = fieldColors(), modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SubmitButton(text: String, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled && !busy, modifier = Modifier.fillMaxWidth().height(52.dp), shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg, disabledContainerColor = Nx.Bg3, disabledContentColor = Nx.Dim),
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Nx.Muted)
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = if (busy) 10.dp else 0.dp))
    }
}

/** Выход: ключ отзывается на сервере */
suspend fun signOut(app: NocturnaApp) {
    app.api.revoke()
    app.settings.signOut()
    app.api.clearCache()
}
