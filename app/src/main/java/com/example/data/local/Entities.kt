package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.AnimalCondition
import com.example.model.AnimalType
import com.example.model.CaseStatus
import com.example.model.EmergencyPriority
import com.example.model.ReferralStatus

@Entity(
    tableName = "admins",
    indices = [Index(value = ["username"], unique = true)]
)
data class AdminEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val displayName: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String = "Local Demo Admin",
    val isDefaultDemoPassword: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "animal_reports",
    indices = [Index(value = ["reportCode"], unique = true)]
)
data class AnimalReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reportCode: String,
    val animalType: AnimalType,
    val condition: AnimalCondition,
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
    val priority: EmergencyPriority,
    val caseStatus: CaseStatus = CaseStatus.NEW,
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "rescue_organizations",
    indices = [Index(value = ["orgCode"], unique = true)]
)
data class RescueOrganizationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "referrals",
    indices = [
        Index(value = ["referralCode"], unique = true),
        Index(value = ["reportId"]),
        Index(value = ["organizationId"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = AnimalReportEntity::class,
            parentColumns = ["id"],
            childColumns = ["reportId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RescueOrganizationEntity::class,
            parentColumns = ["id"],
            childColumns = ["organizationId"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class ReferralEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val referralCode: String,
    val reportId: Long,
    val organizationId: Long,
    val referralDateMillis: Long,
    val followUpDateMillis: Long? = null,
    val status: ReferralStatus = ReferralStatus.REFERRED,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "case_history",
    indices = [Index(value = ["reportId"])],
    foreignKeys = [
        ForeignKey(
            entity = AnimalReportEntity::class,
            parentColumns = ["id"],
            childColumns = ["reportId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class CaseHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reportId: Long,
    val eventType: String,
    val summary: String,
    val actorName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "follow_up_notes",
    indices = [Index(value = ["reportId"])],
    foreignKeys = [
        ForeignKey(
            entity = AnimalReportEntity::class,
            parentColumns = ["id"],
            childColumns = ["reportId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class FollowUpNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reportId: Long,
    val noteText: String,
    val authorName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val themeMode: String = "SYSTEM",
    val languageCode: String = "en",
    val notificationsEnabled: Boolean = true,
    val notifyNewReport: Boolean = true,
    val notifyFollowUp: Boolean = true,
    val notifyHighPriority: Boolean = true,
    val notifyReferralStatus: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
