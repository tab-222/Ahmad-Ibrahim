package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.AnimalReportEntity
import com.example.model.AnimalCondition
import com.example.model.AnimalType
import com.example.model.CaseStatus
import com.example.model.EmergencyPriority
import com.example.ui.components.AnimalSafetyBanner
import com.example.ui.components.InteractiveCoordinateMapCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRescueColors
import com.example.util.Formatters
import com.example.util.ImageStorageHelper
import com.example.util.LocationCaptureResult
import com.example.util.LocationHelper
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportFormScreen(
    existingReport: AnimalReportEntity?,
    suggestedReportCode: String,
    isBusy: Boolean,
    onCompressPhoto: suspend (Uri) -> Result<String>,
    onSaveReport: (AnimalReportEntity) -> Unit,
    onBack: () -> Unit,
    onNotifyMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rescueColors = LocalRescueColors.current
    val isEditing = existingReport != null

    var reportCode by remember(existingReport, suggestedReportCode) {
        mutableStateOf(existingReport?.reportCode ?: suggestedReportCode)
    }
    var animalType by remember(existingReport) { mutableStateOf(existingReport?.animalType ?: AnimalType.DOG) }
    var condition by remember(existingReport) { mutableStateOf(existingReport?.condition ?: AnimalCondition.INJURED) }
    var priority by remember(existingReport) { mutableStateOf(existingReport?.priority ?: EmergencyPriority.MEDIUM) }
    var caseStatus by remember(existingReport) { mutableStateOf(existingReport?.caseStatus ?: CaseStatus.NEW) }
    var sightingDateMillis by remember(existingReport) {
        mutableLongStateOf(existingReport?.sightingDateMillis ?: System.currentTimeMillis())
    }
    var sightingTime by remember(existingReport) {
        mutableStateOf(existingReport?.sightingTime ?: Formatters.formatTime(System.currentTimeMillis()))
    }
    var address by remember(existingReport) { mutableStateOf(existingReport?.address ?: "") }
    var area by remember(existingReport) { mutableStateOf(existingReport?.area ?: "") }
    var city by remember(existingReport) { mutableStateOf(existingReport?.city ?: "") }
    var latText by remember(existingReport) { mutableStateOf(existingReport?.latitude?.toString() ?: "") }
    var lngText by remember(existingReport) { mutableStateOf(existingReport?.longitude?.toString() ?: "") }
    var reporterName by remember(existingReport) { mutableStateOf(existingReport?.reporterName ?: "") }
    var reporterContact by remember(existingReport) { mutableStateOf(existingReport?.reporterContact ?: "") }
    var observation by remember(existingReport) { mutableStateOf(existingReport?.observation ?: "") }
    var photoPath by remember(existingReport) { mutableStateOf(existingReport?.photoPath) }

    var formError by remember { mutableStateOf<String?>(null) }
    var isCapturingGps by remember { mutableStateOf(false) }
    var locationStatusMsg by remember { mutableStateOf<String?>(null) }
    var showGpsDisabledDialog by remember { mutableStateOf(false) }
    var showPermissionSettingsDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = onCompressPhoto(uri)
                res.onSuccess { savedPath ->
                    if (photoPath != null && photoPath != existingReport?.photoPath) {
                        ImageStorageHelper.deletePhotoIfExists(photoPath)
                    }
                    photoPath = savedPath
                    onNotifyMessage("Photo attached and compressed.")
                }.onFailure {
                    onNotifyMessage(it.message ?: "Unable to process selected photo.")
                }
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                val res = onCompressPhoto(uri)
                pendingCameraFile?.delete()
                res.onSuccess { savedPath ->
                    if (photoPath != null && photoPath != existingReport?.photoPath) {
                        ImageStorageHelper.deletePhotoIfExists(photoPath)
                    }
                    photoPath = savedPath
                    onNotifyMessage("Camera photo captured and saved locally.")
                }.onFailure {
                    onNotifyMessage(it.message ?: "Unable to save camera photo.")
                }
            }
        } else {
            pendingCameraFile?.delete()
        }
    }

    fun launchCameraCapture() {
        val (uri, file) = ImageStorageHelper.createTempCameraUri(context)
        pendingCameraUri = uri
        pendingCameraFile = file
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            onNotifyMessage("Camera permission denied. You can still choose a photo from your gallery.")
        }
    }

    fun executeGpsCapture() {
        scope.launch {
            isCapturingGps = true
            locationStatusMsg = "Capturing current GPS coordinates..."
            when (val res = LocationHelper.captureCurrentLocationOnce(context)) {
                is LocationCaptureResult.Success -> {
                    latText = String.format(java.util.Locale.US, "%.6f", res.latitude)
                    lngText = String.format(java.util.Locale.US, "%.6f", res.longitude)
                    locationStatusMsg = "GPS captured: $latText, $lngText"
                }
                LocationCaptureResult.GpsDisabled -> {
                    locationStatusMsg = "GPS is disabled on this device. Enable GPS or enter address manually."
                    showGpsDisabledDialog = true
                }
                LocationCaptureResult.PermissionRequired -> {
                    locationStatusMsg = "Location permission is required to capture GPS coordinates."
                }
                is LocationCaptureResult.Unavailable -> {
                    locationStatusMsg = res.reason
                }
            }
            isCapturingGps = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            executeGpsCapture()
        } else {
            locationStatusMsg = "Location permission denied. Enter address or coordinates manually."
            showPermissionSettingsDialog = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (isEditing) "Edit Report $reportCode" else "New Animal Report")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                AnimalSafetyBanner()
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Unique Report ID", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = reportCode,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Animal Classification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        Text("Animal Type", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimalType.entries.forEach { type ->
                                FilterChip(
                                    selected = animalType == type,
                                    onClick = { animalType = type },
                                    label = { Text(type.displayName) }
                                )
                            }
                        }

                        Text("Condition", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimalCondition.entries.forEach { cond ->
                                FilterChip(
                                    selected = condition == cond,
                                    onClick = { condition = cond },
                                    label = { Text(cond.displayName) }
                                )
                            }
                        }

                        Text("Emergency Priority", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EmergencyPriority.entries.forEach { p ->
                                FilterChip(
                                    selected = priority == p,
                                    onClick = { priority = p },
                                    label = { Text(p.displayName) }
                                )
                            }
                        }

                        Text("Sighting Date & Time", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(Formatters.formatDate(sightingDateMillis))
                            }
                            OutlinedButton(
                                onClick = {
                                    val cal = Calendar.getInstance()
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            sightingTime = String.format(java.util.Locale.US, "%02d:%02d", h, m)
                                        },
                                        cal.get(Calendar.HOUR_OF_DAY),
                                        cal.get(Calendar.MINUTE),
                                        true
                                    ).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(sightingTime)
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
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Location & GPS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Location is captured only when you press the button below. You can also type address or coordinates manually.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                if (LocationHelper.hasLocationPermission(context)) {
                                    executeGpsCapture()
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        )
                                    )
                                }
                            },
                            enabled = !isCapturingGps,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("capture_gps_button")
                        ) {
                            if (isCapturingGps) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Capturing GPS...")
                            } else {
                                Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Capture Current GPS Location")
                            }
                        }

                        locationStatusMsg?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = latText,
                                onValueChange = { latText = it },
                                label = { Text("Latitude") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = lngText,
                                onValueChange = { lngText = it },
                                label = { Text("Longitude") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Street / Landmark Address *") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_address_input")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = area,
                                onValueChange = { area = it },
                                label = { Text("Area / Neighborhood") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = { Text("City *") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_city_input")
                            )
                        }

                        val parsedLat = latText.toDoubleOrNull()
                        val parsedLng = lngText.toDoubleOrNull()
                        InteractiveCoordinateMapCard(
                            latitude = parsedLat,
                            longitude = parsedLng,
                            addressLabel = listOf(address, area, city).filter { it.isNotBlank() }.joinToString(", "),
                            onOpenInMaps = {
                                val launched = if (parsedLat != null && parsedLng != null) {
                                    LocationHelper.openCoordinatesInMaps(context, parsedLat, parsedLng, reportCode)
                                } else {
                                    LocationHelper.openAddressInMaps(context, address, city)
                                }
                                if (!launched) {
                                    onNotifyMessage("No map application available on this device.")
                                }
                            }
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Animal Photograph", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val existingFile = photoPath?.let { File(it) }?.takeIf { it.exists() }
                        if (existingFile != null) {
                            AsyncImage(
                                model = existingFile,
                                contentDescription = "Selected animal photograph",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) launchCameraCapture()
                                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (existingFile == null) "Camera" else "Retake", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (existingFile == null) "Gallery" else "Replace", maxLines = 1)
                            }
                            if (existingFile != null) {
                                IconButton(
                                    onClick = {
                                        if (photoPath != existingReport?.photoPath) {
                                            ImageStorageHelper.deletePhotoIfExists(photoPath)
                                        }
                                        photoPath = null
                                    }
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Remove photograph",
                                        tint = rescueColors.emergency
                                    )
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
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Observation & Reporter Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = observation,
                            onValueChange = { observation = it },
                            label = { Text("Detailed Observation *") },
                            placeholder = { Text("Describe visible injuries, behavior, exact spot, safety hazards...") },
                            minLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_observation_input")
                        )
                        OutlinedTextField(
                            value = reporterName,
                            onValueChange = { reporterName = it },
                            label = { Text("Reporter Name (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = reporterContact,
                            onValueChange = { reporterContact = it },
                            label = { Text("Reporter Contact Number (Protected)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Privacy note: Reporter contact numbers are masked in summary views and excluded from public exports unless explicitly permitted.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (formError != null) {
                item {
                    Surface(
                        color = rescueColors.emergencyContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formError ?: "",
                            color = rescueColors.emergency,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        val parsedLat = latText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                        val parsedLng = lngText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                        when {
                            address.isBlank() && city.isBlank() -> {
                                formError = "Please enter a street address or city where the animal was sighted."
                            }
                            latText.isNotBlank() && (parsedLat == null || parsedLat < -90.0 || parsedLat > 90.0) -> {
                                formError = "Latitude must be a valid number between -90 and 90."
                            }
                            lngText.isNotBlank() && (parsedLng == null || parsedLng < -180.0 || parsedLng > 180.0) -> {
                                formError = "Longitude must be a valid number between -180 and 180."
                            }
                            observation.isBlank() -> {
                                formError = "Please enter an observation describing the animal's condition or situation."
                            }
                            else -> {
                                formError = null
                                onSaveReport(
                                    AnimalReportEntity(
                                        id = existingReport?.id ?: 0L,
                                        reportCode = reportCode,
                                        animalType = animalType,
                                        condition = condition,
                                        sightingDateMillis = sightingDateMillis,
                                        sightingTime = sightingTime,
                                        address = address.trim(),
                                        city = city.trim(),
                                        area = area.trim(),
                                        latitude = parsedLat,
                                        longitude = parsedLng,
                                        reporterName = reporterName.trim(),
                                        reporterContact = reporterContact.trim(),
                                        observation = observation.trim(),
                                        priority = priority,
                                        caseStatus = caseStatus,
                                        photoPath = photoPath,
                                        createdAt = existingReport?.createdAt ?: System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_report_button")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isEditing) "Update Sighting Report" else "Save Sighting Report")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = sightingDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { sightingDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showGpsDisabledDialog) {
        AlertDialog(
            onDismissRequest = { showGpsDisabledDialog = false },
            title = { Text("GPS is Disabled") },
            text = { Text("Device location services are turned off. Enable GPS in Location Settings or enter the address manually.") },
            confirmButton = {
                Button(onClick = {
                    showGpsDisabledDialog = false
                    LocationHelper.openLocationSettings(context)
                }) { Text("Open Location Settings") }
            },
            dismissButton = {
                TextButton(onClick = { showGpsDisabledDialog = false }) { Text("Enter Manually") }
            }
        )
    }

    if (showPermissionSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionSettingsDialog = false },
            title = { Text("Location Permission Needed") },
            text = { Text("Location permission was denied. If permanently denied, you can grant it in App Settings, or enter the address manually.") },
            confirmButton = {
                Button(onClick = {
                    showPermissionSettingsDialog = false
                    LocationHelper.openAppSettings(context)
                }) { Text("Open App Settings") }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionSettingsDialog = false }) { Text("Enter Manually") }
            }
        )
    }
}
