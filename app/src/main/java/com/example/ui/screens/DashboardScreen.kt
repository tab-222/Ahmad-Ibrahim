package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AnimalReportEntity
import com.example.data.local.CaseHistoryEntity
import com.example.model.AnimalType
import com.example.model.CaseStatus
import com.example.model.DashboardStats
import com.example.model.EmergencyPriority
import com.example.ui.LocalAppStrings
import com.example.ui.components.AnimalSafetyBanner
import com.example.ui.components.CaseStatusBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PriorityBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRescueColors
import com.example.util.Formatters

@Composable
fun DashboardScreen(
    adminName: String,
    stats: DashboardStats,
    reports: List<AnimalReportEntity>,
    recentActivity: List<CaseHistoryEntity>,
    onNewReport: () -> Unit,
    onOpenReport: (Long) -> Unit,
    onOpenReportsTab: (filterHighPriority: Boolean) -> Unit,
    onOpenReferralsTab: () -> Unit,
    onExportMonthlyPdf: () -> Unit,
    onLoadSampleDemoCases: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val rescueColors = LocalRescueColors.current

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.appName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "OFFLINE DB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Welcome, $adminName",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = onNewReport,
                                color = Color.White,
                                contentColor = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("dashboard_quick_new_report")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Report Animal", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Surface(
                                onClick = onExportMonthlyPdf,
                                color = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("dashboard_monthly_pdf_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Summary PDF", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (stats.overdueFollowUps > 0) {
            item {
                Card(
                    onClick = onOpenReferralsTab,
                    colors = CardDefaults.cardColors(containerColor = rescueColors.emergencyContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = rescueColors.emergency
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stats.overdueFollowUps} Overdue Referral Follow-Up(s)",
                                style = MaterialTheme.typography.titleSmall,
                                color = rescueColors.emergency,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap to review pending follow-up dates in Referrals.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Live Rescue Statistics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            val statCards = listOf(
                StatCardModel("Total Reports", stats.totalReports, Icons.Filled.Pets, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer),
                StatCardModel("Open Cases", stats.openCases, Icons.Filled.Assignment, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer),
                StatCardModel("High Priority", stats.highPriorityCases, Icons.Filled.PriorityHigh, rescueColors.emergency, rescueColors.emergencyContainer),
                StatCardModel("Injured", stats.injuredAnimals, Icons.Filled.Healing, rescueColors.warning, rescueColors.warningContainer),
                StatCardModel("Sick", stats.sickAnimals, Icons.Filled.LocalHospital, rescueColors.info, rescueColors.infoContainer),
                StatCardModel("Referred", stats.referredCases, Icons.Filled.Send, rescueColors.warning, rescueColors.warningContainer),
                StatCardModel("In Progress", stats.inProgressCases, Icons.Filled.SyncProblem, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer),
                StatCardModel("Completed", stats.completedCases, Icons.Filled.CheckCircle, rescueColors.success, rescueColors.successContainer)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(statCards) { item ->
                    StatMetricCard(
                        model = item,
                        onClick = {
                            when (item.label) {
                                "High Priority" -> onOpenReportsTab(true)
                                "Referred" -> onOpenReferralsTab()
                                else -> onOpenReportsTab(false)
                            }
                        }
                    )
                }
            }
        }

        item {
            Text(
                text = strings.quickActions,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onOpenReportsTab(true) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Urgent (${stats.highPriorityCases})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onOpenReferralsTab,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Referrals", maxLines = 1)
                }
            }
        }

        if (reports.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Animal Sighting Reports Yet",
                    subtitle = "Start by reporting a street animal in need, or load fictional demo cases to explore live charts and workflows.",
                    actionLabel = "Create First Report",
                    onAction = onNewReport,
                    secondaryLabel = "Load Fictional Demo Cases",
                    onSecondary = onLoadSampleDemoCases
                )
            }
        } else {
            item {
                AnimalTypeBarChartCard(stats = stats)
            }
            item {
                CaseStatusChartCard(stats = stats)
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.recentReports,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { onOpenReportsTab(false) }) {
                        Text("View All")
                    }
                }
            }
            items(reports.take(5), key = { it.id }) { report ->
                DashboardReportRow(report = report, onClick = { onOpenReport(report.id) })
            }
        }

        if (recentActivity.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Case Activity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        recentActivity.take(5).forEach { entry ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Filled.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.summary, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "${entry.actorName} • ${Formatters.formatDateTime(entry.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            AnimalSafetyBanner()
        }
    }
}

private data class StatCardModel(
    val label: String,
    val value: Int,
    val icon: ImageVector,
    val accent: Color,
    val container: Color
)

@Composable
private fun StatMetricCard(model: StatCardModel, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.width(132.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(model.container),
                contentAlignment = Alignment.Center
            ) {
                Icon(model.icon, contentDescription = null, tint = model.accent, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = model.value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = model.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AnimalTypeBarChartCard(stats: DashboardStats) {
    var selectedType by remember { mutableStateOf<AnimalType?>(null) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val maxCount = (stats.animalTypeCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Animal Category Breakdown",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                selectedType?.let { type ->
                    Text(
                        text = "${type.displayName}: ${stats.animalTypeCounts[type] ?: 0}",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                AnimalType.entries.forEach { type ->
                    val count = stats.animalTypeCounts[type] ?: 0
                    val fraction = count.toFloat() / maxCount.toFloat()
                    val isSelected = selectedType == type
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedType = if (isSelected) null else type }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .height(72.dp)
                                .width(22.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawRoundRect(
                                    color = primary.copy(alpha = 0.12f),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                                if (count > 0) {
                                    val barH = (size.height * fraction).coerceAtLeast(10f)
                                    drawRoundRect(
                                        color = if (isSelected) secondary else primary,
                                        topLeft = Offset(0f, size.height - barH),
                                        size = Size(size.width, barH),
                                        cornerRadius = CornerRadius(8f, 8f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = type.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CaseStatusChartCard(stats: DashboardStats) {
    val rescueColors = LocalRescueColors.current
    var selectedStatus by remember { mutableStateOf<CaseStatus?>(null) }
    val statusColors = mapOf(
        CaseStatus.NEW to rescueColors.info,
        CaseStatus.OPEN to MaterialTheme.colorScheme.secondary,
        CaseStatus.UNDER_REVIEW to Color(0xFF7C3AED),
        CaseStatus.REFERRED to rescueColors.warning,
        CaseStatus.IN_PROGRESS to MaterialTheme.colorScheme.primary,
        CaseStatus.RESOLVED to rescueColors.success,
        CaseStatus.CLOSED to Color(0xFF64748B)
    )
    val total = stats.totalReports.coerceAtLeast(1)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Case Status Distribution",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(96.dp)) {
                        var startAngle = -90f
                        CaseStatus.entries.forEach { status ->
                            val count = stats.caseStatusCounts[status] ?: 0
                            if (count > 0) {
                                val sweep = (count.toFloat() / total) * 360f
                                drawArc(
                                    color = statusColors[status] ?: Color.Gray,
                                    startAngle = startAngle,
                                    sweepAngle = sweep.coerceAtLeast(4f),
                                    useCenter = false,
                                    style = Stroke(
                                        width = if (selectedStatus == status) 22f else 16f,
                                        cap = StrokeCap.Butt
                                    )
                                )
                                startAngle += sweep
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (selectedStatus != null) "${stats.caseStatusCounts[selectedStatus] ?: 0}" else "${stats.totalReports}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = selectedStatus?.displayName ?: "Cases",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CaseStatus.entries.forEach { status ->
                        val count = stats.caseStatusCounts[status] ?: 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { selectedStatus = if (selectedStatus == status) null else status }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(statusColors[status] ?: Color.Gray)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(status.displayName, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardReportRow(report: AnimalReportEntity, onClick: () -> Unit) {
    val isUrgent = report.priority == EmergencyPriority.HIGH || report.priority == EmergencyPriority.CRITICAL
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_report_${report.reportCode}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = report.reportCode,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFamily,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriorityBadge(report.priority)
                    CaseStatusBadge(report.caseStatus)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${report.animalType.displayName} • ${report.condition.displayName}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isUrgent) FontWeight.Bold else FontWeight.SemiBold
            )
            Text(
                text = listOf(report.address, report.area, report.city).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Location not specified" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
