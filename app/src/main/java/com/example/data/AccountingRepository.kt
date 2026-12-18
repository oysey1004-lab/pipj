package com.example.data

import com.example.model.BankAccount
import com.example.model.ChequeItem
import com.example.model.ChequeStatus
import com.example.model.CostCenter
import com.example.model.FixedAsset
import com.example.model.JournalEntry
import com.example.model.JournalLine
import com.example.model.PurchaseInvoice
import com.example.model.Supplier
import com.example.model.TafziliParty
import com.example.model.TafziliPartyType
import com.example.util.CloudSyncHelper
import com.example.util.CloudSyncTracker
import com.example.util.OperationType
import com.example.util.ShamsiCalendar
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

data class TrialBalanceRow(
    val code: String,
    val name: String,
    val nature: AccountNature,
    val totalDebit: Double,
    val totalCredit: Double
) {
    val netBalance: Double
        get() = when (nature) {
            AccountNature.ASSET, AccountNature.EXPENSE -> totalDebit - totalCredit
            AccountNature.LIABILITY, AccountNature.EQUITY, AccountNature.REVENUE -> totalCredit - totalDebit
        }
}

data class FinancialSummary(
    val bankBalance: Double,
    val receivables: Double,
    val receivablesCheques: Double,
    val payables: Double,
    val staffPayable: Double,
    val vatPayable: Double,
    val totalRevenue: Double,
    val inspectionRevenue: Double,
    val trainingRevenue: Double,
    val contractingRevenue: Double = 0.0,
    val generalRevenue: Double = 0.0,
    val totalExpenses: Double,
    val inspectionExpenses: Double,
    val trainingExpenses: Double,
    val contractingExpenses: Double = 0.0,
    val generalExpenses: Double = 0.0,
    val performanceRetentionHeld: Double = 0.0,
    val insuranceRetentionHeld: Double = 0.0,
    val subcontractorPayables: Double = 0.0,
    val salariesPayable: Double = 0.0,
    val prepaymentLiability: Double = 0.0,
    val netProfit: Double,
    val totalAssets: Double,
    val totalLiabilities: Double,
    val totalEquity: Double,
    val withholdingTaxAsset: Double = 0.0,
    val staffLoansReceivable: Double = 0.0,
    val fixedAssetsNet: Double = 0.0,
    val salaryTaxPayable: Double = 0.0,
    val withholdingTaxPayable: Double = 0.0,
    val ssoPayable: Double = 0.0,
    val sanavatReserve: Double = 0.0
)

class AccountingRepository(
    private val db: FirebaseFirestore,
    private val syncTracker: CloudSyncTracker? = null
) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("کاربر وارد حساب گوگل نشده است.")

    private fun wsRef(wsId: String) = db.collection("workspaces").document(wsId)

    private suspend fun <T> awaitWrite(task: Task<T>, timeoutMs: Long = 280L) =
        CloudSyncHelper.awaitFirestoreWrite(
            task = task,
            timeoutMs = timeoutMs,
            onQueuedOffline = { syncTracker?.reportQueuedOfflineWrite() },
            onSynced = { syncTracker?.reportServerWriteConfirmed() },
            onSyncError = { err -> syncTracker?.reportStreamError("write", err) }
        )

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

    fun observeJournalEntries(wsId: String, uid: String): Flow<List<JournalEntry>> =
        observeFinanceCollection(wsId, "journalEntries", uid)

    fun observeCheques(wsId: String, uid: String): Flow<List<ChequeItem>> =
        observeFinanceCollection(wsId, "cheques", uid)

    fun observeSuppliers(wsId: String, uid: String): Flow<List<Supplier>> =
        observeFinanceCollection(wsId, "suppliers", uid)

    fun observePurchases(wsId: String, uid: String): Flow<List<PurchaseInvoice>> =
        observeFinanceCollection(wsId, "purchases", uid)

    fun observeBankAccounts(wsId: String, uid: String): Flow<List<BankAccount>> =
        observeFinanceCollection(wsId, "bankAccounts", uid)

    fun observeFixedAssets(wsId: String, uid: String): Flow<List<FixedAsset>> =
        observeFinanceCollection(wsId, "fixedAssets", uid)

    fun observeTafziliParties(wsId: String, uid: String): Flow<List<TafziliParty>> =
        observeFinanceCollection(wsId, "tafziliParties", uid)

    private fun newDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    suspend fun postJournalEntry(
        wsId: String,
        financeUids: List<String>,
        lockDateShamsi: String,
        entryNo: Int,
        dateShamsi: String,
        memo: String,
        costCenter: CostCenter,
        lines: List<JournalLine>,
        refNo: String = "",
        staffId: String = "",
        supplierId: String = "",
        contractId: String = "",
        contractCode: String = "",
        reversalOfId: String = "",
        closingEntry: Boolean = false,
        bankAccountId: String = "",
        attachmentBase64: String = "",
        attachmentTitle: String = ""
    ): Result<String> {
        val id = newDocId("je")
        val path = "workspaces/$wsId/journalEntries/$id"
        return try {
            val uid = requireUserId()
            if (lockDateShamsi.isNotBlank() && dateShamsi <= lockDateShamsi && !closingEntry) {
                error("دوره مالی تا تاریخ $lockDateShamsi قفل شده است و ثبت سند در آن مجاز نیست.")
            }
            val totalD = lines.sumOf { it.debit }
            val totalC = lines.sumOf { it.credit }
            require(lines.size >= 2) { "سند حسابداری باید حداقل ۲ ردیف داشته باشد." }
            require(kotlin.math.abs(totalD - totalC) < 1.0 && totalD > 0) {
                "سند تراز نیست (جمع بدهکار باید برابر جمع بستانکار و بزرگ‌تر از صفر باشد)."
            }

            val payload = mutableMapOf<String, Any>(
                "workspaceId" to wsId,
                "financeUids" to financeUids.ifEmpty { listOf(uid) },
                "createdByUid" to uid,
                "entryNo" to entryNo,
                "dateShamsi" to dateShamsi,
                "timeStr" to ShamsiCalendar.nowTimeStr(),
                "memo" to memo.trim().take(400),
                "refNo" to refNo.take(80),
                "costCenter" to costCenter.name,
                "staffId" to staffId,
                "supplierId" to supplierId,
                "lines" to lines.map { it.toMap() },
                "voided" to false,
                "closingEntry" to closingEntry,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (contractId.isNotBlank()) payload["contractId"] = contractId.take(128)
            if (contractCode.isNotBlank()) payload["contractCode"] = contractCode.take(60)
            if (reversalOfId.isNotBlank()) payload["reversalOfId"] = reversalOfId
            if (bankAccountId.isNotBlank()) payload["bankAccountId"] = bankAccountId.take(128)
            if (attachmentBase64.isNotBlank()) payload["attachmentBase64"] = attachmentBase64.take(250000)
            if (attachmentTitle.isNotBlank()) payload["attachmentTitle"] = attachmentTitle.take(160)
            awaitWrite(wsRef(wsId).collection("journalEntries").document(id).set(payload))
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun voidAndReverseJournal(
        wsId: String,
        financeUids: List<String>,
        lockDateShamsi: String,
        original: JournalEntry,
        nextEntryNo: Int
    ): Result<String> {
        val path = "workspaces/$wsId/journalEntries/${original.id}"
        return try {
            requireUserId()
            check(!original.voided) { "این سند قبلاً ابطال شده است." }
            val revLines = original.lines.map { l ->
                JournalLine(
                    accountCode = l.accountCode,
                    debit = l.credit,
                    credit = l.debit,
                    description = "برگشت سند #${original.entryNo}",
                    tafziliId = l.tafziliId,
                    tafziliType = l.tafziliType,
                    tafziliName = l.tafziliName
                )
            }
            val revRes = postJournalEntry(
                wsId = wsId,
                financeUids = financeUids,
                lockDateShamsi = lockDateShamsi,
                entryNo = nextEntryNo,
                dateShamsi = ShamsiCalendar.todayShamsi(),
                memo = "سند اصلاحی/برگشت بابت سند #${original.entryNo}: ${original.memo}",
                costCenter = original.costCenterEnum(),
                lines = revLines,
                refNo = original.refNo,
                reversalOfId = original.id
            )
            if (revRes.isFailure) return revRes
            awaitWrite(
                wsRef(wsId).collection("journalEntries").document(original.id).update(
                    mapOf("voided" to true, "updatedAt" to FieldValue.serverTimestamp())
                )
            )
            revRes
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createCheque(wsId: String, financeUids: List<String>, chq: ChequeItem): Result<String> {
        val id = newDocId("chq")
        val path = "workspaces/$wsId/cheques/$id"
        return try {
            val uid = requireUserId()
            require(chq.chequeNo.isNotBlank() && chq.partyName.isNotBlank() && chq.amount > 0) {
                "شماره چک، طرف حساب و مبلغ معتبر الزامی است."
            }
            awaitWrite(
                wsRef(wsId).collection("cheques").document(id).set(
                    mapOf(
                        "workspaceId" to wsId,
                        "financeUids" to financeUids.ifEmpty { listOf(uid) },
                        "createdByUid" to uid,
                        "direction" to chq.direction,
                        "chequeNo" to chq.chequeNo.trim().take(60),
                        "partyName" to chq.partyName.trim().take(200),
                        "amount" to chq.amount,
                        "dueDateShamsi" to chq.dueDateShamsi,
                        "status" to chq.status,
                        "caseId" to chq.caseId,
                        "endorsedTo" to chq.endorsedTo,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChequeStatus(
        wsId: String,
        chequeId: String,
        status: ChequeStatus,
        endorsedTo: String = ""
    ): Result<Unit> {
        val path = "workspaces/$wsId/cheques/$chequeId"
        return try {
            requireUserId()
            awaitWrite(
                wsRef(wsId).collection("cheques").document(chequeId).update(
                    mapOf(
                        "status" to status.name,
                        "endorsedTo" to endorsedTo.take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSupplier(wsId: String, financeUids: List<String>, supplier: Supplier): Result<String> {
        val id = supplier.id.ifBlank { newDocId("sup") }
        val path = "workspaces/$wsId/suppliers/$id"
        return try {
            val uid = requireUserId()
            require(supplier.name.isNotBlank()) { "نام تأمین‌کننده الزامی است." }
            val safeType = if (supplier.personType.equals("NATURAL", ignoreCase = true)) "NATURAL" else "LEGAL"
            val ref = wsRef(wsId).collection("suppliers").document(id)
            if (supplier.id.isBlank()) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "financeUids" to financeUids.ifEmpty { listOf(uid) },
                            "createdByUid" to uid,
                            "name" to supplier.name.trim().take(200),
                            "phone" to supplier.phone.take(60),
                            "personType" to safeType,
                            "nid" to supplier.nid.trim().take(40),
                            "eco" to supplier.eco.trim().take(40),
                            "reg" to supplier.reg.trim().take(40),
                            "post" to supplier.post.trim().take(40),
                            "addr" to supplier.addr.trim().take(400),
                            "vatSubject" to supplier.vatSubject,
                            "subcontractor" to supplier.subcontractor,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "name" to supplier.name.trim().take(200),
                            "phone" to supplier.phone.take(60),
                            "personType" to safeType,
                            "nid" to supplier.nid.trim().take(40),
                            "eco" to supplier.eco.trim().take(40),
                            "reg" to supplier.reg.trim().take(40),
                            "post" to supplier.post.trim().take(40),
                            "addr" to supplier.addr.trim().take(400),
                            "vatSubject" to supplier.vatSubject,
                            "subcontractor" to supplier.subcontractor,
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

    suspend fun createPurchase(wsId: String, financeUids: List<String>, p: PurchaseInvoice): Result<String> {
        val id = newDocId("pur")
        val path = "workspaces/$wsId/purchases/$id"
        return try {
            val uid = requireUserId()
            require(p.supplierId.isNotBlank() && p.amount > 0) { "تأمین‌کننده و مبلغ معتبر الزامی است." }
            val payload = mutableMapOf<String, Any>(
                "workspaceId" to wsId,
                "financeUids" to financeUids.ifEmpty { listOf(uid) },
                "createdByUid" to uid,
                "dateShamsi" to p.dateShamsi,
                "supplierId" to p.supplierId,
                "supplierName" to p.supplierName.take(200),
                "invoiceNo" to p.invoiceNo.take(60),
                "accountCode" to p.accountCode,
                "costCenter" to p.costCenter,
                "amount" to p.amount,
                "vatAmount" to p.vatAmount,
                "paidAmount" to p.paidAmount,
                "officialInvoice" to p.officialInvoice,
                "vatCreditEligible" to p.vatCreditEligible,
                "moadianTaxId" to p.moadianTaxId.trim().take(64),
                "withholdingTaxAmount" to p.withholdingTaxAmount.coerceAtLeast(0.0),
                "bankAccountId" to p.bankAccountId.take(128),
                "description" to p.description.trim().take(500),
                "attachmentBase64" to p.attachmentBase64.take(250000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (p.contractId.isNotBlank()) payload["contractId"] = p.contractId.take(128)
            if (p.contractCode.isNotBlank()) payload["contractCode"] = p.contractCode.take(60)
            awaitWrite(
                wsRef(wsId).collection("purchases").document(id).set(payload)
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun payPurchase(wsId: String, purchaseId: String, newPaidAmount: Double): Result<Unit> {
        val path = "workspaces/$wsId/purchases/$purchaseId"
        return try {
            requireUserId()
            awaitWrite(
                wsRef(wsId).collection("purchases").document(purchaseId).update(
                    mapOf("paidAmount" to newPaidAmount, "updatedAt" to FieldValue.serverTimestamp())
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBankAccount(wsId: String, financeUids: List<String>, account: BankAccount): Result<String> {
        val isCreate = account.id.isBlank()
        val id = account.id.ifBlank { newDocId("bnk") }
        val path = "workspaces/$wsId/bankAccounts/$id"
        return try {
            val uid = requireUserId()
            require(account.bankName.isNotBlank()) { "نام بانک یا صندوق الزامی است." }
            val ref = wsRef(wsId).collection("bankAccounts").document(id)
            val safeCode = account.accountCode.trim().takeIf { DefaultTemplates.isBankAccountCode(it) } ?: "1101"
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "financeUids" to financeUids.ifEmpty { listOf(uid) }.distinct().take(50),
                            "createdByUid" to uid,
                            "accountCode" to safeCode,
                            "bankName" to account.bankName.trim().take(160),
                            "branchName" to account.branchName.trim().take(160),
                            "branchCode" to account.branchCode.trim().take(40),
                            "accountNumber" to account.accountNumber.trim().take(80),
                            "sheba" to account.sheba.trim().take(64),
                            "cardNumber" to account.cardNumber.trim().take(40),
                            "openingBalance" to account.openingBalance.coerceAtLeast(0.0),
                            "posTerminal" to account.posTerminal,
                            "active" to account.active,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "accountCode" to safeCode,
                            "bankName" to account.bankName.trim().take(160),
                            "branchName" to account.branchName.trim().take(160),
                            "branchCode" to account.branchCode.trim().take(40),
                            "accountNumber" to account.accountNumber.trim().take(80),
                            "sheba" to account.sheba.trim().take(64),
                            "cardNumber" to account.cardNumber.trim().take(40),
                            "openingBalance" to account.openingBalance.coerceAtLeast(0.0),
                            "posTerminal" to account.posTerminal,
                            "active" to account.active,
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

    suspend fun deleteBankAccount(wsId: String, accountId: String): Result<Unit> {
        val path = "workspaces/$wsId/bankAccounts/$accountId"
        return try {
            requireUserId()
            awaitWrite(wsRef(wsId).collection("bankAccounts").document(accountId).delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFixedAsset(wsId: String, financeUids: List<String>, asset: FixedAsset): Result<String> {
        val isCreate = asset.id.isBlank()
        val id = asset.id.ifBlank { newDocId("ast") }
        val path = "workspaces/$wsId/fixedAssets/$id"
        return try {
            val uid = requireUserId()
            require(asset.name.isNotBlank() && asset.purchaseCost > 0.0) { "نام دارایی و بهای تمام‌شده معتبر الزامی است." }
            val ref = wsRef(wsId).collection("fixedAssets").document(id)
            val safeMethod = if (asset.depreciationMethod.equals("DECLINING_BALANCE", ignoreCase = true)) {
                "DECLINING_BALANCE"
            } else "STRAIGHT_LINE"
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "financeUids" to financeUids.ifEmpty { listOf(uid) }.distinct().take(50),
                            "createdByUid" to uid,
                            "assetTag" to asset.assetTag.trim().take(60),
                            "name" to asset.name.trim().take(200),
                            "categoryCode" to asset.categoryCode.ifBlank { "1700" }.take(20),
                            "purchaseDateShamsi" to asset.purchaseDateShamsi.take(20),
                            "purchaseCost" to asset.purchaseCost.coerceAtLeast(0.0),
                            "salvageValue" to asset.salvageValue.coerceAtLeast(0.0),
                            "usefulLifeYears" to asset.usefulLifeYears.coerceIn(1, 100),
                            "depreciationMethod" to safeMethod,
                            "annualRatePercent" to asset.annualRatePercent.coerceIn(0.0, 100.0),
                            "accumulatedDepreciation" to asset.accumulatedDepreciation.coerceAtLeast(0.0),
                            "lastDepreciationYear" to asset.lastDepreciationYear.coerceIn(0, 2000),
                            "costCenter" to asset.costCenter,
                            "disposed" to asset.disposed,
                            "disposedDateShamsi" to asset.disposedDateShamsi.take(20),
                            "disposalProceeds" to asset.disposalProceeds.coerceAtLeast(0.0),
                            "note" to asset.note.trim().take(500),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "assetTag" to asset.assetTag.trim().take(60),
                            "name" to asset.name.trim().take(200),
                            "categoryCode" to asset.categoryCode.ifBlank { "1700" }.take(20),
                            "purchaseDateShamsi" to asset.purchaseDateShamsi.take(20),
                            "purchaseCost" to asset.purchaseCost.coerceAtLeast(0.0),
                            "salvageValue" to asset.salvageValue.coerceAtLeast(0.0),
                            "usefulLifeYears" to asset.usefulLifeYears.coerceIn(1, 100),
                            "depreciationMethod" to safeMethod,
                            "annualRatePercent" to asset.annualRatePercent.coerceIn(0.0, 100.0),
                            "accumulatedDepreciation" to asset.accumulatedDepreciation.coerceAtLeast(0.0),
                            "lastDepreciationYear" to asset.lastDepreciationYear.coerceIn(0, 2000),
                            "costCenter" to asset.costCenter,
                            "disposed" to asset.disposed,
                            "disposedDateShamsi" to asset.disposedDateShamsi.take(20),
                            "disposalProceeds" to asset.disposalProceeds.coerceAtLeast(0.0),
                            "note" to asset.note.trim().take(500),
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

    suspend fun deleteFixedAsset(wsId: String, assetId: String): Result<Unit> {
        val path = "workspaces/$wsId/fixedAssets/$assetId"
        return try {
            requireUserId()
            awaitWrite(wsRef(wsId).collection("fixedAssets").document(assetId).delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTafziliParty(wsId: String, financeUids: List<String>, party: TafziliParty): Result<String> {
        val isCreate = party.id.isBlank()
        val id = party.id.ifBlank { newDocId("taf") }
        val path = "workspaces/$wsId/tafziliParties/$id"
        return try {
            val uid = requireUserId()
            require(party.name.isNotBlank()) { "نام طرف حساب تفصیلی الزامی است." }
            val safePartyType = com.example.model.safeEnumOf(party.partyType, TafziliPartyType.OTHER).name
            val safePersonType = if (party.personType.equals("LEGAL", ignoreCase = true)) "LEGAL" else "NATURAL"
            val ref = wsRef(wsId).collection("tafziliParties").document(id)
            if (isCreate) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "financeUids" to financeUids.ifEmpty { listOf(uid) }.distinct().take(50),
                            "createdByUid" to uid,
                            "partyType" to safePartyType,
                            "code" to party.code.trim().take(60),
                            "name" to party.name.trim().take(200),
                            "personType" to safePersonType,
                            "nid" to party.nid.trim().take(40),
                            "eco" to party.eco.trim().take(40),
                            "phone" to party.phone.trim().take(60),
                            "bankAccount" to party.bankAccount.trim().take(120),
                            "note" to party.note.trim().take(500),
                            "active" to party.active,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "partyType" to safePartyType,
                            "code" to party.code.trim().take(60),
                            "name" to party.name.trim().take(200),
                            "personType" to safePersonType,
                            "nid" to party.nid.trim().take(40),
                            "eco" to party.eco.trim().take(40),
                            "phone" to party.phone.trim().take(60),
                            "bankAccount" to party.bankAccount.trim().take(120),
                            "note" to party.note.trim().take(500),
                            "active" to party.active,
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

    suspend fun deleteTafziliParty(wsId: String, partyId: String): Result<Unit> {
        val path = "workspaces/$wsId/tafziliParties/$partyId"
        return try {
            requireUserId()
            awaitWrite(wsRef(wsId).collection("tafziliParties").document(partyId).delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun voidAllActiveJournals(wsId: String): Result<Int> {
        val path = "workspaces/$wsId/journalEntries"
        return try {
            val uid = requireUserId()
            val snap = wsRef(wsId).collection("journalEntries")
                .whereArrayContains("financeUids", uid)
                .get()
                .await()
            val active = snap.documents.filter { it.getBoolean("voided") != true }
            var count = 0
            for (chunk in active.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf("voided" to true, "updatedAt" to FieldValue.serverTimestamp())
                    )
                    count++
                }
                awaitWrite(batch.commit())
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCheque(wsId: String, chequeId: String): Result<Unit> {
        val path = "workspaces/$wsId/cheques/$chequeId"
        return try {
            requireUserId()
            awaitWrite(wsRef(wsId).collection("cheques").document(chequeId).delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePurchase(wsId: String, purchaseId: String): Result<Unit> {
        val path = "workspaces/$wsId/purchases/$purchaseId"
        return try {
            requireUserId()
            awaitWrite(wsRef(wsId).collection("purchases").document(purchaseId).delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearFinanceCollection(wsId: String, subCollection: String): Result<Int> {
        val path = "workspaces/$wsId/$subCollection"
        return try {
            val uid = requireUserId()
            val snap = wsRef(wsId).collection(subCollection)
                .whereArrayContains("financeUids", uid)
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

    companion object {
        fun computeTrialBalance(journals: List<JournalEntry>): List<TrialBalanceRow> {
            val debits = mutableMapOf<String, Double>()
            val credits = mutableMapOf<String, Double>()
            for (j in journals) {
                if (j.voided) continue
                for (l in j.lines) {
                    debits[l.accountCode] = (debits[l.accountCode] ?: 0.0) + l.debit
                    credits[l.accountCode] = (credits[l.accountCode] ?: 0.0) + l.credit
                }
            }
            val allCodes = (DefaultTemplates.chartOfAccounts.map { it.code } + debits.keys + credits.keys).distinct().sorted()
            return allCodes.mapNotNull { code ->
                val d = debits[code] ?: 0.0
                val c = credits[code] ?: 0.0
                if (d == 0.0 && c == 0.0) null
                else TrialBalanceRow(
                    code = code,
                    name = DefaultTemplates.accountName(code),
                    nature = DefaultTemplates.accountNature(code),
                    totalDebit = d,
                    totalCredit = c
                )
            }
        }

        fun computeFinancialSummary(journals: List<JournalEntry>): FinancialSummary {
            val tb = computeTrialBalance(journals)
            fun bal(code: String): Double = tb.firstOrNull { it.code == code }?.netBalance ?: 0.0

            val revTotal = tb.filter { it.nature == AccountNature.REVENUE }.sumOf { it.netBalance }
            val expTotal = tb.filter { it.nature == AccountNature.EXPENSE }.sumOf { it.netBalance }

            var inspRev = 0.0
            var trainRev = 0.0
            var contractRev = 0.0
            var generalRev = 0.0
            var inspExp = 0.0
            var trainExp = 0.0
            var contractExp = 0.0
            var generalExp = 0.0
            for (j in journals) {
                if (j.voided) continue
                val cc = j.costCenterEnum()
                for (l in j.lines) {
                    val nat = DefaultTemplates.accountNature(l.accountCode)
                    if (nat == AccountNature.REVENUE) {
                        val v = l.credit - l.debit
                        when (cc) {
                            CostCenter.INSPECTION -> inspRev += v
                            CostCenter.TRAINING -> trainRev += v
                            CostCenter.CONTRACTING -> contractRev += v
                            CostCenter.GENERAL -> generalRev += v
                        }
                    } else if (nat == AccountNature.EXPENSE) {
                        val v = l.debit - l.credit
                        when (cc) {
                            CostCenter.INSPECTION -> inspExp += v
                            CostCenter.TRAINING -> trainExp += v
                            CostCenter.CONTRACTING -> contractExp += v
                            CostCenter.GENERAL -> generalExp += v
                        }
                    }
                }
            }

            val bankAgg = tb.filter { DefaultTemplates.isBankAccountCode(it.code) }.sumOf { it.netBalance }
            val assets = tb.filter { it.nature == AccountNature.ASSET }.sumOf { it.netBalance }
            val liabilities = tb.filter { it.nature == AccountNature.LIABILITY }.sumOf { it.netBalance }
            val netProfit = revTotal - expTotal
            val equity = (bal("3100") + bal("3300") + bal("3400") + bal("3200")) + netProfit
            val vatNet = bal("2300") - bal("1400")

            return FinancialSummary(
                bankBalance = bankAgg,
                receivables = bal("1200") + bal("1220"),
                receivablesCheques = bal("1300"),
                payables = bal("2200"),
                staffPayable = bal("2100"),
                vatPayable = vatNet,
                totalRevenue = revTotal,
                inspectionRevenue = inspRev,
                trainingRevenue = trainRev,
                contractingRevenue = contractRev,
                generalRevenue = generalRev,
                totalExpenses = expTotal,
                inspectionExpenses = inspExp,
                trainingExpenses = trainExp,
                contractingExpenses = contractExp,
                generalExpenses = generalExp,
                performanceRetentionHeld = bal("1250"),
                insuranceRetentionHeld = bal("1260"),
                subcontractorPayables = bal("2250"),
                salariesPayable = bal("2120"),
                prepaymentLiability = bal("2260"),
                netProfit = netProfit,
                totalAssets = assets,
                totalLiabilities = liabilities,
                totalEquity = equity,
                withholdingTaxAsset = bal("1450"),
                staffLoansReceivable = bal("1600"),
                fixedAssetsNet = (bal("1700") + bal("1790")).coerceAtLeast(0.0),
                salaryTaxPayable = bal("2310"),
                withholdingTaxPayable = bal("2320"),
                ssoPayable = bal("2410"),
                sanavatReserve = bal("2420")
            )
        }
    }
}
