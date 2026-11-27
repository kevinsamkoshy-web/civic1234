package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.CategoryConfig
import com.example.data.model.Complaint
import com.example.data.model.ComplaintUpdate
import com.example.data.model.DepartmentConfig
import com.example.data.model.DepartmentStaffRole
import com.example.data.model.FeedbackRating
import com.example.data.model.NotificationItem
import com.example.data.model.Suggestion
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class StudentPortalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeStaffRole(uid: String): Flow<DepartmentStaffRole?> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("department_staff").document(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(DepartmentStaffRole::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .logFirestoreErrors(OperationType.GET, "department_staff/$uid", uid)
        )
    }

    fun observeIsAdminDoc(uid: String): Flow<Boolean> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("admins").document(uid).snapshots()
                .map { it.exists() }
                .logFirestoreErrors(OperationType.GET, "admins/$uid", uid)
        )
    }

    fun observeMyComplaints(uid: String): Flow<List<Complaint>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("complaints")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, "complaints", uid)
        )
    }

    fun observeComplaintById(complaintId: String, uid: String): Flow<Complaint?> = flow {
        require(complaintId.isNotBlank())
        emitAll(
            db.collection("complaints").document(complaintId).snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .logFirestoreErrors(OperationType.GET, "complaints/$complaintId", uid)
        )
    }

    fun observeComplaintUpdates(complaintId: String, uid: String, privileged: Boolean): Flow<List<ComplaintUpdate>> = flow {
        require(complaintId.isNotBlank())
        val base = db.collection("complaints").document(complaintId).collection("updates")
        val query = if (privileged) {
            base
        } else {
            base.whereEqualTo("complaintOwnerId", uid).whereEqualTo("internalOnly", false)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ComplaintUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, "complaints/$complaintId/updates", uid)
        )
    }

    fun observeMySuggestions(uid: String): Flow<List<Suggestion>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("suggestions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Suggestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, "suggestions", uid)
        )
    }

    fun observeMyNotifications(uid: String): Flow<List<NotificationItem>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("notifications")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, "notifications", uid)
        )
    }

    fun observeAnnouncements(uid: String): Flow<List<Announcement>> = flow {
        emitAll(
            db.collection("announcements")
                .whereEqualTo("scope", "campus")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, "announcements", uid)
        )
    }

    fun observeCustomCategories(uid: String): Flow<List<CategoryConfig>> = flow {
        emitAll(
            db.collection("categories")
                .whereEqualTo("scope", "campus")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CategoryConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "categories", uid)
        )
    }

    fun observeCustomDepartments(uid: String): Flow<List<DepartmentConfig>> = flow {
        emitAll(
            db.collection("departments")
                .whereEqualTo("scope", "campus")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DepartmentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "departments", uid)
        )
    }

    fun observeMyFeedback(uid: String): Flow<List<FeedbackRating>> = flow {
        emitAll(
            db.collection("feedback")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeedbackRating::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "feedback", uid)
        )
    }

    suspend fun saveOrUpdateProfile(
        fullName: String,
        admissionNumber: String,
        department: String,
        semester: String,
        phone: String,
        photoBase64: String?,
        isNewProfile: Boolean
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            require(cleanName.length in 2..80) { "Full name must be 2 to 80 characters." }
            require(admissionNumber.trim().length <= 30) { "Admission number is too long." }
            require(department.trim().length in 2..80) { "Please select a department." }
            require(semester.trim().length <= 20) { "Invalid semester." }
            require(phone.trim().length <= 25) { "Phone number is too long." }
            if (photoBase64 != null) require(photoBase64.length <= 120000) { "Profile photo is too large." }

            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val email = auth.currentUser?.email ?: "student@tkmce.ac.in"

            if (isNewProfile) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "admissionNumber" to admissionNumber.trim(),
                    "department" to department.trim(),
                    "semester" to semester.trim(),
                    "email" to email,
                    "phone" to phone.trim(),
                    "role" to "student",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoBase64.isNullOrBlank()) payload["photoBase64"] = photoBase64
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "fullName" to cleanName,
                    "admissionNumber" to admissionNumber.trim(),
                    "department" to department.trim(),
                    "semester" to semester.trim(),
                    "phone" to phone.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoBase64.isNullOrBlank()) updates["photoBase64"] = photoBase64
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitComplaint(
        studentName: String,
        studentEmail: String,
        anonymousReporting: Boolean,
        title: String,
        category: String,
        department: String,
        building: String,
        floorOrRoom: String,
        description: String,
        priority: String,
        noticedAtText: String,
        attachmentName: String?,
        attachmentBase64: String?
    ): Result<Pair<String, String>> {
        var path = "complaints"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanBuilding = building.trim()
            val cleanRoom = floorOrRoom.trim()
            require(cleanTitle.length in 5..120) { "Title must be 5 to 120 characters." }
            require(cleanDesc.length in 10..2000) { "Description must be 10 to 2000 characters." }
            require(cleanBuilding.length in 2..80) { "Building/location is required." }
            require(cleanRoom.length in 1..50) { "Floor or room number is required." }
            if (attachmentBase64 != null) require(attachmentBase64.length <= 120000) { "Image attachment exceeds limit." }

            val counterRef = db.collection("counters").document("complaints")
            val seqNumber = db.runTransaction { tx ->
                val snap = tx.get(counterRef)
                val next = if (snap.exists()) (snap.getLong("count") ?: 0L) + 1L else 1L
                val counterPayload = mapOf(
                    "count" to next,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (snap.exists()) {
                    tx.update(counterRef, counterPayload)
                } else {
                    tx.set(counterRef, counterPayload)
                }
                next
            }.await()

            val year = Calendar.getInstance().get(Calendar.YEAR)
            val trackingCode = "TKM-$year-${seqNumber.toString().padStart(4, '0')}"

            val complaintRef = db.collection("complaints").document()
            path = complaintRef.path
            val displayStudentName = if (anonymousReporting) "Anonymous Student" else studentName.ifBlank { "TKM Student" }
            val displayEmail = if (anonymousReporting) "" else studentEmail
            val assignedDept = department.ifBlank { "General Administration" }

            val payload = mapOf(
                "trackingCode" to trackingCode,
                "userId" to uid,
                "studentName" to displayStudentName.take(80),
                "studentEmail" to displayEmail.take(120),
                "anonymousReporting" to anonymousReporting,
                "title" to cleanTitle,
                "category" to category,
                "department" to department,
                "assignedDepartment" to assignedDept,
                "building" to cleanBuilding,
                "floorOrRoom" to cleanRoom,
                "description" to cleanDesc,
                "priority" to priority,
                "status" to "Submitted",
                "noticedAtText" to noticedAtText.take(60),
                "attachmentName" to attachmentName?.take(120),
                "attachmentBase64" to attachmentBase64,
                "staffUids" to emptyList<String>(),
                "feedbackSubmitted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            complaintRef.set(payload).await()

            val updateRef = complaintRef.collection("updates").document()
            updateRef.set(
                mapOf(
                    "complaintId" to complaintRef.id,
                    "authorId" to uid,
                    "authorName" to displayStudentName.take(80),
                    "authorRole" to "student",
                    "message" to "Complaint submitted and queued for review.",
                    "statusChange" to "Submitted",
                    "internalOnly" to false,
                    "complaintOwnerId" to uid,
                    "assignedDepartment" to assignedDept,
                    "staffUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val notifRef = db.collection("notifications").document()
            notifRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to "Complaint Submitted ($trackingCode)",
                    "message" to "Your report '$cleanTitle' was received and assigned tracking ID $trackingCode.",
                    "type" to "complaint_submitted",
                    "relatedId" to complaintRef.id,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(complaintRef.id to trackingCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStudentFollowUp(complaint: Complaint, authorName: String, message: String): Result<Unit> {
        val path = "complaints/${complaint.id}/updates"
        return try {
            val uid = requireUserId()
            val cleanMessage = message.trim()
            require(cleanMessage.length in 2..1000) { "Follow-up message must be 2 to 1000 characters." }

            val updateRef = db.collection("complaints").document(complaint.id).collection("updates").document()
            updateRef.set(
                mapOf(
                    "complaintId" to complaint.id,
                    "authorId" to uid,
                    "authorName" to (if (complaint.anonymousReporting) "Anonymous Student" else authorName).take(80),
                    "authorRole" to "student",
                    "message" to cleanMessage,
                    "internalOnly" to false,
                    "complaintOwnerId" to complaint.userId,
                    "assignedDepartment" to complaint.assignedDepartment,
                    "staffUids" to complaint.staffUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updatedDesc = (complaint.description + "\n\n[Student Follow-up]: " + cleanMessage).take(2000)
            if (complaint.status != "Closed") {
                db.collection("complaints").document(complaint.id).update(
                    mapOf(
                        "description" to updatedDesc,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reopenComplaint(complaint: Complaint, authorName: String, reason: String): Result<Unit> {
        val path = "complaints/${complaint.id}"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim().ifBlank { "Issue persists after resolution." }
            db.collection("complaints").document(complaint.id).update(
                mapOf(
                    "status" to "Reopened",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("complaints").document(complaint.id).collection("updates").document().set(
                mapOf(
                    "complaintId" to complaint.id,
                    "authorId" to uid,
                    "authorName" to (if (complaint.anonymousReporting) "Anonymous Student" else authorName).take(80),
                    "authorRole" to "student",
                    "message" to cleanReason.take(1000),
                    "statusChange" to "Reopened",
                    "internalOnly" to false,
                    "complaintOwnerId" to complaint.userId,
                    "assignedDepartment" to complaint.assignedDepartment,
                    "staffUids" to complaint.staffUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitFeedback(complaint: Complaint, rating: Int, comment: String): Result<Unit> {
        val path = "feedback"
        return try {
            val uid = requireUserId()
            require(rating in 1..5) { "Rating must be between 1 and 5." }
            val cleanComment = comment.trim().take(600)

            db.collection("feedback").document().set(
                mapOf(
                    "complaintId" to complaint.id,
                    "trackingCode" to complaint.trackingCode,
                    "userId" to uid,
                    "rating" to rating,
                    "comment" to cleanComment,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("complaints").document(complaint.id).update(
                mapOf(
                    "feedbackSubmitted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSuggestion(studentName: String, category: String, title: String, description: String): Result<Unit> {
        val path = "suggestions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            require(cleanTitle.length in 4..120) { "Title must be 4 to 120 characters." }
            require(cleanDesc.length in 10..1500) { "Description must be 10 to 1500 characters." }

            db.collection("suggestions").document().set(
                mapOf(
                    "userId" to uid,
                    "studentName" to studentName.ifBlank { "TKM Student" }.take(80),
                    "category" to category,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "status" to "Pending Review",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update(
                mapOf("readFlag" to true)
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notifications: List<NotificationItem>): Result<Unit> {
        return try {
            requireUserId()
            val unread = notifications.filter { !it.readFlag }
            if (unread.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unread.forEach { item ->
                batch.update(db.collection("notifications").document(item.id), "readFlag", true)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }
    }
}
