package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AdminRole
import com.example.data.model.Complaint
import com.example.data.model.DepartmentStaffRole
import com.example.data.model.FeedbackRating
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

class AdminStaffRepository(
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
            ?: throw IllegalStateException("Authentication required.")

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

    fun observeAllComplaints(uid: String): Flow<List<Complaint>> = flow {
        emitAll(
            db.collection("complaints").snapshots()
                .map { snap ->
                    snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, "complaints", uid)
        )
    }

    fun observeDepartmentAssignedComplaints(uid: String): Flow<List<Complaint>> = flow {
        emitAll(
            db.collection("complaints")
                .whereArrayContains("staffUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, "complaints", uid)
        )
    }

    fun observeAllSuggestions(uid: String): Flow<List<Suggestion>> = flow {
        emitAll(
            db.collection("suggestions").snapshots()
                .map { snap ->
                    snap.toObjects(Suggestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, "suggestions", uid)
        )
    }

    fun observeAllUsers(uid: String): Flow<List<UserProfile>> = flow {
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, "users", uid)
        )
    }

    fun observeAllFeedback(uid: String): Flow<List<FeedbackRating>> = flow {
        emitAll(
            db.collection("feedback").snapshots()
                .map { snap ->
                    snap.toObjects(FeedbackRating::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "feedback", uid)
        )
    }

    fun observeAllStaffRoles(uid: String): Flow<List<DepartmentStaffRole>> = flow {
        emitAll(
            db.collection("department_staff").snapshots()
                .map { snap ->
                    snap.toObjects(DepartmentStaffRole::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "department_staff", uid)
        )
    }

    fun observeAllAdminRoles(uid: String): Flow<List<AdminRole>> = flow {
        emitAll(
            db.collection("admins").snapshots()
                .map { snap ->
                    snap.toObjects(AdminRole::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "admins", uid)
        )
    }

    suspend fun updateComplaintByStaffOrAdmin(
        complaint: Complaint,
        isAdmin: Boolean,
        actorName: String,
        newStatus: String,
        newAssignedDepartment: String,
        newPriority: String,
        resolutionSummary: String?,
        message: String,
        internalOnly: Boolean,
        staffList: List<DepartmentStaffRole>
    ): Result<Unit> {
        val path = "complaints/${complaint.id}"
        return try {
            val uid = requireUserId()
            val cleanMessage = message.trim()
            require(cleanMessage.length in 1..1000) { "Update message must be 1 to 1000 characters." }

            val matchingStaffUids = staffList
                .filter { it.department == newAssignedDepartment }
                .map { it.userId }
                .distinct()
                .take(20)

            val docRef = db.collection("complaints").document(complaint.id)
            if (isAdmin) {
                val updates = mutableMapOf<String, Any>(
                    "assignedDepartment" to newAssignedDepartment,
                    "status" to newStatus,
                    "priority" to newPriority,
                    "staffUids" to matchingStaffUids,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!resolutionSummary.isNullOrBlank()) {
                    updates["resolutionSummary"] = resolutionSummary.trim().take(1000)
                }
                docRef.update(updates).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!resolutionSummary.isNullOrBlank()) {
                    updates["resolutionSummary"] = resolutionSummary.trim().take(1000)
                }
                docRef.update(updates).await()
            }

            val roleStr = if (isAdmin) "admin" else "staff"
            docRef.collection("updates").document().set(
                mapOf(
                    "complaintId" to complaint.id,
                    "authorId" to uid,
                    "authorName" to actorName.ifBlank { if (isAdmin) "Campus Admin" else "Department Staff" }.take(80),
                    "authorRole" to roleStr,
                    "message" to cleanMessage,
                    "statusChange" to newStatus,
                    "internalOnly" to internalOnly,
                    "complaintOwnerId" to complaint.userId,
                    "assignedDepartment" to newAssignedDepartment,
                    "staffUids" to matchingStaffUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (!internalOnly) {
                val notifType = when (newStatus) {
                    "Under Review" -> "complaint_reviewed"
                    "Assigned" -> "complaint_assigned"
                    "Waiting for Information" -> "info_requested"
                    "Resolved", "Closed" -> "complaint_resolved"
                    else -> "status_changed"
                }
                db.collection("notifications").document().set(
                    mapOf(
                        "userId" to complaint.userId,
                        "title" to "${complaint.trackingCode}: $newStatus",
                        "message" to cleanMessage.take(500),
                        "type" to notifType,
                        "relatedId" to complaint.id,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewSuggestion(
        suggestion: Suggestion,
        newStatus: String,
        adminComment: String
    ): Result<Unit> {
        val path = "suggestions/${suggestion.id}"
        return try {
            requireUserId()
            val cleanComment = adminComment.trim().take(1000)
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanComment.isNotEmpty()) {
                updates["adminComment"] = cleanComment
            }
            db.collection("suggestions").document(suggestion.id).update(updates).await()

            db.collection("notifications").document().set(
                mapOf(
                    "userId" to suggestion.userId,
                    "title" to "Suggestion Reviewed: $newStatus",
                    "message" to "Your suggestion '${suggestion.title}' is now $newStatus.",
                    "type" to "suggestion_reviewed",
                    "relatedId" to suggestion.id,
                    "readFlag" to false,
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

    suspend fun createAnnouncement(title: String, message: String, priority: String, postedBy: String): Result<Unit> {
        val path = "announcements"
        return try {
            requireUserId()
            require(title.trim().length in 3..120) { "Title must be 3 to 120 characters." }
            require(message.trim().length in 5..1500) { "Message must be 5 to 1500 characters." }
            db.collection("announcements").document().set(
                mapOf(
                    "title" to title.trim(),
                    "message" to message.trim(),
                    "priority" to priority,
                    "postedBy" to postedBy.ifBlank { "Campus Admin" }.take(80),
                    "scope" to "campus",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun addCategory(name: String, description: String): Result<Unit> {
        val path = "categories"
        return try {
            requireUserId()
            require(name.trim().length in 2..80) { "Category name must be 2 to 80 characters." }
            db.collection("categories").document().set(
                mapOf(
                    "name" to name.trim(),
                    "description" to description.trim().take(300),
                    "activeFlag" to true,
                    "scope" to "campus",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun toggleCategory(categoryId: String, active: Boolean): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).update("activeFlag", active).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addDepartment(name: String, description: String): Result<Unit> {
        val path = "departments"
        return try {
            requireUserId()
            require(name.trim().length in 2..80) { "Department name must be 2 to 80 characters." }
            db.collection("departments").document().set(
                mapOf(
                    "name" to name.trim(),
                    "description" to description.trim().take(300),
                    "activeFlag" to true,
                    "scope" to "campus",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun toggleDepartment(departmentId: String, active: Boolean): Result<Unit> {
        val path = "departments/$departmentId"
        return try {
            requireUserId()
            db.collection("departments").document(departmentId).update("activeFlag", active).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun assignDepartmentStaff(user: UserProfile, department: String): Result<Unit> {
        val path = "department_staff/${user.userId}"
        return try {
            requireUserId()
            db.collection("department_staff").document(user.userId).set(
                mapOf(
                    "userId" to user.userId,
                    "email" to user.email,
                    "fullName" to user.fullName,
                    "department" to department,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(user.userId).update(
                mapOf(
                    "role" to "staff",
                    "assignedDepartment" to department,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
