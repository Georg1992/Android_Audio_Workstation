package com.georgv.audioworkstation.ui.layout

import androidx.compose.ui.unit.dp
import com.georgv.audioworkstation.ui.theme.Dimens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectCardLayoutSpecTest {

    @Test
    fun `eight cards partition the viewport with spacing`() {
        val viewport = 820.dp
        val gap = Dimens.Gap
        val height = collapsedProjectCardHeight(viewport, gap)
        val used = height * TargetCollapsedProjectCards + gap * (TargetCollapsedProjectCards - 1)
        assertEquals(viewport.value, used.value, 0.001f)
        assertTrue(height in Dimens.ProjectCardCollapsedMinHeight..Dimens.ProjectCardCollapsedMaxHeight)
    }

    @Test
    fun `short viewport clamps to min height`() {
        val height = collapsedProjectCardHeight(200.dp, Dimens.Gap)
        assertEquals(Dimens.ProjectCardCollapsedMinHeight, height)
    }

    @Test
    fun `tall viewport clamps to max height`() {
        val height = collapsedProjectCardHeight(2000.dp, Dimens.Gap)
        assertEquals(Dimens.ProjectCardCollapsedMaxHeight, height)
    }

    @Test
    fun `zero viewport uses min height`() {
        assertEquals(
            Dimens.ProjectCardCollapsedMinHeight,
            collapsedProjectCardHeight(0.dp, Dimens.Gap),
        )
    }
}
