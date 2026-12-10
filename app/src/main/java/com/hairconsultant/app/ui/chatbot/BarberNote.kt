package com.hairconsultant.app.ui.chatbot

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hairconsultant.app.data.analysis.HairLengthScale
import com.hairconsultant.app.data.remote.gemini.withoutMarkdown
import com.hairconsultant.app.domain.model.ChatMessage
import com.hairconsultant.app.domain.model.FaceShape
import com.hairconsultant.app.domain.model.HairLength
import com.hairconsultant.app.domain.model.Haircut
import com.hairconsultant.app.ui.components.WellImage
import com.hairconsultant.app.ui.theme.LocalShopColors
import com.hairconsultant.app.ui.theme.ShopIcons
import java.util.Date

/**
 * A reply that suggests cuts, written up like a barber's note: the advice, then the cut to ask for
 * with its length, how it fits the user's face and its upkeep (the same facts as the barber card),
 * and buttons to try it on or open that card. When the reply names several cuts, the pictures at
 * the bottom switch which one the note is about.
 */
@Composable
internal fun BarberNote(
    message: ChatMessage,
    faceShape: FaceShape?,
    canTryOn: (Haircut) -> Boolean,
    onOpenHaircut: (Haircut) -> Unit,
    onTryOn: (Haircut) -> Unit,
    onBarberCard: (Haircut) -> Unit,
    modifier: Modifier = Modifier
) {
    val shop = LocalShopColors.current
    val options = message.haircutOptions
    var chosen by rememberSaveable(message.id) { mutableIntStateOf(0) }
    val haircut = options[chosen.coerceIn(0, options.lastIndex)]
    val context = LocalContext.current
    val time = remember(message.timestampEpochMillis) {
        message.timestampEpochMillis.takeIf { it > 0L }?.let { DateFormat.getTimeFormat(context).format(Date(it)) }
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(ShopIcons.Scissors, contentDescription = null, tint = shop.accent, modifier = Modifier.size(18.dp))
                Text(
                    "BARBER'S NOTE",
                    style = MaterialTheme.typography.labelLarge,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                time?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(message.text.withoutMarkdown(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WellImage(
                        model = haircut.imageUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(onClickLabel = "Open ${haircut.name}") { onOpenHaircut(haircut) }
                    )
                    Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                        Text("ASK FOR", style = MaterialTheme.typography.labelMedium, color = shop.accent, letterSpacing = 1.5.sp)
                        Text(haircut.name.uppercase(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "${haircut.length.displayName} · ${haircut.texture.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NoteDetail("LENGTH", HairLengthScale.forBarber(haircut))
                    faceShape?.let { shape ->
                        val fits = shape in haircut.recommendedFaceShapes
                        NoteDetail("FACE", "${shape.displayName} face" + if (fits) " · a recommended fit" else "")
                    }
                    upkeepFor(haircut.length)?.let { NoteDetail("UPKEEP", it) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canTryOn(haircut)) {
                        Button(
                            onClick = { onTryOn(haircut) },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Try it on me")
                        }
                    }
                    OutlinedButton(
                        onClick = { onBarberCard(haircut) },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Barber card")
                    }
                }
                if (options.size > 1) {
                    Text(
                        "ALL PICKS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.5.sp
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(options, key = { _, cut -> cut.id }) { index, cut ->
                            val selected = index == chosen
                            WellImage(
                                model = cut.imageUrl,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = MaterialTheme.shapes.small
                                    )
                                    .selectable(selected = selected, role = Role.Tab) { chosen = index }
                                    .semantics { contentDescription = cut.name }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One labelled line, like the barber card's: the label in a fixed column so the values line up. */
@Composable
private fun NoteDetail(label: String, value: String) {
    Row {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.sp,
            modifier = Modifier.width(72.dp).padding(top = 2.dp)
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
    }
}

/**
 * How much looking-after a cut of this [length] needs, from the knowledge base's maintenance-load
 * rule (see HairKnowledgeBase): short cuts need the least daily styling and the most frequent
 * trims, every 4–6 weeks; longer ones fewer trims but more styling. Nothing for a shaved head.
 */
internal fun upkeepFor(length: HairLength): String? = when (length) {
    HairLength.BALD -> null
    HairLength.SHORT -> "Trim every 4–6 weeks · little daily styling"
    HairLength.MEDIUM, HairLength.LONG -> "Fewer trims · more daily styling, like a blow-dry and product"
}
