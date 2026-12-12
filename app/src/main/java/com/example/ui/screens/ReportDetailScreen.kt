package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AnimalReportEntity
import com.example.data.local.CaseHistoryEntity
import com.example.data.local.FollowUpNoteEntity
import com.example.data.local.ReferralWithDetails
import com.example.data.local.RescueOrganizationEntity
import com.example.model.CaseStatus
import com.example.model.ReferralStatus
import com.example.ui.components.AnimalSafetyBanner
import com.example.ui.components.CaseStatusBadge
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.InteractiveCoordinateMapCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.ReferralStatusBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRescueColors
import com.example.util.Formatters
import com.example.util.LocationHelper
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportDetailScreen(
    report: AnimalReportEntity?,
    history: List<CaseHistoryEntity>,
    notes: List<FollowUpNoteEntity>,
    referrals: List<ReferralWithDetails>,
    organizations: List<RescueOrganizationEntity>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (AnimalReportEntity) -> Unit,
    onUpdateStatus: (CaseStatus) -> Unit,
    onAddNote: (String, () -> Unit) -> Unit,
    onCreateReferral: (orgId: Long, followUpMillis: Long?, status: ReferralStatus, notes: String, onDone: () -> Unit) -> Unit,
    onExportPdf: (includeContact: Boolean) -> Unit,
    onNotifyMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val rescueColors = LocalRescueColors.current
    var showContactPlain by remember { mutableStateOf(false) }
    var includeContactInPdf by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showReferDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(report?.reportCode ?: "Case Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (report != null) {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_report_button")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit report")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("delete_report_button")) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete report", tint = rescueColors.emergency)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (report == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Report not found or was deleted.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = report.reportCode,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PriorityBadge(report.priority)
                                CaseStatusBadge(report.caseStatus)
                            }
                        }
                        Text(
                            text = "${report.animalType.displayName} • ${report.condition.displayName}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sighted ${Formatters.formatDate(report.sightingDateMillis)} at ${report.sightingTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = report.observation,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        report.photoPath?.let { path ->
                            val file = File(path)
                            if (file.exists()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                AsyncImage(
                                    model = file,
                                    contentDescription = "Photograph of reported animal",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    }
                }
            }

            item {
                InteractiveCoordinateMapCard(
                    latitude = report.latitude,
                    longitude = report.longitude,
                    addressLabel = listOf(report.address, report.area, report.city).filter { it.isNotBlank() }.joinToString(", "),
                    onOpenInMaps = {
                        val launched = if (report.latitude != null && report.longitude != null) {
                            LocationHelper.openCoordinatesInMaps(context, report.latitude, report.longitude, report.reportCode)
                        } else {
                            LocationHelper.openAddressInMaps(context, report.address, report.city)
                        }
                        if (!launched) onNotifyMessage("No map application installed.")
                    }
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Case Status Management", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CaseStatus.entries.forEach { status ->
                                FilterChip(
                                    selected = report.caseStatus == status,
                                    onClick = { onUpdateStatus(status) },
                                    label = { Text(status.displayName) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Reporter Information (Protected)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { showContactPlain = !showContactPlain }) {
                                Icon(
                                    imageVector = if (showContactPlain) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showContactPlain) "Mask contact" else "Reveal contact"
                                )
                            }
                        }
                        Text("Name: ${report.reporterName.ifBlank { "Anonymous" }}")
                        Text(
                            text = "Contact: ${
                                if (report.reporterContact.isBlank()) "Not provided"
                                else if (showContactPlain) report.reporterContact
                                else Formatters.maskContact(report.reporterContact)
                            }",
                            fontFamily = JetBrainsMonoFamily
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeContactInPdf,
                                onCheckedChange = { includeContactInPdf = it }
                            )
                            Text(
                                text = "Include unmasked contact in exported PDF (Admin internal use only)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(
                            onClick = { onExportPdf(includeContactInPdf) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_case_pdf_button")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Preview / Export Case PDF")
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Organization Referrals (${referrals.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { showReferDialog = true },
                                modifier = Modifier.testTag("refer_case_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Refer")
                            }
                        }
                        if (referrals.isEmpty()) {
                            Text(
                                text = "Not yet referred. Tap Refer to assign a rescue organization manually (personal info is never sent automatically).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            referrals.forEach { item ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(item.referral.referralCode, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                                            ReferralStatusBadge(item.referral.status)
                                        }
                                        Text(item.organization?.name ?: "Organization", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "Referred: ${Formatters.formatDate(item.referral.referralDateMillis)}" +
                                                (item.referral.followUpDateMillis?.let { " • Follow-up: ${Formatters.formatDate(it)}" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (item.referral.notes.isNotBlank()) {
                                            Text(item.referral.notes, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Follow-Up Notes (${notes.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = noteDraft,
                                onValueChange = { noteDraft = it },
                                label = { Text("Add follow-up update...") },
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (noteDraft.isNotBlank()) {
                                        onAddNote(noteDraft) { noteDraft = "" }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.AddComment, contentDescription = "Save note")
                            }
                        }
                        notes.forEach { n ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Text(n.noteText, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${n.authorName} • ${Formatters.formatDateTime(n.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Case Audit History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(history, key = { it.id }) { h ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(h.summary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${h.actorName} • ${Formatters.formatDateTime(h.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                AnimalSafetyBanner()
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteConfirm && report != null) {
        ConfirmDangerDialog(
            title = "Delete Report ${report.reportCode}?",
            message = "This will permanently remove the sighting report, follow-up notes, case history, and any linked referrals from this device.",
            confirmText = "Delete Report",
            onConfirm = {
                showDeleteConfirm = false
                onDelete(report)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showReferDialog) {
        CreateReferralQuickDialog(
            organizations = organizations,
            onDismiss = { showReferDialog = false },
            onCreate = { orgId, followUpMillis, status, notes ->
                onCreateReferral(orgId, followUpMillis, status, notes) {
                    showReferDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReferralQuickDialog(
    organizations: List<RescueOrganizationEntity>,
    onDismiss: () -> Unit,
    onCreate: (orgId: Long, followUpMillis: Long?, status: ReferralStatus, notes: String) -> Unit
) {
    var selectedOrg by remember(organizations) { mutableStateOf(organizations.firstOrNull()) }
    var orgExpanded by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(ReferralStatus.REFERRED) }
    var followUpDays by remember { mutableStateOf("2") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Organization Referral", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (organizations.isEmpty()) {
                    Text("No rescue organizations available. Add an organization in the Organizations tab first.")
                } else {
                    ExposedDropdownMenuBox(
                        expanded = orgExpanded,
                        onExpandedChange = { orgExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedOrg?.name ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Organization") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orgExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = orgExpanded,
                            onDismissRequest = { orgExpanded = false }
                        ) {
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
                    OutlinedTextField(
                        value = followUpDays,
                        onValueChange = { followUpDays = it },
                        label = { Text("Follow-up in (days)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Referral Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Note: Creating a referral logs it locally. Contact the organization directly and never share private reporter details without authorization.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (organizations.isNotEmpty()) {
                Button(onClick = {
                    val org = selectedOrg ?: return@Button
                    val days = followUpDays.toLongOrNull()
                    val followUpMillis = days?.let { System.currentTimeMillis() + it * 86_400_000L }
                    onCreate(org.id, followUpMillis, status, notes)
                }) {
                    Text("Save Referral")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
