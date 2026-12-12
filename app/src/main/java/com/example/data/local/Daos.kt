package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.TypeConverter
import androidx.room.Update
import com.example.model.AnimalCondition
import com.example.model.AnimalType
import com.example.model.CaseStatus
import com.example.model.EmergencyPriority
import com.example.model.ReferralStatus
import kotlinx.coroutines.flow.Flow

class RescueTypeConverters {
    @TypeConverter fun fromAnimalType(value: AnimalType): String = value.name
    @TypeConverter fun toAnimalType(value: String): AnimalType = AnimalType.valueOf(value)

    @TypeConverter fun fromAnimalCondition(value: AnimalCondition): String = value.name
    @TypeConverter fun toAnimalCondition(value: String): AnimalCondition = AnimalCondition.valueOf(value)

    @TypeConverter fun fromEmergencyPriority(value: EmergencyPriority): String = value.name
    @TypeConverter fun toEmergencyPriority(value: String): EmergencyPriority = EmergencyPriority.valueOf(value)

    @TypeConverter fun fromCaseStatus(value: CaseStatus): String = value.name
    @TypeConverter fun toCaseStatus(value: String): CaseStatus = CaseStatus.valueOf(value)

    @TypeConverter fun fromReferralStatus(value: ReferralStatus): String = value.name
    @TypeConverter fun toReferralStatus(value: String): ReferralStatus = ReferralStatus.valueOf(value)
}

data class ReferralWithDetails(
    @Embedded val referral: ReferralEntity,
    @Relation(parentColumn = "reportId", entityColumn = "id")
    val report: AnimalReportEntity?,
    @Relation(parentColumn = "organizationId", entityColumn = "id")
    val organization: RescueOrganizationEntity?
)

@Dao
interface AdminDao {
    @Query("SELECT * FROM admins WHERE username = :username LIMIT 1")
    suspend fun getByUsername(username: String): AdminEntity?

    @Query("SELECT * FROM admins WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AdminEntity?

    @Query("SELECT COUNT(*) FROM admins")
    suspend fun countAdmins(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAdmin(admin: AdminEntity): Long

    @Update
    suspend fun updateAdmin(admin: AdminEntity)
}

@Dao
interface AnimalReportDao {
    @Query("SELECT * FROM animal_reports ORDER BY createdAt DESC")
    fun observeAllReports(): Flow<List<AnimalReportEntity>>

    @Query("SELECT * FROM animal_reports ORDER BY createdAt DESC")
    suspend fun getAllReportsOnce(): List<AnimalReportEntity>

    @Query("SELECT * FROM animal_reports WHERE id = :id LIMIT 1")
    fun observeReportById(id: Long): Flow<AnimalReportEntity?>

    @Query("SELECT * FROM animal_reports WHERE id = :id LIMIT 1")
    suspend fun getReportById(id: Long): AnimalReportEntity?

    @Query("SELECT * FROM animal_reports WHERE reportCode = :code LIMIT 1")
    suspend fun getReportByCode(code: String): AnimalReportEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReport(report: AnimalReportEntity): Long

    @Update
    suspend fun updateReport(report: AnimalReportEntity)

    @Delete
    suspend fun deleteReport(report: AnimalReportEntity)

    @Query("DELETE FROM animal_reports")
    suspend fun deleteAllReports()
}

@Dao
interface RescueOrganizationDao {
    @Query("SELECT * FROM rescue_organizations ORDER BY name ASC")
    fun observeAllOrganizations(): Flow<List<RescueOrganizationEntity>>

    @Query("SELECT * FROM rescue_organizations ORDER BY name ASC")
    suspend fun getAllOrganizationsOnce(): List<RescueOrganizationEntity>

    @Query("SELECT * FROM rescue_organizations WHERE id = :id LIMIT 1")
    suspend fun getOrganizationById(id: Long): RescueOrganizationEntity?

    @Query("SELECT COUNT(*) FROM rescue_organizations")
    suspend fun countOrganizations(): Int

    @Query("SELECT COUNT(*) FROM referrals WHERE organizationId = :orgId")
    suspend fun countReferralsForOrganization(orgId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOrganization(org: RescueOrganizationEntity): Long

    @Update
    suspend fun updateOrganization(org: RescueOrganizationEntity)

    @Delete
    suspend fun deleteOrganization(org: RescueOrganizationEntity)

    @Query("DELETE FROM rescue_organizations")
    suspend fun deleteAllOrganizations()
}

@Dao
interface ReferralDao {
    @androidx.room.Transaction
    @Query("SELECT * FROM referrals ORDER BY referralDateMillis DESC, id DESC")
    fun observeAllReferralsWithDetails(): Flow<List<ReferralWithDetails>>

    @androidx.room.Transaction
    @Query("SELECT * FROM referrals WHERE reportId = :reportId ORDER BY referralDateMillis DESC")
    fun observeReferralsForReport(reportId: Long): Flow<List<ReferralWithDetails>>

    @Query("SELECT * FROM referrals ORDER BY referralDateMillis DESC")
    suspend fun getAllReferralsOnce(): List<ReferralEntity>

    @Query("SELECT * FROM referrals WHERE id = :id LIMIT 1")
    suspend fun getReferralById(id: Long): ReferralEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReferral(referral: ReferralEntity): Long

    @Update
    suspend fun updateReferral(referral: ReferralEntity)

    @Delete
    suspend fun deleteReferral(referral: ReferralEntity)

    @Query("DELETE FROM referrals")
    suspend fun deleteAllReferrals()
}

@Dao
interface CaseHistoryDao {
    @Query("SELECT * FROM case_history WHERE reportId = :reportId ORDER BY createdAt DESC, id DESC")
    fun observeHistoryForReport(reportId: Long): Flow<List<CaseHistoryEntity>>

    @Query("SELECT * FROM case_history ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecentActivity(limit: Int = 10): Flow<List<CaseHistoryEntity>>

    @Query("SELECT * FROM case_history ORDER BY createdAt ASC")
    suspend fun getAllHistoryOnce(): List<CaseHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: CaseHistoryEntity): Long

    @Query("DELETE FROM case_history")
    suspend fun deleteAllHistory()
}

@Dao
interface FollowUpNoteDao {
    @Query("SELECT * FROM follow_up_notes WHERE reportId = :reportId ORDER BY createdAt DESC, id DESC")
    fun observeNotesForReport(reportId: Long): Flow<List<FollowUpNoteEntity>>

    @Query("SELECT * FROM follow_up_notes ORDER BY createdAt ASC")
    suspend fun getAllNotesOnce(): List<FollowUpNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: FollowUpNoteEntity): Long

    @Query("DELETE FROM follow_up_notes")
    suspend fun deleteAllNotes()
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsOnce(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)
}
