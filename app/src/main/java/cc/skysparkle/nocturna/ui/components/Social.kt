package cc.skysparkle.nocturna.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.Comment
import cc.skysparkle.nocturna.ui.theme.Nx
import kotlinx.coroutines.launch

/** Состояние соцфункций игры; signedIn = false — вместо действий предлагаем войти */
data class SocialState(
    val signedIn: Boolean = false,
    val liked: Boolean = false,
    val likes: Int = 0,
    val myRating: Int = 0,
    /** текст моего отзыва */
    val myReview: String = "",
    val canRate: Boolean = true,
    val own: Boolean = false,
    val comments: List<Comment> = emptyList(),
    val commentsTotal: Int = 0,
    val commentsLoading: Boolean = false,
    val message: String? = null,
)

class SocialActions(
    val like: () -> Unit = {},
    val rate: (Int) -> Unit = {},
    val comment: (String, Int?) -> Unit = { _, _ -> },
    val delete: (Int) -> Unit = {},
    val moreComments: () -> Unit = {},
    val login: () -> Unit = {},
)

@Composable
fun Avatar(url: String?, name: String, size: Dp = 36.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Nx.Rose.copy(alpha = .25f)), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleSmall, color = Nx.RoseSoft)
        if (!url.isNullOrBlank()) Art(url, Modifier.size(size), RoundedCornerShape(50))
    }
}

/** Сердечко с «прыжком» при нажатии */
@Composable
fun LikeButton(liked: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(liked) { if (liked) { scale.snapTo(.7f); scale.animateTo(1f, spring(dampingRatio = .35f, stiffness = Spring.StiffnessMedium)) } }
    IconButton(onClick = { scope.launch { onClick() } }, modifier = modifier.clip(CircleShape).background(Color(0x99050505))) {
        Icon(
            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, stringResource(R.string.like),
            tint = if (liked) Nx.Rose2 else Nx.Text, modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
        )
    }
}

/** Оценка: пять звёзд, нажатие сразу отправляет */
@Composable
fun RateCard(s: SocialState, a: SocialActions, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Nx.Bg2).border(1.dp, Nx.Line, RoundedCornerShape(18.dp)).padding(16.dp),
    ) {
        Text(stringResource(if (s.myRating > 0) R.string.your_rating else R.string.rate_game), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 1..5) {
                val on = i <= s.myRating
                val k = remember { Animatable(1f) }
                LaunchedEffect(on) { if (on) { k.snapTo(.6f); k.animateTo(1f, spring(dampingRatio = .4f, stiffness = 500f)) } }
                Icon(
                    if (on) Icons.Rounded.Star else Icons.Rounded.StarOutline, "$i",
                    tint = if (on) Nx.Star else Nx.Dim,
                    modifier = Modifier.size(38.dp).graphicsLayer { scaleX = k.value; scaleY = k.value }.clip(CircleShape)
                        .clickable(enabled = !s.own) { if (!s.signedIn) a.login() else a.rate(if (s.myRating == i) 0 else i) }.padding(3.dp),
                )
            }
        }
        val hint = when {
            s.own -> stringResource(R.string.rate_own)
            !s.signedIn -> stringResource(R.string.rate_sign_in)
            !s.canRate -> stringResource(R.string.rate_too_new)
            else -> null
        }
        if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
        s.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Nx.Warn, modifier = Modifier.padding(top = 6.dp)) }
    }
}

/** Комментарии с ответами (один уровень, как на сайте) */
@Composable
fun CommentsSection(s: SocialState, a: SocialActions, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<Comment?>(null) }
    Column(modifier.fillMaxWidth().animateContentSize()) {
        Text(stringResource(R.string.comments) + if (s.commentsTotal > 0) "  ${s.commentsTotal}" else "", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp))
        if (s.signedIn) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                replyTo?.let { r ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.reply_to, r.user.displayName.ifBlank { r.user.username }), style = MaterialTheme.typography.bodySmall, color = Nx.RoseSoft, modifier = Modifier.weight(1f))
                        IconButton(onClick = { replyTo = null }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Close, stringResource(R.string.cancel), modifier = Modifier.size(16.dp)) }
                    }
                }
                OutlinedTextField(
                    value = text, onValueChange = { if (it.length <= 3000) text = it },
                    placeholder = { Text(stringResource(R.string.write_comment)) },
                    minLines = 1, maxLines = 6, shape = RoundedCornerShape(18.dp),
                    trailingIcon = {
                        IconButton(onClick = { a.comment(text.trim(), replyTo?.id); text = ""; replyTo = null }, enabled = text.trim().length >= 2) {
                            Icon(Icons.AutoMirrored.Rounded.Send, stringResource(R.string.send), tint = if (text.trim().length >= 2) Nx.Rose2 else Nx.Dim)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Nx.Bg2, focusedContainerColor = Nx.Bg2, unfocusedBorderColor = Nx.Line, focusedBorderColor = Nx.Rose2),
                    modifier = Modifier.fillMaxWidth(),
                )
                s.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Nx.Warn, modifier = Modifier.padding(top = 6.dp)) }
            }
        } else {
            OutlinedButton(onClick = a.login, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) { Text(stringResource(R.string.sign_in_to_comment), color = Nx.Text) }
        }
        if (s.comments.isEmpty() && !s.commentsLoading) Text(stringResource(R.string.no_comments), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        s.comments.forEach { c ->
            CommentItem(c, false, s.signedIn, onReply = { replyTo = c }, onDelete = { a.delete(c.id) })
            c.replies.forEach { r -> CommentItem(r, true, s.signedIn, onReply = { replyTo = c }, onDelete = { a.delete(r.id) }) }
        }
        if (s.commentsLoading) Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Nx.Rose2, strokeWidth = 2.dp, modifier = Modifier.size(22.dp)) }
        else if (s.comments.size < s.commentsTotal) Text(
            stringResource(R.string.show_more), style = MaterialTheme.typography.labelLarge, color = Nx.RoseSoft,
            modifier = Modifier.padding(horizontal = 12.dp).clip(CircleShape).clickable(onClick = a.moreComments).padding(8.dp),
        )
    }
}

@Composable
private fun CommentItem(c: Comment, reply: Boolean, signedIn: Boolean, onReply: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = if (reply) 64.dp else 20.dp, end = 20.dp, top = 10.dp, bottom = 4.dp)) {
        Avatar(c.user.avatarUrl, c.user.displayName.ifBlank { c.user.username }, if (reply) 28.dp else 36.dp)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.user.displayName.ifBlank { c.user.username }, style = MaterialTheme.typography.titleSmall)
                if (c.user.developer) Text(
                    stringResource(R.string.developer), style = MaterialTheme.typography.labelMedium, color = Nx.RoseSoft,
                    modifier = Modifier.padding(start = 6.dp).clip(CircleShape).background(Nx.Rose.copy(alpha = .15f)).padding(horizontal = 7.dp, vertical = 1.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(ago(c.createdAt), style = MaterialTheme.typography.bodySmall, color = Nx.Dim)
            }
            Text(c.body, style = MaterialTheme.typography.bodyMedium, color = Nx.Text.copy(alpha = .9f), modifier = Modifier.padding(top = 2.dp))
            Row(Modifier.padding(top = 2.dp)) {
                if (signedIn) Text(stringResource(R.string.reply), style = MaterialTheme.typography.labelMedium, color = Nx.Muted,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onReply).padding(horizontal = 4.dp, vertical = 6.dp))
                if (c.canDelete) Text(stringResource(R.string.remove), style = MaterialTheme.typography.labelMedium, color = Nx.Muted,
                    modifier = Modifier.padding(start = 8.dp).clip(CircleShape).clickable(onClick = onDelete).padding(horizontal = 4.dp, vertical = 6.dp))
            }
        }
    }
}

/** Приглашение войти: всплывает, когда гость пытается оценить, лайкнуть, написать или подписаться */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginSheet(onDismiss: () -> Unit, onLogin: () -> Unit, onRegister: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Nx.Bg2) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(R.drawable.ic_moon), null, tint = Nx.Rose2, modifier = Modifier.size(40.dp))
            Text(stringResource(R.string.login_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 14.dp))
            Text(stringResource(R.string.login_text), style = MaterialTheme.typography.bodyMedium, color = Nx.Muted, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(20.dp))
            Button(onClick = onLogin, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) {
                Text(stringResource(R.string.sign_in), fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onRegister, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(50.dp)) {
                Text(stringResource(R.string.create_account), color = Nx.Text)
            }
        }
    }
}
