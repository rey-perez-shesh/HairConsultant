package com.hairconsultant.app.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.hairconsultant.app.domain.model.Gender
import com.hairconsultant.app.ui.components.StageStamp
import com.hairconsultant.app.ui.theme.LocalShopColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun RegisterScreen(
    viewModel: RegisterViewModel,
    onRegisterSuccess: () -> Unit,
    onBackToLoginClick: () -> Unit,
    /** "Log in instead", when the email already has an account: gets that email. */
    onLogInInstead: (email: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }
    val onFix: (AuthFix) -> Unit = { fix ->
        when (fix) {
            AuthFix.LOG_IN -> onLogInInstead(uiState.email)
            AuthFix.RESET_PASSWORD, AuthFix.CREATE_ACCOUNT -> Unit
        }
    }

    LaunchedEffect(uiState.isRegistered) {
        if (uiState.isRegistered && uiState.profileSyncWarning == null) onRegisterSuccess()
    }
    // Step 2 has no text fields, so put the keyboard away when it opens.
    LaunchedEffect(uiState.step) {
        if (uiState.step == RegisterStep.ABOUT) focusManager.clearFocus()
    }
    // On step 2, Back returns to step 1 rather than leaving sign-up.
    BackHandler(enabled = uiState.step == RegisterStep.ABOUT) { viewModel.back() }

    if (uiState.isRegistered) {
        uiState.profileSyncWarning?.let { warning ->
            AlertDialog(
                onDismissRequest = onRegisterSuccess,
                title = { Text("Profile not saved to the cloud") },
                text = { Text(warning) },
                confirmButton = { TextButton(onClick = onRegisterSuccess) { Text("OK") } }
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AuthHeader(
            title = "Create account",
            subtitle = "It keeps your scans, picks and saved looks",
            onBack = { if (!viewModel.back()) onBackToLoginClick() }
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 16.dp)
        ) {
            RegisterStepBar(uiState.step, modifier = Modifier.fillMaxWidth())
            AnimatedContent(
                targetState = uiState.step,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    val enter = slideInHorizontally(tween(260)) { width -> if (forward) width / 5 else -width / 5 } +
                        fadeIn(tween(260, delayMillis = 60))
                    val exit = slideOutHorizontally(tween(200)) { width -> if (forward) -width / 5 else width / 5 } +
                        fadeOut(tween(120))
                    enter togetherWith exit
                },
                label = "register step",
                modifier = Modifier.padding(top = 20.dp)
            ) { step ->
                when (step) {
                    RegisterStep.ACCOUNT -> AccountStep(
                        state = uiState,
                        onEmailChange = viewModel::onEmailChange,
                        onPasswordChange = viewModel::onPasswordChange,
                        onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
                        onNext = viewModel::next,
                        onFix = onFix,
                        onBackToLoginClick = onBackToLoginClick
                    )
                    RegisterStep.ABOUT -> AboutStep(
                        state = uiState,
                        onPickBirthday = { showDatePicker = true },
                        onGenderSelected = viewModel::onGenderSelected,
                        onRegister = viewModel::register,
                        onFix = onFix
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        BirthdayPicker(
            onPicked = viewModel::onBirthdaySelected,
            onDismiss = { showDatePicker = false }
        )
    }
}

/** Step 1: email and password, with the strength bar and the rules as stamps. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountStep(
    state: RegisterUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onNext: () -> Unit,
    onFix: (AuthFix) -> Unit,
    onBackToLoginClick: () -> Unit
) {
    val problem = state.problem
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            OutlinedTextField(
                value = state.email,
                onValueChange = onEmailChange,
                label = { Text("Email") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                isError = problem.about(AuthField.EMAIL) != null,
                supportingText = problem.about(AuthField.EMAIL)?.let { p -> { FieldError(p.message) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            problem.about(AuthField.EMAIL)?.let { FixLinks(it.fixes, onFix) }
        }
        val passwordTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation()
        OutlinedTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = { Text("Password") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            isError = problem.about(AuthField.PASSWORD) != null,
            supportingText = problem.about(AuthField.PASSWORD)?.let { p -> { FieldError(p.message) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            visualTransformation = passwordTransformation,
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (passwordVisible) "Hide passwords" else "Show passwords"
                    )
                }
            },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        )
        PasswordStrengthBar(state.password, modifier = Modifier.fillMaxWidth())
        // The rules as stamps that fill in while typing, like the stage stamps on a consultation.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            passwordRules(state.password).forEach { rule -> StageStamp(rule.label, reached = rule.met) }
        }
        val mismatch = state.confirmPassword.isNotEmpty() && state.confirmPassword != state.password
        val confirmProblem = problem.about(AuthField.CONFIRM_PASSWORD)
        OutlinedTextField(
            value = state.confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = { Text("Confirm password") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            isError = mismatch || confirmProblem != null,
            supportingText = when {
                confirmProblem != null -> ({ FieldError(confirmProblem.message) })
                mismatch -> ({ Text("Doesn't match the password above yet") })
                else -> null
            },
            // The keyboard's Next key goes on to step 2, like the button.
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { onNext() }),
            visualTransformation = passwordTransformation,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        )
        if (problem != null && problem.field == null) {
            FormError(problem.message)
            FixLinks(problem.fixes, onFix)
        }
        Button(
            onClick = onNext,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)
        ) {
            Text("Next")
        }
        TextButton(
            onClick = onBackToLoginClick,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Already have an account? Log in")
        }
    }
}

/** Step 2: birthday and gender, then the account is made. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutStep(
    state: RegisterUiState,
    onPickBirthday: () -> Unit,
    onGenderSelected: (Gender) -> Unit,
    onRegister: () -> Unit,
    onFix: (AuthFix) -> Unit
) {
    val shop = LocalShopColors.current
    val problem = state.problem
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val birthdayText = state.birthdayEpochDay?.let {
            LocalDate.ofEpochDay(it).format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))
        } ?: ""
        val birthdayProblem = problem.about(AuthField.BIRTHDAY)
        Box {
            OutlinedTextField(
                value = birthdayText,
                onValueChange = {},
                readOnly = true,
                label = { Text("Birthday") },
                leadingIcon = { Icon(Icons.Outlined.Cake, contentDescription = null) },
                trailingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                isError = birthdayProblem != null,
                supportingText = birthdayProblem?.let { p -> { FieldError(p.message) } },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            // The whole field opens the calendar, not just its icon.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(onClickLabel = "Pick your birthday", role = Role.Button, onClick = onPickBirthday)
            )
        }
        Text("Gender", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        Text(
            "Home opens on the styles for it. You can change that filter any time.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val genderProblem = problem.about(AuthField.GENDER)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Gender.entries.forEach { gender ->
                FilterChip(
                    selected = state.gender == gender,
                    onClick = { onGenderSelected(gender) },
                    label = { Text(gender.displayName) },
                    shape = MaterialTheme.shapes.small,
                    // The same navy-filled chips as Home's catalog filters; gold stays on Create account.
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        selectedContainerColor = shop.selectedFill,
                        selectedLabelColor = shop.onSelectedFill
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = state.gender == gender,
                        borderColor = if (genderProblem != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                        selectedBorderColor = shop.selectedFill,
                        borderWidth = 1.5.dp,
                        selectedBorderWidth = 1.5.dp
                    )
                )
            }
        }
        genderProblem?.let { FormError(it.message) }
        if (problem != null && problem.field == null) {
            FormError(problem.message)
            FixLinks(problem.fixes, onFix)
        }
        Button(
            onClick = onRegister,
            enabled = !state.isLoading,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Text("Create account")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthdayPicker(onPicked: (epochDay: Long) -> Unit, onDismiss: () -> Unit) {
    val todayMillis = remember {
        LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(
        selectableDates = remember {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayMillis

                override fun isSelectableYear(year: Int): Boolean = year <= LocalDate.now().year
            }
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let { millis ->
                    onPicked(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay())
                }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}
