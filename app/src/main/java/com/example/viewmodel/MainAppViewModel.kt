package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountingRepository
import com.example.data.AdminOfficeRepository
import com.example.data.ContractingRepository
import com.example.data.DefaultTemplates
import com.example.data.OperationsRepository
import com.example.data.WorkspaceRepository
import com.example.model.AnnualTaxDossierSummary
import com.example.model.BankAccount
import com.example.model.CaseExpense
import com.example.model.CasePhoto
import com.example.model.CaseProjectPlan
import com.example.model.ChequeDirection
import com.example.model.ChequeItem
import com.example.model.ChequeStatus
import com.example.model.Client
import com.example.model.ContractBoqItem
import com.example.model.ContractPnlSummary
import com.example.model.ContractProject
import com.example.model.ContractServiceDomain
import com.example.model.ContractStatus
import com.example.model.ContractType
import com.example.model.CostCenter
import com.example.model.CourseAttendee
import com.example.model.CourseExpense
import com.example.model.CourseFeeSplitAllocation
import com.example.model.CoursePartyInvoice
import com.example.model.CourseStatus
import com.example.model.DailySiteLog
import com.example.model.EquipmentItem
import com.example.model.EquipmentKind
import com.example.model.ExamAttempt
import com.example.model.ExamQuestion
import com.example.model.FiscalYearConfig
import com.example.model.FixedAsset
import com.example.model.InspectionCase
import com.example.model.InspectionLicenseItem
import com.example.model.InspectionReportFilter
import com.example.model.JournalEntry
import com.example.model.JournalLine
import com.example.model.LeaveApprovalStatus
import com.example.model.LeaveMissionRequest
import com.example.model.LeaveMissionType
import com.example.model.LetterType
import com.example.model.LineItem
import com.example.model.MeetingMinutes
import com.example.model.MultiColumnTrialBalanceRow
import com.example.model.NcLogItem
import com.example.model.NcStatus
import com.example.model.computeInvoiceTotals
import com.example.model.NonConformity
import com.example.model.OfficeLetter
import com.example.model.OfficeTask
import com.example.model.OfficeTaskStatus
import com.example.model.PaymentRecord
import com.example.model.PayrollRun
import com.example.model.PayrollSlip
import com.example.model.PayrollStatus
import com.example.model.PettyCashTx
import com.example.model.PettyCashType
import com.example.model.ProgressStatement
import com.example.model.PublicCertificate
import com.example.model.PublicExam
import com.example.model.PublicExamParticipant
import com.example.model.PurchaseInvoice
import com.example.model.Quarterly169Summary
import com.example.model.ServiceTemplate
import com.example.model.StaffLoan
import com.example.model.StaffMember
import com.example.model.StaffPermission
import com.example.model.StatementStatus
import com.example.model.SubcontractAgreement
import com.example.model.SubcontractStatement
import com.example.model.Supplier
import com.example.model.TafziliOpeningBalanceItem
import com.example.model.TafziliParty
import com.example.model.TafziliPartyType
import com.example.model.TestResultItem
import com.example.model.TrainingCourse
import com.example.model.UserRole
import com.example.model.Workspace
import com.example.model.buildCaseInvoiceJournalLines
import com.example.model.buildDepreciationJournalLines
import com.example.model.buildOpeningBalanceJournalLines
import com.example.model.buildMoadianInvoiceRows
import com.example.model.buildPayrollDisbursementJournalLines
import com.example.model.buildPayrollJournalLines
import com.example.model.buildPrepaymentReceiptJournalLines
import com.example.model.buildQuarterly169Summary
import com.example.model.buildRetentionReleaseJournalLines
import com.example.model.buildStaffLoanGrantJournalLines
import com.example.model.buildStatementApprovalJournalLines
import com.example.model.buildStatementPaymentJournalLines
import com.example.model.buildSubcontractPaymentJournalLines
import com.example.model.buildSubcontractStatementJournalLines
import com.example.model.computeAnnualTaxDossier
import com.example.model.computeAssetAnnualDepreciation
import com.example.model.computeContractPnl
import com.example.model.computeMultiColumnTrialBalance
import com.example.model.computePayrollSlip
import com.example.model.findCasesMissingInvoiceJournal
import com.example.model.hasActiveCaseInvoiceJournal
import com.example.model.nextCaseSequence
import com.example.model.nextContractCode
import com.example.model.nextMinuteNumber
import com.example.model.nextOfficeLetterNumber
import com.example.model.safeEnumOf
import com.example.util.CloudProbeResult
import com.example.util.CloudSyncHelper
import com.example.util.CloudSyncKind
import com.example.util.CloudSyncStatus
import com.example.util.CloudSyncTracker
import com.example.util.ErpPdfGenerator
import com.example.util.ExamMessagingHelper
import com.example.util.FullArchiveExporter
import com.example.util.FullArchiveProgress
import com.example.util.FullArchiveResult
import com.example.util.PdfGenerator
import com.example.util.QrHelper
import com.example.util.ShamsiCalendar
import com.example.util.TaxComplianceExporter
import com.example.util.toPersianFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.round

class MainAppViewModel(
    private val workspaceRepo: WorkspaceRepository,
    private val opsRepo: OperationsRepository,
    private val acctRepo: AccountingRepository,
    val currentUserId: String,
    initialWorkspace: Workspace,
    private val syncTracker: CloudSyncTracker? = null,
    private val contractingRepo: ContractingRepository? = null,
    private val adminOfficeRepo: AdminOfficeRepository? = null
) : ViewModel() {

    private val wsId = initialWorkspace.id
    private val _workspace = MutableStateFlow(initialWorkspace)
    val workspace: Workspace
        get() = _workspace.value

    private val activeSyncTracker = syncTracker ?: CloudSyncTracker()
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = activeSyncTracker.status

    private val syncRestartTrigger = MutableStateFlow(0)
    private var networkObserverJob: Job? = null
    private var certAutoSyncJob: Job? = null
    private val inMemorySyncedCertSigs = mutableSetOf<String>()

    fun hasPerm(perm: StaffPermission): Boolean = workspace.hasPermission(currentUserId, perm)

    val userRoles: Set<UserRole> = initialWorkspace.rolesForUid(currentUserId)
    val userRole: UserRole = initialWorkspace.roleForUid(currentUserId)
    val userRolesLabel: String = initialWorkspace.rolesLabelForUid(currentUserId)
    val isAdmin: Boolean = UserRole.ADMIN in userRoles
    val isAccountant: Boolean = UserRole.ACCOUNTANT in userRoles
    val isProjectManager: Boolean = UserRole.PROJECT_MANAGER in userRoles
    val isAdminOfficer: Boolean = UserRole.ADMIN_OFFICER in userRoles
    val isInspector: Boolean = UserRole.INSPECTOR in userRoles
    val isInstructor: Boolean = UserRole.INSTRUCTOR in userRoles

    val canViewDashboard: Boolean = hasPerm(StaffPermission.DASHBOARD)
    val canViewCases: Boolean = hasPerm(StaffPermission.CASES_VIEW) ||
        hasPerm(StaffPermission.CASE_FINANCE) ||
        hasPerm(StaffPermission.CASE_FIELD)
    val canManageCaseFinance: Boolean = hasPerm(StaffPermission.CASE_FINANCE)
    val canEditCaseFieldInspection: Boolean = hasPerm(StaffPermission.CASE_FIELD)
    val canEditContractingOps: Boolean = hasPerm(StaffPermission.CONTRACTING_OPS)
    val canManageContractFinancials: Boolean = hasPerm(StaffPermission.CONTRACTING_FINANCE)
    val canAccessContracting: Boolean = canEditContractingOps || canManageContractFinancials
    val canViewCourses: Boolean = hasPerm(StaffPermission.COURSES_VIEW) ||
        hasPerm(StaffPermission.COURSE_MANAGE) ||
        hasPerm(StaffPermission.COURSE_TEACH)
    val canCreateOrManageCourses: Boolean = hasPerm(StaffPermission.COURSE_MANAGE)
    val canManageCourses: Boolean = canCreateOrManageCourses
    val canEditCourseAttendanceAndScores: Boolean = hasPerm(StaffPermission.COURSE_TEACH) || canCreateOrManageCourses
    val canManageLettersAndOfficeAssets: Boolean = hasPerm(StaffPermission.LETTERS_MEETINGS)
    val canManageOfficeAssets: Boolean = hasPerm(StaffPermission.EQUIPMENT_OFFICE)
    val canManageOfficeTasks: Boolean = hasPerm(StaffPermission.OFFICE_TASKS)
    val canSubmitLeaveRequests: Boolean = hasPerm(StaffPermission.LEAVE_SELF) || hasPerm(StaffPermission.REVIEW_LEAVES)
    val canApproveLeaves: Boolean = hasPerm(StaffPermission.REVIEW_LEAVES)
    val canManagePayroll: Boolean = hasPerm(StaffPermission.PAYROLL)
    val canAccessAccounting: Boolean = hasPerm(StaffPermission.ACCOUNTING)
    val canViewPettyCash: Boolean = canAccessAccounting || hasPerm(StaffPermission.PETTY_CASH_SELF)
    val canManageClients: Boolean = hasPerm(StaffPermission.CLIENTS_MANAGE)
    val canManageLabEquipment: Boolean = hasPerm(StaffPermission.EQUIPMENT_LAB)
    val canManageServicesAndSettings: Boolean = hasPerm(StaffPermission.SERVICES_SETTINGS)
    val canManageTeam: Boolean = hasPerm(StaffPermission.TEAM_MANAGE)

    val isFinanceUser: Boolean = canAccessAccounting ||
        canManageCaseFinance ||
        canManageContractFinancials ||
        canCreateOrManageCourses ||
        canManagePayroll
    val canAccessOperationsHub: Boolean = canViewCases || canAccessContracting || canViewCourses
    val canAccessAdminOffice: Boolean = canManageLettersAndOfficeAssets ||
        canManagePayroll ||
        canSubmitLeaveRequests ||
        canApproveLeaves ||
        canManageOfficeTasks ||
        canManageOfficeAssets
    val canAccessManageScreen: Boolean = canManageClients ||
        canManageLabEquipment ||
        canManageOfficeAssets ||
        canEditCaseFieldInspection ||
        canEditContractingOps ||
        canManageServicesAndSettings ||
        canManageTeam

    private var attachedAppContext: Context? = null

    fun attachContext(context: Context) {
        val appCtx = context.applicationContext
        attachedAppContext = appCtx
        FullArchiveExporter.refreshPinnedLabel(appCtx, workspace.name)
        val initialNet = CloudSyncHelper.inspectNetworkStatus(appCtx)
        activeSyncTracker.updateNetworkStatus(initialNet)
        if (networkObserverJob == null) {
            networkObserverJob = viewModelScope.launch {
                var initialized = false
                var wasOnline = false
                var prevVpn = false
                CloudSyncHelper.observeNetworkEvents(appCtx).collect { net ->
                    activeSyncTracker.updateNetworkStatus(net)
                    val isOnlineNow = net.isOnline
                    if (!initialized) {
                        initialized = true
                        wasOnline = isOnlineNow
                        prevVpn = net.isVpnActive
                    } else {
                        val recoveredConnectivity = !wasOnline && isOnlineNow
                        val vpnSwitched = net.isVpnActive != prevVpn
                        wasOnline = isOnlineNow
                        prevVpn = net.isVpnActive
                        if (recoveredConnectivity || vpnSwitched) {
                            workspaceRepo.nudgeNetworkEnable()
                            if (isOnlineNow) {
                                schedulePendingCertificateAutoSync(initialDelayMs = 1_500L)
                            }
                        }
                    }
                }
            }
        }
        if (initialNet.isOnline) {
            schedulePendingCertificateAutoSync(initialDelayMs = 2_800L)
        }
    }

    fun onAppResumed() {
        attachedAppContext?.let { ctx ->
            activeSyncTracker.updateNetworkStatus(CloudSyncHelper.inspectNetworkStatus(ctx))
        }
        viewModelScope.launch {
            workspaceRepo.nudgeNetworkEnable()
        }
    }

    fun forceResyncWithCloud(silent: Boolean = false) {
        viewModelScope.launch {
            forceResyncWithCloudInternal(silent = silent)
        }
    }

    private suspend fun forceResyncWithCloudInternal(silent: Boolean) {
        attachedAppContext?.let { ctx ->
            activeSyncTracker.updateNetworkStatus(CloudSyncHelper.inspectNetworkStatus(ctx))
        }
        val probe = workspaceRepo.forceReconnectAndProbe(wsId)
        syncRestartTrigger.value += 1
        if (probe is CloudProbeResult.Synced && isFinanceUser) {
            workspaceRepo.syncMembershipToSubcollections(
                wsId = wsId,
                memberUids = workspace.memberUids,
                financeUids = workspace.financeUids()
            )
            schedulePendingCertificateAutoSync(initialDelayMs = 400L)
        }
        if (!silent) {
            _toastMessage.value = when (probe) {
                is CloudProbeResult.Synced -> {
                    val msStr = ShamsiCalendar.toPersianDigits(probe.latencyMs.toString())
                    if (probe.pendingFlushed) {
                        "همگام‌سازی ابری با موفقیت انجام شد (تاخیر سرور: $msStr میلی‌ثانیه)."
                    } else {
                        "اتصال به سرور برقرار شد ($msStr میلی‌ثانیه)؛ تغییرات در حال همگام‌سازی است."
                    }
                }
                is CloudProbeResult.AuthExpired -> probe.message
                is CloudProbeResult.PermissionDenied -> probe.message
                is CloudProbeResult.NetworkOrVpnBlocked -> probe.message
            }
        }
    }

    fun syncWorkspace(latest: Workspace) {
        if (latest.id == wsId && latest != _workspace.value) {
            _workspace.value = latest
        }
    }

    data class LiveArchiveStatus(
        val lastSavedDest: String = "",
        val lastError: String = "",
        val lastUpdatedAt: String = ""
    )

    private val _liveArchiveStatus = MutableStateFlow(LiveArchiveStatus())
    val liveArchiveStatus: StateFlow<LiveArchiveStatus> = _liveArchiveStatus.asStateFlow()

    private fun recordLiveResult(result: Result<String>) {
        result.onSuccess { dest ->
            _liveArchiveStatus.value = LiveArchiveStatus(
                lastSavedDest = dest,
                lastError = "",
                lastUpdatedAt = ShamsiCalendar.nowTimeStr()
            )
        }.onFailure { err ->
            val msg = err.message?.takeIf { it.isNotBlank() } ?: "خطا در ذخیره خودکار فایل در پوشه"
            Log.w("MainAppViewModel", "Live archive error: $msg", err)
            _liveArchiveStatus.value = LiveArchiveStatus(
                lastSavedDest = _liveArchiveStatus.value.lastSavedDest,
                lastError = msg,
                lastUpdatedAt = ShamsiCalendar.nowTimeStr()
            )
            _toastMessage.value = "خطا در ذخیره خودکار پوشه: $msg"
        }
    }

    private fun launchLiveArchive(block: suspend (Context) -> Result<String>?) {
        if (!isFinanceUser) return
        val ctx = attachedAppContext
        if (ctx == null) {
            Log.w("MainAppViewModel", "launchLiveArchive skipped: attachedAppContext is null")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val res = block(ctx)
                if (res != null) recordLiveResult(res)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w("MainAppViewModel", "launchLiveArchive exception", t)
                recordLiveResult(Result.failure(t))
            }
        }
    }

    private fun resolveClientForCase(caseItem: InspectionCase): Client? {
        val list = clientsState.value.items()
        return list.firstOrNull { caseItem.clientId.isNotBlank() && it.id == caseItem.clientId }
            ?: list.firstOrNull { it.name.trim().equals(caseItem.clientName.trim(), ignoreCase = true) }
    }

    private fun resolveExpertSigForCase(caseItem: InspectionCase): String {
        val list = staffState.value.items()
        return list.firstOrNull {
            (caseItem.expertId.isNotBlank() && it.id == caseItem.expertId) ||
                (caseItem.expertUid.isNotBlank() && it.uid == caseItem.expertUid)
        }?.signatureImageBase64.orEmpty()
    }

    private fun resolveInstructorSigForCourse(course: TrainingCourse): String {
        return course.instructorSignatureBase64.ifBlank {
            staffState.value.items().firstOrNull { it.id == course.instructorId }?.signatureImageBase64.orEmpty()
        }
    }

    private fun archiveCaseFinancialAndContractPdf(ctx: Context, caseItem: InspectionCase): Result<String>? {
        val finRes = archiveCaseFinancialPdf(ctx, caseItem)
        val ctrRes = archiveCaseContractPdf(ctx, caseItem)
        return when {
            finRes != null && finRes.isFailure -> finRes
            ctrRes != null && ctrRes.isFailure -> ctrRes
            else -> finRes ?: ctrRes
        }
    }

    private fun archiveCaseContractPdf(ctx: Context, caseItem: InspectionCase): Result<String>? {
        val ws = workspace
        val tmpDir = File(ctx.cacheDir, "live_archive").apply { mkdirs() }
        val tmpFile = File(tmpDir, "ctr_${caseItem.caseNo.replace("/", "-")}_${System.currentTimeMillis()}.pdf")
        return try {
            PdfGenerator.exportContractPdf(
                context = ctx,
                workspace = ws,
                caseItem = caseItem,
                client = resolveClientForCase(caseItem),
                useDigitalStamp = true,
                inspectorSigBase64 = resolveExpertSigForCase(caseItem),
                silentOutputFile = tmpFile
            )
            if (tmpFile.exists() && tmpFile.length() > 0L) {
                FullArchiveExporter.saveLiveDocumentFile(
                    context = ctx,
                    workspaceName = ws.name,
                    relativeDirSegments = listOf(
                        FullArchiveExporter.DIR_INSPECTION_CASES,
                        FullArchiveExporter.caseFolderName(caseItem),
                        FullArchiveExporter.DIR_CASE_FINANCE
                    ),
                    fileName = FullArchiveExporter.caseContractFileName(caseItem),
                    mimeType = "application/pdf",
                    sourceFile = tmpFile
                )
            } else {
                Result.failure(IllegalStateException("فایل PDF قرارداد ایجاد نشد."))
            }
        } finally {
            runCatching { tmpFile.delete() }
        }
    }

    private fun archiveCaseFinancialPdf(ctx: Context, caseItem: InspectionCase): Result<String>? {
        val ws = workspace
        val tmpDir = File(ctx.cacheDir, "live_archive").apply { mkdirs() }
        val tmpFile = File(tmpDir, "fin_${caseItem.caseNo.replace("/", "-")}_${System.currentTimeMillis()}.pdf")
        return try {
            PdfGenerator.exportInvoicePdf(
                context = ctx,
                workspace = ws,
                caseItem = caseItem,
                client = resolveClientForCase(caseItem),
                isProforma = caseItem.stage == 0,
                useDigitalStamp = true,
                inspectorSigBase64 = resolveExpertSigForCase(caseItem),
                silentOutputFile = tmpFile
            )
            if (tmpFile.exists() && tmpFile.length() > 0L) {
                FullArchiveExporter.saveLiveDocumentFile(
                    context = ctx,
                    workspaceName = ws.name,
                    relativeDirSegments = listOf(
                        FullArchiveExporter.DIR_INSPECTION_CASES,
                        FullArchiveExporter.caseFolderName(caseItem),
                        FullArchiveExporter.DIR_CASE_FINANCE
                    ),
                    fileName = FullArchiveExporter.caseFinancialFileName(caseItem),
                    mimeType = "application/pdf",
                    sourceFile = tmpFile
                )
            } else {
                Result.failure(IllegalStateException("فایل PDF فاکتور ایجاد نشد."))
            }
        } finally {
            runCatching { tmpFile.delete() }
        }
    }

    private suspend fun archiveCaseReportPdf(ctx: Context, caseItem: InspectionCase): Result<String>? {
        val ws = workspace
        val service = effectiveServicesState.value.items().firstOrNull { it.code == caseItem.serviceCode }
            ?: DefaultTemplates.resolveEffectiveService(null, caseItem.serviceCode, wsId, currentUserId)
        val photos = runCatching { opsRepo.fetchCasePhotosOnce(wsId, caseItem.id, currentUserId) }.getOrDefault(emptyList())
        val plans = runCatching { opsRepo.fetchCaseProjectPlansOnce(wsId, caseItem.id, currentUserId) }.getOrDefault(emptyList())
        val licenses = inspectionLicensesState.value.items().ifEmpty {
            runCatching { opsRepo.fetchWorkspaceLicensesOnce(wsId, currentUserId) }.getOrDefault(emptyList())
        }
        val tmpDir = File(ctx.cacheDir, "live_archive").apply { mkdirs() }
        val tmpFile = File(tmpDir, "rep_${caseItem.caseNo.replace("/", "-")}_${System.currentTimeMillis()}.pdf")
        return try {
            PdfGenerator.exportInspectionReportPdf(
                context = ctx,
                workspace = ws,
                caseItem = caseItem,
                service = service,
                client = resolveClientForCase(caseItem),
                equipment = equipmentState.value.items(),
                photos = photos,
                projectPlans = plans,
                workspaceLicenses = licenses,
                useDigitalStamp = true,
                inspectorSigBase64 = resolveExpertSigForCase(caseItem),
                silentOutputFile = tmpFile
            )
            if (tmpFile.exists() && tmpFile.length() > 0L) {
                FullArchiveExporter.saveLiveDocumentFile(
                    context = ctx,
                    workspaceName = ws.name,
                    relativeDirSegments = listOf(
                        FullArchiveExporter.DIR_INSPECTION_CASES,
                        FullArchiveExporter.caseFolderName(caseItem),
                        FullArchiveExporter.DIR_CASE_CERTIFICATES
                    ),
                    fileName = FullArchiveExporter.inspectionCertFileName(caseItem),
                    mimeType = "application/pdf",
                    sourceFile = tmpFile
                )
            } else {
                Result.failure(IllegalStateException("فایل PDF گزارش/گواهینامه ایجاد نشد."))
            }
        } finally {
            runCatching { tmpFile.delete() }
        }
    }

    private fun archiveCourseInvoices(ctx: Context, course: TrainingCourse, targetInvoices: List<CoursePartyInvoice>): Result<String>? {
        val ws = workspace
        val allClients = clientsState.value.items()
        val instSig = resolveInstructorSigForCourse(course)
        val courseFolder = FullArchiveExporter.courseFolderName(course)
        val tmpDir = File(ctx.cacheDir, "live_archive").apply { mkdirs() }
        var firstFailure: Result<String>? = null
        var lastSuccess: Result<String>? = null
        targetInvoices.filter { it.totalAmount() > 0.0 || it.lineItems.isNotEmpty() || it.invoiceStage >= 1 }.forEachIndexed { idx, inv ->
            val matchedClient = if (inv.partyType == "CLIENT") {
                allClients.firstOrNull { it.id == inv.clientId }
                    ?: allClients.firstOrNull { it.name.trim().equals(inv.partyName.trim(), ignoreCase = true) }
            } else null
            val matchedAtt = if (inv.partyType == "ATTENDEE") {
                course.attendees.firstOrNull { inv.matchesAttendee(it) }
            } else null
            val tmpFile = File(tmpDir, "cinv_${course.courseCode.replace("/", "-")}_${idx}_${System.currentTimeMillis()}.pdf")
            try {
                PdfGenerator.exportCourseInvoicePdf(
                    context = ctx,
                    workspace = ws,
                    course = course,
                    client = matchedClient,
                    useDigitalStamp = true,
                    instructorSigBase64 = instSig,
                    partyInvoice = inv,
                    attendee = matchedAtt,
                    silentOutputFile = tmpFile
                )
                if (tmpFile.exists() && tmpFile.length() > 0L) {
                    val res = FullArchiveExporter.saveLiveDocumentFile(
                        context = ctx,
                        workspaceName = ws.name,
                        relativeDirSegments = listOf(
                            FullArchiveExporter.DIR_TRAINING_COURSES,
                            courseFolder,
                            FullArchiveExporter.DIR_COURSE_INVOICES
                        ),
                        fileName = FullArchiveExporter.courseInvoiceFileName(
                            inv.invoiceNo.ifBlank { "TRN-${course.courseCode}" },
                            inv.partyName,
                            inv.invoiceStage
                        ),
                        mimeType = "application/pdf",
                        sourceFile = tmpFile
                    )
                    if (res.isFailure && firstFailure == null) firstFailure = res
                    if (res.isSuccess) lastSuccess = res
                }
            } finally {
                runCatching { tmpFile.delete() }
            }
        }
        return firstFailure ?: lastSuccess
    }

    private fun archiveCourseCertsAndRoster(ctx: Context, course: TrainingCourse, newCertAttendees: List<CourseAttendee>): Result<String>? {
        val ws = workspace
        val instSig = resolveInstructorSigForCourse(course)
        val courseFolder = FullArchiveExporter.courseFolderName(course)
        val tmpDir = File(ctx.cacheDir, "live_archive").apply { mkdirs() }
        var lastSuccess: Result<String>? = null
        var firstFailure: Result<String>? = null

        fun capture(res: Result<String>) {
            if (res.isFailure && firstFailure == null) firstFailure = res
            if (res.isSuccess) lastSuccess = res
        }

        newCertAttendees.filter { it.certNo.isNotBlank() }.forEachIndexed { idx, att ->
            val tmpCert = File(tmpDir, "ccert_${idx}_${System.currentTimeMillis()}.pdf")
            try {
                PdfGenerator.exportCourseCertificatePdf(
                    context = ctx,
                    workspace = ws,
                    course = course,
                    attendee = att,
                    useDigitalStamp = true,
                    instructorSigBase64 = instSig,
                    silentOutputFile = tmpCert
                )
                if (tmpCert.exists() && tmpCert.length() > 0L) {
                    capture(
                        FullArchiveExporter.saveLiveDocumentFile(
                            context = ctx,
                            workspaceName = ws.name,
                            relativeDirSegments = listOf(
                                FullArchiveExporter.DIR_TRAINING_COURSES,
                                courseFolder,
                                FullArchiveExporter.DIR_COURSE_CERTS
                            ),
                            fileName = FullArchiveExporter.courseCertFileName(att.certNo, att.name),
                            mimeType = "application/pdf",
                            sourceFile = tmpCert
                        )
                    )
                }
            } finally {
                runCatching { tmpCert.delete() }
            }
        }
        val allIssued = course.attendees.filter { it.certNo.isNotBlank() }
        if (allIssued.isNotEmpty()) {
            val tmpBatch = File(tmpDir, "cbatch_${System.currentTimeMillis()}.pdf")
            try {
                PdfGenerator.exportBatchCertificatesPdf(
                    context = ctx,
                    workspace = ws,
                    course = course,
                    attendees = allIssued,
                    useDigitalStamp = true,
                    instructorSigBase64 = instSig,
                    silentOutputFile = tmpBatch
                )
                if (tmpBatch.exists() && tmpBatch.length() > 0L) {
                    capture(
                        FullArchiveExporter.saveLiveDocumentFile(
                            context = ctx,
                            workspaceName = ws.name,
                            relativeDirSegments = listOf(
                                FullArchiveExporter.DIR_TRAINING_COURSES,
                                courseFolder,
                                FullArchiveExporter.DIR_COURSE_CERTS
                            ),
                            fileName = FullArchiveExporter.courseBatchCertFileName(course.courseCode, allIssued.size),
                            mimeType = "application/pdf",
                            sourceFile = tmpBatch
                        )
                    )
                }
            } finally {
                runCatching { tmpBatch.delete() }
            }
        }
        val tmpRoster = File(tmpDir, "croster_${System.currentTimeMillis()}.pdf")
        try {
            PdfGenerator.exportCourseRosterPdf(
                context = ctx,
                workspace = ws,
                course = course,
                useDigitalStamp = true,
                instructorSigBase64 = instSig,
                silentOutputFile = tmpRoster
            )
            if (tmpRoster.exists() && tmpRoster.length() > 0L) {
                capture(
                    FullArchiveExporter.saveLiveDocumentFile(
                        context = ctx,
                        workspaceName = ws.name,
                        relativeDirSegments = listOf(
                            FullArchiveExporter.DIR_TRAINING_COURSES,
                            courseFolder,
                            FullArchiveExporter.DIR_COURSE_ROSTER
                        ),
                        fileName = FullArchiveExporter.courseRosterFileName(course.courseCode),
                        mimeType = "application/pdf",
                        sourceFile = tmpRoster
                    )
                )
            }
        } finally {
            runCatching { tmpRoster.delete() }
        }
        return firstFailure ?: lastSuccess
    }

    private fun archiveEquipmentQrPdf(ctx: Context): Result<String>? {
        val list = equipmentState.value.items()
        if (list.isEmpty()) return null
        val ws = workspace
        val tmpDir = File(ctx.cacheDir, "live_archive").apply { mkdirs() }
        val tmpFile = File(tmpDir, "qr_all_${System.currentTimeMillis()}.pdf")
        return try {
            PdfGenerator.exportEquipmentQrCardsPdf(ctx, ws, list, silentOutputFile = tmpFile)
            if (tmpFile.exists() && tmpFile.length() > 0L) {
                FullArchiveExporter.saveLiveDocumentFile(
                    context = ctx,
                    workspaceName = ws.name,
                    relativeDirSegments = listOf(FullArchiveExporter.DIR_EQUIPMENT_QR),
                    fileName = "برچسب‌های_QR_کلیه_تجهیزات.pdf",
                    mimeType = "application/pdf",
                    sourceFile = tmpFile
                )
            } else {
                null
            }
        } finally {
            runCatching { tmpFile.delete() }
        }
    }

    private fun archiveSealsBatch(
        ctx: Context,
        stampBase64: String,
        directorSigBase64: String,
        techDirectorSigBase64: String
    ): Result<String>? {
        val wsName = workspace.name
        val entries = listOf(
            "مهر_رسمی_شرکت.png" to stampBase64,
            "امضای_مدیریت.png" to directorSigBase64,
            "امضای_مدیر_فنی.png" to techDirectorSigBase64
        )
        var firstFailure: Result<String>? = null
        var lastSuccess: Result<String>? = null
        for ((fn, b64) in entries) {
            if (b64.isBlank()) continue
            val pngBytes = run {
                val bmp = com.example.util.DigitalSealHelper.decodeSealBitmap(b64)
                if (bmp != null) {
                    try {
                        java.io.ByteArrayOutputStream().use { baos ->
                            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, baos)
                            baos.toByteArray()
                        }
                    } finally {
                        bmp.recycle()
                    }
                } else {
                    FullArchiveExporter.decodeBase64BytesPublic(b64)
                }
            } ?: continue
            val res = FullArchiveExporter.saveLiveDocumentBytes(
                context = ctx,
                workspaceName = wsName,
                relativeDirSegments = listOf(FullArchiveExporter.DIR_SEALS_SIGNATURES),
                fileName = fn,
                mimeType = "image/png",
                bytes = pngBytes
            )
            if (res.isFailure && firstFailure == null) firstFailure = res
            if (res.isSuccess) lastSuccess = res
        }
        return firstFailure ?: lastSuccess
    }

    fun archiveCompanySealsNow(
        stampBase64: String = workspace.stampImageBase64,
        directorSigBase64: String = workspace.directorSignatureBase64,
        techDirectorSigBase64: String = workspace.techDirectorSignatureBase64
    ) {
        launchLiveArchive { ctx ->
            archiveSealsBatch(ctx, stampBase64, directorSigBase64, techDirectorSigBase64)
        }
    }

    fun archiveCaseInvoiceNow(caseItem: InspectionCase) {
        launchLiveArchive { ctx -> archiveCaseFinancialPdf(ctx, caseItem) }
    }

    fun archiveCaseContractNow(caseItem: InspectionCase) {
        launchLiveArchive { ctx -> archiveCaseContractPdf(ctx, caseItem) }
    }

    fun archiveCaseReportNow(caseItem: InspectionCase) {
        launchLiveArchive { ctx -> archiveCaseReportPdf(ctx, caseItem) }
    }

    fun archiveCourseCertNow(course: TrainingCourse, attendee: CourseAttendee) {
        if (attendee.certNo.isBlank()) return
        launchLiveArchive { ctx ->
            val ws = workspace
            val instSig = resolveInstructorSigForCourse(course)
            val courseFolder = FullArchiveExporter.courseFolderName(course)
            val tmpDir = File(ctx.cacheDir, "live_archive").apply { mkdirs() }
            val tmpCert = File(tmpDir, "ccert_manual_${System.currentTimeMillis()}.pdf")
            try {
                PdfGenerator.exportCourseCertificatePdf(
                    context = ctx,
                    workspace = ws,
                    course = course,
                    attendee = attendee,
                    useDigitalStamp = true,
                    instructorSigBase64 = instSig,
                    silentOutputFile = tmpCert
                )
                if (tmpCert.exists() && tmpCert.length() > 0L) {
                    FullArchiveExporter.saveLiveDocumentFile(
                        context = ctx,
                        workspaceName = ws.name,
                        relativeDirSegments = listOf(
                            FullArchiveExporter.DIR_TRAINING_COURSES,
                            courseFolder,
                            FullArchiveExporter.DIR_COURSE_CERTS
                        ),
                        fileName = FullArchiveExporter.courseCertFileName(attendee.certNo, attendee.name),
                        mimeType = "application/pdf",
                        sourceFile = tmpCert
                    )
                } else null
            } finally {
                runCatching { tmpCert.delete() }
            }
        }
    }

    fun archiveCourseBatchCertsNow(course: TrainingCourse) {
        val issued = course.attendees.filter { it.certNo.isNotBlank() }
        if (issued.isEmpty()) return
        launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, course, issued) }
    }

    fun archiveCourseRosterNow(course: TrainingCourse) {
        launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, course, emptyList()) }
    }

    fun archiveCoursePartyInvoiceNow(course: TrainingCourse, invoice: CoursePartyInvoice) {
        launchLiveArchive { ctx -> archiveCourseInvoices(ctx, course, listOf(invoice)) }
    }

    fun archiveEquipmentQrNow() {
        launchLiveArchive { ctx -> archiveEquipmentQrPdf(ctx) }
    }

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _customDateOverride = MutableStateFlow<String?>(null)
    val customDateOverride: StateFlow<String?> = _customDateOverride.asStateFlow()

    fun setCustomDateOverride(shamsiDate: String?) {
        if (!isFinanceUser) return
        _customDateOverride.value = shamsiDate?.takeIf { it.isNotBlank() }
    }

    fun effectiveDateShamsi(): String = _customDateOverride.value ?: ShamsiCalendar.todayShamsi()

    fun clearToast() {
        _toastMessage.value = null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> Flow<List<T>>.asSafeState(label: String): StateFlow<UiState<List<T>>> =
        syncRestartTrigger.flatMapLatest {
            this@asSafeState
                .map<List<T>, UiState<List<T>>> { UiState.Success(it) }
                .retryWhen { error, attempt ->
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
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val root = fsErr ?: error
                    Log.w("MainAppVM", "Error observing $label", root)
                    emit(UiState.Error(root.toPersianFirestoreMessage()))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val clientsState: StateFlow<UiState<List<Client>>> =
        opsRepo.observeClients(wsId, currentUserId).asSafeState("clients")

    val staffState: StateFlow<UiState<List<StaffMember>>> =
        opsRepo.observeStaff(wsId, currentUserId).asSafeState("staff")

    val servicesState: StateFlow<UiState<List<ServiceTemplate>>> =
        opsRepo.observeServices(wsId, currentUserId).asSafeState("services")

    val effectiveServicesState: StateFlow<UiState<List<ServiceTemplate>>> =
        servicesState
            .map { st ->
                val raw = (st as? UiState.Success)?.data ?: emptyList()
                UiState.Success(DefaultTemplates.mergeWithInspectionDefaults(raw, wsId, currentUserId))
            }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                UiState.Success(DefaultTemplates.defaultServices(wsId, currentUserId))
            )

    val equipmentState: StateFlow<UiState<List<EquipmentItem>>> =
        opsRepo.observeEquipment(wsId, currentUserId).asSafeState("equipment")

    val inspectionLicensesState: StateFlow<UiState<List<InspectionLicenseItem>>> =
        opsRepo.observeWorkspaceLicenses(wsId, currentUserId).asSafeState("inspectionLicenses")

    val casesState: StateFlow<UiState<List<InspectionCase>>> =
        opsRepo.observeCases(wsId, currentUserId).asSafeState("cases")

    val coursesState: StateFlow<UiState<List<TrainingCourse>>> =
        opsRepo.observeCourses(wsId, currentUserId).asSafeState("courses")

    val publicExamsState: StateFlow<UiState<List<PublicExam>>> =
        opsRepo.observeWorkspacePublicExams(wsId, currentUserId).asSafeState("publicExams")

    @OptIn(ExperimentalCoroutinesApi::class)
    val sharedExamParticipantsState: StateFlow<Map<String, List<PublicExamParticipant>>> =
        combine(
            coursesState
                .map { st ->
                    (st as? UiState.Success)?.data
                        ?.mapNotNull { it.sharedExamToken.takeIf { tok -> tok.isNotBlank() } }
                        ?.distinct()
                        ?.sorted()
                        .orEmpty()
                }
                .distinctUntilChanged(),
            syncRestartTrigger
        ) { tokens, _ -> tokens }
            .flatMapLatest { tokens ->
                if (tokens.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    combine(
                        tokens.map { tok ->
                            opsRepo.observeSharedExamParticipants(tok, currentUserId)
                                .retryWhen { error, attempt ->
                                    val fsErr = generateSequence(error) { it.cause }
                                        .filterIsInstance<FirebaseFirestoreException>()
                                        .firstOrNull()
                                    if (fsErr == null && error is CancellationException) return@retryWhen false
                                    if (fsErr?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED) {
                                        workspaceRepo.refreshAuthToken()
                                    }
                                    if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && attempt >= 1L) {
                                        return@retryWhen false
                                    }
                                    if (CloudSyncHelper.isRetryableFirestoreError(error) && attempt < 500L) {
                                        delay(CloudSyncHelper.computeSyncRetryDelayMs(attempt))
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .catch { emit(emptyList()) }
                                .map { tok to it }
                        }
                    ) { pairs -> pairs.toMap() }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val ncState: StateFlow<UiState<List<NonConformity>>> =
        opsRepo.observeNonConformities(wsId, currentUserId).asSafeState("nonConformities")

    val pettyCashState: StateFlow<UiState<List<PettyCashTx>>> =
        opsRepo.observePettyCash(wsId, currentUserId).asSafeState("pettyCash")

    private val gradingTokensInFlight = mutableSetOf<String>()
    private var inspectedTemplatesChecked = false

    init {
        viewModelScope.launch {
            FullArchiveExporter.liveStatusFlow.collect { rec ->
                if (rec.lastUpdatedAt.isNotBlank()) {
                    _liveArchiveStatus.value = LiveArchiveStatus(
                        lastSavedDest = rec.lastSavedDest,
                        lastError = rec.lastError,
                        lastUpdatedAt = rec.lastUpdatedAt
                    )
                }
            }
        }
        if (canManageCourses) {
            viewModelScope.launch {
                combine(publicExamsState, coursesState) { exState, crsState ->
                    val exams = (exState as? UiState.Success)?.data ?: emptyList()
                    val courses = (crsState as? UiState.Success)?.data ?: emptyList()
                    exams.filter { it.submitted && it.status == "SUBMITTED" } to courses
                }.collect { (pendingExams, courses) ->
                    if (pendingExams.isNotEmpty() && courses.isNotEmpty()) {
                        gradeSubmittedExamsInternal(pendingExams, courses, showToast = true)
                    }
                }
            }
            viewModelScope.launch {
                combine(sharedExamParticipantsState, coursesState) { partMap, crsState ->
                    val allSubmitted = partMap.values.flatten().filter { it.submitted && it.status == "SUBMITTED" }
                    val courses = (crsState as? UiState.Success)?.data ?: emptyList()
                    allSubmitted to courses
                }.collect { (pendingParticipants, courses) ->
                    if (pendingParticipants.isNotEmpty() && courses.isNotEmpty()) {
                        gradeSubmittedParticipantsInternal(pendingParticipants, courses, showToast = true)
                    }
                }
            }
        }
        if (isAdmin && wsId.isNotBlank()) {
            viewModelScope.launch {
                servicesState.collect { st ->
                    if (!inspectedTemplatesChecked && st is UiState.Success && st.data.isNotEmpty()) {
                        val res = workspaceRepo.upgradeInspectionServicesOnly(workspace, st.data, forceOverwrite = false)
                        if (res.isSuccess) {
                            inspectedTemplatesChecked = true
                        }
                    }
                }
            }
        }
    }

    // Finance streams strictly gated by role/permission so unauthorized members never query finance collections
    val journalsState: StateFlow<UiState<List<JournalEntry>>> =
        if (canAccessAccounting) acctRepo.observeJournalEntries(wsId, currentUserId).asSafeState("journals")
        else flowOf<List<JournalEntry>>(emptyList()).asSafeState("journals-disabled")

    val chequesState: StateFlow<UiState<List<ChequeItem>>> =
        if (canAccessAccounting) acctRepo.observeCheques(wsId, currentUserId).asSafeState("cheques")
        else flowOf<List<ChequeItem>>(emptyList()).asSafeState("cheques-disabled")

    val suppliersState: StateFlow<UiState<List<Supplier>>> =
        if (canAccessAccounting) acctRepo.observeSuppliers(wsId, currentUserId).asSafeState("suppliers")
        else flowOf<List<Supplier>>(emptyList()).asSafeState("suppliers-disabled")

    val purchasesState: StateFlow<UiState<List<PurchaseInvoice>>> =
        if (canAccessAccounting) acctRepo.observePurchases(wsId, currentUserId).asSafeState("purchases")
        else flowOf<List<PurchaseInvoice>>(emptyList()).asSafeState("purchases-disabled")

    val bankAccountsState: StateFlow<UiState<List<BankAccount>>> =
        if (canAccessAccounting || canManagePayroll) acctRepo.observeBankAccounts(wsId, currentUserId).asSafeState("bankAccounts")
        else flowOf<List<BankAccount>>(emptyList()).asSafeState("bankAccounts-disabled")

    val fixedAssetsState: StateFlow<UiState<List<FixedAsset>>> =
        if (canAccessAccounting) acctRepo.observeFixedAssets(wsId, currentUserId).asSafeState("fixedAssets")
        else flowOf<List<FixedAsset>>(emptyList()).asSafeState("fixedAssets-disabled")

    val tafziliPartiesState: StateFlow<UiState<List<TafziliParty>>> =
        if (canAccessAccounting) acctRepo.observeTafziliParties(wsId, currentUserId).asSafeState("tafziliParties")
        else flowOf<List<TafziliParty>>(emptyList()).asSafeState("tafziliParties-disabled")

    // ==================== CONTRACTING & ADMIN OFFICE STREAMS ====================

    val contractsState: StateFlow<UiState<List<ContractProject>>> =
        if (canAccessContracting && contractingRepo != null) {
            contractingRepo.observeContracts(wsId, currentUserId).asSafeState("contracts")
        } else {
            flowOf<List<ContractProject>>(emptyList()).asSafeState("contracts-disabled")
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> observeAllContractSubcollections(
        fetcher: (ContractingRepository, String) -> Flow<List<T>>
    ): StateFlow<Map<String, List<T>>> {
        val repo = contractingRepo
        if (!canAccessContracting || repo == null) {
            return MutableStateFlow<Map<String, List<T>>>(emptyMap()).asStateFlow()
        }
        return combine(
            contractsState.map { st ->
                (st as? UiState.Success)?.data?.map { it.id }?.filter { it.isNotBlank() }?.sorted().orEmpty()
            }.distinctUntilChanged(),
            syncRestartTrigger
        ) { ids, _ -> ids }
            .flatMapLatest { ids ->
                if (ids.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    combine(
                        ids.map { cid ->
                            fetcher(repo, cid)
                                .retryWhen { error, attempt ->
                                    val fsErr = generateSequence(error) { it.cause }
                                        .filterIsInstance<FirebaseFirestoreException>()
                                        .firstOrNull()
                                    if (fsErr == null && error is CancellationException) return@retryWhen false
                                    if (fsErr?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED) {
                                        workspaceRepo.refreshAuthToken()
                                    }
                                    if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && attempt >= 1L) {
                                        return@retryWhen false
                                    }
                                    if (CloudSyncHelper.isRetryableFirestoreError(error) && attempt < 500L) {
                                        delay(CloudSyncHelper.computeSyncRetryDelayMs(attempt))
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .catch { emit(emptyList()) }
                                .map { cid to it }
                        }
                    ) { pairs -> pairs.toMap() }
                }
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> observePerContractStream(
        fetcher: (ContractingRepository, String) -> Flow<List<T>>
    ): Flow<List<T>> {
        val repo = contractingRepo
        if (!canAccessContracting || repo == null) return flowOf(emptyList())
        return syncRestartTrigger.flatMapLatest {
            fetcher(repo, currentUserId)
                .retryWhen { error, attempt ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) return@retryWhen false
                    if (fsErr?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED) {
                        workspaceRepo.refreshAuthToken()
                    }
                    if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && attempt >= 1L) {
                        return@retryWhen false
                    }
                    if (CloudSyncHelper.isRetryableFirestoreError(error) && attempt < 500L) {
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
        }
    }

    fun observeContractSubcontracts(contractId: String): Flow<List<SubcontractAgreement>> =
        observePerContractStream { repo, uid -> repo.observeSubcontracts(wsId, contractId, uid) }

    fun observeContractDailyLogs(contractId: String): Flow<List<DailySiteLog>> =
        observePerContractStream { repo, uid -> repo.observeDailyLogs(wsId, contractId, uid) }

    val allContractStatementsMapState: StateFlow<Map<String, List<ProgressStatement>>> =
        observeAllContractSubcollections { repo, cid -> repo.observeStatements(wsId, cid, currentUserId) }

    val allContractSubcontractStatementsMapState: StateFlow<Map<String, List<SubcontractStatement>>> =
        observeAllContractSubcollections { repo, cid -> repo.observeSubcontractStatements(wsId, cid, currentUserId) }

    val officeLettersState: StateFlow<UiState<List<OfficeLetter>>> =
        if (canManageLettersAndOfficeAssets && adminOfficeRepo != null) {
            adminOfficeRepo.observeOfficeLetters(wsId, currentUserId).asSafeState("officeLetters")
        } else {
            flowOf<List<OfficeLetter>>(emptyList()).asSafeState("officeLetters-disabled")
        }

    val leaveRequestsState: StateFlow<UiState<List<LeaveMissionRequest>>> =
        if (canAccessAdminOffice && adminOfficeRepo != null) {
            adminOfficeRepo.observeLeaveRequests(wsId, currentUserId).asSafeState("leaveRequests")
        } else {
            flowOf<List<LeaveMissionRequest>>(emptyList()).asSafeState("leaveRequests-disabled")
        }

    val payrollRunsState: StateFlow<UiState<List<PayrollRun>>> =
        if (canManagePayroll && adminOfficeRepo != null) {
            adminOfficeRepo.observePayrollRuns(wsId, currentUserId).asSafeState("payrollRuns")
        } else {
            flowOf<List<PayrollRun>>(emptyList()).asSafeState("payrollRuns-disabled")
        }

    val staffLoansState: StateFlow<UiState<List<StaffLoan>>> =
        if ((canManagePayroll || canAccessAccounting) && adminOfficeRepo != null) {
            adminOfficeRepo.observeStaffLoans(wsId, currentUserId).asSafeState("staffLoans")
        } else {
            flowOf<List<StaffLoan>>(emptyList()).asSafeState("staffLoans-disabled")
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val contractPnlMapState: StateFlow<Map<String, ContractPnlSummary>> =
        combine(
            contractsState,
            allContractStatementsMapState,
            allContractSubcontractStatementsMapState,
            purchasesState,
            payrollRunsState,
            journalsState,
            casesState,
            coursesState
        ) { arr ->
            @Suppress("UNCHECKED_CAST")
            val contracts = (arr[0] as UiState<List<ContractProject>>).items()
            @Suppress("UNCHECKED_CAST")
            val stmtMap = arr[1] as Map<String, List<ProgressStatement>>
            @Suppress("UNCHECKED_CAST")
            val subStmtMap = arr[2] as Map<String, List<SubcontractStatement>>
            @Suppress("UNCHECKED_CAST")
            val purchases = (arr[3] as UiState<List<PurchaseInvoice>>).items()
            @Suppress("UNCHECKED_CAST")
            val payrolls = (arr[4] as UiState<List<PayrollRun>>).items()
            @Suppress("UNCHECKED_CAST")
            val journals = (arr[5] as UiState<List<JournalEntry>>).items()
            @Suppress("UNCHECKED_CAST")
            val cases = (arr[6] as UiState<List<InspectionCase>>).items()
            @Suppress("UNCHECKED_CAST")
            val courses = (arr[7] as UiState<List<TrainingCourse>>).items()

            if (contracts.isEmpty()) {
                emptyMap()
            } else {
                contracts.associate { contract ->
                    contract.id to computeContractPnl(
                        contract = contract,
                        statements = stmtMap[contract.id].orEmpty(),
                        subcontractStatements = subStmtMap[contract.id].orEmpty(),
                        purchases = purchases,
                        payrollRuns = payrolls,
                        journals = journals,
                        linkedCases = cases,
                        linkedCourses = courses
                    )
                }
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val meetingMinutesState: StateFlow<UiState<List<MeetingMinutes>>> =
        if (canManageLettersAndOfficeAssets && adminOfficeRepo != null) {
            adminOfficeRepo.observeMeetingMinutes(wsId, currentUserId).asSafeState("meetingMinutes")
        } else {
            flowOf<List<MeetingMinutes>>(emptyList()).asSafeState("meetingMinutes-disabled")
        }

    val officeTasksState: StateFlow<UiState<List<OfficeTask>>> =
        if (canAccessAdminOffice && adminOfficeRepo != null) {
            adminOfficeRepo.observeOfficeTasks(wsId, currentUserId).asSafeState("officeTasks")
        } else {
            flowOf<List<OfficeTask>>(emptyList()).asSafeState("officeTasks-disabled")
        }

    private fun <T> UiState<List<T>>.items(): List<T> = (this as? UiState.Success)?.data ?: emptyList()

    private fun nextJournalNo(): Int =
        (journalsState.value.items().maxOfOrNull { it.entryNo } ?: 0) + 1

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCasePhotos(caseId: String): Flow<List<CasePhoto>> =
        syncRestartTrigger.flatMapLatest {
            opsRepo.observeCasePhotos(wsId, caseId, currentUserId)
                .retryWhen { error, attempt ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) return@retryWhen false
                    if (fsErr?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED) {
                        workspaceRepo.refreshAuthToken()
                    }
                    if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && attempt >= 1L) {
                        return@retryWhen false
                    }
                    if (CloudSyncHelper.isRetryableFirestoreError(error) && attempt < 500L) {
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
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCaseProjectPlans(caseId: String): Flow<List<CaseProjectPlan>> =
        syncRestartTrigger.flatMapLatest {
            opsRepo.observeCaseProjectPlans(wsId, caseId, currentUserId)
                .retryWhen { error, attempt ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) return@retryWhen false
                    if (fsErr?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED) {
                        workspaceRepo.refreshAuthToken()
                    }
                    if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && attempt >= 1L) {
                        return@retryWhen false
                    }
                    if (CloudSyncHelper.isRetryableFirestoreError(error) && attempt < 500L) {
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
        }

    // ==================== CASES WORKFLOW ====================

    fun createNewCase(
        client: Client,
        service: ServiceTemplate,
        description: String,
        lineItems: List<LineItem>,
        discount: Double,
        expert: StaffMember?,
        equipmentId: String = "",
        equipTypeFilter: String = "",
        poNumber: String = "",
        paymentTerms: String = "",
        pfUntilShamsi: String = "",
        invoiceDueShamsi: String = "",
        financialNote: String = "",
        projectAddress: String = "",
        linkedContract: ContractProject? = null
    ) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "ایجاد پرونده جدید نیازمند دسترسی مالی بازرسی است."
            return
        }
        viewModelScope.launch {
            val cleanItems = lineItems.map {
                it.copy(
                    description = it.description.ifBlank { service.name },
                    qty = it.qty.coerceAtLeast(0.0),
                    unit = it.unit.ifBlank { "عدد" },
                    unitPrice = it.unitPrice.coerceAtLeast(0.0)
                )
            }
            val totals = computeInvoiceTotals(cleanItems, discount, workspace.vatPercent)
            val year = ShamsiCalendar.currentShamsiYear()
            val seq = nextCaseSequence(casesState.value.items(), year)
            val caseNo = "P-$year-$seq"
            val resolvedService = DefaultTemplates.resolveEffectiveService(service, service.code, wsId, currentUserId) ?: service
            val initialTests = resolvedService.tests
                .distinctBy { InspectionReportFilter.normalizeLabelKey(it.label) }
                .map { t ->
                    TestResultItem(
                        label = t.label,
                        unit = t.unit,
                        operator = t.operator,
                        limit = t.defaultLimit,
                        equipTypeFilter = t.equipTypeFilter
                    )
                }
            val initialSpecs = if (resolvedService.code == "elevator" && equipTypeFilter.isNotBlank()) {
                DefaultTemplates.syncElevatorSpecsForFilter(equipTypeFilter, emptyMap())
            } else {
                emptyMap()
            }
            val today = effectiveDateShamsi()
            val resolvedCostCenter = linkedContract?.costCenter?.ifBlank { service.category } ?: service.category
            val newCase = InspectionCase(
                caseNo = caseNo,
                clientId = client.id,
                clientName = client.name,
                serviceCode = service.code,
                serviceName = service.name,
                costCenter = resolvedCostCenter,
                stage = 0,
                dateShamsi = today,
                timeStr = ShamsiCalendar.nowTimeStr(),
                pfUntilShamsi = pfUntilShamsi.ifBlank { ShamsiCalendar.addDaysShamsi(today, 15) },
                invoiceDueShamsi = invoiceDueShamsi,
                poNumber = poNumber.trim(),
                paymentTerms = paymentTerms.trim(),
                financialNote = financialNote.trim(),
                description = description,
                projectAddress = projectAddress.ifBlank { linkedContract?.projectAddress.orEmpty() }.trim().take(500),
                lineItems = cleanItems,
                discount = totals.discount,
                subTotal = totals.subTotal,
                netAmount = totals.netAmount,
                vatAmount = totals.vatAmount,
                expertId = expert?.id.orEmpty(),
                expertUid = expert?.uid.orEmpty(),
                expertName = expert?.name.orEmpty(),
                equipTypeFilter = equipTypeFilter,
                equipmentId = equipmentId,
                specs = initialSpecs,
                testResults = initialTests,
                contractId = linkedContract?.id.orEmpty(),
                contractCode = linkedContract?.contractCode.orEmpty(),
                contractTitle = linkedContract?.title.orEmpty()
            )
            val res = opsRepo.createCase(wsId, workspace.memberUids, newCase)
            res.onSuccess {
                launchLiveArchive { ctx -> archiveCaseFinancialAndContractPdf(ctx, newCase) }
                _toastMessage.value = if (linkedContract != null) {
                    "پرونده پیمانی $caseNo ذیل پیمان ${linkedContract.contractCode} ایجاد شد."
                } else {
                    "پرونده و پیش‌فاکتور $caseNo با موفقیت ایجاد و در بایگانی ذخیره شد."
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateCaseFinancials(
        caseItem: InspectionCase,
        description: String,
        lineItems: List<LineItem>,
        discount: Double,
        poNumber: String,
        paymentTerms: String,
        pfUntilShamsi: String,
        invoiceDueShamsi: String,
        financialNote: String
    ) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "ویرایش اقلام مالی فقط با دسترسی مالی پرونده مجاز است."
            return
        }
        val liveCase = casesState.value.items().firstOrNull { it.id == caseItem.id } ?: caseItem
        if (liveCase.stage >= 1) {
            _toastMessage.value = "برای حفظ تراز دفتر روزنامه، ابتدا فاکتور را به پیش‌فاکتور برگردانید و سپس مبالغ را ویرایش کنید."
            return
        }
        viewModelScope.launch {
            val cleanItems = lineItems.map {
                it.copy(
                    description = it.description.ifBlank { liveCase.serviceName },
                    qty = it.qty.coerceAtLeast(0.0),
                    unit = it.unit.ifBlank { "عدد" },
                    unitPrice = it.unitPrice.coerceAtLeast(0.0)
                )
            }
            val totals = computeInvoiceTotals(cleanItems, discount, workspace.vatPercent)
            val res = opsRepo.updateCaseFields(
                wsId,
                liveCase.id,
                mapOf(
                    "description" to description.trim().take(1000),
                    "lineItems" to cleanItems.map { it.toMap() },
                    "discount" to totals.discount,
                    "subTotal" to totals.subTotal,
                    "netAmount" to totals.netAmount,
                    "vatAmount" to totals.vatAmount,
                    "poNumber" to poNumber.trim().take(120),
                    "paymentTerms" to paymentTerms.trim().take(300),
                    "pfUntilShamsi" to pfUntilShamsi.trim(),
                    "invoiceDueShamsi" to invoiceDueShamsi.trim(),
                    "financialNote" to financialNote.trim().take(1000)
                )
            )
            res.onSuccess {
                val updatedCase = liveCase.copy(
                    description = description.trim().take(1000),
                    lineItems = cleanItems,
                    discount = totals.discount,
                    subTotal = totals.subTotal,
                    netAmount = totals.netAmount,
                    vatAmount = totals.vatAmount,
                    poNumber = poNumber.trim().take(120),
                    paymentTerms = paymentTerms.trim().take(300),
                    pfUntilShamsi = pfUntilShamsi.trim(),
                    invoiceDueShamsi = invoiceDueShamsi.trim(),
                    financialNote = financialNote.trim().take(1000)
                )
                launchLiveArchive { ctx -> archiveCaseFinancialAndContractPdf(ctx, updatedCase) }
                _toastMessage.value = "اقلام و اطلاعات مالی پیش‌فاکتور ${liveCase.caseNo} به‌روزرسانی شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    private fun resolveCaseCostCenter(caseItem: InspectionCase): CostCenter =
        if (caseItem.contractId.isNotBlank()) {
            contractsState.value.items().firstOrNull { it.id == caseItem.contractId }?.costCenterEnum()
                ?: caseItem.costCenterEnum()
        } else caseItem.costCenterEnum()

    fun confirmAndInvoiceCase(caseItem: InspectionCase) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "صدور فاکتور قطعی نیازمند دسترسی مالی پرونده است."
            return
        }
        val liveCase = casesState.value.items().firstOrNull { it.id == caseItem.id } ?: caseItem
        val alreadyHasJournal = hasActiveCaseInvoiceJournal(journalsState.value.items(), liveCase)
        if (liveCase.stage >= 1 && alreadyHasJournal) return
        val today = effectiveDateShamsi()
        val invoiceDate = liveCase.invoiceDateShamsi.ifBlank { today }
        if (workspace.lockDateShamsi.isNotBlank() && invoiceDate <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است و صدور فاکتور در آن مجاز نیست."
            return
        }
        viewModelScope.launch {
            val due = liveCase.invoiceDueShamsi.ifBlank { ShamsiCalendar.addDaysShamsi(invoiceDate, 30) }
            val newStage = maxOf(liveCase.stage, 1)
            val lines = if (!alreadyHasJournal) {
                buildCaseInvoiceJournalLines(liveCase, resolveCaseCostCenter(liveCase))
            } else emptyList()
            var journalFailedMsg: String? = null
            if (lines.size >= 2) {
                val jRes = acctRepo.postJournalEntry(
                    wsId = wsId,
                    financeUids = workspace.financeUids(),
                    lockDateShamsi = workspace.lockDateShamsi,
                    entryNo = nextJournalNo(),
                    dateShamsi = invoiceDate,
                    memo = "صدور فاکتور پرونده ${liveCase.caseNo} (${liveCase.clientName})",
                    costCenter = resolveCaseCostCenter(liveCase),
                    lines = lines,
                    refNo = liveCase.caseNo,
                    contractId = liveCase.contractId,
                    contractCode = liveCase.contractCode
                )
                if (jRes.isFailure) {
                    journalFailedMsg = jRes.exceptionOrNull()?.toPersianFirestoreMessage()
                }
            }
            if (journalFailedMsg != null) {
                _toastMessage.value = "ثبت سند فاکتور در دفتر روزنامه ناموفق بود: $journalFailedMsg"
                return@launch
            }
            val res = opsRepo.updateCaseFields(
                wsId,
                liveCase.id,
                mapOf(
                    "stage" to newStage,
                    "invoiceDateShamsi" to invoiceDate,
                    "invoiceDueShamsi" to due
                )
            )
            if (res.isSuccess) {
                val updatedCase = liveCase.copy(stage = newStage, invoiceDateShamsi = invoiceDate, invoiceDueShamsi = due)
                launchLiveArchive { ctx -> archiveCaseFinancialAndContractPdf(ctx, updatedCase) }
                _toastMessage.value = "پرونده تأیید، فاکتور رسمی در بایگانی ذخیره و سند فروش ثبت شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun repairMissingCaseInvoiceJournals(targetCases: List<InspectionCase>? = null) {
        if (!canAccessAccounting) {
            _toastMessage.value = "اصلاح اسناد فاکتور نیازمند دسترسی حسابداری است."
            return
        }
        val missing = (targetCases ?: findCasesMissingInvoiceJournal(
            casesState.value.items(),
            journalsState.value.items()
        )).filter { c ->
            (c.stage >= 1 || c.paidAmount > 0.0) &&
                c.totalAmount() > 0.0 &&
                !hasActiveCaseInvoiceJournal(journalsState.value.items(), c)
        }
        if (missing.isEmpty()) {
            val totalChecked = casesState.value.items().count { (it.stage >= 1 || it.paidAmount > 0.0) && it.totalAmount() > 0.0 }
            _toastMessage.value = ShamsiCalendar.toPersianDigits(
                "همه $totalChecked پرونده فعال/پرداخت‌شده دارای سند فاکتور در دفتر روزنامه هستند (اسناد قدیمی بدون تفصیلی به‌صورت خودکار به حساب مشتری متصل می‌شوند)."
            )
            return
        }
        val today = effectiveDateShamsi()
        viewModelScope.launch {
            var nextNo = nextJournalNo()
            var fixed = 0
            var failed = 0
            var skippedLocked = 0
            for (c in missing) {
                val invDate = c.invoiceDateShamsi.ifBlank { c.dateShamsi.ifBlank { today } }
                val effectiveDate = if (workspace.lockDateShamsi.isNotBlank() && invDate <= workspace.lockDateShamsi) {
                    if (today > workspace.lockDateShamsi) today else {
                        skippedLocked++
                        continue
                    }
                } else invDate
                val cc = resolveCaseCostCenter(c)
                val lines = buildCaseInvoiceJournalLines(c, cc)
                if (lines.size < 2) continue
                val jRes = acctRepo.postJournalEntry(
                    wsId = wsId,
                    financeUids = workspace.financeUids(),
                    lockDateShamsi = workspace.lockDateShamsi,
                    entryNo = nextNo++,
                    dateShamsi = effectiveDate,
                    memo = "صدور فاکتور پرونده ${c.caseNo} (${c.clientName})",
                    costCenter = cc,
                    lines = lines,
                    refNo = c.caseNo,
                    contractId = c.contractId,
                    contractCode = c.contractCode
                )
                if (jRes.isSuccess) {
                    fixed++
                    if (c.invoiceDateShamsi.isBlank()) {
                        opsRepo.updateCaseFields(
                            wsId,
                            c.id,
                            mapOf(
                                "stage" to maxOf(c.stage, 1),
                                "invoiceDateShamsi" to effectiveDate,
                                "invoiceDueShamsi" to c.invoiceDueShamsi.ifBlank { ShamsiCalendar.addDaysShamsi(effectiveDate, 30) }
                            )
                        )
                    }
                } else {
                    failed++
                }
            }
            _toastMessage.value = buildString {
                if (fixed > 0) append(ShamsiCalendar.toPersianDigits("سند فاکتور $fixed پرونده با موفقیت ثبت و کارتکس اشخاص اصلاح شد."))
                if (skippedLocked > 0) append(ShamsiCalendar.toPersianDigits(" ($skippedLocked پرونده به دلیل قفل بودن دوره مالی رد شد.)"))
                if (failed > 0) append(ShamsiCalendar.toPersianDigits(" ($failed مورد با خطا مواجه شد.)"))
            }.ifBlank { "عملیات اصلاح انجام نشد." }
        }
    }

    fun recordCasePayment(caseItem: InspectionCase, amount: Double, method: String, refNo: String) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "ثبت دریافت مالی نیازمند دسترسی مالی پرونده است."
            return
        }
        if (amount <= 0.0) {
            _toastMessage.value = "مبلغ دریافتی باید بیشتر از صفر باشد."
            return
        }
        val today = effectiveDateShamsi()
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است و ثبت دریافت مجاز نیست."
            return
        }
        val liveCase = casesState.value.items().firstOrNull { it.id == caseItem.id } ?: caseItem
        if (liveCase.stage == 0) {
            _toastMessage.value = "ابتدا پیش‌فاکتور پرونده را تأیید و به فاکتور رسمی تبدیل کنید."
            return
        }
        viewModelScope.launch {
            // Safety: if stage jumped from 0 -> 2/3/4 without posting invoice accrual, post it first so client AR nets properly.
            var entryNo = nextJournalNo()
            val needsInvoiceAccrual = liveCase.totalAmount() > 0.0 &&
                !hasActiveCaseInvoiceJournal(journalsState.value.items(), liveCase)
            var invDate = liveCase.invoiceDateShamsi
            if (needsInvoiceAccrual) {
                invDate = liveCase.invoiceDateShamsi.ifBlank { today }
                val cc = resolveCaseCostCenter(liveCase)
                val invLines = buildCaseInvoiceJournalLines(liveCase, cc)
                if (invLines.size >= 2) {
                    val invRes = acctRepo.postJournalEntry(
                        wsId = wsId,
                        financeUids = workspace.financeUids(),
                        lockDateShamsi = workspace.lockDateShamsi,
                        entryNo = entryNo++,
                        dateShamsi = invDate,
                        memo = "صدور فاکتور پرونده ${liveCase.caseNo} (${liveCase.clientName})",
                        costCenter = cc,
                        lines = invLines,
                        refNo = liveCase.caseNo,
                        contractId = liveCase.contractId,
                        contractCode = liveCase.contractCode
                    )
                    if (invRes.isFailure) {
                        _toastMessage.value = "ثبت خودکار سند فاکتور پیش از دریافت ناموفق بود: ${invRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                        return@launch
                    }
                }
            }
            val payJournalRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = entryNo,
                dateShamsi = today,
                memo = "دریافت وجه بابت پرونده ${liveCase.caseNo} ($method)",
                costCenter = resolveCaseCostCenter(liveCase),
                lines = listOf(
                    JournalLine("1100", amount, 0.0, method),
                    JournalLine(
                        "1200",
                        0.0,
                        amount,
                        liveCase.clientName,
                        tafziliId = liveCase.clientId,
                        tafziliType = if (liveCase.clientId.isNotBlank()) TafziliPartyType.CLIENT.name else "",
                        tafziliName = liveCase.clientName
                    )
                ),
                refNo = refNo.ifBlank { liveCase.caseNo },
                contractId = liveCase.contractId,
                contractCode = liveCase.contractCode
            )
            if (payJournalRes.isFailure) {
                _toastMessage.value = "ثبت سند دریافت در دفتر روزنامه ناموفق بود: ${payJournalRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                return@launch
            }
            val newPayments = liveCase.payments + PaymentRecord(today, amount, method, refNo)
            val newPaid = liveCase.paidAmount + amount
            val caseUpdates = mutableMapOf<String, Any?>(
                "paidAmount" to newPaid,
                "payments" to newPayments.map { it.toMap() }
            )
            if (needsInvoiceAccrual && liveCase.invoiceDateShamsi.isBlank()) {
                caseUpdates["invoiceDateShamsi"] = invDate
                caseUpdates["invoiceDueShamsi"] = liveCase.invoiceDueShamsi.ifBlank { ShamsiCalendar.addDaysShamsi(invDate, 30) }
            }
            val res = opsRepo.updateCaseFields(wsId, liveCase.id, caseUpdates)
            if (res.isSuccess) {
                val updatedCase = liveCase.copy(
                    paidAmount = newPaid,
                    payments = newPayments,
                    invoiceDateShamsi = invDate.ifBlank { liveCase.invoiceDateShamsi }
                )
                launchLiveArchive { ctx -> archiveCaseFinancialPdf(ctx, updatedCase) }
                _toastMessage.value = if (needsInvoiceAccrual) {
                    "سند فاکتور و دریافت مبلغ ${ShamsiCalendar.formatRial(amount)} هر دو با موفقیت ثبت شدند."
                } else {
                    "دریافت مبلغ ${ShamsiCalendar.formatRial(amount)} ثبت شد."
                }
            } else {
                res.onFailure { _toastMessage.value = "سند حسابداری ثبت شد اما به‌روزرسانی پرونده ناموفق بود: ${it.toPersianFirestoreMessage()}" }
            }
        }
    }

    fun voidCasePayment(caseItem: InspectionCase, paymentIndex: Int) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "ابطال دریافت مالی نیازمند دسترسی مالی پرونده است."
            return
        }
        val today = effectiveDateShamsi()
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val liveCase = casesState.value.items().firstOrNull { it.id == caseItem.id } ?: caseItem
        val target = liveCase.payments.getOrNull(paymentIndex) ?: return
        viewModelScope.launch {
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = today,
                memo = "ابطال دریافت وجه پرونده ${liveCase.caseNo} (${target.method})",
                costCenter = resolveCaseCostCenter(liveCase),
                lines = listOf(
                    JournalLine(
                        "1200",
                        target.amount,
                        0.0,
                        "برگشت بدهی ${liveCase.clientName}",
                        tafziliId = liveCase.clientId,
                        tafziliType = if (liveCase.clientId.isNotBlank()) TafziliPartyType.CLIENT.name else "",
                        tafziliName = liveCase.clientName
                    ),
                    JournalLine("1100", 0.0, target.amount, "برگشت از بانک/صندوق")
                ),
                refNo = target.refNo.ifBlank { liveCase.caseNo },
                contractId = liveCase.contractId,
                contractCode = liveCase.contractCode
            )
            if (jRes.isFailure) {
                _toastMessage.value = "ثبت سند برگشت دریافت ناموفق بود: ${jRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                return@launch
            }
            val updatedPayments = liveCase.payments.toMutableList().apply { removeAt(paymentIndex) }
            val updatedPaid = (liveCase.paidAmount - target.amount).coerceAtLeast(0.0)
            val res = opsRepo.updateCaseFields(
                wsId,
                liveCase.id,
                mapOf(
                    "paidAmount" to updatedPaid,
                    "payments" to updatedPayments.map { it.toMap() }
                )
            )
            if (res.isSuccess) {
                val updatedCase = liveCase.copy(paidAmount = updatedPaid, payments = updatedPayments)
                launchLiveArchive { ctx -> archiveCaseFinancialPdf(ctx, updatedCase) }
                _toastMessage.value = "دریافت مبلغ ${ShamsiCalendar.formatRial(target.amount)} ابطال و سند برگشتی ثبت شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun revertCaseInvoiceToProforma(caseItem: InspectionCase) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "برگشت فاکتور نیازمند دسترسی مالی پرونده است."
            return
        }
        val liveCase = casesState.value.items().firstOrNull { it.id == caseItem.id } ?: caseItem
        if (liveCase.stage == 0) return
        if (liveCase.paidAmount > 0.0) {
            _toastMessage.value = "ابتدا دریافت‌های ثبت‌شده این پرونده را از بخش پرداخت‌ها ابطال کنید."
            return
        }
        val today = effectiveDateShamsi()
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        viewModelScope.launch {
            val hasInvoiceAccrual = hasActiveCaseInvoiceJournal(journalsState.value.items(), liveCase)
            if (hasInvoiceAccrual && liveCase.totalAmount() > 0.0) {
                val cc = resolveCaseCostCenter(liveCase)
                val revAcc = when (cc) {
                    CostCenter.TRAINING -> "4200"
                    CostCenter.CONTRACTING -> "4300"
                    else -> "4100"
                }
                val lines = mutableListOf<JournalLine>()
                if (liveCase.netAmount > 0.0) {
                    lines += JournalLine(revAcc, liveCase.netAmount, 0.0, "برگشت درآمد فاکتور ${liveCase.caseNo}")
                }
                if (liveCase.vatAmount > 0.0) {
                    lines += JournalLine("2300", liveCase.vatAmount, 0.0, "برگشت مالیات ارزش افزوده")
                }
                lines += JournalLine(
                    "1200",
                    0.0,
                    liveCase.totalAmount(),
                    "برگشت بدهی کارفرما ${liveCase.clientName}",
                    tafziliId = liveCase.clientId,
                    tafziliType = if (liveCase.clientId.isNotBlank()) TafziliPartyType.CLIENT.name else "",
                    tafziliName = liveCase.clientName
                )
                if (lines.size >= 2) {
                    val jRes = acctRepo.postJournalEntry(
                        wsId = wsId,
                        financeUids = workspace.financeUids(),
                        lockDateShamsi = workspace.lockDateShamsi,
                        entryNo = nextJournalNo(),
                        dateShamsi = today,
                        memo = "ابطال و برگشت فاکتور پرونده ${liveCase.caseNo} به پیش‌فاکتور",
                        costCenter = cc,
                        lines = lines,
                        refNo = liveCase.caseNo,
                        contractId = liveCase.contractId,
                        contractCode = liveCase.contractCode
                    )
                    if (jRes.isFailure) {
                        _toastMessage.value = "ثبت سند برگشت فاکتور ناموفق بود: ${jRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                        return@launch
                    }
                }
            }
            val res = opsRepo.updateCaseFields(
                wsId,
                liveCase.id,
                mapOf(
                    "stage" to 0,
                    "invoiceDateShamsi" to "",
                    "invoiceDueShamsi" to ""
                )
            )
            if (res.isSuccess) {
                val updatedCase = liveCase.copy(stage = 0, invoiceDateShamsi = "", invoiceDueShamsi = "")
                launchLiveArchive { ctx -> archiveCaseFinancialAndContractPdf(ctx, updatedCase) }
                _toastMessage.value = if (hasInvoiceAccrual) {
                    "فاکتور پرونده با ثبت سند برگشتی به مرحله پیش‌فاکتور بازگشت."
                } else {
                    "پرونده به مرحله پیش‌فاکتور بازگشت (سند فروش فعالی برای برگشت وجود نداشت)."
                }
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun deleteCaseSafely(caseItem: InspectionCase, onDeleted: () -> Unit = {}) {
        if (!isAdmin) {
            _toastMessage.value = "حذف پرونده فقط توسط مدیر سیستم مجاز است."
            return
        }
        if (caseItem.stage >= 1 || caseItem.paidAmount > 0.0) {
            _toastMessage.value = "این پرونده دارای بار مالی/فاکتور است؛ ابتدا دریافت‌ها و فاکتور را ابطال کنید."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.deleteCaseWithPhotos(wsId, caseItem.id)
            res.onSuccess {
                _toastMessage.value = "پرونده ${caseItem.caseNo} حذف شد."
                onDeleted()
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun assignInspectorAndDispatch(caseItem: InspectionCase, expert: StaffMember?, visitDate: String) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "اعزام یا تغییر کارشناس نیازمند دسترسی مالی/مدیریت پرونده است."
            return
        }
        viewModelScope.launch {
            val fields = mutableMapOf<String, Any?>(
                "stage" to maxOf(caseItem.stage, 2),
                "visitDateShamsi" to visitDate.ifBlank { effectiveDateShamsi() }
            )
            if (expert != null) {
                fields["expertId"] = expert.id
                fields["expertUid"] = expert.uid
                fields["expertName"] = expert.name
            }
            val res = opsRepo.updateCaseFields(wsId, caseItem.id, fields)
            res.onSuccess {
                _toastMessage.value = if (caseItem.stage >= 3) {
                    "کارشناس مسئول پرونده به‌روزرسانی شد."
                } else {
                    "پرونده به مرحله اعزام و بازدید میدانی منتقل شد."
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun addCaseExpense(caseItem: InspectionCase, title: String, amount: Double, dateShamsi: String = "") {
        if (!canManageCaseFinance) {
            _toastMessage.value = "ثبت هزینه پروژه نیازمند دسترسی امور مالی پرونده‌ها است."
            return
        }
        val cleanTitle = title.trim().take(200)
        if (cleanTitle.isBlank() || amount <= 0.0) {
            _toastMessage.value = "شرح و مبلغ معتبر برای هزینه پروژه وارد کنید."
            return
        }
        val expDate = dateShamsi.trim().ifBlank { effectiveDateShamsi() }
        if (canAccessAccounting && workspace.lockDateShamsi.isNotBlank() && expDate <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است و ثبت هزینه مجاز نیست."
            return
        }
        val liveCase = casesState.value.items().firstOrNull { it.id == caseItem.id } ?: caseItem
        viewModelScope.launch {
            val baseList = if (liveCase.caseExpenses.isEmpty() && liveCase.fieldExpenseAmount > 0.0) {
                listOf(
                    CaseExpense(
                        id = "cexp_legacy",
                        title = "هزینه میدانی ثبت‌شده قبلی",
                        amount = liveCase.fieldExpenseAmount,
                        dateShamsi = liveCase.visitDateShamsi.ifBlank { expDate }
                    )
                )
            } else {
                liveCase.caseExpenses
            }
            val newExpenses = baseList + CaseExpense(
                id = "cexp_${System.currentTimeMillis()}",
                title = cleanTitle,
                amount = amount,
                dateShamsi = expDate
            )
            val newTotal = newExpenses.sumOf { it.amount.coerceAtLeast(0.0) }
            if (canAccessAccounting) {
                val resolvedCostCenter = resolveCaseCostCenter(liveCase)
                val jRes = acctRepo.postJournalEntry(
                    wsId = wsId,
                    financeUids = workspace.financeUids(),
                    lockDateShamsi = workspace.lockDateShamsi,
                    entryNo = nextJournalNo(),
                    dateShamsi = expDate,
                    memo = "هزینه پروژه پرونده ${liveCase.caseNo}: $cleanTitle",
                    costCenter = resolvedCostCenter,
                    lines = listOf(
                        JournalLine("5300", amount, 0.0, cleanTitle),
                        JournalLine("1100", 0.0, amount, "پرداخت از بانک/صندوق (${liveCase.caseNo})")
                    ),
                    refNo = liveCase.caseNo,
                    contractId = liveCase.contractId,
                    contractCode = liveCase.contractCode
                )
                if (jRes.isFailure) {
                    jRes.onFailure { _toastMessage.value = "ثبت سند هزینه پروژه انجام نشد: ${it.toPersianFirestoreMessage()}" }
                    return@launch
                }
            }
            val res = opsRepo.updateCaseFields(
                wsId,
                liveCase.id,
                mapOf(
                    "caseExpenses" to newExpenses.map { it.toMap() },
                    "fieldExpenseAmount" to newTotal
                )
            )
            if (res.isSuccess) {
                _toastMessage.value = if (canAccessAccounting) "هزینه پروژه در پرونده و دفتر کل ثبت شد." else "هزینه پروژه در پرونده ثبت شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun removeCaseExpense(caseItem: InspectionCase, index: Int) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "حذف هزینه پروژه نیازمند دسترسی امور مالی پرونده‌ها است."
            return
        }
        val liveCase = casesState.value.items().firstOrNull { it.id == caseItem.id } ?: caseItem
        val target = liveCase.caseExpenses.getOrNull(index) ?: return
        val today = effectiveDateShamsi()
        if (canAccessAccounting && target.amount > 0.0 &&
            workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi
        ) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است و ثبت سند برگشتی مجاز نیست."
            return
        }
        viewModelScope.launch {
            val newExpenses = liveCase.caseExpenses.filterIndexed { idx, _ -> idx != index }
            val newTotal = newExpenses.sumOf { it.amount.coerceAtLeast(0.0) }
            if (canAccessAccounting && target.amount > 0.0) {
                val resolvedCostCenter = resolveCaseCostCenter(liveCase)
                val jRes = acctRepo.postJournalEntry(
                    wsId = wsId,
                    financeUids = workspace.financeUids(),
                    lockDateShamsi = workspace.lockDateShamsi,
                    entryNo = nextJournalNo(),
                    dateShamsi = today,
                    memo = "برگشت/حذف هزینه پروژه پرونده ${liveCase.caseNo}: ${target.title}",
                    costCenter = resolvedCostCenter,
                    lines = listOf(
                        JournalLine("1100", target.amount, 0.0, "برگشت هزینه ${liveCase.caseNo}"),
                        JournalLine("5300", 0.0, target.amount, target.title)
                    ),
                    refNo = liveCase.caseNo,
                    contractId = liveCase.contractId,
                    contractCode = liveCase.contractCode
                )
                if (jRes.isFailure) {
                    jRes.onFailure { _toastMessage.value = "ثبت سند برگشتی هزینه انجام نشد: ${it.toPersianFirestoreMessage()}" }
                    return@launch
                }
            }
            val res = opsRepo.updateCaseFields(
                wsId,
                liveCase.id,
                mapOf(
                    "caseExpenses" to newExpenses.map { it.toMap() },
                    "fieldExpenseAmount" to newTotal
                )
            )
            if (res.isSuccess) {
                _toastMessage.value = if (canAccessAccounting && target.amount > 0.0) "هزینه پروژه حذف و سند برگشتی ثبت شد." else "هزینه پروژه حذف شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun updateCaseCommission(caseItem: InspectionCase, newCommission: Double) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "ویرایش کارمزد کارشناس نیازمند دسترسی امور مالی پرونده‌ها است."
            return
        }
        val cleanComm = newCommission.coerceAtLeast(0.0)
        val liveCase = casesState.value.items().firstOrNull { it.id == caseItem.id } ?: caseItem
        val today = effectiveDateShamsi()
        val hasAccrual = journalsState.value.items().any {
            !it.voided && it.refNo == liveCase.caseNo && it.lines.any { l -> l.accountCode == "2100" || l.accountCode == "5100" }
        }
        if (canAccessAccounting && (hasAccrual || liveCase.stage >= 4) &&
            workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi
        ) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است و ثبت تعدیل کارمزد مجاز نیست."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.updateCaseFields(
                wsId,
                liveCase.id,
                mapOf("commissionAmount" to cleanComm)
            )
            if (res.isSuccess) {
                if (canAccessAccounting) {
                    val resolvedCostCenter = if (liveCase.contractId.isNotBlank()) {
                        contractsState.value.items().firstOrNull { it.id == liveCase.contractId }?.costCenterEnum()
                            ?: liveCase.costCenterEnum()
                    } else liveCase.costCenterEnum()
                    val stType = if (liveCase.expertId.isNotBlank()) TafziliPartyType.STAFF.name else ""
                    val stName = liveCase.expertName.ifBlank { "کارشناس" }
                    if (!hasAccrual && liveCase.stage >= 4 && cleanComm > 0.0) {
                        acctRepo.postJournalEntry(
                            wsId = wsId,
                            financeUids = workspace.financeUids(),
                            lockDateShamsi = workspace.lockDateShamsi,
                            entryNo = nextJournalNo(),
                            dateShamsi = today,
                            memo = "شناسایی کارمزد کارشناس (${liveCase.expertName}) بابت ${liveCase.caseNo}",
                            costCenter = resolvedCostCenter,
                            lines = listOf(
                                JournalLine("5100", cleanComm, 0.0, "هزینه کارمزد"),
                                JournalLine("2100", 0.0, cleanComm, stName, tafziliId = liveCase.expertId, tafziliType = stType, tafziliName = stName)
                            ),
                            refNo = liveCase.caseNo,
                            staffId = liveCase.expertId,
                            contractId = liveCase.contractId,
                            contractCode = liveCase.contractCode
                        )
                    } else if (hasAccrual) {
                        val delta = cleanComm - liveCase.commissionAmount
                        if (delta > 0.5) {
                            acctRepo.postJournalEntry(
                                wsId = wsId,
                                financeUids = workspace.financeUids(),
                                lockDateShamsi = workspace.lockDateShamsi,
                                entryNo = nextJournalNo(),
                                dateShamsi = today,
                                memo = "تعدیل افزایشی کارمزد کارشناس (${liveCase.expertName}) بابت ${liveCase.caseNo}",
                                costCenter = resolvedCostCenter,
                                lines = listOf(
                                    JournalLine("5100", delta, 0.0, "تعدیل هزینه کارمزد"),
                                    JournalLine("2100", 0.0, delta, stName, tafziliId = liveCase.expertId, tafziliType = stType, tafziliName = stName)
                                ),
                                refNo = liveCase.caseNo,
                                staffId = liveCase.expertId,
                                contractId = liveCase.contractId,
                                contractCode = liveCase.contractCode
                            )
                        } else if (delta < -0.5) {
                            val absDelta = -delta
                            acctRepo.postJournalEntry(
                                wsId = wsId,
                                financeUids = workspace.financeUids(),
                                lockDateShamsi = workspace.lockDateShamsi,
                                entryNo = nextJournalNo(),
                                dateShamsi = today,
                                memo = "تعدیل کاهشی کارمزد کارشناس (${liveCase.expertName}) بابت ${liveCase.caseNo}",
                                costCenter = resolvedCostCenter,
                                lines = listOf(
                                    JournalLine("2100", absDelta, 0.0, stName, tafziliId = liveCase.expertId, tafziliType = stType, tafziliName = stName),
                                    JournalLine("5100", 0.0, absDelta, "تعدیل هزینه کارمزد")
                                ),
                                refNo = liveCase.caseNo,
                                staffId = liveCase.expertId,
                                contractId = liveCase.contractId,
                                contractCode = liveCase.contractCode
                            )
                        }
                    }
                }
                _toastMessage.value = "کارمزد کارشناس ذخیره و به‌روزرسانی شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun saveFieldInspection(
        caseItem: InspectionCase,
        gpsCoords: String,
        equipTypeFilter: String,
        equipmentId: String,
        specs: Map<String, String>,
        instrumentIds: List<String>,
        testResults: List<TestResultItem>,
        checklistAnswers: Map<String, String>,
        checklistNotes: Map<String, String>,
        inspectorNote: String,
        hoursWorked: Double,
        fieldExpense: Double,
        inspectorSig: String,
        clientSig: String,
        issueCertificate: Boolean,
        validUntilShamsi: String = caseItem.validUntilShamsi,
        projectAddress: String = caseItem.projectAddress,
        projectPlanImageBase64: String = caseItem.projectPlanImageBase64,
        projectPlanTitle: String = caseItem.projectPlanTitle,
        includeProjectPlanInReport: Boolean = caseItem.includeProjectPlanInReport,
        includeCompanyLicenseInReport: Boolean = caseItem.includeCompanyLicenseInReport
    ) {
        if (!canEditCaseFieldInspection) {
            _toastMessage.value = "دسترسی ثبت گزارش بازرسی میدانی فعال نیست."
            return
        }
        viewModelScope.launch {
            val canIssueCert = issueCertificate && canManageCaseFinance
            val normalizedTests = testResults.map { tr ->
                val cleanLabel = InspectionReportFilter.canonicalLabel(tr.label)
                if (tr.operator.equals("manual", ignoreCase = true)) {
                    tr.copy(
                        label = cleanLabel,
                        manualResult = InspectionReportFilter.normalizeManualResult(tr.manualResult)
                    )
                } else {
                    tr.copy(
                        label = cleanLabel,
                        measured = tr.measured.trim()
                    )
                }
            }
            val normalizedChecks = checklistAnswers.entries
                .mapNotNull { (k, v) ->
                    val norm = InspectionReportFilter.normalizeChecklistAnswer(v)
                    if (norm.isBlank()) null else k to norm
                }
                .toMap()
            val hasTestFail = normalizedTests.any { it.evaluate() == "مردود" }
            val hasCheckFail = normalizedChecks.values.any { it == "نامنطبق" }
            val resultStr = if (hasTestFail || hasCheckFail) "عدم انطباق / نیازمند اصلاح" else "تأیید و منطبق با استاندارد"
            val today = effectiveDateShamsi()
            var trackingCode = caseItem.trackingCode
            var validUntil = if (canManageCaseFinance) {
                validUntilShamsi.trim().ifBlank { caseItem.validUntilShamsi }
            } else {
                caseItem.validUntilShamsi
            }
            var issuedDate = caseItem.issuedDateShamsi
            var targetStage = if (caseItem.stage >= 4) 4 else maxOf(caseItem.stage, 3)
            val cleanProjectAddress = if (canManageCaseFinance) {
                projectAddress.trim().take(500)
            } else {
                caseItem.projectAddress
            }
            val effectiveFieldExpense = when {
                caseItem.caseExpenses.isNotEmpty() -> caseItem.effectiveFieldExpenses()
                canManageCaseFinance -> fieldExpense
                else -> caseItem.fieldExpenseAmount
            }

            var certNumberOfflineFallback = false
            if (canIssueCert) {
                targetStage = 4
                issuedDate = caseItem.issuedDateShamsi.ifBlank { today }
                if (validUntil.isBlank()) validUntil = ShamsiCalendar.addMonthsShamsi(issuedDate, 12)
                if (trackingCode.isBlank()) {
                    val allocRes = workspaceRepo.allocateNextCertNumber(workspace)
                    trackingCode = allocRes.getOrNull() ?: run {
                        certNumberOfflineFallback = true
                        "${workspace.certPrefix}-${caseItem.caseNo}"
                    }
                }
            }

            val updates = mutableMapOf<String, Any?>(
                "stage" to targetStage,
                "visitDateShamsi" to caseItem.visitDateShamsi.ifBlank { today },
                "gpsCoords" to gpsCoords,
                "equipTypeFilter" to equipTypeFilter,
                "equipmentId" to equipmentId,
                "specs" to specs,
                "instrumentIds" to instrumentIds,
                "testResults" to normalizedTests.map { it.toMap() },
                "checklistAnswers" to normalizedChecks,
                "checklistNotes" to checklistNotes,
                "inspectorNote" to inspectorNote,
                "overallResult" to resultStr,
                "hoursWorked" to hoursWorked,
                "inspectorSignature" to inspectorSig,
                "clientSignature" to clientSig,
                "projectPlanImageBase64" to projectPlanImageBase64.take(250000),
                "projectPlanTitle" to projectPlanTitle.trim().take(240),
                "includeProjectPlanInReport" to includeProjectPlanInReport,
                "includeCompanyLicenseInReport" to includeCompanyLicenseInReport
            )

            val expert = staffState.value.items().firstOrNull { it.id == caseItem.expertId }
            val comm = if (caseItem.commissionAmount > 0.0) {
                caseItem.commissionAmount
            } else {
                DefaultTemplates.computeCommission(
                    staff = expert,
                    netAmount = caseItem.netAmount,
                    fieldExpenses = effectiveFieldExpense,
                    hoursWorked = hoursWorked,
                    defaultCommPercent = workspace.defaultCommPercent
                )
            }
            if (canManageCaseFinance) {
                updates["fieldExpenseAmount"] = effectiveFieldExpense
                updates["trackingCode"] = trackingCode
                updates["issuedDateShamsi"] = issuedDate
                updates["validUntilShamsi"] = validUntil
                updates["projectAddress"] = cleanProjectAddress
                updates["commissionAmount"] = comm
            }

            val res = opsRepo.updateCaseFields(wsId, caseItem.id, updates)
            if (res.isSuccess) {
                // Update client equipment history if linked
                if (equipmentId.isNotBlank()) {
                    opsRepo.updateEquipmentLastInspection(
                        wsId = wsId,
                        equipmentId = equipmentId,
                        lastInspectionDate = today,
                        lastInspectionResult = resultStr
                    )
                }

                // Bidirectional NC sync: create new NCs, reopen previously closed NCs that fail again,
                // and auto-close open/fixed auto-NCs once the test or checklist item passes/is corrected.
                val existingNcs = ncState.value.items().filter { it.caseId == caseItem.id }
                val due = ShamsiCalendar.addDaysShamsi(today, 14)
                val inspectorAuthor = caseItem.expertName.ifBlank { "بازرس" }
                val failedTests = normalizedTests.filter { it.evaluate() == "مردود" }
                val failedTestMap = failedTests.associateBy { it.ncSourceKey() }
                val testSourceKeySet = normalizedTests.map { it.ncSourceKey() }.toSet()
                val nonCompliantMap = normalizedChecks.filterValues { it == "نامنطبق" }

                failedTests.forEach { tr ->
                    val srcKey = tr.ncSourceKey()
                    val idSuffix = if (tr.identifier.isNotBlank()) " (شناسه تجهیز: ${tr.identifier.trim()})" else ""
                    val desc = if (tr.operator.equals("manual", ignoreCase = true)) {
                        "نتیجه آزمون چشمی/عملکردی «${tr.label}»$idSuffix به صورت «مردود» ثبت شده است."
                    } else {
                        "مقدار ثبت‌شده (${tr.measured} ${tr.unit})$idSuffix خارج از حد مجاز (${tr.operator} ${tr.limit}) است."
                    }
                    val existing = existingNcs.firstOrNull { it.source == srcKey }
                    if (existing == null) {
                        opsRepo.createNonConformity(
                            wsId,
                            workspace.memberUids,
                            NonConformity(
                                caseId = caseItem.id,
                                caseNo = caseItem.caseNo,
                                clientName = caseItem.clientName,
                                equipmentId = equipmentId,
                                source = srcKey,
                                description = desc,
                                dueDateShamsi = due,
                                status = NcStatus.OPEN.name,
                                logs = listOf(NcLogItem(today, inspectorAuthor, "ثبت خودکار هنگام بازرسی میدانی"))
                            )
                        )
                    } else if (existing.statusEnum() == NcStatus.CLOSED) {
                        val reopenedLogs = existing.logs + NcLogItem(
                            today,
                            inspectorAuthor,
                            "بازگشایی خودکار پس از تکرار مغایرت در گزارش بازرسی"
                        )
                        opsRepo.updateNonConformity(
                            wsId,
                            existing.id,
                            mapOf(
                                "status" to NcStatus.OPEN.name,
                                "note" to desc,
                                "dueDateShamsi" to existing.dueDateShamsi.ifBlank { due },
                                "logs" to reopenedLogs.map { it.toMap() }
                            )
                        )
                    }
                }
                nonCompliantMap.forEach { (key, _) ->
                    val src = "بند چک‌لیست $key"
                    val desc = checklistNotes[key]?.ifBlank { "عدم انطباق ثبت‌شده در چک‌لیست" } ?: "عدم انطباق ثبت‌شده در چک‌لیست"
                    val existing = existingNcs.firstOrNull { it.source == src }
                    if (existing == null) {
                        opsRepo.createNonConformity(
                            wsId,
                            workspace.memberUids,
                            NonConformity(
                                caseId = caseItem.id,
                                caseNo = caseItem.caseNo,
                                clientName = caseItem.clientName,
                                equipmentId = equipmentId,
                                source = src,
                                description = desc,
                                dueDateShamsi = due,
                                status = NcStatus.OPEN.name,
                                logs = listOf(NcLogItem(today, inspectorAuthor, "ثبت خودکار از چک‌لیست"))
                            )
                        )
                    } else if (existing.statusEnum() == NcStatus.CLOSED) {
                        val reopenedLogs = existing.logs + NcLogItem(
                            today,
                            inspectorAuthor,
                            "بازگشایی خودکار پس از ثبت مجدد عدم انطباق در چک‌لیست"
                        )
                        opsRepo.updateNonConformity(
                            wsId,
                            existing.id,
                            mapOf(
                                "status" to NcStatus.OPEN.name,
                                "note" to desc,
                                "dueDateShamsi" to existing.dueDateShamsi.ifBlank { due },
                                "logs" to reopenedLogs.map { it.toMap() }
                            )
                        )
                    }
                }
                existingNcs.filter { it.statusEnum() != NcStatus.CLOSED }.forEach { nc ->
                    val isReconciledTest = nc.source in testSourceKeySet && nc.source !in failedTestMap
                    val checkCode = if (nc.source.startsWith("بند چک‌لیست ")) {
                        nc.source.removePrefix("بند چک‌لیست ").trim()
                    } else null
                    val isReconciledCheck = checkCode != null &&
                        checklistAnswers.containsKey(checkCode) &&
                        checklistAnswers[checkCode] != "نامنطبق"
                    if (isReconciledTest || isReconciledCheck) {
                        val autoFixNote = nc.fixNote.ifBlank {
                            "رفع عدم انطباق تأییدشده در گزارش بازرسی میدانی ($today)"
                        }
                        val closedLogs = nc.logs + NcLogItem(
                            today,
                            inspectorAuthor,
                            "بسته‌شدن خودکار پس از رفع نقص در گزارش بازرسی"
                        )
                        opsRepo.updateNonConformity(
                            wsId,
                            nc.id,
                            mapOf(
                                "status" to NcStatus.CLOSED.name,
                                "fixNote" to autoFixNote,
                                "logs" to closedLogs.map { it.toMap() }
                            )
                        )
                    }
                }

                // Post commission accrual when certificate issued & accounting access
                val hasCommissionAccrual = journalsState.value.items().any {
                    !it.voided && it.refNo == caseItem.caseNo &&
                        it.lines.any { l -> l.accountCode == "2100" || l.accountCode == "5100" }
                }
                if (canIssueCert && canAccessAccounting && comm > 0 && !hasCommissionAccrual) {
                    acctRepo.postJournalEntry(
                        wsId = wsId,
                        financeUids = workspace.financeUids(),
                        lockDateShamsi = workspace.lockDateShamsi,
                        entryNo = nextJournalNo(),
                        dateShamsi = today,
                        memo = "شناسایی کارمزد کارشناس (${caseItem.expertName}) بابت ${caseItem.caseNo}",
                        costCenter = caseItem.costCenterEnum(),
                        lines = listOf(
                            JournalLine("5100", comm, 0.0, "هزینه کارمزد"),
                            JournalLine(
                                "2100",
                                0.0,
                                comm,
                                caseItem.expertName.ifBlank { "کارشناس" },
                                tafziliId = caseItem.expertId,
                                tafziliType = if (caseItem.expertId.isNotBlank()) TafziliPartyType.STAFF.name else "",
                                tafziliName = caseItem.expertName.ifBlank { "کارشناس" }
                            )
                        ),
                        refNo = caseItem.caseNo,
                        staffId = caseItem.expertId,
                        contractId = caseItem.contractId,
                        contractCode = caseItem.contractCode
                    )
                }

                // Publish to public certificate registry for online verification
                var pubResult: Result<Boolean>? = null
                if ((canIssueCert || targetStage >= 4 || trackingCode.isNotBlank()) &&
                    canManageCaseFinance &&
                    trackingCode.isNotBlank()
                ) {
                    val pubCert = PublicCertificate(
                        certCode = trackingCode,
                        certType = "INSPECTION",
                        workspaceId = wsId,
                        workspaceName = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
                        holderName = caseItem.clientName.ifBlank { caseItem.serviceName },
                        clientName = caseItem.clientName,
                        title = caseItem.serviceName.ifBlank { "گزارش بازرسی فنی و گواهی ایمنی" },
                        issuedDateShamsi = issuedDate.ifBlank { caseItem.dateShamsi.ifBlank { today } },
                        validUntilShamsi = validUntil,
                        scoreOrResult = resultStr,
                        durationOrRef = "پرونده ${caseItem.caseNo}",
                        revoked = false
                    )
                    pubResult = opsRepo.publishPublicCertificate(pubCert, confirmTimeoutMs = 8_000L)
                    if (pubResult.getOrNull() == true) {
                        recordCertSyncedOnServer(pubCert)
                    }
                }

                if (canIssueCert || targetStage >= 3 ||
                    testResults.any { it.hasEnteredValue() } ||
                    checklistAnswers.isNotEmpty()
                ) {
                    val updatedCase = caseItem.copy(
                        stage = targetStage,
                        visitDateShamsi = caseItem.visitDateShamsi.ifBlank { today },
                        gpsCoords = gpsCoords,
                        equipTypeFilter = equipTypeFilter,
                        equipmentId = equipmentId,
                        specs = specs,
                        instrumentIds = instrumentIds,
                        testResults = testResults,
                        checklistAnswers = checklistAnswers,
                        checklistNotes = checklistNotes,
                        inspectorNote = inspectorNote,
                        overallResult = resultStr,
                        hoursWorked = hoursWorked,
                        commissionAmount = comm,
                        fieldExpenseAmount = effectiveFieldExpense,
                        inspectorSignature = inspectorSig,
                        clientSignature = clientSig,
                        trackingCode = trackingCode,
                        issuedDateShamsi = issuedDate,
                        validUntilShamsi = validUntil,
                        projectAddress = cleanProjectAddress
                    )
                    launchLiveArchive { ctx -> archiveCaseReportPdf(ctx, updatedCase) }
                }

                _toastMessage.value = if (canIssueCert) {
                    when {
                        pubResult == null -> "گزارش نهایی و مدرک ($trackingCode) صادر و در بایگانی ذخیره شد."
                        pubResult.getOrNull() == true ->
                            "گزارش نهایی و مدرک ($trackingCode) صادر، در بایگانی ذخیره و در استعلام آنلاین ثبت شد."
                        pubResult.getOrNull() == false -> {
                            val prefix = if (certNumberOfflineFallback) {
                                "گواهینامه به‌صورت آفلاین با شماره $trackingCode صادر شد؛"
                            } else {
                                "گزارش و مدرک ($trackingCode) ذخیره شد؛"
                            }
                            "$prefix سرور استعلام آنلاین فعلاً در دسترس نیست (اینترنت/VPN را بررسی کنید). ثبت آنلاین در صف خودکار قرار گرفت."
                        }
                        else -> {
                            val errMsg = pubResult.exceptionOrNull()?.toPersianFirestoreMessage() ?: "خطای نامشخص"
                            "گزارش و مدرک ($trackingCode) ذخیره شد، اما ثبت در استعلام آنلاین ناموفق بود: $errMsg"
                        }
                    }
                } else {
                    "گزارش بازرسی میدانی ذخیره شد."
                }
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun updateCaseValidUntil(
        caseItem: InspectionCase,
        newValidUntilShamsi: String,
        newProjectAddress: String? = null
    ) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "ویرایش مشخصات اعتبار گواهینامه نیازمند دسترسی امور مالی بازرسی است."
            return
        }
        val cleanValidUntil = newValidUntilShamsi.trim()
        if (cleanValidUntil.isBlank()) {
            _toastMessage.value = "تاریخ انقضای گواهینامه را انتخاب کنید."
            return
        }
        val resolvedAddr = (newProjectAddress ?: caseItem.projectAddress).trim().take(500)
        viewModelScope.launch {
            val fields = mutableMapOf<String, Any?>(
                "validUntilShamsi" to cleanValidUntil,
                "projectAddress" to resolvedAddr
            )
            val res = opsRepo.updateCaseFields(wsId, caseItem.id, fields)
            if (res.isSuccess) {
                var pubResult: Result<Boolean>? = null
                if ((caseItem.stage >= 4 || caseItem.trackingCode.isNotBlank()) && caseItem.trackingCode.isNotBlank()) {
                    val pubCert = PublicCertificate(
                        certCode = caseItem.trackingCode,
                        certType = "INSPECTION",
                        workspaceId = wsId,
                        workspaceName = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
                        holderName = caseItem.clientName.ifBlank { caseItem.serviceName },
                        clientName = caseItem.clientName,
                        title = caseItem.serviceName.ifBlank { "گزارش بازرسی فنی و گواهی ایمنی" },
                        issuedDateShamsi = caseItem.issuedDateShamsi.ifBlank { caseItem.dateShamsi.ifBlank { effectiveDateShamsi() } },
                        validUntilShamsi = cleanValidUntil,
                        scoreOrResult = caseItem.overallResult.ifBlank { "تأیید و منطبق با استاندارد" },
                        durationOrRef = "پرونده ${caseItem.caseNo}",
                        revoked = false
                    )
                    pubResult = opsRepo.publishPublicCertificate(pubCert, confirmTimeoutMs = 8_000L)
                    if (pubResult.getOrNull() == true) {
                        recordCertSyncedOnServer(pubCert)
                    }
                }
                if (caseItem.stage >= 3 || caseItem.trackingCode.isNotBlank() ||
                    caseItem.testResults.any { it.hasEnteredValue() } ||
                    caseItem.checklistAnswers.isNotEmpty()
                ) {
                    val updatedCase = caseItem.copy(validUntilShamsi = cleanValidUntil, projectAddress = resolvedAddr)
                    launchLiveArchive { ctx -> archiveCaseReportPdf(ctx, updatedCase) }
                }
                _toastMessage.value = when {
                    pubResult?.isFailure == true ->
                        "مشخصات در پرونده ذخیره شد، اما همگام‌سازی استعلام آنلاین ناموفق بود: ${pubResult.exceptionOrNull()?.toPersianFirestoreMessage()}"
                    pubResult?.getOrNull() == false ->
                        "مشخصات در پرونده ذخیره شد و همگام‌سازی استعلام آنلاین در صف انتظار قرار گرفت (اتصال اینترنت/VPN را بررسی کنید)."
                    else -> "مشخصات اعتبار و نشانی پروژه گواهینامه به‌روزرسانی شد."
                }
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun renewInspectionCase(oldCase: InspectionCase) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "تمدید دوره‌ای پرونده نیازمند دسترسی امور مالی بازرسی است."
            return
        }
        if (oldCase.renewed) {
            _toastMessage.value = "این پرونده قبلاً تمدید سالانه شده است."
            return
        }
        viewModelScope.launch {
            val year = ShamsiCalendar.currentShamsiYear()
            val seq = nextCaseSequence(casesState.value.items(), year)
            val newCaseNo = "P-$year-$seq"
            val today = effectiveDateShamsi()
            val cleanTests = oldCase.testResults.map { it.copy(measured = "", manualResult = "") }
            val renewedCase = InspectionCase(
                caseNo = newCaseNo,
                clientId = oldCase.clientId,
                clientName = oldCase.clientName,
                serviceCode = oldCase.serviceCode,
                serviceName = oldCase.serviceName,
                costCenter = oldCase.costCenter,
                stage = 0,
                dateShamsi = today,
                timeStr = ShamsiCalendar.nowTimeStr(),
                pfUntilShamsi = ShamsiCalendar.addDaysShamsi(today, 15),
                description = "تمدید دوره‌ای پرونده ${oldCase.caseNo} — ${oldCase.description}".trim(),
                projectAddress = oldCase.projectAddress,
                lineItems = oldCase.lineItems,
                discount = oldCase.discount,
                subTotal = oldCase.subTotal,
                netAmount = oldCase.netAmount,
                vatAmount = oldCase.vatAmount,
                expertId = oldCase.expertId,
                expertUid = oldCase.expertUid,
                expertName = oldCase.expertName,
                equipTypeFilter = oldCase.equipTypeFilter,
                equipmentId = oldCase.equipmentId,
                specs = oldCase.specs,
                testResults = cleanTests,
                contractId = oldCase.contractId,
                contractCode = oldCase.contractCode,
                contractTitle = oldCase.contractTitle
            )
            val createRes = opsRepo.createCase(wsId, workspace.memberUids, renewedCase)
            if (createRes.isSuccess) {
                opsRepo.updateCaseFields(wsId, oldCase.id, mapOf("renewed" to true))
                launchLiveArchive { ctx -> archiveCaseFinancialAndContractPdf(ctx, renewedCase) }
                _toastMessage.value = "پرونده تمدید دوره‌ای با شماره $newCaseNo ایجاد و در بایگانی ذخیره شد."
            } else {
                createRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun addCasePhoto(caseId: String, itemKey: String, caption: String, gpsCoords: String, localPath: String, thumbBase64: String, capturedAt: String) {
        if (!canEditCaseFieldInspection) {
            _toastMessage.value = "ثبت تصویر بازرسی فقط برای کارشناس، مدیر یا حسابدار مجاز است."
            return
        }
        viewModelScope.launch {
            val photo = CasePhoto(
                caseId = caseId,
                itemKey = itemKey,
                caption = caption,
                gpsCoords = gpsCoords,
                capturedAtShamsi = capturedAt,
                localFilePath = localPath,
                thumbnailBase64 = thumbBase64
            )
            val res = opsRepo.addCasePhoto(
                wsId,
                workspace.memberUids,
                photo
            )
            res.onSuccess {
                val targetCase = casesState.value.items().firstOrNull { it.id == caseId }
                if (targetCase != null) {
                    launchLiveArchive { ctx ->
                        val bytes = FullArchiveExporter.resolvePhotoBytesPublic(localPath, thumbBase64)
                            ?: return@launchLiveArchive Result.failure(IllegalStateException("داده تصویر بازرسی یافت نشد."))
                        val existingCount = runCatching { opsRepo.fetchCasePhotosOnce(wsId, caseId, currentUserId).size }.getOrDefault(1).coerceAtLeast(1)
                        FullArchiveExporter.saveLiveDocumentBytes(
                            context = ctx,
                            workspaceName = workspace.name,
                            relativeDirSegments = listOf(
                                FullArchiveExporter.DIR_INSPECTION_CASES,
                                FullArchiveExporter.caseFolderName(targetCase),
                                FullArchiveExporter.DIR_CASE_PHOTOS
                            ),
                            fileName = FullArchiveExporter.casePhotoFileName(existingCount, photo),
                            mimeType = "image/jpeg",
                            bytes = bytes
                        )
                    }
                }
                _toastMessage.value = if (isFinanceUser) {
                    "تصویر مستند با واترمارک تاریخ و GPS در بایگانی ذخیره شد."
                } else {
                    "تصویر مستند با واترمارک تاریخ و GPS ثبت شد."
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun addWorkspaceLicensesFromUris(
        context: Context,
        uris: List<Uri>,
        onComplete: ((addedCount: Int, totalCount: Int) -> Unit)? = null
    ) {
        if (!isAdmin) {
            _toastMessage.value = "مدیریت مجوزهای شرکت بازرسی فقط برای مدیرعامل / ادمین مجاز است."
            onComplete?.invoke(0, uris.size)
            return
        }
        if (uris.isEmpty()) {
            onComplete?.invoke(0, 0)
            return
        }
        val appCtx = context.applicationContext
        viewModelScope.launch {
            var added = 0
            val baseOrder = (inspectionLicensesState.value.items().maxOfOrNull { it.sortOrder } ?: 0) + 1
            for ((idx, uri) in uris.withIndex()) {
                val encoded = com.example.util.DigitalSealHelper.processDocumentImageFromUri(
                    context = appCtx,
                    uri = uri,
                    maxDimPx = 1280,
                    maxBase64Len = 190_000
                ) ?: continue
                val res = opsRepo.addWorkspaceLicense(
                    wsId = wsId,
                    memberUids = workspace.memberUids,
                    item = InspectionLicenseItem(
                        title = "",
                        licenseNo = "",
                        imageBase64 = encoded,
                        includeInReport = true,
                        sortOrder = baseOrder + idx
                    )
                )
                if (res.isSuccess) added++
            }
            _toastMessage.value = if (added > 0) {
                "${ShamsiCalendar.toPersianDigits(added.toString())} تصویر مجوز شرکت بازرسی اضافه شد."
            } else {
                "خطا در پردازش یا ذخیره تصویر مجوز انتخاب‌شده."
            }
            onComplete?.invoke(added, uris.size)
        }
    }

    fun updateWorkspaceLicense(
        licenseId: String,
        title: String? = null,
        licenseNo: String? = null,
        includeInReport: Boolean? = null
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            val fields = mutableMapOf<String, Any?>()
            if (title != null) fields["title"] = title
            if (licenseNo != null) fields["licenseNo"] = licenseNo
            if (includeInReport != null) fields["includeInReport"] = includeInReport
            if (fields.isEmpty()) return@launch
            val res = opsRepo.updateWorkspaceLicense(wsId, licenseId, fields)
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteWorkspaceLicense(licenseId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = opsRepo.deleteWorkspaceLicense(wsId, licenseId)
            res.onSuccess { _toastMessage.value = "مجوز از فهرست حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun addCaseProjectPlansFromUris(
        context: Context,
        caseId: String,
        uris: List<Uri>,
        onComplete: ((addedCount: Int, totalCount: Int) -> Unit)? = null
    ) {
        if (!canEditCaseFieldInspection && !canManageCaseFinance) {
            _toastMessage.value = "افزودن نقشه پروژه نیازمند دسترسی کارشناسی یا مالی پرونده است."
            onComplete?.invoke(0, uris.size)
            return
        }
        if (uris.isEmpty()) {
            onComplete?.invoke(0, 0)
            return
        }
        val appCtx = context.applicationContext
        viewModelScope.launch {
            var added = 0
            val existingCount = runCatching { opsRepo.fetchCaseProjectPlansOnce(wsId, caseId, currentUserId).size }.getOrDefault(0)
            for ((idx, uri) in uris.withIndex()) {
                val encoded = com.example.util.DigitalSealHelper.processDocumentImageFromUri(
                    context = appCtx,
                    uri = uri,
                    maxDimPx = 1280,
                    maxBase64Len = 190_000
                ) ?: continue
                val res = opsRepo.addCaseProjectPlan(
                    wsId = wsId,
                    memberUids = workspace.memberUids,
                    plan = CaseProjectPlan(
                        caseId = caseId,
                        title = "",
                        imageBase64 = encoded,
                        includeInReport = true,
                        sortOrder = existingCount + idx + 1
                    )
                )
                if (res.isSuccess) added++
            }
            _toastMessage.value = if (added > 0) {
                "${ShamsiCalendar.toPersianDigits(added.toString())} نقشه به پرونده الصاق شد."
            } else {
                "خطا در پردازش یا ذخیره تصویر نقشه انتخاب‌شده."
            }
            onComplete?.invoke(added, uris.size)
        }
    }

    fun updateCaseProjectPlan(
        caseId: String,
        planId: String,
        title: String? = null,
        includeInReport: Boolean? = null
    ) {
        if (!canEditCaseFieldInspection && !canManageCaseFinance) return
        viewModelScope.launch {
            val fields = mutableMapOf<String, Any?>()
            if (title != null) fields["title"] = title
            if (includeInReport != null) fields["includeInReport"] = includeInReport
            if (fields.isEmpty()) return@launch
            val res = opsRepo.updateCaseProjectPlan(wsId, caseId, planId, fields)
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteCaseProjectPlan(caseId: String, planId: String) {
        if (!canEditCaseFieldInspection && !canManageCaseFinance) return
        viewModelScope.launch {
            val res = opsRepo.deleteCaseProjectPlan(wsId, caseId, planId)
            res.onSuccess { _toastMessage.value = "نقشه پروژه حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    // ==================== TRAINING COURSES ====================

    fun saveCourse(course: TrainingCourse) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "تعریف یا ویرایش ساختار دوره نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.saveCourse(wsId, workspace.memberUids, course)
            res.onSuccess {
                launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, course, emptyList()) }
                _toastMessage.value = "اطلاعات دوره آموزشی ذخیره شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateCourseInstructor(
        course: TrainingCourse,
        instructor: StaffMember?,
        instructorFee: Double
    ) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "تغییر مدرس یا حق‌التدریس دوره نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val cleanFee = instructorFee.coerceAtLeast(0.0)
            val fields = mapOf<String, Any?>(
                "instructorId" to instructor?.id.orEmpty(),
                "instructorUid" to instructor?.uid.orEmpty(),
                "instructorName" to instructor?.name.orEmpty(),
                "instructorSignatureBase64" to instructor?.signatureImageBase64.orEmpty(),
                "instructorFee" to cleanFee
            )
            val res = opsRepo.updateCourseFields(wsId, liveCourse.id, fields)
            res.onSuccess {
                val updatedCourse = liveCourse.copy(
                    instructorId = instructor?.id.orEmpty(),
                    instructorUid = instructor?.uid.orEmpty(),
                    instructorName = instructor?.name.orEmpty(),
                    instructorSignatureBase64 = instructor?.signatureImageBase64.orEmpty(),
                    instructorFee = cleanFee
                )
                val issued = updatedCourse.attendees.filter { it.certNo.isNotBlank() }
                launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, issued) }
                _toastMessage.value = "مدرس و حق‌التدریس دوره به‌روزرسانی شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateCourseAttendeesAndIssueCert(
        course: TrainingCourse,
        updatedAttendees: List<CourseAttendee>,
        issueForAttendeeId: String? = null
    ) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "مدیریت فهرست فراگیران و صدور گواهینامه نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val finalList = liveCourse.syncAttendeesWithInvoices(sourceAttendees = updatedAttendees).toMutableList()
            var issuedAttendee: CourseAttendee? = null
            if (issueForAttendeeId != null) {
                val idx = finalList.indexOfFirst { it.attendeeId == issueForAttendeeId }
                if (idx >= 0) {
                    val att = finalList[idx]
                    val absences = att.absenceCount(liveCourse.totalSessions)
                    if (absences > liveCourse.maxAbsences) {
                        _toastMessage.value = "صدور گواهینامه مجاز نیست: تعداد غیبت ($absences) بیش از سقف مجاز (${liveCourse.maxAbsences}) است."
                        return@launch
                    }
                    if (att.totalScore() < liveCourse.minPassingScore) {
                        _toastMessage.value = "صدور گواهینامه مجاز نیست: نمره کل (${att.totalScore()}) کمتر از حد نصاب (${liveCourse.minPassingScore}) است."
                        return@launch
                    }
                    if (liveCourse.requirePaymentForCert && !liveCourse.isAttendeeSettled(att)) {
                        _toastMessage.value = if (att.isCompanySponsored()) {
                            "صدور گواهینامه قفل است: فاکتور شرکت «${att.clientName}» هنوز تسویه نشده است."
                        } else {
                            "صدور گواهینامه قفل است: شهریه این فراگیر آزاد هنوز تسویه نشده است."
                        }
                        return@launch
                    }
                    val certNo = att.certNo.ifBlank {
                        workspaceRepo.allocateNextCertNumber(workspace).getOrNull()
                            ?: "${workspace.certPrefix}-${liveCourse.courseCode}-${idx + 1}"
                    }
                    val updatedAtt = att.copy(
                        certNo = certNo,
                        issuedDateShamsi = effectiveDateShamsi(),
                        feePaid = if (liveCourse.isAttendeeSettled(att)) true else att.feePaid
                    )
                    finalList[idx] = updatedAtt
                    issuedAttendee = updatedAtt
                }
            }
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                mapOf("attendees" to finalList.map { it.toMap() })
            )
            res.onSuccess {
                if (liveCourse.sharedExamToken.isNotBlank() && liveCourse.examQuestions.isNotEmpty()) {
                    opsRepo.createOrSyncSharedPublicExam(
                        wsId = wsId,
                        workspaceName = workspace.name,
                        memberUids = workspace.memberUids,
                        course = liveCourse.copy(attendees = finalList),
                        createdAtShamsi = effectiveDateShamsi(),
                        forceNewToken = false
                    )
                }
                val att = issuedAttendee
                if (att != null) {
                    val pubCert = PublicCertificate(
                        certCode = att.certNo,
                        certType = "TRAINING",
                        workspaceId = wsId,
                        workspaceName = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
                        holderName = att.name.ifBlank { "فراگیر" },
                        clientName = att.clientName.ifBlank { "متقاضی آزاد" },
                        title = liveCourse.title.ifBlank { "گواهینامه دوره آموزشی" },
                        issuedDateShamsi = att.issuedDateShamsi.ifBlank { effectiveDateShamsi() },
                        validUntilShamsi = ShamsiCalendar.addMonthsShamsi(att.issuedDateShamsi, liveCourse.validMonths),
                        scoreOrResult = "${ShamsiCalendar.formatPlainNumber(att.totalScore())} از ۱۰۰",
                        durationOrRef = "${ShamsiCalendar.formatPlainNumber(liveCourse.durationHours)} ساعت (کد ${liveCourse.courseCode})",
                        revoked = false
                    )
                    val pubRes = opsRepo.publishPublicCertificate(pubCert, confirmTimeoutMs = 8_000L)
                    if (pubRes.getOrNull() == true) {
                        recordCertSyncedOnServer(pubCert)
                    }
                    val updatedCourse = liveCourse.copy(attendees = finalList)
                    launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, listOf(att)) }
                    _toastMessage.value = when {
                        pubRes.getOrNull() == true ->
                            "گواهینامه ${att.name} با سریال ${att.certNo} صادر، در بایگانی ذخیره و در سامانه استعلام ثبت شد."
                        pubRes.getOrNull() == false ->
                            "گواهینامه ${att.name} با سریال ${att.certNo} صادر شد؛ ثبت در استعلام آنلاین در صف انتظار است (اینترنت/VPN را بررسی کنید)."
                        else ->
                            "گواهینامه ${att.name} (${att.certNo}) صادر شد، اما ثبت استعلام آنلاین ناموفق بود: ${pubRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                    }
                } else {
                    val updatedCourse = liveCourse.copy(attendees = finalList)
                    launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, emptyList()) }
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun importCompanyAttendeesFromExcel(
        course: TrainingCourse,
        importedAttendees: List<CourseAttendee>,
        companyLabel: String
    ) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "بارگذاری فهرست فراگیران نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        if (importedAttendees.isEmpty()) {
            _toastMessage.value = "ردیف معتبری در فایل اکسل یا CSV یافت نشد."
            return
        }
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val existingNids = liveCourse.attendees
                .map { ExamMessagingHelper.normalizeNationalId(it.nationalId) }
                .filter { it.isNotBlank() }
                .toMutableSet()
            val newOnes = mutableListOf<CourseAttendee>()
            var duplicateSkipped = 0
            for (att in importedAttendees) {
                val nid = ExamMessagingHelper.normalizeNationalId(att.nationalId)
                if (nid.isNotBlank() && !existingNids.add(nid)) {
                    duplicateSkipped++
                    continue
                }
                newOnes += if (att.isCompanySponsored()) att.copy(tuitionFee = 0.0) else att
            }
            if (newOnes.isEmpty()) {
                _toastMessage.value = "تمام نفرات این فایل قبلاً در دوره ثبت شده‌اند."
                return@launch
            }
            val merged = liveCourse.syncAttendeesWithInvoices(
                sourceAttendees = liveCourse.attendees + newOnes
            )
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                mapOf("attendees" to merged.map { it.toMap() })
            )
            res.onSuccess {
                val updatedCourse = liveCourse.copy(attendees = merged)
                if (liveCourse.sharedExamToken.isNotBlank() && liveCourse.examQuestions.isNotEmpty()) {
                    opsRepo.createOrSyncSharedPublicExam(
                        wsId = wsId,
                        workspaceName = workspace.name,
                        memberUids = workspace.memberUids,
                        course = updatedCourse,
                        createdAtShamsi = effectiveDateShamsi(),
                        forceNewToken = false
                    )
                }
                launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, emptyList()) }
                val withMobile = newOnes.count { it.phone.isNotBlank() }
                val dupPart = if (duplicateSkipped > 0) " ($duplicateSkipped تکراری رد شد)" else ""
                val labelPart = if (companyLabel.isNotBlank()) "برای «$companyLabel» " else ""
                _toastMessage.value = ShamsiCalendar.toPersianDigits(
                    "${newOnes.size} فراگیر ${labelPart}وارد شد ($withMobile نفر دارای موبایل)$dupPart."
                )
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun issueAllEligibleCertificates(course: TrainingCourse) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "صدور گروهی گواهینامه‌ها نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val today = effectiveDateShamsi()
            val eligibleIndices = mutableListOf<Int>()
            var skippedIneligible = 0
            liveCourse.attendees.forEachIndexed { idx, att ->
                if (att.certNo.isBlank()) {
                    val absOk = att.absenceCount(liveCourse.totalSessions) <= liveCourse.maxAbsences
                    val scoreOk = att.totalScore() >= liveCourse.minPassingScore
                    val payOk = !liveCourse.requirePaymentForCert || liveCourse.isAttendeeSettled(att)
                    if (absOk && scoreOk && payOk) {
                        eligibleIndices.add(idx)
                    } else {
                        skippedIneligible++
                    }
                }
            }
            if (eligibleIndices.isEmpty()) {
                val alreadyIssued = liveCourse.attendees.count { it.certNo.isNotBlank() }
                _toastMessage.value = if (alreadyIssued > 0 && skippedIneligible == 0) {
                    "تمام فراگیران دارای گواهینامه صادرشده هستند."
                } else {
                    "فراگیر واجد شرایط جدیدی یافت نشد ($skippedIneligible نفر به دلیل نمره، غیبت یا شهریه مجاز نیستند)."
                }
                return@launch
            }

            val serials = workspaceRepo.allocateBatchCertNumbers(workspace, eligibleIndices.size).getOrElse {
                _toastMessage.value = it.toPersianFirestoreMessage()
                return@launch
            }
            val updatedList = liveCourse.attendees.toMutableList()
            val toPublish = mutableListOf<PublicCertificate>()
            eligibleIndices.forEachIndexed { pos, attIdx ->
                val serial = serials[pos]
                val prev = updatedList[attIdx]
                val updated = prev.copy(
                    certNo = serial,
                    issuedDateShamsi = today,
                    feePaid = if (liveCourse.isAttendeeSettled(prev)) true else prev.feePaid
                )
                updatedList[attIdx] = updated
                toPublish += PublicCertificate(
                    certCode = serial,
                    certType = "TRAINING",
                    workspaceId = wsId,
                    workspaceName = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
                    holderName = updated.name,
                    clientName = updated.clientName.ifBlank { "متقاضی آزاد" },
                    title = liveCourse.title,
                    issuedDateShamsi = today,
                    validUntilShamsi = ShamsiCalendar.addMonthsShamsi(today, liveCourse.validMonths),
                    scoreOrResult = "${ShamsiCalendar.formatPlainNumber(updated.totalScore())} از ۱۰۰",
                    durationOrRef = "${ShamsiCalendar.formatPlainNumber(liveCourse.durationHours)} ساعت (کد ${liveCourse.courseCode})",
                    revoked = false
                )
            }
            val res = opsRepo.updateCourseFields(wsId, liveCourse.id, mapOf("attendees" to updatedList.map { it.toMap() }))
            res.onSuccess {
                val batchRes = opsRepo.publishPublicCertificatesBatch(toPublish, confirmTimeoutMs = 8_000L)
                if (batchRes.serverConfirmedCount > 0) {
                    toPublish.forEach { recordCertSyncedOnServer(it) }
                }
                val updatedCourse = liveCourse.copy(attendees = updatedList)
                val newlyIssued = eligibleIndices.map { updatedList[it] }
                launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, newlyIssued) }
                val skipMsg = if (skippedIneligible > 0) " ($skippedIneligible نفر فاقد شرایط یا بدهکار رد شدند)" else ""
                _toastMessage.value = when {
                    batchRes.failedCount > 0 ->
                        "${eligibleIndices.size} گواهینامه صادر شد، اما ${batchRes.failedCount} مورد در استعلام آنلاین خطا داد: ${batchRes.firstErrorMessage}$skipMsg."
                    batchRes.queuedOfflineCount > 0 ->
                        "${eligibleIndices.size} گواهینامه صادر شد (${batchRes.serverConfirmedCount} تایید آنلاین، ${batchRes.queuedOfflineCount} در صف همگام‌سازی)$skipMsg."
                    else ->
                        "${eligibleIndices.size} گواهینامه صادر، در بایگانی ذخیره و در استعلام آنلاین ثبت شد$skipMsg."
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun markAllAttendeesPresentForSession(course: TrainingCourse, sessionNumber: Int) {
        if (!canEditCourseAttendanceAndScores) {
            _toastMessage.value = "ثبت حضور و غیاب فقط برای مدرس، مدیر یا حسابدار مجاز است."
            return
        }
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val key = "s$sessionNumber"
            val updatedList = liveCourse.attendees.map { att ->
                att.copy(attendanceBySession = att.attendanceBySession + (key to true))
            }
            val res = opsRepo.updateCourseFields(wsId, liveCourse.id, mapOf("attendees" to updatedList.map { it.toMap() }))
            res.onSuccess {
                val updatedCourse = liveCourse.copy(attendees = updatedList)
                launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, emptyList()) }
                _toastMessage.value = "حضور همه فراگیران در جلسه $sessionNumber ثبت شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun toggleAttendeeSessionAttendance(
        course: TrainingCourse,
        attendeeId: String,
        sessionNumber: Int
    ) {
        if (!canEditCourseAttendanceAndScores) {
            _toastMessage.value = "ثبت حضور و غیاب فقط برای مدرس، مدیر یا حسابدار مجاز است."
            return
        }
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val key = "s$sessionNumber"
            val updatedList = liveCourse.attendees.map { att ->
                if (att.attendeeId == attendeeId) {
                    val cur = att.attendanceBySession[key] == true
                    att.copy(attendanceBySession = att.attendanceBySession + (key to !cur))
                } else att
            }
            val res = opsRepo.updateCourseFields(wsId, liveCourse.id, mapOf("attendees" to updatedList.map { it.toMap() }))
            res.onSuccess {
                val updatedCourse = liveCourse.copy(attendees = updatedList)
                launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, emptyList()) }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateAttendeeScoresOnly(
        course: TrainingCourse,
        attendeeId: String,
        theoryScore: Double,
        practicalScore: Double
    ) {
        if (!canEditCourseAttendanceAndScores) {
            _toastMessage.value = "ویرایش نمره فراگیر فقط برای مدرس، مدیر یا حسابدار مجاز است."
            return
        }
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val target = liveCourse.attendees.firstOrNull { it.attendeeId == attendeeId } ?: return@launch
            val cleanTheory = theoryScore.coerceIn(0.0, 100.0)
            val cleanPractical = practicalScore.coerceIn(0.0, 100.0)
            val theoryChanged = kotlin.math.abs(cleanTheory - target.theoryScore) > 0.001
            val updatedList = liveCourse.attendees.map { att ->
                if (att.attendeeId == attendeeId) {
                    att.copy(
                        theoryScore = cleanTheory,
                        practicalScore = cleanPractical,
                        examScoreEditedManually = att.examScoreEditedManually || theoryChanged
                    )
                } else att
            }
            val res = opsRepo.updateCourseFields(wsId, liveCourse.id, mapOf("attendees" to updatedList.map { it.toMap() }))
            res.onSuccess {
                val updatedCourse = liveCourse.copy(attendees = updatedList)
                val certAtts = updatedList.filter { it.attendeeId == attendeeId && it.certNo.isNotBlank() }
                launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, certAtts) }
                _toastMessage.value = "نمرات ${target.name} ذخیره شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    private fun certSyncSignature(cert: PublicCertificate): String = listOf(
        QrHelper.normalizeCertDocId(cert.certCode),
        cert.holderName.trim(),
        cert.title.trim(),
        cert.issuedDateShamsi.trim(),
        cert.validUntilShamsi.trim(),
        cert.scoreOrResult.trim(),
        cert.revoked.toString()
    ).joinToString("|")

    private fun loadSyncedCertSigs(): MutableSet<String> {
        val ctx = attachedAppContext
        if (ctx != null) {
            val prefs = ctx.getSharedPreferences("parham_cert_sync_v1", Context.MODE_PRIVATE)
            val saved = prefs.getStringSet("synced_$wsId", emptySet()).orEmpty()
            synchronized(inMemorySyncedCertSigs) {
                inMemorySyncedCertSigs.addAll(saved)
                return inMemorySyncedCertSigs.toMutableSet()
            }
        }
        return synchronized(inMemorySyncedCertSigs) { inMemorySyncedCertSigs.toMutableSet() }
    }

    private fun recordCertSyncedOnServer(cert: PublicCertificate) {
        val sig = certSyncSignature(cert)
        if (sig.isBlank()) return
        synchronized(inMemorySyncedCertSigs) {
            inMemorySyncedCertSigs.add(sig)
            val copy = inMemorySyncedCertSigs.toSet()
            attachedAppContext?.getSharedPreferences("parham_cert_sync_v1", Context.MODE_PRIVATE)
                ?.edit()
                ?.putStringSet("synced_$wsId", copy)
                ?.apply()
        }
    }

    private fun buildPublicCertificateForCase(c: InspectionCase): PublicCertificate? {
        if (c.stage < 4 && c.trackingCode.isBlank()) return null
        val rawCode = c.trackingCode.trim().ifBlank { c.caseNo.trim() }
        if (QrHelper.normalizeCertDocId(rawCode).isBlank()) return null
        val iss = c.issuedDateShamsi.ifBlank { c.dateShamsi.ifBlank { effectiveDateShamsi() } }
        val validUntil = c.validUntilShamsi.ifBlank { ShamsiCalendar.addMonthsShamsi(iss, 12) }
        return PublicCertificate(
            certCode = rawCode,
            certType = "INSPECTION",
            workspaceId = wsId,
            workspaceName = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
            holderName = c.clientName.ifBlank { c.serviceName },
            clientName = c.clientName,
            title = c.serviceName.ifBlank { "گزارش بازرسی فنی و گواهی ایمنی" },
            issuedDateShamsi = iss,
            validUntilShamsi = validUntil,
            scoreOrResult = c.overallResult.ifBlank { "تأیید و منطبق با استاندارد" },
            durationOrRef = "پرونده ${c.caseNo}",
            revoked = false
        )
    }

    private fun collectAllIssuedPublicCertificates(): List<PublicCertificate> {
        val certs = mutableListOf<PublicCertificate>()
        if (canCreateOrManageCourses) {
            coursesState.value.items().forEach { crs ->
                crs.attendees.filter { it.certNo.isNotBlank() }.forEach { att ->
                    val iss = att.issuedDateShamsi.ifBlank { crs.periodShamsi.ifBlank { ShamsiCalendar.todayShamsi() } }
                    certs += PublicCertificate(
                        certCode = att.certNo,
                        certType = "TRAINING",
                        workspaceId = wsId,
                        workspaceName = workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" },
                        holderName = att.name.ifBlank { "فراگیر" },
                        clientName = att.clientName.ifBlank { "متقاضی آزاد" },
                        title = crs.title.ifBlank { "گواهینامه دوره آموزشی" },
                        issuedDateShamsi = iss,
                        validUntilShamsi = ShamsiCalendar.addMonthsShamsi(iss, crs.validMonths),
                        scoreOrResult = "${ShamsiCalendar.formatPlainNumber(att.totalScore())} از ۱۰۰",
                        durationOrRef = "${ShamsiCalendar.formatPlainNumber(crs.durationHours)} ساعت (کد ${crs.courseCode})",
                        revoked = false
                    )
                }
            }
        }
        if (canManageCaseFinance) {
            casesState.value.items().forEach { c ->
                buildPublicCertificateForCase(c)?.let { certs += it }
            }
        }
        return certs
    }

    private fun schedulePendingCertificateAutoSync(initialDelayMs: Long = 1_500L) {
        if (!canManageCaseFinance && !canCreateOrManageCourses) return
        if (certAutoSyncJob?.isActive == true) return
        certAutoSyncJob = viewModelScope.launch {
            delay(initialDelayMs)
            val allCerts = collectAllIssuedPublicCertificates()
            if (allCerts.isEmpty()) return@launch
            val syncedSigs = loadSyncedCertSigs()
            val pending = allCerts.filter { certSyncSignature(it) !in syncedSigs }
            if (pending.isEmpty()) return@launch
            for (cert in pending) {
                val res = opsRepo.publishPublicCertificate(cert, confirmTimeoutMs = 6_000L)
                if (res.getOrNull() == true) {
                    recordCertSyncedOnServer(cert)
                } else if (res.getOrNull() == false) {
                    // Server offline or blocked; stop background sweep and retry on next connectivity recovery
                    break
                }
            }
        }
    }

    fun publishSingleCaseCertificateOnline(caseItem: InspectionCase) {
        if (!canManageCaseFinance) {
            _toastMessage.value = "ثبت یا همگام‌سازی گواهینامه در استعلام آنلاین نیازمند دسترسی امور مالی بازرسی است."
            return
        }
        val cert = buildPublicCertificateForCase(caseItem)
        if (cert == null) {
            _toastMessage.value = "ابتدا گواهینامه پرونده را در تب اجرا صادر کنید تا کد رهگیری ایجاد شود."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.publishPublicCertificate(cert, confirmTimeoutMs = 10_000L)
            res.onSuccess { confirmedOnServer ->
                if (confirmedOnServer) {
                    recordCertSyncedOnServer(cert)
                    _toastMessage.value = "گواهینامه (${cert.certCode}) در سرور استعلام آنلاین با موفقیت ثبت و تأیید شد ✓"
                } else {
                    _toastMessage.value = "سرور استعلام آنلاین فعلاً در دسترس نیست (اینترنت/VPN را بررسی کنید)؛ گواهینامه در صف ثبت خودکار قرار گرفت."
                }
            }.onFailure { err ->
                _toastMessage.value = "خطا در ثبت آنلاین گواهینامه: ${err.toPersianFirestoreMessage()}"
            }
        }
    }

    fun syncAllCertificatesOnline() {
        if (!canManageCaseFinance && !canCreateOrManageCourses) {
            _toastMessage.value = "همگام‌سازی گواهینامه‌ها فقط برای مدیران بازرسی یا آموزش مجاز است."
            return
        }
        viewModelScope.launch {
            val certs = collectAllIssuedPublicCertificates()
            if (certs.isEmpty()) {
                _toastMessage.value = "گواهینامه صادرشده‌ای برای همگام‌سازی یافت نشد."
                return@launch
            }
            var confirmed = 0
            var queuedOffline = 0
            var failed = 0
            var firstErr: String? = null
            var effectiveTimeout = 10_000L
            for (cert in certs) {
                val res = opsRepo.publishPublicCertificate(cert, confirmTimeoutMs = effectiveTimeout)
                res.onSuccess { serverConfirmed ->
                    if (serverConfirmed) {
                        confirmed++
                        recordCertSyncedOnServer(cert)
                    } else {
                        queuedOffline++
                        effectiveTimeout = 350L
                    }
                }.onFailure { err ->
                    failed++
                    if (firstErr == null) firstErr = err.toPersianFirestoreMessage()
                }
            }
            _toastMessage.value = when {
                confirmed == certs.size ->
                    "همه ${ShamsiCalendar.toPersianDigits(confirmed.toString())} گواهینامه در سرور استعلام آنلاین با موفقیت ثبت و تأیید شد ✓"
                queuedOffline > 0 && confirmed == 0 && failed == 0 ->
                    "سرور استعلام در دسترس نیست (VPN/اینترنت را بررسی کنید)؛ ${ShamsiCalendar.toPersianDigits(queuedOffline.toString())} گواهینامه در صف همگام‌سازی قرار گرفت."
                else -> buildString {
                    append("${ShamsiCalendar.toPersianDigits(confirmed.toString())} مورد در سرور ثبت شد")
                    if (queuedOffline > 0) append("، ${ShamsiCalendar.toPersianDigits(queuedOffline.toString())} مورد در صف آفلاین")
                    if (failed > 0) append("، ${ShamsiCalendar.toPersianDigits(failed.toString())} مورد با خطا مواجه شد: ${firstErr.orEmpty()}")
                    append(".")
                }
            }
        }
    }

    fun updateCourseTemplateStyle(course: TrainingCourse, style: String) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "تغییر قالب گواهینامه نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.updateCourseFields(wsId, course.id, mapOf("templateStyle" to style))
            res.onSuccess {
                val updatedCourse = course.copy(templateStyle = style)
                val issued = updatedCourse.attendees.filter { it.certNo.isNotBlank() }
                if (issued.isNotEmpty()) {
                    launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, issued) }
                }
                _toastMessage.value = "قالب گواهینامه دوره به‌روزرسانی شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateCourseCertLayout(
        course: TrainingCourse,
        templateStyle: String,
        certLayoutJson: String,
        instructorSignatureBase64: String? = null
    ) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "تغییر چیدمان گواهینامه نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        viewModelScope.launch {
            val fields = mutableMapOf<String, Any?>(
                "templateStyle" to templateStyle,
                "certLayoutJson" to certLayoutJson
            )
            if (instructorSignatureBase64 != null) {
                fields["instructorSignatureBase64"] = instructorSignatureBase64
            }
            val res = opsRepo.updateCourseFields(wsId, course.id, fields)
            res.onSuccess {
                val updatedCourse = course.copy(
                    templateStyle = templateStyle,
                    certLayoutJson = certLayoutJson,
                    instructorSignatureBase64 = instructorSignatureBase64 ?: course.instructorSignatureBase64
                )
                val issued = updatedCourse.attendees.filter { it.certNo.isNotBlank() }
                if (issued.isNotEmpty()) {
                    launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, issued) }
                }
                _toastMessage.value = "قالب، متن و مهر/امضاهای گواهینامه دوره ذخیره شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveWorkspaceDefaultCertLayout(certLayoutJson: String) {
        if (!canManageServicesAndSettings) {
            _toastMessage.value = "تغییر چیدمان پیش‌فرض شرکت فقط برای مدیر مجاز است."
            return
        }
        viewModelScope.launch {
            val res = workspaceRepo.updateWorkspaceSettings(
                wsId,
                mapOf("defaultCertLayoutJson" to certLayoutJson)
            )
            res.onSuccess { _toastMessage.value = "چیدمان فعلی به عنوان پیش‌فرض کل شرکت ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveWorkspaceCertificateSeals(
        stampImageBase64: String,
        directorSignatureBase64: String,
        techDirectorName: String,
        techDirectorSignatureBase64: String
    ) {
        if (!canManageServicesAndSettings) return
        viewModelScope.launch {
            val res = workspaceRepo.updateWorkspaceSettings(
                wsId,
                mapOf(
                    "stampImageBase64" to stampImageBase64,
                    "directorSignatureBase64" to directorSignatureBase64,
                    "techDirectorName" to techDirectorName.trim().take(160),
                    "techDirectorSignatureBase64" to techDirectorSignatureBase64
                )
            )
            res.onSuccess {
                launchLiveArchive { ctx ->
                    archiveSealsBatch(ctx, stampImageBase64, directorSignatureBase64, techDirectorSignatureBase64)
                }
                _toastMessage.value = "مهر و امضای گواهینامه ذخیره شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveWorkspaceInvoiceLayout(invoiceLayoutJson: String) {
        if (!canManageServicesAndSettings) {
            _toastMessage.value = "تغییر تنظیمات مهر و امضای پیش‌فاکتور و فاکتور فقط در بخش تنظیمات شرکت مجاز است."
            return
        }
        viewModelScope.launch {
            val res = workspaceRepo.updateWorkspaceSettings(
                wsId,
                mapOf("invoiceLayoutJson" to invoiceLayoutJson)
            )
            res.onSuccess { _toastMessage.value = "چیدمان و تنظیمات مهر و امضای پیش‌فاکتور و فاکتور ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveReportSidebarLogos(logos: List<String>) {
        if (!canManageServicesAndSettings && !canManageCaseFinance) {
            _toastMessage.value = "ویرایش لوگوهای کادر گواهینامه نیازمند دسترسی تنظیمات یا مدیریت پرونده است."
            return
        }
        val clean = logos.map { it.trim() }
            .filter { it.isNotBlank() && it.length <= 40_000 }
            .take(Workspace.MAX_REPORT_SIDEBAR_LOGOS)
        viewModelScope.launch {
            val res = workspaceRepo.updateWorkspaceSettings(
                wsId,
                mapOf("reportSidebarLogos" to clean)
            )
            res.onSuccess {
                _toastMessage.value = if (clean.isEmpty()) {
                    "لوگوهای کادر سمت راست گواهینامه پاک شد."
                } else {
                    "لوگوهای کادر سمت راست گواهینامه ذخیره و همگام‌سازی شد."
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun upgradeInspectionTemplatesOnly(forceOverwrite: Boolean = true) {
        if (!canManageServicesAndSettings) {
            _toastMessage.value = "به‌روزرسانی تست‌ها و چک‌لیست‌های ارزیابی ایمنی نیازمند دسترسی تنظیمات و خدمات است."
            return
        }
        viewModelScope.launch {
            val res = workspaceRepo.upgradeInspectionServicesOnly(
                workspace = workspace,
                currentServices = servicesState.value.items(),
                forceOverwrite = forceOverwrite
            )
            res.onSuccess { count ->
                _toastMessage.value = if (count > 0) {
                    ShamsiCalendar.toPersianDigits("$count قالب ارزیابی ایمنی با تست‌ها و چک‌لیست‌های استاندارد گسترش‌یافته به‌روزرسانی شد (دوره‌های آموزشی بدون تغییر ماندند).")
                } else {
                    "تمام قالب‌های ارزیابی ایمنی هم‌اکنون به‌روز هستند."
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    // ==================== ONLINE COURSE EXAMS ====================

    private suspend fun gradeSubmittedExamsInternal(
        submittedExams: List<PublicExam>,
        coursesList: List<TrainingCourse>,
        showToast: Boolean
    ): Int {
        if (!canManageCourses) return 0
        val toProcess = submittedExams.filter { exam ->
            exam.examToken.isNotBlank() &&
                exam.examToken !in gradingTokensInFlight &&
                coursesList.any { it.id == exam.courseId }
        }
        if (toProcess.isEmpty()) return 0

        val processingTokens = toProcess.map { it.examToken }.toSet()
        gradingTokensInFlight.addAll(processingTokens)
        var totalGraded = 0
        var lastGradedSummary = ""
        try {
            val today = effectiveDateShamsi()
            for ((courseId, examsForCourse) in toProcess.groupBy { it.courseId }) {
                val course = coursesState.value.items().firstOrNull { it.id == courseId }
                    ?: coursesList.firstOrNull { it.id == courseId }
                    ?: continue
                val updatedAttendees = course.attendees.toMutableList()
                val gradedBatch = mutableListOf<Triple<PublicExam, Double, Int>>()

                for (exam in examsForCourse) {
                    val (score, correctCount, totalQ) = course.computeNormalizedScore(exam.answers)
                    val attIdx = updatedAttendees.indexOfFirst { it.attendeeId == exam.attendeeId }
                    if (attIdx >= 0) {
                        val att = updatedAttendees[attIdx]
                        val gradedAttempt = ExamAttempt(
                            token = exam.examToken,
                            attemptNumber = exam.attemptNumber,
                            status = "GRADED",
                            answers = exam.answers,
                            score = score,
                            correctCount = correctCount,
                            totalQuestions = totalQ,
                            createdAtShamsi = exam.createdAtShamsi.ifBlank { today },
                            submittedAtShamsi = today
                        )
                        val mergedAttempts = if (att.examAttempts.any { it.token == exam.examToken }) {
                            att.examAttempts.map { if (it.token == exam.examToken) gradedAttempt else it }
                        } else {
                            att.examAttempts + gradedAttempt
                        }
                        updatedAttendees[attIdx] = att.copy(
                            theoryScore = score,
                            examScoreEditedManually = false,
                            activeExamToken = exam.examToken,
                            examAttempts = mergedAttempts
                        )
                    }
                    gradedBatch += Triple(exam, score, correctCount)
                }

                val updateRes = opsRepo.updateCourseFields(
                    wsId,
                    course.id,
                    mapOf("attendees" to updatedAttendees.map { it.toMap() })
                )
                if (updateRes.isSuccess) {
                    for ((exam, score, correctCount) in gradedBatch) {
                        opsRepo.markPublicExamGraded(
                            examToken = exam.examToken,
                            score = score,
                            correctCount = correctCount,
                            totalQuestions = course.examQuestions.size
                        )
                        totalGraded++
                        lastGradedSummary = ShamsiCalendar.toPersianDigits(
                            "آزمون ${exam.attendeeName} دریافت و نمره نظری (${score.toInt()} از ۱۰۰) ثبت شد."
                        )
                    }
                    val updatedCourse = course.copy(attendees = updatedAttendees)
                    launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, emptyList()) }
                }
            }
            if (showToast && totalGraded > 0) {
                _toastMessage.value = if (totalGraded == 1) {
                    lastGradedSummary
                } else {
                    ShamsiCalendar.toPersianDigits("$totalGraded برگه آزمون آنلاین دریافت و تصحیح شد.")
                }
            }
        } finally {
            gradingTokensInFlight.removeAll(processingTokens)
        }
        return totalGraded
    }

    private suspend fun gradeSubmittedParticipantsInternal(
        submittedParticipants: List<PublicExamParticipant>,
        coursesList: List<TrainingCourse>,
        showToast: Boolean
    ): Int {
        if (!canManageCourses) return 0
        val toProcess = submittedParticipants.filter { p ->
            val lockKey = "${p.examToken}::${p.nationalId}::${p.attemptNumber}"
            p.examToken.isNotBlank() &&
                p.nationalId.isNotBlank() &&
                lockKey !in gradingTokensInFlight &&
                coursesList.any { it.id == p.courseId }
        }
        if (toProcess.isEmpty()) return 0

        val processingKeys = toProcess.map { "${it.examToken}::${it.nationalId}::${it.attemptNumber}" }.toSet()
        gradingTokensInFlight.addAll(processingKeys)
        var totalGraded = 0
        var lastGradedSummary = ""
        try {
            val today = effectiveDateShamsi()
            for ((courseId, partsForCourse) in toProcess.groupBy { it.courseId }) {
                val course = coursesState.value.items().firstOrNull { it.id == courseId }
                    ?: coursesList.firstOrNull { it.id == courseId }
                    ?: continue
                val updatedAttendees = course.attendees.toMutableList()
                val gradedBatch = mutableListOf<Triple<PublicExamParticipant, Double, Int>>()

                for (p in partsForCourse) {
                    val (score, correctCount, totalQ) = course.computeNormalizedScore(p.answers)
                    val attIdx = updatedAttendees.indexOfFirst { att ->
                        att.attendeeId == p.attendeeId ||
                            ExamMessagingHelper.normalizeNationalId(att.nationalId) == p.nationalId
                    }
                    if (attIdx >= 0) {
                        val att = updatedAttendees[attIdx]
                        val attemptTok = "${p.examToken}#${p.attemptNumber}"
                        val gradedAttempt = ExamAttempt(
                            token = attemptTok,
                            attemptNumber = p.attemptNumber,
                            status = "GRADED",
                            answers = p.answers,
                            score = score,
                            correctCount = correctCount,
                            totalQuestions = totalQ,
                            createdAtShamsi = p.createdAtShamsi.ifBlank { today },
                            submittedAtShamsi = today
                        )
                        val mergedAttempts = if (att.examAttempts.any { it.token == attemptTok || it.attemptNumber == p.attemptNumber }) {
                            att.examAttempts.map {
                                if (it.token == attemptTok || it.attemptNumber == p.attemptNumber) gradedAttempt else it
                            }
                        } else {
                            att.examAttempts + gradedAttempt
                        }
                        updatedAttendees[attIdx] = att.copy(
                            theoryScore = score,
                            examScoreEditedManually = false,
                            activeExamToken = p.examToken,
                            examAttempts = mergedAttempts
                        )
                    }
                    gradedBatch += Triple(p, score, correctCount)
                }

                val updateRes = opsRepo.updateCourseFields(
                    wsId,
                    course.id,
                    mapOf("attendees" to updatedAttendees.map { it.toMap() })
                )
                if (updateRes.isSuccess) {
                    for ((p, score, correctCount) in gradedBatch) {
                        opsRepo.markSharedParticipantGraded(
                            examToken = p.examToken,
                            nationalId = p.nationalId,
                            score = score,
                            correctCount = correctCount,
                            totalQuestions = course.examQuestions.size
                        )
                        totalGraded++
                        lastGradedSummary = ShamsiCalendar.toPersianDigits(
                            "آزمون ${p.attendeeName} دریافت و نمره نظری (${score.toInt()} از ۱۰۰) ثبت شد."
                        )
                    }
                    val updatedCourse = course.copy(attendees = updatedAttendees)
                    launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, emptyList()) }
                }
            }
            if (showToast && totalGraded > 0) {
                _toastMessage.value = if (totalGraded == 1) {
                    lastGradedSummary
                } else {
                    ShamsiCalendar.toPersianDigits("$totalGraded برگه آزمون آنلاین دریافت و تصحیح شد.")
                }
            }
        } finally {
            gradingTokensInFlight.removeAll(processingKeys)
        }
        return totalGraded
    }

    fun saveCourseExamConfig(
        course: TrainingCourse,
        durationMinutes: Int,
        questions: List<ExamQuestion>
    ) {
        if (!canManageCourses) {
            _toastMessage.value = "ویرایش سوالات آزمون فقط برای مدیر یا حسابدار مجاز است."
            return
        }
        viewModelScope.launch {
            val cleanDuration = durationMinutes.coerceIn(1, 600)
            val cleanQuestions = questions.mapIndexed { idx, q ->
                val cleanOpts = q.options.map { it.trim() }.take(6)
                q.copy(
                    id = q.id.ifBlank { "q_${idx + 1}" },
                    prompt = q.prompt.trim().take(600),
                    options = cleanOpts,
                    correctIndex = q.correctIndex.coerceIn(0, (cleanOpts.size - 1).coerceAtLeast(0)),
                    points = q.points.coerceIn(1.0, 1000.0)
                )
            }
            val res = opsRepo.updateCourseFields(
                wsId,
                course.id,
                mapOf(
                    "examDurationMinutes" to cleanDuration,
                    "examQuestions" to cleanQuestions.map { it.toMap() }
                )
            )
            res.onSuccess {
                if (course.sharedExamToken.isNotBlank() && cleanQuestions.isNotEmpty()) {
                    opsRepo.updateSharedPublicExamConfig(
                        examToken = course.sharedExamToken,
                        course = course.copy(
                            examDurationMinutes = cleanDuration,
                            examQuestions = cleanQuestions
                        )
                    )
                }
                _toastMessage.value = ShamsiCalendar.toPersianDigits(
                    "آزمون آنلاین دوره با ${cleanQuestions.size} سوال و مدت $cleanDuration دقیقه ذخیره شد."
                )
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun issueSharedCourseExamLink(
        course: TrainingCourse,
        forceRegenerate: Boolean = false,
        onTokenReady: (String) -> Unit = {}
    ) {
        if (!canManageCourses) {
            _toastMessage.value = "ساخت لینک آزمون فقط برای مدیر یا حسابدار مجاز است."
            return
        }
        val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
        if (liveCourse.examQuestions.isEmpty()) {
            _toastMessage.value = "ابتدا در تب «سوالات»، حداقل یک سوال آزمون تعریف و ذخیره کنید."
            return
        }
        viewModelScope.launch {
            val today = effectiveDateShamsi()
            if (forceRegenerate && liveCourse.sharedExamToken.isNotBlank()) {
                opsRepo.revokePublicExam(liveCourse.sharedExamToken)
            }
            val res = opsRepo.createOrSyncSharedPublicExam(
                wsId = wsId,
                workspaceName = workspace.name,
                memberUids = workspace.memberUids,
                course = liveCourse,
                createdAtShamsi = today,
                forceNewToken = forceRegenerate
            )
            res.onSuccess { syncRes ->
                if (syncRes.token != liveCourse.sharedExamToken) {
                    val upd = opsRepo.updateCourseFields(
                        wsId,
                        liveCourse.id,
                        mapOf("sharedExamToken" to syncRes.token)
                    )
                    upd.onFailure {
                        _toastMessage.value = it.toPersianFirestoreMessage()
                        return@onSuccess
                    }
                }
                onTokenReady(syncRes.token)
                _toastMessage.value = when {
                    syncRes.syncedCount == 0 ->
                        "لینک کلی ساخته شد، اما هیچ فراگیری کد ملی معتبر ندارد. برای ورود با کد ملی، کد ملی فراگیران را ثبت و همگام‌سازی کنید."
                    syncRes.skippedNoNidNames.isNotEmpty() -> ShamsiCalendar.toPersianDigits(
                        "لینک کلی دوره برای ${syncRes.syncedCount} فراگیر فعال شد (${syncRes.skippedNoNidNames.size} نفر بدون کد ملی هنوز مجاز به ورود نیستند)."
                    )
                    else -> ShamsiCalendar.toPersianDigits(
                        "لینک کلی آزمون دوره آماده و کد ملی تمام ${syncRes.syncedCount} فراگیر فعال شد."
                    )
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun issueAttendeeExamLink(
        course: TrainingCourse,
        attendee: CourseAttendee,
        onTokenCreated: (String) -> Unit = {}
    ) {
        if (!canManageCourses) {
            _toastMessage.value = "ساخت لینک آزمون فقط برای مدیر یا حسابدار مجاز است."
            return
        }
        val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
        if (liveCourse.examQuestions.isEmpty()) {
            _toastMessage.value = "ابتدا در بخش طراحی سوالات، حداقل یک سوال آزمون تعریف و ذخیره کنید."
            return
        }
        viewModelScope.launch {
            val today = effectiveDateShamsi()
            val liveAttendee = liveCourse.attendees.firstOrNull { it.attendeeId == attendee.attendeeId } ?: attendee

            // Shared course link mode: reset attendee's National ID participant doc for retake on same link
            if (liveCourse.sharedExamToken.isNotBlank()) {
                val normNid = ExamMessagingHelper.normalizeNationalId(liveAttendee.nationalId)
                if (normNid.isBlank()) {
                    _toastMessage.value = "ابتدا کد ملی ${liveAttendee.name} را روی کارت او ثبت کنید تا آزمون مجدد روی لینک کلی برای او باز شود."
                    return@launch
                }
                val currentServerParticipant = sharedExamParticipantsState.value[liveCourse.sharedExamToken]
                    ?.firstOrNull { it.nationalId == normNid || it.attendeeId == liveAttendee.attendeeId }
                val nextAttempt = maxOf(
                    liveAttendee.examAttempts.maxOfOrNull { it.attemptNumber } ?: 0,
                    currentServerParticipant?.attemptNumber ?: 0
                ) + 1

                val resetRes = opsRepo.resetParticipantForRetake(
                    wsId = wsId,
                    memberUids = workspace.memberUids,
                    examToken = liveCourse.sharedExamToken,
                    courseId = liveCourse.id,
                    attendee = liveAttendee,
                    nextAttemptNumber = nextAttempt,
                    totalQuestions = liveCourse.examQuestions.size,
                    createdAtShamsi = today
                )
                resetRes.onSuccess {
                    val attemptTok = "${liveCourse.sharedExamToken}#$nextAttempt"
                    val markedAttempts = liveAttendee.examAttempts.map {
                        if (it.status == "OPEN") it.copy(status = "REVOKED") else it
                    } + ExamAttempt(
                        token = attemptTok,
                        attemptNumber = nextAttempt,
                        status = "OPEN",
                        createdAtShamsi = today
                    )
                    val updatedList = liveCourse.attendees.map {
                        if (it.attendeeId == liveAttendee.attendeeId) {
                            it.copy(
                                activeExamToken = liveCourse.sharedExamToken,
                                examAttempts = markedAttempts
                            )
                        } else it
                    }
                    val updRes = opsRepo.updateCourseFields(
                        wsId,
                        liveCourse.id,
                        mapOf("attendees" to updatedList.map { it.toMap() })
                    )
                    updRes.onSuccess {
                        onTokenCreated(liveCourse.sharedExamToken)
                        _toastMessage.value = ShamsiCalendar.toPersianDigits(
                            "آزمون مجدد نوبت $nextAttempt برای ${liveAttendee.name} روی لینک کلی دوره فعال شد."
                        )
                    }
                    updRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
                }
                resetRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
                return@launch
            }

            // Legacy individual link fallback (when no shared link exists yet)
            val openTokens = (
                liveAttendee.examAttempts.filter { it.status == "OPEN" }.map { it.token } +
                    publicExamsState.value.items()
                        .filter { it.courseId == liveCourse.id && it.attendeeId == liveAttendee.attendeeId && it.status == "OPEN" }
                        .map { it.examToken }
                ).filter { it.isNotBlank() }.distinct()
            openTokens.forEach { opsRepo.revokePublicExam(it) }

            val nextAttempt = (liveAttendee.examAttempts.maxOfOrNull { it.attemptNumber } ?: 0) + 1
            val createRes = opsRepo.createPublicExamLink(
                wsId = wsId,
                workspaceName = workspace.name,
                memberUids = workspace.memberUids,
                course = liveCourse,
                attendee = liveAttendee,
                attemptNumber = nextAttempt,
                createdAtShamsi = today
            )
            createRes.onSuccess { token ->
                val markedAttempts = liveAttendee.examAttempts.map {
                    if (it.status == "OPEN") it.copy(status = "REVOKED") else it
                } + ExamAttempt(
                    token = token,
                    attemptNumber = nextAttempt,
                    status = "OPEN",
                    createdAtShamsi = today
                )
                val updatedList = liveCourse.attendees.map {
                    if (it.attendeeId == liveAttendee.attendeeId) {
                        it.copy(
                            activeExamToken = token,
                            examAttempts = markedAttempts
                        )
                    } else it
                }
                val updRes = opsRepo.updateCourseFields(
                    wsId,
                    liveCourse.id,
                    mapOf("attendees" to updatedList.map { it.toMap() })
                )
                updRes.onSuccess {
                    onTokenCreated(token)
                    _toastMessage.value = ShamsiCalendar.toPersianDigits(
                        "لینک آزمون نوبت $nextAttempt برای ${liveAttendee.name} ساخته شد."
                    )
                }
                updRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
            createRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun issueBulkExamLinks(course: TrainingCourse) {
        issueSharedCourseExamLink(course, forceRegenerate = false)
    }

    fun syncCourseExamSubmissions(course: TrainingCourse) {
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val liveCourses = coursesState.value.items().ifEmpty { listOf(liveCourse) }
            var totalGraded = 0
            var anyError: Throwable? = null

            val fetchInd = opsRepo.fetchPublicExamsForCourseFromServer(wsId, liveCourse.id)
            fetchInd.onSuccess { serverExams ->
                val pending = serverExams.filter { it.submitted && it.status != "GRADED" }
                if (pending.isNotEmpty()) {
                    totalGraded += gradeSubmittedExamsInternal(pending, liveCourses, showToast = false)
                }
            }
            fetchInd.onFailure { anyError = it }

            if (liveCourse.sharedExamToken.isNotBlank()) {
                val fetchShared = opsRepo.fetchSharedExamParticipantsFromServer(liveCourse.sharedExamToken)
                fetchShared.onSuccess { participants ->
                    val pendingShared = participants.filter { it.submitted && it.status != "GRADED" }
                    if (pendingShared.isNotEmpty()) {
                        totalGraded += gradeSubmittedParticipantsInternal(pendingShared, liveCourses, showToast = false)
                    }
                }
                fetchShared.onFailure { anyError = anyError ?: it }
            }

            if (totalGraded > 0) {
                _toastMessage.value = ShamsiCalendar.toPersianDigits("$totalGraded برگه آزمون آنلاین جدید دریافت و نمره ثبت شد.")
            } else if (anyError != null) {
                _toastMessage.value = anyError!!.toPersianFirestoreMessage()
            } else {
                _toastMessage.value = "همه نتایج آزمون آنلاین این دوره با سرور همگام است."
            }
        }
    }

    fun updateAttendeeNationalId(
        course: TrainingCourse,
        attendeeId: String,
        newNationalId: String
    ) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "ویرایش کد ملی فراگیر نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val target = liveCourse.attendees.firstOrNull { it.attendeeId == attendeeId } ?: return@launch
            val cleanNid = ExamMessagingHelper.normalizeNationalId(newNationalId)
            val updatedList = liveCourse.attendees.map { att ->
                if (att.attendeeId == attendeeId) att.copy(nationalId = cleanNid) else att
            }
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                mapOf("attendees" to updatedList.map { it.toMap() })
            )
            res.onSuccess {
                val updatedCourse = liveCourse.copy(attendees = updatedList)
                if (liveCourse.sharedExamToken.isNotBlank() && liveCourse.examQuestions.isNotEmpty() && cleanNid.isNotBlank()) {
                    opsRepo.createOrSyncSharedPublicExam(
                        wsId = wsId,
                        workspaceName = workspace.name,
                        memberUids = workspace.memberUids,
                        course = updatedCourse,
                        createdAtShamsi = effectiveDateShamsi(),
                        forceNewToken = false
                    )
                }
                val certAtts = updatedList.filter { it.attendeeId == attendeeId && it.certNo.isNotBlank() }
                launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, certAtts) }
                _toastMessage.value = "کد ملی ${target.name} ذخیره شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateAttendeePhone(
        course: TrainingCourse,
        attendeeId: String,
        newPhone: String
    ) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "ویرایش شماره تماس فراگیر نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val target = liveCourse.attendees.firstOrNull { it.attendeeId == attendeeId } ?: return@launch
            val cleanPhone = ExamMessagingHelper.normalizePhone(newPhone)
            val updatedList = liveCourse.attendees.map { att ->
                if (att.attendeeId == attendeeId) att.copy(phone = cleanPhone) else att
            }
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                mapOf("attendees" to updatedList.map { it.toMap() })
            )
            res.onSuccess {
                val updatedCourse = liveCourse.copy(attendees = updatedList)
                launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, emptyList()) }
                _toastMessage.value = "شماره موبایل ${target.name} ذخیره شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateAttendeeManualScores(
        course: TrainingCourse,
        attendeeId: String,
        theoryScore: Double,
        practicalScore: Double,
        feePaid: Boolean,
        phone: String? = null
    ) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "ویرایش کامل مشخصات مالی و تماس فراگیر نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val target = liveCourse.attendees.firstOrNull { it.attendeeId == attendeeId } ?: return@launch
            val cleanTheory = theoryScore.coerceIn(0.0, 100.0)
            val cleanPractical = practicalScore.coerceIn(0.0, 100.0)
            val theoryChanged = kotlin.math.abs(cleanTheory - target.theoryScore) > 0.001
            val cleanPhone = phone?.let { com.example.util.ExamMessagingHelper.normalizePhone(it) } ?: target.phone
            val updatedList = liveCourse.attendees.map { att ->
                if (att.attendeeId == attendeeId) {
                    att.copy(
                        phone = cleanPhone,
                        theoryScore = cleanTheory,
                        practicalScore = cleanPractical,
                        feePaid = feePaid,
                        examScoreEditedManually = att.examScoreEditedManually || theoryChanged
                    )
                } else att
            }
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                mapOf("attendees" to updatedList.map { it.toMap() })
            )
            res.onSuccess {
                val updatedCourse = liveCourse.copy(attendees = updatedList)
                val certAtts = updatedList.filter { it.attendeeId == attendeeId && it.certNo.isNotBlank() }
                launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, certAtts) }
                _toastMessage.value = "اطلاعات و نمرات ${target.name} ذخیره شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateAttendeeFullDetails(
        course: TrainingCourse,
        attendeeId: String,
        name: String,
        nationalId: String,
        client: Client?,
        customClientName: String,
        phone: String,
        tuitionFee: Double,
        theoryScore: Double,
        practicalScore: Double,
        feePaid: Boolean
    ) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "ویرایش مشخصات هویتی و مالی فراگیر نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        viewModelScope.launch {
            val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
            val target = liveCourse.attendees.firstOrNull { it.attendeeId == attendeeId } ?: return@launch
            val cleanName = name.trim().ifBlank { target.name }
            val cleanNid = ExamMessagingHelper.normalizeNationalId(nationalId)
            val cleanPhone = ExamMessagingHelper.normalizePhone(phone)
            val resolvedClientId = client?.id.orEmpty()
            val resolvedClientName = client?.name?.ifBlank { customClientName.trim() } ?: customClientName.trim()
            val cleanTheory = theoryScore.coerceIn(0.0, 100.0)
            val cleanPractical = practicalScore.coerceIn(0.0, 100.0)
            val theoryChanged = kotlin.math.abs(cleanTheory - target.theoryScore) > 0.001
            val isCompanySponsored = resolvedClientId.isNotBlank() || resolvedClientName.isNotBlank()
            val cleanTuition = if (isCompanySponsored) 0.0 else tuitionFee.coerceAtLeast(0.0)
            val updatedRaw = liveCourse.attendees.map { att ->
                if (att.attendeeId == attendeeId) {
                    att.copy(
                        name = cleanName,
                        nationalId = cleanNid,
                        clientId = resolvedClientId,
                        clientName = resolvedClientName,
                        phone = cleanPhone,
                        tuitionFee = cleanTuition,
                        theoryScore = cleanTheory,
                        practicalScore = cleanPractical,
                        feePaid = feePaid,
                        examScoreEditedManually = att.examScoreEditedManually || theoryChanged
                    )
                } else att
            }
            val updatedList = liveCourse.syncAttendeesWithInvoices(sourceAttendees = updatedRaw)
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                mapOf("attendees" to updatedList.map { it.toMap() })
            )
            res.onSuccess {
                val updatedCourse = liveCourse.copy(attendees = updatedList)
                if (liveCourse.sharedExamToken.isNotBlank() && liveCourse.examQuestions.isNotEmpty() && cleanNid.isNotBlank()) {
                    opsRepo.createOrSyncSharedPublicExam(
                        wsId = wsId,
                        workspaceName = workspace.name,
                        memberUids = workspace.memberUids,
                        course = updatedCourse,
                        createdAtShamsi = effectiveDateShamsi(),
                        forceNewToken = false
                    )
                }
                val certAtts = updatedList.filter { it.attendeeId == attendeeId && it.certNo.isNotBlank() }
                launchLiveArchive { ctx -> archiveCourseCertsAndRoster(ctx, updatedCourse, certAtts) }
                _toastMessage.value = "مشخصات و نمرات $cleanName ذخیره شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateExamPortalBaseUrl(newUrl: String) {
        if (!canManageServicesAndSettings) {
            _toastMessage.value = "تغییر نشانی پورتال آزمون فقط توسط مدیر مجاز است."
            return
        }
        viewModelScope.launch {
            val normalized = newUrl.trim().ifBlank { Workspace.DEFAULT_EXAM_PORTAL_URL }
            val res = workspaceRepo.updateWorkspaceSettings(
                wsId,
                mapOf("examPortalBaseUrl" to normalized)
            )
            res.onSuccess { _toastMessage.value = "نشانی صفحه وب آزمون آنلاین ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun addCourseExpense(course: TrainingCourse, title: String, amount: Double) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "ثبت هزینه دوره نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        if (title.isBlank() || amount <= 0.0) {
            _toastMessage.value = "شرح و مبلغ معتبر برای هزینه دوره وارد کنید."
            return
        }
        val today = effectiveDateShamsi()
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است و ثبت هزینه مجاز نیست."
            return
        }
        val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
        viewModelScope.launch {
            val newExpenses = liveCourse.courseExpenses + CourseExpense(title.trim(), amount, today)
            val resolvedCostCenter = if (liveCourse.contractId.isNotBlank()) {
                contractsState.value.items().firstOrNull { it.id == liveCourse.contractId }?.costCenterEnum()
                    ?: CostCenter.TRAINING
            } else CostCenter.TRAINING
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = today,
                memo = "هزینه دوره ${liveCourse.title}: ${title.trim()}",
                costCenter = resolvedCostCenter,
                lines = listOf(
                    JournalLine("5300", amount, 0.0, title.trim()),
                    JournalLine("1100", 0.0, amount, "پرداخت از بانک/صندوق")
                ),
                refNo = liveCourse.courseCode,
                contractId = liveCourse.contractId,
                contractCode = liveCourse.contractCode
            )
            if (jRes.isFailure) {
                jRes.onFailure { _toastMessage.value = "ثبت سند هزینه دوره انجام نشد: ${it.toPersianFirestoreMessage()}" }
                return@launch
            }
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                mapOf("courseExpenses" to newExpenses.map { it.toMap() })
            )
            if (res.isSuccess) {
                _toastMessage.value = "هزینه دوره در سود و زیان دوره و دفتر کل ثبت شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    // ==================== TRAINING COURSE INVOICING (MULTI-CLIENT & ATTENDEE) ====================

    private fun buildCourseInvoicesSummaryUpdate(
        updatedInvoices: List<CoursePartyInvoice>,
        course: TrainingCourse
    ): Map<String, Any?> {
        val primary = updatedInvoices.firstOrNull()
        val anyFinalized = updatedInvoices.any { it.invoiceStage >= 1 }
        val combinedClientName = when {
            updatedInvoices.isEmpty() -> ""
            updatedInvoices.size == 1 -> primary?.partyName.orEmpty()
            else -> ShamsiCalendar.toPersianDigits("${updatedInvoices.size} طرف‌حساب (${updatedInvoices.take(2).joinToString("، ") { it.partyName }})")
        }
        return mapOf(
            "courseInvoices" to updatedInvoices.map { it.toMap() },
            "clientId" to (if (updatedInvoices.size == 1) primary?.clientId.orEmpty() else ""),
            "clientName" to combinedClientName,
            "invoiceNo" to (primary?.invoiceNo.orEmpty().take(80)),
            "invoiceStage" to if (anyFinalized) 1 else 0,
            "pfUntilShamsi" to primary?.pfUntilShamsi.orEmpty(),
            "invoiceDateShamsi" to (updatedInvoices.lastOrNull { it.invoiceStage >= 1 }?.invoiceDateShamsi.orEmpty()),
            "invoiceDueShamsi" to primary?.invoiceDueShamsi.orEmpty(),
            "poNumber" to primary?.poNumber.orEmpty().take(120),
            "paymentTerms" to primary?.paymentTerms.orEmpty().take(300),
            "financialNote" to primary?.financialNote.orEmpty().take(1000),
            "lineItems" to (primary?.lineItems?.map { it.toMap() } ?: emptyList()),
            "discount" to updatedInvoices.sumOf { it.discount },
            "subTotal" to updatedInvoices.sumOf { it.subTotal },
            "netAmount" to updatedInvoices.sumOf { it.netAmount },
            "vatAmount" to updatedInvoices.sumOf { it.vatAmount },
            "paidAmount" to updatedInvoices.sumOf { it.paidAmount },
            "payments" to updatedInvoices.flatMap { it.payments }.map { it.toMap() }
        )
    }

    fun saveCoursePartyInvoice(
        course: TrainingCourse,
        existingInvoiceId: String?,
        partyType: String,
        client: Client?,
        attendeeId: String,
        partyName: String,
        nationalId: String,
        phone: String,
        lineItems: List<LineItem>,
        discount: Double,
        poNumber: String,
        paymentTerms: String,
        pfUntilShamsi: String,
        invoiceDueShamsi: String,
        financialNote: String
    ) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "تنظیم پیش‌فاکتور دوره نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
        val currentList = liveCourse.allInvoices().toMutableList()
        val existingIdx = if (!existingInvoiceId.isNullOrBlank()) {
            currentList.indexOfFirst { it.id == existingInvoiceId }
        } else -1
        if (existingIdx >= 0 && currentList[existingIdx].invoiceStage >= 1) {
            _toastMessage.value = "برای ویرایش اقلام فاکتور رسمی، ابتدا آن را به پیش‌فاکتور برگردانید."
            return
        }

        viewModelScope.launch {
            val today = effectiveDateShamsi()
            val cleanItems = lineItems.map {
                it.copy(
                    description = it.description.ifBlank { "برگزاری دوره آموزشی ${liveCourse.title}" },
                    qty = it.qty.coerceAtLeast(0.0),
                    unit = it.unit.ifBlank { "نفر" },
                    unitPrice = it.unitPrice.coerceAtLeast(0.0)
                )
            }
            val totals = computeInvoiceTotals(cleanItems, discount, workspace.vatPercent)
            val resolvedName = when (partyType) {
                "CLIENT" -> client?.name?.ifBlank { partyName.trim() } ?: partyName.trim()
                else -> partyName.trim()
            }.ifBlank { "متقاضی دوره ${liveCourse.title}" }
            val resolvedNid = when (partyType) {
                "CLIENT" -> client?.nid?.ifBlank { nationalId.trim() } ?: nationalId.trim()
                else -> ExamMessagingHelper.normalizeNationalId(nationalId).ifBlank { nationalId.trim() }
            }
            val resolvedPhone = when (partyType) {
                "CLIENT" -> client?.phone?.ifBlank { phone.trim() } ?: phone.trim()
                else -> ExamMessagingHelper.normalizePhone(phone).ifBlank { phone.trim() }
            }

            val targetInvNo = if (existingIdx >= 0 && currentList[existingIdx].invoiceNo.isNotBlank()) {
                currentList[existingIdx].invoiceNo
            } else {
                liveCourse.nextPartyInvoiceNo()
            }
            val targetId = if (existingIdx >= 0) currentList[existingIdx].id else "cinv_${UUID.randomUUID().toString().take(8)}"

            val newInv = CoursePartyInvoice(
                id = targetId,
                partyType = partyType,
                clientId = if (partyType == "CLIENT") client?.id.orEmpty() else "",
                attendeeId = if (partyType == "ATTENDEE") attendeeId else "",
                partyName = resolvedName,
                nationalId = resolvedNid,
                phone = resolvedPhone,
                invoiceNo = targetInvNo,
                invoiceStage = 0,
                pfUntilShamsi = pfUntilShamsi.ifBlank { ShamsiCalendar.addDaysShamsi(today, 15) },
                invoiceDueShamsi = invoiceDueShamsi,
                poNumber = poNumber.trim().take(120),
                paymentTerms = paymentTerms.trim().take(300),
                financialNote = financialNote.trim().take(1000),
                lineItems = cleanItems,
                discount = totals.discount,
                subTotal = totals.subTotal,
                netAmount = totals.netAmount,
                vatAmount = totals.vatAmount,
                paidAmount = if (existingIdx >= 0) currentList[existingIdx].paidAmount else 0.0,
                payments = if (existingIdx >= 0) currentList[existingIdx].payments else emptyList()
            )
            if (existingIdx >= 0) {
                currentList[existingIdx] = newInv
            } else {
                currentList += newInv
            }

            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                buildCourseInvoicesSummaryUpdate(currentList, liveCourse)
            )
            res.onSuccess {
                val updatedCourse = liveCourse.copy(courseInvoices = currentList)
                launchLiveArchive { ctx -> archiveCourseInvoices(ctx, updatedCourse, listOf(newInv)) }
                _toastMessage.value = "پیش‌فاکتور $targetInvNo برای «$resolvedName» ذخیره شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun applyCourseFeeSplitInvoices(
        course: TrainingCourse,
        allocations: List<CourseFeeSplitAllocation>,
        lineDescriptionPrefix: String,
        pfUntilShamsi: String,
        invoiceDueShamsi: String,
        paymentTerms: String,
        financialNote: String
    ) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "تقسیم مبلغ و صدور پیش‌فاکتور نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        val validAllocs = allocations.filter { it.partyName.isNotBlank() && it.amount > 0.0 }
        if (validAllocs.isEmpty()) {
            _toastMessage.value = "حداقل یک کارفرما یا فراگیر با مبلغ بیشتر از صفر انتخاب کنید."
            return
        }
        val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
        viewModelScope.launch {
            val today = effectiveDateShamsi()
            val list = liveCourse.allInvoices().toMutableList()
            var createdCount = 0
            var updatedCount = 0
            var skippedFinalized = 0

            val prefix = lineDescriptionPrefix.trim().ifBlank { "سهم برگزاری دوره آموزشی ${liveCourse.title}" }
            val resolvedPfUntil = pfUntilShamsi.ifBlank { ShamsiCalendar.addDaysShamsi(today, 15) }

            for (alloc in validAllocs) {
                val key = alloc.partyKey()
                val existingIdx = list.indexOfFirst { it.partyKey() == key || (alloc.partyType == "CLIENT" && alloc.clientId.isNotBlank() && it.clientId == alloc.clientId && it.attendeeId.isBlank()) }
                if (existingIdx >= 0 && list[existingIdx].invoiceStage >= 1) {
                    skippedFinalized++
                    continue
                }
                val unitLabel = if (alloc.partyType == "CLIENT" && alloc.attendeeCount > 1) "نفر/سهم" else "سهم"
                val desc = if (alloc.partyType == "CLIENT" && alloc.attendeeCount > 0) {
                    ShamsiCalendar.toPersianDigits("$prefix — ${alloc.partyName} (${alloc.attendeeCount} نفر)")
                } else {
                    "$prefix — ${alloc.partyName}"
                }
                val item = LineItem(
                    description = desc,
                    qty = 1.0,
                    unit = unitLabel,
                    unitPrice = alloc.amount,
                    vatApplicable = alloc.vatApplicable
                )
                val totals = computeInvoiceTotals(listOf(item), 0.0, workspace.vatPercent)

                if (existingIdx >= 0) {
                    val prev = list[existingIdx]
                    list[existingIdx] = prev.copy(
                        partyType = alloc.partyType,
                        clientId = if (alloc.partyType == "CLIENT") alloc.clientId else "",
                        attendeeId = if (alloc.partyType == "ATTENDEE") alloc.attendeeId else "",
                        partyName = alloc.partyName,
                        nationalId = alloc.nationalId.ifBlank { prev.nationalId },
                        phone = alloc.phone.ifBlank { prev.phone },
                        pfUntilShamsi = resolvedPfUntil,
                        invoiceDueShamsi = invoiceDueShamsi,
                        paymentTerms = paymentTerms.trim().take(300),
                        financialNote = financialNote.trim().take(1000),
                        lineItems = listOf(item),
                        discount = 0.0,
                        subTotal = totals.subTotal,
                        netAmount = totals.netAmount,
                        vatAmount = totals.vatAmount
                    )
                    updatedCount++
                } else {
                    val tempCourse = liveCourse.copy(courseInvoices = list)
                    val nextNo = tempCourse.nextPartyInvoiceNo()
                    list += CoursePartyInvoice(
                        id = "cinv_${UUID.randomUUID().toString().take(8)}",
                        partyType = alloc.partyType,
                        clientId = if (alloc.partyType == "CLIENT") alloc.clientId else "",
                        attendeeId = if (alloc.partyType == "ATTENDEE") alloc.attendeeId else "",
                        partyName = alloc.partyName,
                        nationalId = alloc.nationalId,
                        phone = alloc.phone,
                        invoiceNo = nextNo,
                        invoiceStage = 0,
                        pfUntilShamsi = resolvedPfUntil,
                        invoiceDueShamsi = invoiceDueShamsi,
                        paymentTerms = paymentTerms.trim().take(300),
                        financialNote = financialNote.trim().take(1000),
                        lineItems = listOf(item),
                        discount = 0.0,
                        subTotal = totals.subTotal,
                        netAmount = totals.netAmount,
                        vatAmount = totals.vatAmount
                    )
                    createdCount++
                }
            }

            if (createdCount == 0 && updatedCount == 0) {
                _toastMessage.value = "فاکتورهای انتخاب‌شده قبلاً قطعی شده‌اند و تغییر نیافتند."
                return@launch
            }
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                buildCourseInvoicesSummaryUpdate(list, liveCourse)
            )
            res.onSuccess {
                val updatedCourse = liveCourse.copy(courseInvoices = list)
                launchLiveArchive { ctx -> archiveCourseInvoices(ctx, updatedCourse, list.filter { it.invoiceStage == 0 }) }
                val msg = buildString {
                    append("تقسیم هزینه ثبت شد: ")
                    if (createdCount > 0) append("$createdCount پیش‌فاکتور جدید ")
                    if (updatedCount > 0) append("$updatedCount پیش‌فاکتور ویرایش شد ")
                    if (skippedFinalized > 0) append("($skippedFinalized فاکتور قطعی بدون تغییر ماند)")
                }.trim()
                _toastMessage.value = ShamsiCalendar.toPersianDigits(msg)
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteCoursePartyInvoice(course: TrainingCourse, invoiceId: String) {
        if (!canCreateOrManageCourses) return
        val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
        val list = liveCourse.allInvoices().toMutableList()
        val target = list.firstOrNull { it.id == invoiceId } ?: return
        if (target.invoiceStage >= 1 || target.paidAmount > 0.0) {
            _toastMessage.value = "فاکتور رسمی یا دارای دریافتی قابل حذف مستقیم نیست؛ ابتدا ابطال و به پیش‌فاکتور برگردانید."
            return
        }
        viewModelScope.launch {
            val remaining = list.filterNot { it.id == invoiceId }
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                buildCourseInvoicesSummaryUpdate(remaining, liveCourse)
            )
            res.onSuccess { _toastMessage.value = "پیش‌فاکتور «${target.partyName}» حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun confirmAndInvoiceCourseParty(course: TrainingCourse, invoiceId: String) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "صدور فاکتور قطعی دوره نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        val today = effectiveDateShamsi()
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است و صدور فاکتور مجاز نیست."
            return
        }
        val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
        val list = liveCourse.allInvoices().toMutableList()
        val idx = list.indexOfFirst { it.id == invoiceId }
        if (idx < 0) return
        val inv = list[idx]
        if (inv.invoiceStage >= 1) return
        if (inv.lineItems.isEmpty() || inv.totalAmount() <= 0.0) {
            _toastMessage.value = "ابتدا اقلام و مبلغ معتبر برای این پیش‌فاکتور ثبت کنید."
            return
        }
        viewModelScope.launch {
            val invNo = inv.invoiceNo.ifBlank { liveCourse.nextPartyInvoiceNo() }
            val due = inv.invoiceDueShamsi.ifBlank { ShamsiCalendar.addDaysShamsi(today, 30) }
            val party = inv.partyName.ifBlank { "فراگیران دوره ${liveCourse.title}" }
            val tId = inv.clientId.ifBlank { inv.attendeeId }
            val tType = if (tId.isNotBlank()) TafziliPartyType.CLIENT.name else ""
            val lines = mutableListOf(
                JournalLine("1200", inv.totalAmount(), 0.0, "بدهکار: $party", tafziliId = tId, tafziliType = tType, tafziliName = party)
            )
            if (inv.netAmount > 0.0) {
                lines += JournalLine("4200", 0.0, inv.netAmount, "درآمد آموزش ${liveCourse.title} ($party)")
            }
            if (inv.vatAmount > 0.0) {
                lines += JournalLine("2300", 0.0, inv.vatAmount, "مالیات ارزش افزوده آموزش")
            }
            if (lines.size >= 2) {
                val jRes = acctRepo.postJournalEntry(
                    wsId = wsId,
                    financeUids = workspace.financeUids(),
                    lockDateShamsi = workspace.lockDateShamsi,
                    entryNo = nextJournalNo(),
                    dateShamsi = today,
                    memo = "صدور فاکتور دوره $invNo ($party)",
                    costCenter = CostCenter.TRAINING,
                    lines = lines,
                    refNo = invNo
                )
                if (jRes.isFailure) {
                    _toastMessage.value = "ثبت سند فاکتور دوره ناموفق بود: ${jRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                    return@launch
                }
            }
            list[idx] = inv.copy(
                invoiceNo = invNo,
                invoiceStage = 1,
                invoiceDateShamsi = today,
                invoiceDueShamsi = due
            )
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                buildCourseInvoicesSummaryUpdate(list, liveCourse)
            )
            if (res.isSuccess) {
                val updatedCourse = liveCourse.copy(courseInvoices = list)
                val updatedInv = list[idx]
                launchLiveArchive { ctx -> archiveCourseInvoices(ctx, updatedCourse, listOf(updatedInv)) }
                _toastMessage.value = "فاکتور رسمی $invNo برای «$party» تأیید، در بایگانی ذخیره و سند فروش ثبت شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun confirmAllDraftCourseInvoices(course: TrainingCourse) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "صدور فاکتور قطعی دوره نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        val today = effectiveDateShamsi()
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
        val list = liveCourse.allInvoices().toMutableList()
        val drafts = list.withIndex().filter { it.value.invoiceStage == 0 && it.value.totalAmount() > 0.0 }
        if (drafts.isEmpty()) {
            _toastMessage.value = "پیش‌فاکتور آماده تأیید وجود ندارد."
            return
        }
        viewModelScope.launch {
            val confirmedOnes = mutableListOf<CoursePartyInvoice>()
            var entrySeq = nextJournalNo()
            var failedCount = 0
            for ((idx, inv) in drafts) {
                val invNo = inv.invoiceNo.ifBlank { liveCourse.copy(courseInvoices = list).nextPartyInvoiceNo() }
                val due = inv.invoiceDueShamsi.ifBlank { ShamsiCalendar.addDaysShamsi(today, 30) }
                val updated = inv.copy(
                    invoiceNo = invNo,
                    invoiceStage = 1,
                    invoiceDateShamsi = today,
                    invoiceDueShamsi = due
                )
                val party = updated.partyName.ifBlank { liveCourse.title }
                val tId = updated.clientId.ifBlank { updated.attendeeId }
                val tType = if (tId.isNotBlank()) TafziliPartyType.CLIENT.name else ""
                val lines = mutableListOf(
                    JournalLine("1200", updated.totalAmount(), 0.0, "بدهکار: $party", tafziliId = tId, tafziliType = tType, tafziliName = party)
                )
                if (updated.netAmount > 0.0) {
                    lines += JournalLine("4200", 0.0, updated.netAmount, "درآمد آموزش ${liveCourse.title} ($party)")
                }
                if (updated.vatAmount > 0.0) {
                    lines += JournalLine("2300", 0.0, updated.vatAmount, "مالیات ارزش افزوده آموزش")
                }
                if (lines.size >= 2) {
                    val jRes = acctRepo.postJournalEntry(
                        wsId = wsId,
                        financeUids = workspace.financeUids(),
                        lockDateShamsi = workspace.lockDateShamsi,
                        entryNo = entrySeq++,
                        dateShamsi = today,
                        memo = "صدور فاکتور دوره ${updated.invoiceNo} ($party)",
                        costCenter = CostCenter.TRAINING,
                        lines = lines,
                        refNo = updated.invoiceNo
                    )
                    if (jRes.isFailure) {
                        failedCount += 1
                        continue
                    }
                }
                list[idx] = updated
                confirmedOnes += updated
            }
            if (confirmedOnes.isEmpty()) {
                _toastMessage.value = "ثبت سند فاکتورهای دوره انجام نشد. لطفاً دسترسی یا وضعیت دوره مالی را بررسی کنید."
                return@launch
            }
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                buildCourseInvoicesSummaryUpdate(list, liveCourse)
            )
            if (res.isSuccess) {
                val updatedCourse = liveCourse.copy(courseInvoices = list)
                launchLiveArchive { ctx -> archiveCourseInvoices(ctx, updatedCourse, confirmedOnes) }
                val failNote = if (failedCount > 0) " ($failedCount مورد ناموفق)" else ""
                _toastMessage.value = ShamsiCalendar.toPersianDigits("${confirmedOnes.size} فاکتور رسمی دوره صادر، در بایگانی ذخیره و در دفتر روزنامه ثبت شد.$failNote")
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun recordCoursePartyPayment(
        course: TrainingCourse,
        invoiceId: String,
        amount: Double,
        method: String,
        refNo: String,
        autoMarkLinkedAttendeesPaid: Boolean = true
    ) {
        if (!canCreateOrManageCourses) {
            _toastMessage.value = "ثبت دریافت مالی دوره نیازمند دسترسی مدیریت دوره‌ها است."
            return
        }
        if (amount <= 0.0) {
            _toastMessage.value = "مبلغ دریافتی باید بیشتر از صفر باشد."
            return
        }
        val today = effectiveDateShamsi()
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
        val list = liveCourse.allInvoices().toMutableList()
        val idx = list.indexOfFirst { it.id == invoiceId }
        if (idx < 0) return
        val inv = list[idx]
        if (inv.invoiceStage == 0) {
            _toastMessage.value = "ابتدا این پیش‌فاکتور را به فاکتور رسمی تبدیل کنید."
            return
        }
        viewModelScope.launch {
            val newPayments = inv.payments + PaymentRecord(today, amount, method, refNo)
            val newPaid = inv.paidAmount + amount
            val invNo = inv.invoiceNo.ifBlank { liveCourse.courseCode }
            val party = inv.partyName.ifBlank { liveCourse.title }
            val tId = inv.clientId.ifBlank { inv.attendeeId }
            val tType = if (tId.isNotBlank()) TafziliPartyType.CLIENT.name else ""
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = today,
                memo = "دریافت وجه فاکتور دوره $invNo — $party ($method)",
                costCenter = CostCenter.TRAINING,
                lines = listOf(
                    JournalLine("1100", amount, 0.0, method),
                    JournalLine("1200", 0.0, amount, party, tafziliId = tId, tafziliType = tType, tafziliName = party)
                ),
                refNo = refNo.ifBlank { invNo }
            )
            if (jRes.isFailure) {
                _toastMessage.value = "ثبت سند دریافت دوره ناموفق بود: ${jRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                return@launch
            }
            val updatedInv = inv.copy(paidAmount = newPaid, payments = newPayments)
            list[idx] = updatedInv

            val updatePayload = buildCourseInvoicesSummaryUpdate(list, liveCourse).toMutableMap()
            val isFullySettled = newPaid >= inv.totalAmount() - 0.5 && inv.totalAmount() > 0.0
            if (autoMarkLinkedAttendeesPaid && isFullySettled) {
                val updatedAttendees = liveCourse.syncAttendeesWithInvoices(
                    sourceAttendees = liveCourse.attendees,
                    invoices = list,
                    touchedInvoice = updatedInv,
                    allowMarkPaid = true
                )
                if (updatedAttendees != liveCourse.attendees) {
                    updatePayload["attendees"] = updatedAttendees.map { it.toMap() }
                }
            }

            val res = opsRepo.updateCourseFields(wsId, liveCourse.id, updatePayload)
            if (res.isSuccess) {
                val updatedCourse = liveCourse.copy(courseInvoices = list)
                launchLiveArchive { ctx -> archiveCourseInvoices(ctx, updatedCourse, listOf(updatedInv)) }
                _toastMessage.value = "دریافت ${ShamsiCalendar.formatRial(amount)} برای «$party» ثبت شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun voidCoursePartyPayment(course: TrainingCourse, invoiceId: String, paymentIndex: Int) {
        if (!canCreateOrManageCourses) return
        val today = effectiveDateShamsi()
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
        val list = liveCourse.allInvoices().toMutableList()
        val idx = list.indexOfFirst { it.id == invoiceId }
        if (idx < 0) return
        val inv = list[idx]
        val target = inv.payments.getOrNull(paymentIndex) ?: return
        viewModelScope.launch {
            val updatedPayments = inv.payments.toMutableList().apply { removeAt(paymentIndex) }
            val updatedPaid = (inv.paidAmount - target.amount).coerceAtLeast(0.0)
            val invNo = inv.invoiceNo.ifBlank { liveCourse.courseCode }
            val party = inv.partyName.ifBlank { liveCourse.title }
            val updatedInv = inv.copy(paidAmount = updatedPaid, payments = updatedPayments)
            list[idx] = updatedInv

            val updatePayload = buildCourseInvoicesSummaryUpdate(list, liveCourse).toMutableMap()
            val updatedAttendees = liveCourse.syncAttendeesWithInvoices(
                sourceAttendees = liveCourse.attendees,
                invoices = list,
                touchedInvoice = updatedInv,
                allowMarkPaid = false
            )
            if (updatedAttendees != liveCourse.attendees) {
                updatePayload["attendees"] = updatedAttendees.map { it.toMap() }
            }

            val tId = inv.clientId.ifBlank { inv.attendeeId }
            val tType = if (tId.isNotBlank()) TafziliPartyType.CLIENT.name else ""
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = today,
                memo = "ابطال دریافت وجه فاکتور $invNo — $party (${target.method})",
                costCenter = CostCenter.TRAINING,
                lines = listOf(
                    JournalLine("1200", target.amount, 0.0, "برگشت بدهی $party", tafziliId = tId, tafziliType = tType, tafziliName = party),
                    JournalLine("1100", 0.0, target.amount, "برگشت از بانک/صندوق")
                ),
                refNo = target.refNo.ifBlank { invNo }
            )
            if (jRes.isFailure) {
                jRes.onFailure { _toastMessage.value = "ثبت سند برگشتی ابطال دریافت انجام نشد: ${it.toPersianFirestoreMessage()}" }
                return@launch
            }
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                updatePayload
            )
            if (res.isSuccess) {
                val updatedCourse = liveCourse.copy(courseInvoices = list)
                launchLiveArchive { ctx -> archiveCourseInvoices(ctx, updatedCourse, listOf(updatedInv)) }
                _toastMessage.value = "دریافت مبلغ ${ShamsiCalendar.formatRial(target.amount)} ابطال و سند برگشتی ثبت شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun revertCoursePartyInvoiceToProforma(course: TrainingCourse, invoiceId: String) {
        if (!canCreateOrManageCourses) return
        val liveCourse = coursesState.value.items().firstOrNull { it.id == course.id } ?: course
        val list = liveCourse.allInvoices().toMutableList()
        val idx = list.indexOfFirst { it.id == invoiceId }
        if (idx < 0) return
        val inv = list[idx]
        if (inv.invoiceStage == 0) return
        if (inv.paidAmount > 0.0) {
            _toastMessage.value = "ابتدا دریافت‌های ثبت‌شده این فاکتور را ابطال کنید."
            return
        }
        val today = effectiveDateShamsi()
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        viewModelScope.launch {
            val revertedInv = inv.copy(
                invoiceStage = 0,
                invoiceDateShamsi = "",
                invoiceDueShamsi = ""
            )
            list[idx] = revertedInv
            if (inv.totalAmount() > 0.0) {
                val invNo = inv.invoiceNo.ifBlank { liveCourse.courseCode }
                val party = inv.partyName.ifBlank { liveCourse.title }
                val lines = mutableListOf<JournalLine>()
                if (inv.netAmount > 0.0) {
                    lines += JournalLine("4200", inv.netAmount, 0.0, "برگشت درآمد فاکتور دوره $invNo")
                }
                if (inv.vatAmount > 0.0) {
                    lines += JournalLine("2300", inv.vatAmount, 0.0, "برگشت مالیات ارزش افزوده آموزش")
                }
                val tId = inv.clientId.ifBlank { inv.attendeeId }
                val tType = if (tId.isNotBlank()) TafziliPartyType.CLIENT.name else ""
                lines += JournalLine("1200", 0.0, inv.totalAmount(), "برگشت بدهی $party", tafziliId = tId, tafziliType = tType, tafziliName = party)
                if (lines.size >= 2) {
                    val jRes = acctRepo.postJournalEntry(
                        wsId = wsId,
                        financeUids = workspace.financeUids(),
                        lockDateShamsi = workspace.lockDateShamsi,
                        entryNo = nextJournalNo(),
                        dateShamsi = today,
                        memo = "ابطال و برگشت فاکتور $invNo ($party) به پیش‌فاکتور",
                        costCenter = CostCenter.TRAINING,
                        lines = lines,
                        refNo = invNo
                    )
                    if (jRes.isFailure) {
                        jRes.onFailure { _toastMessage.value = "ثبت سند برگشت فاکتور دوره انجام نشد: ${it.toPersianFirestoreMessage()}" }
                        return@launch
                    }
                }
            }
            val res = opsRepo.updateCourseFields(
                wsId,
                liveCourse.id,
                buildCourseInvoicesSummaryUpdate(list, liveCourse)
            )
            if (res.isSuccess) {
                val updatedCourse = liveCourse.copy(courseInvoices = list)
                launchLiveArchive { ctx -> archiveCourseInvoices(ctx, updatedCourse, listOf(revertedInv)) }
                _toastMessage.value = "فاکتور «${inv.partyName}» با سند برگشتی به پیش‌فاکتور بازگشت."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun saveCourseInvoice(
        course: TrainingCourse,
        client: Client?,
        customClientName: String,
        lineItems: List<LineItem>,
        discount: Double,
        poNumber: String,
        paymentTerms: String,
        pfUntilShamsi: String,
        invoiceDueShamsi: String,
        financialNote: String
    ) {
        val targetId = course.allInvoices().firstOrNull()?.id
        saveCoursePartyInvoice(
            course = course,
            existingInvoiceId = targetId,
            partyType = if (client != null) "CLIENT" else "CUSTOM",
            client = client,
            attendeeId = "",
            partyName = customClientName,
            nationalId = client?.nid.orEmpty(),
            phone = client?.phone.orEmpty(),
            lineItems = lineItems,
            discount = discount,
            poNumber = poNumber,
            paymentTerms = paymentTerms,
            pfUntilShamsi = pfUntilShamsi,
            invoiceDueShamsi = invoiceDueShamsi,
            financialNote = financialNote
        )
    }

    fun confirmAndInvoiceCourse(course: TrainingCourse) {
        val id = course.allInvoices().firstOrNull()?.id ?: return
        confirmAndInvoiceCourseParty(course, id)
    }

    fun recordCourseInvoicePayment(course: TrainingCourse, amount: Double, method: String, refNo: String) {
        val id = course.allInvoices().firstOrNull()?.id ?: return
        recordCoursePartyPayment(course, id, amount, method, refNo)
    }

    fun voidCourseInvoicePayment(course: TrainingCourse, paymentIndex: Int) {
        val id = course.allInvoices().firstOrNull()?.id ?: return
        voidCoursePartyPayment(course, id, paymentIndex)
    }

    fun revertCourseInvoiceToProforma(course: TrainingCourse) {
        val id = course.allInvoices().firstOrNull { it.invoiceStage >= 1 }?.id ?: return
        revertCoursePartyInvoiceToProforma(course, id)
    }

    // ==================== NON-CONFORMITIES, EQUIPMENT, CLIENTS, STAFF, SERVICES ====================

    fun updateNcStatus(nc: NonConformity, newStatus: NcStatus, fixNote: String, fixThumb: String = nc.fixPhotoThumb) {
        if (!canEditCaseFieldInspection && !canEditContractingOps) {
            _toastMessage.value = "تغییر وضعیت عدم انطباق نیازمند دسترسی بازرسی یا عملیات پیمان است."
            return
        }
        viewModelScope.launch {
            val today = effectiveDateShamsi()
            val newLogs = nc.logs + NcLogItem(today, "کاربر سیستم", "تغییر وضعیت به ${newStatus.labelFa}: $fixNote")
            val fields = mutableMapOf<String, Any?>(
                "status" to newStatus.name,
                "fixNote" to fixNote,
                "logs" to newLogs.map { it.toMap() }
            )
            if (fixThumb.isNotBlank()) fields["fixPhotoThumb"] = fixThumb
            val res = opsRepo.updateNonConformity(wsId, nc.id, fields)
            res.onSuccess {
                val targetCase = casesState.value.items().firstOrNull { it.id == nc.caseId }
                if (targetCase != null) {
                    val updatedNc = nc.copy(
                        status = newStatus.name,
                        fixNote = fixNote,
                        fixPhotoThumb = if (fixThumb.isNotBlank()) fixThumb else nc.fixPhotoThumb,
                        logs = newLogs
                    )
                    val caseNcs = ncState.value.items()
                        .filter { it.caseId == targetCase.id }
                        .map { if (it.id == updatedNc.id) updatedNc else it }
                        .ifEmpty { listOf(updatedNc) }
                    val caseFolder = FullArchiveExporter.caseFolderName(targetCase)
                    launchLiveArchive { ctx ->
                        val ncText = buildString {
                            appendLine("فهرست موارد عدم انطباق پرونده ${targetCase.caseNo} (${targetCase.clientName})")
                            appendLine("--------------------------------------------------")
                            caseNcs.forEachIndexed { idx, item ->
                                appendLine("${idx + 1}. منشأ: ${item.source} | وضعیت: ${item.statusEnum().labelFa} | مهلت: ${item.dueDateShamsi.ifBlank { "-" }}")
                                if (item.description.isNotBlank()) appendLine("   شرح: ${item.description}")
                                if (item.fixNote.isNotBlank()) appendLine("   اقدام اصلاحی: ${item.fixNote}")
                                item.logs.forEach { lg ->
                                    appendLine("   - [${lg.dateShamsi}] ${lg.author}: ${lg.note}")
                                }
                                appendLine()
                            }
                        }
                        val txtRes = FullArchiveExporter.saveLiveDocumentBytes(
                            context = ctx,
                            workspaceName = workspace.name,
                            relativeDirSegments = listOf(FullArchiveExporter.DIR_INSPECTION_CASES, caseFolder, FullArchiveExporter.DIR_CASE_NCS),
                            fileName = FullArchiveExporter.ncListFileName(targetCase),
                            mimeType = "text/plain",
                            bytes = ("\uFEFF$ncText").toByteArray(Charsets.UTF_8)
                        )
                        if (fixThumb.isNotBlank()) {
                            val fixBytes = FullArchiveExporter.decodeBase64BytesPublic(fixThumb)
                            val ncIdx = (caseNcs.indexOfFirst { it.id == updatedNc.id }.takeIf { it >= 0 } ?: 0) + 1
                            if (fixBytes != null && fixBytes.isNotEmpty()) {
                                val imgRes = FullArchiveExporter.saveLiveDocumentBytes(
                                    context = ctx,
                                    workspaceName = workspace.name,
                                    relativeDirSegments = listOf(FullArchiveExporter.DIR_INSPECTION_CASES, caseFolder, FullArchiveExporter.DIR_CASE_NCS),
                                    fileName = FullArchiveExporter.ncFixPhotoFileName(ncIdx, updatedNc.source),
                                    mimeType = "image/jpeg",
                                    bytes = fixBytes
                                )
                                if (imgRes.isFailure) return@launchLiveArchive imgRes
                            }
                        }
                        txtRes
                    }
                }
                _toastMessage.value = "وضعیت عدم انطباق و مستندات آن در بایگانی به‌روزرسانی شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveClient(client: Client) {
        if (!canManageClients) {
            _toastMessage.value = "ثبت یا ویرایش کارفرما نیازمند دسترسی مدیریت کارفرمایان است."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.saveClient(wsId, workspace.memberUids, client)
            res.onSuccess { _toastMessage.value = "اطلاعات کارفرما ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveStaff(staff: StaffMember) {
        if (!isAdmin && !canManageTeam && !canManagePayroll && !canAccessAccounting) {
            _toastMessage.value = "مدیریت پرسنل فقط برای مدیر، مسئول تیم یا حسابدار مجاز است."
            return
        }
        viewModelScope.launch {
            val normalized = staff.withRoles(staff.roleEnums())
            val res = opsRepo.saveStaff(wsId, workspace.memberUids, normalized, isAdmin = isAdmin)
            res.onSuccess {
                var roleSyncFailed = false
                if (isAdmin && normalized.uid.isNotBlank() && normalized.uid in workspace.memberUids) {
                    val syncRes = workspaceRepo.syncLinkedUserRoles(
                        workspace = workspace,
                        targetUid = normalized.uid,
                        roles = normalized.roleEnums(),
                        useCustomPermissions = normalized.useCustomPermissions,
                        customPermissions = normalized.customPermissionEnums()
                    )
                    syncRes.onSuccess { updatedWs -> _workspace.value = updatedWs }
                    syncRes.onFailure { roleSyncFailed = true }
                }
                if (normalized.signatureImageBase64.isNotBlank()) {
                    launchLiveArchive { ctx ->
                        val bytes = FullArchiveExporter.decodeBase64BytesPublic(normalized.signatureImageBase64)
                            ?: return@launchLiveArchive null
                        FullArchiveExporter.saveLiveDocumentBytes(
                            context = ctx,
                            workspaceName = workspace.name,
                            relativeDirSegments = listOf(FullArchiveExporter.DIR_SEALS_SIGNATURES),
                            fileName = "امضای_${FullArchiveExporter.sanitizeSegment(normalized.name, "پرسنل", 28)}.png",
                            mimeType = "image/png",
                            bytes = bytes
                        )
                    }
                }
                _toastMessage.value = if (roleSyncFailed) {
                    "اطلاعات پرسنل ذخیره شد، اما همگام‌سازی نقش کاربری به فضای کاری ناموفق بود."
                } else {
                    "اطلاعات پرسنل، نقش‌ها و نرخ کارمزد ذخیره شد."
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteStaff(
        staff: StaffMember,
        revokeWorkspaceAccess: Boolean = false,
        onDeleted: () -> Unit = {}
    ) {
        if (!isAdmin) {
            _toastMessage.value = "حذف پرسنل فقط برای مدیرعامل مجاز است."
            return
        }
        if (staff.uid.isNotBlank() && staff.uid == workspace.ownerUid) {
            _toastMessage.value = "حساب مالک اصلی شرکت قابل حذف نیست."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.deleteStaff(wsId, staff.id)
            res.onSuccess {
                var revokedMsg = ""
                if (revokeWorkspaceAccess && staff.uid.isNotBlank() && staff.uid in workspace.memberUids) {
                    val rmRes = workspaceRepo.removeMemberFromWorkspace(workspace, staff.uid)
                    rmRes.onSuccess { updatedWs ->
                        _workspace.value = updatedWs
                        revokedMsg = " و دسترسی کاربری لغو شد"
                    }
                    rmRes.onFailure {
                        revokedMsg = " (اما لغو دسترسی حساب کاربری با خطا مواجه شد)"
                    }
                }
                _toastMessage.value = "${staff.name} از فهرست پرسنل حذف شد$revokedMsg؛ سوابق پرونده‌ها و مالی حفظ گردید."
                onDeleted()
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveServiceTemplate(svc: ServiceTemplate) {
        if (!canManageServicesAndSettings) {
            _toastMessage.value = "ویرایش خدمات و چک‌لیست‌ها نیازمند دسترسی تنظیمات و خدمات است."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.saveServiceTemplate(wsId, workspace.memberUids, svc)
            res.onSuccess { _toastMessage.value = "خدمت و فرم چک‌لیست ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveEquipment(item: EquipmentItem) {
        val canSaveThisEquip = if (item.kindEnum() == EquipmentKind.OFFICE_ASSET) {
            canManageOfficeAssets || canManageLabEquipment
        } else {
            canManageLabEquipment
        }
        if (!canSaveThisEquip) {
            _toastMessage.value = "ثبت یا ویرایش این تجهیز خارج از سطح دسترسی شماست."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.saveEquipment(wsId, workspace.memberUids, item)
            res.onSuccess {
                launchLiveArchive { ctx -> archiveEquipmentQrPdf(ctx) }
                _toastMessage.value = if (item.kindEnum() == EquipmentKind.OFFICE_ASSET) {
                    "دارایی / اموال اداری با شناسه QR ثبت شد."
                } else {
                    "تجهیز با شناسه QR ثبت شد."
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    // ==================== PETTY CASH & ACCOUNTING ====================

    fun submitPettyCash(staff: StaffMember, txType: PettyCashType, amount: Double, description: String) {
        if (!canAccessAccounting) {
            _toastMessage.value = "ثبت تراکنش تنخواه فقط برای واحد حسابداری و مدیر مجاز است."
            return
        }
        if (amount <= 0.0) {
            _toastMessage.value = "مبلغ تنخواه باید بیشتر از صفر باشد."
            return
        }
        val autoApproved = canAccessAccounting && txType != PettyCashType.EXPENSE
        val today = effectiveDateShamsi()
        if (autoApproved && workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است و ثبت سند تنخواه مجاز نیست."
            return
        }
        viewModelScope.launch {
            if (autoApproved && canAccessAccounting) {
                val lines = when (txType) {
                    PettyCashType.ADVANCE -> listOf(
                        JournalLine("1500", amount, 0.0, "تنخواه ${staff.name}", tafziliId = staff.id, tafziliType = TafziliPartyType.STAFF.name, tafziliName = staff.name),
                        JournalLine("1100", 0.0, amount, "پرداخت از بانک")
                    )
                    PettyCashType.SETTLEMENT -> listOf(
                        JournalLine("1100", amount, 0.0, "عودت تنخواه ${staff.name}"),
                        JournalLine("1500", 0.0, amount, "تسویه تنخواه", tafziliId = staff.id, tafziliType = TafziliPartyType.STAFF.name, tafziliName = staff.name)
                    )
                    PettyCashType.EXPENSE -> emptyList()
                }
                if (lines.isNotEmpty()) {
                    val jRes = acctRepo.postJournalEntry(
                        wsId, workspace.financeUids(), workspace.lockDateShamsi,
                        nextJournalNo(), today, "${txType.labelFa}: ${staff.name}", CostCenter.GENERAL, lines, staffId = staff.id
                    )
                    if (jRes.isFailure) {
                        jRes.onFailure { _toastMessage.value = "ثبت سند تنخواه انجام نشد: ${it.toPersianFirestoreMessage()}" }
                        return@launch
                    }
                }
            }
            val res = opsRepo.createPettyCashTx(
                wsId,
                workspace.memberUids,
                PettyCashTx(
                    staffId = staff.id,
                    staffUid = staff.uid,
                    staffName = staff.name,
                    txType = txType.name,
                    amount = amount,
                    description = description,
                    dateShamsi = today,
                    approved = autoApproved
                )
            )
            res.onSuccess { _toastMessage.value = if (autoApproved) "تراکنش تنخواه ثبت و سند صادر شد." else "درخواست هزینه تنخواه برای تأیید مالی ارسال شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun approvePettyCashExpense(tx: PettyCashTx) {
        if (!canAccessAccounting || tx.approved) return
        if (workspace.lockDateShamsi.isNotBlank() && tx.dateShamsi <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است و تأیید هزینه این تاریخ مجاز نیست."
            return
        }
        viewModelScope.launch {
            val jRes = acctRepo.postJournalEntry(
                wsId, workspace.financeUids(), workspace.lockDateShamsi,
                nextJournalNo(), tx.dateShamsi,
                "تأیید هزینه تنخواه ${tx.staffName}: ${tx.description}",
                CostCenter.INSPECTION,
                listOf(
                    JournalLine("5500", tx.amount, 0.0, tx.description),
                    JournalLine("1500", 0.0, tx.amount, "کسر از تنخواه ${tx.staffName}", tafziliId = tx.staffId, tafziliType = if (tx.staffId.isNotBlank()) TafziliPartyType.STAFF.name else "", tafziliName = tx.staffName)
                ),
                staffId = tx.staffId
            )
            if (jRes.isFailure) {
                jRes.onFailure { _toastMessage.value = "ثبت سند هزینه تنخواه انجام نشد: ${it.toPersianFirestoreMessage()}" }
                return@launch
            }
            val res = opsRepo.updatePettyCashTx(wsId, tx.id, true)
            if (res.isSuccess) {
                _toastMessage.value = "هزینه تنخواه تأیید و سند حسابداری ثبت شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun postManualJournal(
        memo: String,
        costCenter: CostCenter,
        debitAcc: String,
        creditAcc: String,
        amount: Double,
        dateShamsi: String,
        contractId: String = "",
        contractCode: String = ""
    ) {
        if (!canAccessAccounting) {
            _toastMessage.value = "ثبت سند دستی فقط برای حسابداری و مدیر مجاز است."
            return
        }
        if (memo.isBlank() || amount <= 0.0) {
            _toastMessage.value = "شرح و مبلغ معتبر برای سند حسابداری وارد کنید."
            return
        }
        if (debitAcc == creditAcc) {
            _toastMessage.value = "حساب بدهکار و بستانکار نمی‌توانند یکسان باشند."
            return
        }
        viewModelScope.launch {
            val res = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = dateShamsi,
                memo = memo.trim(),
                costCenter = costCenter,
                lines = listOf(
                    JournalLine(debitAcc, amount, 0.0, memo.trim()),
                    JournalLine(creditAcc, 0.0, amount, memo.trim())
                ),
                contractId = contractId,
                contractCode = contractCode
            )
            res.onSuccess { _toastMessage.value = "سند حسابداری در دفتر روزنامه ثبت شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun postMultiLineJournal(
        memo: String,
        costCenter: CostCenter,
        lines: List<JournalLine>,
        dateShamsi: String,
        contractId: String = "",
        contractCode: String = "",
        refNo: String = ""
    ) {
        if (!canAccessAccounting) {
            _toastMessage.value = "ثبت سند دستی فقط برای حسابداری و مدیر مجاز است."
            return
        }
        val cleanLines = lines.filter { it.accountCode.isNotBlank() && (it.debit > 0.0 || it.credit > 0.0) }
        val totalD = cleanLines.sumOf { it.debit }
        val totalC = cleanLines.sumOf { it.credit }
        if (memo.isBlank() || cleanLines.size < 2 || totalD <= 0.0 || kotlin.math.abs(totalD - totalC) >= 1.0) {
            _toastMessage.value = "شرح سند، حداقل ۲ ردیف معتبر و تراز بودن جمع بدهکار و بستانکار الزامی است."
            return
        }
        viewModelScope.launch {
            val res = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = dateShamsi,
                memo = memo.trim(),
                costCenter = costCenter,
                lines = cleanLines,
                refNo = refNo,
                contractId = contractId,
                contractCode = contractCode
            )
            res.onSuccess { _toastMessage.value = "سند حسابداری با تفصیلی شناور در دفتر روزنامه ثبت شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveTafziliParty(party: TafziliParty) {
        if (!canAccessAccounting) {
            _toastMessage.value = "مدیریت اشخاص تفصیلی فقط برای حسابداری و مدیر مجاز است."
            return
        }
        if (party.name.isBlank()) {
            _toastMessage.value = "نام شخص / طرف حساب الزامی است."
            return
        }
        viewModelScope.launch {
            val res = acctRepo.saveTafziliParty(wsId, workspace.financeUids(), party)
            res.onSuccess { _toastMessage.value = "طرف حساب تفصیلی «${party.name.trim()}» ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteTafziliParty(partyId: String) {
        if (!isAdmin) {
            _toastMessage.value = "حذف دائم طرف حساب تفصیلی فقط توسط مدیر مجاز است."
            return
        }
        viewModelScope.launch {
            val res = acctRepo.deleteTafziliParty(wsId, partyId)
            res.onSuccess { _toastMessage.value = "طرف حساب تفصیلی حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun postTafziliOpeningBalances(
        dateShamsi: String,
        memo: String,
        items: List<TafziliOpeningBalanceItem>
    ) {
        if (!canAccessAccounting) {
            _toastMessage.value = "ثبت مانده افتتاحیه فقط برای حسابداری و مدیر مجاز است."
            return
        }
        val lines = buildOpeningBalanceJournalLines(items)
        if (lines.size < 2) {
            _toastMessage.value = "حداقل یک ردیف معتبر با شخص، حساب و مبلغ بزرگ‌تر از صفر وارد کنید."
            return
        }
        viewModelScope.launch {
            val res = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = dateShamsi.ifBlank { effectiveDateShamsi() },
                memo = memo.trim().ifBlank { "سند مانده افتتاحیه اشخاص و تفصیلی شناور" },
                costCenter = CostCenter.GENERAL,
                lines = lines,
                refNo = "OPEN-TAF"
            )
            res.onSuccess { _toastMessage.value = "سند مانده افتتاحیه اشخاص (در مقابل حساب ۳۴۰۰) با موفقیت ثبت شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun voidJournal(entry: JournalEntry) {
        if (!canAccessAccounting) {
            _toastMessage.value = "ابطال سند فقط برای حسابداری و مدیر مجاز است."
            return
        }
        viewModelScope.launch {
            val res = acctRepo.voidAndReverseJournal(
                wsId, workspace.financeUids(), workspace.lockDateShamsi, entry, nextJournalNo()
            )
            res.onSuccess { _toastMessage.value = "سند ابطال و سند برگشتی معکوس ثبت شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun createCheque(direction: ChequeDirection, chequeNo: String, partyName: String, amount: Double, dueDateShamsi: String) {
        if (!canAccessAccounting) {
            _toastMessage.value = "ثبت چک فقط برای حسابداری و مدیر مجاز است."
            return
        }
        if (chequeNo.isBlank() || partyName.isBlank() || amount <= 0.0) {
            _toastMessage.value = "شماره چک، طرف حساب و مبلغ معتبر الزامی است."
            return
        }
        val today = effectiveDateShamsi()
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است و ثبت چک مجاز نیست."
            return
        }
        viewModelScope.launch {
            val lines = if (direction == ChequeDirection.IN) {
                listOf(
                    JournalLine("1300", amount, 0.0, "چک دریافتی ${chequeNo.trim()}"),
                    JournalLine("1200", 0.0, amount, partyName.trim())
                )
            } else {
                listOf(
                    JournalLine("2200", amount, 0.0, partyName.trim()),
                    JournalLine("2500", 0.0, amount, "چک پرداختی ${chequeNo.trim()}")
                )
            }
            val jRes = acctRepo.postJournalEntry(
                wsId, workspace.financeUids(), workspace.lockDateShamsi,
                nextJournalNo(), today, "ثبت چک ${direction.labelFa} شماره ${chequeNo.trim()}", CostCenter.GENERAL, lines, refNo = chequeNo.trim()
            )
            if (jRes.isFailure) {
                _toastMessage.value = "ثبت سند چک ناموفق بود: ${jRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                return@launch
            }
            val res = acctRepo.createCheque(
                wsId, workspace.financeUids(),
                ChequeItem(
                    direction = direction.name,
                    chequeNo = chequeNo.trim(),
                    partyName = partyName.trim(),
                    amount = amount,
                    dueDateShamsi = dueDateShamsi,
                    status = ChequeStatus.PENDING.name
                )
            )
            if (res.isSuccess) {
                _toastMessage.value = "چک ثبت و در حساب اسناد دریافتنی/پرداختنی منظور شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun changeChequeStatus(chq: ChequeItem, newStatus: ChequeStatus, endorsedTo: String = "") {
        if (!canAccessAccounting) {
            _toastMessage.value = "تغییر وضعیت چک فقط برای حسابداری و مدیر مجاز است."
            return
        }
        if (chq.statusEnum() != ChequeStatus.PENDING) {
            _toastMessage.value = "فقط چک‌های در انتظار وصول (در جریان) قابل تغییر وضعیت هستند."
            return
        }
        if (newStatus == ChequeStatus.PENDING) return
        val today = effectiveDateShamsi()
        val lines = when {
            chq.directionEnum() == ChequeDirection.IN && newStatus == ChequeStatus.CASHED -> listOf(
                JournalLine("1100", chq.amount, 0.0, "وصول چک ${chq.chequeNo}"),
                JournalLine("1300", 0.0, chq.amount, chq.partyName)
            )
            chq.directionEnum() == ChequeDirection.IN && newStatus == ChequeStatus.BOUNCED -> listOf(
                JournalLine("1200", chq.amount, 0.0, "برگشت چک ${chq.chequeNo}"),
                JournalLine("1300", 0.0, chq.amount, chq.partyName)
            )
            chq.directionEnum() == ChequeDirection.OUT && newStatus == ChequeStatus.CASHED -> listOf(
                JournalLine("2500", chq.amount, 0.0, "پاس شدن چک ${chq.chequeNo}"),
                JournalLine("1100", 0.0, chq.amount, "برداشت از بانک")
            )
            chq.directionEnum() == ChequeDirection.IN && newStatus == ChequeStatus.ENDORSED -> listOf(
                JournalLine("2200", chq.amount, 0.0, "خرج چک به $endorsedTo"),
                JournalLine("1300", 0.0, chq.amount, chq.chequeNo)
            )
            else -> emptyList()
        }
        if (lines.isNotEmpty() && workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        viewModelScope.launch {
            if (lines.isNotEmpty()) {
                val jRes = acctRepo.postJournalEntry(
                    wsId, workspace.financeUids(), workspace.lockDateShamsi,
                    nextJournalNo(), today, "تغییر وضعیت چک ${chq.chequeNo} به ${newStatus.labelFa}",
                    CostCenter.GENERAL, lines, refNo = chq.chequeNo
                )
                if (jRes.isFailure) {
                    _toastMessage.value = "ثبت سند تغییر وضعیت چک ناموفق بود: ${jRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                    return@launch
                }
            }
            val res = acctRepo.updateChequeStatus(wsId, chq.id, newStatus, endorsedTo)
            if (res.isSuccess) {
                _toastMessage.value = "وضعیت چک به «${newStatus.labelFa}» تغییر یافت."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun saveSupplier(name: String, phone: String) {
        saveSupplier(Supplier(name = name.trim(), phone = phone.trim()))
    }

    fun saveSupplier(supplier: Supplier) {
        if (!canAccessAccounting) {
            _toastMessage.value = "ثبت تأمین‌کننده فقط برای حسابداری و مدیر مجاز است."
            return
        }
        if (supplier.name.isBlank()) {
            _toastMessage.value = "نام تأمین‌کننده الزامی است."
            return
        }
        viewModelScope.launch {
            val res = acctRepo.saveSupplier(wsId, workspace.financeUids(), supplier)
            res.onSuccess { _toastMessage.value = "مشخصات تأمین‌کننده ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun recordPurchase(
        supplier: Supplier,
        invoiceNo: String,
        accountCode: String,
        costCenter: CostCenter,
        amount: Double,
        vatAmount: Double,
        paidNow: Boolean,
        contractId: String = "",
        contractCode: String = "",
        officialInvoice: Boolean = true,
        vatCreditEligible: Boolean = true,
        moadianTaxId: String = "",
        withholdingTaxAmount: Double = 0.0,
        bankAccountId: String = "",
        bankAccountCode: String = "1100",
        description: String = ""
    ) {
        if (!canAccessAccounting) {
            _toastMessage.value = "ثبت فاکتور خرید فقط برای حسابداری و مدیر مجاز است."
            return
        }
        if (amount <= 0.0 || vatAmount < 0.0 || withholdingTaxAmount < 0.0) {
            _toastMessage.value = "مبلغ فاکتور خرید باید بیشتر از صفر باشد."
            return
        }
        val today = effectiveDateShamsi()
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است و ثبت خرید مجاز نیست."
            return
        }
        viewModelScope.launch {
            val netPayable = (amount + vatAmount - withholdingTaxAmount).coerceAtLeast(0.0)
            val effBankCode = if (paidNow) bankAccountCode.ifBlank { "1100" } else "2200"
            val canClaimVat = officialInvoice && vatCreditEligible && vatAmount > 0.0
            val baseDebit = amount + (if (canClaimVat) 0.0 else vatAmount)
            val supType = if (supplier.id.isNotBlank()) TafziliPartyType.SUPPLIER.name else ""
            val lines = mutableListOf(
                JournalLine(accountCode, baseDebit, 0.0, "فاکتور خرید $invoiceNo".trim(), tafziliId = supplier.id, tafziliType = supType, tafziliName = supplier.name),
                JournalLine(
                    effBankCode,
                    0.0,
                    netPayable,
                    supplier.name,
                    tafziliId = if (!paidNow) supplier.id else "",
                    tafziliType = if (!paidNow) supType else "",
                    tafziliName = if (!paidNow) supplier.name else ""
                )
            )
            if (canClaimVat) lines += JournalLine("1400", vatAmount, 0.0, "مالیات ارزش افزوده خرید")
            if (withholdingTaxAmount > 0.0) {
                lines += JournalLine("2320", 0.0, withholdingTaxAmount, "مالیات تکلیفی ماده ۱۰۴ (${supplier.name})", tafziliId = supplier.id, tafziliType = supType, tafziliName = supplier.name)
            }
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = today,
                memo = "ثبت فاکتور خرید از ${supplier.name}",
                costCenter = costCenter,
                lines = lines,
                refNo = if (invoiceNo.isNotBlank()) "PUR-$invoiceNo" else "PUR",
                supplierId = supplier.id,
                contractId = contractId,
                contractCode = contractCode,
                bankAccountId = if (paidNow) bankAccountId else ""
            )
            if (jRes.isFailure) {
                _toastMessage.value = "ثبت سند فاکتور خرید ناموفق بود: ${jRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                return@launch
            }
            val res = acctRepo.createPurchase(
                wsId, workspace.financeUids(),
                PurchaseInvoice(
                    dateShamsi = today,
                    supplierId = supplier.id,
                    supplierName = supplier.name,
                    invoiceNo = invoiceNo,
                    accountCode = accountCode,
                    costCenter = costCenter.name,
                    contractId = contractId,
                    contractCode = contractCode,
                    amount = amount,
                    vatAmount = vatAmount,
                    paidAmount = if (paidNow) netPayable else 0.0,
                    officialInvoice = officialInvoice,
                    vatCreditEligible = vatCreditEligible && officialInvoice,
                    moadianTaxId = moadianTaxId.trim(),
                    withholdingTaxAmount = withholdingTaxAmount,
                    bankAccountId = if (paidNow) bankAccountId else "",
                    description = description.trim()
                )
            )
            if (res.isSuccess) {
                _toastMessage.value = "فاکتور خرید و سند مالی آن ثبت شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun closeFiscalYear(closingDateShamsi: String) {
        if (!isAdmin) {
            _toastMessage.value = "بستن سال مالی فقط توسط مدیر سیستم مجاز است."
            return
        }
        viewModelScope.launch {
            val summary = AccountingRepository.computeFinancialSummary(journalsState.value.items())
            val tb = AccountingRepository.computeTrialBalance(journalsState.value.items())
            val closingLines = mutableListOf<JournalLine>()
            tb.filter { it.nature == com.example.data.AccountNature.REVENUE && kotlin.math.abs(it.netBalance) > 0.01 }.forEach {
                closingLines += if (it.netBalance > 0.0) {
                    JournalLine(it.code, it.netBalance, 0.0, "بستن حساب درآمد")
                } else {
                    JournalLine(it.code, 0.0, -it.netBalance, "بستن مانده معکوس درآمد")
                }
            }
            tb.filter { it.nature == com.example.data.AccountNature.EXPENSE && kotlin.math.abs(it.netBalance) > 0.01 }.forEach {
                closingLines += if (it.netBalance > 0.0) {
                    JournalLine(it.code, 0.0, it.netBalance, "بستن حساب هزینه")
                } else {
                    JournalLine(it.code, -it.netBalance, 0.0, "بستن مانده معکوس هزینه")
                }
            }
            if (summary.netProfit > 0.01) {
                closingLines += JournalLine("3300", 0.0, summary.netProfit, "انتقال سود خالص دوره به سود انباشته")
            } else if (summary.netProfit < -0.01) {
                closingLines += JournalLine("3300", -summary.netProfit, 0.0, "انتقال زیان دوره")
            }
            if (closingLines.size >= 2) {
                val res = acctRepo.postJournalEntry(
                    wsId, workspace.financeUids(), workspace.lockDateShamsi,
                    nextJournalNo(), closingDateShamsi,
                    "سند اختتامیه و بستن حساب‌های موقت تا $closingDateShamsi",
                    CostCenter.GENERAL, closingLines, closingEntry = true
                )
                if (res.isSuccess) {
                    workspaceRepo.updateWorkspaceSettings(wsId, mapOf("lockDateShamsi" to closingDateShamsi))
                    _toastMessage.value = "سال مالی بسته شد و دوره تا $closingDateShamsi قفل گردید."
                } else {
                    res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
                }
            } else {
                workspaceRepo.updateWorkspaceSettings(wsId, mapOf("lockDateShamsi" to closingDateShamsi))
                _toastMessage.value = "دوره مالی تا $closingDateShamsi قفل شد."
            }
        }
    }

    // ==================== ADMIN FINANCIAL REVERSALS, DELETES & SECTION RESETS ====================

    fun unlockFiscalPeriod() {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = workspaceRepo.updateWorkspaceSettings(wsId, mapOf("lockDateShamsi" to ""))
            res.onSuccess { _toastMessage.value = "قفل دوره مالی باز شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun voidChequeWithReversal(chq: ChequeItem) {
        if (!canAccessAccounting) return
        if (chq.statusEnum() != ChequeStatus.PENDING) {
            _toastMessage.value = "فقط چک‌های در انتظار وصول (در جریان) قابل ابطال مستقیم هستند."
            return
        }
        val today = effectiveDateShamsi()
        val lines = when {
            chq.directionEnum() == ChequeDirection.IN -> listOf(
                JournalLine("1200", chq.amount, 0.0, "ابطال چک دریافتی ${chq.chequeNo}"),
                JournalLine("1300", 0.0, chq.amount, chq.partyName)
            )
            else -> listOf(
                JournalLine("2500", chq.amount, 0.0, "ابطال چک پرداختی ${chq.chequeNo}"),
                JournalLine("2200", 0.0, chq.amount, chq.partyName)
            )
        }
        if (workspace.lockDateShamsi.isNotBlank() && today <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        viewModelScope.launch {
            val jRes = acctRepo.postJournalEntry(
                wsId, workspace.financeUids(), workspace.lockDateShamsi,
                nextJournalNo(), today, "ابطال و برگشت چک شماره ${chq.chequeNo}",
                CostCenter.GENERAL, lines, refNo = chq.chequeNo
            )
            if (jRes.isFailure) {
                _toastMessage.value = "ثبت سند ابطال چک ناموفق بود: ${jRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                return@launch
            }
            val res = acctRepo.updateChequeStatus(wsId, chq.id, ChequeStatus.VOID)
            if (res.isSuccess) {
                _toastMessage.value = "چک شماره ${chq.chequeNo} با سند معکوس ابطال شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun deleteCheque(chq: ChequeItem) {
        if (!isAdmin) return
        if (chq.statusEnum() != ChequeStatus.VOID) {
            _toastMessage.value = "ابتدا چک را ابطال کنید تا سند مالی آن برگشت بخورد."
            return
        }
        viewModelScope.launch {
            val res = acctRepo.deleteCheque(wsId, chq.id)
            res.onSuccess { _toastMessage.value = "رکورد چک حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun voidPurchaseAndDelete(p: PurchaseInvoice) {
        if (!isAdmin) return
        viewModelScope.launch {
            val total = p.totalAmount()
            val paidNow = p.paidAmount >= total && p.paidAmount > 0.0
            val bankCode = if (paidNow) {
                bankAccountsState.value.items().firstOrNull { it.id == p.bankAccountId }?.accountCode?.ifBlank { "1100" } ?: "1100"
            } else "2200"
            val hadVatCredit = p.officialInvoice && p.vatCreditEligible && p.vatAmount > 0.0
            val baseCredit = p.amount + (if (hadVatCredit) 0.0 else p.vatAmount)
            val supType = if (p.supplierId.isNotBlank()) TafziliPartyType.SUPPLIER.name else ""
            val revLines = mutableListOf(
                JournalLine(
                    bankCode,
                    total,
                    0.0,
                    "برگشت فاکتور خرید ${p.invoiceNo}".trim(),
                    tafziliId = if (!paidNow) p.supplierId else "",
                    tafziliType = if (!paidNow) supType else "",
                    tafziliName = if (!paidNow) p.supplierName else ""
                ),
                JournalLine(p.accountCode, 0.0, baseCredit, p.supplierName, tafziliId = p.supplierId, tafziliType = supType, tafziliName = p.supplierName)
            )
            if (hadVatCredit) revLines += JournalLine("1400", 0.0, p.vatAmount, "برگشت مالیات ورودی خرید")
            if (p.withholdingTaxAmount > 0.0) {
                revLines += JournalLine("2320", p.withholdingTaxAmount, 0.0, "برگشت مالیات تکلیفی ماده ۱۰۴", tafziliId = p.supplierId, tafziliType = supType, tafziliName = p.supplierName)
            }
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = effectiveDateShamsi(),
                memo = "برگشت و ابطال فاکتور خرید از ${p.supplierName}",
                costCenter = safeEnumOf(p.costCenter, CostCenter.GENERAL),
                lines = revLines,
                refNo = p.invoiceNo,
                supplierId = p.supplierId,
                contractId = p.contractId,
                contractCode = p.contractCode,
                bankAccountId = if (paidNow) p.bankAccountId else ""
            )
            if (jRes.isSuccess) {
                acctRepo.deletePurchase(wsId, p.id)
                _toastMessage.value = "فاکتور خرید حذف و سند برگشتی آن صادر شد."
            } else {
                jRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun reverseOrDeletePettyCash(tx: PettyCashTx) {
        if (!canAccessAccounting) return
        viewModelScope.launch {
            if (!tx.approved) {
                val res = opsRepo.deletePettyCashTx(wsId, tx.id)
                res.onSuccess { _toastMessage.value = "درخواست تنخواه حذف شد." }
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
                return@launch
            }
            if (!isAdmin) {
                _toastMessage.value = "برگشت تنخواه تأییدشده فقط توسط مدیر مجاز است."
                return@launch
            }
            val stType = if (tx.staffId.isNotBlank()) TafziliPartyType.STAFF.name else ""
            val revLines = when (tx.typeEnum()) {
                PettyCashType.ADVANCE -> listOf(
                    JournalLine("1100", tx.amount, 0.0, "برگشت تنخواه ${tx.staffName}"),
                    JournalLine("1500", 0.0, tx.amount, tx.description, tafziliId = tx.staffId, tafziliType = stType, tafziliName = tx.staffName)
                )
                PettyCashType.SETTLEMENT -> listOf(
                    JournalLine("1500", tx.amount, 0.0, "اصلاح تسویه ${tx.staffName}", tafziliId = tx.staffId, tafziliType = stType, tafziliName = tx.staffName),
                    JournalLine("1100", 0.0, tx.amount, tx.description)
                )
                PettyCashType.EXPENSE -> listOf(
                    JournalLine("1500", tx.amount, 0.0, "برگشت هزینه تنخواه ${tx.staffName}", tafziliId = tx.staffId, tafziliType = stType, tafziliName = tx.staffName),
                    JournalLine("5500", 0.0, tx.amount, tx.description)
                )
            }
            val jRes = acctRepo.postJournalEntry(
                wsId, workspace.financeUids(), workspace.lockDateShamsi,
                nextJournalNo(), effectiveDateShamsi(),
                "ابطال و برگشت تراکنش تنخواه ${tx.staffName}",
                CostCenter.GENERAL, revLines, staffId = tx.staffId
            )
            if (jRes.isSuccess) {
                opsRepo.deletePettyCashTx(wsId, tx.id)
                _toastMessage.value = "تراکنش تنخواه با سند معکوس ابطال و حذف شد."
            } else {
                jRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun deleteCourse(course: TrainingCourse, onDeleted: () -> Unit = {}) {
        if (!isAdmin) return
        if (course.hasAnyFinalizedOrPaidInvoice()) {
            _toastMessage.value = "این دوره دارای فاکتور رسمی یا دریافت وجه است؛ ابتدا دریافت‌ها و فاکتورها را ابطال کنید."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.deleteCourse(wsId, course.id)
            res.onSuccess {
                _toastMessage.value = "دوره آموزشی حذف شد."
                onDeleted()
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteClient(client: Client) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = opsRepo.deleteClient(wsId, client.id)
            res.onSuccess { _toastMessage.value = "کارفرما حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteEquipment(item: EquipmentItem) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = opsRepo.deleteEquipment(wsId, item.id)
            res.onSuccess { _toastMessage.value = "تجهیز حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteNonConformity(nc: NonConformity) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = opsRepo.deleteNonConformity(wsId, nc.id)
            res.onSuccess { _toastMessage.value = "مورد عدم انطباق حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun resetCasesAndNcsSection() {
        if (!isAdmin) return
        viewModelScope.launch {
            val c1 = opsRepo.clearSubcollection(wsId, "cases")
            val c2 = opsRepo.clearSubcollection(wsId, "nonConformities")
            val err = c1.exceptionOrNull() ?: c2.exceptionOrNull()
            _toastMessage.value = if (err == null) {
                "پرونده‌ها، تصاویر میدانی و موارد عدم انطباق پاکسازی شدند."
            } else {
                err.toPersianFirestoreMessage()
            }
        }
    }

    fun resetCoursesSection() {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = opsRepo.clearSubcollection(wsId, "courses")
            res.onSuccess { _toastMessage.value = "تمام دوره‌های آموزشی پاکسازی شدند." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun resetClientsAndEquipmentSection() {
        if (!isAdmin) return
        viewModelScope.launch {
            val c1 = opsRepo.clearSubcollection(wsId, "clients")
            val c2 = opsRepo.clearSubcollection(wsId, "equipment")
            val err = c1.exceptionOrNull() ?: c2.exceptionOrNull()
            _toastMessage.value = if (err == null) {
                "کارفرمایان و تجهیزات پاکسازی شدند."
            } else {
                err.toPersianFirestoreMessage()
            }
        }
    }

    fun resetContractingSection() {
        if (!isAdmin) return
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val res = repo.clearAllContracts(wsId)
            res.onSuccess { _toastMessage.value = "پیمان‌ها، صورت‌وضعیت‌ها و گزارش‌های کارگاهی پاکسازی شدند." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun resetAdminOfficeSection() {
        if (!isAdmin) return
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val r1 = repo.clearAdminCollection(wsId, "officeLetters")
            val r2 = repo.clearAdminCollection(wsId, "leaveRequests")
            val r3 = repo.clearAdminCollection(wsId, "meetingMinutes")
            val r4 = repo.clearAdminCollection(wsId, "officeTasks")
            val err = r1.exceptionOrNull() ?: r2.exceptionOrNull() ?: r3.exceptionOrNull() ?: r4.exceptionOrNull()
            _toastMessage.value = if (err == null) {
                "نامه‌های دبیرخانه، مرخصی‌ها، صورتجلسات و وظایف اداری پاکسازی شدند."
            } else {
                err.toPersianFirestoreMessage()
            }
        }
    }

    fun resetFinanceSection() {
        if (!isAdmin) return
        viewModelScope.launch {
            val results = mutableListOf(
                acctRepo.voidAllActiveJournals(wsId),
                acctRepo.clearFinanceCollection(wsId, "cheques"),
                acctRepo.clearFinanceCollection(wsId, "purchases"),
                acctRepo.clearFinanceCollection(wsId, "suppliers"),
                acctRepo.clearFinanceCollection(wsId, "bankAccounts"),
                acctRepo.clearFinanceCollection(wsId, "fixedAssets"),
                acctRepo.clearFinanceCollection(wsId, "tafziliParties"),
                opsRepo.clearSubcollection(wsId, "pettyCash"),
                workspaceRepo.updateWorkspaceSettings(wsId, mapOf("lockDateShamsi" to ""))
            )
            adminOfficeRepo?.let {
                results += it.clearAdminCollection(wsId, "payrollRuns")
                results += it.clearAdminCollection(wsId, "staffLoans")
            }
            val err = results.firstNotNullOfOrNull { it.exceptionOrNull() }
            _toastMessage.value = if (err == null) {
                "کلیه اسناد دفتر روزنامه ابطال و چک‌ها، خریدها، بانک‌ها، دارایی‌ها، وام، حقوق و تنخواه پاکسازی شدند."
            } else {
                err.toPersianFirestoreMessage()
            }
        }
    }

    fun resetEntireWorkspaceToFactory() {
        if (!isAdmin) return
        viewModelScope.launch {
            val results = mutableListOf(
                opsRepo.clearSubcollection(wsId, "cases"),
                opsRepo.clearSubcollection(wsId, "nonConformities"),
                opsRepo.clearSubcollection(wsId, "courses"),
                opsRepo.clearSubcollection(wsId, "equipment"),
                opsRepo.clearSubcollection(wsId, "inspectionLicenses"),
                opsRepo.clearSubcollection(wsId, "clients"),
                opsRepo.clearSubcollection(wsId, "pettyCash"),
                acctRepo.voidAllActiveJournals(wsId),
                acctRepo.clearFinanceCollection(wsId, "cheques"),
                acctRepo.clearFinanceCollection(wsId, "purchases"),
                acctRepo.clearFinanceCollection(wsId, "suppliers"),
                acctRepo.clearFinanceCollection(wsId, "bankAccounts"),
                acctRepo.clearFinanceCollection(wsId, "fixedAssets"),
                acctRepo.clearFinanceCollection(wsId, "tafziliParties"),
                workspaceRepo.updateWorkspaceSettings(wsId, mapOf("lockDateShamsi" to "", "certNextSeq" to 1001)),
                workspaceRepo.restoreDefaultSettings(wsId),
                workspaceRepo.restoreDefaultServices(workspace)
            )
            contractingRepo?.let { results += it.clearAllContracts(wsId) }
            adminOfficeRepo?.let {
                results += it.clearAdminCollection(wsId, "officeLetters")
                results += it.clearAdminCollection(wsId, "leaveRequests")
                results += it.clearAdminCollection(wsId, "payrollRuns")
                results += it.clearAdminCollection(wsId, "staffLoans")
                results += it.clearAdminCollection(wsId, "meetingMinutes")
                results += it.clearAdminCollection(wsId, "officeTasks")
            }
            val err = results.firstNotNullOfOrNull { it.exceptionOrNull() }
            _toastMessage.value = if (err == null) {
                "بازنشانی کامل به تنظیمات کارخانه با موفقیت انجام شد."
            } else {
                err.toPersianFirestoreMessage()
            }
        }
    }

    fun importBackupPayload(payload: com.example.util.BackupRestorePayload) {
        if (!isAdmin) {
            _toastMessage.value = "بازیابی فایل پشتیبان فقط برای مدیر مجاز است."
            return
        }
        viewModelScope.launch {
            val existingClients = clientsState.value.items().map { it.name.trim() }.toSet()
            val existingEq = equipmentState.value.items().map { it.qrCode.trim() }.toSet()
            var added = 0
            payload.clients.forEach { c ->
                if (c.name.trim() !in existingClients) {
                    opsRepo.saveClient(wsId, workspace.memberUids, c)
                    added++
                }
            }
            payload.equipment.forEach { e ->
                if (e.qrCode.trim() !in existingEq) {
                    opsRepo.saveEquipment(wsId, workspace.memberUids, e)
                    added++
                }
            }
            _toastMessage.value = if (added > 0) "$added رکورد جدید از فایل پشتیبان بازیابی شد." else "همه رکوردهای فایل پشتیبان از قبل موجود بودند."
        }
    }

    sealed class ArchiveExportUiState {
        data object Idle : ArchiveExportUiState()
        data class Running(val progress: FullArchiveProgress) : ArchiveExportUiState()
        data class Completed(val result: FullArchiveResult) : ArchiveExportUiState()
        data class Failed(val errorMessage: String) : ArchiveExportUiState()
    }

    private val _archiveExportState = MutableStateFlow<ArchiveExportUiState>(ArchiveExportUiState.Idle)
    val archiveExportState: StateFlow<ArchiveExportUiState> = _archiveExportState.asStateFlow()

    fun dismissArchiveExportState() {
        if (_archiveExportState.value !is ArchiveExportUiState.Running) {
            _archiveExportState.value = ArchiveExportUiState.Idle
        }
    }

    fun startFullArchiveExport(
        context: Context,
        treeUri: Uri? = null,
        useDigitalStamp: Boolean = true,
        includeTimeSuffix: Boolean = false
    ) {
        if (!isFinanceUser) return
        if (_archiveExportState.value is ArchiveExportUiState.Running) return
        val appContext = context.applicationContext
        val allCases = casesState.value.items()
        val allCourses = coursesState.value.items()
        val allClients = clientsState.value.items()
        val allStaff = staffState.value.items()
        val allServices = effectiveServicesState.value.items()
        val allEquipment = equipmentState.value.items()
        val allNcs = ncState.value.items()
        val allPettyCash = pettyCashState.value.items()
        val allJournals = journalsState.value.items()
        val allCheques = chequesState.value.items()
        val allSuppliers = suppliersState.value.items()
        val allPurchases = purchasesState.value.items()
        val allContracts = contractsState.value.items()
        val allStmtMap = allContractStatementsMapState.value
        val allSubStmtMap = allContractSubcontractStatementsMapState.value
        val allLetters = officeLettersState.value.items()
        val allLeaves = leaveRequestsState.value.items()
        val allPayroll = payrollRunsState.value.items()
        val allMinutes = meetingMinutesState.value.items()
        val allTasks = officeTasksState.value.items()

        viewModelScope.launch {
            _archiveExportState.value = ArchiveExportUiState.Running(
                FullArchiveProgress(0, maxOf(allCases.size, 1), "در حال گردآوری تصاویر و مستندات پرونده‌ها...")
            )
            try {
                val photosMap = HashMap<String, List<CasePhoto>>()
                val plansMap = HashMap<String, List<CaseProjectPlan>>()
                allCases.forEachIndexed { idx, cs ->
                    _archiveExportState.value = ArchiveExportUiState.Running(
                        FullArchiveProgress(
                            idx + 1,
                            maxOf(allCases.size, 1),
                            "دریافت تصاویر پرونده ${cs.caseNo} (${idx + 1}/${allCases.size})..."
                        )
                    )
                    val photos = opsRepo.fetchCasePhotosOnce(wsId, cs.id, currentUserId)
                    if (photos.isNotEmpty()) photosMap[cs.id] = photos
                    val plans = opsRepo.fetchCaseProjectPlansOnce(wsId, cs.id, currentUserId)
                    if (plans.isNotEmpty()) plansMap[cs.id] = plans
                }
                val allLicenses = inspectionLicensesState.value.items().ifEmpty {
                    runCatching { opsRepo.fetchWorkspaceLicensesOnce(wsId, currentUserId) }.getOrDefault(emptyList())
                }
                val allSubMap = HashMap<String, List<SubcontractAgreement>>()
                val allLogsMap = HashMap<String, List<DailySiteLog>>()
                contractingRepo?.let { cRepo ->
                    allContracts.forEach { c ->
                        val subs = cRepo.fetchSubcontractsOnce(wsId, c.id, currentUserId)
                        if (subs.isNotEmpty()) allSubMap[c.id] = subs
                        val logs = cRepo.fetchDailyLogsOnce(wsId, c.id, currentUserId)
                        if (logs.isNotEmpty()) allLogsMap[c.id] = logs
                    }
                }

                val res = if (treeUri != null) {
                    FullArchiveExporter.exportToDocumentTree(
                        context = appContext,
                        treeUri = treeUri,
                        workspace = workspace,
                        clients = allClients,
                        staff = allStaff,
                        services = allServices,
                        equipment = allEquipment,
                        cases = allCases,
                        courses = allCourses,
                        nonConformities = allNcs,
                        pettyCash = allPettyCash,
                        journals = allJournals,
                        cheques = allCheques,
                        suppliers = allSuppliers,
                        purchases = allPurchases,
                        casePhotosMap = photosMap,
                        caseProjectPlansMap = plansMap,
                        workspaceLicenses = allLicenses,
                        useDigitalStamp = useDigitalStamp,
                        includeTimeSuffix = includeTimeSuffix,
                        contracts = allContracts,
                        contractStatementsMap = allStmtMap,
                        subcontractsMap = allSubMap,
                        subcontractStatementsMap = allSubStmtMap,
                        dailyLogsMap = allLogsMap,
                        officeLetters = allLetters,
                        leaveRequests = allLeaves,
                        payrollRuns = allPayroll,
                        meetingMinutes = allMinutes,
                        officeTasks = allTasks,
                        onProgress = { prog -> _archiveExportState.value = ArchiveExportUiState.Running(prog) }
                    )
                } else {
                    FullArchiveExporter.exportToDownloads(
                        context = appContext,
                        workspace = workspace,
                        clients = allClients,
                        staff = allStaff,
                        services = allServices,
                        equipment = allEquipment,
                        cases = allCases,
                        courses = allCourses,
                        nonConformities = allNcs,
                        pettyCash = allPettyCash,
                        journals = allJournals,
                        cheques = allCheques,
                        suppliers = allSuppliers,
                        purchases = allPurchases,
                        casePhotosMap = photosMap,
                        caseProjectPlansMap = plansMap,
                        workspaceLicenses = allLicenses,
                        useDigitalStamp = useDigitalStamp,
                        includeTimeSuffix = includeTimeSuffix,
                        contracts = allContracts,
                        contractStatementsMap = allStmtMap,
                        subcontractsMap = allSubMap,
                        subcontractStatementsMap = allSubStmtMap,
                        dailyLogsMap = allLogsMap,
                        officeLetters = allLetters,
                        leaveRequests = allLeaves,
                        payrollRuns = allPayroll,
                        meetingMinutes = allMinutes,
                        officeTasks = allTasks,
                        onProgress = { prog -> _archiveExportState.value = ArchiveExportUiState.Running(prog) }
                    )
                }
                res.onSuccess { info ->
                    FullArchiveExporter.refreshPinnedLabel(appContext, workspace.name)
                    _archiveExportState.value = ArchiveExportUiState.Completed(info)
                    _liveArchiveStatus.value = LiveArchiveStatus(
                        lastSavedDest = info.destinationLabel,
                        lastError = if (info.failedFilesCount > 0) "${info.failedFilesCount} فایل ذخیره نشد." else "",
                        lastUpdatedAt = ShamsiCalendar.nowTimeStr()
                    )
                    _toastMessage.value = "بایگانی جامع (${info.totalFilesWritten} فایل) در ${info.destinationLabel} ذخیره شد."
                }.onFailure { err ->
                    val msg = err.message?.ifBlank { null } ?: "خطا در ذخیره بایگانی جامع مدارک"
                    _archiveExportState.value = ArchiveExportUiState.Failed(msg)
                    _toastMessage.value = msg
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                val msg = t.message?.ifBlank { null } ?: "خطای غیرمنتظره در ذخیره مدارک"
                _archiveExportState.value = ArchiveExportUiState.Failed(msg)
                _toastMessage.value = msg
            }
        }
    }

    fun syncAllToLiveFolderNow(
        context: Context,
        useDigitalStamp: Boolean = true
    ) {
        if (!isFinanceUser) return
        if (_archiveExportState.value is ArchiveExportUiState.Running) return
        val appContext = context.applicationContext
        val allCases = casesState.value.items()
        val allCourses = coursesState.value.items()
        val allClients = clientsState.value.items()
        val allStaff = staffState.value.items()
        val allServices = effectiveServicesState.value.items()
        val allEquipment = equipmentState.value.items()
        val allNcs = ncState.value.items()
        val allPettyCash = pettyCashState.value.items()
        val allJournals = journalsState.value.items()
        val allCheques = chequesState.value.items()
        val allSuppliers = suppliersState.value.items()
        val allPurchases = purchasesState.value.items()
        val allContracts = contractsState.value.items()
        val allStmtMap = allContractStatementsMapState.value
        val allSubStmtMap = allContractSubcontractStatementsMapState.value
        val allLetters = officeLettersState.value.items()
        val allLeaves = leaveRequestsState.value.items()
        val allPayroll = payrollRunsState.value.items()
        val allMinutes = meetingMinutesState.value.items()
        val allTasks = officeTasksState.value.items()

        viewModelScope.launch {
            _archiveExportState.value = ArchiveExportUiState.Running(
                FullArchiveProgress(0, maxOf(allCases.size, 1), "در حال همگام‌سازی فوری مدارک در پوشه خودکار...")
            )
            try {
                val photosMap = HashMap<String, List<CasePhoto>>()
                val plansMap = HashMap<String, List<CaseProjectPlan>>()
                allCases.forEachIndexed { idx, cs ->
                    _archiveExportState.value = ArchiveExportUiState.Running(
                        FullArchiveProgress(
                            idx + 1,
                            maxOf(allCases.size, 1),
                            "گردآوری تصاویر پرونده ${cs.caseNo} (${idx + 1}/${allCases.size})..."
                        )
                    )
                    val photos = opsRepo.fetchCasePhotosOnce(wsId, cs.id, currentUserId)
                    if (photos.isNotEmpty()) photosMap[cs.id] = photos
                    val plans = opsRepo.fetchCaseProjectPlansOnce(wsId, cs.id, currentUserId)
                    if (plans.isNotEmpty()) plansMap[cs.id] = plans
                }
                val allLicenses = inspectionLicensesState.value.items().ifEmpty {
                    runCatching { opsRepo.fetchWorkspaceLicensesOnce(wsId, currentUserId) }.getOrDefault(emptyList())
                }
                val allSubMap = HashMap<String, List<SubcontractAgreement>>()
                val allLogsMap = HashMap<String, List<DailySiteLog>>()
                contractingRepo?.let { cRepo ->
                    allContracts.forEach { c ->
                        val subs = cRepo.fetchSubcontractsOnce(wsId, c.id, currentUserId)
                        if (subs.isNotEmpty()) allSubMap[c.id] = subs
                        val logs = cRepo.fetchDailyLogsOnce(wsId, c.id, currentUserId)
                        if (logs.isNotEmpty()) allLogsMap[c.id] = logs
                    }
                }
                val res = FullArchiveExporter.syncAllToLiveFolder(
                    context = appContext,
                    workspace = workspace,
                    clients = allClients,
                    staff = allStaff,
                    services = allServices,
                    equipment = allEquipment,
                    cases = allCases,
                    courses = allCourses,
                    nonConformities = allNcs,
                    pettyCash = allPettyCash,
                    journals = allJournals,
                    cheques = allCheques,
                    suppliers = allSuppliers,
                    purchases = allPurchases,
                    casePhotosMap = photosMap,
                    caseProjectPlansMap = plansMap,
                    workspaceLicenses = allLicenses,
                    useDigitalStamp = useDigitalStamp,
                    contracts = allContracts,
                    contractStatementsMap = allStmtMap,
                    subcontractsMap = allSubMap,
                    subcontractStatementsMap = allSubStmtMap,
                    dailyLogsMap = allLogsMap,
                    officeLetters = allLetters,
                    leaveRequests = allLeaves,
                    payrollRuns = allPayroll,
                    meetingMinutes = allMinutes,
                    officeTasks = allTasks,
                    onProgress = { prog -> _archiveExportState.value = ArchiveExportUiState.Running(prog) }
                )
                res.onSuccess { info ->
                    FullArchiveExporter.refreshPinnedLabel(appContext, workspace.name)
                    _archiveExportState.value = ArchiveExportUiState.Completed(info)
                    _liveArchiveStatus.value = LiveArchiveStatus(
                        lastSavedDest = info.destinationLabel,
                        lastError = if (info.failedFilesCount > 0) "${info.failedFilesCount} فایل ذخیره نشد." else "",
                        lastUpdatedAt = ShamsiCalendar.nowTimeStr()
                    )
                    _toastMessage.value = "همگام‌سازی فوری (${info.totalFilesWritten} فایل) در ${info.destinationLabel} انجام شد."
                }.onFailure { err ->
                    val msg = err.message?.ifBlank { null } ?: "خطا در همگام‌سازی با پوشه خودکار"
                    _archiveExportState.value = ArchiveExportUiState.Failed(msg)
                    _liveArchiveStatus.value = _liveArchiveStatus.value.copy(lastError = msg, lastUpdatedAt = ShamsiCalendar.nowTimeStr())
                    _toastMessage.value = msg
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                val msg = t.message?.ifBlank { null } ?: "خطا در همگام‌سازی پوشه خودکار"
                _archiveExportState.value = ArchiveExportUiState.Failed(msg)
                _liveArchiveStatus.value = _liveArchiveStatus.value.copy(lastError = msg, lastUpdatedAt = ShamsiCalendar.nowTimeStr())
                _toastMessage.value = msg
            }
        }
    }

    // ==================== CONTRACTING WORKFLOW ====================

    fun saveContract(contract: ContractProject, onSaved: (String) -> Unit = {}) {
        if (!canAccessContracting) {
            _toastMessage.value = "مدیریت پیمان‌ها فقط برای مدیر، حسابدار یا سرپرست پیمان مجاز است."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val resolvedCode = contract.contractCode.ifBlank { nextContractCode(contractsState.value.items()) }
            val res = repo.saveContract(wsId, workspace.memberUids, contract.copy(contractCode = resolvedCode))
            res.onSuccess { id ->
                _toastMessage.value = "پیمان $resolvedCode ذخیره شد."
                onSaved(id)
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteContract(contract: ContractProject, onDeleted: () -> Unit = {}) {
        if (!isAdmin) {
            _toastMessage.value = "حذف پیمان فقط برای مدیرعامل مجاز است."
            return
        }
        val stmts = allContractStatementsMapState.value[contract.id].orEmpty()
        val subStmts = allContractSubcontractStatementsMapState.value[contract.id].orEmpty()
        if (stmts.any { it.statusEnum() == StatementStatus.APPROVED } || subStmts.any { it.journalPosted }) {
            _toastMessage.value = "این پیمان دارای صورت‌وضعیت تأییدشده یا سند حسابداری است و قابل حذف نیست."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val res = repo.deleteContract(wsId, contract.id)
            res.onSuccess {
                _toastMessage.value = "پیمان ${contract.contractCode} حذف شد."
                onDeleted()
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun receiveContractPrepayment(
        contract: ContractProject,
        amount: Double,
        dateShamsi: String = effectiveDateShamsi(),
        refNo: String = ""
    ) {
        if (!canManageContractFinancials) {
            _toastMessage.value = "ثبت دریافت پیش‌پرداخت نیازمند دسترسی امور مالی پیمان‌ها است."
            return
        }
        if (amount <= 0.0) {
            _toastMessage.value = "مبلغ پیش‌پرداخت باید بیشتر از صفر باشد."
            return
        }
        if (workspace.lockDateShamsi.isNotBlank() && dateShamsi <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = dateShamsi,
                memo = "دریافت پیش‌پرداخت پیمان ${contract.contractCode} از ${contract.clientName}",
                costCenter = contract.costCenterEnum(),
                lines = buildPrepaymentReceiptJournalLines(contract, amount),
                refNo = refNo.ifBlank { contract.contractCode },
                contractId = contract.id,
                contractCode = contract.contractCode
            )
            if (jRes.isFailure) {
                _toastMessage.value = jRes.exceptionOrNull()?.toPersianFirestoreMessage()
                return@launch
            }
            val updated = contract.copy(prepaymentReceived = contract.prepaymentReceived + amount)
            val cRes = repo.saveContract(wsId, workspace.memberUids, updated)
            cRes.onSuccess { _toastMessage.value = "پیش‌پرداخت دریافت و سند حسابداری (بدهکار بانک / بستانکار پیش‌دریافت) صادر شد." }
            cRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveProgressStatement(
        contract: ContractProject,
        statement: ProgressStatement,
        submitToClient: Boolean = false,
        onSaved: (String) -> Unit = {}
    ) {
        if (!canAccessContracting) {
            _toastMessage.value = "ثبت صورت‌وضعیت مجاز نیست."
            return
        }
        if (statement.statusEnum() == StatementStatus.APPROVED && !canManageContractFinancials) {
            _toastMessage.value = "صورت‌وضعیت تأییدشده قابل ویرایش نیست."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val existing = allContractStatementsMapState.value[contract.id].orEmpty()
            val seqNo = if (statement.id.isBlank()) (existing.maxOfOrNull { it.statementNo } ?: 0) + 1 else statement.statementNo.coerceAtLeast(1)
            val newStatus = when {
                statement.statusEnum() == StatementStatus.APPROVED -> StatementStatus.APPROVED.name
                submitToClient -> StatementStatus.SUBMITTED.name
                else -> StatementStatus.DRAFT.name
            }
            val normalized = statement.copy(
                contractId = contract.id,
                contractCode = contract.contractCode,
                contractTitle = contract.title,
                clientId = contract.clientId,
                clientName = contract.clientName,
                statementNo = seqNo,
                statementCode = statement.statementCode.ifBlank { "${contract.contractCode}-PS-$seqNo" },
                boqCoefficient = contract.boqCoefficient,
                vatPercent = contract.effectiveVatPercent(),
                status = newStatus
            )
            val res = repo.saveStatement(wsId, workspace.memberUids, normalized)
            res.onSuccess { id ->
                _toastMessage.value = if (submitToClient) "صورت‌وضعیت ${normalized.statementCode} به کارفرما ارسال شد." else "پیش‌نویس صورت‌وضعیت ${normalized.statementCode} ذخیره شد."
                onSaved(id)
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun approveProgressStatement(
        contract: ContractProject,
        statement: ProgressStatement,
        approvalDateShamsi: String = effectiveDateShamsi(),
        onApproved: (ProgressStatement) -> Unit = {}
    ) {
        if (!canManageContractFinancials) {
            _toastMessage.value = "تأیید نهایی صورت‌وضعیت و صدور سند نیازمند دسترسی امور مالی پیمان‌ها است."
            return
        }
        if (statement.statusEnum() == StatementStatus.APPROVED) {
            _toastMessage.value = "این صورت‌وضعیت قبلاً تأیید شده است."
            return
        }
        if (workspace.lockDateShamsi.isNotBlank() && approvalDateShamsi <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val lines = buildStatementApprovalJournalLines(statement)
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = approvalDateShamsi,
                memo = "تأیید صورت‌وضعیت ${statement.statementCode} پیمان ${contract.contractCode}",
                costCenter = contract.costCenterEnum(),
                lines = lines,
                refNo = statement.statementCode,
                contractId = contract.id,
                contractCode = contract.contractCode
            )
            if (jRes.isFailure) {
                _toastMessage.value = jRes.exceptionOrNull()?.toPersianFirestoreMessage()
                return@launch
            }
            val updated = statement.copy(
                status = StatementStatus.APPROVED.name,
                approvedByUid = currentUserId,
                approvedDateShamsi = approvalDateShamsi,
                journalPosted = true
            )
            val sRes = repo.saveStatement(wsId, workspace.memberUids, updated)
            sRes.onSuccess {
                launchLiveArchive { ctx -> archiveStatementPdf(ctx, contract, updated) }
                _toastMessage.value = "صورت‌وضعیت ${updated.statementCode} تأیید و سند درآمد/سپرده‌ها در دفتر روزنامه ثبت شد."
                onApproved(updated)
            }
            sRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    private fun archiveStatementPdf(ctx: Context, contract: ContractProject, statement: ProgressStatement): Result<String>? {
        val ws = workspace
        val client = clientsState.value.items().firstOrNull { it.id == contract.clientId }
        val tmpDir = File(ctx.cacheDir, "live_archive").apply { mkdirs() }
        val tmp = File(tmpDir, "ps_${statement.statementCode.replace("/", "-")}_${System.currentTimeMillis()}.pdf")
        return try {
            ErpPdfGenerator.exportProgressStatementPdf(
                context = ctx,
                workspace = ws,
                contract = contract,
                statement = statement,
                client = client,
                useDigitalStamp = true,
                silentOutputFile = tmp
            )
            if (tmp.exists() && tmp.length() > 0L) {
                FullArchiveExporter.saveLiveDocumentFile(
                    context = ctx,
                    workspaceName = ws.name,
                    relativeDirSegments = listOf(
                        FullArchiveExporter.DIR_CONTRACTING,
                        FullArchiveExporter.contractFolderName(contract),
                        FullArchiveExporter.DIR_CONTRACT_STATEMENTS
                    ),
                    fileName = FullArchiveExporter.statementFileName(statement),
                    mimeType = "application/pdf",
                    sourceFile = tmp
                )
            } else null
        } finally {
            runCatching { tmp.delete() }
        }
    }

    fun recordStatementPayment(
        contract: ContractProject,
        statement: ProgressStatement,
        amount: Double,
        method: String = "واریز بانکی",
        refNo: String = "",
        paymentDateShamsi: String = effectiveDateShamsi()
    ) {
        if (!canManageContractFinancials) {
            _toastMessage.value = "ثبت دریافت وجه صورت‌وضعیت نیازمند دسترسی امور مالی پیمان‌ها است."
            return
        }
        if (statement.statusEnum() != StatementStatus.APPROVED) {
            _toastMessage.value = "ابتدا صورت‌وضعیت باید تأیید نهایی شود."
            return
        }
        if (amount <= 0.0 || amount > statement.balanceDue() + 1.0) {
            _toastMessage.value = "مبلغ دریافتی معتبر نیست."
            return
        }
        if (workspace.lockDateShamsi.isNotBlank() && paymentDateShamsi <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = paymentDateShamsi,
                memo = "دریافت وجه صورت‌وضعیت ${statement.statementCode} (${contract.contractCode})",
                costCenter = contract.costCenterEnum(),
                lines = buildStatementPaymentJournalLines(statement, amount, method),
                refNo = refNo.ifBlank { statement.statementCode },
                contractId = contract.id,
                contractCode = contract.contractCode
            )
            if (jRes.isFailure) {
                _toastMessage.value = jRes.exceptionOrNull()?.toPersianFirestoreMessage()
                return@launch
            }
            val updated = statement.copy(
                paidAmount = statement.paidAmount + amount,
                payments = statement.payments + PaymentRecord(paymentDateShamsi, amount, method, refNo)
            )
            val sRes = repo.saveStatement(wsId, workspace.memberUids, updated)
            sRes.onSuccess {
                launchLiveArchive { ctx -> archiveStatementPdf(ctx, contract, updated) }
                _toastMessage.value = "دریافت وجه ثبت و حساب دریافتنی تسویه شد."
            }
            sRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun releasePerformanceRetention(
        contract: ContractProject,
        statement: ProgressStatement,
        releaseDateShamsi: String = effectiveDateShamsi()
    ) {
        if (!canManageContractFinancials) {
            _toastMessage.value = "آزادسازی سپرده نیازمند دسترسی امور مالی پیمان‌ها است."
            return
        }
        if (statement.statusEnum() != StatementStatus.APPROVED || statement.performanceRetentionReleased || statement.performanceRetention <= 0.0) {
            _toastMessage.value = "سپرده حسن انجام کار این صورت‌وضعیت قابل آزادسازی نیست."
            return
        }
        if (workspace.lockDateShamsi.isNotBlank() && releaseDateShamsi <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = releaseDateShamsi,
                memo = "آزادسازی سپرده حسن انجام کار صورت‌وضعیت ${statement.statementCode}",
                costCenter = contract.costCenterEnum(),
                lines = buildRetentionReleaseJournalLines(statement, isInsuranceRetention = false, amount = statement.performanceRetention),
                refNo = statement.statementCode,
                contractId = contract.id,
                contractCode = contract.contractCode
            )
            if (jRes.isFailure) {
                _toastMessage.value = jRes.exceptionOrNull()?.toPersianFirestoreMessage()
                return@launch
            }
            val updated = statement.copy(
                performanceRetentionReleased = true,
                performanceReleaseDateShamsi = releaseDateShamsi,
                performanceReleasedAmount = statement.performanceRetention
            )
            val sRes = repo.saveStatement(wsId, workspace.memberUids, updated)
            sRes.onSuccess { _toastMessage.value = "سپرده حسن انجام کار آزاد و در حساب بانک (بستانکار حساب ۱۲۵۰) ثبت شد." }
            sRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun releaseInsuranceRetention(
        contract: ContractProject,
        statement: ProgressStatement,
        clearanceNo: String,
        releaseDateShamsi: String = effectiveDateShamsi()
    ) {
        if (!canManageContractFinancials) {
            _toastMessage.value = "آزادسازی سپرده بیمه نیازمند دسترسی امور مالی پیمان‌ها است."
            return
        }
        if (clearanceNo.isBlank()) {
            _toastMessage.value = "شماره مفاصاحساب بیمه تأمین اجتماعی برای آزادسازی سپرده ماده ۳۸ الزامی است."
            return
        }
        if (statement.statusEnum() != StatementStatus.APPROVED || statement.insuranceRetentionReleased || statement.insuranceRetention <= 0.0) {
            _toastMessage.value = "سپرده بیمه این صورت‌وضعیت قابل آزادسازی نیست."
            return
        }
        if (workspace.lockDateShamsi.isNotBlank() && releaseDateShamsi <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = releaseDateShamsi,
                memo = "آزادسازی سپرده بیمه ماده ۳۸ صورت‌وضعیت ${statement.statementCode} (مفاصاحساب ${clearanceNo.trim()})",
                costCenter = contract.costCenterEnum(),
                lines = buildRetentionReleaseJournalLines(
                    statement,
                    isInsuranceRetention = true,
                    amount = statement.insuranceRetention,
                    clearanceNo = clearanceNo.trim()
                ),
                refNo = clearanceNo.trim(),
                contractId = contract.id,
                contractCode = contract.contractCode
            )
            if (jRes.isFailure) {
                _toastMessage.value = jRes.exceptionOrNull()?.toPersianFirestoreMessage()
                return@launch
            }
            val updated = statement.copy(
                insuranceRetentionReleased = true,
                insuranceReleaseDateShamsi = releaseDateShamsi,
                insuranceClearanceNo = clearanceNo.trim(),
                insuranceReleasedAmount = statement.insuranceRetention
            )
            val sRes = repo.saveStatement(wsId, workspace.memberUids, updated)
            sRes.onSuccess { _toastMessage.value = "سپرده بیمه ماده ۳۸ آزاد و سند حسابداری (بدهکار بانک / بستانکار ۱۲۶۰) ثبت شد." }
            sRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveSubcontract(sub: SubcontractAgreement, onSaved: (String) -> Unit = {}) {
        if (!canAccessContracting) return
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val res = repo.saveSubcontract(wsId, workspace.memberUids, sub)
            res.onSuccess {
                _toastMessage.value = "قرارداد پیمانکار جزء ذخیره شد."
                onSaved(it)
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun recordSubcontractStatement(
        contract: ContractProject,
        sub: SubcontractAgreement,
        dateShamsi: String,
        description: String,
        grossAmount: Double,
        retentionAmount: Double,
        otherDeductions: Double
    ) {
        if (!canManageContractFinancials) {
            _toastMessage.value = "ثبت صورت‌وضعیت پیمانکار جزء نیازمند دسترسی امور مالی پیمان‌ها است."
            return
        }
        if (grossAmount <= 0.0) {
            _toastMessage.value = "مبلغ ناخالص کارکرد باید بیشتر از صفر باشد."
            return
        }
        if (workspace.lockDateShamsi.isNotBlank() && dateShamsi <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val existing = allContractSubcontractStatementsMapState.value[contract.id].orEmpty()
                .filter { it.subcontractId == sub.id }
            val nextNo = (existing.maxOfOrNull { it.statementNo } ?: 0) + 1
            val net = (grossAmount - retentionAmount - otherDeductions).coerceAtLeast(0.0)
            val stmt = SubcontractStatement(
                contractId = contract.id,
                contractCode = contract.contractCode,
                subcontractId = sub.id,
                supplierId = sub.supplierId,
                supplierName = sub.supplierName,
                statementNo = nextNo,
                dateShamsi = dateShamsi,
                description = description.ifBlank { "صورت‌وضعیت شماره $nextNo - ${sub.scopeTitle}" },
                grossAmount = grossAmount,
                retentionAmount = retentionAmount,
                otherDeductions = otherDeductions,
                netPayable = net,
                journalPosted = true
            )
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = dateShamsi,
                memo = "صورت‌وضعیت #$nextNo پیمانکار جزء ${sub.supplierName} (${contract.contractCode})",
                costCenter = contract.costCenterEnum(),
                lines = buildSubcontractStatementJournalLines(stmt),
                refNo = "${sub.subcontractCode}-$nextNo",
                supplierId = sub.supplierId,
                contractId = contract.id,
                contractCode = contract.contractCode
            )
            if (jRes.isFailure) {
                _toastMessage.value = jRes.exceptionOrNull()?.toPersianFirestoreMessage()
                return@launch
            }
            val res = repo.saveSubcontractStatement(wsId, workspace.memberUids, stmt)
            res.onSuccess { _toastMessage.value = "صورت‌وضعیت پیمانکار جزء ثبت و در بهای تمام‌شده پیمانکاران جزء (۵۱۵۰) منظور شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun paySubcontractStatement(
        contract: ContractProject,
        stmt: SubcontractStatement,
        amount: Double,
        method: String = "واریز بانکی",
        refNo: String = "",
        dateShamsi: String = effectiveDateShamsi()
    ) {
        if (!canManageContractFinancials) {
            _toastMessage.value = "پرداخت به پیمانکار جزء نیازمند دسترسی امور مالی پیمان‌ها است."
            return
        }
        if (amount <= 0.0 || amount > stmt.balanceDue() + 1.0) {
            _toastMessage.value = "مبلغ پرداختی معتبر نیست."
            return
        }
        if (workspace.lockDateShamsi.isNotBlank() && dateShamsi <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = dateShamsi,
                memo = "پرداخت به پیمانکار جزء ${stmt.supplierName} بابت #${stmt.statementNo}",
                costCenter = contract.costCenterEnum(),
                lines = buildSubcontractPaymentJournalLines(stmt, amount),
                refNo = refNo,
                supplierId = stmt.supplierId,
                contractId = contract.id,
                contractCode = contract.contractCode
            )
            if (jRes.isFailure) {
                _toastMessage.value = jRes.exceptionOrNull()?.toPersianFirestoreMessage()
                return@launch
            }
            val updated = stmt.copy(
                paidAmount = stmt.paidAmount + amount,
                payments = stmt.payments + PaymentRecord(dateShamsi, amount, method, refNo)
            )
            val res = repo.saveSubcontractStatement(wsId, workspace.memberUids, updated)
            res.onSuccess { _toastMessage.value = "پرداخت به پیمانکار جزء ثبت و سند تسویه حساب ۲۲۵۰ صادر شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveDailySiteLog(log: DailySiteLog, onSaved: (String) -> Unit = {}) {
        if (!canAccessContracting && !canEditCaseFieldInspection) return
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val res = repo.saveDailyLog(wsId, workspace.memberUids, log)
            res.onSuccess {
                _toastMessage.value = "گزارش روزانه کارگاه ثبت شد."
                onSaved(it)
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun escalateDailyLogToNc(
        contract: ContractProject,
        log: DailySiteLog,
        description: String,
        dueDateShamsi: String
    ) {
        if (!canAccessContracting && !canEditCaseFieldInspection) return
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val nc = NonConformity(
                caseId = contract.id,
                caseNo = contract.contractCode,
                clientName = contract.clientName,
                source = "کارگاه پیمان ${contract.contractCode} (${log.dateShamsi})",
                description = description.ifBlank { log.delaysAndObstacles.ifBlank { log.workSummary } },
                dueDateShamsi = dueDateShamsi.ifBlank { effectiveDateShamsi() },
                status = NcStatus.OPEN.name
            )
            val ncRes = opsRepo.createNonConformity(wsId, workspace.memberUids, nc)
            ncRes.onSuccess { ncId ->
                if (log.id.isNotBlank()) {
                    repo.saveDailyLog(wsId, workspace.memberUids, log.copy(ncId = ncId))
                }
                _toastMessage.value = "عدم انطباق کارگاهی ثبت و در کارتابل مدیریت NC درج شد."
            }
            ncRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun computeContractPnlFor(contract: ContractProject): ContractPnlSummary =
        contractPnlMapState.value[contract.id] ?: computeContractPnl(
            contract = contract,
            statements = allContractStatementsMapState.value[contract.id].orEmpty(),
            subcontractStatements = allContractSubcontractStatementsMapState.value[contract.id].orEmpty(),
            purchases = purchasesState.value.items(),
            payrollRuns = payrollRunsState.value.items(),
            journals = journalsState.value.items(),
            linkedCases = casesState.value.items(),
            linkedCourses = coursesState.value.items()
        )

    fun linkCaseToContract(caseItem: InspectionCase, contract: ContractProject?) {
        if (!canManageCaseFinance && !canManageContractFinancials) {
            _toastMessage.value = "تغییر وضعیت پیمان پرونده نیازمند دسترسی امور مالی بازرسی یا پیمان‌ها است."
            return
        }
        viewModelScope.launch {
            val fields = mutableMapOf<String, Any?>(
                "contractId" to (contract?.id.orEmpty()),
                "contractCode" to (contract?.contractCode.orEmpty()),
                "contractTitle" to (contract?.title.orEmpty())
            )
            if (contract != null && contract.costCenter.isNotBlank()) {
                fields["costCenter"] = contract.costCenter
            }
            val res = opsRepo.updateCaseFields(wsId, caseItem.id, fields)
            res.onSuccess {
                _toastMessage.value = if (contract != null) {
                    "پرونده ${caseItem.caseNo} به پیمان ${contract.contractCode} متصل شد."
                } else {
                    "اتصال پیمان از پرونده ${caseItem.caseNo} برداشته شد (حالت عادی)."
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun createContractFromCase(
        caseItem: InspectionCase,
        setadTenderNo: String = "",
        onCreated: (String) -> Unit = {}
    ) {
        if (!canManageCaseFinance && !canManageContractFinancials) {
            _toastMessage.value = "تبدیل پرونده به پیمان نیازمند دسترسی امور مالی بازرسی یا پیمان‌ها است."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val today = effectiveDateShamsi()
            val resolvedCode = nextContractCode(contractsState.value.items())
            val domain = if (caseItem.costCenterEnum() == CostCenter.TRAINING) {
                ContractServiceDomain.TRAINING
            } else {
                ContractServiceDomain.INSPECTION
            }
            val boq = caseItem.lineItems.mapIndexed { idx, li ->
                ContractBoqItem(
                    itemId = UUID.randomUUID().toString().take(8),
                    rowCode = "${idx + 1}",
                    description = li.description.ifBlank { caseItem.serviceName },
                    unit = li.unit.ifBlank { "دستگاه" },
                    quantity = li.qty.coerceAtLeast(1.0),
                    unitPrice = li.unitPrice.coerceAtLeast(0.0)
                )
            }
            val contract = ContractProject(
                contractCode = resolvedCode,
                title = "پیمان ${caseItem.serviceName} - ${caseItem.clientName}".take(200),
                clientId = caseItem.clientId,
                clientName = caseItem.clientName,
                subject = caseItem.description.ifBlank { caseItem.serviceName },
                projectAddress = caseItem.projectAddress,
                gpsCoords = caseItem.gpsCoords,
                managerId = caseItem.expertId,
                managerName = caseItem.expertName,
                contractType = ContractType.UNIT_PRICE_BOQ.name,
                signedDateShamsi = today,
                startDateShamsi = today,
                endDateShamsi = ShamsiCalendar.addMonthsShamsi(today, 12),
                status = ContractStatus.ACTIVE.name,
                initialAmount = caseItem.netAmount.coerceAtLeast(0.0),
                vatSubject = workspace.vatPercent > 0.0,
                vatPercent = workspace.vatPercent,
                boqItems = boq,
                serviceDomain = domain.name,
                costCenter = domain.defaultCostCenter.name,
                setadTenderNo = setadTenderNo.trim()
            )
            val res = repo.saveContract(wsId, workspace.memberUids, contract)
            res.onSuccess { cid ->
                opsRepo.updateCaseFields(
                    wsId,
                    caseItem.id,
                    mapOf(
                        "contractId" to cid,
                        "contractCode" to resolvedCode,
                        "contractTitle" to contract.title,
                        "costCenter" to contract.costCenter
                    )
                )
                _toastMessage.value = "پیمان $resolvedCode از پرونده ${caseItem.caseNo} ایجاد و متصل شد."
                onCreated(cid)
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun linkCourseToContract(course: TrainingCourse, contract: ContractProject?) {
        if (!canCreateOrManageCourses && !canManageContractFinancials) {
            _toastMessage.value = "تغییر وضعیت پیمان دوره نیازمند دسترسی مدیریت دوره‌ها یا پیمان‌ها است."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.updateCourseFields(
                wsId,
                course.id,
                mapOf(
                    "contractId" to (contract?.id.orEmpty()),
                    "contractCode" to (contract?.contractCode.orEmpty()),
                    "contractTitle" to (contract?.title.orEmpty())
                )
            )
            res.onSuccess {
                _toastMessage.value = if (contract != null) {
                    "دوره ${course.courseCode} به پیمان ${contract.contractCode} متصل شد."
                } else {
                    "اتصال پیمان از دوره ${course.courseCode} برداشته شد (حالت عادی)."
                }
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun createContractFromCourse(
        course: TrainingCourse,
        client: Client? = null,
        setadTenderNo: String = "",
        onCreated: (String) -> Unit = {}
    ) {
        if (!canCreateOrManageCourses && !canManageContractFinancials) {
            _toastMessage.value = "تبدیل دوره به پیمان نیازمند دسترسی مدیریت دوره‌ها یا پیمان‌ها است."
            return
        }
        val repo = contractingRepo ?: return
        viewModelScope.launch {
            val today = effectiveDateShamsi()
            val resolvedCode = nextContractCode(contractsState.value.items())
            val resolvedClientId = client?.id?.ifBlank { course.clientId } ?: course.clientId
            val resolvedClientName = client?.name?.ifBlank { course.clientName }
                ?: course.clientName.ifBlank { "کارفرمای دوره ${course.title}" }
            val contract = ContractProject(
                contractCode = resolvedCode,
                title = "پیمان آموزش ${course.title}".take(200),
                clientId = resolvedClientId,
                clientName = resolvedClientName,
                subject = "برگزاری دوره آموزشی ${course.title} (${course.courseCode})",
                projectAddress = course.location,
                managerId = course.instructorId,
                managerName = course.instructorName,
                contractType = ContractType.MAN_HOUR_HSE.name,
                signedDateShamsi = today,
                startDateShamsi = course.periodShamsi.ifBlank { today },
                endDateShamsi = ShamsiCalendar.addMonthsShamsi(today, 6),
                status = ContractStatus.ACTIVE.name,
                initialAmount = course.effectiveRevenue().coerceAtLeast(0.0),
                vatSubject = workspace.vatPercent > 0.0,
                vatPercent = workspace.vatPercent,
                serviceDomain = ContractServiceDomain.TRAINING.name,
                costCenter = CostCenter.TRAINING.name,
                setadTenderNo = setadTenderNo.trim()
            )
            val res = repo.saveContract(wsId, workspace.memberUids, contract)
            res.onSuccess { cid ->
                opsRepo.updateCourseFields(
                    wsId,
                    course.id,
                    mapOf(
                        "contractId" to cid,
                        "contractCode" to resolvedCode,
                        "contractTitle" to contract.title
                    )
                )
                _toastMessage.value = "پیمان آموزشی $resolvedCode از دوره ${course.courseCode} ایجاد و متصل شد."
                onCreated(cid)
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    // ==================== ADMIN OFFICE, SECRETARIAT, HR & PAYROLL ====================

    fun saveOfficeLetter(letter: OfficeLetter, onSaved: (String) -> Unit = {}) {
        if (!canManageLettersAndOfficeAssets) {
            _toastMessage.value = "ثبت مکاتبات دبیرخانه فقط برای مدیر، حسابدار یا مسئول امور اداری مجاز است."
            return
        }
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val autoNo = letter.letterNo.ifBlank {
                nextOfficeLetterNumber(officeLettersState.value.items(), letter.typeEnum())
            }
            val clean = letter.copy(
                letterNo = autoNo,
                dateShamsi = letter.dateShamsi.ifBlank { effectiveDateShamsi() }
            )
            val res = repo.saveLetter(wsId, workspace.memberUids, clean)
            res.onSuccess { id ->
                launchLiveArchive { ctx -> archiveOfficeLetterPdf(ctx, clean.copy(id = id)) }
                _toastMessage.value = "مکاتبه دبیرخانه با شماره $autoNo ثبت شد."
                onSaved(id)
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    private fun archiveOfficeLetterPdf(ctx: Context, letter: OfficeLetter): Result<String>? {
        val ws = workspace
        val tmpDir = File(ctx.cacheDir, "live_archive").apply { mkdirs() }
        val tmp = File(tmpDir, "ltr_${letter.letterNo.replace("/", "-")}_${System.currentTimeMillis()}.pdf")
        return try {
            ErpPdfGenerator.exportOfficialLetterPdf(ctx, ws, letter, true, silentOutputFile = tmp)
            if (tmp.exists() && tmp.length() > 0L) {
                FullArchiveExporter.saveLiveDocumentFile(
                    context = ctx,
                    workspaceName = ws.name,
                    relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_LETTERS),
                    fileName = FullArchiveExporter.officeLetterFileName(letter),
                    mimeType = "application/pdf",
                    sourceFile = tmp
                )
            } else null
        } finally {
            runCatching { tmp.delete() }
        }
    }

    fun deleteOfficeLetter(letter: OfficeLetter) {
        if (!isAdmin) return
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val res = repo.deleteLetter(wsId, letter.id)
            res.onSuccess { _toastMessage.value = "نامه دبیرخانه حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun submitLeaveRequest(req: LeaveMissionRequest) {
        if (!canSubmitLeaveRequests) return
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val clean = req.copy(
                staffUid = req.staffUid.ifBlank { currentUserId },
                status = LeaveApprovalStatus.PENDING.name
            )
            val res = repo.saveLeaveRequest(wsId, workspace.memberUids, clean)
            res.onSuccess { _toastMessage.value = "درخواست ${clean.typeEnum().labelFa} ثبت و به کارتابل مدیریت ارسال شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun reviewLeaveRequest(req: LeaveMissionRequest, approve: Boolean, note: String = "") {
        if (!canApproveLeaves) {
            _toastMessage.value = "تأیید یا رد مرخصی و مأموریت فقط برای مدیرعامل یا مسئول مجاز است."
            return
        }
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val myName = staffState.value.items().firstOrNull { it.uid == currentUserId }?.name
                ?: workspace.directorName.ifBlank { "مدیرعامل" }
            val updated = req.copy(
                status = if (approve) LeaveApprovalStatus.APPROVED.name else LeaveApprovalStatus.REJECTED.name,
                reviewedByUid = currentUserId,
                reviewedByName = myName,
                reviewNote = note
            )
            val res = repo.saveLeaveRequest(wsId, workspace.memberUids, updated)
            res.onSuccess { _toastMessage.value = if (approve) "درخواست تأیید شد." else "درخواست رد شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun remainingAnnualLeaveDays(staff: StaffMember): Double {
        val used = leaveRequestsState.value.items()
            .filter {
                it.statusEnum() == LeaveApprovalStatus.APPROVED &&
                    it.typeEnum() == LeaveMissionType.ANNUAL_LEAVE &&
                    (it.staffId == staff.id || (staff.uid.isNotBlank() && it.staffUid == staff.uid))
            }
            .sumOf { it.durationDays }
        return (staff.annualLeaveDays - used).coerceAtLeast(0.0)
    }

    fun buildInitialPayrollSlips(
        defaultCostCenter: CostCenter,
        defaultContract: ContractProject?,
        settleCommissions: Boolean
    ): List<PayrollSlip> {
        val allStaff = staffState.value.items().filter { it.active }
        val journals = journalsState.value.items()
        val finalizedRuns = payrollRunsState.value.items().filter { it.statusEnum() == PayrollStatus.FINALIZED }
        val activeLoans = staffLoansState.value.items().filter { !it.settled() }
        val cfg = fiscalConfig()
        return allStaff.map { s ->
            val accrued2100 = journals.filter { !it.voided && it.staffId == s.id }
                .sumOf { j -> j.lines.filter { it.accountCode == "2100" }.sumOf { it.credit - it.debit } }
            val settledPreviously = finalizedRuns.flatMap { it.slips }
                .filter { it.staffId == s.id }
                .sumOf { it.settledCommissionPay }
            val unpaidComm = (accrued2100 - settledPreviously).coerceAtLeast(0.0)

            val advance1500 = journals.filter { !it.voided && it.staffId == s.id }
                .sumOf { j -> j.lines.filter { it.accountCode == "1500" }.sumOf { it.debit - it.credit } }
            val deductedPreviously = finalizedRuns.flatMap { it.slips }
                .filter { it.staffId == s.id }
                .sumOf { it.advanceDeduction }
            val unpaidAdvance = (advance1500 - deductedPreviously).coerceAtLeast(0.0)

            val activeLoan = activeLoans.firstOrNull { it.staffId == s.id }
            computePayrollSlip(
                staff = s,
                workedDays = 30,
                commissionAndTeachingPay = unpaidComm,
                settleCommissions = settleCommissions,
                advanceDeduction = unpaidAdvance,
                costCenter = defaultCostCenter,
                contractId = defaultContract?.id.orEmpty(),
                contractCode = defaultContract?.contractCode.orEmpty(),
                loanInstallmentDeduction = activeLoan?.nextInstallmentAmount() ?: 0.0,
                loanId = activeLoan?.id.orEmpty(),
                fiscalConfig = cfg
            )
        }
    }

    fun savePayrollDraft(run: PayrollRun, onSaved: (String) -> Unit = {}) {
        if (!canManagePayroll) {
            _toastMessage.value = "محاسبه حقوق نیازمند دسترسی حقوق و دستمزد است."
            return
        }
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val res = repo.savePayrollRun(wsId, workspace.financeUids(), run)
            res.onSuccess {
                _toastMessage.value = "پیش‌نویس لیست حقوق ${run.periodLabel} ذخیره شد."
                onSaved(it)
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun finalizePayrollRun(
        run: PayrollRun,
        payDirectlyFromBank: Boolean,
        bankAccountId: String = "",
        bankAccountCode: String = "1100",
        onFinalized: (PayrollRun) -> Unit = {}
    ) {
        if (!canManagePayroll) {
            _toastMessage.value = "تأیید نهایی حقوق نیازمند دسترسی حقوق و دستمزد است."
            return
        }
        if (run.statusEnum() == PayrollStatus.FINALIZED) {
            _toastMessage.value = "این لیست حقوق قبلاً نهایی شده است."
            return
        }
        val issueDate = run.issueDateShamsi.ifBlank { effectiveDateShamsi() }
        if (workspace.lockDateShamsi.isNotBlank() && issueDate <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val effBankCode = bankAccountCode.ifBlank { "1100" }
            val lines = buildPayrollJournalLines(run, payDirectlyFromBank, effBankCode)
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = issueDate,
                memo = "سند حقوق و دستمزد پرسنل دوره ${run.periodLabel}",
                costCenter = run.costCenterEnum(),
                lines = lines,
                refNo = "PAY-${run.periodLabel}",
                contractId = run.defaultContractId,
                contractCode = run.defaultContractCode,
                bankAccountId = if (payDirectlyFromBank) bankAccountId else ""
            )
            if (jRes.isFailure) {
                _toastMessage.value = jRes.exceptionOrNull()?.toPersianFirestoreMessage()
                return@launch
            }
            val updated = run.copy(
                issueDateShamsi = issueDate,
                status = PayrollStatus.FINALIZED.name,
                bankDisbursed = payDirectlyFromBank,
                bankDisbursedDateShamsi = if (payDirectlyFromBank) issueDate else "",
                journalEntryId = jRes.getOrDefault("")
            )
            val pRes = repo.savePayrollRun(wsId, workspace.financeUids(), updated)
            pRes.onSuccess { id ->
                val savedRun = updated.copy(id = id)
                repo.markLoanInstallmentsPaid(wsId, workspace.financeUids(), savedRun.slips, staffLoansState.value.items())
                launchLiveArchive { ctx -> archivePayrollRunPdfs(ctx, savedRun) }
                _toastMessage.value = "لیست حقوق ${savedRun.periodLabel} نهایی شد و سند حسابداری در دفتر روزنامه ثبت گردید."
                onFinalized(savedRun)
            }
            pRes.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    private fun archivePayrollRunPdfs(ctx: Context, run: PayrollRun): Result<String>? {
        val ws = workspace
        val tmpDir = File(ctx.cacheDir, "live_archive").apply { mkdirs() }
        val tmpRun = File(tmpDir, "pay_${run.periodLabel.replace("/", "-")}_${System.currentTimeMillis()}.pdf")
        var lastRes: Result<String>? = null
        try {
            ErpPdfGenerator.exportPayrollRunSummaryPdf(ctx, ws, run, true, silentOutputFile = tmpRun)
            if (tmpRun.exists() && tmpRun.length() > 0L) {
                lastRes = FullArchiveExporter.saveLiveDocumentFile(
                    context = ctx,
                    workspaceName = ws.name,
                    relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_PAYROLL),
                    fileName = FullArchiveExporter.payrollRunFileName(run),
                    mimeType = "application/pdf",
                    sourceFile = tmpRun
                )
            }
        } finally {
            runCatching { tmpRun.delete() }
        }
        run.slips.forEach { slip ->
            val tmpSlip = File(tmpDir, "slip_${slip.staffId}_${System.currentTimeMillis()}.pdf")
            try {
                ErpPdfGenerator.exportPayrollSlipPdf(ctx, ws, run, slip, true, silentOutputFile = tmpSlip)
                if (tmpSlip.exists() && tmpSlip.length() > 0L) {
                    lastRes = FullArchiveExporter.saveLiveDocumentFile(
                        context = ctx,
                        workspaceName = ws.name,
                        relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_PAYROLL),
                        fileName = FullArchiveExporter.payrollSlipFileName(run, slip),
                        mimeType = "application/pdf",
                        sourceFile = tmpSlip
                    )
                }
            } finally {
                runCatching { tmpSlip.delete() }
            }
        }
        return lastRes
    }

    fun disbursePayrollRun(
        run: PayrollRun,
        dateShamsi: String = effectiveDateShamsi(),
        bankAccountId: String = "",
        bankAccountCode: String = "1100"
    ) {
        if (!canManagePayroll || run.statusEnum() != PayrollStatus.FINALIZED || run.bankDisbursed) return
        if (workspace.lockDateShamsi.isNotBlank() && dateShamsi <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val repo = adminOfficeRepo ?: return
        val lines = buildPayrollDisbursementJournalLines(run, bankAccountCode.ifBlank { "1100" })
        if (lines.isEmpty()) return
        viewModelScope.launch {
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = dateShamsi,
                memo = "پرداخت بانکی حقوق پرسنل دوره ${run.periodLabel}",
                costCenter = run.costCenterEnum(),
                lines = lines,
                refNo = "PAY-BANK-${run.periodLabel}",
                contractId = run.defaultContractId,
                contractCode = run.defaultContractCode,
                bankAccountId = bankAccountId
            )
            if (jRes.isFailure) {
                _toastMessage.value = jRes.exceptionOrNull()?.toPersianFirestoreMessage()
                return@launch
            }
            val updated = run.copy(bankDisbursed = true, bankDisbursedDateShamsi = dateShamsi)
            val res = repo.savePayrollRun(wsId, workspace.financeUids(), updated)
            res.onSuccess { _toastMessage.value = "پرداخت حقوق از بانک ثبت و حساب حقوق پرداختنی (۲۱۲۰) تسویه شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deletePayrollDraft(run: PayrollRun) {
        if (!isAdmin || run.statusEnum() == PayrollStatus.FINALIZED) return
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val res = repo.deletePayrollRun(wsId, run.id)
            res.onSuccess { _toastMessage.value = "پیش‌نویس لیست حقوق حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveMeetingMinutes(minutes: MeetingMinutes, onSaved: (String) -> Unit = {}) {
        if (!canManageLettersAndOfficeAssets) return
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val autoNo = minutes.minuteNo.ifBlank { nextMinuteNumber(meetingMinutesState.value.items()) }
            val clean = minutes.copy(
                minuteNo = autoNo,
                dateShamsi = minutes.dateShamsi.ifBlank { effectiveDateShamsi() }
            )
            val res = repo.saveMeetingMinutes(wsId, workspace.memberUids, clean)
            res.onSuccess { id ->
                launchLiveArchive { ctx -> archiveMeetingMinutesPdf(ctx, clean.copy(id = id)) }
                _toastMessage.value = "صورتجلسه $autoNo ذخیره شد."
                onSaved(id)
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    private fun archiveMeetingMinutesPdf(ctx: Context, minutes: MeetingMinutes): Result<String>? {
        val ws = workspace
        val tmpDir = File(ctx.cacheDir, "live_archive").apply { mkdirs() }
        val tmp = File(tmpDir, "mtg_${minutes.minuteNo.replace("/", "-")}_${System.currentTimeMillis()}.pdf")
        return try {
            ErpPdfGenerator.exportMeetingMinutesPdf(ctx, ws, minutes, true, silentOutputFile = tmp)
            if (tmp.exists() && tmp.length() > 0L) {
                FullArchiveExporter.saveLiveDocumentFile(
                    context = ctx,
                    workspaceName = ws.name,
                    relativeDirSegments = listOf(FullArchiveExporter.DIR_ADMIN_OFFICE, FullArchiveExporter.DIR_ADMIN_MINUTES),
                    fileName = FullArchiveExporter.meetingMinutesFileName(minutes),
                    mimeType = "application/pdf",
                    sourceFile = tmp
                )
            } else null
        } finally {
            runCatching { tmp.delete() }
        }
    }

    fun saveOfficeTask(task: OfficeTask, onSaved: (String) -> Unit = {}) {
        if (!canManageOfficeTasks) return
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val res = repo.saveOfficeTask(wsId, workspace.memberUids, task)
            res.onSuccess {
                _toastMessage.value = "وظیفه / پیگیری اداری ذخیره شد."
                onSaved(it)
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateOfficeTaskStatus(task: OfficeTask, newStatus: OfficeTaskStatus) {
        if (!canManageOfficeTasks && task.assigneeUid != currentUserId) return
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val res = repo.saveOfficeTask(wsId, workspace.memberUids, task.copy(status = newStatus.name))
            res.onSuccess { _toastMessage.value = "وضعیت وظیفه به «${newStatus.labelFa}» تغییر یافت." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    // ==================== FISCAL CONFIG, BANKS, FIXED ASSETS, LOANS & TAX EXPORTS ====================

    fun fiscalConfig(): FiscalYearConfig {
        val parsed = FiscalYearConfig.fromJson(workspace.fiscalConfigJson)
        return if (workspace.fiscalConfigJson.isBlank()) parsed.copy(vatPercent = workspace.vatPercent) else parsed
    }

    fun saveFiscalConfig(cfg: FiscalYearConfig) {
        if (!isAdmin && !canAccessAccounting && !canManagePayroll && !canManageServicesAndSettings) {
            _toastMessage.value = "ویرایش تنظیمات مالیاتی و بیمه نیازمند دسترسی مالی یا مدیریت است."
            return
        }
        viewModelScope.launch {
            val fields = if (isAdmin) {
                mapOf("fiscalConfigJson" to cfg.toJson(), "vatPercent" to cfg.vatPercent)
            } else {
                mapOf("fiscalConfigJson" to cfg.toJson())
            }
            val res = workspaceRepo.updateWorkspaceSettings(wsId, fields)
            res.onSuccess { _toastMessage.value = "پارامترهای قانونی سال ${cfg.fiscalYear} ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveBankAccount(account: BankAccount) {
        if (!canAccessAccounting) {
            _toastMessage.value = "مدیریت حساب‌های بانکی فقط برای حسابداری و مدیر مجاز است."
            return
        }
        viewModelScope.launch {
            val res = acctRepo.saveBankAccount(wsId, workspace.financeUids(), account)
            res.onSuccess { _toastMessage.value = "حساب بانکی / صندوق ${account.bankName} ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteBankAccount(accountId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = acctRepo.deleteBankAccount(wsId, accountId)
            res.onSuccess { _toastMessage.value = "حساب بانکی حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveFixedAsset(asset: FixedAsset) {
        if (!canAccessAccounting) {
            _toastMessage.value = "ثبت اموال و دارایی ثابت فقط برای حسابداری و مدیر مجاز است."
            return
        }
        viewModelScope.launch {
            val isNew = asset.id.isBlank()
            var journalNote = ""
            if (isNew && asset.purchaseCost > 0.0) {
                val date = asset.purchaseDateShamsi.ifBlank { effectiveDateShamsi() }
                if (workspace.lockDateShamsi.isBlank() || date > workspace.lockDateShamsi) {
                    val jRes = acctRepo.postJournalEntry(
                        wsId = wsId,
                        financeUids = workspace.financeUids(),
                        lockDateShamsi = workspace.lockDateShamsi,
                        entryNo = nextJournalNo(),
                        dateShamsi = date,
                        memo = "خرید دارایی ثابت: ${asset.name}",
                        costCenter = safeEnumOf(asset.costCenter, CostCenter.GENERAL),
                        lines = listOf(
                            JournalLine("1700", asset.purchaseCost, 0.0, asset.name),
                            JournalLine("1100", 0.0, asset.purchaseCost, "بابت خرید دارایی ثابت")
                        ),
                        refNo = asset.assetTag
                    )
                    if (jRes.isFailure) {
                        _toastMessage.value = "ثبت سند خرید دارایی ناموفق بود: ${jRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                        return@launch
                    }
                } else {
                    journalNote = " (به دلیل قفل بودن دوره مالی، سند خرید ثبت نشد)"
                }
            }
            val res = acctRepo.saveFixedAsset(wsId, workspace.financeUids(), asset)
            res.onSuccess { _toastMessage.value = "دارایی ثابت ${asset.name} ذخیره شد$journalNote." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteFixedAsset(assetId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = acctRepo.deleteFixedAsset(wsId, assetId)
            res.onSuccess { _toastMessage.value = "رکورد دارایی ثابت حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun postAnnualDepreciation(targetYear: Int, dateShamsi: String = effectiveDateShamsi()) {
        if (!canAccessAccounting) return
        if (workspace.lockDateShamsi.isNotBlank() && dateShamsi <= workspace.lockDateShamsi) {
            _toastMessage.value = "دوره مالی تا تاریخ ${workspace.lockDateShamsi} قفل است."
            return
        }
        val assets = fixedAssetsState.value.items()
        val lines = buildDepreciationJournalLines(assets, targetYear)
        if (lines.isEmpty()) {
            _toastMessage.value = "استهلاک ثبت‌نشده‌ای برای سال $targetYear وجود ندارد."
            return
        }
        viewModelScope.launch {
            val jRes = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = dateShamsi,
                memo = "سند استهلاک سالانه دارایی‌های ثابت سال $targetYear (ماده ۱۴۹)",
                costCenter = CostCenter.GENERAL,
                lines = lines,
                refNo = "DEP-$targetYear"
            )
            if (jRes.isSuccess) {
                assets.forEach { asset ->
                    val dep = computeAssetAnnualDepreciation(asset, targetYear)
                    if (dep > 0.0) {
                        acctRepo.saveFixedAsset(
                            wsId,
                            workspace.financeUids(),
                            asset.copy(
                                accumulatedDepreciation = asset.accumulatedDepreciation + dep,
                                lastDepreciationYear = targetYear
                            )
                        )
                    }
                }
                _toastMessage.value = "سند استهلاک سال $targetYear ثبت و مانده دارایی‌ها به‌روزرسانی شد."
            } else {
                _toastMessage.value = jRes.exceptionOrNull()?.toPersianFirestoreMessage()
            }
        }
    }

    fun saveStaffLoan(loan: StaffLoan, postGrantJournal: Boolean = true, bankAccountId: String = "", bankAccountCode: String = "1101") {
        if (!canManagePayroll && !canAccessAccounting) {
            _toastMessage.value = "ثبت وام پرسنلی نیازمند دسترسی حقوق یا حسابداری است."
            return
        }
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val isNew = loan.id.isBlank()
            var journalNote = ""
            if (isNew && postGrantJournal) {
                val date = loan.grantDateShamsi.ifBlank { effectiveDateShamsi() }
                if (workspace.lockDateShamsi.isBlank() || date > workspace.lockDateShamsi) {
                    val lines = buildStaffLoanGrantJournalLines(loan, bankAccountCode.ifBlank { "1101" })
                    if (lines.isNotEmpty()) {
                        val jRes = acctRepo.postJournalEntry(
                            wsId = wsId,
                            financeUids = workspace.financeUids(),
                            lockDateShamsi = workspace.lockDateShamsi,
                            entryNo = nextJournalNo(),
                            dateShamsi = date,
                            memo = "پرداخت وام پرسنلی به ${loan.staffName}",
                            costCenter = CostCenter.GENERAL,
                            lines = lines,
                            staffId = loan.staffId,
                            bankAccountId = bankAccountId
                        )
                        if (jRes.isFailure) {
                            _toastMessage.value = "ثبت سند پرداخت وام ناموفق بود: ${jRes.exceptionOrNull()?.toPersianFirestoreMessage()}"
                            return@launch
                        }
                    }
                } else {
                    journalNote = " (به دلیل قفل بودن دوره مالی، سند وام ثبت نشد)"
                }
            }
            val res = repo.saveStaffLoan(wsId, workspace.financeUids(), loan)
            res.onSuccess { _toastMessage.value = "وام پرسنلی ${loan.staffName} ثبت شد$journalNote." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun deleteStaffLoan(loanId: String) {
        if (!isAdmin) return
        val repo = adminOfficeRepo ?: return
        viewModelScope.launch {
            val res = repo.deleteStaffLoan(wsId, loanId)
            res.onSuccess { _toastMessage.value = "رکورد وام پرسنلی حذف شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateCaseMoadianFields(
        caseItem: InspectionCase,
        invoiceType: Int,
        subject: Int,
        settlement: Int,
        taxId: String,
        refTaxId: String
    ) {
        if (!canManageCaseFinance && !canAccessAccounting) {
            _toastMessage.value = "ویرایش مشخصات مودیان نیازمند دسترسی مالی است."
            return
        }
        viewModelScope.launch {
            val res = opsRepo.updateCaseFields(
                wsId,
                caseItem.id,
                mapOf(
                    "moadianInvoiceType" to invoiceType.coerceIn(1, 2),
                    "moadianSubject" to subject.coerceIn(1, 4),
                    "moadianSettlement" to settlement.coerceIn(1, 3),
                    "moadianTaxId" to taxId.trim(),
                    "moadianRefTaxId" to refTaxId.trim()
                )
            )
            res.onSuccess { _toastMessage.value = "اطلاعات سامانه مودیان پرونده ${caseItem.caseNo} ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun exportMoadianCsv(context: Context, yearFilter: Int?, quarterFilter: Int?) {
        val rows = buildMoadianInvoiceRows(
            cases = casesState.value.items(),
            courses = coursesState.value.items(),
            contracts = contractsState.value.items(),
            statementsByContract = allContractStatementsMapState.value,
            clients = clientsState.value.items(),
            services = servicesState.value.items(),
            fiscalConfig = fiscalConfig(),
            yearFilter = yearFilter,
            quarterFilter = quarterFilter
        )
        val tag = "${yearFilter ?: "all"}_Q${quarterFilter ?: "all"}"
        TaxComplianceExporter.exportMoadianIntermediaryCsv(context, workspace.name, rows, tag)
    }

    fun exportMoadianXlsx(context: Context, yearFilter: Int?, quarterFilter: Int?) {
        val rows = buildMoadianInvoiceRows(
            cases = casesState.value.items(),
            courses = coursesState.value.items(),
            contracts = contractsState.value.items(),
            statementsByContract = allContractStatementsMapState.value,
            clients = clientsState.value.items(),
            services = servicesState.value.items(),
            fiscalConfig = fiscalConfig(),
            yearFilter = yearFilter,
            quarterFilter = quarterFilter
        )
        val tag = "${yearFilter ?: "all"}_Q${quarterFilter ?: "all"}"
        TaxComplianceExporter.exportMoadianIntermediaryXlsx(context, workspace.name, rows, tag)
    }

    fun exportQuarterly169Csv(context: Context, summary: Quarterly169Summary) {
        TaxComplianceExporter.exportQuarterly169Csv(context, workspace.name, summary)
    }

    fun exportTaminSso(context: Context, run: PayrollRun) {
        TaxComplianceExporter.exportTaminSsoCsv(
            context = context,
            workspace = workspace,
            run = run,
            staffList = staffState.value.items(),
            contracts = contractsState.value.items(),
            fiscalConfig = fiscalConfig()
        )
    }

    fun exportSalaryTax(context: Context, run: PayrollRun) {
        TaxComplianceExporter.exportSalaryTaxCsv(
            context = context,
            workspaceName = workspace.name,
            run = run,
            staffList = staffState.value.items()
        )
    }

    fun exportTrialBalanceCsv(context: Context, rows: List<MultiColumnTrialBalanceRow>, periodTag: String) {
        TaxComplianceExporter.exportMultiColumnTrialBalanceCsv(context, workspace.name, rows, periodTag)
    }

    fun exportAnnualTaxDossierCsv(context: Context, summary: AnnualTaxDossierSummary) {
        TaxComplianceExporter.exportAnnualTaxDossierCsv(context, workspace.name, summary)
    }
}
