package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.firebase.AdminStaffRepository
import com.example.data.firebase.StudentPortalRepository
import com.example.data.firebase.ThemePreferences
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.signOutUser
import com.example.data.model.CampusTaxonomy
import com.example.data.model.Complaint
import com.example.data.model.UserRole
import com.example.ui.components.DismissibleBanner
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthLandingScreen
import com.example.ui.screens.CampusInfoScreen
import com.example.ui.screens.ComplaintDetailScreen
import com.example.ui.screens.DepartmentDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportComplaintScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.StudentRegistrationScreen
import com.example.ui.screens.SuggestionsScreen
import com.example.ui.screens.TrackComplaintsScreen
import com.example.ui.state.CampusCareViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TkmCampusCareTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val STUDENT_DASHBOARD = "student_dashboard"
    const val REPORT = "report"
    const val TRACK = "track"
    const val SUGGESTIONS = "suggestions"
    const val NOTIFICATIONS = "notifications"
    const val CAMPUS_INFO = "campus_info"
    const val ANALYTICS = "analytics"
    const val ADMIN = "admin"
    const val DEPARTMENT = "department"
    const val PROFILE = "profile"
    const val COMPLAINT_DETAIL = "complaint_detail/{complaintId}"

    fun complaintDetail(id: String) = "complaint_detail/$id"
}

private data class NavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun CampusCareRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themePrefs = remember(context) { ThemePreferences(context.applicationContext) }
    val darkPref by themePrefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = null)
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val isDark = darkPref ?: systemDark

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    TkmCampusCareTheme(darkTheme = isDark) {
        val user = currentUser
        if (user == null) {
            AuthLandingScreen(
                darkMode = isDark,
                onToggleDarkMode = { scope.launch { themePrefs.setDarkMode(!isDark) } },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            key(user.uid) {
                val vm: CampusCareViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            CampusCareViewModel(
                                studentRepo = StudentPortalRepository(db),
                                adminRepo = AdminStaffRepository(db),
                                currentUserId = user.uid,
                                currentUserEmail = user.email,
                                isEmailVerified = user.isEmailVerified,
                                googleDisplayName = user.displayName
                            )
                        }
                    }
                )

                AuthenticatedPortal(
                    vm = vm,
                    darkMode = isDark,
                    onToggleDarkMode = { next -> scope.launch { themePrefs.setDarkMode(next) } },
                    onSignOut = {
                        signOutUser(credentialManager, scope) {
                            currentUser = null
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedPortal(
    vm: CampusCareViewModel,
    darkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val profileState by vm.userProfileState.collectAsStateWithLifecycle()
    val role by vm.effectiveRole.collectAsStateWithLifecycle()
    val staffRole by vm.staffRoleState.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val banner by vm.feedbackBanner.collectAsStateWithLifecycle()

    val myComplaintsState by vm.myComplaintsState.collectAsStateWithLifecycle()
    val mySuggestionsState by vm.mySuggestionsState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val announcementsState by vm.announcementsState.collectAsStateWithLifecycle()
    val unreadCount by vm.unreadNotificationsCount.collectAsStateWithLifecycle()

    val adminComplaintsState by vm.adminComplaintsState.collectAsStateWithLifecycle()
    val staffComplaintsState by vm.staffComplaintsState.collectAsStateWithLifecycle()
    val adminSuggestionsState by vm.adminSuggestionsState.collectAsStateWithLifecycle()
    val adminUsersState by vm.adminUsersState.collectAsStateWithLifecycle()

    val categories by vm.allCategories.collectAsStateWithLifecycle()
    val departments by vm.allDepartments.collectAsStateWithLifecycle()
    val customCategories by vm.customCategoriesState.collectAsStateWithLifecycle()
    val customDepartments by vm.customDepartmentsState.collectAsStateWithLifecycle()

    val studentStats by vm.studentStats.collectAsStateWithLifecycle()
    val campusStats by vm.campusStats.collectAsStateWithLifecycle()
    val lastSubmitted by vm.lastSubmittedTracking.collectAsStateWithLifecycle()

    val selectedComplaintState by vm.selectedComplaintState.collectAsStateWithLifecycle()
    val selectedUpdatesState by vm.selectedComplaintUpdatesState.collectAsStateWithLifecycle()

    val myComplaints = (myComplaintsState as? UiState.Success)?.data ?: emptyList()
    val mySuggestions = (mySuggestionsState as? UiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
    val adminComplaints = (adminComplaintsState as? UiState.Success)?.data ?: emptyList()
    val staffComplaints = (staffComplaintsState as? UiState.Success)?.data ?: emptyList()
    val adminSuggestions = (adminSuggestionsState as? UiState.Success)?.data ?: emptyList()
    val adminUsers = (adminUsersState as? UiState.Success)?.data ?: emptyList()

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Text("Loading Civic Pulse...", style = MaterialTheme.typography.bodyMedium)
                }
            }
            return
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Connection Issue", style = MaterialTheme.typography.titleLarge)
                    Text(pState.message, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = onSignOut) { Text("Sign Out") }
                }
            }
            return
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                StudentRegistrationScreen(
                    email = vm.currentUserEmail ?: "student@tkmce.ac.in",
                    initialName = vm.googleDisplayName ?: "",
                    isBusy = busy,
                    onSubmitProfile = { name, adm, dept, sem, phone, photo ->
                        vm.saveProfile(name, adm, dept, sem, phone, photo, isNewProfile = true)
                    },
                    onSignOut = onSignOut
                )
                return
            }
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showGlobalSearch by remember { mutableStateOf(false) }

    val drawerItems = remember(role) {
        buildList {
            add(NavItem(Routes.HOME, "Home", Icons.Filled.Home))
            add(NavItem(Routes.STUDENT_DASHBOARD, "Student Dashboard", Icons.Filled.Dashboard))
            add(NavItem(Routes.REPORT, "Report Issue", Icons.Filled.ReportProblem))
            add(NavItem(Routes.TRACK, "Track Complaints", Icons.Filled.TrackChanges))
            add(NavItem(Routes.SUGGESTIONS, "Suggestions Portal", Icons.Filled.Lightbulb))
            add(NavItem(Routes.NOTIFICATIONS, "Notifications", Icons.Filled.Notifications))
            add(NavItem(Routes.CAMPUS_INFO, "Campus Info & FAQs", Icons.Filled.Info))
            add(NavItem(Routes.ANALYTICS, "Analytics & Reports", Icons.Filled.BarChart))
            if (role == UserRole.ADMIN) {
                add(NavItem(Routes.ADMIN, "Admin Dashboard", Icons.Filled.AdminPanelSettings))
            }
            if (role == UserRole.ADMIN || role == UserRole.STAFF) {
                add(NavItem(Routes.DEPARTMENT, "Department Desk", Icons.Filled.Apartment))
            }
            add(NavItem(Routes.PROFILE, "Profile & Settings", Icons.Filled.Person))
        }
    }

    val bottomItems = remember {
        listOf(
            NavItem(Routes.HOME, "Home", Icons.Filled.Home),
            NavItem(Routes.STUDENT_DASHBOARD, "Dashboard", Icons.Filled.Dashboard),
            NavItem(Routes.REPORT, "Report", Icons.Filled.ReportProblem),
            NavItem(Routes.TRACK, "Track", Icons.Filled.TrackChanges),
            NavItem(Routes.PROFILE, "Profile", Icons.Filled.Person)
        )
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
        scope.launch { drawerState.close() }
    }

    fun openComplaintDetail(complaintId: String) {
        vm.selectComplaint(complaintId)
        navController.navigate(Routes.complaintDetail(complaintId))
    }

    val mainContent: @Composable (Boolean) -> Unit = { isWideScreen ->
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!isWideScreen) {
                                Icon(Icons.Filled.School, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(22.dp))
                            }
                            Text(
                                text = "Civic Pulse",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    navigationIcon = {
                        if (!isWideScreen) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("open_drawer_button")
                            ) {
                                Icon(Icons.Filled.Menu, contentDescription = "Open navigation menu")
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showGlobalSearch = true },
                            modifier = Modifier.testTag("global_search_button")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Global search")
                        }
                        IconButton(
                            onClick = { navigateTo(Routes.NOTIFICATIONS) },
                            modifier = Modifier.testTag("top_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text("$unreadCount") }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                            }
                        }
                        IconButton(
                            onClick = { onToggleDarkMode(!darkMode) },
                            modifier = Modifier.testTag("top_dark_mode_button")
                        ) {
                            Icon(
                                imageVector = if (darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = "Toggle dark mode"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar {
                        bottomItems.forEach { item ->
                            NavigationBarItem(
                                selected = currentRoute == item.route,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                DismissibleBanner(message = banner, onDismiss = { vm.clearBanner() })

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            userName = profile?.fullName ?: "Student",
                            role = role,
                            announcements = announcements,
                            onReportIssue = { navigateTo(Routes.REPORT) },
                            onTrackComplaint = { navigateTo(Routes.TRACK) },
                            onOpenStudentDashboard = { navigateTo(Routes.STUDENT_DASHBOARD) },
                            onOpenSuggestions = { navigateTo(Routes.SUGGESTIONS) },
                            onOpenCampusInfo = { navigateTo(Routes.CAMPUS_INFO) },
                            onOpenAdmin = { navigateTo(Routes.ADMIN) },
                            onOpenDepartment = { navigateTo(Routes.DEPARTMENT) },
                            onOpenAnalytics = { navigateTo(Routes.ANALYTICS) }
                        )
                    }
                    composable(Routes.STUDENT_DASHBOARD) {
                        StudentDashboardScreen(
                            studentName = profile?.fullName ?: "Student",
                            department = profile?.department ?: "",
                            stats = studentStats,
                            recentComplaints = myComplaints,
                            recentNotifications = notifications,
                            onQuickReport = { navigateTo(Routes.REPORT) },
                            onOpenComplaint = { id -> openComplaintDetail(id) },
                            onViewAllComplaints = { navigateTo(Routes.TRACK) },
                            onViewNotifications = { navigateTo(Routes.NOTIFICATIONS) }
                        )
                    }
                    composable(Routes.REPORT) {
                        ReportComplaintScreen(
                            categories = categories,
                            departments = departments,
                            isBusy = busy,
                            lastSubmitted = lastSubmitted,
                            onClearSubmitted = { vm.clearLastSubmittedTracking() },
                            onSubmitComplaint = { anon, title, cat, dept, bldg, room, desc, prio, noticed, attName, attB64 ->
                                vm.submitComplaint(anon, title, cat, dept, bldg, room, desc, prio, noticed, attName, attB64)
                            },
                            onTrackSubmitted = { id -> openComplaintDetail(id) }
                        )
                    }
                    composable(Routes.TRACK) {
                        TrackComplaintsScreen(
                            complaints = if (role == UserRole.ADMIN) adminComplaints else myComplaints,
                            categories = categories,
                            departments = departments,
                            onOpenComplaint = { id -> openComplaintDetail(id) },
                            onReportNew = { navigateTo(Routes.REPORT) }
                        )
                    }
                    composable(Routes.SUGGESTIONS) {
                        SuggestionsScreen(
                            mySuggestions = mySuggestions,
                            isBusy = busy,
                            onSubmitSuggestion = { cat, title, desc, onDone ->
                                vm.submitSuggestion(cat, title, desc, onDone)
                            }
                        )
                    }
                    composable(Routes.NOTIFICATIONS) {
                        NotificationsScreen(
                            notifications = notifications,
                            announcements = announcements,
                            onMarkRead = { vm.markNotificationRead(it) },
                            onMarkAllRead = { vm.markAllNotificationsRead(it) },
                            onOpenComplaint = { id -> openComplaintDetail(id) }
                        )
                    }
                    composable(Routes.CAMPUS_INFO) {
                        CampusInfoScreen()
                    }
                    composable(Routes.ANALYTICS) {
                        val activeStats = if (role == UserRole.ADMIN) campusStats else studentStats
                        val csvSource = if (role == UserRole.ADMIN) adminComplaints else myComplaints
                        AnalyticsScreen(stats = activeStats, complaintsForCsv = csvSource)
                    }
                    composable(Routes.ADMIN) {
                        AdminDashboardScreen(
                            stats = campusStats,
                            complaints = adminComplaints,
                            suggestions = adminSuggestions,
                            users = adminUsers,
                            categories = categories,
                            departments = departments,
                            customCategories = customCategories,
                            customDepartments = customDepartments,
                            isBusy = busy,
                            onOpenComplaint = { id -> openComplaintDetail(id) },
                            onReviewSuggestion = { s, st, c -> vm.reviewSuggestion(s, st, c) },
                            onCreateAnnouncement = { t, m, p -> vm.createAnnouncement(t, m, p) },
                            onAddCategory = { n, d -> vm.addCustomCategory(n, d) },
                            onToggleCategory = { id, act -> vm.toggleCustomCategory(id, act) },
                            onAddDepartment = { n, d -> vm.addCustomDepartment(n, d) },
                            onToggleDepartment = { id, act -> vm.toggleCustomDepartment(id, act) },
                            onAssignStaff = { u, dept -> vm.assignDepartmentStaff(u, dept) }
                        )
                    }
                    composable(Routes.DEPARTMENT) {
                        DepartmentDashboardScreen(
                            role = role,
                            assignedStaffDepartment = staffRole?.department ?: profile?.assignedDepartment,
                            departments = departments,
                            adminComplaints = adminComplaints,
                            staffComplaints = staffComplaints,
                            onOpenComplaint = { id -> openComplaintDetail(id) }
                        )
                    }
                    composable(Routes.PROFILE) {
                        ProfileScreen(
                            profile = profile,
                            role = role,
                            myComplaints = myComplaints,
                            mySuggestions = mySuggestions,
                            darkMode = darkMode,
                            isBusy = busy,
                            onToggleDarkMode = onToggleDarkMode,
                            onUpdateProfile = { name, adm, dept, sem, phone, photo ->
                                vm.saveProfile(name, adm, dept, sem, phone, photo, isNewProfile = false)
                            },
                            onOpenComplaint = { id -> openComplaintDetail(id) },
                            onSignOut = onSignOut
                        )
                    }
                    composable(
                        route = Routes.COMPLAINT_DETAIL,
                        arguments = listOf(navArgument("complaintId") { type = NavType.StringType })
                    ) { entry ->
                        val complaintId = entry.arguments?.getString("complaintId") ?: ""
                        LaunchedEffect(complaintId) {
                            vm.selectComplaint(complaintId)
                        }
                        val selectedComplaint = (selectedComplaintState as? UiState.Success)?.data
                        val updates = (selectedUpdatesState as? UiState.Success)?.data ?: emptyList()
                        ComplaintDetailScreen(
                            complaint = selectedComplaint,
                            updates = updates,
                            role = role,
                            currentUserId = vm.currentUserId,
                            departments = departments,
                            isBusy = busy,
                            onBack = { navController.popBackStack() },
                            onAddFollowUp = { comp, msg -> vm.addFollowUp(comp, msg) },
                            onReopenComplaint = { comp, reason -> vm.reopenComplaint(comp, reason) },
                            onSubmitFeedback = { comp, r, c -> vm.submitFeedback(comp, r, c) },
                            onStaffOrAdminUpdate = { comp, st, dept, prio, resSum, msg, internal ->
                                vm.updateComplaintByStaffOrAdmin(comp, st, dept, prio, resSum, msg, internal)
                            }
                        )
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                PermanentDrawerSheet(modifier = Modifier.width(260.dp).fillMaxHeight()) {
                    SidebarContent(
                        drawerItems = drawerItems,
                        currentRoute = currentRoute,
                        unreadCount = unreadCount,
                        userName = profile?.fullName ?: "TKM Student",
                        roleLabel = role.label,
                        onNavigate = ::navigateTo
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    mainContent(true)
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
                        SidebarContent(
                            drawerItems = drawerItems,
                            currentRoute = currentRoute,
                            unreadCount = unreadCount,
                            userName = profile?.fullName ?: "TKM Student",
                            roleLabel = role.label,
                            onNavigate = ::navigateTo
                        )
                    }
                }
            ) {
                mainContent(false)
            }
        }
    }

    if (showGlobalSearch) {
        val searchableComplaints = if (role == UserRole.ADMIN) adminComplaints else myComplaints
        GlobalSearchDialog(
            complaints = searchableComplaints,
            onDismiss = { showGlobalSearch = false },
            onSelectComplaint = { id ->
                showGlobalSearch = false
                openComplaintDetail(id)
            },
            onOpenFaq = {
                showGlobalSearch = false
                navigateTo(Routes.CAMPUS_INFO)
            }
        )
    }
}

@Composable
private fun SidebarContent(
    drawerItems: List<NavItem>,
    currentRoute: String,
    unreadCount: Int,
    userName: String,
    roleLabel: String,
    onNavigate: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            color = NavyPrimary,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Civic Pulse", style = MaterialTheme.typography.titleMedium, color = androidx.compose.ui.graphics.Color.White)
                Text("$userName • $roleLabel", style = MaterialTheme.typography.labelSmall, color = androidx.compose.ui.graphics.Color(0xFF99F6E4))
            }
        }
        drawerItems.forEach { item ->
            NavigationDrawerItem(
                label = { Text(item.label) },
                selected = currentRoute == item.route,
                onClick = { onNavigate(item.route) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                badge = if (item.route == Routes.NOTIFICATIONS && unreadCount > 0) {
                    { Text("$unreadCount") }
                } else null
            )
        }
        Spacer(Modifier.size(12.dp))
        HorizontalDivider()
        Text(
            "Student Support Prototype",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun GlobalSearchDialog(
    complaints: List<Complaint>,
    onDismiss: () -> Unit,
    onSelectComplaint: (String) -> Unit,
    onOpenFaq: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val matchedComplaints = remember(complaints, q) {
        if (q.isEmpty()) complaints.take(4)
        else complaints.filter {
            it.trackingCode.contains(q, ignoreCase = true) ||
                it.title.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true)
        }.take(5)
    }
    val matchedFaqs = remember(q) {
        if (q.isEmpty()) emptyList()
        else CampusTaxonomy.faqs.filter {
            it.question.contains(q, ignoreCase = true) || it.answer.contains(q, ignoreCase = true)
        }.take(3)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Global Search") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search IDs, issues, or FAQs") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("global_search_input")
                )
                if (matchedComplaints.isEmpty() && matchedFaqs.isEmpty()) {
                    Text("No results found.", style = MaterialTheme.typography.bodySmall)
                } else {
                    matchedComplaints.forEach { c ->
                        TextButton(
                            onClick = { onSelectComplaint(c.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${c.trackingCode} — ${c.title}", maxLines = 1)
                        }
                    }
                    matchedFaqs.forEach { f ->
                        TextButton(
                            onClick = onOpenFaq,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("FAQ: ${f.question}", maxLines = 1)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
