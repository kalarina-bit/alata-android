package cc.skysparkle.nocturna.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.GameDetail
import cc.skysparkle.nocturna.data.GameEvent
import cc.skysparkle.nocturna.data.Promoted
import cc.skysparkle.nocturna.data.Review
import cc.skysparkle.nocturna.ui.components.Art
import cc.skysparkle.nocturna.ui.components.Avatar
import cc.skysparkle.nocturna.ui.components.bytes
import cc.skysparkle.nocturna.ui.components.compact
import cc.skysparkle.nocturna.ui.components.parseIso
import cc.skysparkle.nocturna.ui.theme.Nx
import java.text.DateFormat
import java.util.Date

/** Дата коротко: «18 дек. 2026 г.» */
fun shortDate(iso: String?): String = parseIso(iso)?.let { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it)) }
    ?: iso?.take(10).orEmpty()

private fun parseColor(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.White)

/** «Закончится через 3 дня» / «Начнётся через 5 ч» */
@Composable
fun eventTimeLeft(e: GameEvent): String {
    val now = System.currentTimeMillis()
    val start = parseIso(e.startsAt) ?: now
    val end = parseIso(e.endsAt) ?: now
    val upcoming = start > now
    val ms = if (upcoming) start - now else end - now
    val h = (ms / 3_600_000).toInt().coerceAtLeast(1)
    val span = if (h < 24) pluralStringResource(R.plurals.hours, h, h) else (h / 24).let { pluralStringResource(R.plurals.days, it, it) }
    return stringResource(if (upcoming) R.string.event_starts_in else R.string.event_ends_in, span)
}

@Composable
fun eventKind(k: String): String = stringResource(
    when (k) {
        "update" -> R.string.event_update; "launch" -> R.string.event_launch; "sale" -> R.string.event_sale
        "tournament" -> R.string.event_tournament; "collab" -> R.string.event_collab; else -> R.string.event_live
    },
)

/** Подсветка карточки события: мягкое свечение, пульс или бегущая рамка («сияние») */
@Composable
fun Modifier.glow(kind: String, color: Color, radius: Dp = 22.dp): Modifier {
    if (kind == "none") return this.border(1.dp, Nx.Line, RoundedCornerShape(radius))
    val t = rememberInfiniteTransition(label = "glow")
    val pulse by t.animateFloat(.35f, .9f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "pulse")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "angle")
    return this.drawBehind {
        val r = CornerRadius(radius.toPx())
        val a = when (kind) { "pulse" -> pulse; "soft" -> .55f; else -> .5f }
        // мягкое свечение вокруг
        for (i in 1..4) drawRoundRect(color.copy(alpha = a * .12f / i), topLeft = androidx.compose.ui.geometry.Offset(-i * 3f, -i * 3f),
            size = androidx.compose.ui.geometry.Size(size.width + i * 6f, size.height + i * 6f), cornerRadius = CornerRadius(r.x + i * 3f))
        // «сияние»: яркий блик бегает по рамке
        val rad = Math.toRadians(angle.toDouble())
        val cx = size.width / 2; val cy = size.height / 2
        val dx = (kotlin.math.cos(rad) * size.width / 2).toFloat(); val dy = (kotlin.math.sin(rad) * size.height / 2).toFloat()
        val brush = if (kind == "aurora") Brush.linearGradient(listOf(color.copy(alpha = .15f), color, color.copy(alpha = .15f)),
            start = androidx.compose.ui.geometry.Offset(cx - dx, cy - dy), end = androidx.compose.ui.geometry.Offset(cx + dx, cy + dy))
        else Brush.linearGradient(listOf(color.copy(alpha = a), color.copy(alpha = a * .6f)))
        drawRoundRect(brush, cornerRadius = r, style = Stroke(width = 1.6.dp.toPx()))
    }
}

/** Карточка события как в Google Play: постер, «Закончится через…», строка игры с кнопкой */
@Composable
fun EventCard(e: GameEvent, width: Dp = 300.dp, onClick: () -> Unit) {
    val glowColor = remember(e.glowColor) { parseColor(e.glowColor) }
    Column(
        Modifier.width(width).glow(e.glow, glowColor).clip(RoundedCornerShape(22.dp)).background(Nx.Bg2).clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f).clip(RoundedCornerShape(22.dp))) {
            Art(e.posterUrl ?: e.game.coverUrl, Modifier.fillMaxSize(), RoundedCornerShape(22.dp))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, .45f to Color.Transparent, 1f to Color(0xD9000000))))
            Row(
                Modifier.padding(10.dp).clip(CircleShape).background(Color(0xA6000000)).padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (e.live) Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White))
                Text(eventTimeLeft(e), style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(start = if (e.live) 6.dp else 0.dp))
            }
            Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                Text(eventKind(e.kind), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = .8f))
                Text(e.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(e.game.iconUrl ?: e.game.coverUrl, Modifier.size(44.dp), RoundedCornerShape(12.dp))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(e.game.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                e.game.rating?.let { Text(String.format(java.util.Locale.ROOT, "%.1f ★", it), style = MaterialTheme.typography.labelSmall, color = Nx.Muted) }
            }
            Text(stringResource(R.string.open), style = MaterialTheme.typography.labelLarge, color = Nx.Bg,
                modifier = Modifier.clip(CircleShape).background(Nx.Rose).padding(horizontal = 14.dp, vertical = 7.dp))
        }
    }
}

@Composable
fun EventsRow(events: List<GameEvent>, open: (GameEvent) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(events, key = { it.id }) { e -> EventCard(e) { open(e) } }
    }
}

/** Плашка события вверху страницы игры */
@Composable
fun EventBanner(e: GameEvent, modifier: Modifier = Modifier) {
    val glowColor = remember(e.glowColor) { parseColor(e.glowColor) }
    Row(modifier.fillMaxWidth().glow(e.glow, glowColor, 18.dp).clip(RoundedCornerShape(18.dp)).background(Nx.Bg2).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        e.posterUrl?.let { Art(it, Modifier.width(110.dp).aspectRatio(2f), RoundedCornerShape(12.dp)) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text("${eventKind(e.kind)} · ${eventTimeLeft(e)}", style = MaterialTheme.typography.labelSmall, color = Nx.Muted)
            Text(e.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (e.text.isNotBlank()) Text(e.text, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Пометка платного размещения */
@Composable
fun SponsoredLabel(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.sponsored).uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = .6.sp, fontWeight = FontWeight.Bold),
        color = Nx.Muted, modifier = modifier.clip(RoundedCornerShape(6.dp)).border(1.dp, Nx.Line2, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

/** «Игра недели» — большая карточка с пометкой «Спонсорское» */
@Composable
fun WeekCard(p: Promoted, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val g = p.game
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
    val info = @Composable { m: Modifier ->
        Row(m.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(g.iconUrl ?: g.coverUrl, Modifier.size(52.dp), RoundedCornerShape(14.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(stringResource(if (g.kind == "app") R.string.app_of_week else R.string.game_of_week), style = MaterialTheme.typography.labelSmall, color = Nx.Muted)
                Text(g.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (g.tagline.isNotBlank()) Text(g.tagline, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            SponsoredLabel()
        }
    }
    val box = modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Nx.Bg2).border(1.dp, Nx.Line2, RoundedCornerShape(22.dp)).clickable(onClick = onClick)
    // на планшете — картинка слева, подпись справа, чтобы карточка не занимала весь экран
    if (wide) Row(box.height(220.dp), verticalAlignment = Alignment.CenterVertically) {
        Art(g.coverUrl, Modifier.fillMaxHeight().aspectRatio(16f / 9f), RoundedCornerShape(22.dp))
        info(Modifier.weight(1f))
    } else Column(box) {
        Art(g.coverUrl, Modifier.fillMaxWidth().aspectRatio(16f / 9f), RoundedCornerShape(22.dp))
        info(Modifier)
    }
}

@Composable
fun BannerCard(p: Promoted, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)) {
        Art(p.bannerUrl ?: p.game.coverUrl, Modifier.fillMaxWidth().aspectRatio(6f), RoundedCornerShape(16.dp))
        SponsoredLabel(Modifier.align(Alignment.TopEnd).padding(8.dp).background(Color(0x99000000), RoundedCornerShape(6.dp)))
    }
}

/** Вместо «Установить» у игр, которые скоро выйдут */
@Composable
fun PreregBlock(g: GameDetail, me: Boolean, count: Int, toggle: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        if (me) OutlinedButton(onClick = toggle, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Rounded.Check, null, tint = Nx.Text, modifier = Modifier.size(18.dp)); Text("  " + stringResource(R.string.preregistered), color = Nx.Text)
        } else Button(onClick = toggle, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) {
            Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(18.dp)); Text("  " + stringResource(R.string.preregister))
        }
        Text(
            listOfNotNull(stringResource(R.string.coming_soon), (g.prereg.releaseDate ?: g.releaseDate)?.let { shortDate(it) }, pluralStringResource(R.plurals.preregs, count, count)).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall, color = Nx.Muted, modifier = Modifier.padding(top = 8.dp),
        )
        Text(stringResource(R.string.prereg_hint), style = MaterialTheme.typography.bodySmall, color = Nx.Dim, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Карточка тестирования: вступить, выйти, поставить бета-версию */
@Composable
fun TestingCard(
    g: GameDetail, signedIn: Boolean, usingBeta: Boolean,
    join: () -> Unit, leave: () -> Unit, switchBeta: (Boolean) -> Unit, login: () -> Unit, modifier: Modifier = Modifier,
) {
    val t = g.testingInfo
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Nx.Bg2).border(1.dp, Nx.Line, RoundedCornerShape(18.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Science, null, tint = Nx.Text, modifier = Modifier.size(18.dp))
            Text(stringResource(if (t.mode == "open") R.string.open_testing else R.string.closed_testing), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 8.dp).weight(1f))
            Text(pluralStringResource(R.plurals.testers, t.testers, t.testers), style = MaterialTheme.typography.labelSmall, color = Nx.Muted)
        }
        Text(t.note.ifBlank { stringResource(R.string.testing_hint) }, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                !signedIn -> OutlinedButton(onClick = login) { Text(stringResource(R.string.sign_in_to_join), color = Nx.Text) }
                t.me == "active" -> {
                    if (g.betaApk != null) Button(onClick = { switchBeta(!usingBeta) }, colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) {
                        Text(stringResource(if (usingBeta) R.string.use_release else R.string.use_beta))
                    }
                    OutlinedButton(onClick = leave) { Text(stringResource(R.string.leave_testing), color = Nx.Muted) }
                }
                t.me == "requested" -> Text(stringResource(R.string.request_pending), style = MaterialTheme.typography.labelLarge, color = Nx.Muted)
                else -> Button(onClick = join, colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) {
                    Text(stringResource(if (t.mode == "open") R.string.join_beta else R.string.request_access))
                }
            }
        }
    }
}

/** Заголовок раздела со стрелкой (как «Об этой игре →» в Play) */
@Composable
fun ArrowTitle(t: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(t, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Nx.Muted)
    }
}

/** Диалог «Об этой игре»: версия, обновление, скачивания, размер, требования, выпуск */
@Composable
fun AboutDialog(g: GameDetail, extra: List<Pair<String, String>> = emptyList(), close: () -> Unit) {
    Dialog(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Nx.Bg2).border(1.dp, Nx.Line2, RoundedCornerShape(24.dp)).verticalScroll(rememberScrollState()).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                g.iconUrl?.let { Art(it, Modifier.size(40.dp), RoundedCornerShape(10.dp)) }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(g.title, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(if (g.kind == "app") R.string.about_app else R.string.about_game), style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = close) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
            }
            if (g.tagline.isNotBlank()) Text(g.tagline, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 10.dp))
            val a = g.about
            val rows = listOfNotNull(
                (a.version ?: g.version)?.let { stringResource(R.string.version) to it },
                (a.updatedAt ?: g.updatedAt)?.let { stringResource(R.string.updated_on) to shortDate(it) },
                stringResource(R.string.downloads) to compact(a.downloads.coerceAtLeast(g.stats.downloads)) + "+",
                a.size?.takeIf { it > 0 }?.let { stringResource(R.string.download_size) to bytes(it) },
                a.minSdk?.let { stringResource(R.string.requires_android) to androidName(it) },
                a.languages.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.languages) to it.joinToString(", ") { l -> l.uppercase() } },
                (a.releasedAt ?: g.publishedAt)?.let { stringResource(R.string.released_on) to shortDate(it) },
                stringResource(R.string.offered_by) to (a.developer.ifBlank { g.developer.displayName }),
            ) + extra
            rows.forEach { (k, v) ->
                Column(Modifier.padding(top = 14.dp)) {
                    Text(k, style = MaterialTheme.typography.titleSmall)
                    Text(v, style = MaterialTheme.typography.bodyMedium, color = Nx.Muted)
                }
            }
        }
    }
}

private val ANDROID = mapOf(21 to "5.0", 22 to "5.1", 23 to "6.0", 24 to "7.0", 25 to "7.1", 26 to "8.0", 27 to "8.1", 28 to "9", 29 to "10", 30 to "11", 31 to "12", 32 to "12L", 33 to "13", 34 to "14", 35 to "15", 36 to "16")
@Composable
private fun androidName(sdk: Int) = stringResource(R.string.android_and_up, ANDROID[sdk] ?: "API $sdk")

/** Оценки и отзывы как в Google Play: гистограмма, свой отзыв, карточки с «Полезно?» */
@Composable
fun RatingsSection(
    g: GameDetail, reviews: List<Review>, myStars: Int, myText: String, canWrite: Boolean, signedIn: Boolean,
    post: (Int, String) -> Unit, vote: (Review, Boolean?) -> Unit, login: () -> Unit, modifier: Modifier = Modifier,
    rate: @Composable () -> Unit = {},
) {
    val total = g.histogram.sumOf { it.count }
    val max = (g.histogram.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    Column(modifier.fillMaxWidth()) {
        Text(stringResource(R.string.ratings_reviews), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp))
        if (total > 0) Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(String.format(java.util.Locale.ROOT, "%.1f", g.stats.rating ?: 0.0), style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Normal))
                StarRow((g.stats.rating ?: 0.0).toInt(), 12.dp)
                Text(compact(total), style = MaterialTheme.typography.labelSmall, color = Nx.Muted)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (5 downTo 1).forEach { st ->
                    val n = g.histogram.firstOrNull { it.stars == st }?.count ?: 0
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$st", style = MaterialTheme.typography.labelSmall, color = Nx.Muted, modifier = Modifier.width(14.dp))
                        Box(Modifier.weight(1f).height(9.dp).clip(CircleShape).background(Nx.Panel2)) {
                            Box(Modifier.fillMaxWidth(n.toFloat() / max).height(9.dp).clip(CircleShape).background(Nx.Rose2))
                        }
                    }
                }
            }
        }
        rate()
        if (canWrite && myStars > 0) WriteReview(myStars, myText, post, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        else if (!signedIn) Text(stringResource(R.string.sign_in_to_review), style = MaterialTheme.typography.labelLarge, color = Nx.RoseSoft,
            modifier = Modifier.padding(horizontal = 12.dp).clip(CircleShape).clickable(onClick = login).padding(8.dp))
        reviews.forEach { r -> ReviewCard(r, g.developer.displayName, signedIn, vote, Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) }
    }
}

@Composable
private fun StarRow(n: Int, size: Dp) {
    Row { for (i in 1..5) Icon(if (i <= n) Icons.Rounded.Star else Icons.Rounded.StarOutline, null, tint = if (i <= n) Nx.Star else Nx.Dim, modifier = Modifier.size(size)) }
}

@Composable
private fun WriteReview(stars: Int, initial: String, post: (Int, String) -> Unit, modifier: Modifier = Modifier) {
    var text by remember(initial) { mutableStateOf(initial) }
    var open by remember { mutableStateOf(initial.isNotBlank()) }
    Column(modifier.fillMaxWidth()) {
        if (!open) Text(stringResource(R.string.write_review), style = MaterialTheme.typography.labelLarge, color = Nx.RoseSoft,
            modifier = Modifier.clip(CircleShape).clickable { open = true }.padding(vertical = 8.dp))
        else {
            OutlinedTextField(
                text, { text = it.take(2000) }, placeholder = { Text(stringResource(R.string.review_placeholder)) }, minLines = 3,
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Nx.Bg2, focusedContainerColor = Nx.Bg2, unfocusedBorderColor = Nx.Line2, focusedBorderColor = Nx.Rose2, cursorColor = Nx.Rose2),
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Spacer(Modifier.weight(1f))
                Button(onClick = { post(stars, text.trim()) }, colors = ButtonDefaults.buttonColors(containerColor = Nx.Rose, contentColor = Nx.Bg)) { Text(stringResource(R.string.post)) }
            }
        }
    }
}

@Composable
fun ReviewCard(r: Review, devName: String, signedIn: Boolean, vote: (Review, Boolean?) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(r.user.avatarUrl, r.user.displayName.ifBlank { r.user.username }, 30.dp)
            Text(r.user.displayName.ifBlank { r.user.username }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 10.dp))
        }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            StarRow(r.stars, 12.dp)
            Text("  " + shortDate(r.date) + (r.device?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""), style = MaterialTheme.typography.labelSmall, color = Nx.Muted)
        }
        Text(r.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        if (r.helpful > 0) Text(pluralStringResource(R.plurals.found_helpful, r.helpful, r.helpful), style = MaterialTheme.typography.labelSmall, color = Nx.Muted, modifier = Modifier.padding(top = 6.dp))
        if (signedIn) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.was_helpful), style = MaterialTheme.typography.labelSmall, color = Nx.Muted)
            VotePill(stringResource(R.string.yes), r.myVote == true) { vote(r, if (r.myVote == true) null else true) }
            VotePill(stringResource(R.string.no), r.myVote == false) { vote(r, if (r.myVote == false) null else false) }
        }
        r.reply?.let { rp ->
            Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Nx.Panel2).padding(12.dp)) {
                Text("$devName · ${shortDate(rp.date)}", style = MaterialTheme.typography.labelMedium)
                Text(rp.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun VotePill(t: String, on: Boolean, click: () -> Unit) {
    Text(t, style = MaterialTheme.typography.labelMedium, color = if (on) Nx.Bg else Nx.Text,
        modifier = Modifier.clip(CircleShape).background(if (on) Nx.Rose else Color.Transparent).border(1.dp, if (on) Nx.Rose else Nx.Line2, CircleShape).clickable(onClick = click).padding(horizontal = 14.dp, vertical = 4.dp))
}
