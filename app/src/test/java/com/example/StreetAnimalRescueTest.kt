package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.local.AnimalReportEntity
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.RescueOrganizationEntity
import com.example.data.repository.RescueRepository
import com.example.model.AnimalCondition
import com.example.model.AnimalType
import com.example.model.CaseStatus
import com.example.model.EmergencyPriority
import com.example.model.ReferralStatus
import com.example.security.PasswordHasher
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.StreetAnimalRescueTheme
import com.example.util.PdfReportGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StreetAnimalRescueTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: RescueRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = AppDatabase.createInMemory(context)
        val prefs = PreferencesManager(context)
        repository = RescueRepository(context, database, prefs)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `password hashing uses unique salt and verifies securely`() {
        val h1 = PasswordHasher.hashPassword("RescuePass#123")
        val h2 = PasswordHasher.hashPassword("RescuePass#123")
        assertNotEquals(h1.saltBase64, h2.saltBase64)
        assertNotEquals(h1.hashBase64, h2.hashBase64)
        assertTrue(PasswordHasher.verifyPassword("RescuePass#123", h1.hashBase64, h1.saltBase64))
        assertFalse(PasswordHasher.verifyPassword("WrongPass", h1.hashBase64, h1.saltBase64))
    }

    @Test
    fun `admin login and password change work with hashed credentials`() = runBlocking {
        repository.ensureInitialized()
        val failLogin = repository.login("admin", "wrong")
        assertTrue(failLogin.isFailure)

        val okLogin = repository.login(RescueRepository.DEMO_ADMIN_USERNAME, RescueRepository.DEMO_ADMIN_PASSWORD)
        assertTrue(okLogin.isSuccess)
        val admin = okLogin.getOrThrow()

        val changeResult = repository.changePassword(admin.id, RescueRepository.DEMO_ADMIN_PASSWORD, "NewSecurePass!99")
        assertTrue(changeResult.isSuccess)
        assertFalse(changeResult.getOrThrow().isDefaultDemoPassword)

        assertTrue(repository.login("admin", RescueRepository.DEMO_ADMIN_PASSWORD).isFailure)
        assertTrue(repository.login("admin", "NewSecurePass!99").isSuccess)
    }

    @Test
    fun `report CRUD referrals and dashboard stats calculate from database`() = runBlocking {
        repository.ensureInitialized()
        val orgId = repository.saveOrganization(
            RescueOrganizationEntity(
                orgCode = "TEST-ORG",
                name = "Test Animal Aid",
                contactPerson = "Sam",
                phone = "555-0188",
                email = "sam@example.org",
                address = "10 Main St",
                city = "Testville",
                website = "https://example.org",
                servicesProvided = "Rescue",
                notes = ""
            )
        ).getOrThrow()

        val created = repository.createReport(
            AnimalReportEntity(
                reportCode = "SAR-TEST-001",
                animalType = AnimalType.DOG,
                condition = AnimalCondition.INJURED,
                sightingDateMillis = System.currentTimeMillis(),
                sightingTime = "10:30",
                address = "Park Gate",
                city = "Testville",
                area = "Center",
                latitude = 31.52,
                longitude = 74.35,
                reporterName = "Ali",
                reporterContact = "555-9999",
                observation = "Injured paw near gate",
                priority = EmergencyPriority.HIGH
            ),
            actorName = "Admin"
        ).getOrThrow()

        val ref = repository.createReferral(
            reportId = created.id,
            organizationId = orgId,
            referralDateMillis = System.currentTimeMillis(),
            followUpDateMillis = System.currentTimeMillis() - 10000L, // overdue
            status = ReferralStatus.REFERRED,
            notes = "Urgent checkup",
            actorName = "Admin"
        ).getOrThrow()

        val stats = repository.dashboardStats.first()
        assertEquals(1, stats.totalReports)
        assertEquals(1, stats.injuredAnimals)
        assertEquals(1, stats.highPriorityCases)
        assertEquals(1, stats.referredCases)
        assertEquals(1, stats.overdueFollowUps)

        // Organization with active referral cannot be deleted
        val orgEntity = database.rescueOrganizationDao().getOrganizationById(orgId)!!
        assertTrue(repository.deleteOrganization(orgEntity).isFailure)

        // Update referral to Completed and verify case status sync
        repository.updateReferral(ref, ReferralStatus.COMPLETED, null, "Treated", "Admin").getOrThrow()
        val updatedReport = database.animalReportDao().getReportById(created.id)!!
        assertEquals(CaseStatus.RESOLVED, updatedReport.caseStatus)
    }

    @Test
    fun `invalid JSON backup does not delete existing records and valid backup restores`() = runBlocking {
        repository.ensureInitialized()
        repository.createReport(
            AnimalReportEntity(
                reportCode = "SAR-KEEP-01",
                animalType = AnimalType.CAT,
                condition = AnimalCondition.SICK,
                sightingDateMillis = System.currentTimeMillis(),
                sightingTime = "12:00",
                address = "Lane 5",
                city = "Metro",
                area = "East",
                reporterName = "Nadia",
                reporterContact = "555-1212",
                observation = "Sneezing kitten",
                priority = EmergencyPriority.MEDIUM
            ),
            actorName = "Admin"
        ).getOrThrow()

        val backupManager = BackupManager(context, database)
        val exportedJson = backupManager.exportToJson()
        assertTrue(exportedJson.contains("SAR-KEEP-01"))

        // Invalid backup must fail and keep existing record intact
        val invalidImport = backupManager.importFromJson("{ \"not_valid\": true }")
        assertTrue(invalidImport.isFailure)
        assertEquals(1, database.animalReportDao().getAllReportsOnce().size)

        // Clear and restore valid JSON
        repository.clearAllApplicationData().getOrThrow()
        assertEquals(0, database.animalReportDao().getAllReportsOnce().size)

        val restoreResult = backupManager.importFromJson(exportedJson)
        assertTrue(restoreResult.isSuccess)
        assertEquals(1, restoreResult.getOrThrow().reportsRestored)
        assertEquals("SAR-KEEP-01", database.animalReportDao().getAllReportsOnce().first().reportCode)
    }

    @Test
    fun `pdf generator creates valid non-empty PDF documents`() = runBlocking {
        repository.ensureInitialized()
        val report = repository.createReport(
            AnimalReportEntity(
                reportCode = "SAR-PDF-01",
                animalType = AnimalType.BIRD,
                condition = AnimalCondition.WEAK,
                sightingDateMillis = System.currentTimeMillis(),
                sightingTime = "08:00",
                address = "Garden Bench",
                city = "Metro",
                area = "South",
                reporterName = "Raza",
                reporterContact = "555-7777",
                observation = "Weak pigeon",
                priority = EmergencyPriority.LOW
            ),
            actorName = "Admin"
        ).getOrThrow()

        val pdfFile = PdfReportGenerator.generateSingleReportPdf(context, report, emptyList(), includeReporterContact = false)
        assertTrue(pdfFile.exists())
        assertTrue(pdfFile.length() > 500)
        val header = pdfFile.inputStream().bufferedReader().use { it.readLine() }
        assertTrue(header.startsWith("%PDF-"))
    }

    @Test
    fun `login screen renders and fills demo credentials on tap`() {
        var submittedUser = ""
        var submittedPass = ""
        composeRule.setContent {
            StreetAnimalRescueTheme {
                LoginScreen(
                    isBusy = false,
                    errorMessage = null,
                    onLogin = { u, p ->
                        submittedUser = u
                        submittedPass = p
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fill_demo_credentials_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(RescueRepository.DEMO_ADMIN_USERNAME, submittedUser)
        assertEquals(RescueRepository.DEMO_ADMIN_PASSWORD, submittedPass)
    }
}
