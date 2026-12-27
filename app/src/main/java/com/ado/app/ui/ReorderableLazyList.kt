package com.ado.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

internal data class ReorderItemBounds(
    val id: String,
    val index: Int,
    val top: Float,
    val bottom: Float,
)

internal fun reorderTargetIndex(
    draggedId: String,
    draggedCenter: Float,
    visibleItems: List<ReorderItemBounds>,
): Int? = visibleItems.firstOrNull { item ->
    item.id != draggedId && draggedCenter >= item.top && draggedCenter < item.bottom
}?.index

internal fun edgeAutoScrollVelocity(
    pointerY: Float,
    viewportStart: Float,
    viewportEnd: Float,
    edgeSize: Float,
    maximumSpeed: Float,
): Float {
    if (edgeSize <= 0f || maximumSpeed <= 0f) return 0f

    val topFraction = ((viewportStart + edgeSize - pointerY) / edgeSize).coerceIn(0f, 1f)
    if (topFraction > 0f) return -maximumSpeed * topFraction * topFraction

    val bottomFraction = ((pointerY - (viewportEnd - edgeSize)) / edgeSize).coerceIn(0f, 1f)
    return if (bottomFraction > 0f) maximumSpeed * bottomFraction * bottomFraction else 0f
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun <T> ReorderableLazyList(
    sourceItems: List<T>,
    itemId: (T) -> String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onOrderSettled: (List<String>) -> Unit,
    itemContent: @Composable (item: T, isDragging: Boolean) -> Unit,
) {
    var orderedItems by remember { mutableStateOf(sourceItems) }
    var preDragItems by remember { mutableStateOf<List<T>?>(null) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var pointerY by remember { mutableFloatStateOf(0f) }
    var touchOffsetInItem by remember { mutableFloatStateOf(0f) }
    var draggedItemHeight by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current

    LaunchedEffect(sourceItems) {
        if (draggingId == null) orderedItems = sourceItems
    }

    fun updateReorderTarget() {
        val activeId = draggingId ?: return
        val draggedCenter = pointerY - touchOffsetInItem + draggedItemHeight / 2f
        val visibleItems = listState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
            val id = info.key as? String ?: return@mapNotNull null
            ReorderItemBounds(
                id = id,
                index = info.index,
                top = info.offset.toFloat(),
                bottom = (info.offset + info.size).toFloat(),
            )
        }
        val targetIndex = reorderTargetIndex(activeId, draggedCenter, visibleItems) ?: return
        val fromIndex = orderedItems.indexOfFirst { itemId(it) == activeId }
        if (fromIndex < 0 || fromIndex == targetIndex) return

        val reordered = orderedItems.toMutableList()
        val moved = reordered.removeAt(fromIndex)
        reordered.add(targetIndex.coerceIn(0, reordered.size), moved)
        orderedItems = reordered
    }

    fun finishDrag(save: Boolean) {
        if (draggingId == null) return
        val originalItems = preDragItems ?: sourceItems
        val finalIds = orderedItems.map(itemId)
        val originalIds = originalItems.map(itemId)

        draggingId = null
        pointerY = 0f
        touchOffsetInItem = 0f
        draggedItemHeight = 0f
        preDragItems = null

        if (save) {
            if (finalIds != originalIds) onOrderSettled(finalIds)
        } else {
            orderedItems = originalItems
        }
    }

    LaunchedEffect(draggingId, enabled) {
        val activeId = draggingId ?: return@LaunchedEffect
        if (!enabled) return@LaunchedEffect

        val edgeSize = with(density) { 72.dp.toPx() }
        val maximumSpeed = with(density) { 1_200.dp.toPx() }
        var previousFrameNanos = 0L

        while (draggingId == activeId && enabled) {
            val frameNanos = withFrameNanos { it }
            if (previousFrameNanos == 0L) {
                previousFrameNanos = frameNanos
                continue
            }
            val elapsedSeconds = min((frameNanos - previousFrameNanos) / 1_000_000_000f, 0.05f)
            previousFrameNanos = frameNanos

            val layoutInfo = listState.layoutInfo
            val velocity = edgeAutoScrollVelocity(
                pointerY = pointerY,
                viewportStart = layoutInfo.viewportStartOffset.toFloat(),
                viewportEnd = layoutInfo.viewportEndOffset.toFloat(),
                edgeSize = edgeSize,
                maximumSpeed = maximumSpeed,
            )
            if (velocity == 0f) continue

            val consumed = listState.scrollBy(velocity * elapsedSeconds)
            if (abs(consumed) > 0.01f) updateReorderTarget()
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = { start ->
                        val itemInfo = listState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                            start.y >= info.offset && start.y < info.offset + info.size
                        } ?: return@detectDragGesturesAfterLongPress
                        val id = itemInfo.key as? String ?: return@detectDragGesturesAfterLongPress

                        preDragItems = orderedItems
                        draggingId = id
                        pointerY = start.y
                        touchOffsetInItem = start.y - itemInfo.offset
                        draggedItemHeight = itemInfo.size.toFloat()
                    },
                    onDragCancel = { finishDrag(save = false) },
                    onDragEnd = { finishDrag(save = true) },
                    onDrag = { change, _ ->
                        if (draggingId == null) return@detectDragGesturesAfterLongPress
                        change.consume()
                        pointerY = change.position.y
                        updateReorderTarget()
                    },
                )
            },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
        ) {
            items(orderedItems, key = itemId) { item ->
                val isDraggedPlaceholder = itemId(item) == draggingId
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = if (isDraggedPlaceholder) 0f else 1f },
                ) {
                    itemContent(item, false)
                }
            }
        }

        val activeId = draggingId
        val draggedItem = activeId?.let { id -> orderedItems.firstOrNull { itemId(it) == id } }
        if (draggedItem != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset {
                        IntOffset(
                            x = 0,
                            y = (pointerY - touchOffsetInItem).roundToInt(),
                        )
                    }
                    .zIndex(1f),
            ) {
                itemContent(draggedItem, true)
            }
        }
    }
}
