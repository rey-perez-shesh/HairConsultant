package com.hairconsultant.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginSuccess: () -> Unit,
    /** Gets the email typed so far, so sign-up can start with it. */
    onCreateAccountClick: (email: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val problem = uiState.problem
    val onFix: (AuthFix) -> Unit = { fix ->
        when (fix) {
            AuthFix.RESET_PASSWORD -> viewModel.openPasswordReset()
            AuthFix.CREATE_ACCOUNT -> onCreateAccountClick(uiState.email)
            AuthFix.LOG_IN -> Unit
        }
    }

    LaunchedEffect(uiState.isLoggedIn) {
        if (uiState.isLoggedIn) onLoginSuccess()
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AuthHeader(
            title = "HairConsultant",
            subtitle = if (uiState.isReturning) "Welcome back. Log in to see your looks." else "Log in to get your next haircut recommendation"
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = uiState.email,
                onValueChange = viewModel::onEmailChange,
                label = { Text("Email") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                // Mostly for a remembered email that isn't the one to use this time.
                trailingIcon = if (uiState.email.isNotEmpty()) {
                    {
                        IconButton(onClick = viewModel::clearEmail) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear email")
                        }
                    }
                } else null,
                isError = problem.about(AuthField.EMAIL) != null,
                supportingText = problem.about(AuthField.EMAIL)?.let { p -> { FieldError(p.message) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = uiState.password,
                onValueChange = viewModel::onPasswordChange,
                label = { Text("Password") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                visualTransformation = if (uiState.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = viewModel::togglePasswordVisibility) {
                        Icon(
                            imageVector = if (uiState.isPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (uiState.isPasswordVisible) "Hide password" else "Show password"
                        )
                    }
                },
                isError = problem.about(AuthField.PASSWORD) != null,
                supportingText = problem.about(AuthField.PASSWORD)?.let { p -> { FieldError(p.message) } },
                // The keyboard's Done key logs in, like the button.
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    viewModel.login()
                }),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            if (problem?.field != null) {
                FixLinks(problem.fixes, onFix, modifier = Modifier.fillMaxWidth())
            }
            // Neutral like "Create one": gold stays on Log In.
            TextButton(
                onClick = viewModel::openPasswordReset,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Forgot password?")
            }

            if (problem != null && problem.field == null) {
                Spacer(modifier = Modifier.height(8.dp))
                FormError(problem.message, modifier = Modifier.fillMaxWidth())
                FixLinks(problem.fixes, onFix, modifier = Modifier.fillMaxWidth())
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.login()
                },
                enabled = !uiState.isLoading,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSurface)
                } else {
                    Text("Log In")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            // Neutral, so gold stays on Log In alone.
            TextButton(
                onClick = { onCreateAccountClick(uiState.email) },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
            ) {
                Text("Don't have an account yet? Create one")
            }
        }
    }

    uiState.reset?.let { reset ->
        PasswordResetDialog(
            state = reset,
            onEmailChange = viewModel::onResetEmailChange,
            onSend = viewModel::sendPasswordReset,
            onDismiss = viewModel::closePasswordReset
        )
    }
}

@Composable
private fun PasswordResetDialog(
    state: ResetPasswordState,
    onEmailChange: (String) -> Unit,
    onSend: () -> Unit,
    onDismiss: () -> Unit
) {
    val sentTo = state.sentTo
    if (sentTo != null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Check your email") },
            text = {
                Text("If an account uses $sentTo, a reset link is on its way. Check spam if you don't see it.")
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } }
        )
        return
    }
    AlertDialog(
        onDismissRequest = { if (!state.isSending) onDismiss() },
        title = { Text("Reset your password") },
        text = {
            Column {
                Text("We'll email you a link to set a new one.")
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = state.email,
                    onValueChange = onEmailChange,
                    label = { Text("Email") },
                    singleLine = true,
                    enabled = !state.isSending,
                    isError = state.error != null,
                    supportingText = state.error?.let { error ->
                        { Text(error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSend, enabled = !state.isSending) {
                if (state.isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp).semantics { contentDescription = "Sending" },
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Send link")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !state.isSending,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
            ) {
                Text("Cancel")
            }
        }
    )
}
