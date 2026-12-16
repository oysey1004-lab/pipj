package com.example.data

import com.example.model.ContractProject
import com.example.model.ContractServiceDomain
import com.example.model.ContractStatus
import com.example.model.ContractType
import com.example.model.CostCenter
import com.example.model.DailySiteLog
import com.example.model.ProgressStatement
import com.example.model.StatementStatus
import com.example.model.SubcontractAgreement
import com.example.model.SubcontractStatement
import com.example.model.SubcontractStatus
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
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

class ContractingRepository(
    private val db: FirebaseFirestore,
    private val syncTracker: CloudSyncTracker? = null
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("کاربر وارد حساب گوگل نشده است.")

    private fun wsRef(wsId: String) = db.collection("workspaces").document(wsId)

    private fun contractRef(wsId: String, contractId: String) =
        wsRef(wsId).collection("contracts").document(contractId)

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

    private inline fun <reified T> observeCollection(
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

    private inline fun <reified T> observeContractSubcollection(
        wsId: String,
        contractId: String,
        subCollection: String,
        uid: String
    ): Flow<List<T>> = flow {
        val path = "workspaces/$wsId/contracts/$contractId/$subCollection"
        emitAll(
            contractRef(wsId, contractId).collection(subCollection)
                .whereArrayContains("memberUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    syncTracker?.reportSnapshot("contracts/$subCollection", snap.metadata.isFromCache, snap.metadata.hasPendingWrites())
                    snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        syncTracker?.reportStreamError("contracts/$subCollection", fsErr ?: error)
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeContracts(wsId: String, uid: String): Flow<List<ContractProject>> =
        observeCollection(wsId, "contracts", uid)

    fun observeStatements(wsId: String, contractId: String, uid: String): Flow<List<ProgressStatement>> =
        observeContractSubcollection(wsId, contractId, "statements", uid)

    fun observeSubcontracts(wsId: String, contractId: String, uid: String): Flow<List<SubcontractAgreement>> =
        observeContractSubcollection(wsId, contractId, "subcontracts", uid)

    fun observeSubcontractStatements(wsId: String, contractId: String, uid: String): Flow<List<SubcontractStatement>> =
        observeContractSubcollection(wsId, contractId, "subcontractStatements", uid)

    fun observeDailyLogs(wsId: String, contractId: String, uid: String): Flow<List<DailySiteLog>> =
        observeContractSubcollection(wsId, contractId, "dailyLogs", uid)

    suspend fun fetchSubcontractsOnce(wsId: String, contractId: String, uid: String): List<SubcontractAgreement> =
        try {
            val query = contractRef(wsId, contractId).collection("subcontracts")
                .whereArrayContains("memberUids", uid)
            val snap = withTimeoutOrNull(1_500L) { query.get().await() } ?: query.get(Source.CACHE).await()
            snap.toObjects(SubcontractAgreement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

    suspend fun fetchDailyLogsOnce(wsId: String, contractId: String, uid: String): List<DailySiteLog> =
        try {
            val query = contractRef(wsId, contractId).collection("dailyLogs")
                .whereArrayContains("memberUids", uid)
            val snap = withTimeoutOrNull(1_500L) { query.get().await() } ?: query.get(Source.CACHE).await()
            snap.toObjects(DailySiteLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

    suspend fun saveContract(
        wsId: String,
        memberUids: List<String>,
        contract: ContractProject
    ): Result<String> {
        val isCreate = contract.id.isBlank()
        val id = contract.id.ifBlank { newDocId("cnt") }
        val path = "workspaces/$wsId/contracts/$id"
        return try {
            val uid = requireUserId()
            require(contract.title.isNotBlank() && contract.contractCode.isNotBlank()) {
                "کد پیمان و عنوان قرارداد الزامی است."
            }
            val ref = contractRef(wsId, id)
            val safeBoq = contract.boqItems.take(200).map { it.toMap() }
            val safeAddenda = contract.addenda.take(100).map { it.toMap() }
            val safeGuarantees = contract.guarantees.take(50).map { it.toMap() }
            val safeType = safeEnumOf(contract.contractType, ContractType.UNIT_PRICE_BOQ).name
            val safeStatus = safeEnumOf(contract.status, ContractStatus.ACTIVE).name
            val safeDomain = safeEnumOf(contract.serviceDomain, ContractServiceDomain.CONTRACTING)
            val safeCostCenter = safeEnumOf(contract.costCenter, safeDomain.defaultCostCenter).name
            val cleanSetadNo = contract.setadTenderNo.trim().take(120)
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "contractCode" to contract.contractCode.trim().take(60),
                            "title" to contract.title.trim().take(240),
                            "clientId" to contract.clientId.take(128),
                            "clientName" to contract.clientName.trim().take(200),
                            "subject" to contract.subject.trim().take(1000),
                            "projectAddress" to contract.projectAddress.trim().take(500),
                            "gpsCoords" to contract.gpsCoords.take(80),
                            "managerId" to contract.managerId.take(128),
                            "managerName" to contract.managerName.trim().take(160),
                            "contractType" to safeType,
                            "serviceDomain" to safeDomain.name,
                            "costCenter" to safeCostCenter,
                            "setadTenderNo" to cleanSetadNo,
                            "signedDateShamsi" to contract.signedDateShamsi.take(20),
                            "startDateShamsi" to contract.startDateShamsi.take(20),
                            "endDateShamsi" to contract.endDateShamsi.take(20),
                            "status" to safeStatus,
                            "initialAmount" to contract.initialAmount.coerceAtLeast(0.0),
                            "boqCoefficient" to contract.boqCoefficient.coerceAtLeast(0.0),
                            "prepaymentPercent" to contract.prepaymentPercent.coerceIn(0.0, 100.0),
                            "prepaymentReceived" to contract.prepaymentReceived.coerceAtLeast(0.0),
                            "performanceRetentionPercent" to contract.performanceRetentionPercent.coerceIn(0.0, 100.0),
                            "insuranceRetentionPercent" to contract.insuranceRetentionPercent.coerceIn(0.0, 100.0),
                            "withholdingTaxPercent" to contract.withholdingTaxPercent.coerceIn(0.0, 100.0),
                            "vatSubject" to contract.vatSubject,
                            "vatPercent" to contract.vatPercent.coerceIn(0.0, 100.0),
                            "ssoWorkshopCode" to contract.ssoWorkshopCode.trim().take(60),
                            "ssoContractRowCode" to contract.ssoContractRowCode.trim().take(60),
                            "ssoCoefficient" to contract.ssoCoefficient.coerceIn(0.0, 100.0),
                            "boqItems" to safeBoq,
                            "addenda" to safeAddenda,
                            "guarantees" to safeGuarantees,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "contractCode" to contract.contractCode.trim().take(60),
                            "title" to contract.title.trim().take(240),
                            "clientId" to contract.clientId.take(128),
                            "clientName" to contract.clientName.trim().take(200),
                            "subject" to contract.subject.trim().take(1000),
                            "projectAddress" to contract.projectAddress.trim().take(500),
                            "gpsCoords" to contract.gpsCoords.take(80),
                            "managerId" to contract.managerId.take(128),
                            "managerName" to contract.managerName.trim().take(160),
                            "contractType" to safeType,
                            "serviceDomain" to safeDomain.name,
                            "costCenter" to safeCostCenter,
                            "setadTenderNo" to cleanSetadNo,
                            "signedDateShamsi" to contract.signedDateShamsi.take(20),
                            "startDateShamsi" to contract.startDateShamsi.take(20),
                            "endDateShamsi" to contract.endDateShamsi.take(20),
                            "status" to safeStatus,
                            "initialAmount" to contract.initialAmount.coerceAtLeast(0.0),
                            "boqCoefficient" to contract.boqCoefficient.coerceAtLeast(0.0),
                            "prepaymentPercent" to contract.prepaymentPercent.coerceIn(0.0, 100.0),
                            "prepaymentReceived" to contract.prepaymentReceived.coerceAtLeast(0.0),
                            "performanceRetentionPercent" to contract.performanceRetentionPercent.coerceIn(0.0, 100.0),
                            "insuranceRetentionPercent" to contract.insuranceRetentionPercent.coerceIn(0.0, 100.0),
                            "withholdingTaxPercent" to contract.withholdingTaxPercent.coerceIn(0.0, 100.0),
                            "vatSubject" to contract.vatSubject,
                            "vatPercent" to contract.vatPercent.coerceIn(0.0, 100.0),
                            "ssoWorkshopCode" to contract.ssoWorkshopCode.trim().take(60),
                            "ssoContractRowCode" to contract.ssoContractRowCode.trim().take(60),
                            "ssoCoefficient" to contract.ssoCoefficient.coerceIn(0.0, 100.0),
                            "boqItems" to safeBoq,
                            "addenda" to safeAddenda,
                            "guarantees" to safeGuarantees,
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

    suspend fun deleteContract(wsId: String, contractId: String): Result<Unit> {
        val path = "workspaces/$wsId/contracts/$contractId"
        return try {
            val uid = requireUserId()
            val cRef = contractRef(wsId, contractId)
            for (sub in listOf("statements", "subcontracts", "subcontractStatements", "dailyLogs")) {
                val q = cRef.collection(sub).whereArrayContains("memberUids", uid)
                val snap = withTimeoutOrNull(1_500L) { q.get().await() } ?: q.get(Source.CACHE).await()
                for (chunk in snap.documents.chunked(400)) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    awaitWrite(batch.commit())
                }
            }
            awaitWrite(cRef.delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStatement(
        wsId: String,
        memberUids: List<String>,
        statement: ProgressStatement
    ): Result<String> {
        val isCreate = statement.id.isBlank()
        val id = statement.id.ifBlank { newDocId("ps") }
        val path = "workspaces/$wsId/contracts/${statement.contractId}/statements/$id"
        return try {
            val uid = requireUserId()
            require(statement.contractId.isNotBlank()) { "شناسه پیمان الزامی است." }
            val ref = contractRef(wsId, statement.contractId).collection("statements").document(id)
            val safeLines = statement.boqLines.take(200).map { it.toMap() }
            val safePayments = statement.payments.take(100).map { it.toMap() }
            val safeStatus = safeEnumOf(statement.status, StatementStatus.DRAFT).name
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "contractId" to statement.contractId.take(128),
                            "contractCode" to statement.contractCode.take(60),
                            "contractTitle" to statement.contractTitle.take(240),
                            "clientId" to statement.clientId.take(128),
                            "clientName" to statement.clientName.take(200),
                            "statementNo" to statement.statementNo.coerceAtLeast(1),
                            "statementCode" to statement.statementCode.ifBlank { "PS-${statement.statementNo}" }.take(60),
                            "isFinal" to statement.isFinal,
                            "periodFromShamsi" to statement.periodFromShamsi.take(20),
                            "periodToShamsi" to statement.periodToShamsi.take(20),
                            "statementDateShamsi" to statement.statementDateShamsi.take(20),
                            "boqLines" to safeLines,
                            "boqCoefficient" to statement.boqCoefficient.coerceAtLeast(0.0),
                            "grossAmount" to statement.grossAmount.coerceAtLeast(0.0),
                            "prevCumulativeGross" to statement.prevCumulativeGross.coerceAtLeast(0.0),
                            "adjustmentAmount" to statement.adjustmentAmount,
                            "vatPercent" to statement.vatPercent.coerceIn(0.0, 100.0),
                            "vatAmount" to statement.vatAmount.coerceAtLeast(0.0),
                            "prepaymentDeduction" to statement.prepaymentDeduction.coerceAtLeast(0.0),
                            "performanceRetention" to statement.performanceRetention.coerceAtLeast(0.0),
                            "insuranceRetention" to statement.insuranceRetention.coerceAtLeast(0.0),
                            "taxDeduction" to statement.taxDeduction.coerceAtLeast(0.0),
                            "penaltyDeduction" to statement.penaltyDeduction.coerceAtLeast(0.0),
                            "netPayable" to statement.netPayable.coerceAtLeast(0.0),
                            "status" to safeStatus,
                            "approvedByUid" to statement.approvedByUid.take(128),
                            "approvedDateShamsi" to statement.approvedDateShamsi.take(20),
                            "journalPosted" to statement.journalPosted,
                            "paidAmount" to statement.paidAmount.coerceAtLeast(0.0),
                            "payments" to safePayments,
                            "performanceRetentionReleased" to statement.performanceRetentionReleased,
                            "performanceReleaseDateShamsi" to statement.performanceReleaseDateShamsi.take(20),
                            "performanceReleasedAmount" to statement.performanceReleasedAmount.coerceAtLeast(0.0),
                            "insuranceRetentionReleased" to statement.insuranceRetentionReleased,
                            "insuranceReleaseDateShamsi" to statement.insuranceReleaseDateShamsi.take(20),
                            "insuranceClearanceNo" to statement.insuranceClearanceNo.take(80),
                            "insuranceReleasedAmount" to statement.insuranceReleasedAmount.coerceAtLeast(0.0),
                            "note" to statement.note.take(1000),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "statementNo" to statement.statementNo.coerceAtLeast(1),
                            "statementCode" to statement.statementCode.ifBlank { "PS-${statement.statementNo}" }.take(60),
                            "isFinal" to statement.isFinal,
                            "periodFromShamsi" to statement.periodFromShamsi.take(20),
                            "periodToShamsi" to statement.periodToShamsi.take(20),
                            "statementDateShamsi" to statement.statementDateShamsi.take(20),
                            "boqLines" to safeLines,
                            "boqCoefficient" to statement.boqCoefficient.coerceAtLeast(0.0),
                            "grossAmount" to statement.grossAmount.coerceAtLeast(0.0),
                            "prevCumulativeGross" to statement.prevCumulativeGross.coerceAtLeast(0.0),
                            "adjustmentAmount" to statement.adjustmentAmount,
                            "vatPercent" to statement.vatPercent.coerceIn(0.0, 100.0),
                            "vatAmount" to statement.vatAmount.coerceAtLeast(0.0),
                            "prepaymentDeduction" to statement.prepaymentDeduction.coerceAtLeast(0.0),
                            "performanceRetention" to statement.performanceRetention.coerceAtLeast(0.0),
                            "insuranceRetention" to statement.insuranceRetention.coerceAtLeast(0.0),
                            "taxDeduction" to statement.taxDeduction.coerceAtLeast(0.0),
                            "penaltyDeduction" to statement.penaltyDeduction.coerceAtLeast(0.0),
                            "netPayable" to statement.netPayable.coerceAtLeast(0.0),
                            "status" to safeStatus,
                            "approvedByUid" to statement.approvedByUid.take(128),
                            "approvedDateShamsi" to statement.approvedDateShamsi.take(20),
                            "journalPosted" to statement.journalPosted,
                            "paidAmount" to statement.paidAmount.coerceAtLeast(0.0),
                            "payments" to safePayments,
                            "performanceRetentionReleased" to statement.performanceRetentionReleased,
                            "performanceReleaseDateShamsi" to statement.performanceReleaseDateShamsi.take(20),
                            "performanceReleasedAmount" to statement.performanceReleasedAmount.coerceAtLeast(0.0),
                            "insuranceRetentionReleased" to statement.insuranceRetentionReleased,
                            "insuranceReleaseDateShamsi" to statement.insuranceReleaseDateShamsi.take(20),
                            "insuranceClearanceNo" to statement.insuranceClearanceNo.take(80),
                            "insuranceReleasedAmount" to statement.insuranceReleasedAmount.coerceAtLeast(0.0),
                            "note" to statement.note.take(1000),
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

    suspend fun saveSubcontract(
        wsId: String,
        memberUids: List<String>,
        sub: SubcontractAgreement
    ): Result<String> {
        val isCreate = sub.id.isBlank()
        val id = sub.id.ifBlank { newDocId("sub") }
        val path = "workspaces/$wsId/contracts/${sub.contractId}/subcontracts/$id"
        return try {
            val uid = requireUserId()
            require(sub.contractId.isNotBlank() && sub.supplierId.isNotBlank() && sub.scopeTitle.isNotBlank()) {
                "انتخاب پیمان، پیمانکار جزء و موضوع قرارداد الزامی است."
            }
            val ref = contractRef(wsId, sub.contractId).collection("subcontracts").document(id)
            val safeStatus = safeEnumOf(sub.status, SubcontractStatus.ACTIVE).name
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "contractId" to sub.contractId.take(128),
                            "contractCode" to sub.contractCode.take(60),
                            "subcontractCode" to sub.subcontractCode.ifBlank { "SUB-$id" }.take(60),
                            "supplierId" to sub.supplierId.take(128),
                            "supplierName" to sub.supplierName.take(200),
                            "scopeTitle" to sub.scopeTitle.trim().take(240),
                            "totalAmount" to sub.totalAmount.coerceAtLeast(0.0),
                            "retentionPercent" to sub.retentionPercent.coerceIn(0.0, 100.0),
                            "insuranceRetentionPercent" to sub.insuranceRetentionPercent.coerceIn(0.0, 100.0),
                            "startDateShamsi" to sub.startDateShamsi.take(20),
                            "endDateShamsi" to sub.endDateShamsi.take(20),
                            "status" to safeStatus,
                            "note" to sub.note.take(1000),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "subcontractCode" to sub.subcontractCode.take(60),
                            "supplierId" to sub.supplierId.take(128),
                            "supplierName" to sub.supplierName.take(200),
                            "scopeTitle" to sub.scopeTitle.trim().take(240),
                            "totalAmount" to sub.totalAmount.coerceAtLeast(0.0),
                            "retentionPercent" to sub.retentionPercent.coerceIn(0.0, 100.0),
                            "insuranceRetentionPercent" to sub.insuranceRetentionPercent.coerceIn(0.0, 100.0),
                            "startDateShamsi" to sub.startDateShamsi.take(20),
                            "endDateShamsi" to sub.endDateShamsi.take(20),
                            "status" to safeStatus,
                            "note" to sub.note.take(1000),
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

    suspend fun saveSubcontractStatement(
        wsId: String,
        memberUids: List<String>,
        stmt: SubcontractStatement
    ): Result<String> {
        val isCreate = stmt.id.isBlank()
        val id = stmt.id.ifBlank { newDocId("sbs") }
        val path = "workspaces/$wsId/contracts/${stmt.contractId}/subcontractStatements/$id"
        return try {
            val uid = requireUserId()
            require(stmt.contractId.isNotBlank() && stmt.subcontractId.isNotBlank() && stmt.grossAmount > 0.0) {
                "مبلغ ناخالص صورت‌وضعیت پیمانکار جزء باید بیشتر از صفر باشد."
            }
            val ref = contractRef(wsId, stmt.contractId).collection("subcontractStatements").document(id)
            val safePayments = stmt.payments.take(100).map { it.toMap() }
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "contractId" to stmt.contractId.take(128),
                            "contractCode" to stmt.contractCode.take(60),
                            "subcontractId" to stmt.subcontractId.take(128),
                            "supplierId" to stmt.supplierId.take(128),
                            "supplierName" to stmt.supplierName.take(200),
                            "statementNo" to stmt.statementNo.coerceAtLeast(1),
                            "dateShamsi" to stmt.dateShamsi.take(20),
                            "description" to stmt.description.take(500),
                            "grossAmount" to stmt.grossAmount.coerceAtLeast(0.0),
                            "retentionAmount" to stmt.retentionAmount.coerceAtLeast(0.0),
                            "otherDeductions" to stmt.otherDeductions.coerceAtLeast(0.0),
                            "netPayable" to stmt.netPayable.coerceAtLeast(0.0),
                            "paidAmount" to stmt.paidAmount.coerceAtLeast(0.0),
                            "payments" to safePayments,
                            "journalPosted" to stmt.journalPosted,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "paidAmount" to stmt.paidAmount.coerceAtLeast(0.0),
                            "payments" to safePayments,
                            "journalPosted" to stmt.journalPosted,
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

    suspend fun saveDailyLog(
        wsId: String,
        memberUids: List<String>,
        log: DailySiteLog
    ): Result<String> {
        val isCreate = log.id.isBlank()
        val id = log.id.ifBlank { newDocId("dlog") }
        val path = "workspaces/$wsId/contracts/${log.contractId}/dailyLogs/$id"
        return try {
            val uid = requireUserId()
            require(log.contractId.isNotBlank() && log.dateShamsi.isNotBlank() && log.workSummary.isNotBlank()) {
                "تاریخ و شرح عملیات گزارش روزانه الزامی است."
            }
            val ref = contractRef(wsId, log.contractId).collection("dailyLogs").document(id)
            val safePhotos = log.photos.take(8).map {
                it.copy(thumbnailBase64 = it.thumbnailBase64.take(200000)).toMap()
            }
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "contractId" to log.contractId.take(128),
                            "contractCode" to log.contractCode.take(60),
                            "dateShamsi" to log.dateShamsi.take(20),
                            "supervisorId" to log.supervisorId.take(128),
                            "supervisorName" to log.supervisorName.take(160),
                            "weather" to log.weather.take(80),
                            "manpowerCount" to log.manpowerCount.coerceIn(0, 100000),
                            "activeEquipmentIds" to log.activeEquipmentIds.take(100),
                            "activeEquipmentNames" to log.activeEquipmentNames.take(100),
                            "workSummary" to log.workSummary.trim().take(2000),
                            "dailyProgressPercent" to log.dailyProgressPercent.coerceIn(0.0, 100.0),
                            "delaysAndObstacles" to log.delaysAndObstacles.trim().take(1000),
                            "ptwPermitsCount" to log.ptwPermitsCount.coerceIn(0, 1000),
                            "ptwNotes" to log.ptwNotes.trim().take(500),
                            "photos" to safePhotos,
                            "ncId" to log.ncId.take(128),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "weather" to log.weather.take(80),
                            "manpowerCount" to log.manpowerCount.coerceIn(0, 100000),
                            "activeEquipmentIds" to log.activeEquipmentIds.take(100),
                            "activeEquipmentNames" to log.activeEquipmentNames.take(100),
                            "workSummary" to log.workSummary.trim().take(2000),
                            "dailyProgressPercent" to log.dailyProgressPercent.coerceIn(0.0, 100.0),
                            "delaysAndObstacles" to log.delaysAndObstacles.trim().take(1000),
                            "ptwPermitsCount" to log.ptwPermitsCount.coerceIn(0, 1000),
                            "ptwNotes" to log.ptwNotes.trim().take(500),
                            "photos" to safePhotos,
                            "ncId" to log.ncId.take(128),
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

    suspend fun clearAllContracts(wsId: String): Result<Int> {
        val path = "workspaces/$wsId/contracts"
        return try {
            val uid = requireUserId()
            val cQuery = wsRef(wsId).collection("contracts").whereArrayContains("memberUids", uid)
            val snap = withTimeoutOrNull(1_500L) { cQuery.get().await() } ?: cQuery.get(Source.CACHE).await()
            var count = 0
            for (cDoc in snap.documents) {
                for (sub in listOf("statements", "subcontracts", "subcontractStatements", "dailyLogs")) {
                    val sQuery = cDoc.reference.collection(sub).whereArrayContains("memberUids", uid)
                    val subSnap = withTimeoutOrNull(1_500L) { sQuery.get().await() } ?: sQuery.get(Source.CACHE).await()
                    for (chunk in subSnap.documents.chunked(400)) {
                        val batch = db.batch()
                        chunk.forEach {
                            batch.delete(it.reference)
                            count++
                        }
                        awaitWrite(batch.commit())
                    }
                }
            }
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
