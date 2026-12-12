package com.example.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.AnimalReportEntity
import com.example.data.local.AppDatabase
import com.example.data.local.CaseHistoryEntity
import com.example.data.local.FollowUpNoteEntity
import com.example.data.local.ReferralEntity
import com.example.data.local.RescueOrganizationEntity
import com.example.model.AnimalCondition
import com.example.model.AnimalType
import com.example.model.CaseStatus
import com.example.model.EmergencyPriority
import com.example.model.ReferralStatus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class RescueBackupBundle(
    val appId: String = "street_animal_rescue",
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val reports: List<BackupReport> = emptyList(),
    val organizations: List<BackupOrganization> = emptyList(),
    val referrals: List<BackupReferral> = emptyList(),
    val caseHistory: List<BackupCaseHistory> = emptyList(),
    val followUpNotes: List<BackupFollowUpNote> = emptyList()
)

@Serializable
data class BackupReport(
    val reportCode: String,
    val animalType: String,
    val condition: String,
    val sightingDateMillis: Long,
    val sightingTime: String,
    val address: String,
    val city: String,
    val area: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val reporterName: String,
    val reporterContact: String,
    val observation: String,
    val priority: String,
    val caseStatus: String,
    val photoPath: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupOrganization(
    val orgCode: String,
    val name: String,
    val contactPerson: String,
    val phone: String,
    val email: String,
    val address: String,
    val city: String,
    val website: String,
    val servicesProvided: String,
    val notes: String,
    val isDemoRecord: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupReferral(
    val referralCode: String,
    val reportCode: String,
    val organizationCode: String,
    val referralDateMillis: Long,
    val followUpDateMillis: Long? = null,
    val status: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupCaseHistory(
    val reportCode: String,
    val eventType: String,
    val summary: String,
    val actorName: String,
    val createdAt: Long
)

@Serializable
data class BackupFollowUpNote(
    val reportCode: String,
    val noteText: String,
    val authorName: String,
    val createdAt: Long
)

data class RestoreSummary(
    val reportsRestored: Int,
    val organizationsRestored: Int,
    val referralsRestored: Int
)

class BackupManager(
    private val context: Context,
    private val database: AppDatabase
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = false
        encodeDefaults = true
    }

    suspend fun exportToJson(): String {
        val reports = database.animalReportDao().getAllReportsOnce()
        val orgs = database.rescueOrganizationDao().getAllOrganizationsOnce()
        val referrals = database.referralDao().getAllReferralsOnce()
        val history = database.caseHistoryDao().getAllHistoryOnce()
        val notes = database.followUpNoteDao().getAllNotesOnce()

        val reportCodeById = reports.associate { it.id to it.reportCode }
        val orgCodeById = orgs.associate { it.id to it.orgCode }

        val bundle = RescueBackupBundle(
            exportedAtMillis = System.currentTimeMillis(),
            reports = reports.map {
                BackupReport(
                    reportCode = it.reportCode,
                    animalType = it.animalType.name,
                    condition = it.condition.name,
                    sightingDateMillis = it.sightingDateMillis,
                    sightingTime = it.sightingTime,
                    address = it.address,
                    city = it.city,
                    area = it.area,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    reporterName = it.reporterName,
                    reporterContact = it.reporterContact,
                    observation = it.observation,
                    priority = it.priority.name,
                    caseStatus = it.caseStatus.name,
                    photoPath = it.photoPath,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt
                )
            },
            organizations = orgs.map {
                BackupOrganization(
                    orgCode = it.orgCode,
                    name = it.name,
                    contactPerson = it.contactPerson,
                    phone = it.phone,
                    email = it.email,
                    address = it.address,
                    city = it.city,
                    website = it.website,
                    servicesProvided = it.servicesProvided,
                    notes = it.notes,
                    isDemoRecord = it.isDemoRecord,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt
                )
            },
            referrals = referrals.mapNotNull { ref ->
                val rCode = reportCodeById[ref.reportId] ?: return@mapNotNull null
                val oCode = orgCodeById[ref.organizationId] ?: return@mapNotNull null
                BackupReferral(
                    referralCode = ref.referralCode,
                    reportCode = rCode,
                    organizationCode = oCode,
                    referralDateMillis = ref.referralDateMillis,
                    followUpDateMillis = ref.followUpDateMillis,
                    status = ref.status.name,
                    notes = ref.notes,
                    createdAt = ref.createdAt,
                    updatedAt = ref.updatedAt
                )
            },
            caseHistory = history.mapNotNull { h ->
                val rCode = reportCodeById[h.reportId] ?: return@mapNotNull null
                BackupCaseHistory(
                    reportCode = rCode,
                    eventType = h.eventType,
                    summary = h.summary,
                    actorName = h.actorName,
                    createdAt = h.createdAt
                )
            },
            followUpNotes = notes.mapNotNull { n ->
                val rCode = reportCodeById[n.reportId] ?: return@mapNotNull null
                BackupFollowUpNote(
                    reportCode = rCode,
                    noteText = n.noteText,
                    authorName = n.authorName,
                    createdAt = n.createdAt
                )
            }
        )
        return json.encodeToString(bundle)
    }

    fun validateBundle(rawJson: String): Result<RescueBackupBundle> {
        if (rawJson.isBlank()) {
            return Result.failure(IllegalArgumentException("Backup file is empty."))
        }
        val bundle = try {
            json.decodeFromString<RescueBackupBundle>(rawJson)
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("Invalid JSON backup format: ${e.localizedMessage ?: "Malformed data"}"))
        }

        if (bundle.appId != "street_animal_rescue") {
            return Result.failure(IllegalArgumentException("Backup file does not belong to Street Animal Rescue."))
        }
        if (bundle.schemaVersion != 1) {
            return Result.failure(IllegalArgumentException("Unsupported backup version: ${bundle.schemaVersion}."))
        }

        val reportCodes = mutableSetOf<String>()
        for (report in bundle.reports) {
            if (report.reportCode.isBlank()) {
                return Result.failure(IllegalArgumentException("Backup contains a report with a blank Report ID."))
            }
            if (!reportCodes.add(report.reportCode)) {
                return Result.failure(IllegalArgumentException("Duplicate Report ID in backup: ${report.reportCode}."))
            }
            if (runCatching { AnimalType.valueOf(report.animalType) }.isFailure) {
                return Result.failure(IllegalArgumentException("Invalid animal type '${report.animalType}' in ${report.reportCode}."))
            }
            if (runCatching { AnimalCondition.valueOf(report.condition) }.isFailure) {
                return Result.failure(IllegalArgumentException("Invalid animal condition '${report.condition}' in ${report.reportCode}."))
            }
            if (runCatching { EmergencyPriority.valueOf(report.priority) }.isFailure) {
                return Result.failure(IllegalArgumentException("Invalid priority '${report.priority}' in ${report.reportCode}."))
            }
            if (runCatching { CaseStatus.valueOf(report.caseStatus) }.isFailure) {
                return Result.failure(IllegalArgumentException("Invalid case status '${report.caseStatus}' in ${report.reportCode}."))
            }
        }

        val orgCodes = mutableSetOf<String>()
        for (org in bundle.organizations) {
            if (org.orgCode.isBlank() || org.name.isBlank()) {
                return Result.failure(IllegalArgumentException("Backup contains an organization with missing code or name."))
            }
            if (!orgCodes.add(org.orgCode)) {
                return Result.failure(IllegalArgumentException("Duplicate Organization code in backup: ${org.orgCode}."))
            }
        }

        val refCodes = mutableSetOf<String>()
        for (ref in bundle.referrals) {
            if (ref.referralCode.isBlank()) {
                return Result.failure(IllegalArgumentException("Backup contains a referral with a blank Referral ID."))
            }
            if (!refCodes.add(ref.referralCode)) {
                return Result.failure(IllegalArgumentException("Duplicate Referral ID in backup: ${ref.referralCode}."))
            }
            if (ref.reportCode !in reportCodes) {
                return Result.failure(IllegalArgumentException("Referral ${ref.referralCode} references missing report ${ref.reportCode}."))
            }
            if (ref.organizationCode !in orgCodes) {
                return Result.failure(IllegalArgumentException("Referral ${ref.referralCode} references missing organization ${ref.organizationCode}."))
            }
            if (runCatching { ReferralStatus.valueOf(ref.status) }.isFailure) {
                return Result.failure(IllegalArgumentException("Invalid referral status '${ref.status}' in ${ref.referralCode}."))
            }
        }

        for (hist in bundle.caseHistory) {
            if (hist.reportCode !in reportCodes) {
                return Result.failure(IllegalArgumentException("Case history references missing report ${hist.reportCode}."))
            }
        }
        for (note in bundle.followUpNotes) {
            if (note.reportCode !in reportCodes) {
                return Result.failure(IllegalArgumentException("Follow-up note references missing report ${note.reportCode}."))
            }
        }

        return Result.success(bundle)
    }

    suspend fun importFromJson(rawJson: String): Result<RestoreSummary> {
        // Validate strictly BEFORE clearing or modifying any existing database rows
        val validation = validateBundle(rawJson)
        val bundle = validation.getOrElse { return Result.failure(it) }

        val photosDir = File(context.filesDir, "report_photos").canonicalFile

        return try {
            database.withTransaction {
                database.followUpNoteDao().deleteAllNotes()
                database.caseHistoryDao().deleteAllHistory()
                database.referralDao().deleteAllReferrals()
                database.animalReportDao().deleteAllReports()
                database.rescueOrganizationDao().deleteAllOrganizations()

                val orgIdMap = mutableMapOf<String, Long>()
                for (org in bundle.organizations) {
                    val insertedId = database.rescueOrganizationDao().insertOrganization(
                        RescueOrganizationEntity(
                            orgCode = org.orgCode,
                            name = org.name,
                            contactPerson = org.contactPerson,
                            phone = org.phone,
                            email = org.email,
                            address = org.address,
                            city = org.city,
                            website = org.website,
                            servicesProvided = org.servicesProvided,
                            notes = org.notes,
                            isDemoRecord = org.isDemoRecord,
                            createdAt = org.createdAt,
                            updatedAt = org.updatedAt
                        )
                    )
                    orgIdMap[org.orgCode] = insertedId
                }

                val reportIdMap = mutableMapOf<String, Long>()
                for (report in bundle.reports) {
                    val safePhotoPath = sanitizeLocalPhotoPath(report.photoPath, photosDir)
                    val insertedId = database.animalReportDao().insertReport(
                        AnimalReportEntity(
                            reportCode = report.reportCode,
                            animalType = AnimalType.valueOf(report.animalType),
                            condition = AnimalCondition.valueOf(report.condition),
                            sightingDateMillis = report.sightingDateMillis,
                            sightingTime = report.sightingTime,
                            address = report.address,
                            city = report.city,
                            area = report.area,
                            latitude = report.latitude,
                            longitude = report.longitude,
                            reporterName = report.reporterName,
                            reporterContact = report.reporterContact,
                            observation = report.observation,
                            priority = EmergencyPriority.valueOf(report.priority),
                            caseStatus = CaseStatus.valueOf(report.caseStatus),
                            photoPath = safePhotoPath,
                            createdAt = report.createdAt,
                            updatedAt = report.updatedAt
                        )
                    )
                    reportIdMap[report.reportCode] = insertedId
                }

                for (ref in bundle.referrals) {
                    val reportId = reportIdMap[ref.reportCode] ?: continue
                    val orgId = orgIdMap[ref.organizationCode] ?: continue
                    database.referralDao().insertReferral(
                        ReferralEntity(
                            referralCode = ref.referralCode,
                            reportId = reportId,
                            organizationId = orgId,
                            referralDateMillis = ref.referralDateMillis,
                            followUpDateMillis = ref.followUpDateMillis,
                            status = ReferralStatus.valueOf(ref.status),
                            notes = ref.notes,
                            createdAt = ref.createdAt,
                            updatedAt = ref.updatedAt
                        )
                    )
                }

                for (hist in bundle.caseHistory) {
                    val reportId = reportIdMap[hist.reportCode] ?: continue
                    database.caseHistoryDao().insertHistory(
                        CaseHistoryEntity(
                            reportId = reportId,
                            eventType = hist.eventType,
                            summary = hist.summary,
                            actorName = hist.actorName,
                            createdAt = hist.createdAt
                        )
                    )
                }

                for (note in bundle.followUpNotes) {
                    val reportId = reportIdMap[note.reportCode] ?: continue
                    database.followUpNoteDao().insertNote(
                        FollowUpNoteEntity(
                            reportId = reportId,
                            noteText = note.noteText,
                            authorName = note.authorName,
                            createdAt = note.createdAt
                        )
                    )
                }
            }

            Result.success(
                RestoreSummary(
                    reportsRestored = bundle.reports.size,
                    organizationsRestored = bundle.organizations.size,
                    referralsRestored = bundle.referrals.size
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Restore failed safely without losing existing data: ${e.localizedMessage}"))
        }
    }

    private fun sanitizeLocalPhotoPath(path: String?, allowedDir: File): String? {
        if (path.isNullOrBlank()) return null
        return try {
            val candidate = File(path).canonicalFile
            val basePrefix = allowedDir.path + File.separator
            if (candidate.path.startsWith(basePrefix) && candidate.exists()) {
                candidate.path
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
