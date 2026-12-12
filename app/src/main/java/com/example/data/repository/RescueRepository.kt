package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.backup.BackupManager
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
import com.example.model.AnimalCondition
import com.example.model.AnimalType
import com.example.model.AppLanguage
import com.example.model.CaseStatus
import com.example.model.DashboardStats
import com.example.model.EmergencyPriority
import com.example.model.ReferralStatus
import com.example.model.ThemeMode
import com.example.security.PasswordHasher
import com.example.util.ImageStorageHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class RescueRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val preferencesManager: PreferencesManager
) {
    private val backupManager = BackupManager(context, database)

    val preferences: Flow<UserPreferences> = preferencesManager.preferences
    val allReports: Flow<List<AnimalReportEntity>> = database.animalReportDao().observeAllReports()
    val allOrganizations: Flow<List<RescueOrganizationEntity>> = database.rescueOrganizationDao().observeAllOrganizations()
    val allReferrals: Flow<List<ReferralWithDetails>> = database.referralDao().observeAllReferralsWithDetails()
    val recentActivity: Flow<List<CaseHistoryEntity>> = database.caseHistoryDao().observeRecentActivity(12)

    val dashboardStats: Flow<DashboardStats> = combine(allReports, allReferrals) { reports, referrals ->
        val now = System.currentTimeMillis()
        val openStatuses = setOf(CaseStatus.NEW, CaseStatus.OPEN, CaseStatus.UNDER_REVIEW, CaseStatus.REFERRED, CaseStatus.IN_PROGRESS)
        val overdueCount = referrals.count { item ->
            val followUp = item.referral.followUpDateMillis
            followUp != null && followUp < now &&
                item.referral.status != ReferralStatus.COMPLETED &&
                item.referral.status != ReferralStatus.REJECTED
        }
        DashboardStats(
            totalReports = reports.size,
            openCases = reports.count { it.caseStatus in openStatuses },
            injuredAnimals = reports.count { it.condition == AnimalCondition.INJURED },
            sickAnimals = reports.count { it.condition == AnimalCondition.SICK },
            highPriorityCases = reports.count {
                (it.priority == EmergencyPriority.HIGH || it.priority == EmergencyPriority.CRITICAL) &&
                    it.caseStatus != CaseStatus.RESOLVED && it.caseStatus != CaseStatus.CLOSED
            },
            referredCases = reports.count { it.caseStatus == CaseStatus.REFERRED },
            inProgressCases = reports.count { it.caseStatus == CaseStatus.IN_PROGRESS },
            completedCases = reports.count { it.caseStatus == CaseStatus.RESOLVED || it.caseStatus == CaseStatus.CLOSED },
            overdueFollowUps = overdueCount,
            animalTypeCounts = AnimalType.entries.associateWith { type -> reports.count { it.animalType == type } },
            caseStatusCounts = CaseStatus.entries.associateWith { status -> reports.count { it.caseStatus == status } }
        )
    }

    suspend fun ensureInitialized() {
        val adminDao = database.adminDao()
        if (adminDao.countAdmins() == 0) {
            val hashed = PasswordHasher.hashPassword(DEMO_ADMIN_PASSWORD)
            adminDao.insertAdmin(
                AdminEntity(
                    username = DEMO_ADMIN_USERNAME,
                    displayName = "Rescue Coordinator (Demo)",
                    passwordHash = hashed.hashBase64,
                    passwordSalt = hashed.saltBase64,
                    role = "Local Offline Demo Admin",
                    isDefaultDemoPassword = true
                )
            )
        }

        val orgDao = database.rescueOrganizationDao()
        if (orgDao.countOrganizations() == 0) {
            orgDao.insertOrganization(
                RescueOrganizationEntity(
                    orgCode = "DEMO-ORG-01",
                    name = "Paws Haven Shelter (Fictional Demo)",
                    contactPerson = "Demo Coordinator",
                    phone = "555-0101",
                    email = "demo-shelter@example.org",
                    address = "100 Sample Sanctuary Way",
                    city = "Demo City",
                    website = "https://example.org",
                    servicesProvided = "Emergency First Aid, Dog & Cat Shelter, Adoption",
                    notes = "Fictional demo organization record for testing referrals offline.",
                    isDemoRecord = true
                )
            )
            orgDao.insertOrganization(
                RescueOrganizationEntity(
                    orgCode = "DEMO-ORG-02",
                    name = "City Stray Vet Clinic (Fictional Demo)",
                    contactPerson = "Dr. Demo Vet",
                    phone = "555-0142",
                    email = "demo-clinic@example.org",
                    address = "250 Sample Clinic Road",
                    city = "Demo City",
                    website = "https://example.org",
                    servicesProvided = "Trauma Surgery, Vaccination, Large Animal & Bird Care",
                    notes = "Fictional demo clinic record. Replace with verified local rescue contacts.",
                    isDemoRecord = true
                )
            )
        }
    }

    suspend fun getActiveAdmin(adminId: Long?): AdminEntity? {
        if (adminId == null) return null
        return database.adminDao().getById(adminId)
    }

    suspend fun login(username: String, password: String): Result<AdminEntity> {
        ensureInitialized()
        val trimmed = username.trim()
        if (trimmed.isEmpty() || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter both username and password."))
        }
        val admin = database.adminDao().getByUsername(trimmed)
            ?: return Result.failure(IllegalArgumentException("Invalid username or password."))
        if (!PasswordHasher.verifyPassword(password, admin.passwordHash, admin.passwordSalt)) {
            return Result.failure(IllegalArgumentException("Invalid username or password."))
        }
        preferencesManager.setActiveAdminId(admin.id)
        return Result.success(admin)
    }

    suspend fun logout() {
        preferencesManager.setActiveAdminId(null)
    }

    suspend fun changePassword(
        adminId: Long,
        currentPassword: String,
        newPassword: String
    ): Result<AdminEntity> {
        if (newPassword.length < 8) {
            return Result.failure(IllegalArgumentException("New password must be at least 8 characters long."))
        }
        val admin = database.adminDao().getById(adminId)
            ?: return Result.failure(IllegalStateException("Admin session not found."))
        if (!PasswordHasher.verifyPassword(currentPassword, admin.passwordHash, admin.passwordSalt)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        val newHash = PasswordHasher.hashPassword(newPassword)
        val updated = admin.copy(
            passwordHash = newHash.hashBase64,
            passwordSalt = newHash.saltBase64,
            isDefaultDemoPassword = false,
            updatedAt = System.currentTimeMillis()
        )
        database.adminDao().updateAdmin(updated)
        return Result.success(updated)
    }

    fun observeReport(reportId: Long): Flow<AnimalReportEntity?> = database.animalReportDao().observeReportById(reportId)
    fun observeHistoryForReport(reportId: Long): Flow<List<CaseHistoryEntity>> = database.caseHistoryDao().observeHistoryForReport(reportId)
    fun observeNotesForReport(reportId: Long): Flow<List<FollowUpNoteEntity>> = database.followUpNoteDao().observeNotesForReport(reportId)
    fun observeReferralsForReport(reportId: Long): Flow<List<ReferralWithDetails>> = database.referralDao().observeReferralsForReport(reportId)

    suspend fun generateUniqueReportCode(): String {
        val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        repeat(10) {
            val suffix = UUID.randomUUID().toString().replace("-", "").take(4).uppercase(Locale.US)
            val code = "SAR-$datePart-$suffix"
            if (database.animalReportDao().getReportByCode(code) == null) return code
        }
        return "SAR-$datePart-${System.currentTimeMillis() % 100000}"
    }

    suspend fun createReport(report: AnimalReportEntity, actorName: String): Result<AnimalReportEntity> {
        return runCatching {
            val code = report.reportCode.ifBlank { generateUniqueReportCode() }
            val toInsert = report.copy(
                reportCode = code,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            database.withTransaction {
                val id = database.animalReportDao().insertReport(toInsert)
                database.caseHistoryDao().insertHistory(
                    CaseHistoryEntity(
                        reportId = id,
                        eventType = "CREATED",
                        summary = "Sighting report $code created (${toInsert.animalType.displayName}, ${toInsert.condition.displayName}, Priority: ${toInsert.priority.displayName}).",
                        actorName = actorName
                    )
                )
                toInsert.copy(id = id)
            }
        }
    }

    suspend fun updateReport(report: AnimalReportEntity, actorName: String): Result<Unit> {
        return runCatching {
            val updated = report.copy(updatedAt = System.currentTimeMillis())
            database.withTransaction {
                database.animalReportDao().updateReport(updated)
                database.caseHistoryDao().insertHistory(
                    CaseHistoryEntity(
                        reportId = updated.id,
                        eventType = "UPDATED",
                        summary = "Report details updated (${updated.animalType.displayName}, ${updated.condition.displayName}, Priority: ${updated.priority.displayName}).",
                        actorName = actorName
                    )
                )
            }
        }
    }

    suspend fun updateCaseStatus(reportId: Long, newStatus: CaseStatus, actorName: String): Result<Unit> {
        return runCatching {
            val existing = database.animalReportDao().getReportById(reportId)
                ?: throw IllegalArgumentException("Report not found.")
            if (existing.caseStatus == newStatus) return@runCatching
            val updated = existing.copy(caseStatus = newStatus, updatedAt = System.currentTimeMillis())
            database.withTransaction {
                database.animalReportDao().updateReport(updated)
                database.caseHistoryDao().insertHistory(
                    CaseHistoryEntity(
                        reportId = reportId,
                        eventType = "STATUS_CHANGE",
                        summary = "Case status changed from ${existing.caseStatus.displayName} to ${newStatus.displayName}.",
                        actorName = actorName
                    )
                )
            }
        }
    }

    suspend fun addFollowUpNote(reportId: Long, noteText: String, actorName: String): Result<Unit> {
        return runCatching {
            val trimmed = noteText.trim()
            require(trimmed.isNotEmpty()) { "Note cannot be empty." }
            database.withTransaction {
                database.followUpNoteDao().insertNote(
                    FollowUpNoteEntity(
                        reportId = reportId,
                        noteText = trimmed,
                        authorName = actorName
                    )
                )
                database.caseHistoryDao().insertHistory(
                    CaseHistoryEntity(
                        reportId = reportId,
                        eventType = "NOTE",
                        summary = "Follow-up note added: ${trimmed.take(80)}",
                        actorName = actorName
                    )
                )
            }
        }
    }

    suspend fun deleteReport(report: AnimalReportEntity): Result<Unit> {
        return runCatching {
            ImageStorageHelper.deletePhotoIfExists(report.photoPath)
            database.animalReportDao().deleteReport(report)
        }
    }

    suspend fun saveOrganization(org: RescueOrganizationEntity): Result<Long> {
        return runCatching {
            val code = org.orgCode.ifBlank {
                "ORG-${UUID.randomUUID().toString().take(5).uppercase(Locale.US)}"
            }
            if (org.id == 0L) {
                database.rescueOrganizationDao().insertOrganization(
                    org.copy(orgCode = code, createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
                )
            } else {
                database.rescueOrganizationDao().updateOrganization(
                    org.copy(orgCode = code, updatedAt = System.currentTimeMillis())
                )
                org.id
            }
        }
    }

    suspend fun deleteOrganization(org: RescueOrganizationEntity): Result<Unit> {
        val refCount = database.rescueOrganizationDao().countReferralsForOrganization(org.id)
        if (refCount > 0) {
            return Result.failure(
                IllegalStateException("Cannot delete '${org.name}' because $refCount referral(s) are linked to it.")
            )
        }
        return runCatching { database.rescueOrganizationDao().deleteOrganization(org) }
    }

    suspend fun createReferral(
        reportId: Long,
        organizationId: Long,
        referralDateMillis: Long,
        followUpDateMillis: Long?,
        status: ReferralStatus,
        notes: String,
        actorName: String
    ): Result<ReferralEntity> {
        return runCatching {
            val report = database.animalReportDao().getReportById(reportId)
                ?: throw IllegalArgumentException("Selected report not found.")
            val org = database.rescueOrganizationDao().getOrganizationById(organizationId)
                ?: throw IllegalArgumentException("Selected organization not found.")
            val code = "REF-${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}-${UUID.randomUUID().toString().take(4).uppercase(Locale.US)}"

            val entity = ReferralEntity(
                referralCode = code,
                reportId = reportId,
                organizationId = organizationId,
                referralDateMillis = referralDateMillis,
                followUpDateMillis = followUpDateMillis,
                status = status,
                notes = notes.trim()
            )
            database.withTransaction {
                val id = database.referralDao().insertReferral(entity)
                val targetCaseStatus = when (status) {
                    ReferralStatus.REFERRED, ReferralStatus.ACCEPTED -> CaseStatus.REFERRED
                    ReferralStatus.IN_PROGRESS -> CaseStatus.IN_PROGRESS
                    ReferralStatus.COMPLETED -> CaseStatus.RESOLVED
                    else -> report.caseStatus
                }
                if (targetCaseStatus != report.caseStatus) {
                    database.animalReportDao().updateReport(
                        report.copy(caseStatus = targetCaseStatus, updatedAt = System.currentTimeMillis())
                    )
                }
                database.caseHistoryDao().insertHistory(
                    CaseHistoryEntity(
                        reportId = reportId,
                        eventType = "REFERRAL_CREATED",
                        summary = "Referred to ${org.name} ($code) with status ${status.displayName}.",
                        actorName = actorName
                    )
                )
                entity.copy(id = id)
            }
        }
    }

    suspend fun updateReferral(
        referral: ReferralEntity,
        newStatus: ReferralStatus,
        followUpDateMillis: Long?,
        notes: String,
        actorName: String
    ): Result<Unit> {
        return runCatching {
            val updated = referral.copy(
                status = newStatus,
                followUpDateMillis = followUpDateMillis,
                notes = notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
            database.withTransaction {
                database.referralDao().updateReferral(updated)
                val report = database.animalReportDao().getReportById(referral.reportId)
                if (report != null) {
                    val syncedStatus = when (newStatus) {
                        ReferralStatus.REFERRED, ReferralStatus.ACCEPTED -> CaseStatus.REFERRED
                        ReferralStatus.IN_PROGRESS -> CaseStatus.IN_PROGRESS
                        ReferralStatus.COMPLETED -> CaseStatus.RESOLVED
                        else -> report.caseStatus
                    }
                    if (syncedStatus != report.caseStatus) {
                        database.animalReportDao().updateReport(
                            report.copy(caseStatus = syncedStatus, updatedAt = System.currentTimeMillis())
                        )
                    }
                }
                database.caseHistoryDao().insertHistory(
                    CaseHistoryEntity(
                        reportId = referral.reportId,
                        eventType = "REFERRAL_UPDATED",
                        summary = "Referral ${referral.referralCode} updated to ${newStatus.displayName}.",
                        actorName = actorName
                    )
                )
            }
        }
    }

    suspend fun deleteReferral(referral: ReferralEntity, actorName: String): Result<Unit> {
        return runCatching {
            database.withTransaction {
                database.referralDao().deleteReferral(referral)
                database.caseHistoryDao().insertHistory(
                    CaseHistoryEntity(
                        reportId = referral.reportId,
                        eventType = "REFERRAL_DELETED",
                        summary = "Referral ${referral.referralCode} removed.",
                        actorName = actorName
                    )
                )
            }
        }
    }

    suspend fun loadSampleDemoCases(actorName: String): Result<Int> {
        return runCatching {
            ensureInitialized()
            val orgs = database.rescueOrganizationDao().getAllOrganizationsOnce()
            val firstOrg = orgs.firstOrNull()
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L

            val samples = listOf(
                AnimalReportEntity(
                    reportCode = "DEMO-SAR-001",
                    animalType = AnimalType.DOG,
                    condition = AnimalCondition.INJURED,
                    sightingDateMillis = now - dayMs,
                    sightingTime = "09:15",
                    address = "Near Oak Market Intersection (Fictional Sample)",
                    city = "Demo City",
                    area = "North District",
                    latitude = 31.5204,
                    longitude = 74.3587,
                    reporterName = "Sample Citizen",
                    reporterContact = "555-0191",
                    observation = "Fictional demo case: Limping front right paw, alert but frightened.",
                    priority = EmergencyPriority.HIGH,
                    caseStatus = CaseStatus.REFERRED
                ),
                AnimalReportEntity(
                    reportCode = "DEMO-SAR-002",
                    animalType = AnimalType.CAT,
                    condition = AnimalCondition.SICK,
                    sightingDateMillis = now - 2 * dayMs,
                    sightingTime = "14:40",
                    address = "42 Elm Courtyard (Fictional Sample)",
                    city = "Demo City",
                    area = "Central Park",
                    latitude = 31.5497,
                    longitude = 74.3436,
                    reporterName = "Sample Volunteer",
                    reporterContact = "555-0192",
                    observation = "Fictional demo case: Lethargic kitten with eye discharge.",
                    priority = EmergencyPriority.CRITICAL,
                    caseStatus = CaseStatus.IN_PROGRESS
                ),
                AnimalReportEntity(
                    reportCode = "DEMO-SAR-003",
                    animalType = AnimalType.BIRD,
                    condition = AnimalCondition.WEAK,
                    sightingDateMillis = now - 4 * dayMs,
                    sightingTime = "07:30",
                    address = "Riverwalk Bench 4 (Fictional Sample)",
                    city = "Demo City",
                    area = "West Bank",
                    reporterName = "Sample Walker",
                    reporterContact = "555-0193",
                    observation = "Fictional demo case: Unable to fly, resting safely in shaded box.",
                    priority = EmergencyPriority.MEDIUM,
                    caseStatus = CaseStatus.RESOLVED
                )
            )

            var insertedCount = 0
            database.withTransaction {
                for (sample in samples) {
                    if (database.animalReportDao().getReportByCode(sample.reportCode) == null) {
                        val id = database.animalReportDao().insertReport(sample)
                        database.caseHistoryDao().insertHistory(
                            CaseHistoryEntity(
                                reportId = id,
                                eventType = "DEMO_SEEDED",
                                summary = "Fictional demo report ${sample.reportCode} loaded for testing.",
                                actorName = actorName
                            )
                        )
                        if (sample.caseStatus == CaseStatus.REFERRED && firstOrg != null) {
                            database.referralDao().insertReferral(
                                ReferralEntity(
                                    referralCode = "DEMO-REF-001",
                                    reportId = id,
                                    organizationId = firstOrg.id,
                                    referralDateMillis = now - dayMs,
                                    followUpDateMillis = now - 3_600_000L, // overdue sample for testing alert
                                    status = ReferralStatus.REFERRED,
                                    notes = "Fictional demo referral awaiting clinic confirmation."
                                )
                            )
                        }
                        insertedCount++
                    }
                }
            }
            insertedCount
        }
    }

    suspend fun exportBackupJson(): String = backupManager.exportToJson()
    suspend fun importBackupJson(rawJson: String): Result<RestoreSummary> = backupManager.importFromJson(rawJson)

    suspend fun clearAllApplicationData(): Result<Unit> {
        return runCatching {
            database.withTransaction {
                database.followUpNoteDao().deleteAllNotes()
                database.caseHistoryDao().deleteAllHistory()
                database.referralDao().deleteAllReferrals()
                database.animalReportDao().deleteAllReports()
                database.rescueOrganizationDao().deleteAllOrganizations()
            }
            ImageStorageHelper.clearAllStoredPhotos(context)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) = preferencesManager.setThemeMode(mode)
    suspend fun setLanguage(language: AppLanguage) = preferencesManager.setLanguage(language)
    suspend fun setNotificationsEnabled(enabled: Boolean) = preferencesManager.setNotificationsEnabled(enabled)
    suspend fun setNotificationChannelToggle(
        newReport: Boolean? = null,
        followUp: Boolean? = null,
        highPriority: Boolean? = null,
        referralStatus: Boolean? = null
    ) = preferencesManager.setNotificationChannelToggle(newReport, followUp, highPriority, referralStatus)

    companion object {
        const val DEMO_ADMIN_USERNAME = "admin"
        const val DEMO_ADMIN_PASSWORD = "RescueAdmin@2026"
    }
}
