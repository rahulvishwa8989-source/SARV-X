package com.example.ui.employee

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.ui.components.TargetProgressCard
import com.example.ui.theme.LocalSarvXColors

@Composable
fun TasksScreen(viewModel: EmployeeViewModel) {
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val isLoading by viewModel.isTasksLoading.collectAsStateWithLifecycle()
    val error by viewModel.tasksError.collectAsStateWithLifecycle()
    val ext = LocalSarvXColors.current

    var selectedStatus by remember { mutableStateOf(TaskStatus.PENDING) }
    var selectedTask by remember { mutableStateOf<TaskItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadTasks()
        viewModel.refreshDashboard()
    }

    if (selectedTask != null) {
        val task = selectedTask!!
        AlertDialog(
            onDismissRequest = { selectedTask = null },
            title = { Text(task.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(task.description.ifBlank { "No additional task description provided." })
                    HorizontalDivider()
                    Text("Assigned Date: ${task.assignedDate}", style = MaterialTheme.typography.bodySmall)
                    Text("Due Date: ${task.dueDate}", style = MaterialTheme.typography.bodySmall)
                    Text("Priority: ${task.priority.name}", style = MaterialTheme.typography.bodySmall)
                    Text("Current Status: ${task.status.name.replace('_', ' ')}", style = MaterialTheme.typography.labelLarge)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (task.status == TaskStatus.PENDING) {
                        OutlinedButton(onClick = {
                            viewModel.updateTaskStatus(task.id, TaskStatus.IN_PROGRESS)
                            selectedTask = null
                        }) {
                            Text("Start Task")
                        }
                    }
                    if (task.status != TaskStatus.COMPLETED) {
                        Button(onClick = {
                            viewModel.updateTaskStatus(task.id, TaskStatus.COMPLETED)
                            selectedTask = null
                        }) {
                            Text("Mark Completed")
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedTask = null }) { Text("Close") }
            }
        )
    }

    val filteredTasks = remember(tasks, selectedStatus) {
        tasks.filter { it.status == selectedStatus }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Prominent DAILY TARGET card at top
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "DAILY TARGET",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TargetProgressCard(
                        title = "Daily Visit Target",
                        target = dashboard.dailyVisitTarget,
                        completed = dashboard.completedVisitsToday,
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                    TargetProgressCard(
                        title = "Daily Order Target",
                        target = dashboard.dailyOrderTarget,
                        completed = dashboard.completedOrdersToday,
                        accentColor = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Category Tabs: Pending / In Progress / Completed
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TaskStatus.entries.forEachIndexed { index, status ->
                    val label = when (status) {
                        TaskStatus.PENDING -> "Pending"
                        TaskStatus.IN_PROGRESS -> "In Progress"
                        TaskStatus.COMPLETED -> "Completed"
                    }
                    SegmentedButton(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        shape = SegmentedButtonDefaults.itemShape(index, TaskStatus.entries.size),
                        modifier = Modifier.testTag("task_tab_${status.name.lowercase()}")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        if (isLoading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        if (!error.isNullOrBlank()) {
            item {
                Surface(color = ext.errorBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(error!!, color = ext.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }
        }

        if (filteredTasks.isEmpty() && !isLoading) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No ${selectedStatus.name.lowercase().replace('_', ' ')} tasks",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        } else {
            items(filteredTasks, key = { it.id }) { task ->
                val priorityColor = when (task.priority) {
                    TaskPriority.HIGH -> ext.error
                    TaskPriority.MEDIUM -> ext.warning
                    TaskPriority.LOW -> ext.info
                }
                Card(
                    onClick = { selectedTask = task },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = priorityColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = task.priority.name,
                                    color = priorityColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (task.description.isNotBlank()) {
                            Text(
                                text = task.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Assigned: ${task.assignedDate} • Due: ${task.dueDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (task.status != TaskStatus.COMPLETED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (task.status == TaskStatus.PENDING) {
                                    OutlinedButton(
                                        onClick = { viewModel.updateTaskStatus(task.id, TaskStatus.IN_PROGRESS) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("In Progress")
                                    }
                                }
                                Button(
                                    onClick = { viewModel.updateTaskStatus(task.id, TaskStatus.COMPLETED) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Mark Completed")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
