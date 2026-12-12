package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AnimalReportEntity
import com.example.model.AnimalCondition
import com.example.model.CaseStatus
import com.example.model.EmergencyPriority
import com.example.model.ReportSortOption
import com.example.ui.components.CaseStatusBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PriorityBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRescueColors
import com.example.util.Formatters
import java.io.File

enum class DateRangeFilter(val label: String) {
    ALL("All Dates"),
    TODAY("Today"),
    LAST_7_DAYS("Last 7 Days"),
    LAST_30_DAYS("Last 30 Days")
}

@Composable
fun ReportsScreen(
    reports: List<AnimalReportEntity>,
    initialHighPriorityOnly: Boolean,
    onConsumeInitialFilter: () -> Unit,
    onOpenReport: (Long) -> Unit,
    onNewReport: () -> Unit,
    onExportAllPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedPriority by remember { mutableStateOf<EmergencyPriority?>(null) }
    var selectedStatus by remember { mutableStateOf<CaseStatus?>(null) }
    var selectedCondition by remember { mutableStateOf<AnimalCondition?>(null) }
    var dateRange by remember { mutableStateOf(DateRangeFilter.ALL) }
    var sortOption by remember { mutableStateOf(ReportSortOption.NEWEST_FIRST) }
    var showFiltersPanel by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    LaunchedEffect(initialHighPriorityOnly) {
        if (initialHighPriorityOnly) {
            selectedPriority = EmergencyPriority.HIGH
            showFiltersPanel = true
            onConsumeInitialFilter()
        }
    }

    val filteredReports = remember(
        reports, searchQuery, selectedPriority, selectedStatus, selectedCondition, dateRange, sortOption
    ) {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val q = searchQuery.trim().lowercase()

        val list = reports.filter { r ->
            val matchesQuery = q.isEmpty() ||
                r.reportCode.lowercase().contains(q) ||
                r.animalType.displayName.lowercase().contains(q) ||
                r.condition.displayName.lowercase().contains(q) ||
                r.address.lowercase().contains(q) ||
                r.city.lowercase().contains(q) ||
                r.area.lowercase().contains(q) ||
                r.reporterName.lowercase().contains(q) ||
                r.observation.lowercase().contains(q)

            val matchesPriority = selectedPriority == null || r.priority == selectedPriority ||
                (selectedPriority == EmergencyPriority.HIGH && r.priority == EmergencyPriority.CRITICAL && initialHighPriorityOnly)
            val matchesStatus = selectedStatus == null || r.caseStatus == selectedStatus
            val matchesCondition = selectedCondition == null || r.condition == selectedCondition
            val matchesDate = when (dateRange) {
                DateRangeFilter.ALL -> true
                DateRangeFilter.TODAY -> now - r.sightingDateMillis <= dayMs
                DateRangeFilter.LAST_7_DAYS -> now - r.sightingDateMillis <= 7 * dayMs
                DateRangeFilter.LAST_30_DAYS -> now - r.sightingDateMillis <= 30 * dayMs
            }

            matchesQuery && matchesPriority && matchesStatus && matchesCondition && matchesDate
        }

        when (sortOption) {
            ReportSortOption.NEWEST_FIRST -> list.sortedByDescending { it.createdAt }
            ReportSortOption.OLDEST_FIRST -> list.sortedBy { it.createdAt }
            ReportSortOption.HIGHEST_PRIORITY -> list.sortedWith(
                compareByDescending<AnimalReportEntity> { it.priority.weight }.thenByDescending { it.createdAt }
            )
            ReportSortOption.REPORT_ID -> list.sortedBy { it.reportCode }
        }
    }

    val hasActiveFilters = searchQuery.isNotBlank() || selectedPriority != null ||
        selectedStatus != null || selectedCondition != null || dateRange != DateRangeFilter.ALL

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Cases & Sighting Reports",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${filteredReports.size} of ${reports.size} records",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onExportAllPdf) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export all cases PDF")
                    }
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(Icons.Filled.Sort, contentDescription = "Sort reports")
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            ReportSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.displayName) },
                                    onClick = {
                                        sortOption = option
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = { showFiltersPanel = !showFiltersPanel }) {
                        Icon(
                            Icons.Filled.FilterList,
                            contentDescription = "Toggle filters",
                            tint = if (hasActiveFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ID, animal, condition, city, reporter...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reports_search_input")
            )

            if (showFiltersPanel) {
                Spacer(modifier = Modifier.height(10.dp))
                Text("Priority", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EmergencyPriority.entries) { p ->
                        FilterChip(
                            selected = selectedPriority == p,
                            onClick = { selectedPriority = if (selectedPriority == p) null else p },
                            label = { Text(p.displayName) }
                        )
                    }
                }
                Text("Case Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CaseStatus.entries) { s ->
                        FilterChip(
                            selected = selectedStatus == s,
                            onClick = { selectedStatus = if (selectedStatus == s) null else s },
                            label = { Text(s.displayName) }
                        )
                    }
                }
                Text("Condition & Date Range", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DateRangeFilter.entries) { dr ->
                        FilterChip(
                            selected = dateRange == dr,
                            onClick = { dateRange = dr },
                            label = { Text(dr.label) }
                        )
                    }
                    items(AnimalCondition.entries) { c ->
                        FilterChip(
                            selected = selectedCondition == c,
                            onClick = { selectedCondition = if (selectedCondition == c) null else c },
                            label = { Text(c.displayName) }
                        )
                    }
                }
                if (hasActiveFilters) {
                    TextButton(onClick = {
                        searchQuery = ""
                        selectedPriority = null
                        selectedStatus = null
                        selectedCondition = null
                        dateRange = DateRangeFilter.ALL
                    }) {
                        Text("Clear All Filters")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredReports.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (reports.isEmpty()) "No Reports Recorded" else "No Matching Cases",
                        subtitle = if (reports.isEmpty()) {
                            "Tap the + button below to log your first street animal sighting."
                        } else {
                            "Try adjusting your search query or clearing active filters."
                        },
                        actionLabel = if (reports.isEmpty()) "Create Report" else "Clear Filters",
                        onAction = {
                            if (reports.isEmpty()) onNewReport()
                            else {
                                searchQuery = ""
                                selectedPriority = null
                                selectedStatus = null
                                selectedCondition = null
                                dateRange = DateRangeFilter.ALL
                            }
                        }
                    )
                }
            } else {
                items(filteredReports, key = { it.id }) { report ->
                    ReportCaseCard(report = report, onClick = { onOpenReport(report.id) })
                }
            }
        }
    }
}

@Composable
private fun ReportCaseCard(report: AnimalReportEntity, onClick: () -> Unit) {
    val rescueColors = LocalRescueColors.current
    val isUrgent = report.priority == EmergencyPriority.CRITICAL || report.priority == EmergencyPriority.HIGH

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (report.priority == EmergencyPriority.CRITICAL &&
                report.caseStatus != CaseStatus.RESOLVED && report.caseStatus != CaseStatus.CLOSED
            ) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isUrgent) 3.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_card_${report.reportCode}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val photoFile = report.photoPath?.let { File(it) }?.takeIf { it.exists() }
            if (photoFile != null) {
                AsyncImage(
                    model = photoFile,
                    contentDescription = "Photo of ${report.animalType.displayName}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(74.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(74.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Pets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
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
                    PriorityBadge(report.priority)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${report.animalType.displayName} • ${report.condition.displayName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = listOf(report.area, report.city).filter { it.isNotBlank() }
                            .joinToString(", ").ifBlank { report.address.ifBlank { "No address" } },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CaseStatusBadge(report.caseStatus)
                    Text(
                        text = "${Formatters.formatDate(report.sightingDateMillis)} • ${report.sightingTime}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
