package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.RestoreSummary
import com.example.data.local.AdminEntity
import com.example.data.local.AnimalReportEntity
import com.example.data.local.AppDatabase
import com.example.data.local.CaseHistoryEntity
import com.example.data.local.FollowUpNoteEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.ReferralEntity
import com.example.data.local.ReferralWithDetails
import com.example.data.local.RescueOrganizationEntity
import com.example.data.local.UserPreferences
import com.example.data.repository.RescueRepository
import com.example.model.AppLanguage
import com.example.model.CaseStatus
import com.example.model.DashboardStats
import com.example.model.EmergencyPriority
import com.example.model.ReferralStatus
import com.example.model.ThemeMode
import com.example.util.ImageStorageHelper
import com.example.util.NotificationHelper
import com.example.util.PdfReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed class AuthUiState {
    data object Loading : AuthUiState()
    data object LoggedOut : AuthUiState()
    data class Authenticated(val admin: AdminEntity) : AuthUiState()
}

data class PdfPreviewData(
    val title: String,
    val file: File
)

class RescueViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val database = AppDatabase.create(context)
    private val preferencesManager = PreferencesManager(context)
    val repository = RescueRepository(context, database, preferencesManager)

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Loading)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _pdfPreview = MutableStateFlow<PdfPreviewData?>(null)
    val pdfPreview: StateFlow<PdfPreviewData?> = _pdfPreview.asStateFlow()

    val preferences: StateFlow<UserPreferences> = repository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    val dashboardStats: StateFlow<DashboardStats> = repository.dashboardStats.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardStats()
    )

    val reports: StateFlow<List<AnimalReportEntity>> = repository.allReports.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val organizations: StateFlow<List<RescueOrganizationEntity>> = repository.allOrganizations.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val referrals: StateFlow<List<ReferralWithDetails>> = repository.allReferrals.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentActivity: StateFlow<List<CaseHistoryEntity>> = repository.recentActivity.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        NotificationHelper.ensureChannel(context)
        viewModelScope.launch {
            repository.ensureInitialized()
            val prefs = repository.preferences.first()
            val admin = repository.getActiveAdmin(prefs.activeAdminId)
            _authState.value = if (admin != null) {
                AuthUiState.Authenticated(admin)
            } else {
                AuthUiState.LoggedOut
            }
        }
    }

    private fun currentActorName(): String {
        return (_authState.value as? AuthUiState.Authenticated)?.admin?.displayName ?: "Admin"
    }

    fun emitMessage(message: String) {
        viewModelScope.launch { _snackbarEvents.emit(message) }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _authError.value = null
            val result = repository.login(username, password)
            _isBusy.value = false
            result.onSuccess { admin ->
                _authState.value = AuthUiState.Authenticated(admin)
                checkOverdueFollowUpsNotification()
            }.onFailure { err ->
                _authError.value = err.message ?: "Login failed."
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _authState.value = AuthUiState.LoggedOut
            emitMessage("Signed out of admin session.")
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, onSuccess: () -> Unit) {
        val admin = (_authState.value as? AuthUiState.Authenticated)?.admin ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.changePassword(admin.id, currentPassword, newPassword)
            _isBusy.value = false
            result.onSuccess { updated ->
                _authState.value = AuthUiState.Authenticated(updated)
                emitMessage("Admin password updated securely.")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.message ?: "Unable to update password.")
            }
        }
    }

    fun observeReport(reportId: Long): Flow<AnimalReportEntity?> = repository.observeReport(reportId)
    fun observeHistory(reportId: Long): Flow<List<CaseHistoryEntity>> = repository.observeHistoryForReport(reportId)
    fun observeNotes(reportId: Long): Flow<List<FollowUpNoteEntity>> = repository.observeNotesForReport(reportId)
    fun observeReferralsForReport(reportId: Long): Flow<List<ReferralWithDetails>> = repository.observeReferralsForReport(reportId)

    fun saveReport(
        existingId: Long,
        existingCode: String?,
        report: AnimalReportEntity,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val actor = currentActorName()
            if (existingId == 0L) {
                val res = repository.createReport(report, actor)
                _isBusy.value = false
                res.onSuccess { saved ->
                    NotificationHelper.notifyNewReport(
                        context = context,
                        prefs = preferences.value,
                        reportCode = saved.reportCode,
                        animalType = saved.animalType.displayName,
                        priority = saved.priority
                    )
                    emitMessage("Report ${saved.reportCode} saved offline.")
                    onSaved(saved.id)
                }.onFailure { err ->
                    emitMessage(err.message ?: "Failed to save report.")
                }
            } else {
                val res = repository.updateReport(
                    report.copy(id = existingId, reportCode = existingCode ?: report.reportCode),
                    actor
                )
                _isBusy.value = false
                res.onSuccess {
                    emitMessage("Report ${existingCode ?: report.reportCode} updated.")
                    onSaved(existingId)
                }.onFailure { err ->
                    emitMessage(err.message ?: "Failed to update report.")
                }
            }
        }
    }

    fun updateCaseStatus(reportId: Long, newStatus: CaseStatus) {
        viewModelScope.launch {
            val res = repository.updateCaseStatus(reportId, newStatus, currentActorName())
            res.onSuccess { emitMessage("Case status updated to ${newStatus.displayName}.") }
                .onFailure { emitMessage(it.message ?: "Unable to update status.") }
        }
    }

    fun addFollowUpNote(reportId: Long, noteText: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val res = repository.addFollowUpNote(reportId, noteText, currentActorName())
            res.onSuccess {
                emitMessage("Follow-up note added.")
                onDone()
            }.onFailure { emitMessage(it.message ?: "Failed to add note.") }
        }
    }

    fun deleteReport(report: AnimalReportEntity, onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteReport(report)
            res.onSuccess {
                emitMessage("Report ${report.reportCode} deleted.")
                onDeleted()
            }.onFailure { emitMessage(it.message ?: "Failed to delete report.") }
        }
    }

    fun saveOrganization(org: RescueOrganizationEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            val res = repository.saveOrganization(org)
            res.onSuccess {
                emitMessage("Organization '${org.name}' saved.")
                onDone()
            }.onFailure { emitMessage(it.message ?: "Failed to save organization.") }
        }
    }

    fun deleteOrganization(org: RescueOrganizationEntity) {
        viewModelScope.launch {
            val res = repository.deleteOrganization(org)
            res.onSuccess { emitMessage("Organization '${org.name}' deleted.") }
                .onFailure { emitMessage(it.message ?: "Cannot delete organization.") }
        }
    }

    fun createReferral(
        reportId: Long,
        organizationId: Long,
        referralDateMillis: Long,
        followUpDateMillis: Long?,
        status: ReferralStatus,
        notes: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.createReferral(
                reportId = reportId,
                organizationId = organizationId,
                referralDateMillis = referralDateMillis,
                followUpDateMillis = followUpDateMillis,
                status = status,
                notes = notes,
                actorName = currentActorName()
            )
            res.onSuccess { created ->
                val orgName = organizations.value.firstOrNull { it.id == organizationId }?.name ?: "Organization"
                NotificationHelper.notifyReferralStatusUpdated(
                    context = context,
                    prefs = preferences.value,
                    referralCode = created.referralCode,
                    orgName = orgName,
                    status = status
                )
                emitMessage("Referral ${created.referralCode} created.")
                onDone()
            }.onFailure { emitMessage(it.message ?: "Failed to create referral.") }
        }
    }

    fun updateReferral(
        referral: ReferralEntity,
        orgName: String,
        newStatus: ReferralStatus,
        followUpDateMillis: Long?,
        notes: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.updateReferral(
                referral = referral,
                newStatus = newStatus,
                followUpDateMillis = followUpDateMillis,
                notes = notes,
                actorName = currentActorName()
            )
            res.onSuccess {
                NotificationHelper.notifyReferralStatusUpdated(
                    context = context,
                    prefs = preferences.value,
                    referralCode = referral.referralCode,
                    orgName = orgName,
                    status = newStatus
                )
                emitMessage("Referral ${referral.referralCode} updated.")
                onDone()
            }.onFailure { emitMessage(it.message ?: "Failed to update referral.") }
        }
    }

    fun deleteReferral(referral: ReferralEntity) {
        viewModelScope.launch {
            val res = repository.deleteReferral(referral, currentActorName())
            res.onSuccess { emitMessage("Referral ${referral.referralCode} deleted.") }
                .onFailure { emitMessage(it.message ?: "Failed to delete referral.") }
        }
    }

    fun loadSampleDemoCases() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.loadSampleDemoCases(currentActorName())
            _isBusy.value = false
            res.onSuccess { count ->
                emitMessage(
                    if (count > 0) "Loaded $count fictional demo cases for testing."
                    else "Fictional demo cases are already loaded."
                )
            }.onFailure { emitMessage(it.message ?: "Unable to load demo cases.") }
        }
    }

    suspend fun compressPickedPhoto(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        ImageStorageHelper.compressAndSaveImage(context, uri)
    }

    fun generateSingleReportPdf(
        report: AnimalReportEntity,
        reportReferrals: List<ReferralWithDetails>,
        includeReporterContact: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val file = withContext(Dispatchers.IO) {
                PdfReportGenerator.generateSingleReportPdf(context, report, reportReferrals, includeReporterContact)
            }
            _isBusy.value = false
            _pdfPreview.value = PdfPreviewData("Report ${report.reportCode}", file)
        }
    }

    fun generateAllCasesPdf() {
        viewModelScope.launch {
            _isBusy.value = true
            val file = withContext(Dispatchers.IO) {
                PdfReportGenerator.generateAllCasesPdf(context, reports.value)
            }
            _isBusy.value = false
            _pdfPreview.value = PdfPreviewData("Complete Case Report", file)
        }
    }

    fun generateReferralsPdf() {
        viewModelScope.launch {
            _isBusy.value = true
            val file = withContext(Dispatchers.IO) {
                PdfReportGenerator.generateReferralsPdf(context, referrals.value)
            }
            _isBusy.value = false
            _pdfPreview.value = PdfPreviewData("Referrals Report", file)
        }
    }

    fun generateOrganizationsPdf() {
        viewModelScope.launch {
            _isBusy.value = true
            val file = withContext(Dispatchers.IO) {
                PdfReportGenerator.generateOrganizationsPdf(context, organizations.value)
            }
            _isBusy.value = false
            _pdfPreview.value = PdfPreviewData("Rescue Organizations Directory", file)
        }
    }

    fun generateMonthlySummaryPdf() {
        viewModelScope.launch {
            _isBusy.value = true
            val file = withContext(Dispatchers.IO) {
                PdfReportGenerator.generateMonthlySummaryPdf(context, dashboardStats.value, reports.value)
            }
            _isBusy.value = false
            _pdfPreview.value = PdfPreviewData("Monthly Summary Report", file)
        }
    }

    fun dismissPdfPreview() {
        _pdfPreview.value = null
    }

    fun savePdfToUri(sourceFile: File, targetUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                context.contentResolver.openOutputStream(targetUri)?.use { output ->
                    sourceFile.inputStream().use { input -> input.copyTo(output) }
                } ?: throw IllegalStateException("Could not open destination file.")
            }
            result.onSuccess { emitMessage("PDF saved successfully.") }
                .onFailure { emitMessage("Failed to save PDF: ${it.localizedMessage}") }
        }
    }

    fun exportBackupToUri(targetUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackupJson()
                    context.contentResolver.openOutputStream(targetUri)?.use { output ->
                        output.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Unable to write to chosen file.")
                }
            }
            _isBusy.value = false
            res.onSuccess { emitMessage("JSON backup exported successfully.") }
                .onFailure { emitMessage("Backup export failed: ${it.localizedMessage}") }
        }
    }

    fun importBackupFromUri(sourceUri: Uri, onComplete: (Result<RestoreSummary>) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = withContext(Dispatchers.IO) {
                val raw = runCatching {
                    context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Unable to read selected file.")
                }.getOrElse { return@withContext Result.failure<RestoreSummary>(it) }
                repository.importBackupJson(raw)
            }
            _isBusy.value = false
            res.onSuccess { summary ->
                emitMessage(
                    "Backup restored: ${summary.reportsRestored} reports, ${summary.organizationsRestored} organizations, ${summary.referralsRestored} referrals."
                )
            }.onFailure { err ->
                emitMessage(err.message ?: "Invalid backup file. Existing records preserved.")
            }
            onComplete(res)
        }
    }

    fun clearAllApplicationData() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.clearAllApplicationData()
            _isBusy.value = false
            res.onSuccess { emitMessage("All reports, referrals, and organizations cleared.") }
                .onFailure { emitMessage("Failed to clear data: ${it.localizedMessage}") }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun setNotificationToggle(
        newReport: Boolean? = null,
        followUp: Boolean? = null,
        highPriority: Boolean? = null,
        referralStatus: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.setNotificationChannelToggle(newReport, followUp, highPriority, referralStatus)
        }
    }

    fun checkOverdueFollowUpsNotification() {
        val overdue = dashboardStats.value.overdueFollowUps
        if (overdue > 0) {
            NotificationHelper.notifyOverdueFollowUps(context, preferences.value, overdue)
        }
    }
}
