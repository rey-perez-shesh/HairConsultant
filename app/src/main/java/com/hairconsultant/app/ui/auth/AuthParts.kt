package com.hairconsultant.app.ui.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hairconsultant.app.ui.theme.LocalShopColors

/** [this] if it's about [field], for that field's error. */
fun AuthProblem?.about(field: AuthField): AuthProblem? = this?.takeIf { it.field == field }

/** A field's error line, read out when it appears. */
@Composable
fun FieldError(message: String) {
    Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

/** The problem that belongs to no field, above the button. */
@Composable
fun FormError(message: String, modifier: Modifier = Modifier) {
    Text(
        message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}

/** The way out of a problem, as links right under its message: "Reset password →". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FixLinks(fixes: List<AuthFix>, onFix: (AuthFix) -> Unit, modifier: Modifier = Modifier) {
    if (fixes.isEmpty()) return
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        fixes.forEach { fix ->
            TextButton(
                onClick = { onFix(fix) },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(fix.label)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Three segments that fill and change colour as the new password gets stronger, with its word. */
@Composable
fun PasswordStrengthBar(password: String, modifier: Modifier = Modifier) {
    val strength = passwordStrength(password)
    val shop = LocalShopColors.current
    val empty = MaterialTheme.colorScheme.outlineVariant
    val target = when (strength) {
        null -> empty
        PasswordStrength.WEAK -> MaterialTheme.colorScheme.error
        PasswordStrength.GOOD -> shop.warn
        PasswordStrength.STRONG -> shop.accent
    }
    val color by animateColorAsState(target, label = "strength colour")
    val filled = strength?.filled ?: 0
    Column(
        modifier = modifier.semantics {
            contentDescription = "Password strength: ${strength?.label ?: "none yet"}"
            liveRegion = LiveRegionMode.Polite
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(PasswordStrength.STRONG.filled) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (index < filled) color else empty)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = strength?.label ?: "Strength",
                style = MaterialTheme.typography.labelMedium,
                color = if (strength == null) MaterialTheme.colorScheme.onSurfaceVariant else color,
                modifier = Modifier.clearAndSetSemantics { }
            )
        }
        if (strength == PasswordStrength.GOOD) {
            Text(
                "Longer is stronger: $STRONG_PASSWORD_LENGTH+ characters.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics { }
            )
        }
    }
}

val RegisterStep.label: String
    get() = when (this) {
        RegisterStep.ACCOUNT -> "Sign-in details"
        RegisterStep.ABOUT -> "About you"
    }

/** "1 SIGN-IN DETAILS · 2 ABOUT YOU", in brass up to the current step. */
@Composable
fun RegisterStepBar(step: RegisterStep, modifier: Modifier = Modifier) {
    val shop = LocalShopColors.current
    val steps = RegisterStep.entries
    Row(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = "Step ${step.ordinal + 1} of ${steps.size}: ${step.label}"
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        steps.forEach { each ->
            val reached = each.ordinal <= step.ordinal
            val barColor by animateColorAsState(
                if (reached) shop.accent else MaterialTheme.colorScheme.outlineVariant,
                label = "step bar"
            )
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(barColor)
                )
                Text(
                    text = "${each.ordinal + 1}  ${each.label.uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (each == step) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
