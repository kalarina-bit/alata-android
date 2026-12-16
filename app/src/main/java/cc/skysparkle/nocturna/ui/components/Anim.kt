package cc.skysparkle.nocturna.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import cc.skysparkle.nocturna.ui.theme.Nx

/** Карточка чуть «проседает» под пальцем и пружинит обратно */
fun Modifier.pressScale(source: MutableInteractionSource, pressed: Float = .965f): Modifier = composed {
    val isPressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (isPressed) pressed else 1f, spring(dampingRatio = .55f, stiffness = 700f), label = "press")
    graphicsLayer { scaleX = s; scaleY = s }
}

/** Мерцающая заготовка, пока грузятся данные */
fun Modifier.shimmer(): Modifier = composed {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart), label = "x")
    drawWithCache {
        val w = size.width
        val brush = Brush.linearGradient(
            listOf(Nx.Bg3, Color(0xFF262626), Nx.Bg3),
            start = Offset(w * x - w * .6f, 0f), end = Offset(w * x, size.height),
        )
        onDrawBehind { drawRect(brush) }
    }
}

@Composable
private fun Bone(modifier: Modifier, r: Int = 12) = Box(modifier.clip(RoundedCornerShape(r.dp)).shimmer())

/** Заготовка экрана: большая витрина и полка карточек */
@Composable
fun SkeletonDiscover() {
    Column(Modifier.fillMaxSize().padding(top = 64.dp)) {
        Bone(Modifier.padding(horizontal = 20.dp).fillMaxWidth().aspectRatio(4f / 3.4f), 24)
        Bone(Modifier.padding(start = 20.dp, top = 30.dp).width(150.dp).height(22.dp), 8)
        Row(Modifier.padding(start = 20.dp, top = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(2) {
                Column {
                    Bone(Modifier.width(232.dp).aspectRatio(16f / 9f), 14)
                    Bone(Modifier.padding(top = 10.dp).width(140.dp).height(14.dp), 6)
                    Bone(Modifier.padding(top = 6.dp).width(100.dp).height(11.dp), 6)
                }
            }
        }
    }
}

/** Заготовка страницы игры: шапка, заголовок, цифры, кнопка */
@Composable
fun SkeletonGame() {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).shimmer())
        Column(Modifier.padding(20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(3) { Bone(Modifier.width(70.dp).height(24.dp), 50) } }
            Bone(Modifier.padding(top = 14.dp).fillMaxWidth(.75f).height(34.dp), 8)
            Bone(Modifier.padding(top = 10.dp).width(130.dp).height(16.dp), 6)
            Bone(Modifier.padding(top = 10.dp).fillMaxWidth(.9f).height(16.dp), 6)
            Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) { repeat(4) { Bone(Modifier.width(52.dp).height(32.dp), 6) } }
            Bone(Modifier.padding(top = 22.dp).fillMaxWidth().height(52.dp), 50)
        }
    }
}

/** Заготовка сетки/списка */
@Composable
fun SkeletonList() {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(5) {
            Row {
                Bone(Modifier.width(112.dp).aspectRatio(16f / 9f), 10)
                Column(Modifier.padding(start = 14.dp)) {
                    Bone(Modifier.width(160.dp).height(15.dp), 6)
                    Bone(Modifier.padding(top = 8.dp).width(110.dp).height(12.dp), 6)
                    Bone(Modifier.padding(top = 8.dp).width(130.dp).height(12.dp), 6)
                }
            }
        }
    }
}

@Suppress("unused")
private fun Modifier.bg() = this.background(Nx.Bg)
