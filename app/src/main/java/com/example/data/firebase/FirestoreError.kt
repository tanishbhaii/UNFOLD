package com.example.data.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONObject

enum class OperationType {
    GET,
    LIST,
    CREATE,
    UPDATE,
    DELETE
}

fun handleFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String
) {
    val user = Firebase.auth.currentUser
    val payload = JSONObject().apply {
        put("error", error.message ?: error::class.java.simpleName)
        put("operationType", operationType.name)
        put("path", path)
        put("uid", user?.uid ?: "unauthenticated")
    }
    Log.e("FirestoreError", payload.toString(), error)
}
