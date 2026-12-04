package com.example.data.repository

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Locale

data class PublicUserHandle(
    val handle: String = "",
    val ownerUid: String = "",
    val displayName: String = ""
)

class UserHandleRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id)),
        FirebaseAuth.getInstance()
    )
    private fun currentUid(): String = auth.currentUser?.uid
        ?.takeIf { it.isNotBlank() }
        ?: throw IllegalStateException("Sign in before setting a username or nickname.")

    private fun normalize(value: String): String {
        val handle = value.trim().removePrefix("@").lowercase(Locale.ROOT)
        require(handle.matches(Regex("^[a-z0-9_]{3,24}$"))) {
            "Use 3–24 characters: English letters, numbers or underscore."
        }
        return handle
    }

    suspend fun claimHandle(value: String): Result<String> = runCatching {
        val uid = currentUid()
        val handle = normalize(value)
        val ref = db.collection("user_handles").document(handle)
        val displayName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: handle
        db.runTransaction { transaction ->
            val existing = transaction.get(ref)
            require(!existing.exists() || existing.getString("ownerUid") == uid) {
                "That username/nickname is already taken. Choose another one."
            }
            transaction.set(ref, mapOf(
                "handle" to handle,
                "ownerUid" to uid,
                "displayName" to displayName,
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            transaction.set(db.collection("public_users").document(uid), mapOf(
                "uid" to uid,
                "handle" to handle,
                "displayName" to displayName,
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            handle
        }.await()
    }

    suspend fun findUser(value: String): Result<PublicUserHandle> = runCatching {
        val handle = normalize(value)
        val snapshot = db.collection("user_handles").document(handle).get().await()
        require(snapshot.exists()) { "No user found with @$handle." }
        val result = snapshot.toObject(PublicUserHandle::class.java)
            ?: throw IllegalStateException("This user profile is unavailable.")
        require(result.ownerUid != currentUid()) { "You cannot contact your own account." }
        result
    }
}
