package com.example.data

import android.os.SystemClock
import com.example.R
import com.example.model.CommissionMode
import com.example.model.ServiceTemplate
import com.example.model.StaffPermission
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.Workspace
import com.example.model.WorkspaceInvite
import com.example.util.CloudProbeResult
import com.example.util.CloudSyncHelper
import com.example.util.CloudSyncTracker
import com.example.util.OperationType
import com.example.util.RestDocCheckResult
import com.example.util.handleFirestoreError
import com.example.util.toPersianFirestoreMessage
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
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

sealed interface RegistrationLockState {
    data object Checking : RegistrationLockState
    data object AvailableUnclaimed : RegistrationLockState
    data object LockedByAdmin : RegistrationLockState
    data class OfflineRequired(val message: String) : RegistrationLockState
}

class WorkspaceRepository(
    private val db: FirebaseFirestore,
    private val syncTracker: CloudSyncTracker? = null
) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("کاربر وارد حساب گوگل نشده است.")

    private suspend fun <T> awaitWrite(task: Task<T>, timeoutMs: Long = 12_000L) =
        CloudSyncHelper.awaitFirestoreWrite(
            task = task,
            timeoutMs = timeoutMs,
            onQueuedOffline = { syncTracker?.reportQueuedOfflineWrite() },
            onSynced = { syncTracker?.reportServerWriteConfirmed() },
            onSyncError = { err -> syncTracker?.reportStreamError("write", err) }
        )

    suspend fun nudgeNetworkEnable() {
        withTimeoutOrNull(4_000L) {
            runCatching { db.enableNetwork().await() }
        }
    }

    private suspend fun getCachedOrFreshToken(forceRefresh: Boolean): String? {
        val user = auth.currentUser ?: return null
        if (forceRefresh) {
            val refreshed = withTimeoutOrNull(15_000L) {
                runCatching { user.getIdToken(true).await()?.token }.getOrNull()
            }
            if (!refreshed.isNullOrBlank()) return refreshed
        }
        return withTimeoutOrNull(6_000L) {
            runCatching { user.getIdToken(false).await()?.token }.getOrNull()
        }
    }

    suspend fun refreshAuthToken(): Boolean {
        val user = auth.currentUser ?: return false
        return withTimeoutOrNull(15_000L) {
            runCatching {
                user.getIdToken(true).await()
                true
            }.getOrDefault(false)
        } ?: false
    }

    suspend fun forceReconnectAndProbe(wsId: String): CloudProbeResult {
        syncTracker?.setCheckingServer(true)
        val startedAt = SystemClock.elapsedRealtime()
        return try {
            val user = auth.currentUser
                ?: return CloudProbeResult.AuthExpired("نشست حساب گوگل یافت نشد؛ لطفاً دوباره وارد شوید.").also {
                    syncTracker?.reportProbeResult(it)
                }

            nudgeNetworkEnable()
            val token = getCachedOrFreshToken(forceRefresh = false)

            val flushed = withTimeoutOrNull(12_000L) {
                db.waitForPendingWrites().await()
                true
            } ?: false

            val wsSnap = withTimeoutOrNull(18_000L) {
                db.collection("workspaces").document(wsId).get(Source.SERVER).await()
            }
            if (wsSnap != null) {
                val latency = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
                val res = CloudProbeResult.Synced(latencyMs = latency, pendingFlushed = flushed)
                syncTracker?.reportProbeResult(res)
                return res
            }

            // Fallback: verify Firestore connectivity over standard HTTPS REST (handles VPN/proxy setups where gRPC stalls)
            val projectId = db.app.options.projectId.orEmpty()
            val databaseId = runCatching {
                db.app.applicationContext.getString(R.string.firestore_database_id)
            }.getOrDefault("")
            val res = when (
                val rest = CloudSyncHelper.probeFirestoreDocumentViaRest(
                    projectId = projectId,
                    databaseId = databaseId,
                    documentPath = "workspaces/$wsId",
                    idToken = token
                )
            ) {
                RestDocCheckResult.Exists, RestDocCheckResult.NotFound -> {
                    runCatching { withTimeoutOrNull(3_000L) { db.disableNetwork().await() } }
                    runCatching { withTimeoutOrNull(4_000L) { db.enableNetwork().await() } }
                    val flushedAfterBounce = withTimeoutOrNull(6_000L) {
                        db.waitForPendingWrites().await()
                        true
                    } ?: flushed
                    val latency = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
                    CloudProbeResult.Synced(latencyMs = latency, pendingFlushed = flushedAfterBounce)
                }
                RestDocCheckResult.Unauthenticated -> {
                    val freshToken = getCachedOrFreshToken(forceRefresh = true)
                    val retryRest = if (freshToken != null) {
                        CloudSyncHelper.probeFirestoreDocumentViaRest(
                            projectId = projectId,
                            databaseId = databaseId,
                            documentPath = "workspaces/$wsId",
                            idToken = freshToken
                        )
                    } else {
                        RestDocCheckResult.Unauthenticated
                    }
                    if (retryRest is RestDocCheckResult.Exists || retryRest is RestDocCheckResult.NotFound) {
                        val latency = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
                        CloudProbeResult.Synced(latencyMs = latency, pendingFlushed = flushed)
                    } else {
                        CloudProbeResult.AuthExpired("نشست ورود گوگل منقضی شده است؛ یک‌بار خارج شده و مجدداً وارد شوید.")
                    }
                }
                RestDocCheckResult.PermissionDenied ->
                    CloudProbeResult.PermissionDenied("دسترسی به این فضای کاری یا سند رد شد. از هم‌نسخه بودن برنامه روی هر دو دستگاه مطمئن شوید.")
                is RestDocCheckResult.Failed ->
                    CloudProbeResult.NetworkOrVpnBlocked(
                        "پاسخی از سرور فایربیس دریافت نشد (${rest.message})."
                    )
            }
            syncTracker?.reportProbeResult(res)
            res
        } catch (e: CancellationException) {
            syncTracker?.setCheckingServer(false)
            throw e
        } catch (e: Exception) {
            val fsErr = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            val res = when (fsErr?.code) {
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    CloudProbeResult.AuthExpired("نشست ورود گوگل منقضی شده است؛ یک‌بار خارج شده و مجدداً وارد شوید.")
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    CloudProbeResult.PermissionDenied("دسترسی به این فضای کاری یا سند رد شد. از هم‌نسخه بودن برنامه روی هر دو دستگاه مطمئن شوید.")
                else ->
                    CloudProbeResult.NetworkOrVpnBlocked(e.toPersianFirestoreMessage())
            }
            syncTracker?.reportProbeResult(res)
            res
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    syncTracker?.reportSnapshot("userProfile", snap.metadata.isFromCache, snap.metadata.hasPendingWrites())
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        syncTracker?.reportStreamError("userProfile", fsErr ?: error)
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeWorkspaces(uid: String): Flow<List<Workspace>> = flow {
        val path = "workspaces"
        emitAll(
            db.collection("workspaces")
                .whereArrayContains("memberUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    syncTracker?.reportSnapshot("workspaces", snap.metadata.isFromCache, snap.metadata.hasPendingWrites())
                    snap.toObjects(Workspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        syncTracker?.reportStreamError("workspaces", fsErr ?: error)
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyInvites(uid: String): Flow<List<WorkspaceInvite>> = flow {
        val path = "workspaceInvites"
        emitAll(
            db.collection("workspaceInvites")
                .whereEqualTo("createdByUid", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    syncTracker?.reportSnapshot("myInvites", snap.metadata.isFromCache, snap.metadata.hasPendingWrites())
                    snap.toObjects(WorkspaceInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        syncTracker?.reportStreamError("myInvites", fsErr ?: error)
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    companion object {
        private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        private val INV_TOKEN_REGEX = Regex("(?:PIP|INV)[_-][A-Za-z0-9_-]{4,64}", RegexOption.IGNORE_CASE)

        fun normalizeInviteCode(raw: String): String {
            if (raw.isBlank()) return ""
            val sb = StringBuilder(raw.length)
            for (ch in raw) {
                when (ch) {
                    in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                    in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                    '\u200B', '\u200C', '\u200D', '\u200E', '\u200F',
                    '\u202A', '\u202B', '\u202C', '\u202D', '\u202E',
                    '\u2066', '\u2067', '\u2068', '\u2069', '\uFEFF' -> Unit
                    '\u2010', '\u2011', '\u2012', '\u2013', '\u2014', '\u2015', '\u2212', 'ـ' -> sb.append('-')
                    else -> sb.append(ch)
                }
            }
            val cleaned = sb.toString()
                .replace(Regex("\\s*-\\s*"), "-")
                .trim()
            val embedded = INV_TOKEN_REGEX.find(cleaned)?.value
            val candidate = (embedded ?: cleaned.replace(Regex("\\s+"), ""))
            return candidate.uppercase()
        }

        fun safeUserDisplayName(user: FirebaseUser, explicitName: String = ""): String {
            val candidate = explicitName.trim().takeIf { it.isNotBlank() }
                ?: user.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }
                ?: "کاربر پرهام"
            return candidate.take(120)
        }

        fun safeUserEmail(user: FirebaseUser, explicitEmail: String = ""): String {
            return explicitEmail.trim().ifBlank { user.email.orEmpty().trim() }.take(200)
        }
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = try {
                CloudSyncHelper.awaitServerRead(docRef.get(Source.SERVER), timeoutMs = 15_000L)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                docRef.get().await()
            }
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to user.uid,
                    "displayName" to safeUserDisplayName(user),
                    "email" to safeUserEmail(user),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                awaitWrite(docRef.set(payload))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun upsertUserActiveWorkspace(
        user: FirebaseUser,
        workspaceId: String,
        explicitDisplayName: String = "",
        explicitEmail: String = ""
    ) {
        val docRef = db.collection("users").document(user.uid)
        val snap = try {
            CloudSyncHelper.awaitServerRead(docRef.get(Source.SERVER), timeoutMs = 15_000L)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            runCatching { docRef.get().await() }.getOrNull()
        }
        if (snap != null && snap.exists()) {
            try {
                awaitWrite(
                    docRef.update(
                        mapOf(
                            "activeWorkspaceId" to workspaceId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fsErr = generateSequence<Throwable>(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr?.code != FirebaseFirestoreException.Code.NOT_FOUND) throw e
            }
        }
        awaitWrite(
            docRef.set(
                mapOf(
                    "userId" to user.uid,
                    "displayName" to safeUserDisplayName(user, explicitDisplayName),
                    "email" to safeUserEmail(user, explicitEmail),
                    "activeWorkspaceId" to workspaceId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        )
    }

    suspend fun setActiveWorkspace(uid: String, workspaceId: String): Result<Unit> {
        val path = "users/$uid"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("کاربر وارد حساب گوگل نشده است.")
            require(uid == user.uid)
            upsertUserActiveWorkspace(user, workspaceId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun checkServerRegistrationLock(uid: String): RegistrationLockState {
        // Fast local cache check so returning members never get blocked by network startup
        val cachedWs = runCatching {
            db.collection("workspaces")
                .whereArrayContains("memberUids", uid)
                .limit(1)
                .get(Source.CACHE)
                .await()
        }.getOrNull()
        if (cachedWs != null && !cachedWs.isEmpty) {
            return RegistrationLockState.LockedByAdmin
        }

        return try {
            val lockSnap = CloudSyncHelper.awaitServerRead(
                db.collection("appConfig").document("adminLock").get(Source.SERVER),
                timeoutMs = 15_000L
            )
            if (lockSnap.exists()) {
                RegistrationLockState.LockedByAdmin
            } else {
                val ownWsSnap = CloudSyncHelper.awaitServerRead(
                    db.collection("workspaces")
                        .whereArrayContains("memberUids", uid)
                        .limit(1)
                        .get(Source.SERVER),
                    timeoutMs = 15_000L
                )
                if (!ownWsSnap.isEmpty) {
                    RegistrationLockState.LockedByAdmin
                } else {
                    RegistrationLockState.AvailableUnclaimed
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fsErr = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return RegistrationLockState.LockedByAdmin
            }
            // Fallback over standard HTTPS REST in case gRPC stalls on the active VPN/proxy
            val projectId = db.app.options.projectId.orEmpty()
            val databaseId = runCatching {
                db.app.applicationContext.getString(R.string.firestore_database_id)
            }.getOrDefault("")
            val token = getCachedOrFreshToken(forceRefresh = false)
            val lockRest = CloudSyncHelper.probeFirestoreDocumentViaRest(
                projectId = projectId,
                databaseId = databaseId,
                documentPath = "appConfig/adminLock",
                idToken = token
            )
            when (lockRest) {
                RestDocCheckResult.Exists, RestDocCheckResult.PermissionDenied ->
                    RegistrationLockState.LockedByAdmin
                RestDocCheckResult.NotFound -> {
                    val memberRest = CloudSyncHelper.probeWorkspaceMembershipViaRest(
                        projectId = projectId,
                        databaseId = databaseId,
                        uid = uid,
                        idToken = token
                    )
                    when (memberRest) {
                        RestDocCheckResult.Exists, RestDocCheckResult.PermissionDenied ->
                            RegistrationLockState.LockedByAdmin
                        RestDocCheckResult.NotFound ->
                            RegistrationLockState.AvailableUnclaimed
                        else -> RegistrationLockState.OfflineRequired(
                            "برای اولین ورود و استعلام آنلاین قفل مدیر سیستم، اتصال اینترنت لازم است. پس از ورود اول، نرم‌افزار بدون اینترنت نیز کار می‌کند."
                        )
                    }
                }
                else -> RegistrationLockState.OfflineRequired(
                    "برای اولین ورود و استعلام آنلاین قفل مدیر سیستم، اتصال اینترنت لازم است. پس از ورود اول، نرم‌افزار بدون اینترنت نیز کار می‌کند."
                )
            }
        }
    }

    suspend fun ensureAdminLockIfOwner(workspace: Workspace) {
        val uid = auth.currentUser?.uid ?: return
        if (uid != workspace.ownerUid) return
        try {
            val lockRef = db.collection("appConfig").document("adminLock")
            val snap = lockRef.get(Source.SERVER).await()
            if (!snap.exists()) {
                lockRef.set(
                    mapOf(
                        "locked" to true,
                        "adminUid" to uid,
                        "workspaceId" to workspace.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Silently ignore when offline; will lock automatically on next online session
        }
    }

    suspend fun getAdminLockWorkspaceId(): String? {
        return try {
            val lockRef = db.collection("appConfig").document("adminLock")
            val snap = withTimeoutOrNull(10_000L) {
                runCatching { lockRef.get(Source.SERVER).await() }.getOrNull()
            } ?: runCatching { lockRef.get().await() }.getOrNull()
            snap?.getString("workspaceId")?.trim()?.takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun refreshServerSessionSnapshots(uid: String) {
        withTimeoutOrNull(12_000L) {
            runCatching { db.collection("users").document(uid).get(Source.SERVER).await() }
        }
        withTimeoutOrNull(12_000L) {
            runCatching {
                db.collection("workspaces")
                    .whereArrayContains("memberUids", uid)
                    .get(Source.SERVER)
                    .await()
            }
        }
    }

    suspend fun deleteExtraWorkspace(
        targetWorkspace: Workspace,
        activeWorkspaceId: String
    ): Result<Unit> {
        val wsId = targetWorkspace.id
        val path = "workspaces/$wsId"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("کاربر وارد حساب گوگل نشده است.")
            val uid = user.uid
            require(wsId.isNotBlank()) { "شناسه فضای کاری نامعتبر است." }
            require(wsId != activeWorkspaceId) { "امکان حذف فضای کاری فعال فعلی وجود ندارد." }
            require(uid == targetWorkspace.ownerUid) { "فقط سازنده و مالک اصلی فضای کاری می‌تواند آن را از سرور حذف کند." }

            suspend fun deleteDocRefs(refs: List<DocumentReference>) {
                for (chunk in refs.chunked(400)) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it) }
                    awaitWrite(batch.commit())
                }
            }

            val wsRef = db.collection("workspaces").document(wsId)

            val casesSnap = CloudSyncHelper.awaitServerRead(
                wsRef.collection("cases").whereArrayContains("memberUids", uid).get(Source.SERVER),
                timeoutMs = 20_000L
            )
            for (cDoc in casesSnap.documents) {
                val photosSnap = cDoc.reference.collection("photos")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                deleteDocRefs(photosSnap.documents.map { it.reference })
                val plansSnap = cDoc.reference.collection("projectPlans")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                deleteDocRefs(plansSnap.documents.map { it.reference })
            }
            deleteDocRefs(casesSnap.documents.map { it.reference })

            val contractsSnap = CloudSyncHelper.awaitServerRead(
                wsRef.collection("contracts").whereArrayContains("memberUids", uid).get(Source.SERVER),
                timeoutMs = 20_000L
            )
            val contractSubCols = listOf("statements", "subcontracts", "subcontractStatements", "dailyLogs")
            for (ctDoc in contractsSnap.documents) {
                for (subCol in contractSubCols) {
                    val subSnap = ctDoc.reference.collection(subCol)
                        .whereArrayContains("memberUids", uid)
                        .get()
                        .await()
                    deleteDocRefs(subSnap.documents.map { it.reference })
                }
            }
            deleteDocRefs(contractsSnap.documents.map { it.reference })

            val memberCols = listOf(
                "clients", "staff", "services", "equipment", "inspectionLicenses", "courses",
                "nonConformities", "pettyCash", "officeLetters",
                "leaveRequests", "meetingMinutes", "officeTasks"
            )
            for (col in memberCols) {
                val snap = wsRef.collection(col)
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                deleteDocRefs(snap.documents.map { it.reference })
            }

            val financeCols = listOf("cheques", "suppliers", "purchases", "payrollRuns", "bankAccounts", "staffLoans", "fixedAssets")
            for (col in financeCols) {
                runCatching {
                    val snap = wsRef.collection(col)
                        .whereArrayContains("financeUids", uid)
                        .get()
                        .await()
                    deleteDocRefs(snap.documents.map { it.reference })
                }
            }

            val invSnap = db.collection("workspaceInvites")
                .whereEqualTo("createdByUid", uid)
                .get()
                .await()
            deleteDocRefs(
                invSnap.documents
                    .filter { it.getString("workspaceId") == wsId }
                    .map { it.reference }
            )

            val examsSnap = db.collection("publicExams")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            for (exDoc in examsSnap.documents) {
                if (exDoc.getString("workspaceId") != wsId) continue
                val partSnap = exDoc.reference.collection("participants")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                deleteDocRefs(partSnap.documents.map { it.reference })
                awaitWrite(exDoc.reference.delete())
            }

            // Delete publicSites/main before deleting wsRef if it belongs to the removed workspace
            runCatching {
                val siteRef = db.collection("publicSites").document("main")
                val siteSnap = runCatching { siteRef.get(Source.SERVER).await() }.getOrNull()
                    ?: siteRef.get().await()
                if (siteSnap.exists() && siteSnap.getString("workspaceId") == wsId) {
                    awaitWrite(siteRef.delete())
                }
            }

            awaitWrite(wsRef.delete())
            if (activeWorkspaceId.isNotBlank()) {
                upsertUserActiveWorkspace(user, activeWorkspaceId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createWorkspace(
        companyName: String,
        displayName: String,
        email: String
    ): Result<String> {
        val wsId = "ws_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "workspaces/$wsId"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("کاربر وارد حساب گوگل نشده است.")
            val uid = user.uid
            val lockRef = db.collection("appConfig").document("adminLock")
            val existingLock = CloudSyncHelper.awaitServerRead(lockRef.get(Source.SERVER), timeoutMs = 25_000L)
            if (existingLock.exists()) {
                return Result.failure(
                    IllegalStateException("مدیر سیستم قبلاً ثبت و قفل شده است. در این دستگاه فقط با کد دعوت می‌توانید وارد شوید.")
                )
            }
            ensureUserProfile(user).getOrThrow()

            val cleanName = companyName.trim().ifBlank { "پرهام ایمن پرداز جنوب" }.take(160)
            val wsRef = db.collection("workspaces").document(wsId)
            val wsPayload = mapOf(
                "name" to cleanName,
                "ownerUid" to uid,
                "memberUids" to listOf(uid),
                "adminUids" to listOf(uid),
                "accountantUids" to emptyList<String>(),
                "inspectorUids" to emptyList<String>(),
                "instructorUids" to emptyList<String>(),
                "vatPercent" to 10.0,
                "defaultCommPercent" to 25.0,
                "certPrefix" to "PIP",
                "certNextSeq" to 1001,
                "certIncludeYear" to true,
                "useDigitalStampOnPdf" to true,
                "terms" to "۱. این سند مطابق استانداردهای ایمنی و حفاظت فنی صادر شده است.\n۲. اعتبار گواهینامه منوط به عدم تغییر کاربری یا ساختار تجهیز است.",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val lockPayload = mapOf(
                "locked" to true,
                "adminUid" to uid,
                "workspaceId" to wsId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            // Batch 1: Atomically create workspace + global adminLock
            val lockBatch = db.batch()
            lockBatch.set(wsRef, wsPayload)
            lockBatch.set(lockRef, lockPayload)
            lockBatch.commit().await()

            // Batch 2: Seed default services, owner staff profile, and activeWorkspaceId
            val batch = db.batch()
            DefaultTemplates.defaultServices(wsId, uid).forEach { svc ->
                val svcRef = wsRef.collection("services").document("svc_${svc.code}")
                batch.set(
                    svcRef,
                    mapOf(
                        "workspaceId" to wsId,
                        "memberUids" to listOf(uid),
                        "createdByUid" to uid,
                        "code" to svc.code,
                        "name" to svc.name,
                        "category" to svc.category,
                        "reportTitle" to svc.reportTitle,
                        "subItems" to svc.subItems.map { it.toMap() },
                        "specFields" to svc.specFields.map { it.toMap() },
                        "tests" to svc.tests.map { it.toMap() },
                        "sections" to svc.sections.map { it.toMap() },
                        "customDefined" to false,
                        "moadianServiceId" to svc.moadianServiceId.trim().take(40),
                        "vatExempt" to svc.vatExempt,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val safeOwnerName = displayName.trim().ifBlank { "مدیرعامل" }.take(160)
            val safeOwnerEmail = safeUserEmail(user, email)
            val staffRef = wsRef.collection("staff").document("st_$uid")
            batch.set(
                staffRef,
                mapOf(
                    "workspaceId" to wsId,
                    "memberUids" to listOf(uid),
                    "createdByUid" to uid,
                    "uid" to uid,
                    "name" to safeOwnerName,
                    "email" to safeOwnerEmail,
                    "role" to UserRole.ADMIN.name,
                    "roles" to listOf(UserRole.ADMIN.name),
                    "commissionMode" to CommissionMode.PERCENT_GROSS.name,
                    "commissionRate" to 25.0,
                    "partnerSharePercent" to 100.0,
                    "pettyCashBalance" to 0.0,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            upsertUserActiveWorkspace(user, wsId, safeOwnerName, safeOwnerEmail)
            Result.success(wsId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createInvite(workspace: Workspace, role: UserRole): Result<String> {
        val code = "PIP-${UUID.randomUUID().toString().replace("-", "").uppercase().take(6)}"
        val path = "workspaceInvites/$code"
        return try {
            val uid = requireUserId()
            awaitWrite(
                db.collection("workspaceInvites").document(code).set(
                    mapOf(
                        "workspaceId" to workspace.id,
                        "workspaceName" to workspace.name,
                        "role" to role.name,
                        "createdByUid" to uid,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deactivateInvite(inviteId: String): Result<Unit> {
        val path = "workspaceInvites/$inviteId"
        return try {
            requireUserId()
            awaitWrite(
                db.collection("workspaceInvites").document(inviteId).update(
                    mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp())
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

    suspend fun joinWorkspaceByInvite(
        inviteCode: String,
        displayName: String,
        email: String
    ): Result<String> {
        val cleanCode = normalizeInviteCode(inviteCode)
        val invPath = "workspaceInvites/$cleanCode"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("کاربر وارد حساب گوگل نشده است.")
            val uid = user.uid
            require(
                cleanCode.isNotBlank() &&
                    cleanCode.length <= 128 &&
                    cleanCode.matches(Regex("^[a-zA-Z0-9_\\-]+$"))
            ) {
                "کد دعوت معتبر نیست."
            }

            val invSnap = CloudSyncHelper.awaitServerRead(
                db.collection("workspaceInvites").document(cleanCode).get(Source.SERVER),
                timeoutMs = 25_000L
            )
            val invite = invSnap.toObject(WorkspaceInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: error("کد دعوت یافت نشد.")
            check(invite.active) { "این کد دعوت غیرفعال شده است." }

            ensureUserProfile(user).getOrThrow()

            val wsRef = db.collection("workspaces").document(invite.workspaceId)

            // Non-members cannot read the workspace document before joining (zero-trust rule).
            // Probe membership first; if denied, join atomically with FieldValue.arrayUnion and then read.
            val preJoinSnap = try {
                CloudSyncHelper.awaitServerRead(wsRef.get(Source.SERVER), timeoutMs = 25_000L)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fsErr = generateSequence<Throwable>(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null else throw e
            }

            val existingWs = preJoinSnap?.toObject(Workspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (existingWs == null || uid !in existingWs.memberUids) {
                val updates = mutableMapOf<String, Any>(
                    "lastInviteId" to cleanCode,
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                when (invite.roleEnum()) {
                    UserRole.ADMIN -> updates["adminUids"] = FieldValue.arrayUnion(uid)
                    UserRole.ACCOUNTANT -> updates["accountantUids"] = FieldValue.arrayUnion(uid)
                    UserRole.PROJECT_MANAGER -> updates["projectManagerUids"] = FieldValue.arrayUnion(uid)
                    UserRole.ADMIN_OFFICER -> updates["adminOfficerUids"] = FieldValue.arrayUnion(uid)
                    UserRole.INSPECTOR -> updates["inspectorUids"] = FieldValue.arrayUnion(uid)
                    UserRole.INSTRUCTOR -> updates["instructorUids"] = FieldValue.arrayUnion(uid)
                }
                CloudSyncHelper.awaitServerRead(wsRef.update(updates), timeoutMs = 25_000L)
            }

            // Now uid is in memberUids, so reading workspace succeeds
            val wsSnap = CloudSyncHelper.awaitServerRead(wsRef.get(Source.SERVER), timeoutMs = 25_000L)
            val ws = wsSnap.toObject(Workspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: error("شرکت مقصد یافت نشد.")

            val safeStaffName = safeUserDisplayName(user, displayName).ifBlank { "همکار جدید" }.take(160)
            val safeStaffEmail = safeUserEmail(user, email)
            val invitedRole = invite.roleEnum()
            val effectiveRoles = ws.rolesForUid(uid)
                .ifEmpty { setOf(invitedRole) }
                .sortedBy { it.ordinal }
                .map { it.name }
            val primaryRole = effectiveRoles.firstOrNull() ?: invitedRole.name

            // Register or reactivate self in staff directory
            val staffRef = wsRef.collection("staff").document("st_$uid")
            val staffSnap = withTimeoutOrNull(18_000L) {
                runCatching { staffRef.get(Source.SERVER).await() }.getOrNull()
            } ?: staffRef.get().await()
            if (!staffSnap.exists()) {
                awaitWrite(
                    staffRef.set(
                        mapOf(
                            "workspaceId" to ws.id,
                            "memberUids" to ws.memberUids.ifEmpty { listOf(uid) },
                            "createdByUid" to uid,
                            "uid" to uid,
                            "name" to safeStaffName,
                            "email" to safeStaffEmail,
                            "role" to primaryRole,
                            "roles" to effectiveRoles,
                            "commissionMode" to CommissionMode.PERCENT_GROSS.name,
                            "commissionRate" to 0.0,
                            "partnerSharePercent" to 0.0,
                            "pettyCashBalance" to 0.0,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                val existingName = staffSnap.getString("name")?.trim().orEmpty()
                awaitWrite(
                    staffRef.update(
                        mapOf(
                            "memberUids" to ws.memberUids.ifEmpty { listOf(uid) },
                            "name" to existingName.ifBlank { safeStaffName }.take(160),
                            "email" to safeStaffEmail,
                            "role" to primaryRole,
                            "roles" to effectiveRoles,
                            "active" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }

            // Upsert activeWorkspaceId safely
            upsertUserActiveWorkspace(user, ws.id, safeStaffName, safeStaffEmail)

            Result.success(ws.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, invPath)
            Result.failure(e)
        }
    }

    suspend fun syncMembershipToSubcollections(wsId: String, memberUids: List<String>, financeUids: List<String>? = null): Result<Unit> {
        return try {
            val uid = requireUserId()
            val wsRef = db.collection("workspaces").document(wsId)
            val targetMembers = memberUids.filter { it.isNotBlank() }.distinct()
            val targetMemberSet = targetMembers.toSet()

            val memberCols = listOf(
                "clients", "staff", "services", "equipment", "inspectionLicenses", "cases", "courses",
                "nonConformities", "pettyCash", "contracts",
                "officeLetters", "leaveRequests", "meetingMinutes", "officeTasks"
            )
            for (col in memberCols) {
                val docs = wsRef.collection(col)
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                val staleDocs = docs.documents.filter { doc ->
                    val current = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    current.toSet() != targetMemberSet
                }
                for (chunk in staleDocs.chunked(400)) {
                    val batch = db.batch()
                    chunk.forEach { doc ->
                        batch.update(doc.reference, mapOf("memberUids" to targetMembers, "updatedAt" to FieldValue.serverTimestamp()))
                    }
                    awaitWrite(batch.commit())
                }
                if (col == "cases") {
                    for (caseDoc in docs.documents) {
                        for (caseSub in listOf("photos", "projectPlans")) {
                            val subSnap = caseDoc.reference.collection(caseSub)
                                .whereArrayContains("memberUids", uid)
                                .get()
                                .await()
                            val staleSubDocs = subSnap.documents.filter { d ->
                                val current = (d.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                                current.toSet() != targetMemberSet
                            }
                            for (chunk in staleSubDocs.chunked(400)) {
                                val batch = db.batch()
                                chunk.forEach { d ->
                                    batch.update(d.reference, mapOf("memberUids" to targetMembers, "updatedAt" to FieldValue.serverTimestamp()))
                                }
                                awaitWrite(batch.commit())
                            }
                        }
                    }
                } else if (col == "contracts") {
                    val contractSubs = listOf("statements", "subcontracts", "subcontractStatements", "dailyLogs")
                    for (contractDoc in docs.documents) {
                        for (subCol in contractSubs) {
                            val subSnap = contractDoc.reference.collection(subCol)
                                .whereArrayContains("memberUids", uid)
                                .get()
                                .await()
                            val staleSub = subSnap.documents.filter { d ->
                                val current = (d.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                                current.toSet() != targetMemberSet
                            }
                            for (chunk in staleSub.chunked(400)) {
                                val batch = db.batch()
                                chunk.forEach { d ->
                                    batch.update(d.reference, mapOf("memberUids" to targetMembers, "updatedAt" to FieldValue.serverTimestamp()))
                                }
                                awaitWrite(batch.commit())
                            }
                        }
                    }
                }
            }
            if (financeUids != null) {
                val targetFinance = financeUids.filter { it.isNotBlank() }.distinct()
                val targetFinanceSet = targetFinance.toSet()
                val finCols = listOf("journalEntries", "cheques", "suppliers", "purchases", "payrollRuns", "bankAccounts", "staffLoans", "fixedAssets")
                for (col in finCols) {
                    val docs = wsRef.collection(col)
                        .whereArrayContains("financeUids", uid)
                        .get()
                        .await()
                    val staleDocs = docs.documents.filter { doc ->
                        val current = (doc.get("financeUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        current.toSet() != targetFinanceSet
                    }
                    for (chunk in staleDocs.chunked(400)) {
                        val batch = db.batch()
                        chunk.forEach { doc ->
                            batch.update(doc.reference, mapOf("financeUids" to targetFinance, "updatedAt" to FieldValue.serverTimestamp()))
                        }
                        awaitWrite(batch.commit())
                    }
                }
            }
            val examDocs = db.collection("publicExams")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
                .documents
                .filter { it.getString("workspaceId") == wsId }
            val staleExams = examDocs.filter { doc ->
                val current = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                current.toSet() != targetMemberSet
            }
            for (chunk in staleExams.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(doc.reference, mapOf("memberUids" to targetMembers, "updatedAt" to FieldValue.serverTimestamp()))
                }
                awaitWrite(batch.commit())
            }
            for (examDoc in examDocs) {
                val partSnap = examDoc.reference.collection("participants")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                val staleParts = partSnap.documents.filter { partDoc ->
                    val current = (partDoc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    current.toSet() != targetMemberSet
                }
                for (chunk in staleParts.chunked(400)) {
                    val batch = db.batch()
                    chunk.forEach { partDoc ->
                        batch.update(partDoc.reference, mapOf("memberUids" to targetMembers, "updatedAt" to FieldValue.serverTimestamp()))
                    }
                    awaitWrite(batch.commit())
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "workspaces/$wsId")
            Result.failure(e)
        }
    }

    suspend fun updateWorkspaceSettings(wsId: String, fields: Map<String, Any?>): Result<Unit> {
        val path = "workspaces/$wsId"
        return try {
            requireUserId()
            val clean = fields.filterValues { it != null }.toMutableMap()
            clean["updatedAt"] = FieldValue.serverTimestamp()
            awaitWrite(db.collection("workspaces").document(wsId).update(clean))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncLinkedUserRoles(
        workspace: Workspace,
        targetUid: String,
        roles: Collection<UserRole>,
        useCustomPermissions: Boolean = false,
        customPermissions: Collection<StaffPermission> = emptySet()
    ): Result<Workspace> {
        if (targetUid.isBlank()) return Result.success(workspace)
        val path = "workspaces/${workspace.id}"
        return try {
            requireUserId()
            val cleanRoles = roles.toMutableSet()
            if (targetUid == workspace.ownerUid) {
                cleanRoles += UserRole.ADMIN
            }
            if (cleanRoles.isEmpty()) {
                cleanRoles += UserRole.INSPECTOR
            }
            val newMembers = (workspace.memberUids + targetUid).distinct()
            val newAdmins = (workspace.adminUids.filter { it != targetUid } +
                if (UserRole.ADMIN in cleanRoles || targetUid == workspace.ownerUid) listOf(targetUid) else emptyList()).distinct()
            val newAccountants = (workspace.accountantUids.filter { it != targetUid } +
                if (UserRole.ACCOUNTANT in cleanRoles) listOf(targetUid) else emptyList()).distinct()
            val newProjectManagers = (workspace.projectManagerUids.filter { it != targetUid } +
                if (UserRole.PROJECT_MANAGER in cleanRoles) listOf(targetUid) else emptyList()).distinct()
            val newAdminOfficers = (workspace.adminOfficerUids.filter { it != targetUid } +
                if (UserRole.ADMIN_OFFICER in cleanRoles) listOf(targetUid) else emptyList()).distinct()
            val newInspectors = (workspace.inspectorUids.filter { it != targetUid } +
                if (UserRole.INSPECTOR in cleanRoles) listOf(targetUid) else emptyList()).distinct()
            val newInstructors = (workspace.instructorUids.filter { it != targetUid } +
                if (UserRole.INSTRUCTOR in cleanRoles) listOf(targetUid) else emptyList()).distinct()

            val newMemberPermissions = workspace.memberPermissions.toMutableMap()
            if (useCustomPermissions && UserRole.ADMIN !in cleanRoles && targetUid != workspace.ownerUid) {
                newMemberPermissions[targetUid] = customPermissions.map { it.name }.distinct().sorted()
            } else {
                newMemberPermissions.remove(targetUid)
            }

            val updatedWs = workspace.copy(
                memberUids = newMembers,
                adminUids = newAdmins,
                accountantUids = newAccountants,
                projectManagerUids = newProjectManagers,
                adminOfficerUids = newAdminOfficers,
                inspectorUids = newInspectors,
                instructorUids = newInstructors,
                memberPermissions = newMemberPermissions
            )
            awaitWrite(
                db.collection("workspaces").document(workspace.id).update(
                    mapOf(
                        "memberUids" to newMembers,
                        "adminUids" to newAdmins,
                        "accountantUids" to newAccountants,
                        "projectManagerUids" to newProjectManagers,
                        "adminOfficerUids" to newAdminOfficers,
                        "inspectorUids" to newInspectors,
                        "instructorUids" to newInstructors,
                        "memberPermissions" to newMemberPermissions,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            if (workspace.financeUids().toSet() != updatedWs.financeUids().toSet() ||
                workspace.memberUids.toSet() != updatedWs.memberUids.toSet()
            ) {
                syncMembershipToSubcollections(
                    wsId = workspace.id,
                    memberUids = updatedWs.memberUids,
                    financeUids = updatedWs.financeUids()
                )
            }
            Result.success(updatedWs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeMemberFromWorkspace(
        workspace: Workspace,
        targetUid: String
    ): Result<Workspace> {
        if (targetUid.isBlank() || targetUid == workspace.ownerUid) {
            return Result.success(workspace)
        }
        val path = "workspaces/${workspace.id}"
        return try {
            requireUserId()
            val newMembers = workspace.memberUids.filter { it != targetUid }
            val newAdmins = workspace.adminUids.filter { it != targetUid }
            val newAccountants = workspace.accountantUids.filter { it != targetUid }
            val newProjectManagers = workspace.projectManagerUids.filter { it != targetUid }
            val newAdminOfficers = workspace.adminOfficerUids.filter { it != targetUid }
            val newInspectors = workspace.inspectorUids.filter { it != targetUid }
            val newInstructors = workspace.instructorUids.filter { it != targetUid }
            val updatedWs = workspace.copy(
                memberUids = newMembers,
                adminUids = newAdmins,
                accountantUids = newAccountants,
                projectManagerUids = newProjectManagers,
                adminOfficerUids = newAdminOfficers,
                inspectorUids = newInspectors,
                instructorUids = newInstructors
            )
            awaitWrite(
                db.collection("workspaces").document(workspace.id).update(
                    mapOf(
                        "memberUids" to newMembers,
                        "adminUids" to newAdmins,
                        "accountantUids" to newAccountants,
                        "projectManagerUids" to newProjectManagers,
                        "adminOfficerUids" to newAdminOfficers,
                        "inspectorUids" to newInspectors,
                        "instructorUids" to newInstructors,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            syncMembershipToSubcollections(
                wsId = workspace.id,
                memberUids = updatedWs.memberUids,
                financeUids = updatedWs.financeUids()
            )
            Result.success(updatedWs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun allocateNextCertNumber(workspace: Workspace): Result<String> {
        return allocateBatchCertNumbers(workspace, 1).map { it.first() }
    }

    suspend fun allocateBatchCertNumbers(workspace: Workspace, count: Int): Result<List<String>> {
        if (count <= 0) return Result.success(emptyList())
        val safeCount = count.coerceAtMost(100)
        val path = "workspaces/${workspace.id}"
        return try {
            requireUserId()
            val wsRef = db.collection("workspaces").document(workspace.id)
            val startSeq = CloudSyncHelper.awaitServerRead(
                db.runTransaction { tx ->
                    val snap = tx.get(wsRef)
                    val currentSeq = snap.getLong("certNextSeq")?.toInt() ?: workspace.certNextSeq
                    tx.update(
                        wsRef,
                        mapOf(
                            "certNextSeq" to (currentSeq + safeCount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    currentSeq
                },
                timeoutMs = 25_000L
            )
            val yr = if (workspace.certIncludeYear) "-${com.example.util.ShamsiCalendar.currentShamsiYear()}" else ""
            val codes = (0 until safeCount).map { offset ->
                "${workspace.certPrefix}$yr-${startSeq + offset}"
            }
            Result.success(codes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreDefaultSettings(wsId: String): Result<Unit> {
        return updateWorkspaceSettings(
            wsId,
            mapOf(
                "vatPercent" to 10.0,
                "defaultCommPercent" to 25.0,
                "certPrefix" to "PIP",
                "certIncludeYear" to true,
                "invoiceLayoutJson" to "",
                "terms" to "۱. این سند مطابق استانداردهای ایمنی و حفاظت فنی صادر شده است.\n۲. اعتبار گواهینامه منوط به عدم تغییر کاربری یا ساختار تجهیز است."
            )
        )
    }

    /**
     * Upgrades ONLY the 8 safety inspection templates (never touching "training" courses).
     * If an inspection service was previously saved with customDefined == true (e.g. tariff edited),
     * it safely merges custom tariff/fields/tests/items with the expanded standard template instead
     * of permanently blocking template updates.
     */
    suspend fun upgradeInspectionServicesOnly(
        workspace: Workspace,
        currentServices: List<ServiceTemplate>,
        forceOverwrite: Boolean = false
    ): Result<Int> {
        val wsRef = db.collection("workspaces").document(workspace.id)
        val path = "workspaces/${workspace.id}/services"
        return try {
            val uid = requireUserId()
            val memberUids = (workspace.memberUids + uid).filter { it.isNotBlank() }.distinct().take(100)
            val inspectionCodes = DefaultTemplates.inspectionServiceCodes()
            val inspectionDefaults = DefaultTemplates.defaultServices(workspace.id, uid)
                .filter { it.code in inspectionCodes }
            val byCodeGrouped = currentServices.groupBy { it.code.trim() }
            var updatedCount = 0

            for (svc in inspectionDefaults) {
                val candidates = byCodeGrouped[svc.code].orEmpty()
                val existing = candidates.firstOrNull { it.id == "svc_${svc.code}" }
                    ?: candidates.firstOrNull()

                if (!forceOverwrite && existing != null) {
                    if (!DefaultTemplates.inspectionServiceIsOutdated(existing, svc)) {
                        continue
                    }
                }

                val payloadSvc = if (!forceOverwrite && existing != null && existing.customDefined) {
                    DefaultTemplates.resolveEffectiveService(existing, svc.code, workspace.id, uid) ?: svc
                } else {
                    svc
                }
                val preserveCustomFlag = (!forceOverwrite && existing?.customDefined == true)
                val targetDocId = existing?.id?.takeIf { it.isNotBlank() } ?: "svc_${svc.code}"
                val docRef = wsRef.collection("services").document(targetDocId)
                val snap = docRef.get().await()
                val safeSubItems = payloadSvc.subItems.take(100).map { it.toMap() }
                val safeSpecFields = payloadSvc.specFields.map { it.toMap() }
                val safeTests = payloadSvc.tests.take(200).map { it.toMap() }
                val safeSections = payloadSvc.sections.take(100).map { it.toMap() }
                if (snap.exists()) {
                    awaitWrite(
                        docRef.update(
                            mapOf(
                                "memberUids" to memberUids,
                                "code" to payloadSvc.code,
                                "name" to payloadSvc.name,
                                "category" to payloadSvc.category,
                                "reportTitle" to payloadSvc.reportTitle,
                                "subItems" to safeSubItems,
                                "specFields" to safeSpecFields,
                                "tests" to safeTests,
                                "sections" to safeSections,
                                "customDefined" to preserveCustomFlag,
                                "moadianServiceId" to (existing?.moadianServiceId?.ifBlank { payloadSvc.moadianServiceId } ?: payloadSvc.moadianServiceId).trim().take(40),
                                "vatExempt" to (existing?.vatExempt ?: payloadSvc.vatExempt),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    )
                } else {
                    awaitWrite(
                        docRef.set(
                            mapOf(
                                "workspaceId" to workspace.id,
                                "memberUids" to memberUids,
                                "createdByUid" to uid,
                                "code" to payloadSvc.code,
                                "name" to payloadSvc.name,
                                "category" to payloadSvc.category,
                                "reportTitle" to payloadSvc.reportTitle,
                                "subItems" to safeSubItems,
                                "specFields" to safeSpecFields,
                                "tests" to safeTests,
                                "sections" to safeSections,
                                "customDefined" to preserveCustomFlag,
                                "moadianServiceId" to payloadSvc.moadianServiceId.trim().take(40),
                                "vatExempt" to payloadSvc.vatExempt,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    )
                }
                updatedCount++
            }
            Result.success(updatedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreDefaultServices(workspace: Workspace): Result<Unit> {
        val wsRef = db.collection("workspaces").document(workspace.id)
        val path = "workspaces/${workspace.id}/services"
        return try {
            val uid = requireUserId()
            val memberUids = (workspace.memberUids + uid).filter { it.isNotBlank() }.distinct().take(100)
            val defaults = DefaultTemplates.defaultServices(workspace.id, uid)
            for (svc in defaults) {
                val docRef = wsRef.collection("services").document("svc_${svc.code}")
                val existing = docRef.get().await()
                if (existing.exists()) {
                    awaitWrite(
                        docRef.update(
                            mapOf(
                                "memberUids" to memberUids,
                                "code" to svc.code,
                                "name" to svc.name,
                                "category" to svc.category,
                                "reportTitle" to svc.reportTitle,
                                "subItems" to svc.subItems.map { it.toMap() },
                                "specFields" to svc.specFields.map { it.toMap() },
                                "tests" to svc.tests.map { it.toMap() },
                                "sections" to svc.sections.map { it.toMap() },
                                "customDefined" to false,
                                "moadianServiceId" to svc.moadianServiceId.trim().take(40),
                                "vatExempt" to svc.vatExempt,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    )
                } else {
                    awaitWrite(
                        docRef.set(
                            mapOf(
                                "workspaceId" to workspace.id,
                                "memberUids" to memberUids,
                                "createdByUid" to uid,
                                "code" to svc.code,
                                "name" to svc.name,
                                "category" to svc.category,
                                "reportTitle" to svc.reportTitle,
                                "subItems" to svc.subItems.map { it.toMap() },
                                "specFields" to svc.specFields.map { it.toMap() },
                                "tests" to svc.tests.map { it.toMap() },
                                "sections" to svc.sections.map { it.toMap() },
                                "customDefined" to false,
                                "moadianServiceId" to svc.moadianServiceId.trim().take(40),
                                "vatExempt" to svc.vatExempt,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
