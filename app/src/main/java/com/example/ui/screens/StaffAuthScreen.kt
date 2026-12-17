package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.StaffAuthHelper
import com.example.data.local.LocalUserPrefs
import com.example.data.model.UserIdMapper
import com.example.ui.components.FestCard
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import com.example.ui.viewmodel.StaffLoginBanner
import com.example.ui.viewmodel.StaffSessionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffAuthScreen(
    staffSession: StaffSessionState,
    prefs: LocalUserPrefs,
    onBack: () -> Unit,
    onAuthenticated: () -> Unit,
    onSignInWithUserId: suspend (String, String) -> Result<String>,
    onCompletePasswordChange: suspend (String) -> Result<Unit>,
    onSignOut: () -> Unit,
    onClearDenied: () -> Unit,
    loginBanner: StaffLoginBanner? = null,
    prefilledUserId: String? = null,
    onClearLoginBanner: () -> Unit = {},
    onClearPrefilledUserId: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    var userIdInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var newPasswordInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }
    var showNewPassword by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(prefs.lockoutUntilMillis) {
        while (prefs.lockoutUntilMillis > System.currentTimeMillis()) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
        nowMillis = System.currentTimeMillis()
    }

    LaunchedEffect(prefilledUserId) {
        if (!prefilledUserId.isNullOrBlank()) {
            userIdInput = prefilledUserId
            passwordInput = ""
            newPasswordInput = ""
            confirmPasswordInput = ""
            onClearPrefilledUserId()
        }
    }

    val authSession = staffSession as? StaffSessionState.Authenticated
    val mustChangePassword = authSession?.requiresPasswordChange == true

    LaunchedEffect(authSession?.uid, authSession?.requiresPasswordChange) {
        if (authSession != null && !authSession.requiresPasswordChange) {
            onAuthenticated()
        }
    }

    val isLockedOut = prefs.lockoutUntilMillis > nowMillis
    val remainingSec = ((prefs.lockoutUntilMillis - nowMillis) / 1000L).coerceAtLeast(0L)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (mustChangePassword) stringResource(R.string.set_new_password_title)
                        else stringResource(R.string.staff_login_title)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("staff_auth_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(FestSpacing.lg),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = when {
                    mustChangePassword -> Icons.Rounded.LockReset
                    isLockedOut -> Icons.Rounded.LockClock
                    else -> Icons.Rounded.AdminPanelSettings
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(FestSpacing.md))

            if (mustChangePassword && authSession != null) {
                Text(
                    text = stringResource(R.string.set_new_password_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(FestSpacing.xs))
                Text(
                    text = "${authSession.staff.userId}: ${stringResource(R.string.set_new_password_desc)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(FestSpacing.lg))

                if (!localError.isNullOrBlank()) {
                    ErrorBannerCard(localError!!)
                    Spacer(modifier = Modifier.height(FestSpacing.sm))
                }

                OutlinedTextField(
                    value = newPasswordInput,
                    onValueChange = {
                        newPasswordInput = it
                        localError = null
                    },
                    label = { Text(stringResource(R.string.new_password_label)) },
                    singleLine = true,
                    shape = FestDimens.CardShape,
                    visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                    trailingIcon = {
                        IconButton(onClick = { showNewPassword = !showNewPassword }) {
                            Icon(
                                imageVector = if (showNewPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("set_new_password_input")
                )
                Spacer(modifier = Modifier.height(FestSpacing.sm))
                OutlinedTextField(
                    value = confirmPasswordInput,
                    onValueChange = {
                        confirmPasswordInput = it
                        localError = null
                    },
                    label = { Text(stringResource(R.string.confirm_password_label)) },
                    singleLine = true,
                    shape = FestDimens.CardShape,
                    visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_new_password_input")
                )
                Spacer(modifier = Modifier.height(FestSpacing.md))
                Button(
                    onClick = {
                        localError = null
                        if (newPasswordInput.length < StaffAuthHelper.MIN_PASSWORD_LENGTH) {
                            localError = "Password must be at least ${StaffAuthHelper.MIN_PASSWORD_LENGTH} characters."
                            return@Button
                        }
                        if (newPasswordInput != confirmPasswordInput) {
                            localError = "Passwords do not match."
                            return@Button
                        }
                        isLoading = true
                        scope.launch {
                            val res = onCompletePasswordChange(newPasswordInput)
                            isLoading = false
                            res.onSuccess {
                                newPasswordInput = ""
                                confirmPasswordInput = ""
                                passwordInput = ""
                            }.onFailure { err ->
                                localError = err.localizedMessage ?: "Failed to update password."
                            }
                        }
                    },
                    enabled = !isLoading && newPasswordInput.isNotEmpty() && confirmPasswordInput.isNotEmpty(),
                    shape = FestDimens.CardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("save_new_password_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(stringResource(R.string.save_password_button))
                    }
                }
                Spacer(modifier = Modifier.height(FestSpacing.sm))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = FestDimens.CardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = FestDimens.MinTouchTarget)
                ) {
                    Text(stringResource(R.string.logout_button))
                }
            } else {
                Text(
                    text = stringResource(R.string.staff_login_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(FestSpacing.xs))
                Text(
                    text = stringResource(R.string.staff_login_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(FestSpacing.lg))

                if (isLockedOut) {
                    ErrorBannerCard(
                        "Too many failed attempts. Please wait ${remainingSec / 60}m ${remainingSec % 60}s before retrying."
                    )
                    Spacer(modifier = Modifier.height(FestSpacing.md))
                }

                val displayedError = localError ?: (staffSession as? StaffSessionState.Denied)?.message
                if (!displayedError.isNullOrBlank()) {
                    ErrorBannerCard(displayedError)
                    Spacer(modifier = Modifier.height(FestSpacing.md))
                } else if (loginBanner != null && loginBanner.message.isNotBlank()) {
                    if (loginBanner.isError) {
                        ErrorBannerCard(loginBanner.message)
                    } else {
                        NoticeBannerCard(loginBanner.message)
                    }
                    Spacer(modifier = Modifier.height(FestSpacing.md))
                }

                OutlinedTextField(
                    value = userIdInput,
                    onValueChange = {
                        userIdInput = it
                        localError = null
                        onClearDenied()
                        onClearLoginBanner()
                    },
                    label = { Text(stringResource(R.string.staff_userid_label)) },
                    placeholder = { Text(stringResource(R.string.staff_userid_hint)) },
                    supportingText = { Text("Domain @${UserIdMapper.INTERNAL_DOMAIN} is added automatically") },
                    singleLine = true,
                    shape = FestDimens.CardShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_userid_input")
                )
                Spacer(modifier = Modifier.height(FestSpacing.sm))

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = {
                        passwordInput = it
                        localError = null
                        onClearDenied()
                        onClearLoginBanner()
                    },
                    label = { Text(stringResource(R.string.staff_password_label)) },
                    singleLine = true,
                    shape = FestDimens.CardShape,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    trailingIcon = {
                        IconButton(
                            onClick = { showPassword = !showPassword },
                            modifier = Modifier.testTag("staff_password_toggle")
                        ) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_password_input")
                )
                Spacer(modifier = Modifier.height(FestSpacing.md))

                Button(
                    onClick = {
                        localError = null
                        onClearDenied()
                        onClearLoginBanner()
                        isLoading = true
                        scope.launch {
                            val res = onSignInWithUserId(userIdInput, passwordInput)
                            isLoading = false
                            res.onFailure { err ->
                                localError = err.localizedMessage ?: "Sign in failed."
                            }
                        }
                    },
                    enabled = !isLoading && !isLockedOut && staffSession !is StaffSessionState.Checking,
                    shape = FestDimens.CardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("staff_signin_button")
                ) {
                    if (isLoading || staffSession is StaffSessionState.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(stringResource(R.string.staff_login_button), style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(modifier = Modifier.height(FestSpacing.sm))
                TextButton(
                    onClick = { showHelpDialog = true },
                    modifier = Modifier
                        .heightIn(min = FestDimens.MinTouchTarget)
                        .testTag("staff_forgot_help_button")
                ) {
                    Text(stringResource(R.string.forgot_password_help))
                }
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            shape = FestDimens.CardShape,
            title = { Text("Staff Access & Password Reset") },
            text = {
                Text(
                    "Staff accounts are provisioned by the KCC / Kashi Yuva Mahotsav development team using @aiuBHU.internal User IDs. Ask the dev team to run the reset script if you forgot your password or need your account created."
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text(stringResource(R.string.ok_button))
                }
            }
        )
    }
}

@Composable
private fun ErrorBannerCard(message: String) {
    FestCard(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
        modifier = Modifier.testTag("staff_auth_error_banner")
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(FestSpacing.md)
        )
    }
}

@Composable
private fun NoticeBannerCard(message: String) {
    FestCard(
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
        modifier = Modifier.testTag("staff_auth_notice_banner")
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(FestSpacing.md)
        )
    }
}
