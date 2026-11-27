package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val admissionNumber: String = "",
    val department: String = "",
    val semester: String = "",
    val email: String = "",
    val phone: String = "",
    val photoBase64: String? = null,
    val role: String = "student",
    val assignedDepartment: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRole(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val fullName: String = "",
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DepartmentStaffRole(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val fullName: String = "",
    val department: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Complaint(
    @DocumentId val id: String = "",
    val trackingCode: String = "",
    val userId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val anonymousReporting: Boolean = false,
    val title: String = "",
    val category: String = "",
    val department: String = "",
    val assignedDepartment: String = "",
    val building: String = "",
    val floorOrRoom: String = "",
    val description: String = "",
    val priority: String = "Medium",
    val status: String = "Submitted",
    val noticedAtText: String = "",
    val attachmentName: String? = null,
    val attachmentBase64: String? = null,
    val resolutionSummary: String? = null,
    val staffUids: List<String> = emptyList(),
    val feedbackSubmitted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ComplaintUpdate(
    @DocumentId val id: String = "",
    val complaintId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = "student",
    val message: String = "",
    val statusChange: String? = null,
    val internalOnly: Boolean = false,
    val complaintOwnerId: String = "",
    val assignedDepartment: String = "",
    val staffUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DepartmentConfig(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val activeFlag: Boolean = true,
    val scope: String = "campus",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryConfig(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val activeFlag: Boolean = true,
    val scope: String = "campus",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Suggestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val category: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = "Pending Review",
    val adminComment: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "complaint_submitted",
    val relatedId: String? = null,
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val priority: String = "Normal",
    val postedBy: String = "",
    val scope: String = "campus",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeedbackRating(
    @DocumentId val id: String = "",
    val complaintId: String = "",
    val trackingCode: String = "",
    val userId: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class UserRole(val key: String, val label: String) {
    STUDENT("student", "Student"),
    STAFF("staff", "Department Staff"),
    ADMIN("admin", "Administrator");

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: STUDENT
    }
}

data class CampusStats(
    val totalComplaints: Int = 0,
    val pendingComplaints: Int = 0,
    val inProgressComplaints: Int = 0,
    val resolvedComplaints: Int = 0,
    val reopenedComplaints: Int = 0,
    val totalSuggestions: Int = 0,
    val registeredStudents: Int = 0,
    val averageFeedbackRating: Float = 0f,
    val byStatus: Map<String, Int> = emptyMap(),
    val byCategory: Map<String, Int> = emptyMap(),
    val byDepartment: Map<String, Int> = emptyMap(),
    val byPriority: Map<String, Int> = emptyMap(),
    val monthlyTrend: List<Pair<String, Int>> = emptyList()
)
