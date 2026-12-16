package cc.skysparkle.nocturna

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performScrollToIndex

/** Прокрутить первый список с поддержкой прокрутки к позиции */
fun ComposeContentTestRule.scrollListTo(i: Int) {
    onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(i)
    waitForIdle()
}

@Suppress("unused")
fun SemanticsNodeInteraction.performScrollToIndexCompat(i: Int) = Unit
