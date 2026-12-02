package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RegistrationLockState
import com.example.data.WorkspaceRepository
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.Workspace
import com.example.model.WorkspaceInvite
import com.example.util.CloudSyncHelper
import com.example.util.CloudSyncStatus
import com.example.util.CloudSyncTracker
import com.example.util.toPersianFirestoreMessage
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SessionData(
    val profile: UserProfile?,
    val workspaces: List<Workspace>,
    val activeWorkspace: Workspace?
)

class SessionViewModel(
    private val workspaceRepo: WorkspaceRepository,
    private val currentUser: FirebaseUser,
    private val syncTracker: CloudSyncTracker? = null
) : ViewModel() {

    private val uid = currentUser.uid

    val cloudSyncStatus: StateFlow<CloudSyncStatus> =
        (syncTracker ?: CloudSyncTracker()).status

    private val sessionRestartTrigger = MutableStateFlow(0)

    private val _busyMessage = MutableStateFlow<String?>(null)
    val busyMessage: StateFlow<String?> = _busyMessage.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _registrationLockState = MutableStateFlow<RegistrationLockState>(RegistrationLockState.Checking)
    val registrationLockState: StateFlow<RegistrationLockState> = _registrationLockState.asStateFlow()

    private var lockEnsuredForWorkspaceId: String? = null

    init {
        viewModelScope.launch {
            workspaceRepo.ensureUserProfile(currentUser)
        }
        refreshRegistrationLock()
    }

    fun refreshRegistrationLock() {
        viewModelScope.launch {
            _registrationLockState.value = RegistrationLockState.Checking
            _registrationLockState.value = workspaceRepo.checkServerRegistrationLock(uid)
        }
    }

    fun retrySessionSync() {
        viewModelScope.launch {
            workspaceRepo.nudgeNetworkEnable()
            sessionRestartTrigger.value += 1
        }
        refreshRegistrationLock()
    }

    fun ensureAdminLockOnActiveWorkspace(workspace: Workspace) {
        if (lockEnsuredForWorkspaceId == workspace.id) return
        lockEnsuredForWorkspaceId = workspace.id
        viewModelScope.launch {
            workspaceRepo.ensureAdminLockIfOwner(workspace)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val sessionState: StateFlow<UiState<SessionData>> = sessionRestartTrigger.flatMapLatest {
        combine(
            workspaceRepo.observeUserProfile(uid).catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(null)
            },
            workspaceRepo.observeWorkspaces(uid)
        ) { profile, workspaces ->
            val active = workspaces.firstOrNull { it.id == profile?.activeWorkspaceId }
                ?: workspaces.firstOrNull()
            UiState.Success(SessionData(profile, workspaces, active)) as UiState<SessionData>
        }.retryWhen { error, attempt ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) return@retryWhen false
            val isPermission = fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            if (fsErr?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED) {
                workspaceRepo.refreshAuthToken()
            }
            val shouldRetry = if (isPermission) {
                attempt < 2L
            } else {
                CloudSyncHelper.isRetryableFirestoreError(error) && attempt < 500L
            }
            if (shouldRetry) {
                delay(CloudSyncHelper.computeSyncRetryDelayMs(attempt))
                true
            } else {
                false
            }
        }.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w("SessionVM", "Error observing session", root)
            emit(UiState.Error(root.toPersianFirestoreMessage()))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val myInvites: StateFlow<List<WorkspaceInvite>> = sessionRestartTrigger.flatMapLatest {
        workspaceRepo.observeMyInvites(uid)
            .retryWhen { error, attempt ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) return@retryWhen false
                if (fsErr?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED) {
                    workspaceRepo.refreshAuthToken()
                }
                val isPermission = fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                val shouldRetry = if (isPermission) false else CloudSyncHelper.isRetryableFirestoreError(error) && attempt < 500L
                if (shouldRetry) {
                    delay(CloudSyncHelper.computeSyncRetryDelayMs(attempt))
                    true
                } else {
                    false
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun createWorkspace(companyName: String) {
        viewModelScope.launch {
            _feedbackMessage.value = null
            _busyMessage.value = "در حال ایجاد فضای کاری شرکت..."
            val res = workspaceRepo.createWorkspace(
                companyName = companyName,
                displayName = currentUser.displayName ?: "مدیرعامل",
                email = currentUser.email ?: ""
            )
            _busyMessage.value = null
            res.onFailure {
                _feedbackMessage.value = it.toPersianFirestoreMessage()
                refreshRegistrationLock()
            }
            res.onSuccess { _feedbackMessage.value = "فضای کاری شرکت با استانداردهای کامل آماده شد." }
        }
    }

    fun joinWorkspaceByInvite(inviteCode: String) {
        viewModelScope.launch {
            _feedbackMessage.value = null
            _busyMessage.value = "در حال بررسی کد دعوت و عضویت..."
            val res = workspaceRepo.joinWorkspaceByInvite(
                inviteCode = inviteCode,
                displayName = currentUser.displayName ?: "",
                email = currentUser.email ?: ""
            )
            _busyMessage.value = null
            res.onFailure { _feedbackMessage.value = it.toPersianFirestoreMessage() }
            res.onSuccess { _feedbackMessage.value = "با موفقیت به تیم شرکت متصل شدید." }
        }
    }

    fun selectWorkspace(workspaceId: String) {
        viewModelScope.launch {
            workspaceRepo.setActiveWorkspace(uid, workspaceId)
        }
    }

    fun createInvite(workspace: Workspace, role: UserRole) {
        viewModelScope.launch {
            val res = workspaceRepo.createInvite(workspace, role)
            res.onSuccess { code -> _feedbackMessage.value = "کد دعوت جدید ساخته شد: $code" }
            res.onFailure { _feedbackMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deactivateInvite(inviteId: String) {
        viewModelScope.launch {
            workspaceRepo.deactivateInvite(inviteId)
        }
    }

    fun updateWorkspaceSettings(wsId: String, fields: Map<String, Any?>) {
        viewModelScope.launch {
            val res = workspaceRepo.updateWorkspaceSettings(wsId, fields)
            res.onSuccess { _feedbackMessage.value = "تنظیمات شرکت با موفقیت ذخیره شد." }
            res.onFailure { _feedbackMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun syncTeamAccessSilently(workspace: Workspace) {
        viewModelScope.launch {
            val delays = listOf(0L, 2_000L, 5_000L)
            for (waitMs in delays) {
                if (waitMs > 0L) delay(waitMs)
                val res = workspaceRepo.syncMembershipToSubcollections(
                    wsId = workspace.id,
                    memberUids = workspace.memberUids,
                    financeUids = workspace.financeUids()
                )
                if (res.isSuccess) break
                val err = res.exceptionOrNull() ?: break
                if (!CloudSyncHelper.isRetryableFirestoreError(err)) break
            }
        }
    }

    fun syncTeamAccess(workspace: Workspace) {
        viewModelScope.launch {
            _busyMessage.value = "در حال همگام‌سازی دسترسی اعضای تیم..."
            val res = workspaceRepo.syncMembershipToSubcollections(
                wsId = workspace.id,
                memberUids = workspace.memberUids,
                financeUids = workspace.financeUids()
            )
            _busyMessage.value = null
            res.onSuccess { _feedbackMessage.value = "دسترسی تمام پرونده‌ها و اسناد همگام‌سازی شد." }
            res.onFailure { _feedbackMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun restoreDefaultCompanySettings(wsId: String) {
        viewModelScope.launch {
            _busyMessage.value = "در حال بازگردانی تنظیمات به پیش‌فرض..."
            val res = workspaceRepo.restoreDefaultSettings(wsId)
            _busyMessage.value = null
            res.onSuccess { _feedbackMessage.value = "تنظیمات مالی و متن شرایط به حالت پیش‌فرض بازگردانی شد." }
            res.onFailure { _feedbackMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun restoreDefaultServiceTemplates(workspace: Workspace) {
        viewModelScope.launch {
            _busyMessage.value = "در حال بازگردانی ۷ قالب خدمت استاندارد..."
            val res = workspaceRepo.restoreDefaultServices(workspace)
            _busyMessage.value = null
            res.onSuccess { _feedbackMessage.value = "قالب‌ها و چک‌لیست‌های استاندارد بدون حذف پرونده‌ها بازگردانی شدند." }
            res.onFailure { _feedbackMessage.value = it.toPersianFirestoreMessage() }
        }
    }
}
