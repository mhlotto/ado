package com.ado.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.ado.app.data.SubTask

@Composable
fun ReorderSubTaskList(
    subTasks: List<SubTask>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onOrderSettled: (List<String>) -> Unit,
) {
    ReorderableLazyList(
        sourceItems = subTasks,
        itemId = SubTask::id,
        enabled = enabled,
        modifier = modifier,
        onOrderSettled = onOrderSettled,
    ) { subTask, isDragging ->
        ReorderSubTaskRow(subTask = subTask, isDragging = isDragging)
    }
}

@Composable
private fun ReorderSubTaskRow(
    subTask: SubTask,
    isDragging: Boolean,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp),
        colors = if (isDragging) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        } else {
            CardDefaults.cardColors()
        },
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDragging) 8.dp else 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .semantics { contentDescription = "Drag ${subTask.name}" },
                contentAlignment = Alignment.Center,
            ) {
                Text("≡", style = MaterialTheme.typography.titleLarge)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subTask.name,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (subTask.isDone) TextDecoration.LineThrough else TextDecoration.None,
                )
                if (subTask.description.isNotBlank()) {
                    Text(subTask.description, style = MaterialTheme.typography.bodySmall, color = MutedTextColor)
                }
                if (subTask.isDone) {
                    Text("Completed", style = MaterialTheme.typography.labelSmall, color = MutedTextColor)
                }
            }
        }
    }
}
