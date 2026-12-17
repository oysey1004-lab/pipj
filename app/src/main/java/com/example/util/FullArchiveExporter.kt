package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.model.CasePhoto
import com.example.model.CaseProjectPlan
import com.example.model.ChequeItem
import com.example.model.Client
import com.example.model.ContractProject
import com.example.model.DailySiteLog
import com.example.model.EquipmentItem
import com.example.model.EquipmentKind
import com.example.model.InspectionCase
import com.example.model.InspectionLicenseItem
import com.example.model.JournalEntry
import com.example.model.LeaveMissionRequest
import com.example.model.MeetingMinutes
import com.example.model.NonConformity
import com.example.model.OfficeLetter
import com.example.model.OfficeTask
import com.example.model.PayrollRun
import com.example.model.PayrollSlip
import com.example.model.PettyCashTx
import com.example.model.ProgressStatement
import com.example.model.PurchaseInvoice
import com.example.model.ServiceTemplate
import com.example.model.StaffMember
import com.example.model.SubcontractAgreement
import com.example.model.SubcontractStatement
import com.example.model.Supplier
import com.example.model.TrainingCourse
import com.example.model.Workspace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.coroutineContext

data class LiveArchiveStatusRecord(
    val lastSavedDest: String = "",
    val lastError: String = "",
    val lastUpdatedAt: String = ""
)

data class FullArchiveProgress(
    val current: Int = 0,
    val total: Int = 1,
    val currentLabel: String = ""
)

data class FullArchiveResult(
    val rootFolderName: String,
    val destinationLabel: String,
    val totalFilesWritten: Int,
    val failedFilesCount: Int,
    val caseCount: Int,
    val courseCount: Int,
    val trainingCertCount: Int,
    val invoiceDocCount: Int,
    val photoCount: Int,
    val sealCount: Int,
    val contractCount: Int = 0,
    val letterCount: Int = 0,
    val payrollRunCount: Int = 0
)

private interface ArchiveSink {
    fun writeBytes(relativeDirSegments: List<String>, fileName: String, mimeType: String, bytes: ByteArray)
    fun writeFile(relativeDirSegments: List<String>, fileName: String, mimeType: String, file: File) {
        writeBytes(relativeDirSegments, fileName, mimeType, file.readBytes())
    }
}

@RequiresApi(Build.VERSION_CODES.Q)
private class MediaStoreDownloadsSink(
    private val context: Context,
    private val rootFolder: String
) : ArchiveSink {

    override fun writeBytes(relativeDirSegments: List<String>, fileName: String, mimeType: String, bytes: ByteArray) {
        val resolver = context.contentResolver
        val relParts = listOf(Environment.DIRECTORY_DOWNLOADS, rootFolder) + relativeDirSegments
        val relativePath = relParts.joinToString("/")
        val selection = "${MediaStore.Downloads.DISPLAY_NAME} = ? AND (${MediaStore.Downloads.RELATIVE_PATH} = ? OR ${MediaStore.Downloads.RELATIVE_PATH} = ?)"
        val selectionArgs = arrayOf(fileName, relativePath, "$relativePath/")
        var existingUri: Uri? = null
        try {
            resolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Downloads._ID),
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idIdx = cursor.getColumnIndex(MediaStore.Downloads._ID)
                    if (idIdx >= 0) {
                        val id = cursor.getLong(idIdx)
                        existingUri = Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id.toString())
                    }
                }
            }
        } catch (_: Exception) {
        }
        if (existingUri != null) {
            try {
                resolver.openOutputStream(existingUri!!, "wt")?.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                return
            } catch (_: Throwable) {
                try {
                    resolver.delete(existingUri!!, null, null)
                } catch (_: Throwable) {
                }
            }
        }
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("خطا در ایجاد فایل $fileName در پوشه Downloads")
        try {
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: throw IllegalStateException("خطا در نوشتن فایل $fileName در پوشه Downloads")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (t: Throwable) {
            try {
                resolver.delete(uri, null, null)
            } catch (_: Exception) {
            }
            throw t
        }
    }
}

private class CompositeArchiveSink(
    private val sinks: List<ArchiveSink>,
    private val requiredIndices: Set<Int> = emptySet()
) : ArchiveSink {
    override fun writeBytes(relativeDirSegments: List<String>, fileName: String, mimeType: String, bytes: ByteArray) {
        var successCount = 0
        var lastError: Throwable? = null
        var requiredError: Throwable? = null
        sinks.forEachIndexed { idx, sink ->
            try {
                sink.writeBytes(relativeDirSegments, fileName, mimeType, bytes)
                successCount++
            } catch (t: Throwable) {
                Log.w("FullArchiveExporter", "Composite sink[$idx] write failed for $fileName", t)
                lastError = t
                if (idx in requiredIndices && requiredError == null) {
                    requiredError = t
                }
            }
        }
        if (requiredError != null) {
            throw requiredError!!
        }
        if (successCount == 0) {
            throw lastError ?: IllegalStateException("خطا در ذخیره فایل $fileName")
        }
    }
}

private class DocumentTreeArchiveSink(
    private val context: Context,
    private val treeUri: Uri,
    private val rootFolder: String
) : ArchiveSink {

    private val resolver = context.contentResolver
    private val treeRootDocId: String = DocumentsContract.getTreeDocumentId(treeUri)
    private val dirDocIdCache = HashMap<List<String>, String>()

    init {
        dirDocIdCache[emptyList()] = treeRootDocId
    }

    private fun normalizeLookup(raw: String): String = raw
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace("\u200C", "")
        .trim()
        .lowercase()

    private fun listChildDirs(parentDocId: String): Map<String, String> {
        val map = HashMap<String, String>()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        try {
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR && idIdx >= 0 && nameIdx >= 0) {
                        val docId = cursor.getString(idIdx).orEmpty()
                        val name = cursor.getString(nameIdx).orEmpty()
                        if (docId.isNotBlank() && name.isNotBlank()) {
                            map[normalizeLookup(name)] = docId
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w("FullArchiveExporter", "listChildDirs failed", t)
        }
        return map
    }

    private fun resolveDirDocId(segments: List<String>): String {
        val fullSegments = (if (rootFolder.isBlank()) segments else listOf(rootFolder) + segments)
            .filter { it.isNotBlank() }
        if (fullSegments.isEmpty()) return treeRootDocId
        val cacheKey = fullSegments.map(::normalizeLookup)
        dirDocIdCache[cacheKey]?.let { return it }

        var currentKey = emptyList<String>()
        var currentDocId = treeRootDocId
        for (seg in fullSegments) {
            val normSeg = normalizeLookup(seg)
            val nextKey = currentKey + normSeg
            val cached = dirDocIdCache[nextKey]
            if (cached != null) {
                currentDocId = cached
                currentKey = nextKey
                continue
            }
            val existing = listChildDirs(currentDocId)[normSeg]
            val targetDocId = if (!existing.isNullOrBlank()) {
                existing
            } else {
                val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, currentDocId)
                val createdUri = runCatching {
                    DocumentsContract.createDocument(
                        resolver,
                        parentUri,
                        DocumentsContract.Document.MIME_TYPE_DIR,
                        seg
                    )
                }.getOrNull()
                if (createdUri != null) {
                    DocumentsContract.getDocumentId(createdUri)
                } else {
                    listChildDirs(currentDocId)[normSeg]
                        ?: throw IllegalStateException("امکان ساخت پوشه «$seg» در مسیر انتخاب‌شده وجود ندارد.")
                }
            }
            dirDocIdCache[nextKey] = targetDocId
            currentDocId = targetDocId
            currentKey = nextKey
        }
        return currentDocId
    }

    private fun findChildFileDocId(parentDocId: String, fileName: String): String? {
        val targetNorm = normalizeLookup(fileName)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        try {
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else ""
                    if (mime != DocumentsContract.Document.MIME_TYPE_DIR && idIdx >= 0 && nameIdx >= 0) {
                        val name = cursor.getString(nameIdx).orEmpty()
                        if (normalizeLookup(name) == targetNorm) {
                            return cursor.getString(idIdx)
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return null
    }

    private fun openOverwriteStream(uri: Uri) =
        runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: runCatching { resolver.openOutputStream(uri, "rwt") }.getOrNull()
            ?: runCatching { resolver.openOutputStream(uri, "w") }.getOrNull()

    override fun writeBytes(relativeDirSegments: List<String>, fileName: String, mimeType: String, bytes: ByteArray) {
        val parentDocId = resolveDirDocId(relativeDirSegments)
        val existingDocId = findChildFileDocId(parentDocId, fileName)
        if (!existingDocId.isNullOrBlank()) {
            val existingUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, existingDocId)
            try {
                openOverwriteStream(existingUri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: throw IllegalStateException("خطا در بازنویسی فایل $fileName")
                return
            } catch (_: Exception) {
                try {
                    DocumentsContract.deleteDocument(resolver, existingUri)
                } catch (_: Exception) {
                }
            }
        }
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val docUri = DocumentsContract.createDocument(resolver, parentUri, mimeType, fileName)
            ?: throw IllegalStateException("خطا در ایجاد فایل $fileName")
        resolver.openOutputStream(docUri)?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: throw IllegalStateException("خطا در نوشتن فایل $fileName")
    }
}

object FullArchiveExporter {

    const val DIR_INSPECTION_CASES = "۰۱_پرونده‌های_ارزیابی_ایمنی"
    const val DIR_CASE_CERTIFICATES = "۰۱_گواهینامه_و_گزارش_فنی"
    const val DIR_CASE_FINANCE = "۰۲_اسناد_مالی_و_قرارداد"
    const val DIR_CASE_PHOTOS = "۰۳_تصاویر_مستندات_بازرسی"
    const val DIR_CASE_NCS = "۰۴_موارد_عدم_انطباق_و_اصلاح"

    const val DIR_TRAINING_COURSES = "۰۲_دوره‌های_آموزشی_و_گواهینامه‌ها"
    const val DIR_COURSE_CERTS = "۰۱_گواهینامه‌های_صادرشده"
    const val DIR_COURSE_INVOICES = "۰۲_فاکتورها_و_پیش_فاکتورهای_دوره"
    const val DIR_COURSE_ROSTER = "۰۳_صورتجلسه_حضور_و_نمرات"

    const val DIR_EQUIPMENT_QR = "۰۳_تجهیزات_و_برچسب‌های_QR"
    const val DIR_REPORTS_DATA = "۰۴_گزارش‌های_اکسل_و_بایگانی_داده‌ها"
    const val DIR_SEALS_SIGNATURES = "۰۵_مهر_و_امضاهای_دیجیتال"

    const val DIR_CONTRACTING = "۰۶_پروژه‌ها_و_پیمانکاری"
    const val DIR_CONTRACT_STATEMENTS = "صورت‌وضعیت‌ها"
    const val DIR_CONTRACT_DAILY_LOGS = "گزارش‌های_روزانه_و_عکس‌ها"

    const val DIR_ADMIN_OFFICE = "۰۷_امور_اداری_و_دبیرخانه"
    const val DIR_ADMIN_LETTERS = "نامه‌ها"
    const val DIR_ADMIN_PAYROLL = "حقوق_و_دستمزد"
    const val DIR_ADMIN_MINUTES = "صورتجلسات"

    private val invalidFsCharsRegex = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]+")
    private val multiSpaceOrUnderscoreRegex = Regex("[\\s_]+")

    fun sanitizeSegment(raw: String, fallback: String = "بدون_عنوان", maxLen: Int = 56): String {
        val cleaned = raw
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace(invalidFsCharsRegex, "_")
            .replace(multiSpaceOrUnderscoreRegex, "_")
            .trim('_', '.', ' ')
            .take(maxLen)
            .trim('_', '.', ' ')
        return cleaned.ifBlank { fallback }
    }

    fun padIndex(indexOneBased: Int, width: Int = 2): String {
        val raw = indexOneBased.coerceAtLeast(0).toString().padStart(width, '0')
        return ShamsiCalendar.toPersianDigits(raw)
    }

    private const val ARCHIVE_PREFS = "parham_archive_prefs"
    private const val KEY_LIVE_TREE_URI = "live_tree_uri"
    private const val KEY_LIVE_ROOT_FOLDER = "live_root_folder"
    private const val KEY_LIVE_SAF_DIRECT = "live_saf_direct"
    private val liveWriteLock = Any()

    private val _liveStatusFlow = MutableStateFlow(LiveArchiveStatusRecord())
    val liveStatusFlow: StateFlow<LiveArchiveStatusRecord> = _liveStatusFlow.asStateFlow()

    private val _pinnedTreeLabelFlow = MutableStateFlow<String?>(null)
    val pinnedTreeLabelFlow: StateFlow<String?> = _pinnedTreeLabelFlow.asStateFlow()

    private val _activeMotherFolderFlow = MutableStateFlow("")
    val activeMotherFolderFlow: StateFlow<String> = _activeMotherFolderFlow.asStateFlow()

    fun refreshPinnedLabel(context: Context, workspaceName: String = ""): String? {
        val lbl = getPinnedLiveTreeLabel(context)
        _pinnedTreeLabelFlow.value = lbl
        _activeMotherFolderFlow.value = getActiveMotherFolderName(context, workspaceName)
        return lbl
    }

    fun liveRootFolderName(workspaceName: String): String {
        val safeWs = sanitizeSegment(workspaceName, fallback = "پرهام_ایمن_پرداز_جنوب", maxLen = 36)
        return "بایگانی_اسناد_$safeWs"
    }

    fun resolveLiveMotherFolderName(savedRootFolder: String?, workspaceName: String): String {
        val cleaned = savedRootFolder?.trim().orEmpty()
        return if (cleaned.isNotBlank()) cleaned else liveRootFolderName(workspaceName)
    }

    fun resolveSafTargetConfig(
        treeFolderName: String,
        hasArchiveSubDirs: Boolean,
        activeRootFolder: String
    ): Pair<Boolean, String> {
        val trimmedName = treeFolderName.trim()
        val isArchiveName = trimmedName.startsWith("بایگانی_جامع_") ||
            trimmedName.startsWith("بایگانی_اسناد_")
        return if (hasArchiveSubDirs || isArchiveName) {
            true to ""
        } else {
            false to activeRootFolder
        }
    }

    fun getActiveMotherFolderName(context: Context, workspaceName: String): String {
        val prefs = context.getSharedPreferences(ARCHIVE_PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_LIVE_ROOT_FOLDER, null)
        return resolveLiveMotherFolderName(saved, workspaceName)
    }

    fun isPinnedTreeDirectMotherFolder(context: Context): Boolean {
        val prefs = context.getSharedPreferences(ARCHIVE_PREFS, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_LIVE_SAF_DIRECT, false)
    }

    fun resetActiveMotherFolderToDefault(context: Context, workspaceName: String): String {
        val def = liveRootFolderName(workspaceName)
        context.getSharedPreferences(ARCHIVE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIVE_ROOT_FOLDER, def)
            .putBoolean(KEY_LIVE_SAF_DIRECT, false)
            .apply()
        _activeMotherFolderFlow.value = def
        return def
    }

    private fun updateActiveMotherFolderPrefs(
        context: Context,
        motherFolderName: String,
        safDirect: Boolean? = null
    ) {
        val clean = motherFolderName.trim()
        if (clean.isBlank()) return
        val editor = context.getSharedPreferences(ARCHIVE_PREFS, Context.MODE_PRIVATE).edit()
        editor.putString(KEY_LIVE_ROOT_FOLDER, clean)
        if (safDirect != null) {
            editor.putBoolean(KEY_LIVE_SAF_DIRECT, safDirect)
        }
        editor.apply()
        _activeMotherFolderFlow.value = clean
    }

    private fun detectExistingMotherFolder(context: Context, treeUri: Uri): Pair<Boolean, String> {
        val resolver = context.contentResolver
        val label = formatTreeUriLabel(treeUri)
        val folderName = label.substringAfterLast('/').substringAfterLast(':').trim()
        val knownArchiveDirs = setOf(
            DIR_INSPECTION_CASES,
            DIR_TRAINING_COURSES,
            DIR_EQUIPMENT_QR,
            DIR_REPORTS_DATA,
            DIR_SEALS_SIGNATURES,
            DIR_CONTRACTING,
            DIR_ADMIN_OFFICE
        )
        var hasArchiveSubDirs = false
        try {
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else ""
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR && name in knownArchiveDirs) {
                        hasArchiveSubDirs = true
                        break
                    }
                }
            }
        } catch (_: Throwable) {
        }
        val (isDirect, _) = resolveSafTargetConfig(folderName, hasArchiveSubDirs, "")
        return isDirect to folderName
    }

    fun buildOrganizedRelativePath(
        workspaceName: String,
        relativeDirSegments: List<String>,
        fileName: String,
        motherFolderOverride: String? = null
    ): String {
        val root = motherFolderOverride?.takeIf { it.isNotBlank() } ?: liveRootFolderName(workspaceName)
        val parts = listOf(root) +
            relativeDirSegments.filter { it.isNotBlank() } +
            fileName
        return parts.joinToString("/")
    }

    fun getPinnedLiveTreeUri(context: Context): Uri? {
        val prefs = context.getSharedPreferences(ARCHIVE_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LIVE_TREE_URI, null)
            ?.takeIf { it.isNotBlank() }
            ?: run {
                _pinnedTreeLabelFlow.value = null
                return null
            }
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: run {
            _pinnedTreeLabelFlow.value = null
            return null
        }
        val hasPerm = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isWritePermission
        }
        if (!hasPerm) {
            prefs.edit().remove(KEY_LIVE_TREE_URI).remove(KEY_LIVE_SAF_DIRECT).apply()
            _pinnedTreeLabelFlow.value = null
            return null
        }
        _pinnedTreeLabelFlow.value = formatTreeUriLabel(uri)
        return uri
    }

    fun setPinnedLiveTreeUri(context: Context, uri: Uri?) {
        val prefs = context.getSharedPreferences(ARCHIVE_PREFS, Context.MODE_PRIVATE)
        if (uri == null) {
            prefs.edit().remove(KEY_LIVE_TREE_URI).remove(KEY_LIVE_SAF_DIRECT).apply()
            _pinnedTreeLabelFlow.value = null
            return
        }
        val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
            android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }
        val hasPerm = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isWritePermission
        }
        if (hasPerm) {
            val (isDirect, folderName) = detectExistingMotherFolder(context, uri)
            val editor = prefs.edit()
                .putString(KEY_LIVE_TREE_URI, uri.toString())
                .putBoolean(KEY_LIVE_SAF_DIRECT, isDirect)
            if (isDirect && folderName.isNotBlank()) {
                editor.putString(KEY_LIVE_ROOT_FOLDER, folderName)
                _activeMotherFolderFlow.value = folderName
            }
            editor.apply()
            _pinnedTreeLabelFlow.value = formatTreeUriLabel(uri)
        }
    }

    fun formatTreeUriLabel(uri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        return docId?.substringAfter(':')?.ifBlank { docId } ?: uri.lastPathSegment ?: "پوشه انتخابی"
    }

    /**
     * Takes persistable RW permission, verifies that the permission actually persisted
     * in ContentResolver.persistedUriPermissions, and tests creating & deleting a small probe
     * document so virtual/non-writable providers (such as Android's Downloads root) fail loudly
     * right when the user selects them.
     *
     * Automatically detects if [uri] is already an organized mother folder (contains archive dirs
     * or starts with بایگانی_جامع_ / بایگانی_اسناد_) so files are stored directly inside it.
     */
    fun verifyAndPinLiveTreeUri(
        context: Context,
        uri: Uri,
        motherFolderNameOverride: String? = null,
        workspaceName: String = ""
    ): Result<String> {
        return try {
            val resolver = context.contentResolver
            val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            resolver.takePersistableUriPermission(uri, flags)
            val persisted = resolver.persistedUriPermissions.any {
                it.uri == uri && it.isWritePermission
            }
            if (!persisted) {
                throw IllegalStateException("سیستم اجازه دسترسی دائمی به این مسیر را ثبت نکرد. لطفاً یک پوشه داخل حافظه داخلی یا Documents انتخاب/ایجاد کنید.")
            }
            val rootDocId = DocumentsContract.getTreeDocumentId(uri)
            val rootUri = DocumentsContract.buildDocumentUriUsingTree(uri, rootDocId)
            val probeName = ".parham_write_probe_${System.currentTimeMillis()}.tmp"
            val createdUri = DocumentsContract.createDocument(resolver, rootUri, "application/octet-stream", probeName)
                ?: throw IllegalStateException("سیستم اجازه ساخت پوشه و فایل در این مسیر را نمی‌دهد. لطفاً یک پوشه داخل حافظه داخلی یا Documents انتخاب/ایجاد کنید.")
            try {
                resolver.openOutputStream(createdUri)?.use {
                    it.write(byteArrayOf(0x50))
                    it.flush()
                } ?: throw IllegalStateException("امکان نوشتن در پوشه انتخابی وجود ندارد.")
            } finally {
                runCatching { DocumentsContract.deleteDocument(resolver, createdUri) }
            }

            val (isDirect, detectedName) = detectExistingMotherFolder(context, uri)
            val resolvedMotherName = when {
                !motherFolderNameOverride.isNullOrBlank() -> motherFolderNameOverride.trim()
                isDirect && detectedName.isNotBlank() -> detectedName
                else -> getActiveMotherFolderName(context, workspaceName)
            }
            val label = formatTreeUriLabel(uri)
            context.getSharedPreferences(ARCHIVE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LIVE_TREE_URI, uri.toString())
                .putBoolean(KEY_LIVE_SAF_DIRECT, isDirect)
                .putString(KEY_LIVE_ROOT_FOLDER, resolvedMotherName)
                .commit()
            _pinnedTreeLabelFlow.value = label
            _activeMotherFolderFlow.value = resolvedMotherName
            Result.success(label)
        } catch (t: Throwable) {
            Log.w("FullArchiveExporter", "verifyAndPinLiveTreeUri failed for $uri", t)
            val msg = t.message?.takeIf { it.isNotBlank() }
                ?: "پوشه انتخاب‌شده قابل نوشتن نیست. لطفاً داخل حافظه داخلی (یا Documents) یک پوشه جدید بسازید و انتخاب کنید."
            _pinnedTreeLabelFlow.value = getPinnedLiveTreeLabel(context)
            Result.failure(IllegalStateException(msg, t))
        }
    }

    fun getPinnedLiveTreeLabel(context: Context): String? {
        val uri = getPinnedLiveTreeUri(context) ?: return null
        return formatTreeUriLabel(uri)
    }

    fun shouldWriteDownloadsFallback(
        hasPinnedTree: Boolean,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Boolean = !hasPinnedTree && sdkInt >= Build.VERSION_CODES.Q

    fun saveLiveDocumentBytes(
        context: Context,
        workspaceName: String,
        relativeDirSegments: List<String>,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<String> = synchronized(liveWriteLock) {
        val rootName = getActiveMotherFolderName(context, workspaceName)
        val cleanDirs = relativeDirSegments.filter { it.isNotBlank() }
        val savedLabels = mutableListOf<String>()
        var downloadsError: Throwable? = null
        var safError: Throwable? = null

        val pinnedUri = getPinnedLiveTreeUri(context)
        val isDirectSaf = if (pinnedUri != null) isPinnedTreeDirectMotherFolder(context) else false

        if (pinnedUri != null) {
            val safRoot = if (isDirectSaf) "" else rootName
            try {
                DocumentTreeArchiveSink(context, pinnedUri, safRoot).writeBytes(cleanDirs, fileName, mimeType, bytes)
                val folderLbl = formatTreeUriLabel(pinnedUri)
                val sub = if (cleanDirs.isEmpty()) "" else "/${cleanDirs.joinToString("/")}"
                val rootPart = if (safRoot.isBlank()) "" else "/$safRoot"
                savedLabels += "$folderLbl$rootPart$sub/$fileName"
            } catch (t: Throwable) {
                Log.w("FullArchiveExporter", "SAF live write failed for $fileName", t)
                safError = t
            }
        } else if (shouldWriteDownloadsFallback(hasPinnedTree = false)) {
            try {
                MediaStoreDownloadsSink(context, rootName).writeBytes(cleanDirs, fileName, mimeType, bytes)
                val sub = if (cleanDirs.isEmpty()) "" else "/${cleanDirs.joinToString("/")}"
                savedLabels += "Downloads/$rootName$sub/$fileName"
            } catch (t: Throwable) {
                Log.w("FullArchiveExporter", "Downloads live write failed for $fileName", t)
                downloadsError = t
            }
        }

        val nowStr = ShamsiCalendar.nowTimeStr()
        return if (safError != null) {
            val errMsg = safError.message?.takeIf { it.isNotBlank() }
                ?: "خطا در ذخیره فایل $fileName در پوشه انتخاب‌شده"
            _liveStatusFlow.value = LiveArchiveStatusRecord(
                lastSavedDest = if (savedLabels.isNotEmpty()) savedLabels.joinToString(" و ") else _liveStatusFlow.value.lastSavedDest,
                lastError = errMsg,
                lastUpdatedAt = nowStr
            )
            Result.failure(IllegalStateException(errMsg, safError))
        } else if (savedLabels.isNotEmpty()) {
            val dest = savedLabels.joinToString(" و ")
            _liveStatusFlow.value = LiveArchiveStatusRecord(
                lastSavedDest = dest,
                lastError = "",
                lastUpdatedAt = nowStr
            )
            Result.success(dest)
        } else {
            val fallbackMsg = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && pinnedUri == null) {
                "در اندروید ۸ و پایین‌تر ابتدا از بخش «مدیریت»، پوشه مادر ذخیره خودکار را انتخاب کنید."
            } else {
                downloadsError?.message?.takeIf { it.isNotBlank() } ?: "خطا در ذخیره فایل $fileName در پوشه بایگانی"
            }
            _liveStatusFlow.value = LiveArchiveStatusRecord(
                lastSavedDest = _liveStatusFlow.value.lastSavedDest,
                lastError = fallbackMsg,
                lastUpdatedAt = nowStr
            )
            Result.failure(IllegalStateException(fallbackMsg, downloadsError))
        }
    }

    fun saveLiveDocumentFile(
        context: Context,
        workspaceName: String,
        relativeDirSegments: List<String>,
        fileName: String,
        mimeType: String,
        sourceFile: File
    ): Result<String> {
        if (!sourceFile.exists() || sourceFile.length() <= 0L) {
            return Result.failure(IllegalStateException("فایل مبدأ برای ذخیره موجود نیست."))
        }
        return runCatching { sourceFile.readBytes() }.fold(
            onSuccess = { bytes ->
                saveLiveDocumentBytes(
                    context = context,
                    workspaceName = workspaceName,
                    relativeDirSegments = relativeDirSegments,
                    fileName = fileName,
                    mimeType = mimeType,
                    bytes = bytes
                )
            },
            onFailure = { Result.failure(it) }
        )
    }

    fun rootFolderName(
        workspaceName: String,
        dateShamsi: String,
        timeStr: String = ""
    ): String {
        val safeWs = sanitizeSegment(workspaceName, fallback = "پرهام_ایمن_پرداز_جنوب", maxLen = 36)
        val safeDate = sanitizeSegment(dateShamsi.replace("/", "-"), fallback = "1404", maxLen = 16)
        val safeTime = sanitizeSegment(timeStr.replace(":", ""), fallback = "", maxLen = 8)
        return if (safeTime.isNotBlank()) {
            "بایگانی_جامع_${safeWs}_${safeDate}_$safeTime"
        } else {
            "بایگانی_جامع_${safeWs}_$safeDate"
        }
    }

    fun caseFolderName(caseItem: InspectionCase): String {
        val code = sanitizeSegment(caseItem.caseNo.replace("/", "-"), fallback = "پرونده", maxLen = 24)
        val client = sanitizeSegment(caseItem.clientName, fallback = "کارفرما", maxLen = 28)
        val service = sanitizeSegment(caseItem.serviceName, fallback = "خدمات_ایمنی", maxLen = 24)
        return "${code}_-_${client}_-_$service"
    }

    fun courseFolderName(course: TrainingCourse): String {
        val code = sanitizeSegment(course.courseCode.replace("/", "-"), fallback = "دوره", maxLen = 24)
        val title = sanitizeSegment(course.title, fallback = "دوره_آموزشی", maxLen = 36)
        return "${code}_-_$title"
    }

    fun inspectionCertFileName(caseItem: InspectionCase): String {
        val code = sanitizeSegment(caseItem.caseNo.replace("/", "-"), fallback = "case", maxLen = 24)
        val track = sanitizeSegment(caseItem.trackingCode.replace("/", "-"), fallback = "", maxLen = 24)
        return if (caseItem.stage >= 4 && track.isNotBlank()) {
            "گواهینامه_و_گزارش_ارزیابی_${code}_-_$track.pdf"
        } else if (caseItem.stage >= 4) {
            "گواهینامه_و_گزارش_ارزیابی_${code}.pdf"
        } else {
            "گزارش_فنی_ارزیابی_${code}.pdf"
        }
    }

    fun caseFinancialFileName(caseItem: InspectionCase): String {
        val code = sanitizeSegment(caseItem.caseNo.replace("/", "-"), fallback = "case", maxLen = 24)
        val prefix = if (caseItem.stage >= 1) "فاکتور_رسمی" else "پیش_فاکتور"
        return "${prefix}_$code.pdf"
    }

    fun caseContractFileName(caseItem: InspectionCase): String {
        val code = sanitizeSegment(caseItem.caseNo.replace("/", "-"), fallback = "case", maxLen = 24)
        return "قرارداد_$code.pdf"
    }

    fun courseCertFileName(certNo: String, attendeeName: String): String {
        val safeCert = sanitizeSegment(certNo.replace("/", "-"), fallback = "CERT", maxLen = 24)
        val safeName = sanitizeSegment(attendeeName, fallback = "فراگیر", maxLen = 30)
        return "گواهینامه_${safeCert}_-_$safeName.pdf"
    }

    fun courseBatchCertFileName(courseCode: String, count: Int): String {
        val safeCode = sanitizeSegment(courseCode.replace("/", "-"), fallback = "CRS", maxLen = 24)
        return "مجموعه_کامل_گواهینامه‌های_${safeCode}_${ShamsiCalendar.toPersianDigits(count.toString())}_نفر.pdf"
    }

    fun courseRosterFileName(courseCode: String): String {
        val safeCode = sanitizeSegment(courseCode.replace("/", "-"), fallback = "CRS", maxLen = 24)
        return "صورتجلسه_حضور_و_نمرات_$safeCode.pdf"
    }

    fun courseInvoiceFileName(invoiceNo: String, partyName: String, invoiceStage: Int): String {
        val kind = if (invoiceStage >= 1) "فاکتور_رسمی" else "پیش_فاکتور"
        val safeNo = sanitizeSegment(invoiceNo.replace("/", "-"), fallback = "INV", maxLen = 24)
        val safeParty = sanitizeSegment(partyName, fallback = "طرف_حساب", maxLen = 28)
        return "${kind}_${safeNo}_-_$safeParty.pdf"
    }

    fun casePhotoFileName(indexOneBased: Int, photo: CasePhoto): String {
        val idxStr = padIndex(indexOneBased)
        val topic = sanitizeSegment(photo.caption.ifBlank { photo.itemKey }, fallback = "مستند", maxLen = 30)
        val date = sanitizeSegment(photo.capturedAtShamsi.replace("/", "-").replace(":", ""), fallback = "", maxLen = 18)
        return if (date.isNotBlank()) {
            "تصویر_${idxStr}_${topic}_$date.jpg"
        } else {
            "تصویر_${idxStr}_$topic.jpg"
        }
    }

    fun ncFixPhotoFileName(indexOneBased: Int, source: String): String {
        val idxStr = padIndex(indexOneBased)
        val safeSrc = sanitizeSegment(source, fallback = "عدم_انطباق", maxLen = 32)
        return "رفع_عدم_انطباق_${idxStr}_$safeSrc.jpg"
    }

    fun ncListFileName(caseItem: InspectionCase): String {
        val code = sanitizeSegment(caseItem.caseNo.replace("/", "-"), "case")
        return "فهرست_عدم_انطباق‌های_$code.txt"
    }

    fun contractFolderName(contract: ContractProject): String {
        val code = sanitizeSegment(contract.contractCode.replace("/", "-"), fallback = "پیمان", maxLen = 24)
        val title = sanitizeSegment(contract.title, fallback = "پروژه", maxLen = 36)
        return "${code}_-_$title"
    }

    fun statementFileName(statement: ProgressStatement): String {
        val code = sanitizeSegment(statement.statementCode.replace("/", "-"), fallback = "PS", maxLen = 24)
        val kind = if (statement.isFinal) "قطعی" else "موقت"
        return "صورت_وضعیت_${kind}_$code.pdf"
    }

    fun officeLetterFileName(letter: OfficeLetter): String {
        val code = sanitizeSegment(letter.letterNo.replace("/", "-"), fallback = "LTR", maxLen = 24)
        val subj = sanitizeSegment(letter.subject, fallback = "نامه", maxLen = 28)
        return "${code}_-_$subj.pdf"
    }

    fun payrollRunFileName(run: PayrollRun): String {
        val p = sanitizeSegment(run.periodLabel.replace("/", "-"), fallback = "1405-01", maxLen = 16)
        return "لیست_کامل_حقوق_$p.pdf"
    }

    fun payrollSlipFileName(run: PayrollRun, slip: PayrollSlip): String {
        val p = sanitizeSegment(run.periodLabel.replace("/", "-"), fallback = "1405-01", maxLen = 16)
        val name = sanitizeSegment(slip.staffName, fallback = "همکار", maxLen = 28)
        return "فیش_حقوق_${p}_-_$name.pdf"
    }

    fun meetingMinutesFileName(minutes: MeetingMinutes): String {
        val code = sanitizeSegment(minutes.minuteNo.replace("/", "-"), fallback = "MTG", maxLen = 24)
        val title = sanitizeSegment(minutes.title, fallback = "صورتجلسه", maxLen = 28)
        return "${code}_-_$title.pdf"
    }

    fun ensureUniqueFileName(usedNamesInFolder: MutableSet<String>, desiredFileName: String): String {
        val key = desiredFileName.lowercase()
        if (usedNamesInFolder.add(key)) return desiredFileName
        val dotIdx = desiredFileName.lastIndexOf('.')
        val base = if (dotIdx > 0) desiredFileName.substring(0, dotIdx) else desiredFileName
        val ext = if (dotIdx > 0) desiredFileName.substring(dotIdx) else ""
        var counter = 2
        while (true) {
            val candidate = "${base}_${ShamsiCalendar.toPersianDigits(counter.toString())}$ext"
            if (usedNamesInFolder.add(candidate.lowercase())) return candidate
            counter++
        }
    }

    suspend fun exportToDownloads(
        context: Context,
        workspace: Workspace,
        clients: List<Client>,
        staff: List<StaffMember>,
        services: List<ServiceTemplate>,
        equipment: List<EquipmentItem>,
        cases: List<InspectionCase>,
        courses: List<TrainingCourse>,
        nonConformities: List<NonConformity>,
        pettyCash: List<PettyCashTx>,
        journals: List<JournalEntry>,
        cheques: List<ChequeItem>,
        suppliers: List<Supplier>,
        purchases: List<PurchaseInvoice>,
        casePhotosMap: Map<String, List<CasePhoto>>,
        caseProjectPlansMap: Map<String, List<CaseProjectPlan>> = emptyMap(),
        workspaceLicenses: List<InspectionLicenseItem> = emptyList(),
        useDigitalStamp: Boolean = true,
        includeTimeSuffix: Boolean = true,
        contracts: List<ContractProject> = emptyList(),
        contractStatementsMap: Map<String, List<ProgressStatement>> = emptyMap(),
        subcontractsMap: Map<String, List<SubcontractAgreement>> = emptyMap(),
        subcontractStatementsMap: Map<String, List<SubcontractStatement>> = emptyMap(),
        dailyLogsMap: Map<String, List<DailySiteLog>> = emptyMap(),
        officeLetters: List<OfficeLetter> = emptyList(),
        leaveRequests: List<LeaveMissionRequest> = emptyList(),
        payrollRuns: List<PayrollRun> = emptyList(),
        meetingMinutes: List<MeetingMinutes> = emptyList(),
        officeTasks: List<OfficeTask> = emptyList(),
        onProgress: (FullArchiveProgress) -> Unit = {}
    ): Result<FullArchiveResult> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return Result.failure(
                IllegalStateException("ذخیره مستقیم در Downloads روی اندروید ۸ و پایین‌تر پشتیبانی نمی‌شود؛ از دکمه «انتخاب پوشه دلخواه» استفاده کنید.")
            )
        }
        val rootName = getSavedExportRootOrNew(context, workspace.name, includeTimeSuffix)
        val result = runExport(
            context = context,
            sink = MediaStoreDownloadsSink(context, rootName),
            rootFolderName = rootName,
            destinationLabel = "Downloads/$rootName",
            workspace = workspace,
            clients = clients,
            staff = staff,
            services = services,
            equipment = equipment,
            cases = cases,
            courses = courses,
            nonConformities = nonConformities,
            pettyCash = pettyCash,
            journals = journals,
            cheques = cheques,
            suppliers = suppliers,
            purchases = purchases,
            casePhotosMap = casePhotosMap,
            caseProjectPlansMap = caseProjectPlansMap,
            workspaceLicenses = workspaceLicenses,
            useDigitalStamp = useDigitalStamp,
            contracts = contracts,
            contractStatementsMap = contractStatementsMap,
            subcontractsMap = subcontractsMap,
            subcontractStatementsMap = subcontractStatementsMap,
            dailyLogsMap = dailyLogsMap,
            officeLetters = officeLetters,
            leaveRequests = leaveRequests,
            payrollRuns = payrollRuns,
            meetingMinutes = meetingMinutes,
            officeTasks = officeTasks,
            onProgress = onProgress
        )
        result.onSuccess {
            updateActiveMotherFolderPrefs(context, rootName)
        }
        return result
    }

    private fun getSavedExportRootOrNew(context: Context, workspaceName: String, includeTimeSuffix: Boolean): String {
        val prefs = context.getSharedPreferences(ARCHIVE_PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_LIVE_ROOT_FOLDER, null)?.takeIf { it.isNotBlank() }
        if (!includeTimeSuffix && existing != null) {
            return existing
        }
        val today = ShamsiCalendar.todayShamsi()
        return rootFolderName(
            workspaceName = workspaceName,
            dateShamsi = today,
            timeStr = if (includeTimeSuffix) ShamsiCalendar.nowTimeStr() else ""
        )
    }

    suspend fun exportToDocumentTree(
        context: Context,
        treeUri: Uri,
        workspace: Workspace,
        clients: List<Client>,
        staff: List<StaffMember>,
        services: List<ServiceTemplate>,
        equipment: List<EquipmentItem>,
        cases: List<InspectionCase>,
        courses: List<TrainingCourse>,
        nonConformities: List<NonConformity>,
        pettyCash: List<PettyCashTx>,
        journals: List<JournalEntry>,
        cheques: List<ChequeItem>,
        suppliers: List<Supplier>,
        purchases: List<PurchaseInvoice>,
        casePhotosMap: Map<String, List<CasePhoto>>,
        caseProjectPlansMap: Map<String, List<CaseProjectPlan>> = emptyMap(),
        workspaceLicenses: List<InspectionLicenseItem> = emptyList(),
        useDigitalStamp: Boolean = true,
        includeTimeSuffix: Boolean = false,
        contracts: List<ContractProject> = emptyList(),
        contractStatementsMap: Map<String, List<ProgressStatement>> = emptyMap(),
        subcontractsMap: Map<String, List<SubcontractAgreement>> = emptyMap(),
        subcontractStatementsMap: Map<String, List<SubcontractStatement>> = emptyMap(),
        dailyLogsMap: Map<String, List<DailySiteLog>> = emptyMap(),
        officeLetters: List<OfficeLetter> = emptyList(),
        leaveRequests: List<LeaveMissionRequest> = emptyList(),
        payrollRuns: List<PayrollRun> = emptyList(),
        meetingMinutes: List<MeetingMinutes> = emptyList(),
        officeTasks: List<OfficeTask> = emptyList(),
        onProgress: (FullArchiveProgress) -> Unit = {}
    ): Result<FullArchiveResult> {
        val (isDirectExisting, detectedName) = detectExistingMotherFolder(context, treeUri)
        val rootName = if (isDirectExisting && detectedName.isNotBlank()) {
            detectedName
        } else {
            getSavedExportRootOrNew(context, workspace.name, includeTimeSuffix)
        }
        val sinkRoot = if (isDirectExisting) "" else rootName
        val folderLabel = formatTreeUriLabel(treeUri)
        val destLabel = if (isDirectExisting) folderLabel else "$folderLabel/$rootName"

        val result = runExport(
            context = context,
            sink = DocumentTreeArchiveSink(context, treeUri, sinkRoot),
            rootFolderName = rootName,
            destinationLabel = destLabel,
            workspace = workspace,
            clients = clients,
            staff = staff,
            services = services,
            equipment = equipment,
            cases = cases,
            courses = courses,
            nonConformities = nonConformities,
            pettyCash = pettyCash,
            journals = journals,
            cheques = cheques,
            suppliers = suppliers,
            purchases = purchases,
            casePhotosMap = casePhotosMap,
            caseProjectPlansMap = caseProjectPlansMap,
            workspaceLicenses = workspaceLicenses,
            useDigitalStamp = useDigitalStamp,
            contracts = contracts,
            contractStatementsMap = contractStatementsMap,
            subcontractsMap = subcontractsMap,
            subcontractStatementsMap = subcontractStatementsMap,
            dailyLogsMap = dailyLogsMap,
            officeLetters = officeLetters,
            leaveRequests = leaveRequests,
            payrollRuns = payrollRuns,
            meetingMinutes = meetingMinutes,
            officeTasks = officeTasks,
            onProgress = onProgress
        )
        result.onSuccess {
            val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.takePersistableUriPermission(treeUri, flags) }
            val hasPerm = context.contentResolver.persistedUriPermissions.any {
                it.uri == treeUri && it.isWritePermission
            }
            if (hasPerm) {
                context.getSharedPreferences(ARCHIVE_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LIVE_TREE_URI, treeUri.toString())
                    .putBoolean(KEY_LIVE_SAF_DIRECT, isDirectExisting)
                    .putString(KEY_LIVE_ROOT_FOLDER, rootName)
                    .commit()
                _pinnedTreeLabelFlow.value = folderLabel
                _activeMotherFolderFlow.value = rootName
            } else {
                updateActiveMotherFolderPrefs(context, rootName)
            }
        }
        return result
    }

    suspend fun syncAllToLiveFolder(
        context: Context,
        workspace: Workspace,
        clients: List<Client>,
        staff: List<StaffMember>,
        services: List<ServiceTemplate>,
        equipment: List<EquipmentItem>,
        cases: List<InspectionCase>,
        courses: List<TrainingCourse>,
        nonConformities: List<NonConformity>,
        pettyCash: List<PettyCashTx>,
        journals: List<JournalEntry>,
        cheques: List<ChequeItem>,
        suppliers: List<Supplier>,
        purchases: List<PurchaseInvoice>,
        casePhotosMap: Map<String, List<CasePhoto>>,
        caseProjectPlansMap: Map<String, List<CaseProjectPlan>> = emptyMap(),
        workspaceLicenses: List<InspectionLicenseItem> = emptyList(),
        useDigitalStamp: Boolean = true,
        contracts: List<ContractProject> = emptyList(),
        contractStatementsMap: Map<String, List<ProgressStatement>> = emptyMap(),
        subcontractsMap: Map<String, List<SubcontractAgreement>> = emptyMap(),
        subcontractStatementsMap: Map<String, List<SubcontractStatement>> = emptyMap(),
        dailyLogsMap: Map<String, List<DailySiteLog>> = emptyMap(),
        officeLetters: List<OfficeLetter> = emptyList(),
        leaveRequests: List<LeaveMissionRequest> = emptyList(),
        payrollRuns: List<PayrollRun> = emptyList(),
        meetingMinutes: List<MeetingMinutes> = emptyList(),
        officeTasks: List<OfficeTask> = emptyList(),
        onProgress: (FullArchiveProgress) -> Unit = {}
    ): Result<FullArchiveResult> {
        val rootName = getActiveMotherFolderName(context, workspace.name)
        val sinks = mutableListOf<ArchiveSink>()
        val destParts = mutableListOf<String>()
        val pinnedUri = getPinnedLiveTreeUri(context)
        if (pinnedUri != null) {
            val isDirectSaf = isPinnedTreeDirectMotherFolder(context)
            val safRoot = if (isDirectSaf) "" else rootName
            sinks += DocumentTreeArchiveSink(context, pinnedUri, safRoot)
            val lbl = formatTreeUriLabel(pinnedUri)
            destParts += if (safRoot.isBlank()) lbl else "$lbl/$safRoot"
        } else if (shouldWriteDownloadsFallback(hasPinnedTree = false)) {
            sinks += MediaStoreDownloadsSink(context, rootName)
            destParts += "Downloads/$rootName"
        }
        if (sinks.isEmpty()) {
            return Result.failure(
                IllegalStateException("مسیر ذخیره خودکار در دسترس نیست؛ از بخش «مدیریت»، پوشه مادر را انتخاب کنید.")
            )
        }
        val composite = object : ArchiveSink {
            override fun writeBytes(relativeDirSegments: List<String>, fileName: String, mimeType: String, bytes: ByteArray) {
                synchronized(liveWriteLock) {
                    CompositeArchiveSink(sinks, setOf(0)).writeBytes(relativeDirSegments, fileName, mimeType, bytes)
                }
            }
        }
        val exportResult = runExport(
            context = context,
            sink = composite,
            rootFolderName = rootName,
            destinationLabel = destParts.joinToString(" و "),
            workspace = workspace,
            clients = clients,
            staff = staff,
            services = services,
            equipment = equipment,
            cases = cases,
            courses = courses,
            nonConformities = nonConformities,
            pettyCash = pettyCash,
            journals = journals,
            cheques = cheques,
            suppliers = suppliers,
            purchases = purchases,
            casePhotosMap = casePhotosMap,
            caseProjectPlansMap = caseProjectPlansMap,
            workspaceLicenses = workspaceLicenses,
            useDigitalStamp = useDigitalStamp,
            contracts = contracts,
            contractStatementsMap = contractStatementsMap,
            subcontractsMap = subcontractsMap,
            subcontractStatementsMap = subcontractStatementsMap,
            dailyLogsMap = dailyLogsMap,
            officeLetters = officeLetters,
            leaveRequests = leaveRequests,
            payrollRuns = payrollRuns,
            meetingMinutes = meetingMinutes,
            officeTasks = officeTasks,
            onProgress = onProgress
        )
        exportResult.onSuccess { info ->
            _liveStatusFlow.value = LiveArchiveStatusRecord(
                lastSavedDest = info.destinationLabel,
                lastError = if (info.failedFilesCount > 0) "${info.failedFilesCount} فایل ذخیره نشد." else "",
                lastUpdatedAt = ShamsiCalendar.nowTimeStr()
            )
        }.onFailure { err ->
            _liveStatusFlow.value = LiveArchiveStatusRecord(
                lastSavedDest = _liveStatusFlow.value.lastSavedDest,
                lastError = err.message ?: "خطا در همگام‌سازی بایگانی",
                lastUpdatedAt = ShamsiCalendar.nowTimeStr()
            )
        }
        return exportResult
    }

    private suspend fun runExport(
        context: Context,
        sink: ArchiveSink,
        rootFolderName: String,
        destinationLabel: String,
        workspace: Workspace,
        clients: List<Client>,
        staff: List<StaffMember>,
        services: List<ServiceTemplate>,
        equipment: List<EquipmentItem>,
        cases: List<InspectionCase>,
        courses: List<TrainingCourse>,
        nonConformities: List<NonConformity>,
        pettyCash: List<PettyCashTx>,
        journals: List<JournalEntry>,
        cheques: List<ChequeItem>,
        suppliers: List<Supplier>,
        purchases: List<PurchaseInvoice>,
        casePhotosMap: Map<String, List<CasePhoto>>,
        caseProjectPlansMap: Map<String, List<CaseProjectPlan>> = emptyMap(),
        workspaceLicenses: List<InspectionLicenseItem> = emptyList(),
        useDigitalStamp: Boolean,
        contracts: List<ContractProject> = emptyList(),
        contractStatementsMap: Map<String, List<ProgressStatement>> = emptyMap(),
        subcontractsMap: Map<String, List<SubcontractAgreement>> = emptyMap(),
        subcontractStatementsMap: Map<String, List<SubcontractStatement>> = emptyMap(),
        dailyLogsMap: Map<String, List<DailySiteLog>> = emptyMap(),
        officeLetters: List<OfficeLetter> = emptyList(),
        leaveRequests: List<LeaveMissionRequest> = emptyList(),
        payrollRuns: List<PayrollRun> = emptyList(),
        meetingMinutes: List<MeetingMinutes> = emptyList(),
        officeTasks: List<OfficeTask> = emptyList(),
        onProgress: (FullArchiveProgress) -> Unit
    ): Result<FullArchiveResult> = withContext(Dispatchers.IO) {
        val tempDir = File(context.cacheDir, "archive_tmp_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val clientById = clients.associateBy { it.id }
            val clientByName = clients.associateBy { it.name.trim().lowercase() }
            val serviceByCode = services.associateBy { it.code }
            val staffById = staff.associateBy { it.id }
            val usedNamesByFolder = HashMap<List<String>, MutableSet<String>>()

            fun uniqueName(dir: List<String>, desired: String): String {
                val set = usedNamesByFolder.getOrPut(dir) { HashSet() }
                return ensureUniqueFileName(set, desired)
            }

            // Estimate total steps for smooth progress bar
            val estCaseSteps = cases.sumOf { c ->
                val photos = casePhotosMap[c.id].orEmpty()
                val ncs = nonConformities.filter { it.caseId == c.id }
                3 + photos.size + ncs.count { it.fixPhotoThumb.isNotBlank() }
            }
            val estCourseSteps = courses.sumOf { crs ->
                val issued = crs.attendees.count { it.certNo.isNotBlank() }
                val invs = crs.allInvoices().count { it.totalAmount() > 0.0 || it.lineItems.isNotEmpty() || it.invoiceStage >= 1 }
                1 + issued + (if (issued > 0) 1 else 0) + invs
            }
            val totalSteps = (estCaseSteps + estCourseSteps + 6).coerceAtLeast(1)
            var currentStep = 0

            suspend fun report(label: String) {
                coroutineContext.ensureActive()
                currentStep = (currentStep + 1).coerceAtMost(totalSteps)
                withContext(Dispatchers.Main) {
                    onProgress(FullArchiveProgress(currentStep, totalSteps, label))
                }
            }

            var totalFilesWritten = 0
            var failedFilesCount = 0
            var trainingCertCount = 0
            var invoiceDocCount = 0
            var photoCount = 0
            var sealCount = 0
            val indexLines = mutableListOf<String>()

            indexLines += "========================================================"
            indexLines += "فهرست جامع بایگانی مدارک و اسناد — ${workspace.name.ifBlank { "پرهام ایمن پرداز جنوب" }}"
            indexLines += "تاریخ تهیه بایگانی: ${ShamsiCalendar.todayShamsi()} ساعت ${ShamsiCalendar.nowTimeStr()}"
            indexLines += "پوشه مادر: $rootFolderName"
            indexLines += "========================================================"
            indexLines += ""

            fun safeWriteFile(dir: List<String>, desiredName: String, mime: String, file: File): Boolean {
                return try {
                    val fn = uniqueName(dir, desiredName)
                    sink.writeFile(dir, fn, mime, file)
                    totalFilesWritten++
                    true
                } catch (_: Exception) {
                    failedFilesCount++
                    false
                } finally {
                    try {
                        file.delete()
                    } catch (_: Exception) {
                    }
                }
            }

            fun safeWriteBytes(dir: List<String>, desiredName: String, mime: String, bytes: ByteArray): Boolean {
                return try {
                    val fn = uniqueName(dir, desiredName)
                    sink.writeBytes(dir, fn, mime, bytes)
                    totalFilesWritten++
                    true
                } catch (_: Exception) {
                    failedFilesCount++
                    false
                }
            }

            val todaySafe = ShamsiCalendar.todayShamsi().replace("/", "-")

            // ==================== ۱. پرونده‌های ارزیابی ایمنی ====================
            indexLines += "۱. بخش پرونده‌های ارزیابی ایمنی (${cases.size} پرونده)"
            val usedCaseFolderKeys = HashSet<String>()
            cases.sortedWith(compareBy({ it.dateShamsi }, { it.caseNo })).forEach { c ->
                val baseFolder = caseFolderName(c)
                var caseFolder = baseFolder
                var dupIdx = 2
                while (!usedCaseFolderKeys.add(caseFolder.lowercase())) {
                    caseFolder = "${baseFolder}_${padIndex(dupIdx)}"
                    dupIdx++
                }
                val client = clientById[c.clientId] ?: clientByName[c.clientName.trim().lowercase()]
                val service = serviceByCode[c.serviceCode]
                val photos = casePhotosMap[c.id].orEmpty()
                val plans = caseProjectPlansMap[c.id].orEmpty()
                val caseNcs = nonConformities.filter { it.caseId == c.id }
                val inspectorSig = staffById[c.expertId]?.signatureImageBase64.orEmpty()

                indexLines += "  - [$caseFolder]"
                indexLines += "    کارفرما: ${c.clientName} | خدمت: ${c.serviceName} | وضعیت مرحله: ${c.stage} | کد رهگیری: ${c.trackingCode.ifBlank { "-" }}"

                // 1.1 Report / Certificate PDF
                report("صدور گزارش/گواهینامه پرونده ${c.caseNo}...")
                val hasTechnicalContent = c.stage >= 3 ||
                    c.trackingCode.isNotBlank() ||
                    c.testResults.any { it.hasEnteredValue() } ||
                    c.checklistAnswers.isNotEmpty() ||
                    photos.isNotEmpty() ||
                    plans.isNotEmpty() ||
                    (c.includeProjectPlanInReport && c.projectPlanImageBase64.isNotBlank())
                if (hasTechnicalContent) {
                    val tmpReport = File(tempDir, "rep_${c.id.ifBlank { c.caseNo }}.pdf")
                    PdfGenerator.exportInspectionReportPdf(
                        context = context,
                        workspace = workspace,
                        caseItem = c,
                        service = service,
                        client = client,
                        equipment = equipment,
                        photos = photos,
                        projectPlans = plans,
                        workspaceLicenses = workspaceLicenses,
                        useDigitalStamp = useDigitalStamp,
                        inspectorSigBase64 = inspectorSig,
                        silentOutputFile = tmpReport
                    )
                    if (tmpReport.exists()) {
                        safeWriteFile(
                            listOf(DIR_INSPECTION_CASES, caseFolder, DIR_CASE_CERTIFICATES),
                            inspectionCertFileName(c),
                            "application/pdf",
                            tmpReport
                        )
                    }
                }

                // 1.2 Invoice / Proforma & Contract
                report("صدور فاکتور و قرارداد پرونده ${c.caseNo}...")
                val tmpFin = File(tempDir, "fin_${c.id.ifBlank { c.caseNo }}.pdf")
                PdfGenerator.exportInvoicePdf(
                    context = context,
                    workspace = workspace,
                    caseItem = c,
                    client = client,
                    isProforma = c.stage == 0,
                    useDigitalStamp = useDigitalStamp,
                    inspectorSigBase64 = inspectorSig,
                    silentOutputFile = tmpFin
                )
                if (tmpFin.exists() && safeWriteFile(
                        listOf(DIR_INSPECTION_CASES, caseFolder, DIR_CASE_FINANCE),
                        caseFinancialFileName(c),
                        "application/pdf",
                        tmpFin
                    )
                ) {
                    invoiceDocCount++
                }

                val tmpContract = File(tempDir, "ctr_${c.id.ifBlank { c.caseNo }}.pdf")
                PdfGenerator.exportContractPdf(
                    context = context,
                    workspace = workspace,
                    caseItem = c,
                    client = client,
                    useDigitalStamp = useDigitalStamp,
                    inspectorSigBase64 = inspectorSig,
                    silentOutputFile = tmpContract
                )
                if (tmpContract.exists()) {
                    safeWriteFile(
                        listOf(DIR_INSPECTION_CASES, caseFolder, DIR_CASE_FINANCE),
                        caseContractFileName(c),
                        "application/pdf",
                        tmpContract
                    )
                }

                // 1.3 Inspection Field Photos
                photos.forEachIndexed { idx, ph ->
                    report("ذخیره تصویر بازرسی ${c.caseNo} (${idx + 1}/${photos.size})...")
                    val bytes = resolvePhotoBytes(ph.localFilePath, ph.thumbnailBase64)
                    if (bytes != null && bytes.isNotEmpty()) {
                        if (safeWriteBytes(
                                listOf(DIR_INSPECTION_CASES, caseFolder, DIR_CASE_PHOTOS),
                                casePhotoFileName(idx + 1, ph),
                                "image/jpeg",
                                bytes
                            )
                        ) {
                            photoCount++
                        }
                    }
                }

                // 1.4 Non-conformities & fix photos
                if (caseNcs.isNotEmpty()) {
                    val ncText = buildString {
                        appendLine("فهرست موارد عدم انطباق پرونده ${c.caseNo} (${c.clientName})")
                        appendLine("--------------------------------------------------")
                        caseNcs.forEachIndexed { idx, nc ->
                            appendLine("${idx + 1}. منشأ: ${nc.source} | وضعیت: ${nc.statusEnum().labelFa} | مهلت: ${nc.dueDateShamsi.ifBlank { "-" }}")
                            if (nc.description.isNotBlank()) appendLine("   شرح: ${nc.description}")
                            if (nc.fixNote.isNotBlank()) appendLine("   اقدام اصلاحی: ${nc.fixNote}")
                            nc.logs.forEach { lg ->
                                appendLine("   - [${lg.dateShamsi}] ${lg.author}: ${lg.note}")
                            }
                            appendLine()
                        }
                    }
                    safeWriteBytes(
                        listOf(DIR_INSPECTION_CASES, caseFolder, DIR_CASE_NCS),
                        "فهرست_عدم_انطباق‌های_${sanitizeSegment(c.caseNo.replace("/", "-"), "case")}.txt",
                        "text/plain",
                        ("\uFEFF$ncText").toByteArray(Charsets.UTF_8)
                    )

                    caseNcs.forEachIndexed { idx, nc ->
                        if (nc.fixPhotoThumb.isNotBlank()) {
                            report("ذخیره تصویر رفع عدم انطباق ${c.caseNo}...")
                            val fixBytes = decodeBase64Bytes(nc.fixPhotoThumb)
                            if (fixBytes != null && fixBytes.isNotEmpty()) {
                                if (safeWriteBytes(
                                        listOf(DIR_INSPECTION_CASES, caseFolder, DIR_CASE_NCS),
                                        ncFixPhotoFileName(idx + 1, nc.source),
                                        "image/jpeg",
                                        fixBytes
                                    )
                                ) {
                                    photoCount++
                                }
                            }
                        }
                    }
                }
            }
            indexLines += ""

            // ==================== ۲. دوره‌های آموزشی و گواهینامه‌ها ====================
            indexLines += "۲. بخش دوره‌های آموزشی و گواهینامه‌ها (${courses.size} دوره)"
            val usedCourseFolderKeys = HashSet<String>()
            courses.sortedWith(compareBy({ it.periodShamsi }, { it.courseCode })).forEach { crs ->
                val baseFolder = courseFolderName(crs)
                var courseFolder = baseFolder
                var dupIdx = 2
                while (!usedCourseFolderKeys.add(courseFolder.lowercase())) {
                    courseFolder = "${baseFolder}_${padIndex(dupIdx)}"
                    dupIdx++
                }
                val instSig = crs.instructorSignatureBase64.ifBlank {
                    staffById[crs.instructorId]?.signatureImageBase64.orEmpty()
                }
                val issuedAttendees = crs.attendees.filter { it.certNo.isNotBlank() }
                val invoices = crs.allInvoices().filter { it.totalAmount() > 0.0 || it.lineItems.isNotEmpty() || it.invoiceStage >= 1 }

                indexLines += "  - [$courseFolder]"
                indexLines += "    فراگیران: ${crs.attendees.size} | گواهینامه‌های صادرشده: ${issuedAttendees.size} | فاکتورها: ${invoices.size}"

                // 2.1 Individual + Batch Certificates
                issuedAttendees.forEachIndexed { idx, att ->
                    report("صدور گواهینامه ${att.name} (${crs.courseCode})...")
                    val tmpCert = File(tempDir, "cert_${crs.id}_${idx}.pdf")
                    PdfGenerator.exportCourseCertificatePdf(
                        context = context,
                        workspace = workspace,
                        course = crs,
                        attendee = att,
                        useDigitalStamp = useDigitalStamp,
                        instructorSigBase64 = instSig,
                        silentOutputFile = tmpCert
                    )
                    if (tmpCert.exists() && safeWriteFile(
                            listOf(DIR_TRAINING_COURSES, courseFolder, DIR_COURSE_CERTS),
                            courseCertFileName(att.certNo, att.name),
                            "application/pdf",
                            tmpCert
                        )
                    ) {
                        trainingCertCount++
                    }
                }
                if (issuedAttendees.isNotEmpty()) {
                    report("صدور فایل یکجای گواهینامه‌های ${crs.courseCode}...")
                    val tmpBatch = File(tempDir, "certs_batch_${crs.id}.pdf")
                    PdfGenerator.exportBatchCertificatesPdf(
                        context = context,
                        workspace = workspace,
                        course = crs,
                        attendees = issuedAttendees,
                        useDigitalStamp = useDigitalStamp,
                        instructorSigBase64 = instSig,
                        silentOutputFile = tmpBatch
                    )
                    if (tmpBatch.exists()) {
                        safeWriteFile(
                            listOf(DIR_TRAINING_COURSES, courseFolder, DIR_COURSE_CERTS),
                            courseBatchCertFileName(crs.courseCode, issuedAttendees.size),
                            "application/pdf",
                            tmpBatch
                        )
                    }
                }

                // 2.2 Multi-party Invoices / Proformas
                invoices.forEachIndexed { idx, inv ->
                    report("صدور ${if (inv.invoiceStage >= 1) "فاکتور" else "پیش‌فاکتور"} ${inv.partyName} (${crs.courseCode})...")
                    val matchedClient = if (inv.partyType == "CLIENT") {
                        clientById[inv.clientId] ?: clientByName[inv.partyName.trim().lowercase()]
                    } else null
                    val matchedAtt = if (inv.partyType == "ATTENDEE") {
                        crs.attendees.firstOrNull { inv.matchesAttendee(it) }
                    } else null
                    val tmpInv = File(tempDir, "crs_inv_${crs.id}_${idx}.pdf")
                    PdfGenerator.exportCourseInvoicePdf(
                        context = context,
                        workspace = workspace,
                        course = crs,
                        client = matchedClient,
                        useDigitalStamp = useDigitalStamp,
                        instructorSigBase64 = instSig,
                        partyInvoice = inv,
                        attendee = matchedAtt,
                        silentOutputFile = tmpInv
                    )
                    if (tmpInv.exists() && safeWriteFile(
                            listOf(DIR_TRAINING_COURSES, courseFolder, DIR_COURSE_INVOICES),
                            courseInvoiceFileName(inv.invoiceNo.ifBlank { "TRN-${crs.courseCode}" }, inv.partyName, inv.invoiceStage),
                            "application/pdf",
                            tmpInv
                        )
                    ) {
                        invoiceDocCount++
                    }
                }

                // 2.3 Attendance & Grades Roster
                report("صدور صورتجلسه حضور و نمرات ${crs.courseCode}...")
                val tmpRoster = File(tempDir, "roster_${crs.id}.pdf")
                PdfGenerator.exportCourseRosterPdf(
                    context = context,
                    workspace = workspace,
                    course = crs,
                    useDigitalStamp = useDigitalStamp,
                    instructorSigBase64 = instSig,
                    silentOutputFile = tmpRoster
                )
                if (tmpRoster.exists()) {
                    safeWriteFile(
                        listOf(DIR_TRAINING_COURSES, courseFolder, DIR_COURSE_ROSTER),
                        courseRosterFileName(crs.courseCode),
                        "application/pdf",
                        tmpRoster
                    )
                }
            }
            indexLines += ""

            // ==================== ۳. تجهیزات و برچسب‌های QR ====================
            if (equipment.isNotEmpty()) {
                report("صدور برچسب‌های QR تجهیزات...")
                val tmpQrAll = File(tempDir, "qr_all.pdf")
                PdfGenerator.exportEquipmentQrCardsPdf(context, workspace, equipment, silentOutputFile = tmpQrAll)
                if (tmpQrAll.exists()) {
                    safeWriteFile(listOf(DIR_EQUIPMENT_QR), "برچسب‌های_QR_کلیه_تجهیزات.pdf", "application/pdf", tmpQrAll)
                }

                val labEq = equipment.filter { it.kindEnum() == EquipmentKind.LAB_INSTRUMENT }
                if (labEq.isNotEmpty()) {
                    val tmpQrLab = File(tempDir, "qr_lab.pdf")
                    PdfGenerator.exportEquipmentQrCardsPdf(context, workspace, labEq, silentOutputFile = tmpQrLab)
                    if (tmpQrLab.exists()) {
                        safeWriteFile(listOf(DIR_EQUIPMENT_QR), "برچسب‌های_QR_تجهیزات_آزمایشگاه.pdf", "application/pdf", tmpQrLab)
                    }
                }

                val clientEq = equipment.filter { it.kindEnum() == EquipmentKind.CLIENT_ASSET }
                if (clientEq.isNotEmpty()) {
                    val tmpQrCli = File(tempDir, "qr_client.pdf")
                    PdfGenerator.exportEquipmentQrCardsPdf(context, workspace, clientEq, silentOutputFile = tmpQrCli)
                    if (tmpQrCli.exists()) {
                        safeWriteFile(listOf(DIR_EQUIPMENT_QR), "برچسب‌های_QR_دارایی‌های_کارفرمایان.pdf", "application/pdf", tmpQrCli)
                    }
                }
                val officeEq = equipment.filter { it.kindEnum() == EquipmentKind.OFFICE_ASSET }
                if (officeEq.isNotEmpty()) {
                    val tmpQrOffice = File(tempDir, "qr_office.pdf")
                    PdfGenerator.exportEquipmentQrCardsPdf(context, workspace, officeEq, silentOutputFile = tmpQrOffice)
                    if (tmpQrOffice.exists()) {
                        safeWriteFile(listOf(DIR_EQUIPMENT_QR), "برچسب‌های_QR_اموال_اداری.pdf", "application/pdf", tmpQrOffice)
                    }
                }
                indexLines += "۳. تجهیزات، ابزار آزمایشگاه و اموال اداری QR: ${equipment.size} مورد"
                indexLines += ""
            }

            // ==================== ۶. پروژه‌ها و عملیات پیمانکاری ====================
            if (contracts.isNotEmpty()) {
                indexLines += "۶. پروژه‌ها و عملیات پیمانکاری (${contracts.size} پیمان)"
                contracts.forEach { ct ->
                    val folder = contractFolderName(ct)
                    val stmts = contractStatementsMap[ct.id].orEmpty()
                    val subs = subcontractsMap[ct.id].orEmpty()
                    val subStmts = subcontractStatementsMap[ct.id].orEmpty()
                    val logs = dailyLogsMap[ct.id].orEmpty()
                    val client = clientById[ct.clientId] ?: clientByName[ct.clientName.trim().lowercase()]
                    indexLines += "  - [$folder] کارفرما: ${ct.clientName} | مبلغ مؤثر: ${ct.effectiveTotalAmount().toLong()} | صورت‌وضعیت: ${stmts.size} | گزارش روزانه: ${logs.size}"

                    stmts.forEach { st ->
                        report("صدور صورت‌وضعیت ${st.statementCode} پیمان ${ct.contractCode}...")
                        val tmpSt = File(tempDir, "ps_${ct.id}_${st.id}.pdf")
                        ErpPdfGenerator.exportProgressStatementPdf(
                            context = context,
                            workspace = workspace,
                            contract = ct,
                            statement = st,
                            client = client,
                            useDigitalStamp = useDigitalStamp,
                            silentOutputFile = tmpSt
                        )
                        if (tmpSt.exists() && safeWriteFile(
                                listOf(DIR_CONTRACTING, folder, DIR_CONTRACT_STATEMENTS),
                                statementFileName(st),
                                "application/pdf",
                                tmpSt
                            )
                        ) {
                            invoiceDocCount++
                        }
                    }

                    if (logs.isNotEmpty()) {
                        val logText = buildString {
                            appendLine("دفترچه گزارش‌های روزانه کارگاه — پیمان ${ct.contractCode} (${ct.title})")
                            appendLine("--------------------------------------------------")
                            logs.sortedByDescending { it.dateShamsi }.forEach { lg ->
                                appendLine("تاریخ: ${lg.dateShamsi} | سرپرست: ${lg.supervisorName} | نیرو: ${lg.manpowerCount} نفر | پیشرفت روزانه: ${lg.dailyProgressPercent}٪")
                                appendLine("شرح عملیات: ${lg.workSummary}")
                                if (lg.delaysAndObstacles.isNotBlank()) appendLine("موانع و تأخیرات: ${lg.delaysAndObstacles}")
                                if (lg.ptwPermitsCount > 0 || lg.ptwNotes.isNotBlank()) appendLine("پرمیت‌های PTW: ${lg.ptwPermitsCount} (${lg.ptwNotes})")
                                appendLine()
                            }
                        }
                        safeWriteBytes(
                            listOf(DIR_CONTRACTING, folder, DIR_CONTRACT_DAILY_LOGS),
                            "گزارش‌های_روزانه_${sanitizeSegment(ct.contractCode, "CNT", 24)}.txt",
                            "text/plain",
                            ("\uFEFF$logText").toByteArray(Charsets.UTF_8)
                        )
                        logs.forEach { lg ->
                            lg.photos.forEachIndexed { idx, ph ->
                                val bytes = decodeBase64Bytes(ph.thumbnailBase64)
                                if (bytes != null && bytes.isNotEmpty()) {
                                    if (safeWriteBytes(
                                            listOf(DIR_CONTRACTING, folder, DIR_CONTRACT_DAILY_LOGS),
                                            "تصویر_کارگاه_${lg.dateShamsi.replace("/", "-")}_${padIndex(idx + 1)}.jpg",
                                            "image/jpeg",
                                            bytes
                                        )
                                    ) {
                                        photoCount++
                                    }
                                }
                            }
                        }
                    }
                    if (subs.isNotEmpty()) {
                        val subSummary = buildString {
                            appendLine("خلاصه قراردادهای پیمانکاران جزء پیمان ${ct.contractCode}")
                            subs.forEach { sb ->
                                val sbStmts = subStmts.filter { it.subcontractId == sb.id }
                                appendLine("- ${sb.supplierName} | ${sb.scopeTitle} | کارکرد کل: ${sbStmts.sumOf { it.grossAmount }.toLong()} | پرداختی: ${sbStmts.sumOf { it.paidAmount }.toLong()}")
                            }
                        }
                        safeWriteBytes(
                            listOf(DIR_CONTRACTING, folder),
                            "پیمانکاران_جزء_${sanitizeSegment(ct.contractCode, "CNT", 24)}.txt",
                            "text/plain",
                            ("\uFEFF$subSummary").toByteArray(Charsets.UTF_8)
                        )
                    }
                }
                indexLines += ""
            }

            // ==================== ۷. امور اداری، دبیرخانه، حقوق و صورتجلسات ====================
            if (officeLetters.isNotEmpty() || payrollRuns.isNotEmpty() || meetingMinutes.isNotEmpty()) {
                indexLines += "۷. امور اداری، دبیرخانه، حقوق و صورتجلسات (نامه: ${officeLetters.size} | لیست حقوق: ${payrollRuns.size} | صورتجلسه: ${meetingMinutes.size})"
                officeLetters.forEach { ltr ->
                    report("صدور نامه دبیرخانه ${ltr.letterNo}...")
                    val tmpLtr = File(tempDir, "ltr_${ltr.id}.pdf")
                    ErpPdfGenerator.exportOfficialLetterPdf(
                        context = context,
                        workspace = workspace,
                        letter = ltr,
                        useDigitalStamp = useDigitalStamp,
                        silentOutputFile = tmpLtr
                    )
                    if (tmpLtr.exists()) {
                        safeWriteFile(
                            listOf(DIR_ADMIN_OFFICE, DIR_ADMIN_LETTERS),
                            officeLetterFileName(ltr),
                            "application/pdf",
                            tmpLtr
                        )
                    }
                    if (ltr.scanImageBase64.isNotBlank()) {
                        val scanBytes = decodeBase64Bytes(ltr.scanImageBase64)
                        if (scanBytes != null && scanBytes.isNotEmpty()) {
                            safeWriteBytes(
                                listOf(DIR_ADMIN_OFFICE, DIR_ADMIN_LETTERS),
                                "اسکن_${sanitizeSegment(ltr.letterNo.replace("/", "-"), "LTR", 24)}.jpg",
                                "image/jpeg",
                                scanBytes
                            )
                        }
                    }
                }

                payrollRuns.forEach { run ->
                    report("صدور مستندات حقوق دوره ${run.periodLabel}...")
                    val tmpRun = File(tempDir, "pay_${run.id}.pdf")
                    ErpPdfGenerator.exportPayrollRunSummaryPdf(
                        context = context,
                        workspace = workspace,
                        run = run,
                        useDigitalStamp = useDigitalStamp,
                        silentOutputFile = tmpRun
                    )
                    if (tmpRun.exists()) {
                        safeWriteFile(
                            listOf(DIR_ADMIN_OFFICE, DIR_ADMIN_PAYROLL),
                            payrollRunFileName(run),
                            "application/pdf",
                            tmpRun
                        )
                    }
                    run.slips.forEach { slip ->
                        val tmpSlip = File(tempDir, "slip_${run.id}_${slip.staffId}.pdf")
                        ErpPdfGenerator.exportPayrollSlipPdf(
                            context = context,
                            workspace = workspace,
                            run = run,
                            slip = slip,
                            useDigitalStamp = useDigitalStamp,
                            silentOutputFile = tmpSlip
                        )
                        if (tmpSlip.exists()) {
                            safeWriteFile(
                                listOf(DIR_ADMIN_OFFICE, DIR_ADMIN_PAYROLL),
                                payrollSlipFileName(run, slip),
                                "application/pdf",
                                tmpSlip
                            )
                        }
                    }
                }

                meetingMinutes.forEach { mtg ->
                    report("صدور صورتجلسه ${mtg.minuteNo}...")
                    val tmpMtg = File(tempDir, "mtg_${mtg.id}.pdf")
                    ErpPdfGenerator.exportMeetingMinutesPdf(
                        context = context,
                        workspace = workspace,
                        minutes = mtg,
                        useDigitalStamp = useDigitalStamp,
                        silentOutputFile = tmpMtg
                    )
                    if (tmpMtg.exists()) {
                        safeWriteFile(
                            listOf(DIR_ADMIN_OFFICE, DIR_ADMIN_MINUTES),
                            meetingMinutesFileName(mtg),
                            "application/pdf",
                            tmpMtg
                        )
                    }
                }
                indexLines += ""
            }

            // ==================== ۴. گزارش اکسل، JSON و فهرست بایگانی ====================
            report("تهیه فایل جامع اکسل و پشتیبان JSON...")
            val tmpExcel = File(tempDir, "excel_report.xlsx")
            ExcelHelper.exportFinancialAndCasesWorkbook(
                context = context,
                cases = cases,
                courses = courses,
                journals = journals,
                silentOutputFile = tmpExcel,
                contracts = contracts,
                contractStatementsMap = contractStatementsMap,
                officeLetters = officeLetters,
                payrollRuns = payrollRuns
            )
            if (tmpExcel.exists()) {
                safeWriteFile(
                    listOf(DIR_REPORTS_DATA),
                    "گزارش_جامع_اکسل_$todaySafe.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    tmpExcel
                )
            }

            val backupJson = BackupHelper.buildWorkspaceBackupJson(
                workspace = workspace,
                clients = clients,
                staff = staff,
                services = services,
                equipment = equipment,
                cases = cases,
                courses = courses,
                nonConformities = nonConformities,
                pettyCash = pettyCash,
                journals = journals,
                cheques = cheques,
                suppliers = suppliers,
                purchases = purchases,
                contracts = contracts,
                officeLetters = officeLetters,
                meetingMinutes = meetingMinutes,
                officeTasks = officeTasks,
                leaveRequests = leaveRequests
            )
            safeWriteBytes(
                listOf(DIR_REPORTS_DATA),
                "پشتیبان_کامل_داده‌ها_$todaySafe.json",
                "application/json",
                backupJson.toByteArray(Charsets.UTF_8)
            )

            // ==================== ۵. مهر و امضاهای دیجیتال ====================
            report("ذخیره مهر و امضاهای دیجیتال شرکت و پرسنل...")
            fun writeSealPng(fileName: String, base64: String) {
                val pngBytes = decodeSealPngBytes(base64) ?: return
                if (safeWriteBytes(listOf(DIR_SEALS_SIGNATURES), fileName, "image/png", pngBytes)) {
                    sealCount++
                }
            }
            writeSealPng("مهر_رسمی_شرکت.png", workspace.stampImageBase64)
            writeSealPng("امضای_مدیریت.png", workspace.directorSignatureBase64)
            writeSealPng("امضای_مدیر_فنی.png", workspace.techDirectorSignatureBase64)
            staff.filter { it.signatureImageBase64.isNotBlank() }.forEach { st ->
                writeSealPng("امضای_${sanitizeSegment(st.name, "پرسنل", 28)}.png", st.signatureImageBase64)
            }
            courses.filter { it.instructorSignatureBase64.isNotBlank() }.forEach { crs ->
                writeSealPng(
                    "امضای_مدرس_${sanitizeSegment(crs.instructorName, "مدرس", 22)}_${sanitizeSegment(crs.courseCode, "CRS", 16)}.png",
                    crs.instructorSignatureBase64
                )
            }

            // Write master index text file
            indexLines += "خلاصه آمار بایگانی:"
            indexLines += "• کل فایل‌های ذخیره‌شده: $totalFilesWritten (ناموفق: $failedFilesCount)"
            indexLines += "• پرونده‌های ارزیابی ایمنی: ${cases.size}"
            indexLines += "• دوره‌های آموزشی: ${courses.size} (گواهینامه‌های صادرشده: $trainingCertCount)"
            indexLines += "• پیمان‌ها و پروژه‌ها: ${contracts.size}"
            indexLines += "• نامه‌های دبیرخانه: ${officeLetters.size} | لیست‌های حقوق: ${payrollRuns.size} | صورتجلسات: ${meetingMinutes.size}"
            indexLines += "• فاکتورها، پیش‌فاکتورها و صورت‌وضعیت‌ها: $invoiceDocCount"
            indexLines += "• تصاویر بازرسی، کارگاه و عدم انطباق: $photoCount"
            indexLines += "• مهر و امضاهای دیجیتال: $sealCount"
            safeWriteBytes(
                listOf(DIR_REPORTS_DATA),
                "فهرست_کدگذاری_و_مدارک_بایگانی.txt",
                "text/plain",
                ("\uFEFF" + indexLines.joinToString("\n")).toByteArray(Charsets.UTF_8)
            )

            Result.success(
                FullArchiveResult(
                    rootFolderName = rootFolderName,
                    destinationLabel = destinationLabel,
                    totalFilesWritten = totalFilesWritten,
                    failedFilesCount = failedFilesCount,
                    caseCount = cases.size,
                    courseCount = courses.size,
                    trainingCertCount = trainingCertCount,
                    invoiceDocCount = invoiceDocCount,
                    photoCount = photoCount,
                    sealCount = sealCount,
                    contractCount = contracts.size,
                    letterCount = officeLetters.size,
                    payrollRunCount = payrollRuns.size
                )
            )
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    fun resolvePhotoBytesPublic(localFilePath: String, thumbnailBase64: String): ByteArray? =
        resolvePhotoBytes(localFilePath, thumbnailBase64)

    fun decodeBase64BytesPublic(base64: String?): ByteArray? =
        decodeBase64Bytes(base64)

    private fun resolvePhotoBytes(localFilePath: String, thumbnailBase64: String): ByteArray? {
        if (localFilePath.isNotBlank()) {
            try {
                val f = File(localFilePath)
                if (f.exists() && f.length() > 0L) {
                    return f.readBytes()
                }
            } catch (_: Exception) {
            }
        }
        return decodeBase64Bytes(thumbnailBase64)
    }

    private fun decodeBase64Bytes(base64: String?): ByteArray? {
        if (base64.isNullOrBlank()) return null
        return try {
            Base64.decode(base64, Base64.DEFAULT)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeSealPngBytes(base64: String?): ByteArray? {
        if (base64.isNullOrBlank()) return null
        val bmp = DigitalSealHelper.decodeSealBitmap(base64)
        if (bmp != null) {
            return try {
                ByteArrayOutputStream().use { baos ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
                    baos.toByteArray()
                }
            } finally {
                bmp.recycle()
            }
        }
        return decodeBase64Bytes(base64)
    }
}
