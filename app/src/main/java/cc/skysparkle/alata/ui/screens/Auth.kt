package cc.skysparkle.alata.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.IconButtonDefaults
import cc.skysparkle.alata.ui.theme.CoverShape
import cc.skysparkle.alata.ui.theme.IconShape
import cc.skysparkle.alata.ui.theme.CardShape
import cc.skysparkle.alata.ui.theme.Ph
import cc.skysparkle.alata.ui.theme.Pill

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.LaunchedEffect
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
import cc.skysparkle.alata.AlataApp
import cc.skysparkle.alata.R
import cc.skysparkle.alata.data.ApiException
import cc.skysparkle.alata.ui.LocalApp
import cc.skysparkle.alata.ui.openUrl
import cc.skysparkle.alata.ui.theme.Nx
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
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 32.dp)) {
            // богиня с венком — старый знак Alata, отчеканенный на золотой медали
            Box {
                Image(painterResource(R.drawable.statue), null, contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, -.6f), modifier = Modifier.fillMaxWidth().height(224.dp).clip(CardShape))
                IconButton(onClick = done, modifier = Modifier.padding(8.dp), colors = IconButtonDefaults.iconButtonColors(containerColor = Nx.Scrim, contentColor = Color.White)) { Icon(Ph.Close, stringResource(R.string.close)) }
            }
            Column(Modifier.padding(horizontal = 8.dp)) {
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
}

@Composable
private fun LoginForm(app: AlataApp?, done: () -> Unit) {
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
            modifier = Modifier.clip(Pill).clickable { app?.let { ctx.openUrl(it.api.server + "/forgot") } }.padding(horizontal = 4.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun RegisterForm(app: AlataApp?, done: () -> Unit) {
    // после отправки формы — экран кода из письма; аккаунт появится только после подтверждения
    var verifyEmail by rememberSaveable { mutableStateOf<String?>(null) }
    verifyEmail?.let { e -> VerifyForm(app, e, back = { verifyEmail = null }, done = done); return }
    RegisterFields(app, done) { verifyEmail = it }
}

/** Ввод 6-значного кода из письма */
@Composable
fun VerifyForm(app: AlataApp?, email: String, back: () -> Unit, done: () -> Unit) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var code by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var wait by remember { mutableStateOf(60) }
    LaunchedEffect(wait) { if (wait > 0) { kotlinx.coroutines.delay(1000); wait-- } }
    val msg = errorText()
    val sentAgain = stringResource(R.string.code_sent_again)
    fun submit() {
        if (busy || code.length != 6 || app == null) return
        focus.clearFocus(); busy = true; error = null
        scope.launch {
            try {
                val r = app.api.verify(email, code, device())
                app.settings.signIn(r.token, r.user)
                app.api.clearCache()
                done()
            } catch (e: Exception) { error = msg(e); busy = false }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.verify_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.verify_sent, email), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
        OutlinedTextField(
            code, { v -> code = v.filter { it.isDigit() }.take(6); error = null; if (code.length == 6) submit() },
            label = { Text(stringResource(R.string.verify_code)) }, singleLine = true,
            textStyle = MaterialTheme.typography.headlineMedium.copy(letterSpacing = androidx.compose.ui.unit.TextUnit(8f, androidx.compose.ui.unit.TextUnitType.Sp), textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            shape = Pill, colors = fieldColors(), modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) Text(error!!, color = Nx.Err, style = MaterialTheme.typography.bodySmall)
        if (info != null) Text(info!!, color = Nx.Muted, style = MaterialTheme.typography.bodySmall)
        SubmitButton(stringResource(R.string.verify_confirm), busy, enabled = code.length == 6, onClick = ::submit)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (wait > 0) stringResource(R.string.resend_in, wait) else stringResource(R.string.resend_code),
                style = MaterialTheme.typography.labelLarge, color = if (wait > 0) Nx.Dim else Nx.Text,
                modifier = Modifier.clip(CircleShape).clickable(enabled = wait == 0 && app != null) {
                    scope.launch {
                        try { app!!.api.resend(email); info = sentAgain; wait = 60 } catch (e: Exception) { error = msg(e) }
                    }
                }.padding(horizontal = 4.dp, vertical = 8.dp),
            )
            Text(stringResource(R.string.change_email), style = MaterialTheme.typography.labelLarge, color = Nx.Muted,
                modifier = Modifier.clip(Pill).clickable(onClick = back).padding(horizontal = 4.dp, vertical = 8.dp))
        }
        Text(stringResource(R.string.verify_spam), style = MaterialTheme.typography.bodySmall, color = Nx.Muted)
    }
}

@Composable
private fun RegisterFields(app: AlataApp?, done: () -> Unit, verify: (String) -> Unit) {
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
                if (r.token != null && r.user != null) {
                    app.settings.signIn(r.token, r.user)
                    app.api.clearCache()
                    done()
                } else { busy = null; verify(r.email ?: email.trim()) }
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
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(CardShape).clickable { terms = !terms }.padding(end = 8.dp)) {
            Checkbox(terms, { terms = it }, colors = CheckboxDefaults.colors(checkedColor = Nx.Accent, checkmarkColor = Nx.OnAccent, uncheckedColor = Nx.Muted))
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
        "bad_code" to stringResource(R.string.err_bad_code),
        "not_found" to stringResource(R.string.err_code_expired),
        "taken" to stringResource(R.string.err_code_expired),
        "mail_failed" to stringResource(R.string.err_mail_failed),
        "wait" to stringResource(R.string.err_too_many),
    )
    val generic = stringResource(R.string.sign_in_failed)
    val net = stringResource(R.string.err_network)
    return { e -> if (e is ApiException) m[e.code] ?: e.message ?: generic else if (e is java.io.IOException) net else generic }
}

@Composable
private fun Segmented(items: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    Row(modifier.fillMaxWidth().clip(CoverShape).background(Nx.Soft).padding(4.dp)) {
        items.forEachIndexed { i, t ->
            val on = i == selected
            Box(
                Modifier.weight(1f).height(40.dp).clip(IconShape).background(if (on) Nx.Panel else Color.Transparent).clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(t, style = MaterialTheme.typography.labelLarge, color = if (on) Nx.Text else Nx.Muted) }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = Nx.Panel, focusedContainerColor = Nx.Panel, unfocusedBorderColor = Nx.Line2, focusedBorderColor = Nx.Accent,
    focusedLabelColor = Nx.Text, cursorColor = Nx.Accent,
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
        shape = Pill, colors = fieldColors(), modifier = Modifier.fillMaxWidth(),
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
                Icon(if (show) Ph.VisibilityOff else Ph.Visibility, stringResource(R.string.show_password), tint = Nx.Muted)
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onDone = { done() }),
        shape = Pill, colors = fieldColors(), modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SubmitButton(text: String, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled && !busy, modifier = Modifier.fillMaxWidth().height(52.dp), shape = Pill,
        colors = ButtonDefaults.buttonColors(containerColor = Nx.Accent, contentColor = Nx.OnAccent, disabledContainerColor = Nx.Soft, disabledContentColor = Nx.Muted),
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Nx.Muted)
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = if (busy) 10.dp else 0.dp))
    }
}

/** Выход: ключ отзывается на сервере */
suspend fun signOut(app: AlataApp) {
    app.api.revoke()
    app.settings.signOut()
    app.api.clearCache()
}
