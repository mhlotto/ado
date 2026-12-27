package com.ado.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReorderableLazyListTest {
    @Test
    fun targetUsesMeasuredBoundsForDifferentRowHeights() {
        val rows = listOf(
            ReorderItemBounds("short", 0, 0f, 40f),
            ReorderItemBounds("dragged", 1, 40f, 100f),
            ReorderItemBounds("tall", 2, 100f, 260f),
        )

        assertEquals(0, reorderTargetIndex("dragged", 20f, rows))
        assertEquals(2, reorderTargetIndex("dragged", 220f, rows))
        assertNull(reorderTargetIndex("dragged", 70f, rows))
    }

    @Test
    fun autoScrollGetsFasterCloserToEitherEdge() {
        val nearTop = edgeAutoScrollVelocity(75f, 0f, 1_000f, 100f, 1_000f)
        val atTop = edgeAutoScrollVelocity(0f, 0f, 1_000f, 100f, 1_000f)
        val nearBottom = edgeAutoScrollVelocity(925f, 0f, 1_000f, 100f, 1_000f)
        val atBottom = edgeAutoScrollVelocity(1_000f, 0f, 1_000f, 100f, 1_000f)

        assertTrue(atTop < nearTop)
        assertTrue(atBottom > nearBottom)
        assertEquals(0f, edgeAutoScrollVelocity(500f, 0f, 1_000f, 100f, 1_000f))
    }
}
