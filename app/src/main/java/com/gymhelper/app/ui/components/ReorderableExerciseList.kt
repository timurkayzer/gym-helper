package com.gymhelper.app.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorderAfterLongPress
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable

@Composable
fun <T> ReorderableExerciseList(
    items: List<T>,
    key: (T) -> Any,
    onReorder: (List<T>) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    itemContent: @Composable (T, Modifier) -> Unit,
) {
    val mutableItems = remember { mutableStateListOf<T>() }

    LaunchedEffect(items) {
        val currentKeys = mutableItems.map { key(it) }
        val newKeys = items.map { key(it) }
        if (currentKeys != newKeys) {
            mutableItems.clear()
            mutableItems.addAll(items)
        }
    }

    val reorderState = rememberReorderableLazyListState(onMove = { from, to ->
        mutableItems.add(to.index, mutableItems.removeAt(from.index))
        onReorder(mutableItems.toList())
    })

    LazyColumn(
        state = reorderState.listState,
        modifier = modifier.reorderable(reorderState),
        contentPadding = contentPadding,
    ) {
        items(mutableItems, key = { key(it) }) { item ->
            ReorderableItem(reorderState, key(item)) { _ ->
                itemContent(
                    item,
                    Modifier
                        .fillMaxWidth()
                        .detectReorderAfterLongPress(reorderState),
                )
            }
        }
    }
}
