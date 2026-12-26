package cc.skysparkle.alata.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.skysparkle.alata.R
import cc.skysparkle.alata.ui.theme.CommissionerFlair
import cc.skysparkle.alata.ui.theme.Nx

private const val LEG = "M53 5C59 5 63 8 65.5 14L98 94L78 94L48.5 19C46 12 47 5 53 5Z"
private const val FEATHERS_D = "M47.5 12.0C54.8 57.0 31.7 96.2 2.0 95.0Q18.6 50.1 47.5 12.0ZM56.0 38.0C65.6 69.1 51.7 96.0 29.0 95.0Q37.1 63.9 56.0 38.0ZM65.5 61.0C76.3 79.0 70.0 95.1 54.0 95.0Q56.1 76.8 65.5 61.0Z"

/** Знак Alata: буква «A», у которой левая сторона — три пера */
@Composable
fun Sign(size: Dp, modifier: Modifier = Modifier) {
    val leg = remember { PathParser().parsePathString(LEG).toPath() }
    val feathers = remember { PathParser().parsePathString(FEATHERS_D).toPath() }
    androidx.compose.foundation.layout.Box(modifier.size(size).drawBehind {
        scale(this.size.width / 100f, Offset.Zero) { drawPath(leg, Nx.Text); drawPath(feathers, Nx.Accent) }
    })
}

/** Знак и название — шапка главной */
@Composable
fun Logo(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Sign(28.dp)
        Text(stringResource(R.string.app_name), style = TextStyle(fontFamily = CommissionerFlair, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, letterSpacing = (-.7).sp))
    }
}
