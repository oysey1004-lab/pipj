package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountingRepository
import com.example.data.DefaultTemplates
import com.example.data.OperationsRepository
import com.example.data.WorkspaceRepository
import com.example.model.CasePhoto
import com.example.model.ChequeDirection
import com.example.model.ChequeItem
import com.example.model.ChequeStatus
import com.example.model.Client
import com.example.model.CostCenter
import com.example.model.CourseAttendee
import com.example.model.CourseExpense
import com.example.model.CourseStatus
import com.example.model.EquipmentItem
import com.example.model.InspectionCase
import com.example.model.JournalEntry
import com.example.model.JournalLine
import com.example.model.LineItem
import com.example.model.NcLogItem
import com.example.model.NcStatus
import com.example.model.NonConformity
import com.example.model.PaymentRecord
import com.example.model.PettyCashTx
import com.example.model.PettyCashType
import com.example.model.PurchaseInvoice
import com.example.model.ServiceTemplate
import com.example.model.StaffMember
import com.example.model.Supplier
import com.example.model.TestResultItem
import com.example.model.TrainingCourse
import com.example.model.UserRole
import com.example.model.Workspace
import com.example.util.ShamsiCalendar
import com.example.util.toPersianFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.round

class MainAppViewModel(
    private val workspaceRepo: WorkspaceRepository,
    private val opsRepo: OperationsRepository,
    private val acctRepo: AccountingRepository,
    private val currentUserId: String,
    val workspace: Workspace
) : ViewModel() {

    private val wsId = workspace.id
    val userRole: UserRole = workspace.roleForUid(currentUserId)
    val isFinanceUser: Boolean = userRole == UserRole.ADMIN || userRole == UserRole.ACCOUNTANT
    val isAdmin: Boolean = userRole == UserRole.ADMIN

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun <T> Flow<List<T>>.asSafeState(label: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w("MainAppVM", "Error observing $label", root)
                emit(UiState.Error(root.toPersianFirestoreMessage()))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val clientsState: StateFlow<UiState<List<Client>>> =
        opsRepo.observeClients(wsId, currentUserId).asSafeState("clients")

    val staffState: StateFlow<UiState<List<StaffMember>>> =
        opsRepo.observeStaff(wsId, currentUserId).asSafeState("staff")

    val servicesState: StateFlow<UiState<List<ServiceTemplate>>> =
        opsRepo.observeServices(wsId, currentUserId).asSafeState("services")

    val equipmentState: StateFlow<UiState<List<EquipmentItem>>> =
        opsRepo.observeEquipment(wsId, currentUserId).asSafeState("equipment")

    val casesState: StateFlow<UiState<List<InspectionCase>>> =
        opsRepo.observeCases(wsId, currentUserId).asSafeState("cases")

    val coursesState: StateFlow<UiState<List<TrainingCourse>>> =
        opsRepo.observeCourses(wsId, currentUserId).asSafeState("courses")

    val ncState: StateFlow<UiState<List<NonConformity>>> =
        opsRepo.observeNonConformities(wsId, currentUserId).asSafeState("nonConformities")

    val pettyCashState: StateFlow<UiState<List<PettyCashTx>>> =
        opsRepo.observePettyCash(wsId, currentUserId).asSafeState("pettyCash")

    // Finance streams strictly gated by role so Inspectors/Instructors never query finance collections
    val journalsState: StateFlow<UiState<List<JournalEntry>>> =
        if (isFinanceUser) acctRepo.observeJournalEntries(wsId, currentUserId).asSafeState("journals")
        else flowOf<List<JournalEntry>>(emptyList()).asSafeState("journals-disabled")

    val chequesState: StateFlow<UiState<List<ChequeItem>>> =
        if (isFinanceUser) acctRepo.observeCheques(wsId, currentUserId).asSafeState("cheques")
        else flowOf<List<ChequeItem>>(emptyList()).asSafeState("cheques-disabled")

    val suppliersState: StateFlow<UiState<List<Supplier>>> =
        if (isFinanceUser) acctRepo.observeSuppliers(wsId, currentUserId).asSafeState("suppliers")
        else flowOf<List<Supplier>>(emptyList()).asSafeState("suppliers-disabled")

    val purchasesState: StateFlow<UiState<List<PurchaseInvoice>>> =
        if (isFinanceUser) acctRepo.observePurchases(wsId, currentUserId).asSafeState("purchases")
        else flowOf<List<PurchaseInvoice>>(emptyList()).asSafeState("purchases-disabled")

    private fun <T> UiState<List<T>>.items(): List<T> = (this as? UiState.Success)?.data ?: emptyList()

    private fun nextJournalNo(): Int =
        (journalsState.value.items().maxOfOrNull { it.entryNo } ?: 0) + 1

    fun observeCasePhotos(caseId: String): Flow<List<CasePhoto>> =
        opsRepo.observeCasePhotos(wsId, caseId, currentUserId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }

    // ==================== CASES WORKFLOW ====================

    fun createNewCase(
        client: Client,
        service: ServiceTemplate,
        description: String,
        lineItems: List<LineItem>,
        discount: Double,
        applyVat: Boolean,
        expert: StaffMember?,
        equipmentId: String = "",
        equipTypeFilter: String = ""
    ) {
        viewModelScope.launch {
            val subTotal = lineItems.sumOf { it.qty * it.unitPrice }
            val net = (subTotal - discount).coerceAtLeast(0.0)
            val vat = if (applyVat) round(net * workspace.vatPercent / 100.0) else 0.0
            val year = ShamsiCalendar.currentShamsiYear()
            val seq = casesState.value.items().size + 101
            val caseNo = "P-$year-$seq"
            val initialTests = service.tests.map { t ->
                TestResultItem(
                    label = t.label,
                    unit = t.unit,
                    operator = t.operator,
                    limit = t.defaultLimit,
                    equipTypeFilter = t.equipTypeFilter
                )
            }
            val newCase = InspectionCase(
                caseNo = caseNo,
                clientId = client.id,
                clientName = client.name,
                serviceCode = service.code,
                serviceName = service.name,
                costCenter = service.category,
                stage = 0,
                dateShamsi = ShamsiCalendar.todayShamsi(),
                timeStr = ShamsiCalendar.nowTimeStr(),
                pfUntilShamsi = ShamsiCalendar.addDaysShamsi(ShamsiCalendar.todayShamsi(), 15),
                description = description,
                lineItems = lineItems,
                discount = discount,
                subTotal = subTotal,
                netAmount = net,
                vatAmount = vat,
                expertId = expert?.id.orEmpty(),
                expertUid = expert?.uid.orEmpty(),
                expertName = expert?.name.orEmpty(),
                equipTypeFilter = equipTypeFilter,
                equipmentId = equipmentId,
                testResults = initialTests
            )
            val res = opsRepo.createCase(wsId, workspace.memberUids, newCase)
            res.onSuccess { _toastMessage.value = "پرونده $caseNo با موفقیت ایجاد شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun confirmAndInvoiceCase(caseItem: InspectionCase) {
        if (!isFinanceUser) {
            _toastMessage.value = "صدور فاکتور قطعی فقط توسط مدیر یا حسابدار مجاز است."
            return
        }
        viewModelScope.launch {
            val today = ShamsiCalendar.todayShamsi()
            val due = ShamsiCalendar.addDaysShamsi(today, 30)
            val res = opsRepo.updateCaseFields(
                wsId,
                caseItem.id,
                mapOf(
                    "stage" to 1,
                    "invoiceDateShamsi" to today,
                    "invoiceDueShamsi" to due
                )
            )
            if (res.isSuccess) {
                val revAcc = if (caseItem.costCenterEnum() == CostCenter.TRAINING) "4200" else "4100"
                val lines = mutableListOf(
                    JournalLine("1200", caseItem.totalAmount(), 0.0, "بدهکار کارفرما: ${caseItem.clientName}"),
                    JournalLine(revAcc, 0.0, caseItem.netAmount, "درآمد ${caseItem.serviceName}")
                )
                if (caseItem.vatAmount > 0) {
                    lines += JournalLine("2300", 0.0, caseItem.vatAmount, "مالیات ارزش افزوده")
                }
                acctRepo.postJournalEntry(
                    wsId = wsId,
                    financeUids = workspace.financeUids(),
                    lockDateShamsi = workspace.lockDateShamsi,
                    entryNo = nextJournalNo(),
                    dateShamsi = today,
                    memo = "صدور فاکتور پرونده ${caseItem.caseNo} (${caseItem.clientName})",
                    costCenter = caseItem.costCenterEnum(),
                    lines = lines,
                    refNo = caseItem.caseNo
                )
                _toastMessage.value = "پرونده تأیید و سند فروش در دفتر روزنامه ثبت شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun recordCasePayment(caseItem: InspectionCase, amount: Double, method: String, refNo: String) {
        if (!isFinanceUser) {
            _toastMessage.value = "ثبت دریافت مالی فقط برای حسابدار یا مدیر مجاز است."
            return
        }
        if (amount <= 0) return
        viewModelScope.launch {
            val today = ShamsiCalendar.todayShamsi()
            val newPayments = caseItem.payments + PaymentRecord(today, amount, method, refNo)
            val newPaid = caseItem.paidAmount + amount
            val res = opsRepo.updateCaseFields(
                wsId,
                caseItem.id,
                mapOf(
                    "paidAmount" to newPaid,
                    "payments" to newPayments.map { it.toMap() }
                )
            )
            if (res.isSuccess) {
                acctRepo.postJournalEntry(
                    wsId = wsId,
                    financeUids = workspace.financeUids(),
                    lockDateShamsi = workspace.lockDateShamsi,
                    entryNo = nextJournalNo(),
                    dateShamsi = today,
                    memo = "دریافت وجه بابت پرونده ${caseItem.caseNo} ($method)",
                    costCenter = caseItem.costCenterEnum(),
                    lines = listOf(
                        JournalLine("1100", amount, 0.0, method),
                        JournalLine("1200", 0.0, amount, caseItem.clientName)
                    ),
                    refNo = refNo.ifBlank { caseItem.caseNo }
                )
                _toastMessage.value = "دریافت مبلغ ${ShamsiCalendar.formatRial(amount)} ثبت شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun assignInspectorAndDispatch(caseItem: InspectionCase, expert: StaffMember?, visitDate: String) {
        viewModelScope.launch {
            val fields = mutableMapOf<String, Any?>(
                "stage" to maxOf(caseItem.stage, 2),
                "visitDateShamsi" to visitDate.ifBlank { ShamsiCalendar.todayShamsi() }
            )
            if (isFinanceUser && expert != null) {
                fields["expertId"] = expert.id
                fields["expertUid"] = expert.uid
                fields["expertName"] = expert.name
            }
            val res = opsRepo.updateCaseFields(wsId, caseItem.id, fields)
            res.onSuccess { _toastMessage.value = "پرونده به مرحله اعزام و بازدید میدانی منتقل شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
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
        issueCertificate: Boolean
    ) {
        viewModelScope.launch {
            val hasTestFail = testResults.any { it.evaluate() == "مردود" }
            val hasCheckFail = checklistAnswers.values.any { it == "نامنطبق" }
            val resultStr = if (hasTestFail || hasCheckFail) "عدم انطباق / نیازمند اصلاح" else "تأیید و منطبق با استاندارد"
            val today = ShamsiCalendar.todayShamsi()
            var trackingCode = caseItem.trackingCode
            var validUntil = caseItem.validUntilShamsi
            var issuedDate = caseItem.issuedDateShamsi
            var targetStage = maxOf(caseItem.stage, 3)

            if (issueCertificate) {
                targetStage = 4
                issuedDate = today
                if (validUntil.isBlank()) validUntil = ShamsiCalendar.addMonthsShamsi(today, 12)
                if (trackingCode.isBlank()) {
                    trackingCode = workspaceRepo.allocateNextCertNumber(workspace).getOrNull()
                        ?: "${workspace.certPrefix}-${caseItem.caseNo}"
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
                "testResults" to testResults.map { it.toMap() },
                "checklistAnswers" to checklistAnswers,
                "checklistNotes" to checklistNotes,
                "inspectorNote" to inspectorNote,
                "overallResult" to resultStr,
                "hoursWorked" to hoursWorked,
                "fieldExpenseAmount" to fieldExpense,
                "inspectorSignature" to inspectorSig,
                "clientSignature" to clientSig,
                "trackingCode" to trackingCode,
                "issuedDateShamsi" to issuedDate,
                "validUntilShamsi" to validUntil
            )

            // Auto-commission calculation (saved if finance user)
            val expert = staffState.value.items().firstOrNull { it.id == caseItem.expertId }
            val comm = DefaultTemplates.computeCommission(
                staff = expert,
                netAmount = caseItem.netAmount,
                fieldExpenses = fieldExpense,
                hoursWorked = hoursWorked,
                defaultCommPercent = workspace.defaultCommPercent
            )
            if (isFinanceUser) {
                updates["commissionAmount"] = comm
            }

            val res = opsRepo.updateCaseFields(wsId, caseItem.id, updates)
            if (res.isSuccess) {
                // Update client equipment history if linked
                if (equipmentId.isNotBlank()) {
                    val eq = equipmentState.value.items().firstOrNull { it.id == equipmentId }
                    if (eq != null) {
                        opsRepo.saveEquipment(
                            wsId,
                            workspace.memberUids,
                            eq.copy(lastInspectionDate = today, lastInspectionResult = resultStr)
                        )
                    }
                }

                // Auto-create NonConformity items for failed tests & non-compliant checklist items
                val existingNcs = ncState.value.items().filter { it.caseId == caseItem.id }
                val due = ShamsiCalendar.addDaysShamsi(today, 14)
                testResults.filter { it.evaluate() == "مردود" }.forEach { tr ->
                    if (existingNcs.none { it.source == tr.label }) {
                        opsRepo.createNonConformity(
                            wsId,
                            workspace.memberUids,
                            NonConformity(
                                caseId = caseItem.id,
                                caseNo = caseItem.caseNo,
                                clientName = caseItem.clientName,
                                equipmentId = equipmentId,
                                source = tr.label,
                                description = "مقدار ثبت‌شده (${tr.measured} ${tr.unit}) خارج از حد مجاز (${tr.operator} ${tr.limit}) است.",
                                dueDateShamsi = due,
                                status = NcStatus.OPEN.name,
                                logs = listOf(NcLogItem(today, caseItem.expertName.ifBlank { "بازرس" }, "ثبت خودکار هنگام بازرسی میدانی"))
                            )
                        )
                    }
                }
                checklistAnswers.filterValues { it == "نامنطبق" }.forEach { (key, _) ->
                    val src = "بند چک‌لیست $key"
                    if (existingNcs.none { it.source == src }) {
                        opsRepo.createNonConformity(
                            wsId,
                            workspace.memberUids,
                            NonConformity(
                                caseId = caseItem.id,
                                caseNo = caseItem.caseNo,
                                clientName = caseItem.clientName,
                                equipmentId = equipmentId,
                                source = src,
                                description = checklistNotes[key]?.ifBlank { "عدم انطباق ثبت‌شده در چک‌لیست" } ?: "عدم انطباق ثبت‌شده در چک‌لیست",
                                dueDateShamsi = due,
                                status = NcStatus.OPEN.name,
                                logs = listOf(NcLogItem(today, caseItem.expertName.ifBlank { "بازرس" }, "ثبت خودکار از چک‌لیست"))
                            )
                        )
                    }
                }

                // Post commission accrual when certificate issued & finance user
                if (issueCertificate && isFinanceUser && comm > 0 && caseItem.commissionAmount == 0.0) {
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
                            JournalLine("2100", 0.0, comm, caseItem.expertName.ifBlank { "کارشناس" })
                        ),
                        refNo = caseItem.caseNo,
                        staffId = caseItem.expertId
                    )
                }
                _toastMessage.value = if (issueCertificate) "گزارش نهایی و مدرک ($trackingCode) صادر شد." else "داده‌های میدانی ذخیره شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun addCasePhoto(caseId: String, itemKey: String, caption: String, gpsCoords: String, localPath: String, thumbBase64: String, capturedAt: String) {
        viewModelScope.launch {
            val res = opsRepo.addCasePhoto(
                wsId,
                workspace.memberUids,
                CasePhoto(
                    caseId = caseId,
                    itemKey = itemKey,
                    caption = caption,
                    gpsCoords = gpsCoords,
                    capturedAtShamsi = capturedAt,
                    localFilePath = localPath,
                    thumbnailBase64 = thumbBase64
                )
            )
            res.onSuccess { _toastMessage.value = "تصویر مستند با واترمارک تاریخ و GPS ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    // ==================== TRAINING COURSES ====================

    fun saveCourse(course: TrainingCourse) {
        viewModelScope.launch {
            val res = opsRepo.saveCourse(wsId, workspace.memberUids, course)
            res.onSuccess { _toastMessage.value = "اطلاعات دوره آموزشی ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun updateCourseAttendeesAndIssueCert(
        course: TrainingCourse,
        updatedAttendees: List<CourseAttendee>,
        issueForAttendeeId: String? = null
    ) {
        viewModelScope.launch {
            val finalList = updatedAttendees.toMutableList()
            if (issueForAttendeeId != null) {
                val idx = finalList.indexOfFirst { it.attendeeId == issueForAttendeeId }
                if (idx >= 0) {
                    val att = finalList[idx]
                    val absences = att.absenceCount(course.totalSessions)
                    if (absences > course.maxAbsences) {
                        _toastMessage.value = "صدور گواهینامه مجاز نیست: تعداد غیبت ($absences) بیش از سقف مجاز (${course.maxAbsences}) است."
                        return@launch
                    }
                    if (att.totalScore() < course.minPassingScore) {
                        _toastMessage.value = "صدور گواهینامه مجاز نیست: نمره کل (${att.totalScore()}) کمتر از حد نصاب (${course.minPassingScore}) است."
                        return@launch
                    }
                    if (course.requirePaymentForCert && !att.feePaid) {
                        _toastMessage.value = "صدور گواهینامه قفل است: شهریه این فراگیر هنوز تسویه نشده است."
                        return@launch
                    }
                    val certNo = att.certNo.ifBlank {
                        workspaceRepo.allocateNextCertNumber(workspace).getOrNull()
                            ?: "${workspace.certPrefix}-${course.courseCode}-${idx + 1}"
                    }
                    finalList[idx] = att.copy(
                        certNo = certNo,
                        issuedDateShamsi = ShamsiCalendar.todayShamsi()
                    )
                }
            }
            val res = opsRepo.updateCourseFields(
                wsId,
                course.id,
                mapOf("attendees" to finalList.map { it.toMap() })
            )
            res.onSuccess {
                if (issueForAttendeeId != null) _toastMessage.value = "گواهینامه فراگیر با شماره سریال یکتا صادر شد."
            }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun addCourseExpense(course: TrainingCourse, title: String, amount: Double) {
        if (!isFinanceUser) {
            _toastMessage.value = "ثبت هزینه دوره فقط برای مدیر یا حسابدار مجاز است."
            return
        }
        viewModelScope.launch {
            val today = ShamsiCalendar.todayShamsi()
            val newExpenses = course.courseExpenses + CourseExpense(title, amount, today)
            val res = opsRepo.updateCourseFields(
                wsId,
                course.id,
                mapOf("courseExpenses" to newExpenses.map { it.toMap() })
            )
            if (res.isSuccess) {
                acctRepo.postJournalEntry(
                    wsId = wsId,
                    financeUids = workspace.financeUids(),
                    lockDateShamsi = workspace.lockDateShamsi,
                    entryNo = nextJournalNo(),
                    dateShamsi = today,
                    memo = "هزینه دوره ${course.title}: $title",
                    costCenter = CostCenter.TRAINING,
                    lines = listOf(
                        JournalLine("5300", amount, 0.0, title),
                        JournalLine("1100", 0.0, amount, "پرداخت از بانک/صندوق")
                    ),
                    refNo = course.courseCode
                )
                _toastMessage.value = "هزینه دوره در سود و زیان دوره و دفتر کل ثبت شد."
            }
        }
    }

    // ==================== NON-CONFORMITIES, EQUIPMENT, CLIENTS, STAFF, SERVICES ====================

    fun updateNcStatus(nc: NonConformity, newStatus: NcStatus, fixNote: String, fixThumb: String = nc.fixPhotoThumb) {
        viewModelScope.launch {
            val today = ShamsiCalendar.todayShamsi()
            val newLogs = nc.logs + NcLogItem(today, "کاربر سیستم", "تغییر وضعیت به ${newStatus.labelFa}: $fixNote")
            val fields = mutableMapOf<String, Any?>(
                "status" to newStatus.name,
                "fixNote" to fixNote,
                "logs" to newLogs.map { it.toMap() }
            )
            if (fixThumb.isNotBlank()) fields["fixPhotoThumb"] = fixThumb
            val res = opsRepo.updateNonConformity(wsId, nc.id, fields)
            res.onSuccess { _toastMessage.value = "وضعیت عدم انطباق به‌روزرسانی شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveClient(client: Client) {
        viewModelScope.launch {
            val res = opsRepo.saveClient(wsId, workspace.memberUids, client)
            res.onSuccess { _toastMessage.value = "اطلاعات کارفرما ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveStaff(staff: StaffMember) {
        viewModelScope.launch {
            val res = opsRepo.saveStaff(wsId, workspace.memberUids, staff)
            res.onSuccess { _toastMessage.value = "اطلاعات پرسنل و نرخ کارمزد ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveServiceTemplate(svc: ServiceTemplate) {
        viewModelScope.launch {
            val res = opsRepo.saveServiceTemplate(wsId, workspace.memberUids, svc)
            res.onSuccess { _toastMessage.value = "خدمت و فرم چک‌لیست ذخیره شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun saveEquipment(item: EquipmentItem) {
        viewModelScope.launch {
            val res = opsRepo.saveEquipment(wsId, workspace.memberUids, item)
            res.onSuccess { _toastMessage.value = "تجهیز با شناسه QR ثبت شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    // ==================== PETTY CASH & ACCOUNTING ====================

    fun submitPettyCash(staff: StaffMember, txType: PettyCashType, amount: Double, description: String) {
        viewModelScope.launch {
            val autoApproved = isFinanceUser && txType != PettyCashType.EXPENSE
            val today = ShamsiCalendar.todayShamsi()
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
            if (res.isSuccess && autoApproved && isFinanceUser) {
                val lines = when (txType) {
                    PettyCashType.ADVANCE -> listOf(
                        JournalLine("1500", amount, 0.0, "تنخواه ${staff.name}"),
                        JournalLine("1100", 0.0, amount, "پرداخت از بانک")
                    )
                    PettyCashType.SETTLEMENT -> listOf(
                        JournalLine("1100", amount, 0.0, "عودت تنخواه ${staff.name}"),
                        JournalLine("1500", 0.0, amount, "تسویه تنخواه")
                    )
                    PettyCashType.EXPENSE -> emptyList()
                }
                if (lines.isNotEmpty()) {
                    acctRepo.postJournalEntry(
                        wsId, workspace.financeUids(), workspace.lockDateShamsi,
                        nextJournalNo(), today, "${txType.labelFa}: ${staff.name}", CostCenter.GENERAL, lines, staffId = staff.id
                    )
                }
            }
            res.onSuccess { _toastMessage.value = if (autoApproved) "تراکنش تنخواه ثبت و سند صادر شد." else "درخواست هزینه تنخواه برای تأیید مالی ارسال شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun approvePettyCashExpense(tx: PettyCashTx) {
        if (!isFinanceUser || tx.approved) return
        viewModelScope.launch {
            val res = opsRepo.updatePettyCashTx(wsId, tx.id, true)
            if (res.isSuccess) {
                acctRepo.postJournalEntry(
                    wsId, workspace.financeUids(), workspace.lockDateShamsi,
                    nextJournalNo(), tx.dateShamsi,
                    "تأیید هزینه تنخواه ${tx.staffName}: ${tx.description}",
                    CostCenter.INSPECTION,
                    listOf(
                        JournalLine("5500", tx.amount, 0.0, tx.description),
                        JournalLine("1500", 0.0, tx.amount, "کسر از تنخواه ${tx.staffName}")
                    ),
                    staffId = tx.staffId
                )
                _toastMessage.value = "هزینه تنخواه تأیید و سند حسابداری ثبت شد."
            }
        }
    }

    fun postManualJournal(memo: String, costCenter: CostCenter, debitAcc: String, creditAcc: String, amount: Double, dateShamsi: String) {
        viewModelScope.launch {
            val res = acctRepo.postJournalEntry(
                wsId = wsId,
                financeUids = workspace.financeUids(),
                lockDateShamsi = workspace.lockDateShamsi,
                entryNo = nextJournalNo(),
                dateShamsi = dateShamsi,
                memo = memo,
                costCenter = costCenter,
                lines = listOf(
                    JournalLine(debitAcc, amount, 0.0, memo),
                    JournalLine(creditAcc, 0.0, amount, memo)
                )
            )
            res.onSuccess { _toastMessage.value = "سند حسابداری در دفتر روزنامه ثبت شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun voidJournal(entry: JournalEntry) {
        viewModelScope.launch {
            val res = acctRepo.voidAndReverseJournal(
                wsId, workspace.financeUids(), workspace.lockDateShamsi, entry, nextJournalNo()
            )
            res.onSuccess { _toastMessage.value = "سند ابطال و سند برگشتی معکوس ثبت شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun createCheque(direction: ChequeDirection, chequeNo: String, partyName: String, amount: Double, dueDateShamsi: String) {
        viewModelScope.launch {
            val res = acctRepo.createCheque(
                wsId, workspace.financeUids(),
                ChequeItem(
                    direction = direction.name,
                    chequeNo = chequeNo,
                    partyName = partyName,
                    amount = amount,
                    dueDateShamsi = dueDateShamsi,
                    status = ChequeStatus.PENDING.name
                )
            )
            if (res.isSuccess) {
                val today = ShamsiCalendar.todayShamsi()
                val lines = if (direction == ChequeDirection.IN) {
                    listOf(
                        JournalLine("1300", amount, 0.0, "چک دریافتی $chequeNo"),
                        JournalLine("1200", 0.0, amount, partyName)
                    )
                } else {
                    listOf(
                        JournalLine("2200", amount, 0.0, partyName),
                        JournalLine("2500", 0.0, amount, "چک پرداختی $chequeNo")
                    )
                }
                acctRepo.postJournalEntry(
                    wsId, workspace.financeUids(), workspace.lockDateShamsi,
                    nextJournalNo(), today, "ثبت چک ${direction.labelFa} شماره $chequeNo", CostCenter.GENERAL, lines, refNo = chequeNo
                )
                _toastMessage.value = "چک ثبت و در حساب اسناد دریافتنی/پرداختنی منظور شد."
            } else {
                res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
            }
        }
    }

    fun changeChequeStatus(chq: ChequeItem, newStatus: ChequeStatus, endorsedTo: String = "") {
        viewModelScope.launch {
            val res = acctRepo.updateChequeStatus(wsId, chq.id, newStatus, endorsedTo)
            if (res.isSuccess) {
                val today = ShamsiCalendar.todayShamsi()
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
                if (lines.isNotEmpty()) {
                    acctRepo.postJournalEntry(
                        wsId, workspace.financeUids(), workspace.lockDateShamsi,
                        nextJournalNo(), today, "تغییر وضعیت چک ${chq.chequeNo} به ${newStatus.labelFa}",
                        CostCenter.GENERAL, lines, refNo = chq.chequeNo
                    )
                }
                _toastMessage.value = "وضعیت چک به «${newStatus.labelFa}» تغییر یافت."
            }
        }
    }

    fun saveSupplier(name: String, phone: String) {
        viewModelScope.launch {
            val res = acctRepo.saveSupplier(wsId, workspace.financeUids(), Supplier(name = name, phone = phone))
            res.onSuccess { _toastMessage.value = "تأمین‌کننده ثبت شد." }
            res.onFailure { _toastMessage.value = it.toPersianFirestoreMessage() }
        }
    }

    fun recordPurchase(supplier: Supplier, invoiceNo: String, accountCode: String, costCenter: CostCenter, amount: Double, vatAmount: Double, paidNow: Boolean) {
        viewModelScope.launch {
            val today = ShamsiCalendar.todayShamsi()
            val total = amount + vatAmount
            val res = acctRepo.createPurchase(
                wsId, workspace.financeUids(),
                PurchaseInvoice(
                    dateShamsi = today,
                    supplierId = supplier.id,
                    supplierName = supplier.name,
                    invoiceNo = invoiceNo,
                    accountCode = accountCode,
                    costCenter = costCenter.name,
                    amount = amount,
                    vatAmount = vatAmount,
                    paidAmount = if (paidNow) total else 0.0
                )
            )
            if (res.isSuccess) {
                val creditAcc = if (paidNow) "1100" else "2200"
                val lines = mutableListOf(
                    JournalLine(accountCode, amount, 0.0, "فاکتور خرید $invoiceNo"),
                    JournalLine(creditAcc, 0.0, total, supplier.name)
                )
                if (vatAmount > 0) lines += JournalLine("1400", vatAmount, 0.0, "مالیات ورودی خرید")
                acctRepo.postJournalEntry(
                    wsId, workspace.financeUids(), workspace.lockDateShamsi,
                    nextJournalNo(), today, "ثبت فاکتور خرید از ${supplier.name}", costCenter, lines,
                    refNo = invoiceNo, supplierId = supplier.id
                )
                _toastMessage.value = "فاکتور خرید و مالیات ورودی ثبت شد."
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
            tb.filter { it.nature == com.example.data.AccountNature.REVENUE && it.netBalance != 0.0 }.forEach {
                closingLines += JournalLine(it.code, it.netBalance, 0.0, "بستن حساب درآمد")
            }
            tb.filter { it.nature == com.example.data.AccountNature.EXPENSE && it.netBalance != 0.0 }.forEach {
                closingLines += JournalLine(it.code, 0.0, it.netBalance, "بستن حساب هزینه")
            }
            if (summary.netProfit >= 0) {
                closingLines += JournalLine("3300", 0.0, summary.netProfit, "انتقال سود خالص دوره به سود انباشته")
            } else {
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
}
