package com.hairconsultant.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * The app's one card: the surface colour, medium corners and a soft shadow instead of a grey
 * outline. In dark mode the shadow can't show, but the surface is a step lighter than the ground.
 * [onClick] makes the whole card one button; buttons inside it (a heart) stay their own.
 */
@Composable
fun ShopCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = if (onClick != null) {
                Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            } else {
                Modifier
            },
            content = content
        )
    }
}
