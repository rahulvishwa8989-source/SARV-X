package com.example.ui.employee

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.PerformancePeriodMetrics
import com.example.ui.components.SarvXDualBarChart
import com.example.ui.components.TargetProgressCard
import com.example.ui.theme.LocalSarvXColors

private enum class PerformanceTab(val label: String) {
    DAILY("DAILY"),
    WEEKLY("WEEKLY"),
    MONTHLY("MONTHLY")
}

@Composable
fun PerformanceScreen(viewModel: EmployeeViewModel) {
    val perf by viewModel.performance.collectAsStateWithLifecycle()
    val isLoading by viewModel.isPerfLoading.collectAsStateWithLifecycle()
    val error by viewModel.perfError.collectAsStateWithLifecycle()
    val ext = LocalSarvXColors.current

    var selectedTab by remember { mutableStateOf(PerformanceTab.DAILY) }

    LaunchedEffect(Unit) {
        viewModel.loadPerformance()
    }

    val currentMetrics: PerformancePeriodMetrics = when (selectedTab) {
        PerformanceTab.DAILY -> perf.daily
        PerformanceTab.WEEKLY -> perf.weekly
        PerformanceTab.MONTHLY -> perf.monthly
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Performance & Targets",
                style = MaterialTheme.typography.headlineSmall
            )
        }

        item {
            TabRow(selectedTabIndex = selectedTab.ordinal) {
                PerformanceTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("perf_tab_${tab.name.lowercase()}")
                    )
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

        // Achievement Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${selectedTab.label} ACHIEVEMENT",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${currentMetrics.achievementPercent}%",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (currentMetrics.rank != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = ext.warning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Team Rank #${currentMetrics.rank}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
        }

        // Visit & Order Targets strictly from backend
        item {
            TargetProgressCard(
                title = "${selectedTab.label.lowercase().replaceFirstChar { it.uppercase() }} Visits",
                target = currentMetrics.visitTarget,
                completed = currentMetrics.visitsCompleted,
                accentColor = MaterialTheme.colorScheme.primary
            )
        }

        item {
            TargetProgressCard(
                title = "${selectedTab.label.lowercase().replaceFirstChar { it.uppercase() }} Orders",
                target = currentMetrics.orderTarget,
                completed = currentMetrics.ordersCompleted,
                accentColor = MaterialTheme.colorScheme.secondary
            )
        }

        // Attendance summary for Weekly/Monthly
        if (selectedTab != PerformanceTab.DAILY) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${selectedTab.label.lowercase().replaceFirstChar { it.uppercase() }} Attendance Summary",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentMetrics.attendanceSummaryText.ifBlank {
                                if (currentMetrics.attendanceTotalDays > 0) {
                                    "Present ${currentMetrics.attendanceDaysPresent} of ${currentMetrics.attendanceTotalDays} working days"
                                } else {
                                    "Backend attendance summary will appear when synced."
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Trend Chart
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${selectedTab.label.lowercase().replaceFirstChar { it.uppercase() }} Trend Chart",
                        style = MaterialTheme.typography.titleMedium
                    )
                    SarvXDualBarChart(
                        labels = currentMetrics.chartLabels,
                        primarySeries = currentMetrics.chartVisits,
                        secondarySeries = currentMetrics.chartOrders
                    )
                }
            }
        }
    }
}
