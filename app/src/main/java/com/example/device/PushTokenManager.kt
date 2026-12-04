package com.example.device

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import java.security.MessageDigest

object PushTokenManager {
    fun registerCurrentToken(context: Context) {
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                registerToken(context.applicationContext, token)
            }
        }
    }

    fun unregisterCurrentToken(context: Context, onComplete: () -> Unit = {}) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) { onComplete(); return }
        runCatching {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!task.isSuccessful) { onComplete(); return@addOnCompleteListener }
                val token = task.result
                if (token.isNullOrBlank()) { onComplete(); return@addOnCompleteListener }
                FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                    .collection("users").document(uid).collection("device_tokens").document(tokenDocumentId(token))
                    .delete().addOnCompleteListener { onComplete() }
            }
        }.onFailure { onComplete() }
    }

    fun registerToken(context: Context, token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (token.isBlank()) return
        runCatching {
            FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                .collection("users")
                .document(uid)
                .collection("device_tokens")
                .document(tokenDocumentId(token))
                .set(
                    mapOf(
                        "token" to token,
                        "platform" to "android",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
        }
    }

    private fun tokenDocumentId(token: String): String = MessageDigest.getInstance("SHA-256")
        .digest(token.toByteArray())
        .joinToString("") { "%02x".format(it) }
}
