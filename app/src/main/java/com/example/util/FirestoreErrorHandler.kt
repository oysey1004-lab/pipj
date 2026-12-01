package com.example.util

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun Throwable.toPersianFirestoreMessage(): String {
    val fsErr = generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val msg = this.message.orEmpty()
    return when (fsErr?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "دسترسی مجاز نیست یا اطلاعات واردشده با قوانین امنیتی مطابقت ندارد."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "سهمیه روزانه پایگاه‌داده تکمیل شده است."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "اتصال اینترنت یا سرور ابری برقرار نیست؛ لطفاً اتصال شبکه را بررسی و دوباره تلاش کنید."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "زمان پاسخ سرور به پایان رسید؛ لطفاً اتصال اینترنت را بررسی و مجدداً تلاش کنید."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "رکورد یا کد دعوت موردنظر روی سرور یافت نشد."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "نشست حساب گوگل معتبر نیست؛ لطفاً یک بار خارج شده و دوباره وارد شوید."
        FirebaseFirestoreException.Code.ALREADY_EXISTS ->
            "این مورد قبلاً در سامانه ثبت شده است."
        FirebaseFirestoreException.Code.FAILED_PRECONDITION,
        FirebaseFirestoreException.Code.ABORTED ->
            "عملیات به دلیل تداخل هم‌زمان کامل نشد؛ لطفاً دوباره تلاش کنید."
        else -> when {
            msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "دسترسی مجاز نیست یا اطلاعات واردشده با قوانین امنیتی مطابقت ندارد."
            msg.contains("Quota exceeded", ignoreCase = true) ->
                "سهمیه روزانه پایگاه‌داده تکمیل شده است."
            msg.contains("UNAVAILABLE", ignoreCase = true) || msg.contains("network", ignoreCase = true) ->
                "اتصال اینترنت برقرار نیست؛ لطفاً اتصال شبکه را بررسی و دوباره تلاش کنید."
            msg.contains("DEADLINE_EXCEEDED", ignoreCase = true) ->
                "زمان پاسخ سرور به پایان رسید؛ لطفاً دوباره تلاش کنید."
            msg.contains("NOT_FOUND", ignoreCase = true) ->
                "رکورد یا کد دعوت موردنظر روی سرور یافت نشد."
            msg.contains("UNAUTHENTICATED", ignoreCase = true) ->
                "نشست حساب گوگل معتبر نیست؛ لطفاً دوباره وارد شوید."
            else -> msg.ifBlank { "خطا در انجام عملیات." }
        }
    }
}
