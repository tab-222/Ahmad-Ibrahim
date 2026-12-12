package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.RescueOrganizationEntity
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRescueColors
import com.example.util.LocationHelper

@Composable
fun OrganizationsScreen(
    organizations: List<RescueOrganizationEntity>,
    onSaveOrganization: (RescueOrganizationEntity, () -> Unit) -> Unit,
    onDeleteOrganization: (RescueOrganizationEntity) -> Unit,
    onExportPdf: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rescueColors = LocalRescueColors.current
    var searchQuery by remember { mutableStateOf("") }
    var editingOrg by remember { mutableStateOf<RescueOrganizationEntity?>(null) }
    var showCreateForm by remember { mutableStateOf(false) }
    var viewingOrg by remember { mutableStateOf<RescueOrganizationEntity?>(null) }
    var deletingOrg by remember { mutableStateOf<RescueOrganizationEntity?>(null) }

    val filtered = remember(organizations, searchQuery) {
        val q = searchQuery.trim().lowercase()
        organizations.filter { org ->
            q.isEmpty() ||
                org.name.lowercase().contains(q) ||
                org.city.lowercase().contains(q) ||
                org.servicesProvided.lowercase().contains(q) ||
                org.contactPerson.lowercase().contains(q) ||
                org.orgCode.lowercase().contains(q)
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
                        text = "Rescue Organizations",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${filtered.size} organization(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onExportPdf) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export organizations PDF")
                    }
                    Button(
                        onClick = { showCreateForm = true },
                        modifier = Modifier.testTag("add_organization_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name, city, services...") },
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
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Rescue Organizations Found",
                        subtitle = "Add verified local veterinary clinics, shelters, or animal welfare NGOs.",
                        actionLabel = "Add Organization",
                        onAction = { showCreateForm = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { org ->
                    Card(
                        onClick = { viewingOrg = org },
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
                                    text = org.orgCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (org.isDemoRecord) {
                                    Surface(
                                        color = rescueColors.warningContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "FICTIONAL DEMO RECORD",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = rescueColors.warning,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = org.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${org.contactPerson} • ${org.city}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (org.servicesProvided.isNotBlank()) {
                                Text(
                                    text = org.servicesProvided,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        if (!LocationHelper.openPhoneDialer(context, org.phone)) {
                                            onNotifyMessage("Unable to open phone dialer.")
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Call", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (!LocationHelper.openAddressInMaps(context, org.address, org.city)) {
                                            onNotifyMessage("No map application available.")
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Map", maxLines = 1)
                                }
                                IconButton(onClick = { editingOrg = org }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit organization")
                                }
                                IconButton(onClick = { deletingOrg = org }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete organization", tint = rescueColors.emergency)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateForm || editingOrg != null) {
        OrganizationFormDialog(
            existing = editingOrg,
            onDismiss = {
                showCreateForm = false
                editingOrg = null
            },
            onSave = { org ->
                onSaveOrganization(org) {
                    showCreateForm = false
                    editingOrg = null
                }
            }
        )
    }

    viewingOrg?.let { org ->
        AlertDialog(
            onDismissRequest = { viewingOrg = null },
            title = { Text(org.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (org.isDemoRecord) {
                        Text(
                            text = "Fictional Demo Record — Replace with real local organization details before field operations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = rescueColors.warning,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text("Code: ${org.orgCode}", fontFamily = JetBrainsMonoFamily)
                    Text("Contact Person: ${org.contactPerson}")
                    Text("Phone: ${org.phone}")
                    Text("Email: ${org.email}")
                    Text("Address: ${org.address}, ${org.city}")
                    Text("Services: ${org.servicesProvided}")
                    if (org.website.isNotBlank()) Text("Website: ${org.website}")
                    if (org.notes.isNotBlank()) Text("Notes: ${org.notes}")
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (org.website.isNotBlank()) {
                        TextButton(onClick = {
                            if (!LocationHelper.openSafeWebsite(context, org.website)) {
                                onNotifyMessage("Invalid website URL or no browser installed.")
                            }
                        }) {
                            Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Website")
                        }
                    }
                    Button(onClick = { viewingOrg = null }) { Text("Close") }
                }
            }
        )
    }

    deletingOrg?.let { org ->
        ConfirmDangerDialog(
            title = "Delete ${org.name}?",
            message = "This removes the organization from your directory. Organizations with linked referrals cannot be deleted.",
            confirmText = "Delete",
            onConfirm = {
                onDeleteOrganization(org)
                deletingOrg = null
            },
            onDismiss = { deletingOrg = null }
        )
    }
}

@Composable
private fun OrganizationFormDialog(
    existing: RescueOrganizationEntity?,
    onDismiss: () -> Unit,
    onSave: (RescueOrganizationEntity) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var contactPerson by remember(existing) { mutableStateOf(existing?.contactPerson ?: "") }
    var phone by remember(existing) { mutableStateOf(existing?.phone ?: "") }
    var email by remember(existing) { mutableStateOf(existing?.email ?: "") }
    var address by remember(existing) { mutableStateOf(existing?.address ?: "") }
    var city by remember(existing) { mutableStateOf(existing?.city ?: "") }
    var website by remember(existing) { mutableStateOf(existing?.website ?: "") }
    var services by remember(existing) { mutableStateOf(existing?.servicesProvided ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Rescue Organization" else "Edit Organization", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Organization Name *") }, singleLine = true)
                OutlinedTextField(value = contactPerson, onValueChange = { contactPerson = it }, label = { Text("Contact Person *") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number *") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, singleLine = true)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Full Address *") })
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City *") }, singleLine = true)
                OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website URL") }, singleLine = true)
                OutlinedTextField(value = services, onValueChange = { services = it }, label = { Text("Services Provided") })
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Additional Notes") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank() || phone.isBlank() || city.isBlank()) {
                    error = "Organization name, phone number, and city are required."
                } else {
                    onSave(
                        RescueOrganizationEntity(
                            id = existing?.id ?: 0L,
                            orgCode = existing?.orgCode ?: "",
                            name = name.trim(),
                            contactPerson = contactPerson.trim(),
                            phone = phone.trim(),
                            email = email.trim(),
                            address = address.trim(),
                            city = city.trim(),
                            website = website.trim(),
                            servicesProvided = services.trim(),
                            notes = notes.trim(),
                            isDemoRecord = false,
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
