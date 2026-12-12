package com.example.ui.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.LocalAppStrings
import com.example.ui.components.PdfPreviewDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.OrganizationsScreen
import com.example.ui.screens.ReferralsScreen
import com.example.ui.screens.ReportDetailScreen
import com.example.ui.screens.ReportFormScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.stringsFor
import com.example.ui.theme.StreetAnimalRescueTheme
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.RescueViewModel
import com.example.util.PdfReportGenerator
import kotlinx.serialization.Serializable
import java.io.File

@Serializable data object DashboardRoute
@Serializable data object ReportsRoute
@Serializable data object ReferralsRoute
@Serializable data object OrganizationsRoute
@Serializable data object SettingsRoute
@Serializable data class ReportFormRoute(val reportId: Long = 0L)
@Serializable data class ReportDetailRoute(val reportId: Long)

private data class TopNavItem(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
fun StreetAnimalRescueApp(viewModel: RescueViewModel) {
    val context = LocalContext.current
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val organizations by viewModel.organizations.collectAsStateWithLifecycle()
    val referrals by viewModel.referrals.collectAsStateWithLifecycle()
    val recentActivity by viewModel.recentActivity.collectAsStateWithLifecycle()
    val pdfPreview by viewModel.pdfPreview.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val appStrings = remember(prefs.language) { stringsFor(prefs.language) }

    StreetAnimalRescueTheme(themeMode = prefs.themeMode) {
        CompositionLocalProvider(LocalAppStrings provides appStrings) {
            when (val auth = authState) {
                AuthUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                AuthUiState.LoggedOut -> {
                    LoginScreen(
                        isBusy = isBusy,
                        errorMessage = authError,
                        onLogin = { u, p -> viewModel.login(u, p) }
                    )
                }
                is AuthUiState.Authenticated -> {
                    AuthenticatedShell(
                        viewModel = viewModel,
                        admin = auth.admin,
                        snackbarHostState = snackbarHostState,
                        stats = stats,
                        reports = reports,
                        organizations = organizations,
                        referrals = referrals,
                        recentActivity = recentActivity,
                        isBusy = isBusy
                    )

                    var pendingPdfToSave by remember { mutableStateOf<File?>(null) }
                    val savePdfLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.CreateDocument("application/pdf")
                    ) { uri: Uri? ->
                        val file = pendingPdfToSave
                        if (uri != null && file != null) {
                            viewModel.savePdfToUri(file, uri)
                        }
                        pendingPdfToSave = null
                    }

                    pdfPreview?.let { preview ->
                        PdfPreviewDialog(
                            title = preview.title,
                            pdfFile = preview.file,
                            onDismiss = { viewModel.dismissPdfPreview() },
                            onSave = {
                                pendingPdfToSave = preview.file
                                savePdfLauncher.launch("${preview.file.nameWithoutExtension}.pdf")
                            },
                            onShare = {
                                PdfReportGenerator.sharePdf(context, preview.file, preview.title)
                            },
                            onPrint = {
                                PdfReportGenerator.printPdf(context, preview.file, preview.title)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    viewModel: RescueViewModel,
    admin: com.example.data.local.AdminEntity,
    snackbarHostState: SnackbarHostState,
    stats: com.example.model.DashboardStats,
    reports: List<com.example.data.local.AnimalReportEntity>,
    organizations: List<com.example.data.local.RescueOrganizationEntity>,
    referrals: List<com.example.data.local.ReferralWithDetails>,
    recentActivity: List<com.example.data.local.CaseHistoryEntity>,
    isBusy: Boolean
) {
    val strings = LocalAppStrings.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    var highPriorityFilterTrigger by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(uri) { }
        }
    }

    val topNavItems = remember(strings) {
        listOf(
            TopNavItem(DashboardRoute, strings.navDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
            TopNavItem(ReportsRoute, strings.navReports, Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment, "nav_reports"),
            TopNavItem(ReferralsRoute, strings.navReferrals, Icons.Filled.Send, Icons.Outlined.Send, "nav_referrals"),
            TopNavItem(OrganizationsRoute, strings.navOrganizations, Icons.Filled.Business, Icons.Outlined.Business, "nav_organizations"),
            TopNavItem(SettingsRoute, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    val isTopLevel = currentDestination?.let { dest ->
        dest.hasRoute<DashboardRoute>() ||
            dest.hasRoute<ReportsRoute>() ||
            dest.hasRoute<ReferralsRoute>() ||
            dest.hasRoute<OrganizationsRoute>() ||
            dest.hasRoute<SettingsRoute>()
    } ?: true

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (isTopLevel && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        topNavItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (isTopLevel) {
                    ExtendedFloatingActionButton(
                        onClick = { navController.navigate(ReportFormRoute(0L)) },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text(strings.newReport) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_new_report")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        topNavItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = DashboardRoute,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<DashboardRoute> {
                        DashboardScreen(
                            adminName = admin.displayName,
                            stats = stats,
                            reports = reports,
                            recentActivity = recentActivity,
                            onNewReport = { navController.navigate(ReportFormRoute(0L)) },
                            onOpenReport = { id -> navController.navigate(ReportDetailRoute(id)) },
                            onOpenReportsTab = { highPriorityOnly ->
                                highPriorityFilterTrigger = highPriorityOnly
                                navigateTopLevel(ReportsRoute)
                            },
                            onOpenReferralsTab = { navigateTopLevel(ReferralsRoute) },
                            onExportMonthlyPdf = { viewModel.generateMonthlySummaryPdf() },
                            onLoadSampleDemoCases = { viewModel.loadSampleDemoCases() }
                        )
                    }

                    composable<ReportsRoute> {
                        ReportsScreen(
                            reports = reports,
                            initialHighPriorityOnly = highPriorityFilterTrigger,
                            onConsumeInitialFilter = { highPriorityFilterTrigger = false },
                            onOpenReport = { id -> navController.navigate(ReportDetailRoute(id)) },
                            onNewReport = { navController.navigate(ReportFormRoute(0L)) },
                            onExportAllPdf = { viewModel.generateAllCasesPdf() }
                        )
                    }

                    composable<ReferralsRoute> {
                        ReferralsScreen(
                            referrals = referrals,
                            reports = reports,
                            organizations = organizations,
                            onCreateReferral = { rId, oId, rDate, fDate, status, notes, onDone ->
                                viewModel.createReferral(rId, oId, rDate, fDate, status, notes, onDone)
                            },
                            onUpdateReferral = { ref, orgName, status, fDate, notes, onDone ->
                                viewModel.updateReferral(ref, orgName, status, fDate, notes, onDone)
                            },
                            onDeleteReferral = { ref -> viewModel.deleteReferral(ref) },
                            onOpenReport = { id -> navController.navigate(ReportDetailRoute(id)) },
                            onExportPdf = { viewModel.generateReferralsPdf() }
                        )
                    }

                    composable<OrganizationsRoute> {
                        OrganizationsScreen(
                            organizations = organizations,
                            onSaveOrganization = { org, onDone -> viewModel.saveOrganization(org, onDone) },
                            onDeleteOrganization = { org -> viewModel.deleteOrganization(org) },
                            onExportPdf = { viewModel.generateOrganizationsPdf() },
                            onNotifyMessage = { msg -> viewModel.emitMessage(msg) }
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            admin = admin,
                            prefs = prefs,
                            stats = stats,
                            orgCount = organizations.size,
                            referralCount = referrals.size,
                            onThemeChange = { viewModel.setThemeMode(it) },
                            onLanguageChange = { viewModel.setLanguage(it) },
                            onNotificationsEnabledChange = { viewModel.setNotificationsEnabled(it) },
                            onNotificationChannelChange = { a, b, c, d ->
                                viewModel.setNotificationToggle(a, b, c, d)
                            },
                            onChangePassword = { curr, newPass, onDone ->
                                viewModel.changePassword(curr, newPass, onDone)
                            },
                            onExportJsonBackup = {
                                exportBackupLauncher.launch("street_animal_rescue_backup_${System.currentTimeMillis()}.json")
                            },
                            onImportJsonBackup = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onLoadSampleDemoCases = { viewModel.loadSampleDemoCases() },
                            onClearAllData = { viewModel.clearAllApplicationData() },
                            onExportAllCasesPdf = { viewModel.generateAllCasesPdf() },
                            onExportReferralsPdf = { viewModel.generateReferralsPdf() },
                            onExportOrgsPdf = { viewModel.generateOrganizationsPdf() },
                            onExportMonthlyPdf = { viewModel.generateMonthlySummaryPdf() },
                            onLogout = { viewModel.logout() }
                        )
                    }

                    composable<ReportFormRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<ReportFormRoute>()
                        val existing = reports.firstOrNull { it.id == args.reportId }
                        var suggestedCode by remember(args.reportId) { mutableStateOf("SAR-NEW") }
                        LaunchedEffect(args.reportId) {
                            if (args.reportId == 0L) {
                                suggestedCode = viewModel.repository.generateUniqueReportCode()
                            }
                        }
                        ReportFormScreen(
                            existingReport = existing,
                            suggestedReportCode = existing?.reportCode ?: suggestedCode,
                            isBusy = isBusy,
                            onCompressPhoto = { uri -> viewModel.compressPickedPhoto(uri) },
                            onSaveReport = { entity ->
                                viewModel.saveReport(
                                    existingId = args.reportId,
                                    existingCode = existing?.reportCode,
                                    report = entity,
                                    onSaved = { savedId ->
                                        navController.popBackStack()
                                        if (args.reportId == 0L) {
                                            navController.navigate(ReportDetailRoute(savedId))
                                        }
                                    }
                                )
                            },
                            onBack = { navController.popBackStack() },
                            onNotifyMessage = { msg -> viewModel.emitMessage(msg) }
                        )
                    }

                    composable<ReportDetailRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<ReportDetailRoute>()
                        val report by viewModel.observeReport(args.reportId).collectAsStateWithLifecycle(initialValue = null)
                        val history by viewModel.observeHistory(args.reportId).collectAsStateWithLifecycle(initialValue = emptyList())
                        val notes by viewModel.observeNotes(args.reportId).collectAsStateWithLifecycle(initialValue = emptyList())
                        val reportReferrals by viewModel.observeReferralsForReport(args.reportId).collectAsStateWithLifecycle(initialValue = emptyList())

                        ReportDetailScreen(
                            report = report,
                            history = history,
                            notes = notes,
                            referrals = reportReferrals,
                            organizations = organizations,
                            onBack = { navController.popBackStack() },
                            onEdit = { navController.navigate(ReportFormRoute(args.reportId)) },
                            onDelete = { toDelete ->
                                viewModel.deleteReport(toDelete) {
                                    navController.popBackStack()
                                }
                            },
                            onUpdateStatus = { newStatus ->
                                viewModel.updateCaseStatus(args.reportId, newStatus)
                            },
                            onAddNote = { text, onDone ->
                                viewModel.addFollowUpNote(args.reportId, text, onDone)
                            },
                            onCreateReferral = { orgId, followUpMillis, status, noteText, onDone ->
                                viewModel.createReferral(
                                    reportId = args.reportId,
                                    organizationId = orgId,
                                    referralDateMillis = System.currentTimeMillis(),
                                    followUpDateMillis = followUpMillis,
                                    status = status,
                                    notes = noteText,
                                    onDone = onDone
                                )
                            },
                            onExportPdf = { includeContact ->
                                report?.let { r ->
                                    viewModel.generateSingleReportPdf(r, reportReferrals, includeContact)
                                }
                            },
                            onNotifyMessage = { msg -> viewModel.emitMessage(msg) }
                        )
                    }
                }
            }
        }
    }
}
