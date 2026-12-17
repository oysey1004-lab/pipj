package com.example.data

import com.example.model.CasePhoto
import com.example.model.CaseProjectPlan
import com.example.model.Client
import com.example.model.CourseAttendee
import com.example.model.EquipmentItem
import com.example.model.InspectionCase
import com.example.model.InspectionLicenseItem
import com.example.model.NonConformity
import com.example.model.PettyCashTx
import com.example.model.PublicCertificate
import com.example.model.PublicExam
import com.example.model.PublicExamParticipant
import com.example.model.PublicExamQuestion
import com.example.model.ServiceTemplate
import com.example.model.StaffMember
import com.example.model.TrainingCourse
import com.example.util.CloudSyncHelper
import com.example.util.CloudSyncTracker
import com.example.util.ExamMessagingHelper
import com.example.util.FirestoreWriteOutcome
import com.example.util.OperationType
import com.example.util.QrHelper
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
import com.google.firebase.firestore.Query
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

class OperationsRepository(
    private val db: FirebaseFirestore,
    private val syncTracker: CloudSyncTracker? = null
) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("کاربر وارد حساب گوگل نشده است.")

    private suspend fun <T> awaitWrite(task: Task<T>, timeoutMs: Long = 280L) =
        CloudSyncHelper.awaitFirestoreWrite(
            task = task,
            timeoutMs = timeoutMs,
            onQueuedOffline = { syncTracker?.reportQueuedOfflineWrite() },
            onSynced = { syncTracker?.reportServerWriteConfirmed() },
            onSyncError = { err -> syncTracker?.reportStreamError("write", err) }
        )

    private fun safeMemberUids(memberUids: List<String>, uid: String): List<String> =
        (memberUids + uid).filter { it.isNotBlank() }.distinct().take(100)

    private fun safeNonNegative(value: Double): Double =
        if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0

    private fun safeCostCenter(raw: String): String =
        raw.trim().takeIf { it in setOf("INSPECTION", "TRAINING", "CONTRACTING", "GENERAL") } ?: "INSPECTION"

    private fun wsRef(wsId: String) = db.collection("workspaces").document(wsId)

    private inline fun <reified T> observeWorkspaceCollection(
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

    fun observeClients(wsId: String, uid: String): Flow<List<Client>> =
        observeWorkspaceCollection(wsId, "clients", uid)

    fun observeStaff(wsId: String, uid: String): Flow<List<StaffMember>> =
        observeWorkspaceCollection(wsId, "staff", uid)

    fun observeServices(wsId: String, uid: String): Flow<List<ServiceTemplate>> =
        observeWorkspaceCollection(wsId, "services", uid)

    fun observeEquipment(wsId: String, uid: String): Flow<List<EquipmentItem>> =
        observeWorkspaceCollection(wsId, "equipment", uid)

    fun observeCases(wsId: String, uid: String): Flow<List<InspectionCase>> =
        observeWorkspaceCollection(wsId, "cases", uid)

    fun observeCourses(wsId: String, uid: String): Flow<List<TrainingCourse>> =
        observeWorkspaceCollection(wsId, "courses", uid)

    fun observeNonConformities(wsId: String, uid: String): Flow<List<NonConformity>> =
        observeWorkspaceCollection(wsId, "nonConformities", uid)

    fun observePettyCash(wsId: String, uid: String): Flow<List<PettyCashTx>> =
        observeWorkspaceCollection(wsId, "pettyCash", uid)

    fun observeCasePhotos(wsId: String, caseId: String, uid: String): Flow<List<CasePhoto>> = flow {
        val path = "workspaces/$wsId/cases/$caseId/photos"
        val streamKey = "casePhotos:$caseId"
        emitAll(
            wsRef(wsId).collection("cases").document(caseId).collection("photos")
                .whereArrayContains("memberUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    syncTracker?.reportSnapshot(streamKey, snap.metadata.isFromCache, snap.metadata.hasPendingWrites())
                    snap.toObjects(CasePhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        syncTracker?.reportStreamError(streamKey, fsErr ?: error)
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchCasePhotosOnce(wsId: String, caseId: String, uid: String): List<CasePhoto> {
        return try {
            val query = wsRef(wsId).collection("cases").document(caseId).collection("photos")
                .whereArrayContains("memberUids", uid)
            val snap = withTimeoutOrNull(1_500L) { query.get().await() } ?: query.get(Source.CACHE).await()
            snap.toObjects(CasePhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun observeWorkspaceLicenses(wsId: String, uid: String): Flow<List<InspectionLicenseItem>> =
        observeWorkspaceCollection(wsId, "inspectionLicenses", uid)

    suspend fun fetchWorkspaceLicensesOnce(wsId: String, uid: String): List<InspectionLicenseItem> {
        return try {
            val query = wsRef(wsId).collection("inspectionLicenses")
                .whereArrayContains("memberUids", uid)
            val snap = withTimeoutOrNull(1_500L) { query.get().await() } ?: query.get(Source.CACHE).await()
            snap.toObjects(InspectionLicenseItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy({ it.sortOrder }, { it.createdAt?.seconds ?: 0L }, { it.id }))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun observeCaseProjectPlans(wsId: String, caseId: String, uid: String): Flow<List<CaseProjectPlan>> = flow {
        val path = "workspaces/$wsId/cases/$caseId/projectPlans"
        val streamKey = "casePlans:$caseId"
        emitAll(
            wsRef(wsId).collection("cases").document(caseId).collection("projectPlans")
                .whereArrayContains("memberUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    syncTracker?.reportSnapshot(streamKey, snap.metadata.isFromCache, snap.metadata.hasPendingWrites())
                    snap.toObjects(CaseProjectPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.sortOrder }, { it.createdAt?.seconds ?: 0L }, { it.id }))
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        syncTracker?.reportStreamError(streamKey, fsErr ?: error)
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchCaseProjectPlansOnce(wsId: String, caseId: String, uid: String): List<CaseProjectPlan> {
        return try {
            val query = wsRef(wsId).collection("cases").document(caseId).collection("projectPlans")
                .whereArrayContains("memberUids", uid)
            val snap = withTimeoutOrNull(1_500L) { query.get().await() } ?: query.get(Source.CACHE).await()
            snap.toObjects(CaseProjectPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy({ it.sortOrder }, { it.createdAt?.seconds ?: 0L }, { it.id }))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun newDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    suspend fun saveClient(wsId: String, memberUids: List<String>, client: Client): Result<String> {
        val id = client.id.ifBlank { newDocId("cli") }
        val path = "workspaces/$wsId/clients/$id"
        return try {
            val uid = requireUserId()
            require(client.name.isNotBlank()) { "نام کارفرما الزامی است." }
            val ref = wsRef(wsId).collection("clients").document(id)
            if (client.id.isBlank()) {
                val payload = mapOf(
                    "workspaceId" to wsId,
                    "memberUids" to safeMemberUids(memberUids, uid),
                    "createdByUid" to uid,
                    "name" to client.name.trim().take(200),
                    "nid" to client.nid.take(40),
                    "eco" to client.eco.take(40),
                    "reg" to client.reg.take(40),
                    "phone" to client.phone.take(60),
                    "post" to client.post.take(40),
                    "addr" to client.addr.take(400),
                    "contact" to client.contact.take(160),
                    "personType" to (client.personType.takeIf { it in listOf("LEGAL", "NATURAL") } ?: "LEGAL"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                awaitWrite(ref.set(payload))
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "name" to client.name.trim().take(200),
                            "nid" to client.nid.take(40),
                            "eco" to client.eco.take(40),
                            "reg" to client.reg.take(40),
                            "phone" to client.phone.take(60),
                            "post" to client.post.take(40),
                            "addr" to client.addr.take(400),
                            "contact" to client.contact.take(160),
                            "personType" to (client.personType.takeIf { it in listOf("LEGAL", "NATURAL") } ?: "LEGAL"),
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

    suspend fun saveStaff(
        wsId: String,
        memberUids: List<String>,
        staff: StaffMember,
        isAdmin: Boolean = true
    ): Result<String> {
        val id = staff.id.ifBlank { newDocId("st") }
        val path = "workspaces/$wsId/staff/$id"
        return try {
            val uid = requireUserId()
            val normalized = staff.withRoles(staff.roleEnums())
            val orderedRoles = normalized.roleEnums().map { it.name }
            val primaryRole = normalized.roleEnum().name
            val ref = wsRef(wsId).collection("staff").document(id)
            if (normalized.id.isBlank()) {
                require(isAdmin) { "افزودن پرسنل جدید فقط برای مدیرعامل مجاز است." }
                require(normalized.name.isNotBlank()) { "نام همکار الزامی است." }
                val payload = mutableMapOf<String, Any>(
                    "workspaceId" to wsId,
                    "memberUids" to safeMemberUids(memberUids, uid),
                    "createdByUid" to uid,
                    "name" to normalized.name.trim().take(160),
                    "email" to normalized.email.take(200),
                    "nid" to normalized.nid.take(40),
                    "phone" to normalized.phone.take(60),
                    "bankAccount" to normalized.bankAccount.take(120),
                    "role" to primaryRole,
                    "roles" to orderedRoles,
                    "useCustomPermissions" to normalized.useCustomPermissions,
                    "customPermissions" to normalized.customPermissions,
                    "commissionMode" to normalized.commissionMode,
                    "commissionRate" to normalized.commissionRate.coerceAtLeast(0.0),
                    "partnerSharePercent" to normalized.partnerSharePercent.coerceIn(0.0, 100.0),
                    "pettyCashBalance" to normalized.pettyCashBalance,
                    "signatureImageBase64" to normalized.signatureImageBase64.take(180000),
                    "active" to normalized.active,
                    "personnelCode" to normalized.personnelCode.trim().take(60),
                    "insuranceNo" to normalized.insuranceNo.trim().take(60),
                    "hireDateShamsi" to normalized.hireDateShamsi.trim().take(20),
                    "employmentType" to normalized.employmentTypeEnum().name,
                    "baseSalary" to normalized.baseSalary.coerceAtLeast(0.0),
                    "housingAllowance" to normalized.housingAllowance.coerceAtLeast(0.0),
                    "foodAllowance" to normalized.foodAllowance.coerceAtLeast(0.0),
                    "childAllowance" to normalized.childAllowance.coerceAtLeast(0.0),
                    "annualLeaveDays" to normalized.annualLeaveDays.coerceIn(0, 365),
                    "insured" to normalized.insured,
                    "fatherName" to normalized.fatherName.trim().take(120),
                    "birthCertNo" to normalized.birthCertNo.trim().take(40),
                    "birthDateShamsi" to normalized.birthDateShamsi.trim().take(20),
                    "issuanceCity" to normalized.issuanceCity.trim().take(100),
                    "gender" to (normalized.gender.takeIf { it in listOf("MALE", "FEMALE") } ?: "MALE"),
                    "nationality" to normalized.nationality.trim().ifBlank { "IR" }.take(60),
                    "married" to normalized.married,
                    "childrenCount" to normalized.childrenCount.coerceIn(0, 20),
                    "ssoJobCode" to normalized.ssoJobCode.trim().take(40),
                    "ssoJobTitle" to normalized.ssoJobTitle.trim().take(120),
                    "endDateShamsi" to normalized.endDateShamsi.trim().take(20),
                    "dailyWageMode" to normalized.dailyWageMode,
                    "maritalAllowance" to normalized.maritalAllowance.coerceAtLeast(0.0),
                    "sanavatMonthlyReserve" to normalized.sanavatMonthlyReserve.coerceAtLeast(0.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (normalized.uid.isNotBlank()) payload["uid"] = normalized.uid
                awaitWrite(ref.set(payload))
            } else if (isAdmin) {
                require(normalized.name.isNotBlank()) { "نام همکار الزامی است." }
                awaitWrite(
                    ref.update(
                        mapOf(
                            "name" to normalized.name.trim().take(160),
                            "email" to normalized.email.take(200),
                            "nid" to normalized.nid.take(40),
                            "phone" to normalized.phone.take(60),
                            "bankAccount" to normalized.bankAccount.take(120),
                            "role" to primaryRole,
                            "roles" to orderedRoles,
                            "useCustomPermissions" to normalized.useCustomPermissions,
                            "customPermissions" to normalized.customPermissions,
                            "commissionMode" to normalized.commissionMode,
                            "commissionRate" to normalized.commissionRate.coerceAtLeast(0.0),
                            "partnerSharePercent" to normalized.partnerSharePercent.coerceIn(0.0, 100.0),
                            "signatureImageBase64" to normalized.signatureImageBase64.take(180000),
                            "active" to normalized.active,
                            "personnelCode" to normalized.personnelCode.trim().take(60),
                            "insuranceNo" to normalized.insuranceNo.trim().take(60),
                            "hireDateShamsi" to normalized.hireDateShamsi.trim().take(20),
                            "employmentType" to normalized.employmentTypeEnum().name,
                            "baseSalary" to normalized.baseSalary.coerceAtLeast(0.0),
                            "housingAllowance" to normalized.housingAllowance.coerceAtLeast(0.0),
                            "foodAllowance" to normalized.foodAllowance.coerceAtLeast(0.0),
                            "childAllowance" to normalized.childAllowance.coerceAtLeast(0.0),
                            "annualLeaveDays" to normalized.annualLeaveDays.coerceIn(0, 365),
                            "insured" to normalized.insured,
                            "fatherName" to normalized.fatherName.trim().take(120),
                            "birthCertNo" to normalized.birthCertNo.trim().take(40),
                            "birthDateShamsi" to normalized.birthDateShamsi.trim().take(20),
                            "issuanceCity" to normalized.issuanceCity.trim().take(100),
                            "gender" to (normalized.gender.takeIf { it in listOf("MALE", "FEMALE") } ?: "MALE"),
                            "nationality" to normalized.nationality.trim().ifBlank { "IR" }.take(60),
                            "married" to normalized.married,
                            "childrenCount" to normalized.childrenCount.coerceIn(0, 20),
                            "ssoJobCode" to normalized.ssoJobCode.trim().take(40),
                            "ssoJobTitle" to normalized.ssoJobTitle.trim().take(120),
                            "endDateShamsi" to normalized.endDateShamsi.trim().take(20),
                            "dailyWageMode" to normalized.dailyWageMode,
                            "maritalAllowance" to normalized.maritalAllowance.coerceAtLeast(0.0),
                            "sanavatMonthlyReserve" to normalized.sanavatMonthlyReserve.coerceAtLeast(0.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                // Non-admin finance/payroll users update bank/commission/signature + salary/SSO fields per Firestore rules
                awaitWrite(
                    ref.update(
                        mapOf(
                            "bankAccount" to normalized.bankAccount.take(120),
                            "commissionMode" to normalized.commissionMode,
                            "commissionRate" to normalized.commissionRate.coerceAtLeast(0.0),
                            "signatureImageBase64" to normalized.signatureImageBase64.take(180000),
                            "personnelCode" to normalized.personnelCode.trim().take(60),
                            "insuranceNo" to normalized.insuranceNo.trim().take(60),
                            "hireDateShamsi" to normalized.hireDateShamsi.trim().take(20),
                            "employmentType" to normalized.employmentTypeEnum().name,
                            "baseSalary" to normalized.baseSalary.coerceAtLeast(0.0),
                            "housingAllowance" to normalized.housingAllowance.coerceAtLeast(0.0),
                            "foodAllowance" to normalized.foodAllowance.coerceAtLeast(0.0),
                            "childAllowance" to normalized.childAllowance.coerceAtLeast(0.0),
                            "annualLeaveDays" to normalized.annualLeaveDays.coerceIn(0, 365),
                            "insured" to normalized.insured,
                            "fatherName" to normalized.fatherName.trim().take(120),
                            "birthCertNo" to normalized.birthCertNo.trim().take(40),
                            "birthDateShamsi" to normalized.birthDateShamsi.trim().take(20),
                            "issuanceCity" to normalized.issuanceCity.trim().take(100),
                            "gender" to (normalized.gender.takeIf { it in listOf("MALE", "FEMALE") } ?: "MALE"),
                            "nationality" to normalized.nationality.trim().ifBlank { "IR" }.take(60),
                            "married" to normalized.married,
                            "childrenCount" to normalized.childrenCount.coerceIn(0, 20),
                            "ssoJobCode" to normalized.ssoJobCode.trim().take(40),
                            "ssoJobTitle" to normalized.ssoJobTitle.trim().take(120),
                            "endDateShamsi" to normalized.endDateShamsi.trim().take(20),
                            "dailyWageMode" to normalized.dailyWageMode,
                            "maritalAllowance" to normalized.maritalAllowance.coerceAtLeast(0.0),
                            "sanavatMonthlyReserve" to normalized.sanavatMonthlyReserve.coerceAtLeast(0.0),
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

    suspend fun saveServiceTemplate(wsId: String, memberUids: List<String>, svc: ServiceTemplate): Result<String> {
        val id = svc.id.ifBlank { "svc_${svc.code.ifBlank { newDocId("custom") }}" }
        val path = "workspaces/$wsId/services/$id"
        return try {
            val uid = requireUserId()
            require(svc.name.isNotBlank() && svc.code.isNotBlank()) { "کد و نام خدمت الزامی است." }
            val ref = wsRef(wsId).collection("services").document(id)
            val safeCategory = safeCostCenter(svc.category)
            val safeSubItems = svc.subItems.take(100).map { it.toMap() }
            val safeSpecs = svc.specFields.map { it.toMap() }
            val safeTests = svc.tests.take(200).map { it.toMap() }
            val safeSections = svc.sections.take(100).map { it.toMap() }
            if (svc.id.isBlank()) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "code" to svc.code.trim().take(64),
                            "name" to svc.name.trim().take(160),
                            "category" to safeCategory,
                            "reportTitle" to svc.reportTitle.take(200),
                            "subItems" to safeSubItems,
                            "specFields" to safeSpecs,
                            "tests" to safeTests,
                            "sections" to safeSections,
                            "customDefined" to svc.customDefined,
                            "moadianServiceId" to svc.moadianServiceId.trim().take(40),
                            "vatExempt" to svc.vatExempt,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "code" to svc.code.trim().take(64),
                            "name" to svc.name.trim().take(160),
                            "category" to safeCategory,
                            "reportTitle" to svc.reportTitle.take(200),
                            "subItems" to safeSubItems,
                            "specFields" to safeSpecs,
                            "tests" to safeTests,
                            "sections" to safeSections,
                            "customDefined" to svc.customDefined,
                            "moadianServiceId" to svc.moadianServiceId.trim().take(40),
                            "vatExempt" to svc.vatExempt,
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

    suspend fun saveEquipment(wsId: String, memberUids: List<String>, item: EquipmentItem): Result<String> {
        val id = item.id.ifBlank { newDocId("eq") }
        val path = "workspaces/$wsId/equipment/$id"
        return try {
            val uid = requireUserId()
            require(item.name.isNotBlank() && item.qrCode.isNotBlank()) { "نام و کد QR تجهیز الزامی است." }
            val ref = wsRef(wsId).collection("equipment").document(id)
            if (item.id.isBlank()) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "qrCode" to item.qrCode.trim().take(120),
                            "name" to item.name.trim().take(200),
                            "modelSerial" to item.modelSerial.take(160),
                            "equipmentKind" to item.equipmentKind,
                            "serviceCode" to item.serviceCode.take(64),
                            "clientId" to item.clientId.take(128),
                            "clientName" to item.clientName.take(200),
                            "locationTag" to item.locationTag.take(200),
                            "calibrationExpiryShamsi" to item.calibrationExpiryShamsi.take(20),
                            "lastInspectionDate" to item.lastInspectionDate.take(20),
                            "lastInspectionResult" to item.lastInspectionResult.take(60),
                            "assetTag" to item.assetTag.trim().take(80),
                            "custodianStaffId" to item.custodianStaffId.take(128),
                            "custodianName" to item.custodianName.take(160),
                            "handoverDateShamsi" to item.handoverDateShamsi.take(20),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "qrCode" to item.qrCode.trim().take(120),
                            "name" to item.name.trim().take(200),
                            "modelSerial" to item.modelSerial.take(160),
                            "equipmentKind" to item.equipmentKind,
                            "serviceCode" to item.serviceCode.take(64),
                            "clientId" to item.clientId.take(128),
                            "clientName" to item.clientName.take(200),
                            "locationTag" to item.locationTag.take(200),
                            "calibrationExpiryShamsi" to item.calibrationExpiryShamsi.take(20),
                            "lastInspectionDate" to item.lastInspectionDate.take(20),
                            "lastInspectionResult" to item.lastInspectionResult.take(60),
                            "assetTag" to item.assetTag.trim().take(80),
                            "custodianStaffId" to item.custodianStaffId.take(128),
                            "custodianName" to item.custodianName.take(160),
                            "handoverDateShamsi" to item.handoverDateShamsi.take(20),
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

    suspend fun updateEquipmentLastInspection(
        wsId: String,
        equipmentId: String,
        lastInspectionDate: String,
        lastInspectionResult: String
    ): Result<Unit> {
        val path = "workspaces/$wsId/equipment/$equipmentId"
        return try {
            requireUserId()
            awaitWrite(
                wsRef(wsId).collection("equipment").document(equipmentId).update(
                    mapOf(
                        "lastInspectionDate" to lastInspectionDate.take(20),
                        "lastInspectionResult" to lastInspectionResult.take(60),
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

    suspend fun createCase(wsId: String, memberUids: List<String>, c: InspectionCase): Result<String> {
        val id = newDocId("case")
        val path = "workspaces/$wsId/cases/$id"
        return try {
            val uid = requireUserId()
            val cleanClientId = c.clientId.trim().take(128)
            require(cleanClientId.isNotBlank()) { "شناسه کارفرما نامعتبر است؛ لطفاً کارفرما را مجدداً انتخاب کنید." }
            val cleanCaseNo = c.caseNo.trim().ifBlank { "P-CASE" }.take(60)
            val cleanClientName = c.clientName.trim().ifBlank { "کارفرما" }.take(200)
            val cleanServiceCode = c.serviceCode.trim().ifBlank { "general" }.take(64)
            val cleanDateShamsi = c.dateShamsi.trim().ifBlank { "1405/01/01" }.take(20)
            val payload = mutableMapOf<String, Any>(
                "workspaceId" to wsId,
                "memberUids" to safeMemberUids(memberUids, uid),
                "createdByUid" to uid,
                "caseNo" to cleanCaseNo,
                "clientId" to cleanClientId,
                "clientName" to cleanClientName,
                "serviceCode" to cleanServiceCode,
                "serviceName" to c.serviceName.trim().take(160),
                "costCenter" to safeCostCenter(c.costCenter),
                "stage" to c.stage.coerceIn(0, 4),
                "dateShamsi" to cleanDateShamsi,
                "timeStr" to c.timeStr.take(20),
                "pfUntilShamsi" to c.pfUntilShamsi.take(20),
                "invoiceDateShamsi" to c.invoiceDateShamsi.take(20),
                "invoiceDueShamsi" to c.invoiceDueShamsi.take(20),
                "poNumber" to c.poNumber.trim().take(120),
                "paymentTerms" to c.paymentTerms.trim().take(300),
                "financialNote" to c.financialNote.trim().take(1000),
                "description" to c.description.trim().take(1000),
                "lineItems" to c.lineItems.take(100).map { it.toMap() },
                "discount" to safeNonNegative(c.discount),
                "subTotal" to safeNonNegative(c.subTotal),
                "netAmount" to safeNonNegative(c.netAmount),
                "vatAmount" to safeNonNegative(c.vatAmount),
                "paidAmount" to safeNonNegative(c.paidAmount),
                "payments" to c.payments.take(100).map { it.toMap() },
                "expertId" to c.expertId.take(128),
                "expertUid" to c.expertUid.take(128),
                "expertName" to c.expertName.take(160),
                "kind" to c.kind.take(120),
                "equipTypeFilter" to c.equipTypeFilter.take(120),
                "equipmentId" to c.equipmentId.take(128),
                "specs" to c.specs,
                "testResults" to c.testResults.take(200).map { it.toMap() },
                "renewed" to false,
                "fieldExpenseAmount" to safeNonNegative(c.effectiveFieldExpenses()),
                "caseExpenses" to c.caseExpenses.take(100).map { it.toMap() },
                "contractId" to c.contractId.trim().take(128),
                "contractCode" to c.contractCode.trim().take(60),
                "contractTitle" to c.contractTitle.trim().take(240),
                "moadianInvoiceType" to c.moadianInvoiceType.coerceIn(1, 2),
                "moadianSubject" to c.moadianSubject.coerceIn(1, 4),
                "moadianSettlement" to c.moadianSettlement.coerceIn(1, 3),
                "moadianTaxId" to c.moadianTaxId.trim().take(64),
                "moadianRefTaxId" to c.moadianRefTaxId.trim().take(64),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanProjectAddress = c.projectAddress.trim().take(500)
            if (cleanProjectAddress.isNotEmpty()) {
                payload["projectAddress"] = cleanProjectAddress
            }
            if (c.projectPlanImageBase64.isNotBlank()) {
                payload["projectPlanImageBase64"] = c.projectPlanImageBase64.take(250000)
            }
            val cleanPlanTitle = c.projectPlanTitle.trim().take(240)
            if (cleanPlanTitle.isNotEmpty()) {
                payload["projectPlanTitle"] = cleanPlanTitle
            }
            payload["includeProjectPlanInReport"] = c.includeProjectPlanInReport
            payload["includeCompanyLicenseInReport"] = c.includeCompanyLicenseInReport
            awaitWrite(wsRef(wsId).collection("cases").document(id).set(payload))
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCaseFields(wsId: String, caseId: String, fields: Map<String, Any?>): Result<Unit> {
        val path = "workspaces/$wsId/cases/$caseId"
        return try {
            requireUserId()
            val clean = fields.filterValues { it != null }.toMutableMap()
            (clean["projectAddress"] as? String)?.let { clean["projectAddress"] = it.trim().take(500) }
            (clean["inspectorNote"] as? String)?.let { clean["inspectorNote"] = it.take(4000) }
            (clean["poNumber"] as? String)?.let { clean["poNumber"] = it.trim().take(120) }
            (clean["paymentTerms"] as? String)?.let { clean["paymentTerms"] = it.trim().take(300) }
            (clean["financialNote"] as? String)?.let { clean["financialNote"] = it.trim().take(1000) }
            (clean["description"] as? String)?.let { clean["description"] = it.trim().take(1000) }
            (clean["inspectorSignature"] as? String)?.let { clean["inspectorSignature"] = it.take(50000) }
            (clean["clientSignature"] as? String)?.let { clean["clientSignature"] = it.take(50000) }
            (clean["projectPlanImageBase64"] as? String)?.let { clean["projectPlanImageBase64"] = it.take(250000) }
            (clean["projectPlanTitle"] as? String)?.let { clean["projectPlanTitle"] = it.trim().take(240) }
            (clean["contractId"] as? String)?.let { clean["contractId"] = it.trim().take(128) }
            (clean["contractCode"] as? String)?.let { clean["contractCode"] = it.trim().take(60) }
            (clean["contractTitle"] as? String)?.let { clean["contractTitle"] = it.trim().take(240) }
            (clean["moadianTaxId"] as? String)?.let { clean["moadianTaxId"] = it.trim().take(64) }
            (clean["moadianRefTaxId"] as? String)?.let { clean["moadianRefTaxId"] = it.trim().take(64) }
            (clean["moadianInvoiceType"] as? Int)?.let { clean["moadianInvoiceType"] = it.coerceIn(1, 2) }
            (clean["moadianSubject"] as? Int)?.let { clean["moadianSubject"] = it.coerceIn(1, 4) }
            (clean["moadianSettlement"] as? Int)?.let { clean["moadianSettlement"] = it.coerceIn(1, 3) }
            (clean["testResults"] as? List<*>)?.let { clean["testResults"] = it.take(200) }
            (clean["lineItems"] as? List<*>)?.let { clean["lineItems"] = it.take(100) }
            (clean["payments"] as? List<*>)?.let { clean["payments"] = it.take(100) }
            (clean["caseExpenses"] as? List<*>)?.let { clean["caseExpenses"] = it.take(100) }
            (clean["stage"] as? Int)?.let { clean["stage"] = it.coerceIn(0, 4) }
            listOf("discount", "subTotal", "netAmount", "vatAmount", "paidAmount", "commissionAmount", "fieldExpenseAmount").forEach { numKey ->
                (clean[numKey] as? Double)?.let { clean[numKey] = safeNonNegative(it) }
            }
            clean["updatedAt"] = FieldValue.serverTimestamp()
            awaitWrite(wsRef(wsId).collection("cases").document(caseId).update(clean))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCasePhoto(wsId: String, memberUids: List<String>, photo: CasePhoto): Result<String> {
        val id = newDocId("ph")
        val path = "workspaces/$wsId/cases/${photo.caseId}/photos/$id"
        return try {
            val uid = requireUserId()
            awaitWrite(
                wsRef(wsId).collection("cases").document(photo.caseId)
                    .collection("photos").document(id).set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "caseId" to photo.caseId,
                            "itemKey" to photo.itemKey,
                            "caption" to photo.caption.take(400),
                            "gpsCoords" to photo.gpsCoords.take(80),
                            "capturedAtShamsi" to photo.capturedAtShamsi.take(40),
                            "localFilePath" to photo.localFilePath.take(400),
                            "thumbnailBase64" to photo.thumbnailBase64.take(250000),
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

    suspend fun addWorkspaceLicense(wsId: String, memberUids: List<String>, item: InspectionLicenseItem): Result<String> {
        val id = newDocId("lic")
        val path = "workspaces/$wsId/inspectionLicenses/$id"
        return try {
            val uid = requireUserId()
            require(item.imageBase64.isNotBlank()) { "تصویر مجوز الزامی است." }
            awaitWrite(
                wsRef(wsId).collection("inspectionLicenses").document(id).set(
                    mapOf(
                        "workspaceId" to wsId,
                        "memberUids" to safeMemberUids(memberUids, uid),
                        "createdByUid" to uid,
                        "title" to item.title.trim().take(240),
                        "licenseNo" to item.licenseNo.trim().take(120),
                        "imageBase64" to item.imageBase64.take(250000),
                        "includeInReport" to item.includeInReport,
                        "sortOrder" to item.sortOrder.coerceIn(0, 10000),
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

    suspend fun updateWorkspaceLicense(wsId: String, licenseId: String, fields: Map<String, Any?>): Result<Unit> {
        val path = "workspaces/$wsId/inspectionLicenses/$licenseId"
        return try {
            requireUserId()
            val clean = fields.filterValues { it != null }.toMutableMap()
            (clean["title"] as? String)?.let { clean["title"] = it.trim().take(240) }
            (clean["licenseNo"] as? String)?.let { clean["licenseNo"] = it.trim().take(120) }
            (clean["imageBase64"] as? String)?.let { clean["imageBase64"] = it.take(250000) }
            (clean["sortOrder"] as? Int)?.let { clean["sortOrder"] = it.coerceIn(0, 10000) }
            clean["updatedAt"] = FieldValue.serverTimestamp()
            awaitWrite(wsRef(wsId).collection("inspectionLicenses").document(licenseId).update(clean))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkspaceLicense(wsId: String, licenseId: String): Result<Unit> =
        deleteSimpleDoc(wsId, "inspectionLicenses", licenseId)

    suspend fun addCaseProjectPlan(wsId: String, memberUids: List<String>, plan: CaseProjectPlan): Result<String> {
        val id = newDocId("pln")
        val path = "workspaces/$wsId/cases/${plan.caseId}/projectPlans/$id"
        return try {
            val uid = requireUserId()
            require(plan.imageBase64.isNotBlank()) { "تصویر نقشه پروژه الزامی است." }
            awaitWrite(
                wsRef(wsId).collection("cases").document(plan.caseId)
                    .collection("projectPlans").document(id).set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "caseId" to plan.caseId,
                            "title" to plan.title.trim().take(240),
                            "imageBase64" to plan.imageBase64.take(250000),
                            "includeInReport" to plan.includeInReport,
                            "sortOrder" to plan.sortOrder.coerceIn(0, 10000),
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

    suspend fun updateCaseProjectPlan(wsId: String, caseId: String, planId: String, fields: Map<String, Any?>): Result<Unit> {
        val path = "workspaces/$wsId/cases/$caseId/projectPlans/$planId"
        return try {
            requireUserId()
            val clean = fields.filterValues { it != null }.toMutableMap()
            (clean["title"] as? String)?.let { clean["title"] = it.trim().take(240) }
            (clean["imageBase64"] as? String)?.let { clean["imageBase64"] = it.take(250000) }
            (clean["sortOrder"] as? Int)?.let { clean["sortOrder"] = it.coerceIn(0, 10000) }
            clean["updatedAt"] = FieldValue.serverTimestamp()
            awaitWrite(
                wsRef(wsId).collection("cases").document(caseId)
                    .collection("projectPlans").document(planId).update(clean)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCaseProjectPlan(wsId: String, caseId: String, planId: String): Result<Unit> {
        val path = "workspaces/$wsId/cases/$caseId/projectPlans/$planId"
        return try {
            requireUserId()
            awaitWrite(
                wsRef(wsId).collection("cases").document(caseId)
                    .collection("projectPlans").document(planId).delete()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCourse(wsId: String, memberUids: List<String>, course: TrainingCourse): Result<String> {
        val id = course.id.ifBlank { newDocId("crs") }
        val path = "workspaces/$wsId/courses/$id"
        return try {
            val uid = requireUserId()
            val ref = wsRef(wsId).collection("courses").document(id)
            if (course.id.isBlank()) {
                awaitWrite(
                    ref.set(
                        mapOf(
                            "workspaceId" to wsId,
                            "memberUids" to safeMemberUids(memberUids, uid),
                            "createdByUid" to uid,
                            "courseCode" to course.courseCode,
                            "title" to course.title,
                            "durationHours" to course.durationHours,
                            "periodShamsi" to course.periodShamsi,
                            "location" to course.location,
                            "instructorId" to course.instructorId,
                            "instructorUid" to course.instructorUid,
                            "instructorName" to course.instructorName,
                            "instructorSignatureBase64" to course.instructorSignatureBase64,
                            "minPassingScore" to course.minPassingScore,
                            "maxAbsences" to course.maxAbsences,
                            "validMonths" to course.validMonths,
                            "requirePaymentForCert" to course.requirePaymentForCert,
                            "totalSessions" to course.totalSessions,
                            "sessionDates" to course.sessionDates,
                            "attendees" to course.attendees.map { it.toMap() },
                            "courseExpenses" to course.courseExpenses.map { it.toMap() },
                            "instructorFee" to course.instructorFee,
                            "templateStyle" to course.templateStyle,
                            "certLayoutJson" to course.certLayoutJson,
                            "examDurationMinutes" to course.examDurationMinutes,
                            "examQuestions" to course.examQuestions.map { it.toMap() },
                            "sharedExamToken" to course.sharedExamToken,
                            "status" to course.status,
                            "clientId" to course.clientId,
                            "clientName" to course.clientName,
                            "invoiceNo" to course.invoiceNo.take(80),
                            "invoiceStage" to course.invoiceStage,
                            "pfUntilShamsi" to course.pfUntilShamsi,
                            "invoiceDateShamsi" to course.invoiceDateShamsi,
                            "invoiceDueShamsi" to course.invoiceDueShamsi,
                            "poNumber" to course.poNumber.take(120),
                            "paymentTerms" to course.paymentTerms.take(300),
                            "financialNote" to course.financialNote.take(1000),
                            "lineItems" to course.lineItems.map { it.toMap() },
                            "discount" to course.discount,
                            "subTotal" to course.subTotal,
                            "netAmount" to course.netAmount,
                            "vatAmount" to course.vatAmount,
                            "paidAmount" to course.paidAmount,
                            "payments" to course.payments.map { it.toMap() },
                            "courseInvoices" to course.courseInvoices.map { it.toMap() },
                            "contractId" to course.contractId.trim().take(128),
                            "contractCode" to course.contractCode.trim().take(60),
                            "contractTitle" to course.contractTitle.trim().take(240),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    ref.update(
                        mapOf(
                            "courseCode" to course.courseCode,
                            "title" to course.title,
                            "durationHours" to course.durationHours,
                            "periodShamsi" to course.periodShamsi,
                            "location" to course.location,
                            "instructorId" to course.instructorId,
                            "instructorUid" to course.instructorUid,
                            "instructorName" to course.instructorName,
                            "instructorSignatureBase64" to course.instructorSignatureBase64,
                            "minPassingScore" to course.minPassingScore,
                            "maxAbsences" to course.maxAbsences,
                            "validMonths" to course.validMonths,
                            "requirePaymentForCert" to course.requirePaymentForCert,
                            "totalSessions" to course.totalSessions,
                            "sessionDates" to course.sessionDates,
                            "attendees" to course.attendees.map { it.toMap() },
                            "courseExpenses" to course.courseExpenses.map { it.toMap() },
                            "instructorFee" to course.instructorFee,
                            "templateStyle" to course.templateStyle,
                            "certLayoutJson" to course.certLayoutJson,
                            "examDurationMinutes" to course.examDurationMinutes,
                            "examQuestions" to course.examQuestions.map { it.toMap() },
                            "sharedExamToken" to course.sharedExamToken,
                            "status" to course.status,
                            "clientId" to course.clientId,
                            "clientName" to course.clientName,
                            "invoiceNo" to course.invoiceNo.take(80),
                            "invoiceStage" to course.invoiceStage,
                            "pfUntilShamsi" to course.pfUntilShamsi,
                            "invoiceDateShamsi" to course.invoiceDateShamsi,
                            "invoiceDueShamsi" to course.invoiceDueShamsi,
                            "poNumber" to course.poNumber.take(120),
                            "paymentTerms" to course.paymentTerms.take(300),
                            "financialNote" to course.financialNote.take(1000),
                            "lineItems" to course.lineItems.map { it.toMap() },
                            "discount" to course.discount,
                            "subTotal" to course.subTotal,
                            "netAmount" to course.netAmount,
                            "vatAmount" to course.vatAmount,
                            "paidAmount" to course.paidAmount,
                            "payments" to course.payments.map { it.toMap() },
                            "courseInvoices" to course.courseInvoices.map { it.toMap() },
                            "contractId" to course.contractId.trim().take(128),
                            "contractCode" to course.contractCode.trim().take(60),
                            "contractTitle" to course.contractTitle.trim().take(240),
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

    suspend fun updateCourseFields(wsId: String, courseId: String, fields: Map<String, Any?>): Result<Unit> {
        val path = "workspaces/$wsId/courses/$courseId"
        return try {
            requireUserId()
            val clean = fields.filterValues { it != null }.toMutableMap()
            clean["updatedAt"] = FieldValue.serverTimestamp()
            awaitWrite(wsRef(wsId).collection("courses").document(courseId).update(clean))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createNonConformity(wsId: String, memberUids: List<String>, nc: NonConformity): Result<String> {
        val id = newDocId("nc")
        val path = "workspaces/$wsId/nonConformities/$id"
        return try {
            val uid = requireUserId()
            awaitWrite(
                wsRef(wsId).collection("nonConformities").document(id).set(
                    mapOf(
                        "workspaceId" to wsId,
                        "memberUids" to safeMemberUids(memberUids, uid),
                        "createdByUid" to uid,
                        "caseId" to nc.caseId,
                        "caseNo" to nc.caseNo,
                        "clientName" to nc.clientName,
                        "equipmentId" to nc.equipmentId,
                        "source" to nc.source.take(160),
                        "description" to nc.description.take(1000),
                        "note" to nc.note.take(1000),
                        "dueDateShamsi" to nc.dueDateShamsi,
                        "status" to nc.status,
                        "logs" to nc.logs.map { it.toMap() },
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

    suspend fun updateNonConformity(wsId: String, ncId: String, fields: Map<String, Any?>): Result<Unit> {
        val path = "workspaces/$wsId/nonConformities/$ncId"
        return try {
            requireUserId()
            val clean = fields.filterValues { it != null }.toMutableMap()
            clean["updatedAt"] = FieldValue.serverTimestamp()
            awaitWrite(wsRef(wsId).collection("nonConformities").document(ncId).update(clean))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createPettyCashTx(wsId: String, memberUids: List<String>, tx: PettyCashTx): Result<String> {
        val id = newDocId("pc")
        val path = "workspaces/$wsId/pettyCash/$id"
        return try {
            val uid = requireUserId()
            awaitWrite(
                wsRef(wsId).collection("pettyCash").document(id).set(
                    mapOf(
                        "workspaceId" to wsId,
                        "memberUids" to safeMemberUids(memberUids, uid),
                        "createdByUid" to uid,
                        "staffId" to tx.staffId,
                        "staffUid" to tx.staffUid,
                        "staffName" to tx.staffName,
                        "caseId" to tx.caseId,
                        "courseId" to tx.courseId,
                        "txType" to tx.txType,
                        "amount" to tx.amount.coerceAtLeast(0.0),
                        "description" to tx.description.take(400),
                        "dateShamsi" to tx.dateShamsi,
                        "approved" to tx.approved,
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

    suspend fun updatePettyCashTx(wsId: String, txId: String, approved: Boolean): Result<Unit> {
        val path = "workspaces/$wsId/pettyCash/$txId"
        return try {
            requireUserId()
            awaitWrite(
                wsRef(wsId).collection("pettyCash").document(txId).update(
                    mapOf("approved" to approved, "updatedAt" to FieldValue.serverTimestamp())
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

    suspend fun deleteCaseWithPhotos(wsId: String, caseId: String): Result<Unit> {
        val path = "workspaces/$wsId/cases/$caseId"
        return try {
            val uid = requireUserId()
            val caseRef = wsRef(wsId).collection("cases").document(caseId)
            val pQuery = caseRef.collection("photos").whereArrayContains("memberUids", uid)
            val photosSnap = withTimeoutOrNull(1_500L) { pQuery.get().await() } ?: pQuery.get(Source.CACHE).await()
            for (chunk in photosSnap.documents.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                awaitWrite(batch.commit())
            }
            val plQuery = caseRef.collection("projectPlans").whereArrayContains("memberUids", uid)
            val plansSnap = withTimeoutOrNull(1_500L) { plQuery.get().await() } ?: plQuery.get(Source.CACHE).await()
            for (chunk in plansSnap.documents.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                awaitWrite(batch.commit())
            }
            awaitWrite(caseRef.delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCourse(wsId: String, courseId: String): Result<Unit> =
        deleteSimpleDoc(wsId, "courses", courseId)

    suspend fun deleteNonConformity(wsId: String, ncId: String): Result<Unit> =
        deleteSimpleDoc(wsId, "nonConformities", ncId)

    suspend fun deleteEquipment(wsId: String, equipmentId: String): Result<Unit> =
        deleteSimpleDoc(wsId, "equipment", equipmentId)

    suspend fun deleteClient(wsId: String, clientId: String): Result<Unit> =
        deleteSimpleDoc(wsId, "clients", clientId)

    suspend fun deleteStaff(wsId: String, staffId: String): Result<Unit> =
        deleteSimpleDoc(wsId, "staff", staffId)

    suspend fun deletePettyCashTx(wsId: String, txId: String): Result<Unit> =
        deleteSimpleDoc(wsId, "pettyCash", txId)

    private suspend fun deleteSimpleDoc(wsId: String, subCollection: String, docId: String): Result<Unit> {
        val path = "workspaces/$wsId/$subCollection/$docId"
        return try {
            requireUserId()
            awaitWrite(wsRef(wsId).collection(subCollection).document(docId).delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearSubcollection(wsId: String, subCollection: String): Result<Int> {
        val path = "workspaces/$wsId/$subCollection"
        return try {
            val uid = requireUserId()
            val q = wsRef(wsId).collection(subCollection)
                .whereArrayContains("memberUids", uid)
            val snap = withTimeoutOrNull(1_500L) { q.get().await() } ?: q.get(Source.CACHE).await()
            if (subCollection == "cases") {
                for (caseDoc in snap.documents) {
                    val pq = caseDoc.reference.collection("photos")
                        .whereArrayContains("memberUids", uid)
                    val photosSnap = withTimeoutOrNull(1_500L) { pq.get().await() } ?: pq.get(Source.CACHE).await()
                    for (pChunk in photosSnap.documents.chunked(400)) {
                        val b = db.batch()
                        pChunk.forEach { b.delete(it.reference) }
                        awaitWrite(b.commit())
                    }
                    val plq = caseDoc.reference.collection("projectPlans")
                        .whereArrayContains("memberUids", uid)
                    val plansSnap = withTimeoutOrNull(1_500L) { plq.get().await() } ?: plq.get(Source.CACHE).await()
                    for (plChunk in plansSnap.documents.chunked(400)) {
                        val b = db.batch()
                        plChunk.forEach { b.delete(it.reference) }
                        awaitWrite(b.commit())
                    }
                }
            }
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

    // ==================== PUBLIC CERTIFICATE REGISTRY & ONLINE VERIFICATION ====================

    sealed class PublicCertificateLookupResult {
        data class Found(val certificate: PublicCertificate, val fromServer: Boolean) : PublicCertificateLookupResult()
        data class NotFound(val normalizedCode: String) : PublicCertificateLookupResult()
        data class Error(val message: String, val isConnectionError: Boolean = true) : PublicCertificateLookupResult()
    }

    data class PublicCertificateBatchResult(
        val total: Int,
        val serverConfirmedCount: Int,
        val queuedOfflineCount: Int,
        val failedCount: Int,
        val firstErrorMessage: String? = null
    ) {
        val succeededCount: Int get() = serverConfirmedCount + queuedOfflineCount
    }

    suspend fun publishPublicCertificate(
        cert: PublicCertificate,
        confirmTimeoutMs: Long = 8_000L
    ): Result<Boolean> {
        val docId = QrHelper.normalizeCertDocId(cert.certCode)
        if (docId.isBlank()) return Result.failure(IllegalArgumentException("شماره سریال گواهینامه معتبر نیست."))
        val safeWorkspaceId = cert.workspaceId.trim().take(128)
        if (safeWorkspaceId.isBlank()) {
            return Result.failure(IllegalArgumentException("شناسه شرکت برای ثبت گواهینامه نامعتبر است."))
        }
        val path = "publicCertificates/$docId"
        return try {
            val uid = requireUserId()
            val safeCertType = if (cert.certType.trim().equals("TRAINING", ignoreCase = true)) "TRAINING" else "INSPECTION"
            val safeWorkspaceName = cert.workspaceName.trim().ifBlank { "شرکت بازرسی فنی" }.take(160)
            val safeClientName = cert.clientName.trim().take(200)
            val safeHolderName = cert.holderName.trim()
                .ifBlank { safeClientName }
                .ifBlank { "دارنده گواهینامه" }
                .take(200)
            val safeTitle = cert.title.trim()
                .ifBlank {
                    if (safeCertType == "TRAINING") "گواهینامه دوره آموزشی" else "گزارش بازرسی فنی و گواهی ایمنی"
                }
                .take(240)
            val safeIssuedDate = cert.issuedDateShamsi.trim()
                .ifBlank { ShamsiCalendar.todayShamsi() }
                .take(24)
            val safeValidUntil = cert.validUntilShamsi.trim().take(24)
            val safeScoreOrResult = cert.scoreOrResult.trim().take(120)
            val safeDurationOrRef = cert.durationOrRef.trim().take(120)

            val mutableFields = mapOf(
                "certCode" to docId,
                "certType" to safeCertType,
                "workspaceName" to safeWorkspaceName,
                "holderName" to safeHolderName,
                "clientName" to safeClientName,
                "title" to safeTitle,
                "issuedDateShamsi" to safeIssuedDate,
                "validUntilShamsi" to safeValidUntil,
                "scoreOrResult" to safeScoreOrResult,
                "durationOrRef" to safeDurationOrRef,
                "revoked" to cert.revoked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val createFields = mutableFields + mapOf(
                "workspaceId" to safeWorkspaceId,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val ref = db.collection("publicCertificates").document(docId)
            val cacheSnap = runCatching { ref.get(Source.CACHE).await() }.getOrNull()
            val outcome: FirestoreWriteOutcome = if (cacheSnap?.exists() == true) {
                try {
                    awaitWrite(ref.update(mutableFields), timeoutMs = confirmTimeoutMs)
                } catch (updateErr: FirebaseFirestoreException) {
                    if (updateErr.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        awaitWrite(ref.set(createFields), timeoutMs = confirmTimeoutMs)
                    } else {
                        throw updateErr
                    }
                }
            } else {
                var serverExists: Boolean? = null
                var readFailure: Throwable? = null
                if (confirmTimeoutMs > 1_000L) {
                    try {
                        val serverSnap = CloudSyncHelper.awaitServerRead(
                            ref.get(Source.SERVER),
                            timeoutMs = minOf(confirmTimeoutMs, 6_000L)
                        )
                        serverExists = serverSnap.exists()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (err: Exception) {
                        readFailure = err
                    }
                }
                when (serverExists) {
                    true -> awaitWrite(ref.update(mutableFields), timeoutMs = confirmTimeoutMs)
                    false -> awaitWrite(ref.set(createFields), timeoutMs = confirmTimeoutMs)
                    null -> {
                        val fsErr = readFailure as? FirebaseFirestoreException
                        if (fsErr != null && fsErr.code != FirebaseFirestoreException.Code.UNAVAILABLE &&
                            fsErr.code != FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                        ) {
                            throw fsErr
                        }
                        // Offline or unreachable: queue set() locally instead of dropping the write
                        awaitWrite(ref.set(createFields), timeoutMs = minOf(confirmTimeoutMs, 400L))
                    }
                }
            }
            Result.success(outcome == FirestoreWriteOutcome.SyncedToServer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun publishPublicCertificatesBatch(
        certs: List<PublicCertificate>,
        confirmTimeoutMs: Long = 8_000L
    ): PublicCertificateBatchResult {
        var serverConfirmed = 0
        var queuedOffline = 0
        var failed = 0
        var firstError: String? = null
        var effectiveTimeout = confirmTimeoutMs
        for (cert in certs) {
            val res = publishPublicCertificate(cert, confirmTimeoutMs = effectiveTimeout)
            res.onSuccess { syncedToServer ->
                if (syncedToServer) {
                    serverConfirmed++
                } else {
                    queuedOffline++
                    // Avoid blocking subsequent items for seconds when server is offline/blocked
                    effectiveTimeout = 350L
                }
            }.onFailure { err ->
                failed++
                if (firstError == null) {
                    firstError = err.localizedMessage?.takeIf { it.isNotBlank() } ?: "خطا در ثبت گواهینامه"
                }
            }
        }
        return PublicCertificateBatchResult(
            total = certs.size,
            serverConfirmedCount = serverConfirmed,
            queuedOfflineCount = queuedOffline,
            failedCount = failed,
            firstErrorMessage = firstError
        )
    }

    suspend fun verifyPublicCertificateOnline(rawInput: String): PublicCertificateLookupResult {
        val extracted = QrHelper.extractCertCodeFromScan(rawInput)
        val docId = QrHelper.normalizeCertDocId(extracted)
        if (docId.isBlank()) {
            return PublicCertificateLookupResult.Error("کد سریال یا کد رهگیری واردشده معتبر نیست.", isConnectionError = false)
        }
        val ref = db.collection("publicCertificates").document(docId)
        return try {
            val serverSnap = CloudSyncHelper.awaitServerRead(ref.get(Source.SERVER), timeoutMs = 25_000L)
            val cert = serverSnap.toObject(PublicCertificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (cert != null && serverSnap.exists()) {
                PublicCertificateLookupResult.Found(cert, fromServer = true)
            } else {
                PublicCertificateLookupResult.NotFound(extracted.ifBlank { docId })
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Try cache only as secondary fallback if server unreachable
            try {
                val cacheSnap = ref.get(Source.CACHE).await()
                val cachedCert = cacheSnap.toObject(PublicCertificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (cachedCert != null && cacheSnap.exists()) {
                    return PublicCertificateLookupResult.Found(cachedCert, fromServer = false)
                }
            } catch (_: Exception) {
            }
            val msg = if (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                "عدم دسترسی به اینترنت جهت استعلام آنلاین از سرور. لطفاً اتصال شبکه را بررسی کنید."
            } else {
                "خطا در استعلام آنلاین: ${e.localizedMessage ?: "نامشخص"}"
            }
            PublicCertificateLookupResult.Error(msg, isConnectionError = true)
        }
    }

    // ==================== ONLINE EXAMS ====================

    fun observeWorkspacePublicExams(wsId: String, uid: String): Flow<List<PublicExam>> = flow {
        val path = "publicExams"
        emitAll(
            db.collection("publicExams")
                .whereArrayContains("memberUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    syncTracker?.reportSnapshot("publicExams", snap.metadata.isFromCache, snap.metadata.hasPendingWrites())
                    snap.toObjects(PublicExam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.workspaceId == wsId }
                }
                .catch { error ->
                    val fsErr = generateSequence<Throwable>(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        syncTracker?.reportStreamError("publicExams", fsErr ?: error)
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createPublicExamLink(
        wsId: String,
        workspaceName: String,
        memberUids: List<String>,
        course: TrainingCourse,
        attendee: CourseAttendee,
        attemptNumber: Int,
        createdAtShamsi: String
    ): Result<String> {
        val token = "EXM-${UUID.randomUUID().toString().replace("-", "").uppercase().take(12)}"
        val path = "publicExams/$token"
        return try {
            val uid = requireUserId()
            require(course.examQuestions.isNotEmpty()) { "ابتدا حداقل یک سوال آزمون تعریف کنید." }
            val publicQuestions = course.examQuestions.map { q ->
                PublicExamQuestion(
                    id = q.id,
                    prompt = q.prompt,
                    options = q.options,
                    points = q.points
                ).toMap()
            }
            awaitWrite(
                db.collection("publicExams").document(token).set(
                    mapOf(
                        "examToken" to token,
                        "sessionMode" to "INDIVIDUAL",
                        "workspaceId" to wsId,
                        "workspaceName" to workspaceName.ifBlank { "پرهام ایمن پرداز جنوب" }.take(160),
                        "memberUids" to memberUids.ifEmpty { listOf(uid) }.distinct(),
                        "createdByUid" to uid,
                        "courseId" to course.id,
                        "courseCode" to course.courseCode.take(60),
                        "courseTitle" to course.title.take(200),
                        "attendeeId" to attendee.attendeeId,
                        "attendeeName" to attendee.name.ifBlank { "فراگیر" }.take(200),
                        "attendeeNationalId" to attendee.nationalId.take(40),
                        "attemptNumber" to attemptNumber.coerceIn(1, 100),
                        "durationMinutes" to course.examDurationMinutes.coerceIn(1, 600),
                        "minPassingScore" to course.minPassingScore.coerceIn(0.0, 100.0),
                        "questions" to publicQuestions,
                        "status" to "OPEN",
                        "submitted" to false,
                        "answers" to emptyList<Int>(),
                        "score" to 0.0,
                        "correctCount" to 0,
                        "totalQuestions" to course.examQuestions.size,
                        "createdAtShamsi" to createdAtShamsi.take(40),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    data class SharedExamSyncResult(
        val token: String,
        val syncedCount: Int,
        val skippedNoNidNames: List<String>
    )

    suspend fun createOrSyncSharedPublicExam(
        wsId: String,
        workspaceName: String,
        memberUids: List<String>,
        course: TrainingCourse,
        createdAtShamsi: String,
        forceNewToken: Boolean = false
    ): Result<SharedExamSyncResult> {
        val token = if (forceNewToken || course.sharedExamToken.isBlank()) {
            "CRS-${UUID.randomUUID().toString().replace("-", "").uppercase().take(12)}"
        } else {
            course.sharedExamToken
        }
        val path = "publicExams/$token"
        return try {
            val uid = requireUserId()
            require(course.examQuestions.isNotEmpty()) { "ابتدا حداقل یک سوال آزمون تعریف کنید." }
            val cleanMembers = memberUids.ifEmpty { listOf(uid) }.distinct()
            val publicQuestions = course.examQuestions.map { q ->
                PublicExamQuestion(
                    id = q.id,
                    prompt = q.prompt,
                    options = q.options,
                    points = q.points
                ).toMap()
            }
            val parentRef = db.collection("publicExams").document(token)
            val existingParent = if (forceNewToken) null else runCatching { parentRef.get().await() }.getOrNull()
            if (existingParent != null && existingParent.exists()) {
                awaitWrite(
                    parentRef.update(
                        mapOf(
                            "memberUids" to cleanMembers,
                            "durationMinutes" to course.examDurationMinutes.coerceIn(1, 600),
                            "minPassingScore" to course.minPassingScore.coerceIn(0.0, 100.0),
                            "questions" to publicQuestions,
                            "totalQuestions" to course.examQuestions.size,
                            "status" to "OPEN",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWrite(
                    parentRef.set(
                        mapOf(
                            "examToken" to token,
                            "sessionMode" to "SHARED",
                            "workspaceId" to wsId,
                            "workspaceName" to workspaceName.ifBlank { "پرهام ایمن پرداز جنوب" }.take(160),
                            "memberUids" to cleanMembers,
                            "createdByUid" to uid,
                            "courseId" to course.id,
                            "courseCode" to course.courseCode.ifBlank { "CRS" }.take(60),
                            "courseTitle" to course.title.ifBlank { "دوره آموزشی" }.take(200),
                            "attendeeId" to "SHARED",
                            "attendeeName" to "همه فراگیران دوره",
                            "attendeeNationalId" to "",
                            "attemptNumber" to 1,
                            "durationMinutes" to course.examDurationMinutes.coerceIn(1, 600),
                            "minPassingScore" to course.minPassingScore.coerceIn(0.0, 100.0),
                            "questions" to publicQuestions,
                            "status" to "OPEN",
                            "submitted" to false,
                            "answers" to emptyList<Int>(),
                            "score" to 0.0,
                            "correctCount" to 0,
                            "totalQuestions" to course.examQuestions.size,
                            "createdAtShamsi" to createdAtShamsi.take(40),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }

            // Sync registered attendees to /publicExams/{token}/participants/{normalizedNationalId}
            val existingParticipantsSnap = runCatching {
                parentRef.collection("participants")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
            }.getOrNull()
            val existingByNid = existingParticipantsSnap?.documents?.associateBy { it.id }.orEmpty()

            var syncedCount = 0
            val skippedNoNid = mutableListOf<String>()
            for (att in course.attendees) {
                val normNid = ExamMessagingHelper.normalizeNationalId(att.nationalId)
                if (normNid.isBlank()) {
                    skippedNoNid.add(att.name.ifBlank { "فراگیر" })
                    continue
                }
                val partRef = parentRef.collection("participants").document(normNid)
                val safeName = att.name.ifBlank { "فراگیر" }.take(200)
                val safeAttId = att.attendeeId.ifBlank { "att_$normNid" }.take(128)
                val existingDoc = existingByNid[normNid]

                if (existingDoc != null && existingDoc.exists() && existingDoc.getString("attendeeId") == safeAttId) {
                    val prevName = existingDoc.getString("attendeeName").orEmpty()
                    val prevMembers = (existingDoc.get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                    if (prevName != safeName || prevMembers.toSet() != cleanMembers.toSet()) {
                        awaitWrite(
                            partRef.update(
                                mapOf(
                                    "attendeeName" to safeName,
                                    "memberUids" to cleanMembers,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        )
                    }
                } else {
                    if (existingDoc != null && existingDoc.exists()) {
                        awaitWrite(partRef.delete())
                    }
                    val initialAttempt = ((att.examAttempts.maxOfOrNull { it.attemptNumber } ?: 0) + 1).coerceIn(1, 100)
                    awaitWrite(
                        partRef.set(
                            mapOf(
                                "examToken" to token,
                                "nationalId" to normNid,
                                "workspaceId" to wsId,
                                "memberUids" to cleanMembers,
                                "createdByUid" to uid,
                                "courseId" to course.id,
                                "attendeeId" to safeAttId,
                                "attendeeName" to safeName,
                                "attemptNumber" to initialAttempt,
                                "status" to "OPEN",
                                "submitted" to false,
                                "answers" to emptyList<Int>(),
                                "score" to 0.0,
                                "correctCount" to 0,
                                "totalQuestions" to course.examQuestions.size.coerceIn(0, 200),
                                "createdAtShamsi" to createdAtShamsi.take(40),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    )
                }
                syncedCount++
            }

            Result.success(SharedExamSyncResult(token, syncedCount, skippedNoNid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSharedPublicExamConfig(
        examToken: String,
        course: TrainingCourse
    ): Result<Unit> {
        if (examToken.isBlank() || course.examQuestions.isEmpty()) return Result.success(Unit)
        val path = "publicExams/$examToken"
        return try {
            requireUserId()
            val publicQuestions = course.examQuestions.map { q ->
                PublicExamQuestion(
                    id = q.id,
                    prompt = q.prompt,
                    options = q.options,
                    points = q.points
                ).toMap()
            }
            awaitWrite(
                db.collection("publicExams").document(examToken).update(
                    mapOf(
                        "durationMinutes" to course.examDurationMinutes.coerceIn(1, 600),
                        "minPassingScore" to course.minPassingScore.coerceIn(0.0, 100.0),
                        "questions" to publicQuestions,
                        "totalQuestions" to course.examQuestions.size.coerceIn(0, 200),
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

    suspend fun resetParticipantForRetake(
        wsId: String,
        memberUids: List<String>,
        examToken: String,
        courseId: String,
        attendee: CourseAttendee,
        nextAttemptNumber: Int,
        totalQuestions: Int,
        createdAtShamsi: String
    ): Result<String> {
        val normNid = ExamMessagingHelper.normalizeNationalId(attendee.nationalId)
        if (normNid.isBlank()) {
            return Result.failure(IllegalArgumentException("کد ملی معتبر برای فراگیر ثبت نشده است."))
        }
        val path = "publicExams/$examToken/participants/$normNid"
        return try {
            val uid = requireUserId()
            val cleanMembers = memberUids.ifEmpty { listOf(uid) }.distinct()
            val safeName = attendee.name.ifBlank { "فراگیر" }.take(200)
            val safeAttId = attendee.attendeeId.ifBlank { "att_$normNid" }.take(128)
            val attempt = nextAttemptNumber.coerceIn(1, 100)
            val partRef = db.collection("publicExams").document(examToken)
                .collection("participants").document(normNid)
            val existing = runCatching { partRef.get().await() }.getOrNull()
            if (existing != null && existing.exists() && existing.getString("attendeeId") == safeAttId) {
                awaitWrite(
                    partRef.update(
                        mapOf(
                            "attendeeName" to safeName,
                            "attemptNumber" to attempt,
                            "status" to "OPEN",
                            "submitted" to false,
                            "answers" to emptyList<Int>(),
                            "score" to 0.0,
                            "correctCount" to 0,
                            "totalQuestions" to totalQuestions.coerceIn(0, 200),
                            "gradedByUid" to "",
                            "submittedAt" to null,
                            "memberUids" to cleanMembers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                if (existing != null && existing.exists()) {
                    awaitWrite(partRef.delete())
                }
                awaitWrite(
                    partRef.set(
                        mapOf(
                            "examToken" to examToken,
                            "nationalId" to normNid,
                            "workspaceId" to wsId,
                            "memberUids" to cleanMembers,
                            "createdByUid" to uid,
                            "courseId" to courseId,
                            "attendeeId" to safeAttId,
                            "attendeeName" to safeName,
                            "attemptNumber" to attempt,
                            "status" to "OPEN",
                            "submitted" to false,
                            "answers" to emptyList<Int>(),
                            "score" to 0.0,
                            "correctCount" to 0,
                            "totalQuestions" to totalQuestions.coerceIn(0, 200),
                            "createdAtShamsi" to createdAtShamsi.take(40),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }
            Result.success(normNid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markSharedParticipantGraded(
        examToken: String,
        nationalId: String,
        score: Double,
        correctCount: Int,
        totalQuestions: Int
    ): Result<Unit> {
        val normNid = ExamMessagingHelper.normalizeNationalId(nationalId)
        if (examToken.isBlank() || normNid.isBlank()) return Result.success(Unit)
        val path = "publicExams/$examToken/participants/$normNid"
        return try {
            val uid = requireUserId()
            awaitWrite(
                db.collection("publicExams").document(examToken)
                    .collection("participants").document(normNid)
                    .update(
                        mapOf(
                            "status" to "GRADED",
                            "score" to score.coerceIn(0.0, 100.0),
                            "correctCount" to correctCount.coerceIn(0, 200),
                            "totalQuestions" to totalQuestions.coerceIn(0, 200),
                            "gradedByUid" to uid,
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

    fun observeSharedExamParticipants(examToken: String, uid: String): Flow<List<PublicExamParticipant>> = flow {
        val path = "publicExams/$examToken/participants"
        val streamKey = "examParticipants:$examToken"
        emitAll(
            db.collection("publicExams").document(examToken)
                .collection("participants")
                .whereArrayContains("memberUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    syncTracker?.reportSnapshot(streamKey, snap.metadata.isFromCache, snap.metadata.hasPendingWrites())
                    snap.toObjects(PublicExamParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence<Throwable>(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        syncTracker?.reportStreamError(streamKey, fsErr ?: error)
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchSharedExamParticipantsFromServer(examToken: String): Result<List<PublicExamParticipant>> {
        if (examToken.isBlank()) return Result.success(emptyList())
        val path = "publicExams/$examToken/participants"
        return try {
            val uid = requireUserId()
            val snap = CloudSyncHelper.awaitServerRead(
                db.collection("publicExams").document(examToken)
                    .collection("participants")
                    .whereArrayContains("memberUids", uid)
                    .get(Source.SERVER),
                timeoutMs = 25_000L
            )
            val list = snap.toObjects(PublicExamParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun revokePublicExam(examToken: String): Result<Unit> {
        if (examToken.isBlank()) return Result.success(Unit)
        val path = "publicExams/$examToken"
        return try {
            requireUserId()
            awaitWrite(
                db.collection("publicExams").document(examToken).update(
                    mapOf(
                        "status" to "REVOKED",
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

    suspend fun markPublicExamGraded(
        examToken: String,
        score: Double,
        correctCount: Int,
        totalQuestions: Int
    ): Result<Unit> {
        val path = "publicExams/$examToken"
        return try {
            val uid = requireUserId()
            awaitWrite(
                db.collection("publicExams").document(examToken).update(
                    mapOf(
                        "status" to "GRADED",
                        "score" to score.coerceIn(0.0, 100.0),
                        "correctCount" to correctCount.coerceAtLeast(0),
                        "totalQuestions" to totalQuestions.coerceAtLeast(0),
                        "gradedByUid" to uid,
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

    suspend fun fetchPublicExamsForCourseFromServer(wsId: String, courseId: String): Result<List<PublicExam>> {
        val path = "publicExams"
        return try {
            val uid = requireUserId()
            val snap = CloudSyncHelper.awaitServerRead(
                db.collection("publicExams")
                    .whereArrayContains("memberUids", uid)
                    .get(Source.SERVER),
                timeoutMs = 25_000L
            )
            val list = snap.toObjects(PublicExam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.workspaceId == wsId && it.courseId == courseId }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
