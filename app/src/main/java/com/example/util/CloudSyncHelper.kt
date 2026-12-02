package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

enum class CloudSyncKind {
    SYNCED,
    PENDING_UPLOAD,
    CACHE_ONLY,
    CHECKING,
    SYNC_ERROR
}

data class NetworkTransportStatus(
    val hasInternet: Boolean = true,
    val isValidated: Boolean = false,
    val isVpnActive: Boolean = false
) {
    fun summaryFa(): String = when {
        !hasInternet -> "اینترنت دستگاه قطع است (Wi-Fi یا دیتای موبایل را بررسی کنید)"
        isVpnActive && isValidated -> "اتصال اینترنت برقرار است • VPN فعال"
        isVpnActive -> "VPN فعال است اما پایداری اتصال به سرور تایید نشد"
        isValidated -> "اینترنت برقرار است • VPN غیرفعال"
        else -> "اتصال شبکه متصل است ولی دسترسی اینترنت محدود/ناپایدار به نظر می‌رسد"
    }
}

data class CollectionSyncSnapshot(
    val key: String,
    val isFromCache: Boolean = false,
    val hasPendingWrites: Boolean = false,
    val lastServerSyncEpochMs: Long = 0L,
    val lastError: String? = null,
    val lastErrorCode: String? = null
)

data class CloudSyncStatus(
    val kind: CloudSyncKind = CloudSyncKind.CHECKING,
    val hasPendingWrites: Boolean = false,
    val isFromCache: Boolean = false,
    val pendingWriteQueuedLocally: Boolean = false,
    val lastServerSyncTimeStr: String = "",
    val lastServerSyncEpochMs: Long = 0L,
    val lastErrorMessage: String? = null,
    val lastErrorCode: String? = null,
    val lastProbeLatencyMs: Long? = null,
    val isCheckingServer: Boolean = false,
    val networkStatus: NetworkTransportStatus = NetworkTransportStatus(),
    val affectedStreamsCount: Int = 0
)

sealed interface FirestoreWriteOutcome {
    data object SyncedToServer : FirestoreWriteOutcome
    data object QueuedOffline : FirestoreWriteOutcome
}

sealed interface CloudProbeResult {
    data class Synced(val latencyMs: Long, val pendingFlushed: Boolean) : CloudProbeResult
    data class AuthExpired(val message: String) : CloudProbeResult
    data class PermissionDenied(val message: String) : CloudProbeResult
    data class NetworkOrVpnBlocked(val message: String) : CloudProbeResult
}

object CloudSyncHelper {

    fun computeSyncRetryDelayMs(attempt: Long): Long {
        val clamped = attempt.coerceIn(0L, 4L).toInt()
        return minOf(30_000L, 2_000L * (1L shl clamped))
    }

    fun inspectNetworkStatus(context: Context): NetworkTransportStatus {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return NetworkTransportStatus()
            val active = cm.activeNetwork ?: return NetworkTransportStatus(
                hasInternet = false,
                isValidated = false,
                isVpnActive = false
            )
            val caps = cm.getNetworkCapabilities(active) ?: return NetworkTransportStatus(
                hasInternet = false,
                isValidated = false,
                isVpnActive = false
            )
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            var vpnActive = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
            if (!vpnActive) {
                @Suppress("DEPRECATION")
                vpnActive = cm.allNetworks.any { net ->
                    val c = cm.getNetworkCapabilities(net) ?: return@any false
                    c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                }
            }
            NetworkTransportStatus(
                hasInternet = hasInternet,
                isValidated = isValidated,
                isVpnActive = vpnActive
            )
        } catch (_: Throwable) {
            NetworkTransportStatus()
        }
    }

    fun observeNetworkEvents(context: Context): Flow<NetworkTransportStatus> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            close()
            return@callbackFlow
        }
        trySend(inspectNetworkStatus(context))
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(inspectNetworkStatus(context))
            }

            override fun onLost(network: Network) {
                trySend(inspectNetworkStatus(context))
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(inspectNetworkStatus(context))
            }
        }
        val registered = runCatching {
            cm.registerDefaultNetworkCallback(callback)
            true
        }.getOrDefault(false)
        awaitClose {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }

    suspend fun <T> awaitFirestoreWrite(
        task: Task<T>,
        timeoutMs: Long = 5_000L,
        onQueuedOffline: () -> Unit = {},
        onSynced: () -> Unit = {}
    ): FirestoreWriteOutcome {
        val completed = withTimeoutOrNull(timeoutMs) {
            task.await()
            true
        }
        return if (completed == true) {
            onSynced()
            FirestoreWriteOutcome.SyncedToServer
        } else {
            onQueuedOffline()
            FirestoreWriteOutcome.QueuedOffline
        }
    }

    suspend fun <T> awaitServerRead(
        task: Task<T>,
        timeoutMs: Long = 12_000L
    ): T {
        return withTimeoutOrNull(timeoutMs) {
            task.await()
        } ?: throw FirebaseFirestoreException(
            "زمان پاسخ سرور به پایان رسید؛ لطفاً اتصال اینترنت و VPN را بررسی کنید.",
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
        )
    }

    fun summarizeCloudSyncStatus(
        snapshots: Map<String, CollectionSyncSnapshot>,
        queuedOfflineWrite: Boolean,
        isCheckingServer: Boolean,
        lastProbeLatencyMs: Long?,
        explicitProbeError: Pair<String, String?>?,
        networkStatus: NetworkTransportStatus
    ): CloudSyncStatus {
        val entries = snapshots.values
        val anyPending = queuedOfflineWrite || entries.any { it.hasPendingWrites }
        val anyFromCache = entries.any { it.isFromCache }
        val latestEpoch = entries.maxOfOrNull { it.lastServerSyncEpochMs } ?: 0L
        val errSnap = entries.firstOrNull { !it.lastError.isNullOrBlank() }
        val errorMessage = explicitProbeError?.first ?: errSnap?.lastError
        val errorCode = explicitProbeError?.second ?: errSnap?.lastErrorCode
        val errorStreams = entries.count { !it.lastError.isNullOrBlank() }
        val timeStr = if (latestEpoch > 0L) ShamsiCalendar.epochToTimeStr(latestEpoch) else ""

        val kind = when {
            isCheckingServer -> CloudSyncKind.CHECKING
            errorMessage != null -> CloudSyncKind.SYNC_ERROR
            anyPending -> CloudSyncKind.PENDING_UPLOAD
            entries.isEmpty() -> CloudSyncKind.CHECKING
            anyFromCache -> CloudSyncKind.CACHE_ONLY
            else -> CloudSyncKind.SYNCED
        }

        return CloudSyncStatus(
            kind = kind,
            hasPendingWrites = anyPending,
            isFromCache = anyFromCache,
            pendingWriteQueuedLocally = queuedOfflineWrite,
            lastServerSyncTimeStr = timeStr,
            lastServerSyncEpochMs = latestEpoch,
            lastErrorMessage = errorMessage,
            lastErrorCode = errorCode,
            lastProbeLatencyMs = lastProbeLatencyMs,
            isCheckingServer = isCheckingServer,
            networkStatus = networkStatus,
            affectedStreamsCount = errorStreams
        )
    }

    fun isRetryableFirestoreError(throwable: Throwable): Boolean {
        val fsErr = generateSequence(throwable) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (fsErr?.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
            FirebaseFirestoreException.Code.ABORTED,
            FirebaseFirestoreException.Code.INTERNAL,
            FirebaseFirestoreException.Code.UNKNOWN,
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED,
            FirebaseFirestoreException.Code.UNAUTHENTICATED,
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> true
            null -> throwable !is CancellationException
            else -> false
        }
    }
}

class CloudSyncTracker {
    private val lock = Any()
    private val snapshots = mutableMapOf<String, CollectionSyncSnapshot>()
    private var queuedOfflineWrite: Boolean = false
    private var isCheckingServer: Boolean = false
    private var lastProbeLatencyMs: Long? = null
    private var explicitProbeError: Pair<String, String?>? = null
    private var networkStatus: NetworkTransportStatus = NetworkTransportStatus()

    private val _status = MutableStateFlow(CloudSyncStatus())
    val status: StateFlow<CloudSyncStatus> = _status.asStateFlow()

    private fun publishLocked() {
        _status.value = CloudSyncHelper.summarizeCloudSyncStatus(
            snapshots = snapshots.toMap(),
            queuedOfflineWrite = queuedOfflineWrite,
            isCheckingServer = isCheckingServer,
            lastProbeLatencyMs = lastProbeLatencyMs,
            explicitProbeError = explicitProbeError,
            networkStatus = networkStatus
        )
    }

    fun reportSnapshot(key: String, isFromCache: Boolean, hasPendingWrites: Boolean) {
        synchronized(lock) {
            val prev = snapshots[key]
            val syncedNow = !isFromCache && !hasPendingWrites
            val newEpoch = if (syncedNow) System.currentTimeMillis() else (prev?.lastServerSyncEpochMs ?: 0L)
            snapshots[key] = CollectionSyncSnapshot(
                key = key,
                isFromCache = isFromCache,
                hasPendingWrites = hasPendingWrites,
                lastServerSyncEpochMs = newEpoch,
                lastError = null,
                lastErrorCode = null
            )
            if (syncedNow && snapshots.values.none { it.hasPendingWrites }) {
                queuedOfflineWrite = false
                explicitProbeError = null
            }
            publishLocked()
        }
    }

    fun reportStreamError(key: String, error: Throwable) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val msg = (fsErr ?: error).toPersianFirestoreMessage()
        val inferredCode = fsErr?.code?.name ?: inferCodeFromMessage(error.message)
        synchronized(lock) {
            val prev = snapshots[key]
            snapshots[key] = CollectionSyncSnapshot(
                key = key,
                isFromCache = prev?.isFromCache ?: true,
                hasPendingWrites = prev?.hasPendingWrites ?: false,
                lastServerSyncEpochMs = prev?.lastServerSyncEpochMs ?: 0L,
                lastError = msg,
                lastErrorCode = inferredCode
            )
            publishLocked()
        }
    }

    private fun inferCodeFromMessage(raw: String?): String? {
        val text = raw.orEmpty()
        return when {
            text.contains("PERMISSION_DENIED", ignoreCase = true) -> "PERMISSION_DENIED"
            text.contains("UNAUTHENTICATED", ignoreCase = true) -> "UNAUTHENTICATED"
            text.contains("DEADLINE_EXCEEDED", ignoreCase = true) -> "DEADLINE_EXCEEDED"
            text.contains("UNAVAILABLE", ignoreCase = true) -> "UNAVAILABLE"
            else -> null
        }
    }

    fun reportQueuedOfflineWrite() {
        synchronized(lock) {
            queuedOfflineWrite = true
            publishLocked()
        }
    }

    fun reportServerWriteConfirmed() {
        synchronized(lock) {
            queuedOfflineWrite = false
            explicitProbeError = null
            publishLocked()
        }
    }

    fun setCheckingServer(checking: Boolean) {
        synchronized(lock) {
            isCheckingServer = checking
            publishLocked()
        }
    }

    fun reportProbeResult(result: CloudProbeResult) {
        synchronized(lock) {
            isCheckingServer = false
            when (result) {
                is CloudProbeResult.Synced -> {
                    lastProbeLatencyMs = result.latencyMs
                    explicitProbeError = null
                    queuedOfflineWrite = false
                    val now = System.currentTimeMillis()
                    snapshots.keys.toList().forEach { k ->
                        val prev = snapshots[k] ?: CollectionSyncSnapshot(k)
                        snapshots[k] = prev.copy(
                            isFromCache = false,
                            hasPendingWrites = false,
                            lastServerSyncEpochMs = maxOf(prev.lastServerSyncEpochMs, now),
                            lastError = null,
                            lastErrorCode = null
                        )
                    }
                }
                is CloudProbeResult.AuthExpired -> {
                    explicitProbeError = result.message to "UNAUTHENTICATED"
                }
                is CloudProbeResult.PermissionDenied -> {
                    explicitProbeError = result.message to "PERMISSION_DENIED"
                }
                is CloudProbeResult.NetworkOrVpnBlocked -> {
                    explicitProbeError = result.message to "UNAVAILABLE"
                }
            }
            publishLocked()
        }
    }

    fun updateNetworkStatus(status: NetworkTransportStatus) {
        synchronized(lock) {
            networkStatus = status
            publishLocked()
        }
    }
}
