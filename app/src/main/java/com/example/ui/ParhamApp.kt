package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.auth.AuthManager
import com.example.data.AccountingRepository
import com.example.data.OperationsRepository
import com.example.data.WorkspaceRepository
import com.example.model.ChequeStatus
import com.example.model.EquipmentKind
import com.example.model.NcStatus
import com.example.model.Workspace
import com.example.model.WorkspaceInvite
import com.example.ui.components.CertificateVerifyDialog
import com.example.ui.components.ShamsiDatePickerDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CasesScreen
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.ManageScreen
import com.example.ui.screens.WorkspaceSetupScreen
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.FailCrimson
import com.example.ui.theme.ParhamTheme
import com.example.util.NotificationHelper
import com.example.util.ShamsiCalendar
import com.example.viewmodel.MainAppViewModel
import com.example.viewmodel.SessionViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.parhamDataStore by preferencesDataStore(name = "parham_prefs")
private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")

private data class NavTabItem(
    val index: Int,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun ParhamApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val systemDark = isSystemInDarkTheme()
    val darkModeFlow = remember(context) {
        context.parhamDataStore.data.map { prefs -> prefs[KEY_DARK_MODE] ?: systemDark }
    }
    val darkTheme by darkModeFlow.collectAsStateWithLifecycle(initialValue = systemDark)

    val authUser by remember { AuthManager.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val db = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)).apply {
            try {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
            } catch (_: IllegalStateException) {
            }
        }
    }
    val workspaceRepo = remember(db) { WorkspaceRepository(db) }
    val opsRepo = remember(db) { OperationsRepository(db) }
    val acctRepo = remember(db) { AccountingRepository(db) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val onToggleDark: (Boolean) -> Unit = { enabled ->
        scope.launch {
            context.parhamDataStore.edit { it[KEY_DARK_MODE] = enabled }
        }
    }

    ParhamTheme(darkTheme = darkTheme) {
        val user = authUser
        if (user == null) {
            AuthScreen(db = db, onAuthSuccess = {})
        } else {
            key(user.uid) {
                AuthenticatedRoot(
                    user = user,
                    db = db,
                    workspaceRepo = workspaceRepo,
                    opsRepo = opsRepo,
                    acctRepo = acctRepo,
                    darkTheme = darkTheme,
                    onToggleDarkTheme = onToggleDark,
                    onSignOut = {
                        AuthManager.signOut(credentialManager = credentialManager, scope = scope)
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedRoot(
    user: FirebaseUser,
    db: FirebaseFirestore,
    workspaceRepo: WorkspaceRepository,
    opsRepo: OperationsRepository,
    acctRepo: AccountingRepository,
    darkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val sessionViewModel: SessionViewModel = viewModel(
        key = "session_${user.uid}",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SessionViewModel(workspaceRepo, user) as T
            }
        }
    )

    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
    val busyMessage by sessionViewModel.busyMessage.collectAsStateWithLifecycle()
    val feedbackMessage by sessionViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val myInvites by sessionViewModel.myInvites.collectAsStateWithLifecycle()
    val registrationLockState by sessionViewModel.registrationLockState.collectAsStateWithLifecycle()

    when (val state = sessionState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Text("در حال همگام‌سازی فضای کاری ابری...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                    Button(onClick = onSignOut) { Text("خروج و تلاش مجدد") }
                }
            }
        }
        is UiState.Success -> {
            val activeWs = state.data.activeWorkspace
            if (activeWs == null) {
                WorkspaceSetupScreen(
                    userEmail = user.email ?: "",
                    registrationLockState = registrationLockState,
                    busyMessage = busyMessage,
                    feedbackMessage = feedbackMessage,
                    onRetryConnection = { sessionViewModel.refreshRegistrationLock() },
                    onCreateWorkspace = { sessionViewModel.createWorkspace(it) },
                    onJoinByInvite = { sessionViewModel.joinWorkspaceByInvite(it) },
                    onSignOut = onSignOut
                )
            } else {
                val activeRoleKey = activeWs.rolesForUid(user.uid).sortedBy { it.ordinal }.joinToString(",") { it.name }
                key("${user.uid}_${activeWs.id}_$activeRoleKey") {
                    MainWorkspaceShell(
                        user = user,
                        db = db,
                        workspace = activeWs,
                        allWorkspaces = state.data.workspaces,
                        myInvites = myInvites,
                        sessionViewModel = sessionViewModel,
                        workspaceRepo = workspaceRepo,
                        opsRepo = opsRepo,
                        acctRepo = acctRepo,
                        feedbackMessage = feedbackMessage,
                        darkTheme = darkTheme,
                        onToggleDarkTheme = onToggleDarkTheme,
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWorkspaceShell(
    user: FirebaseUser,
    db: FirebaseFirestore,
    workspace: Workspace,
    allWorkspaces: List<Workspace>,
    myInvites: List<WorkspaceInvite>,
    sessionViewModel: SessionViewModel,
    workspaceRepo: WorkspaceRepository,
    opsRepo: OperationsRepository,
    acctRepo: AccountingRepository,
    feedbackMessage: String?,
    darkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val roleKey = workspace.rolesForUid(user.uid).sortedBy { it.ordinal }.joinToString(",") { it.name }
    val mainViewModel: MainAppViewModel = viewModel(
        key = "main_${user.uid}_${workspace.id}_$roleKey",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainAppViewModel(workspaceRepo, opsRepo, acctRepo, user.uid, workspace) as T
            }
        }
    )
    LaunchedEffect(context, mainViewModel) {
        mainViewModel.attachContext(context)
    }

    SideEffect {
        mainViewModel.syncWorkspace(workspace)
    }

    LaunchedEffect(workspace.id) {
        sessionViewModel.ensureAdminLockOnActiveWorkspace(workspace)
    }

    LaunchedEffect(
        workspace.id,
        workspace.memberUids,
        workspace.adminUids,
        workspace.accountantUids,
        workspace.inspectorUids,
        workspace.instructorUids
    ) {
        if (mainViewModel.isAdmin || mainViewModel.isFinanceUser) {
            sessionViewModel.syncTeamAccessSilently(workspace)
        }
    }

    val clientsState by mainViewModel.clientsState.collectAsStateWithLifecycle()
    val staffState by mainViewModel.staffState.collectAsStateWithLifecycle()
    val servicesState by mainViewModel.effectiveServicesState.collectAsStateWithLifecycle()
    val equipmentState by mainViewModel.equipmentState.collectAsStateWithLifecycle()
    val casesState by mainViewModel.casesState.collectAsStateWithLifecycle()
    val coursesState by mainViewModel.coursesState.collectAsStateWithLifecycle()
    val publicExamsState by mainViewModel.publicExamsState.collectAsStateWithLifecycle()
    val ncState by mainViewModel.ncState.collectAsStateWithLifecycle()
    val pettyCashState by mainViewModel.pettyCashState.collectAsStateWithLifecycle()
    val journalsState by mainViewModel.journalsState.collectAsStateWithLifecycle()
    val chequesState by mainViewModel.chequesState.collectAsStateWithLifecycle()
    val suppliersState by mainViewModel.suppliersState.collectAsStateWithLifecycle()
    val purchasesState by mainViewModel.purchasesState.collectAsStateWithLifecycle()
    val toastMessage by mainViewModel.toastMessage.collectAsStateWithLifecycle()
    val customDateOverride by mainViewModel.customDateOverride.collectAsStateWithLifecycle()

    val clients = (clientsState as? UiState.Success)?.data ?: emptyList()
    val staff = (staffState as? UiState.Success)?.data ?: emptyList()
    val services = (servicesState as? UiState.Success)?.data ?: emptyList()
    val equipment = (equipmentState as? UiState.Success)?.data ?: emptyList()
    val cases = (casesState as? UiState.Success)?.data ?: emptyList()
    val courses = (coursesState as? UiState.Success)?.data ?: emptyList()
    val publicExams = (publicExamsState as? UiState.Success)?.data ?: emptyList()
    val nonConformities = (ncState as? UiState.Success)?.data ?: emptyList()
    val pettyCash = (pettyCashState as? UiState.Success)?.data ?: emptyList()
    val journals = (journalsState as? UiState.Success)?.data ?: emptyList()
    val cheques = (chequesState as? UiState.Success)?.data ?: emptyList()
    val suppliers = (suppliersState as? UiState.Success)?.data ?: emptyList()
    val purchases = (purchasesState as? UiState.Success)?.data ?: emptyList()

    val navItems = remember(
        mainViewModel.isFinanceUser,
        mainViewModel.canEditCaseFieldInspection,
        mainViewModel.canEditCourseAttendanceAndScores
    ) {
        buildList {
            if (mainViewModel.isFinanceUser) {
                add(NavTabItem(0, "داشبورد", Icons.Default.Dashboard, "nav_dashboard"))
            }
            if (mainViewModel.canEditCaseFieldInspection) {
                add(NavTabItem(1, "پرونده‌ها", Icons.Default.Assignment, "nav_cases"))
            }
            if (mainViewModel.canEditCourseAttendanceAndScores) {
                add(NavTabItem(2, "آموزش", Icons.Default.School, "nav_courses"))
            }
            if (mainViewModel.isFinanceUser) {
                add(NavTabItem(3, "مالی", Icons.Default.AccountBalance, "nav_finance"))
                add(NavTabItem(4, "مدیریت", Icons.Default.Settings, "nav_manage"))
            }
        }
    }
    val defaultNavTab = navItems.firstOrNull()?.index ?: -1

    var selectedNavTab by rememberSaveable { mutableIntStateOf(defaultNavTab) }
    LaunchedEffect(navItems) {
        val validIndices = navItems.map { it.index }
        if (validIndices.isNotEmpty() && selectedNavTab !in validIndices) {
            selectedNavTab = validIndices.first()
        }
    }
    var extraSnackbar by remember { mutableStateOf<String?>(null) }
    var showGlobalDatePicker by remember { mutableStateOf(false) }
    var showCertVerifyDialog by remember { mutableStateOf(false) }
    var showAccountMenuDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage, feedbackMessage, extraSnackbar) {
        val msg = toastMessage ?: feedbackMessage ?: extraSnackbar
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            if (toastMessage != null) mainViewModel.clearToast()
            if (feedbackMessage != null) sessionViewModel.clearFeedback()
            if (extraSnackbar != null) extraSnackbar = null
        }
    }

    // Notification summary alert when alerts exist (Finance/Admin only)
    var hasNotifPerm by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPerm = granted
    }
    var notifiedOnce by remember { mutableStateOf(false) }

    val today = remember { ShamsiCalendar.todayShamsi() }
    val alertCount = remember(mainViewModel.isFinanceUser, cases, nonConformities, equipment, cheques) {
        if (!mainViewModel.isFinanceUser) 0
        else {
            val ncCount = nonConformities.count { it.statusEnum() == NcStatus.OPEN && it.dueDateShamsi <= today }
            val calCount = equipment.count {
                it.kindEnum() == EquipmentKind.LAB_INSTRUMENT &&
                    it.calibrationExpiryShamsi.isNotBlank() &&
                    ShamsiCalendar.daysBetweenShamsi(today, it.calibrationExpiryShamsi) <= 30
            }
            val chqCount = cheques.count {
                it.statusEnum() == ChequeStatus.PENDING &&
                    ShamsiCalendar.daysBetweenShamsi(today, it.dueDateShamsi) <= 7
            }
            val certCount = cases.count {
                it.stage == 4 && !it.renewed && it.validUntilShamsi.isNotBlank() &&
                    ShamsiCalendar.daysBetweenShamsi(today, it.validUntilShamsi) <= 30
            }
            ncCount + calCount + chqCount + certCount
        }
    }

    LaunchedEffect(mainViewModel.isFinanceUser, alertCount, hasNotifPerm) {
        if (mainViewModel.isFinanceUser && !notifiedOnce && alertCount > 0 && hasNotifPerm) {
            notifiedOnce = true
            NotificationHelper.postSummaryAlertIfPermitted(
                context = context,
                alertCount = alertCount,
                summaryText = "سررسید عدم انطباق، کالیبراسیون، چک یا تمدید گواهینامه در ${workspace.name} نیازمند بررسی است."
            )
        }
    }

    if (defaultNavTab >= 0 && selectedNavTab != defaultNavTab) {
        BackHandler { selectedNavTab = defaultNavTab }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 480.dp)
        val isCompactHeight = maxHeight < 580.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                workspace.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isCompactHeight) {
                                Text(
                                    mainViewModel.userRolesLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        if (mainViewModel.isFinanceUser) {
                            IconButton(
                                onClick = { showCertVerifyDialog = true },
                                modifier = Modifier.testTag("topbar_verify_cert_button")
                            ) {
                                Icon(
                                    Icons.Default.VerifiedUser,
                                    contentDescription = "استعلام آنلاین اصالت گواهینامه",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { showGlobalDatePicker = true }) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = "تنظیم تاریخ ثبت دلخواه (عطف به ماسبق)",
                                    tint = if (customDateOverride != null) AmberSecondary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                                IconButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                    Icon(Icons.Default.Notifications, contentDescription = "فعال‌سازی یادآورها")
                                }
                            }
                        } else {
                            IconButton(
                                onClick = { showAccountMenuDialog = true },
                                modifier = Modifier.testTag("topbar_account_menu_button")
                            ) {
                                Icon(
                                    Icons.Default.AccountCircle,
                                    contentDescription = "حساب کاربری و خروج",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!isWideScreen && navItems.size > 1) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Bottom)
                        )
                    ) {
                        navItems.forEach { item ->
                            NavigationBarItem(
                                selected = selectedNavTab == item.index,
                                onClick = { selectedNavTab = item.index },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = {
                                    Text(
                                        item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (isWideScreen && navItems.size > 1) {
                    NavigationRail {
                        navItems.forEach { item ->
                            NavigationRailItem(
                                selected = selectedNavTab == item.index,
                                onClick = { selectedNavTab = item.index },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = {
                                    Text(
                                        item.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize().imePadding()) {
                    if (mainViewModel.isFinanceUser && customDateOverride != null) {
                        Surface(
                            color = AmberSecondary.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    ShamsiCalendar.toPersianDigits("حالت ثبت دلخواه فعال: ${customDateOverride}"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberSecondary
                                )
                                TextButton(onClick = { mainViewModel.setCustomDateOverride(null) }) {
                                    Text("بازگشت به امروز", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when {
                            selectedNavTab == 0 && mainViewModel.isFinanceUser -> DashboardScreen(
                                db = db,
                                workspace = workspace,
                                userRole = mainViewModel.userRole,
                                userRolesLabel = mainViewModel.userRolesLabel,
                                isFinanceUser = mainViewModel.isFinanceUser,
                                cases = cases,
                                courses = courses,
                                nonConformities = nonConformities,
                                equipment = equipment,
                                journals = journals,
                                cheques = cheques,
                                onNavigateCases = { selectedNavTab = 1 },
                                onNavigateCourses = { selectedNavTab = 2 }
                            )
                            selectedNavTab == 1 && mainViewModel.canEditCaseFieldInspection -> CasesScreen(
                                viewModel = mainViewModel,
                                workspace = workspace,
                                cases = cases,
                                clients = clients,
                                services = services,
                                staff = staff,
                                equipment = equipment
                            )
                            selectedNavTab == 2 && mainViewModel.canEditCourseAttendanceAndScores -> CoursesScreen(
                                viewModel = mainViewModel,
                                workspace = workspace,
                                courses = courses,
                                publicExams = publicExams,
                                clients = clients,
                                staff = staff
                            )
                            selectedNavTab == 3 && mainViewModel.isFinanceUser -> FinanceScreen(
                                viewModel = mainViewModel,
                                workspace = workspace,
                                cases = cases,
                                courses = courses,
                                staff = staff,
                                pettyCash = pettyCash,
                                journals = journals,
                                cheques = cheques,
                                suppliers = suppliers,
                                purchases = purchases
                            )
                            selectedNavTab == 4 && mainViewModel.isFinanceUser -> ManageScreen(
                                viewModel = mainViewModel,
                                sessionViewModel = sessionViewModel,
                                workspace = workspace,
                                allWorkspaces = allWorkspaces,
                                userEmail = user.email ?: "",
                                myInvites = myInvites,
                                clients = clients,
                                equipment = equipment,
                                cases = cases,
                                nonConformities = nonConformities,
                                staff = staff,
                                services = services,
                                courses = courses,
                                pettyCash = pettyCash,
                                journals = journals,
                                cheques = cheques,
                                suppliers = suppliers,
                                purchases = purchases,
                                darkTheme = darkTheme,
                                onToggleDarkTheme = onToggleDarkTheme,
                                onShowMessage = { extraSnackbar = it },
                                onSignOut = onSignOut
                            )
                            else -> Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "نقش فعالی برای نمایش این بخش در حساب شما تعریف نشده است. با مدیر شرکت تماس بگیرید.",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGlobalDatePicker && mainViewModel.isFinanceUser) {
        ShamsiDatePickerDialog(
            initialDate = customDateOverride ?: ShamsiCalendar.todayShamsi(),
            title = "تنظیم تاریخ ثبت دلخواه (عطف به ماسبق)",
            onDismiss = { showGlobalDatePicker = false },
            onConfirm = { picked ->
                mainViewModel.setCustomDateOverride(picked)
                showGlobalDatePicker = false
                extraSnackbar = ShamsiCalendar.toPersianDigits("تاریخ ثبت سیستم به $picked تغییر یافت.")
            }
        )
    }

    if (showCertVerifyDialog && mainViewModel.isFinanceUser) {
        CertificateVerifyDialog(
            db = db,
            localCases = cases,
            localCourses = courses,
            workspaceName = workspace.name,
            onDismiss = { showCertVerifyDialog = false }
        )
    }

    if (showAccountMenuDialog) {
        AlertDialog(
            onDismissRequest = { showAccountMenuDialog = false },
            title = { Text("حساب کاربری", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        workspace.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "نقش‌های فعال: ${mainViewModel.userRolesLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (!user.email.isNullOrBlank()) {
                        Text(
                            user.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.DarkMode, contentDescription = null)
                            Text("حالت تاریک (Dark Mode)")
                        }
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = onToggleDarkTheme
                        )
                    }
                    if (allWorkspaces.size > 1) {
                        HorizontalDivider()
                        Text(
                            "تغییر شرکت / فضای کاری:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        allWorkspaces.forEach { ws ->
                            val isSelectedWs = ws.id == workspace.id
                            OutlinedButton(
                                onClick = {
                                    sessionViewModel.selectWorkspace(ws.id)
                                    showAccountMenuDialog = false
                                },
                                enabled = !isSelectedWs,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSelectedWs) "${ws.name} (فعال)" else ws.name)
                            }
                        }
                    }
                    HorizontalDivider()
                    Button(
                        onClick = {
                            showAccountMenuDialog = false
                            onSignOut()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FailCrimson),
                        modifier = Modifier.fillMaxWidth().testTag("restricted_account_signout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("خروج از حساب گوگل")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountMenuDialog = false }) { Text("بستن") }
            }
        )
    }
}
