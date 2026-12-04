package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.repository.SupabaseAuthClient
import com.example.data.repository.SupabaseAuthResult
import com.example.data.repository.SupabaseAuthSession
import com.example.data.repository.SupabasePushTokenRepository
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Supabase email/password entry UI.
 *
 * This component deliberately reports the Supabase session to its owner instead of
 * launching the Firebase-backed workspace. MainActivity must only adopt it once the
 * workspace repositories have been migrated to the same Supabase identity.
 */
@Composable
fun SupabaseEmailAuthScreen(
    onAuthenticated: (SupabaseAuthSession) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = remember(context) { SupabaseAuthClient(context.applicationContext) }
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }

    // Restore an encrypted, unexpired Supabase session before showing the login form.
    // Expired sessions are refreshed by SupabaseAuthClient; invalid sessions fall back
    // to the normal sign-in screen without exposing tokens in UI or logs.
    LaunchedEffect(client) {
        try {
            val restored = client.restoreSession()
            if (restored != null) {
                registerPushToken(context, scope)
                onAuthenticated(restored)
            }
        } catch (error: Exception) {
            message = error.message ?: "Unable to restore your session. Please sign in again."
        } finally {
            busy = false
        }
    }

    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isSignUp) "Create your Mikasa account" else "Welcome back",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Sign in securely with your email and password.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        if (isSignUp) {
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(80) },
                label = { Text("Display name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                enabled = !busy
            )
            Spacer(Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it.take(160) },
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            enabled = !busy
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it.take(128) },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            enabled = !busy
        )
        Spacer(Modifier.height(14.dp))

        Button(
            onClick = {
                if (busy) return@Button
                busy = true
                message = null
                scope.launch {
                    try {
                        val result = if (isSignUp) {
                            client.signUp(email, password, displayName)
                        } else {
                            client.signIn(email, password)
                        }
                        when (result) {
                            is SupabaseAuthResult.Authenticated -> {
                                registerPushToken(context, scope)
                                onAuthenticated(result.session)
                            }
                            is SupabaseAuthResult.EmailConfirmationRequired -> {
                                message = "Account created. Check your email and confirm it before signing in."
                            }
                            is SupabaseAuthResult.Failure -> message = result.message
                        }
                    } catch (error: Exception) {
                        message = error.message ?: "Unable to authenticate."
                    } finally {
                        busy = false
                    }
                }
            },
            enabled = !busy && email.isNotBlank() && password.isNotBlank() &&
                (!isSignUp || displayName.isNotBlank()),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.height(18.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text(if (isSignUp) "Create account" else "Sign in")
            }
        }

        TextButton(
            onClick = {
                isSignUp = !isSignUp
                message = null
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isSignUp) "Already have an account? Sign in" else "New here? Create an account")
        }

        message?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun registerPushToken(context: android.content.Context, scope: CoroutineScope) {
    runCatching {
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            if (token.isNotBlank()) {
                scope.launch(Dispatchers.IO) {
                    runCatching { SupabasePushTokenRepository(context.applicationContext).register(token) }
                }
            }
        }
    }
}
