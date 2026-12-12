package com.example.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.AppLanguage

data class AppStrings(
    val appName: String,
    val tagline: String,
    val navDashboard: String,
    val navReports: String,
    val navReferrals: String,
    val navOrganizations: String,
    val navSettings: String,
    val newReport: String,
    val safetyReminderTitle: String,
    val safetyReminderBody: String,
    val offlineNotice: String,
    val recentReports: String,
    val quickActions: String
)

fun stringsFor(language: AppLanguage): AppStrings {
    return when (language) {
        AppLanguage.ENGLISH -> AppStrings(
            appName = "Street Animal Rescue",
            tagline = "Report. Track. Refer. Rescue.",
            navDashboard = "Dashboard",
            navReports = "Reports",
            navReferrals = "Referrals",
            navOrganizations = "Orgs",
            navSettings = "Settings",
            newReport = "New Report",
            safetyReminderTitle = "Animal Safety First",
            safetyReminderBody = "Always maintain a safe distance from injured, frightened, or aggressive animals. Do not attempt dangerous rescues yourself. Contact qualified animal rescue professionals.",
            offlineNotice = "Offline-first storage: data is saved privately on this device and is not synced across devices.",
            recentReports = "Latest Reports",
            quickActions = "Quick Actions"
        )
        AppLanguage.URDU -> AppStrings(
            appName = "سٹریٹ اینیمل ریسکیو",
            tagline = "رپورٹ کریں۔ ٹریک کریں۔ حوالہ دیں۔ بچائیں۔",
            navDashboard = "ڈیش بورڈ",
            navReports = "رپورٹس",
            navReferrals = "حوالہ جات",
            navOrganizations = "ادارے",
            navSettings = "ترتیبات",
            newReport = "نئی رپورٹ",
            safetyReminderTitle = "جانوروں کی حفاظت اولین ترجیح",
            safetyReminderBody = "زخمی، خوفزدہ یا جارحانہ جانوروں سے ہمیشہ محفوظ فاصلہ رکھیں۔ خود خطرناک ریسکیو کی کوشش نہ کریں۔ مستند ریسکیو ماہرین سے رابطہ کریں۔",
            offlineNotice = "آف لائن ڈیٹا: تمام ریکارڈ صرف اس ڈیوائس پر محفوظ ہیں اور خودکار طور پر سنک نہیں ہوتے۔",
            recentReports = "تازہ ترین رپورٹس",
            quickActions = "فوری اقدامات"
        )
    }
}

val LocalAppStrings = staticCompositionLocalOf { stringsFor(AppLanguage.ENGLISH) }
