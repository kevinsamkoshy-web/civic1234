package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AdminStaffRepository
import com.example.data.firebase.StudentPortalRepository
import com.example.data.model.Announcement
import com.example.data.model.CampusStats
import com.example.data.model.CampusTaxonomy
import com.example.data.model.CategoryConfig
import com.example.data.model.Complaint
import com.example.data.model.ComplaintUpdate
import com.example.data.model.DepartmentConfig
import com.example.data.model.DepartmentStaffRole
import com.example.data.model.FeedbackRating
import com.example.data.model.NotificationItem
import com.example.data.model.Suggestion
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class CampusCareViewModel(
    private val studentRepo: StudentPortalRepository,
    private val adminRepo: AdminStaffRepository,
    val currentUserId: String,
    val currentUserEmail: String?,
    val isEmailVerified: Boolean,
    val googleDisplayName: String?
) : ViewModel() {

    val isBootstrappedAdmin: Boolean =
        isEmailVerified && currentUserEmail.equals("kingini1818@gmail.com", ignoreCase = true)

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _feedbackBanner = MutableStateFlow<String?>(null)
    val feedbackBanner: StateFlow<String?> = _feedbackBanner.asStateFlow()

    private val _selectedComplaintId = MutableStateFlow<String?>(null)
    val selectedComplaintId: StateFlow<String?> = _selectedComplaintId.asStateFlow()

    private val _lastSubmittedTracking = MutableStateFlow<Pair<String, String>?>(null)
    val lastSubmittedTracking: StateFlow<Pair<String, String>?> = _lastSubmittedTracking.asStateFlow()

    private fun <T> Flow<T>.toSafeUiState(tag: String, label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(tag, "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        studentRepo.observeUserProfile(currentUserId)
            .toSafeUiState(TAG, "profile")

    val staffRoleState: StateFlow<DepartmentStaffRole?> =
        studentRepo.observeStaffRole(currentUserId)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val isAdminDocState: StateFlow<Boolean> =
        studentRepo.observeIsAdminDoc(currentUserId)
            .catch { emit(false) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    val effectiveRole: StateFlow<UserRole> = combine(
        userProfileState,
        staffRoleState,
        isAdminDocState
    ) { profileState, staffRole, isAdminDoc ->
        val profile = (profileState as? UiState.Success)?.data
        when {
            isBootstrappedAdmin || isAdminDoc || profile?.role == "admin" -> UserRole.ADMIN
            staffRole != null || profile?.role == "staff" -> UserRole.STAFF
            else -> UserRole.STUDENT
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), if (isBootstrappedAdmin) UserRole.ADMIN else UserRole.STUDENT)

    val myComplaintsState: StateFlow<UiState<List<Complaint>>> =
        studentRepo.observeMyComplaints(currentUserId)
            .toSafeUiState(TAG, "my complaints")

    val mySuggestionsState: StateFlow<UiState<List<Suggestion>>> =
        studentRepo.observeMySuggestions(currentUserId)
            .toSafeUiState(TAG, "my suggestions")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        studentRepo.observeMyNotifications(currentUserId)
            .toSafeUiState(TAG, "notifications")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        studentRepo.observeAnnouncements(currentUserId)
            .toSafeUiState(TAG, "announcements")

    val customCategoriesState: StateFlow<List<CategoryConfig>> =
        studentRepo.observeCustomCategories(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val customDepartmentsState: StateFlow<List<DepartmentConfig>> =
        studentRepo.observeCustomDepartments(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allCategories: StateFlow<List<String>> = customCategoriesState.map { custom ->
        val activeCustom = custom.filter { it.activeFlag }.map { it.name }
        (CampusTaxonomy.complaintCategories + activeCustom).distinct()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CampusTaxonomy.complaintCategories)

    val allDepartments: StateFlow<List<String>> = customDepartmentsState.map { custom ->
        val activeCustom = custom.filter { it.activeFlag }.map { it.name }
        (CampusTaxonomy.departments + activeCustom).distinct()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CampusTaxonomy.departments)

    // Admin & Staff guarded streams (only subscribed when authorized by rules)
    val adminComplaintsState: StateFlow<UiState<List<Complaint>>> =
        if (isBootstrappedAdmin) {
            adminRepo.observeAllComplaints(currentUserId).toSafeUiState(TAG, "all complaints")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val staffComplaintsState: StateFlow<UiState<List<Complaint>>> =
        staffRoleState.flatMapLatest { staff ->
            if (staff != null) adminRepo.observeDepartmentAssignedComplaints(currentUserId)
            else flowOf(emptyList())
        }.toSafeUiState(TAG, "department complaints")

    val adminSuggestionsState: StateFlow<UiState<List<Suggestion>>> =
        if (isBootstrappedAdmin) {
            adminRepo.observeAllSuggestions(currentUserId).toSafeUiState(TAG, "all suggestions")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        if (isBootstrappedAdmin) {
            adminRepo.observeAllUsers(currentUserId).toSafeUiState(TAG, "registered users")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val adminFeedbackState: StateFlow<List<FeedbackRating>> =
        if (isBootstrappedAdmin) {
            adminRepo.observeAllFeedback(currentUserId)
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    val adminStaffListState: StateFlow<List<DepartmentStaffRole>> =
        if (isBootstrappedAdmin) {
            adminRepo.observeAllStaffRoles(currentUserId)
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    // Selected complaint & updates stream
    val selectedComplaintState: StateFlow<UiState<Complaint?>> =
        _selectedComplaintId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null)
            else studentRepo.observeComplaintById(id, currentUserId)
        }.toSafeUiState(TAG, "complaint details")

    val selectedComplaintUpdatesState: StateFlow<UiState<List<ComplaintUpdate>>> =
        combine(_selectedComplaintId, effectiveRole) { id, role -> id to role }
            .flatMapLatest { (id, role) ->
                if (id.isNullOrBlank()) flowOf(emptyList())
                else studentRepo.observeComplaintUpdates(
                    complaintId = id,
                    uid = currentUserId,
                    privileged = role == UserRole.ADMIN || role == UserRole.STAFF
                )
            }.toSafeUiState(TAG, "complaint updates")

    // Live Zero-Start Student Dashboard Metrics
    val studentStats: StateFlow<CampusStats> = combine(
        myComplaintsState,
        mySuggestionsState
    ) { compState, sugState ->
        val complaints = (compState as? UiState.Success)?.data ?: emptyList()
        val suggestions = (sugState as? UiState.Success)?.data ?: emptyList()
        computeStats(complaints, suggestions, registeredUsers = 0, feedback = emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CampusStats())

    // Live Zero-Start Admin / Campus-Wide Metrics
    val campusStats: StateFlow<CampusStats> = combine(
        adminComplaintsState,
        adminSuggestionsState,
        adminUsersState,
        adminFeedbackState
    ) { compState, sugState, usersState, feedback ->
        val complaints = (compState as? UiState.Success)?.data ?: emptyList()
        val suggestions = (sugState as? UiState.Success)?.data ?: emptyList()
        val users = (usersState as? UiState.Success)?.data ?: emptyList()
        computeStats(complaints, suggestions, registeredUsers = users.size, feedback = feedback)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CampusStats())

    val unreadNotificationsCount: StateFlow<Int> = notificationsState.map { state ->
        (state as? UiState.Success)?.data?.count { !it.readFlag } ?: 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    fun selectComplaint(complaintId: String?) {
        _selectedComplaintId.value = complaintId
    }

    fun clearLastSubmittedTracking() {
        _lastSubmittedTracking.value = null
    }

    fun clearBanner() {
        _feedbackBanner.value = null
    }

    fun showMessage(msg: String) {
        _feedbackBanner.value = msg
    }

    fun saveProfile(
        fullName: String,
        admissionNumber: String,
        department: String,
        semester: String,
        phone: String,
        photoBase64: String?,
        isNewProfile: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = studentRepo.saveOrUpdateProfile(
                fullName, admissionNumber, department, semester, phone, photoBase64, isNewProfile
            )
            _busy.value = false
            res.onSuccess {
                _feedbackBanner.value = if (isNewProfile) "Student profile created!" else "Profile updated successfully."
                onSuccess()
            }.onFailure {
                _feedbackBanner.value = it.localizedMessage ?: "Failed to save profile."
            }
        }
    }

    fun submitComplaint(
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
    ) {
        viewModelScope.launch {
            _busy.value = true
            val profile = (userProfileState.value as? UiState.Success)?.data
            val name = profile?.fullName?.ifBlank { googleDisplayName ?: "TKM Student" } ?: (googleDisplayName ?: "TKM Student")
            val email = profile?.email?.ifBlank { currentUserEmail ?: "" } ?: (currentUserEmail ?: "")
            val res = studentRepo.submitComplaint(
                studentName = name,
                studentEmail = email,
                anonymousReporting = anonymousReporting,
                title = title,
                category = category,
                department = department,
                building = building,
                floorOrRoom = floorOrRoom,
                description = description,
                priority = priority,
                noticedAtText = noticedAtText,
                attachmentName = attachmentName,
                attachmentBase64 = attachmentBase64
            )
            _busy.value = false
            res.onSuccess { pair ->
                _lastSubmittedTracking.value = pair
                _feedbackBanner.value = "Complaint ${pair.second} submitted!"
            }.onFailure {
                _feedbackBanner.value = it.localizedMessage ?: "Could not submit complaint."
            }
        }
    }

    fun addFollowUp(complaint: Complaint, message: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val profile = (userProfileState.value as? UiState.Success)?.data
            val name = profile?.fullName ?: googleDisplayName ?: "Student"
            val res = studentRepo.addStudentFollowUp(complaint, name, message)
            _busy.value = false
            res.onSuccess {
                _feedbackBanner.value = "Additional information added."
                onDone()
            }.onFailure {
                _feedbackBanner.value = it.localizedMessage ?: "Failed to add follow-up."
            }
        }
    }

    fun reopenComplaint(complaint: Complaint, reason: String) {
        viewModelScope.launch {
            _busy.value = true
            val profile = (userProfileState.value as? UiState.Success)?.data
            val name = profile?.fullName ?: googleDisplayName ?: "Student"
            val res = studentRepo.reopenComplaint(complaint, name, reason)
            _busy.value = false
            res.onSuccess {
                _feedbackBanner.value = "Complaint reopened."
            }.onFailure {
                _feedbackBanner.value = it.localizedMessage ?: "Failed to reopen complaint."
            }
        }
    }

    fun submitFeedback(complaint: Complaint, rating: Int, comment: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val res = studentRepo.submitFeedback(complaint, rating, comment)
            _busy.value = false
            res.onSuccess {
                _feedbackBanner.value = "Thank you for rating the resolution!"
                onDone()
            }.onFailure {
                _feedbackBanner.value = it.localizedMessage ?: "Failed to submit feedback."
            }
        }
    }

    fun submitSuggestion(category: String, title: String, description: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val profile = (userProfileState.value as? UiState.Success)?.data
            val name = profile?.fullName ?: googleDisplayName ?: "TKM Student"
            val res = studentRepo.submitSuggestion(name, category, title, description)
            _busy.value = false
            res.onSuccess {
                _feedbackBanner.value = "Suggestion submitted for review!"
                onDone()
            }.onFailure {
                _feedbackBanner.value = it.localizedMessage ?: "Failed to submit suggestion."
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            studentRepo.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead(items: List<NotificationItem>) {
        viewModelScope.launch {
            studentRepo.markAllNotificationsRead(items)
            _feedbackBanner.value = "All notifications marked as read."
        }
    }

    fun updateComplaintByStaffOrAdmin(
        complaint: Complaint,
        newStatus: String,
        newAssignedDepartment: String,
        newPriority: String,
        resolutionSummary: String?,
        message: String,
        internalOnly: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val role = effectiveRole.value
            val profile = (userProfileState.value as? UiState.Success)?.data
            val actorName = profile?.fullName ?: googleDisplayName ?: if (role == UserRole.ADMIN) "Campus Admin" else "Department Staff"
            val res = adminRepo.updateComplaintByStaffOrAdmin(
                complaint = complaint,
                isAdmin = role == UserRole.ADMIN,
                actorName = actorName,
                newStatus = newStatus,
                newAssignedDepartment = newAssignedDepartment,
                newPriority = newPriority,
                resolutionSummary = resolutionSummary,
                message = message,
                internalOnly = internalOnly,
                staffList = adminStaffListState.value
            )
            _busy.value = false
            res.onSuccess {
                _feedbackBanner.value = "Complaint ${complaint.trackingCode} updated."
                onDone()
            }.onFailure {
                _feedbackBanner.value = it.localizedMessage ?: "Update failed."
            }
        }
    }

    fun reviewSuggestion(suggestion: Suggestion, status: String, comment: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.reviewSuggestion(suggestion, status, comment)
            _busy.value = false
            res.onSuccess {
                _feedbackBanner.value = "Suggestion status updated to $status."
                onDone()
            }.onFailure {
                _feedbackBanner.value = it.localizedMessage ?: "Failed to update suggestion."
            }
        }
    }

    fun createAnnouncement(title: String, message: String, priority: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val profile = (userProfileState.value as? UiState.Success)?.data
            val postedBy = profile?.fullName ?: googleDisplayName ?: "Campus Admin"
            val res = adminRepo.createAnnouncement(title, message, priority, postedBy)
            _busy.value = false
            res.onSuccess {
                _feedbackBanner.value = "Announcement published."
                onDone()
            }.onFailure {
                _feedbackBanner.value = it.localizedMessage ?: "Failed to publish announcement."
            }
        }
    }

    fun addCustomCategory(name: String, description: String) {
        viewModelScope.launch {
            val res = adminRepo.addCategory(name, description)
            res.onSuccess { _feedbackBanner.value = "Category '$name' added." }
                .onFailure { _feedbackBanner.value = it.localizedMessage ?: "Failed to add category." }
        }
    }

    fun toggleCustomCategory(id: String, active: Boolean) {
        viewModelScope.launch { adminRepo.toggleCategory(id, active) }
    }

    fun addCustomDepartment(name: String, description: String) {
        viewModelScope.launch {
            val res = adminRepo.addDepartment(name, description)
            res.onSuccess { _feedbackBanner.value = "Department '$name' added." }
                .onFailure { _feedbackBanner.value = it.localizedMessage ?: "Failed to add department." }
        }
    }

    fun toggleCustomDepartment(id: String, active: Boolean) {
        viewModelScope.launch { adminRepo.toggleDepartment(id, active) }
    }

    fun assignDepartmentStaff(user: UserProfile, department: String) {
        viewModelScope.launch {
            val res = adminRepo.assignDepartmentStaff(user, department)
            res.onSuccess { _feedbackBanner.value = "${user.fullName} assigned to $department." }
                .onFailure { _feedbackBanner.value = it.localizedMessage ?: "Failed to assign staff." }
        }
    }

    private fun computeStats(
        complaints: List<Complaint>,
        suggestions: List<Suggestion>,
        registeredUsers: Int,
        feedback: List<FeedbackRating>
    ): CampusStats {
        val total = complaints.size
        val pending = complaints.count { it.status in CampusTaxonomy.pendingStatuses }
        val inProgress = complaints.count { it.status == "In Progress" }
        val resolved = complaints.count { it.status in CampusTaxonomy.resolvedStatuses }
        val reopened = complaints.count { it.status == "Reopened" }
        val avgRating = if (feedback.isEmpty()) 0f else feedback.map { it.rating }.average().toFloat()

        val byStatus = complaints.groupingBy { it.status }.eachCount()
        val byCategory = complaints.groupingBy { it.category }.eachCount()
        val byDepartment = complaints.groupingBy { it.assignedDepartment }.eachCount()
        val byPriority = complaints.groupingBy { it.priority }.eachCount()

        val fmt = SimpleDateFormat("MMM yy", Locale.getDefault())
        val monthly = complaints
            .groupBy { fmt.format((it.createdAt ?: Timestamp.now()).toDate()) }
            .map { (month, list) -> month to list.size }

        return CampusStats(
            totalComplaints = total,
            pendingComplaints = pending,
            inProgressComplaints = inProgress,
            resolvedComplaints = resolved,
            reopenedComplaints = reopened,
            totalSuggestions = suggestions.size,
            registeredStudents = registeredUsers,
            averageFeedbackRating = avgRating,
            byStatus = byStatus,
            byCategory = byCategory,
            byDepartment = byDepartment,
            byPriority = byPriority,
            monthlyTrend = monthly
        )
    }

    private companion object {
        const val TAG = "CampusCareVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
