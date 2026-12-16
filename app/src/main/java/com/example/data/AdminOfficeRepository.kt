package com.example.data

import com.example.model.ErpLinkType
import com.example.model.LeaveApprovalStatus
import com.example.model.LeaveMissionRequest
import com.example.model.LeaveMissionType
import com.example.model.LetterPriority
import com.example.model.LetterStatus
import com.example.model.LetterType
import com.example.model.MeetingMinutes
import com.example.model.OfficeLetter
import com.example.model.OfficeTask
import com.example.model.OfficeTaskStatus
import com.example.model.PayrollRun
import com.example.model.PayrollSlip
import com.example.model.PayrollStatus
import com.example.model.StaffLoan
import com.example.model.TaskPriority
import com.example.model.safeEnumOf
import com.example.util.CloudSyncHelper
import com.example.util.CloudSyncTracker
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AdminOfficeRepository(
    private val db: FirebaseFirestore,
    private val syncTracker: CloudSyncTracker? = null
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("کاربر وارد حساب گوگل نشده است.")

    private fun wsRef(wsId: String) = db.collection("workspaces").document(wsId)

    private fun safeMemberUids(memberUids: List<String>, uid: String): List<String> =
        (memberUids + uid).filter { it.isNotBlank() }.distinct().take(100)

    private fun newDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private suspend fun <T> awaitWrite(task: Task<T>, timeoutMs: Long = 280L) =
        CloudSyncHelper.awaitFirestoreWrite(
            task = task,
            timeoutMs = timeoutMs,
            onQueuedOffline = { syncTracker?.reportQueuedOfflineWrite() },
            onSynced = { syncTracker?.reportServerWriteConfirmed() },
            onSyncError = { err -> syncTracker?.reportStreamError("write", err) }
        )

    private inline fun <reified T> observeMemberCollection(
        wsId: String,
        subCollection: String,
        uid: String
    ): Flow<List<T>> = flow {
        val path = "workspaces/$wsId/$subCollection"
        emitAll(
            wsRef(wsId).collection(subCollection)
                .whereArrayContains("memberUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    syncTracker?.reportSnapshot(subCollection, snap.metadata.isFromCache, snap.metadata.hasPendingWrites())
                    snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        syncTracker?.reportStreamError(subCollection, fsErr ?: error)
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private inline fun <reified T> observeFinanceCollection(
        wsId: String,
        subCollection: String,
        uid: String
    ): Flow<List<T>> = flow {
        val path = "workspaces/$wsId/$subCollection"
        emitAll(
            wsRef(wsId).collection(subCollection)
                .whereArrayContains("financeUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    syncTracker?.reportSnapshot(subCollection, snap.metadata.isFromCache, snap.metadata.hasPendingWrites())
                    snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        syncTracker?.reportStreamError(subCollection, fsErr ?: error)
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOfficeLetters(wsId: String, uid: String): Flow<List<OfficeLetter>> =
        observeMemberCollection(wsId, "officeLetters", uid)

    fun observeLeaveRequests(wsId: String, uid: String): Flow<List<LeaveMissionRequest>> =
        observeMemberCollection(wsId, "leaveRequests", uid)

    fun observePayrollRuns(wsId: String, uid: String): Flow<List<PayrollRun>> =
        observeFinanceCollection(wsId, "payrollRuns", uid)

    fun observeStaffLoans(wsId: String, uid: String): Flow<List<StaffLoan>> =
        observeFinanceCollection(wsId, "staffLoans", uid)

    fun observeMeetingMinutes(wsId: String, uid: String): Flow<List<MeetingMinutes>> =
        observeMemberCollection(wsId, "meetingMinutes", uid)

    fun observeOfficeTasks(wsId: String, uid: String): Flow<List<OfficeTask>> =
        observeMemberCollection(wsId, "officeTasks", uid)

    suspend fun saveLetter(
        wsId: String,
        memberUids: List<String>,
        letter: OfficeLetter
    ): Result<String> {
        val isCreate = letter.id.isBlank()
        val id = letter.id.ifBlank { newDocId("ltr") }
        val path = "workspaces/$wsId/officeLetters/$id"
        return try {
            val uid = requireUserId()
            require(letter.subject.isNotBlank() && letter.letterNo.isNotBlank()) {
                "شماره نامه و موضوع مکاتبه الزامی است."
            }
            val ref = wsRef(wsId).collection("officeLetters").document(id)
            val safeType = safeEnumOf(letter.letterType, LetterType.OUTGOING).name
            val safePriority = safeEnumOf(letter.priority, LetterPriority.NORMAL).name
            val safeStatus = safeEnumOf(letter.status, LetterStatus.DRAFT).name
            val safeLink = safeEnumOf(letter.linkType, ErpLinkType.NONE).name
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "letterType" to safeType,
                            "letterNo" to letter.letterNo.trim().take(60),
                            "dateShamsi" to letter.dateShamsi.take(20),
                            "subject" to letter.subject.trim().take(300),
                            "partyType" to letter.partyType.take(20),
                            "partyId" to letter.partyId.take(128),
                            "partyName" to letter.partyName.trim().take(200),
                            "attachmentsCount" to letter.attachmentsCount.coerceIn(0, 500),
                            "attachmentDesc" to letter.attachmentDesc.trim().take(300),
                            "priority" to safePriority,
                            "status" to safeStatus,
                            "assignedToStaffId" to letter.assignedToStaffId.take(128),
                            "assignedToUid" to letter.assignedToUid.take(128),
                            "assignedToName" to letter.assignedToName.take(160),
                            "referralNote" to letter.referralNote.trim().take(1000),
                            "linkType" to safeLink,
                            "linkedId" to letter.linkedId.take(128),
                            "linkedTitle" to letter.linkedTitle.take(200),
                            "bodyText" to letter.bodyText.take(8000),
                            "scanImageBase64" to letter.scanImageBase64.take(240000),
                            "includeCeoSignature" to letter.includeCeoSignature,
                            "includeStamp" to letter.includeStamp,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "letterType" to safeType,
                            "letterNo" to letter.letterNo.trim().take(60),
                            "dateShamsi" to letter.dateShamsi.take(20),
                            "subject" to letter.subject.trim().take(300),
                            "partyType" to letter.partyType.take(20),
                            "partyId" to letter.partyId.take(128),
                            "partyName" to letter.partyName.trim().take(200),
                            "attachmentsCount" to letter.attachmentsCount.coerceIn(0, 500),
                            "attachmentDesc" to letter.attachmentDesc.trim().take(300),
                            "priority" to safePriority,
                            "status" to safeStatus,
                            "assignedToStaffId" to letter.assignedToStaffId.take(128),
                            "assignedToUid" to letter.assignedToUid.take(128),
                            "assignedToName" to letter.assignedToName.take(160),
                            "referralNote" to letter.referralNote.trim().take(1000),
                            "linkType" to safeLink,
                            "linkedId" to letter.linkedId.take(128),
                            "linkedTitle" to letter.linkedTitle.take(200),
                            "bodyText" to letter.bodyText.take(8000),
                            "scanImageBase64" to letter.scanImageBase64.take(240000),
                            "includeCeoSignature" to letter.includeCeoSignature,
                            "includeStamp" to letter.includeStamp,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLetter(wsId: String, letterId: String): Result<Unit> {
        val path = "workspaces/$wsId/officeLetters/$letterId"
        return try {
            requireUserId()
            awaitWrite(wsRef(wsId).collection("officeLetters").document(letterId).delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLeaveRequest(
        wsId: String,
        memberUids: List<String>,
        req: LeaveMissionRequest
    ): Result<String> {
        val isCreate = req.id.isBlank()
        val id = req.id.ifBlank { newDocId("lv") }
        val path = "workspaces/$wsId/leaveRequests/$id"
        return try {
            val uid = requireUserId()
            require(req.staffName.isNotBlank() && req.startDateShamsi.isNotBlank()) {
                "نام همکار و تاریخ شروع الزامی است."
            }
            val ref = wsRef(wsId).collection("leaveRequests").document(id)
            val safeType = safeEnumOf(req.requestType, LeaveMissionType.ANNUAL_LEAVE).name
            val safeStatus = safeEnumOf(req.status, LeaveApprovalStatus.PENDING).name
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "staffId" to req.staffId.take(128),
                            "staffUid" to req.staffUid.ifBlank { uid }.take(128),
                            "staffName" to req.staffName.trim().take(160),
                            "requestType" to safeType,
                            "startDateShamsi" to req.startDateShamsi.take(20),
                            "endDateShamsi" to req.endDateShamsi.ifBlank { req.startDateShamsi }.take(20),
                            "durationDays" to req.durationDays.coerceAtLeast(0.0),
                            "durationHours" to req.durationHours.coerceAtLeast(0.0),
                            "reason" to req.reason.trim().take(1000),
                            "linkedContractId" to req.linkedContractId.take(128),
                            "linkedContractCode" to req.linkedContractCode.take(60),
                            "linkedCaseId" to req.linkedCaseId.take(128),
                            "status" to safeStatus,
                            "reviewedByUid" to req.reviewedByUid.take(128),
                            "reviewedByName" to req.reviewedByName.take(160),
                            "reviewNote" to req.reviewNote.trim().take(500),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "status" to safeStatus,
                            "reviewedByUid" to req.reviewedByUid.take(128),
                            "reviewedByName" to req.reviewedByName.take(160),
                            "reviewNote" to req.reviewNote.trim().take(500),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePayrollRun(
        wsId: String,
        financeUids: List<String>,
        run: PayrollRun
    ): Result<String> {
        val isCreate = run.id.isBlank()
        val id = run.id.ifBlank { newDocId("pay") }
        val path = "workspaces/$wsId/payrollRuns/$id"
        return try {
            val uid = requireUserId()
            require(run.slips.isNotEmpty()) { "حداقل یک فیش حقوقی برای ذخیره لیست حقوق الزامی است." }
            val ref = wsRef(wsId).collection("payrollRuns").document(id)
            val safeStatus = safeEnumOf(run.status, PayrollStatus.DRAFT).name
            val safeSlips = run.slips.take(100).map { it.toMap() }
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "financeUids" to financeUids.ifEmpty { listOf(uid) }.distinct().take(50),
                            "createdByUid" to uid,
                            "yearShamsi" to run.yearShamsi,
                            "monthShamsi" to run.monthShamsi.coerceIn(1, 12),
                            "periodLabel" to run.periodLabel.take(20),
                            "issueDateShamsi" to run.issueDateShamsi.take(20),
                            "defaultCostCenter" to run.defaultCostCenter,
                            "defaultContractId" to run.defaultContractId.take(128),
                            "defaultContractCode" to run.defaultContractCode.take(60),
                            "status" to safeStatus,
                            "settleCommissionsInPayroll" to run.settleCommissionsInPayroll,
                            "bankDisbursed" to run.bankDisbursed,
                            "bankDisbursedDateShamsi" to run.bankDisbursedDateShamsi.take(20),
                            "bankAccountId" to run.bankAccountId.take(128),
                            "slips" to safeSlips,
                            "journalEntryId" to run.journalEntryId.take(128),
                            "note" to run.note.trim().take(1000),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "issueDateShamsi" to run.issueDateShamsi.take(20),
                            "defaultCostCenter" to run.defaultCostCenter,
                            "defaultContractId" to run.defaultContractId.take(128),
                            "defaultContractCode" to run.defaultContractCode.take(60),
                            "status" to safeStatus,
                            "settleCommissionsInPayroll" to run.settleCommissionsInPayroll,
                            "bankDisbursed" to run.bankDisbursed,
                            "bankDisbursedDateShamsi" to run.bankDisbursedDateShamsi.take(20),
                            "bankAccountId" to run.bankAccountId.take(128),
                            "slips" to safeSlips,
                            "journalEntryId" to run.journalEntryId.take(128),
                            "note" to run.note.trim().take(1000),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePayrollRun(wsId: String, runId: String): Result<Unit> {
        val path = "workspaces/$wsId/payrollRuns/$runId"
        return try {
            requireUserId()
            awaitWrite(wsRef(wsId).collection("payrollRuns").document(runId).delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStaffLoan(
        wsId: String,
        financeUids: List<String>,
        loan: StaffLoan
    ): Result<String> {
        val isCreate = loan.id.isBlank()
        val id = loan.id.ifBlank { newDocId("lon") }
        val path = "workspaces/$wsId/staffLoans/$id"
        return try {
            val uid = requireUserId()
            require(loan.staffId.isNotBlank() && loan.principalAmount > 0.0) {
                "انتخاب همکار و مبلغ وام معتبر الزامی است."
            }
            val ref = wsRef(wsId).collection("staffLoans").document(id)
            val safeStatus = if (loan.remainingAmount <= 0.5 || loan.status.equals("SETTLED", true)) "SETTLED" else "ACTIVE"
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "financeUids" to financeUids.ifEmpty { listOf(uid) }.distinct().take(50),
                            "createdByUid" to uid,
                            "staffId" to loan.staffId.take(128),
                            "staffName" to loan.staffName.trim().take(160),
                            "grantDateShamsi" to loan.grantDateShamsi.take(20),
                            "principalAmount" to loan.principalAmount.coerceAtLeast(0.0),
                            "remainingAmount" to loan.remainingAmount.coerceAtLeast(0.0),
                            "installmentCount" to loan.installmentCount.coerceIn(1, 120),
                            "paidInstallments" to loan.paidInstallments.coerceIn(0, 120),
                            "monthlyInstallment" to loan.monthlyInstallment.coerceAtLeast(0.0),
                            "startPeriodLabel" to loan.startPeriodLabel.take(20),
                            "bankAccountId" to loan.bankAccountId.take(128),
                            "status" to safeStatus,
                            "note" to loan.note.trim().take(500),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "remainingAmount" to loan.remainingAmount.coerceAtLeast(0.0),
                            "installmentCount" to loan.installmentCount.coerceIn(1, 120),
                            "paidInstallments" to loan.paidInstallments.coerceIn(0, 120),
                            "monthlyInstallment" to loan.monthlyInstallment.coerceAtLeast(0.0),
                            "status" to safeStatus,
                            "note" to loan.note.trim().take(500),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markLoanInstallmentsPaid(
        wsId: String,
        financeUids: List<String>,
        slips: List<PayrollSlip>,
        currentLoans: List<StaffLoan>
    ) {
        val loanById = currentLoans.associateBy { it.id }
        slips.filter { it.loanId.isNotBlank() && it.loanInstallmentDeduction > 0.0 }.forEach { slip ->
            val loan = loanById[slip.loanId] ?: return@forEach
            val newRemain = (loan.remainingAmount - slip.loanInstallmentDeduction).coerceAtLeast(0.0)
            val newPaidCount = (loan.paidInstallments + 1).coerceAtMost(loan.installmentCount)
            val newStatus = if (newRemain <= 0.5) "SETTLED" else "ACTIVE"
            saveStaffLoan(
                wsId = wsId,
                financeUids = financeUids,
                loan = loan.copy(
                    remainingAmount = newRemain,
                    paidInstallments = newPaidCount,
                    status = newStatus
                )
            )
        }
    }

    suspend fun deleteStaffLoan(wsId: String, loanId: String): Result<Unit> {
        val path = "workspaces/$wsId/staffLoans/$loanId"
        return try {
            requireUserId()
            awaitWrite(wsRef(wsId).collection("staffLoans").document(loanId).delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMeetingMinutes(
        wsId: String,
        memberUids: List<String>,
        minutes: MeetingMinutes
    ): Result<String> {
        val isCreate = minutes.id.isBlank()
        val id = minutes.id.ifBlank { newDocId("mtg") }
        val path = "workspaces/$wsId/meetingMinutes/$id"
        return try {
            val uid = requireUserId()
            require(minutes.title.isNotBlank() && minutes.dateShamsi.isNotBlank()) {
                "عنوان جلسه و تاریخ برگزاری الزامی است."
            }
            val ref = wsRef(wsId).collection("meetingMinutes").document(id)
            val safeResolutions = minutes.resolutions.take(100).map { it.toMap() }
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "minuteNo" to minutes.minuteNo.trim().take(60),
                            "title" to minutes.title.trim().take(240),
                            "dateShamsi" to minutes.dateShamsi.take(20),
                            "timeStr" to minutes.timeStr.take(20),
                            "location" to minutes.location.trim().take(200),
                            "attendeesText" to minutes.attendeesText.trim().take(1000),
                            "agenda" to minutes.agenda.trim().take(2000),
                            "summaryNotes" to minutes.summaryNotes.trim().take(4000),
                            "resolutions" to safeResolutions,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "minuteNo" to minutes.minuteNo.trim().take(60),
                            "title" to minutes.title.trim().take(240),
                            "dateShamsi" to minutes.dateShamsi.take(20),
                            "timeStr" to minutes.timeStr.take(20),
                            "location" to minutes.location.trim().take(200),
                            "attendeesText" to minutes.attendeesText.trim().take(1000),
                            "agenda" to minutes.agenda.trim().take(2000),
                            "summaryNotes" to minutes.summaryNotes.trim().take(4000),
                            "resolutions" to safeResolutions,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOfficeTask(
        wsId: String,
        memberUids: List<String>,
        task: OfficeTask
    ): Result<String> {
        val isCreate = task.id.isBlank()
        val id = task.id.ifBlank { newDocId("tsk") }
        val path = "workspaces/$wsId/officeTasks/$id"
        return try {
            val uid = requireUserId()
            require(task.title.isNotBlank()) { "عنوان وظیفه اداری الزامی است." }
            val ref = wsRef(wsId).collection("officeTasks").document(id)
            val safePriority = safeEnumOf(task.priority, TaskPriority.MEDIUM).name
            val safeStatus = safeEnumOf(task.status, OfficeTaskStatus.TODO).name
            val safeLink = safeEnumOf(task.linkType, ErpLinkType.NONE).name
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "title" to task.title.trim().take(240),
                            "description" to task.description.trim().take(2000),
                            "priority" to safePriority,
                            "status" to safeStatus,
                            "assigneeId" to task.assigneeId.take(128),
                            "assigneeUid" to task.assigneeUid.take(128),
                            "assigneeName" to task.assigneeName.take(160),
                            "dueDateShamsi" to task.dueDateShamsi.take(20),
                            "linkType" to safeLink,
                            "linkedId" to task.linkedId.take(128),
                            "linkedTitle" to task.linkedTitle.take(200),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "title" to task.title.trim().take(240),
                            "description" to task.description.trim().take(2000),
                            "priority" to safePriority,
                            "status" to safeStatus,
                            "assigneeId" to task.assigneeId.take(128),
                            "assigneeUid" to task.assigneeUid.take(128),
                            "assigneeName" to task.assigneeName.take(160),
                            "dueDateShamsi" to task.dueDateShamsi.take(20),
                            "linkType" to safeLink,
                            "linkedId" to task.linkedId.take(128),
                            "linkedTitle" to task.linkedTitle.take(200),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAdminCollection(wsId: String, subCollection: String): Result<Int> {
        val path = "workspaces/$wsId/$subCollection"
        return try {
            val uid = requireUserId()
            val queryField = if (subCollection == "payrollRuns" || subCollection == "staffLoans") "financeUids" else "memberUids"
            val snap = wsRef(wsId).collection(subCollection)
                .whereArrayContains(queryField, uid)
                .get()
                .await()
            var count = 0
            for (chunk in snap.documents.chunked(400)) {
                val batch = db.batch()
                chunk.forEach {
                    batch.delete(it.reference)
                    count++
                }
                awaitWrite(batch.commit())
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
