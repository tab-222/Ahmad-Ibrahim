package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AnimalReportEntity
import com.example.data.local.ReferralEntity
import com.example.data.local.ReferralWithDetails
import com.example.data.local.RescueOrganizationEntity
import com.example.model.ReferralStatus
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ReferralStatusBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRescueColors
import com.example.util.Formatters

@Composable
fun ReferralsScreen(
    referrals: List<ReferralWithDetails>,
    reports: List<AnimalReportEntity>,
    organizations: List<RescueOrganizationEntity>,
    onCreateReferral: (reportId: Long, orgId: Long, referralDateMillis: Long, followUpDateMillis: Long?, status: ReferralStatus, notes: String, onDone: () -> Unit) -> Unit,
    onUpdateReferral: (ReferralEntity, orgName: String, ReferralStatus, Long?, String, () -> Unit) -> Unit,
    onDeleteReferral: (ReferralEntity) -> Unit,
    onOpenReport: (Long) -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rescueColors = LocalRescueColors.current
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<ReferralStatus?>(null) }
    var overdueOnly by remember { mutableStateOf(false) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingReferral by remember { mutableStateOf<ReferralWithDetails?>(null) }
    var deletingReferral by remember { mutableStateOf<ReferralEntity?>(null) }

    val now = System.currentTimeMillis()
    val filtered = remember(referrals, searchQuery, statusFilter, overdueOnly) {
        val q = searchQuery.trim().lowercase()
        referrals.filter { item ->
            val ref = item.referral
            val isOverdue = ref.followUpDateMillis != null && ref.followUpDateMillis < now &&
                ref.status != ReferralStatus.COMPLETED && ref.status != ReferralStatus.REJECTED

            val matchesQuery = q.isEmpty() ||
                ref.referralCode.lowercase().contains(q) ||
                (item.report?.reportCode?.lowercase()?.contains(q) == true) ||
                (item.report?.animalType?.displayName?.lowercase()?.contains(q) == true) ||
                (item.organization?.name?.lowercase()?.contains(q) == true) ||
                ref.status.displayName.lowercase().contains(q)

            val matchesStatus = statusFilter == null || ref.status == statusFilter
            val matchesOverdue = !overdueOnly || isOverdue
            matchesQuery && matchesStatus && matchesOverdue
        }
    }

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
                        text = "Referral Management",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${filtered.size} referral record(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onExportPdf) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export referrals PDF")
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("create_referral_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Refer")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search referral ID, report ID, organization...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = overdueOnly,
                        onClick = { overdueOnly = !overdueOnly },
                        label = { Text("Overdue Only") }
                    )
                }
                items(ReferralStatus.entries) { status ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { statusFilter = if (statusFilter == status) null else status },
                        label = { Text(status.displayName) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Referrals Found",
                        subtitle = "Assign an animal sighting report to a rescue organization to track follow-ups and rescue progress.",
                        actionLabel = "Create Referral",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(filtered, key = { it.referral.id }) { item ->
                    val ref = item.referral
                    val isOverdue = ref.followUpDateMillis != null && ref.followUpDateMillis < now &&
                        ref.status != ReferralStatus.COMPLETED && ref.status != ReferralStatus.REJECTED

                    Card(
                        onClick = { item.report?.id?.let(onOpenReport) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ref.referralCode,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                ReferralStatusBadge(ref.status)
                            }
                            Text(
                                text = item.organization?.name ?: "Unknown Organization",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Report: ${item.report?.reportCode ?: "-"} • ${item.report?.animalType?.displayName ?: ""} (${item.report?.condition?.displayName ?: ""})",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Referred: ${Formatters.formatDate(ref.referralDateMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                ref.followUpDateMillis?.let { followUp ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isOverdue) {
                                            Icon(
                                                Icons.Filled.Warning,
                                                contentDescription = "Overdue",
                                                tint = rescueColors.emergency,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = (if (isOverdue) "OVERDUE " else "Follow-up: ") + Formatters.formatDate(followUp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOverdue) rescueColors.emergency else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (isOverdue) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                            if (ref.notes.isNotBlank()) {
                                Text(ref.notes, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { editingReferral = item }) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Update Status")
                                }
                                TextButton(onClick = { deletingReferral = ref }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = null,
                                        tint = rescueColors.emergency,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Delete", color = rescueColors.emergency)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateFullReferralDialog(
            reports = reports,
            organizations = organizations,
            onDismiss = { showCreateDialog = false },
            onSave = { reportId, orgId, refDate, followUpDate, status, notes ->
                onCreateReferral(reportId, orgId, refDate, followUpDate, status, notes) {
                    showCreateDialog = false
                }
            }
        )
    }

    editingReferral?.let { details ->
        EditReferralDialog(
            details = details,
            onDismiss = { editingReferral = null },
            onSave = { newStatus, followUpDate, notes ->
                onUpdateReferral(
                    details.referral,
                    details.organization?.name ?: "Organization",
                    newStatus,
                    followUpDate,
                    notes
                ) {
                    editingReferral = null
                }
            }
        )
    }

    deletingReferral?.let { ref ->
        ConfirmDangerDialog(
            title = "Delete Referral ${ref.referralCode}?",
            message = "This removes the referral record from local storage. The linked animal report will remain intact.",
            confirmText = "Delete Referral",
            onConfirm = {
                onDeleteReferral(ref)
                deletingReferral = null
            },
            onDismiss = { deletingReferral = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateFullReferralDialog(
    reports: List<AnimalReportEntity>,
    organizations: List<RescueOrganizationEntity>,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Long, Long?, ReferralStatus, String) -> Unit
) {
    var selectedReport by remember(reports) { mutableStateOf(reports.firstOrNull()) }
    var selectedOrg by remember(organizations) { mutableStateOf(organizations.firstOrNull()) }
    var reportExpanded by remember { mutableStateOf(false) }
    var orgExpanded by remember { mutableStateOf(false) }
    var followUpMillis by remember { mutableStateOf<Long?>(System.currentTimeMillis() + 2 * 86_400_000L) }
    var showDatePicker by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Rescue Referral", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (reports.isEmpty() || organizations.isEmpty()) {
                    Text("You need at least one animal report and one rescue organization to create a referral.")
                } else {
                    ExposedDropdownMenuBox(expanded = reportExpanded, onExpandedChange = { reportExpanded = it }) {
                        OutlinedTextField(
                            value = selectedReport?.let { "${it.reportCode} (${it.animalType.displayName})" } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Animal Report") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = reportExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = reportExpanded, onDismissRequest = { reportExpanded = false }) {
                            reports.forEach { report ->
                                DropdownMenuItem(
                                    text = { Text("${report.reportCode} • ${report.animalType.displayName} (${report.condition.displayName})") },
                                    onClick = {
                                        selectedReport = report
                                        reportExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(expanded = orgExpanded, onExpandedChange = { orgExpanded = it }) {
                        OutlinedTextField(
                            value = selectedOrg?.name ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Rescue Organization") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orgExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = orgExpanded, onDismissRequest = { orgExpanded = false }) {
                            organizations.forEach { org ->
                                DropdownMenuItem(
                                    text = { Text(org.name) },
                                    onClick = {
                                        selectedOrg = org
                                        orgExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Follow-Up Date: ${followUpMillis?.let { Formatters.formatDate(it) } ?: "None"}")
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Referral Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (reports.isNotEmpty() && organizations.isNotEmpty()) {
                Button(onClick = {
                    val r = selectedReport ?: return@Button
                    val o = selectedOrg ?: return@Button
                    onSave(r.id, o.id, System.currentTimeMillis(), followUpMillis, ReferralStatus.REFERRED, notes)
                }) {
                    Text("Save Referral")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = followUpMillis ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    followUpMillis = state.selectedDateMillis
                    showDatePicker = false
                }) { Text("Set Date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EditReferralDialog(
    details: ReferralWithDetails,
    onDismiss: () -> Unit,
    onSave: (ReferralStatus, Long?, String) -> Unit
) {
    var status by remember(details) { mutableStateOf(details.referral.status) }
    var followUpMillis by remember(details) { mutableStateOf(details.referral.followUpDateMillis) }
    var notes by remember(details) { mutableStateOf(details.referral.notes) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update ${details.referral.referralCode}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Referral Status", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReferralStatus.entries.forEach { s ->
                        FilterChip(
                            selected = status == s,
                            onClick = { status = s },
                            label = { Text(s.displayName) }
                        )
                    }
                }
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Follow-Up: ${followUpMillis?.let { Formatters.formatDate(it) } ?: "Set Date"}")
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Referral Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(status, followUpMillis, notes) }) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = followUpMillis ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    followUpMillis = state.selectedDateMillis
                    showDatePicker = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
