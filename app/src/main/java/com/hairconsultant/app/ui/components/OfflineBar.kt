package com.hairconsultant.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hairconsultant.app.ui.theme.ImageWellDark
import com.hairconsultant.app.ui.theme.LocalShopColors
import com.hairconsultant.app.ui.theme.OnShell
import com.hairconsultant.app.ui.theme.ShopSpacing
import com.hairconsultant.app.ui.theme.WarnAmberDark
import com.hairconsultant.app.ui.theme.shellGrain

/**
 * At the top of the screen while the phone has no internet, under the clock. It takes the status
 * bar's place, so the screen below starts under it rather than being covered.
 *
 * In the shell's colour like the headers, and dark over the camera screens like the viewfinder,
 * so the status bar icons (drawn dark or light to suit each screen) stay readable. The amber rule
 * keeps it from reading as part of the header. TalkBack says it once when it appears.
 */
@Composable
fun OfflineBar(overCamera: Boolean, modifier: Modifier = Modifier) {
    val shop = LocalShopColors.current
    val background = if (overCamera) ImageWellDark else shop.shell
    val text = if (overCamera) OnShell else shop.onShell
    val warn = if (overCamera) WarnAmberDark else shop.warn
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(background)
            .shellGrain(background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = ShopSpacing.ScreenEdge, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = warn, modifier = Modifier.size(18.dp))
            Text(
                text = "You're offline. Some things won't load until you reconnect.",
                style = MaterialTheme.typography.bodySmall,
                color = text
            )
        }
        HorizontalDivider(thickness = 2.dp, color = warn)
    }
}
