package com.example.model

import kotlinx.serialization.Serializable

@Serializable
enum class AnimalType(val displayName: String, val urduLabel: String) {
    DOG("Dog", "کتا"),
    CAT("Cat", "بلی"),
    BIRD("Bird", "پرندہ"),
    COW("Cow", "گائے"),
    GOAT("Goat", "بکری"),
    OTHER("Other", "دیگر")
}

@Serializable
enum class AnimalCondition(val displayName: String, val urduLabel: String) {
    HEALTHY("Healthy", "صحت مند"),
    INJURED("Injured", "زخمی"),
    SICK("Sick", "بیمار"),
    WEAK("Weak", "کمزور"),
    ABANDONED("Abandoned", "لاوارث"),
    NEEDS_HELP("Needs Help", "مدد درکار"),
    UNKNOWN("Unknown", "نامعلوم")
}

@Serializable
enum class EmergencyPriority(val displayName: String, val weight: Int, val urduLabel: String) {
    LOW("Low", 1, "کم"),
    MEDIUM("Medium", 2, "درمیانہ"),
    HIGH("High", 3, "زیادہ"),
    CRITICAL("Critical", 4, "انتہائی ہنگامی")
}

@Serializable
enum class CaseStatus(val displayName: String, val urduLabel: String) {
    NEW("New", "نیا"),
    OPEN("Open", "کھلا"),
    UNDER_REVIEW("Under Review", "زیرِ غور"),
    REFERRED("Referred", "حوالہ شدہ"),
    IN_PROGRESS("In Progress", "جاری"),
    RESOLVED("Resolved", "حل شدہ"),
    CLOSED("Closed", "بند")
}

@Serializable
enum class ReferralStatus(val displayName: String, val urduLabel: String) {
    NOT_REFERRED("Not Referred", "حوالہ نہیں دیا گیا"),
    REFERRED("Referred", "حوالہ دیا گیا"),
    ACCEPTED("Accepted", "منظور شدہ"),
    IN_PROGRESS("In Progress", "جاری"),
    COMPLETED("Completed", "مکمل"),
    REJECTED("Rejected", "مسترد")
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    URDU("ur", "اردو (Urdu - Preview)")
}

enum class ReportSortOption(val displayName: String) {
    NEWEST_FIRST("Newest First"),
    OLDEST_FIRST("Oldest First"),
    HIGHEST_PRIORITY("Highest Priority"),
    REPORT_ID("Report ID")
}

data class DashboardStats(
    val totalReports: Int = 0,
    val openCases: Int = 0,
    val injuredAnimals: Int = 0,
    val sickAnimals: Int = 0,
    val highPriorityCases: Int = 0,
    val referredCases: Int = 0,
    val inProgressCases: Int = 0,
    val completedCases: Int = 0,
    val overdueFollowUps: Int = 0,
    val animalTypeCounts: Map<AnimalType, Int> = emptyMap(),
    val caseStatusCounts: Map<CaseStatus, Int> = emptyMap()
)
