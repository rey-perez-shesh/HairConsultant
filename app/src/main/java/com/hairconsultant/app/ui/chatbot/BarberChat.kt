package com.hairconsultant.app.ui.chatbot

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.hairconsultant.app.data.remote.gemini.withoutMarkdown
import com.hairconsultant.app.domain.model.ChatMessage
import com.hairconsultant.app.domain.model.ChatSender
import com.hairconsultant.app.domain.model.FaceShape
import com.hairconsultant.app.domain.model.Haircut
import com.hairconsultant.app.ui.components.BarberCardDialog
import com.hairconsultant.app.ui.components.BarberPoleStripe
import com.hairconsultant.app.ui.components.POLE_HEIGHT
import com.hairconsultant.app.ui.theme.GoldDark
import com.hairconsultant.app.ui.theme.LocalShopColors
import com.hairconsultant.app.ui.theme.ShellNavy
import com.hairconsultant.app.ui.theme.ShopIcons
import com.hairconsultant.app.ui.theme.shellGrain
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId

/**
 * The AI hairstylist as a full page over the screen it was opened from: the shop header ("Your
 * barber", with the barber stripe), the conversation on the page's ground, and the message bar at
 * the bottom. A reply that suggests cuts shows as a [BarberNote].
 *
 * It's drawn in the screen's own window, not a sheet or dialog, so the status bar and keyboard
 * behave as on any other screen; the tab bar hides while it's open (see HairConsultantNavHost), and
 * each screen hides its own content from TalkBack meanwhile. One conversation is shared by Home,
 * Upload and Face Scan ([ChatBotController]); [onOpenHaircut] and [onTryOn] are each screen's own:
 * open the cut on Home, put it on the photo on Upload, try it on the camera on Face Scan.
 */
@Composable
fun BarberChat(
    state: ChatBotUiState,
    onDismiss: () -> Unit,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onQuickReplySelected: (String) -> Unit,
    onOpenHaircut: (Haircut) -> Unit,
    onTryOn: (Haircut) -> Unit,
    faceShape: FaceShape? = null,
    canTryOn: (Haircut) -> Boolean = { true }
) {
    AnimatedVisibility(
        visible = state.isOpen,
        enter = fadeIn(tween(OPEN_MILLIS)) + slideInVertically(tween(OPEN_MILLIS)) { it / 10 },
        exit = fadeOut(tween(CLOSE_MILLIS)) + slideOutVertically(tween(CLOSE_MILLIS)) { it / 10 }
    ) {
        BackHandler(onBack = onDismiss)
        var barberCardFor by remember { mutableStateOf<Haircut?>(null) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                // Taps on the chat's empty parts stay in the chat instead of reaching the screen under it.
                .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
        ) {
            BarberHeader(faceShape = faceShape, onBack = onDismiss)
            Conversation(
                state = state,
                faceShape = faceShape,
                canTryOn = canTryOn,
                onQuickReplySelected = onQuickReplySelected,
                onOpenHaircut = onOpenHaircut,
                onTryOn = onTryOn,
                onBarberCard = { barberCardFor = it },
                modifier = Modifier.weight(1f)
            )
            MessageBar(input = state.input, onInputChange = onInputChange, onSend = onSend)
        }
        barberCardFor?.let { haircut ->
            BarberCardDialog(haircut = haircut, faceShape = faceShape, image = haircut.imageUrl, onDismiss = { barberCardFor = null })
        }
    }
}

/** The shop header: back, the barber's badge (gold scissors on navy), who it is and what it knows. */
@Composable
private fun BarberHeader(faceShape: FaceShape?, onBack: () -> Unit) {
    val shop = LocalShopColors.current
    Column(modifier = Modifier.fillMaxWidth().background(shop.shell).shellGrain(shop.shell)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close chat", tint = shop.onShell)
            }
            Box(
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(42.dp)
                    .background(ShellNavy, CircleShape)
                    .border(2.dp, GoldDark, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(ShopIcons.Scissors, contentDescription = null, tint = GoldDark, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Text(
                    "YOUR BARBER",
                    style = MaterialTheme.typography.titleLarge,
                    color = shop.onShell,
                    modifier = Modifier.semantics { heading() }
                )
                // Says it's an AI on every visit, not only in the first greeting.
                Text(
                    text = "AI hairstylist · " + (faceShape?.let { "knows your ${it.displayName.lowercase()} face" } ?: "ask about any cut"),
                    style = MaterialTheme.typography.bodySmall,
                    color = shop.onShellMuted
                )
            }
        }
        BarberPoleStripe(modifier = Modifier.fillMaxWidth().height(POLE_HEIGHT))
    }
}

@Composable
private fun Conversation(
    state: ChatBotUiState,
    faceShape: FaceShape?,
    canTryOn: (Haircut) -> Boolean,
    onQuickReplySelected: (String) -> Unit,
    onOpenHaircut: (Haircut) -> Unit,
    onTryOn: (Haircut) -> Unit,
    onBarberCard: (Haircut) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val rows = remember(state.messages, today) { chatRows(state.messages, today, ZoneId.systemDefault()) }
    // Shown only once a reply has taken a moment, so instant canned replies don't flash it.
    val showTyping by produceState(initialValue = false, state.isBotTyping) {
        if (state.isBotTyping) delay(250)
        value = state.isBotTyping
    }
    // Chips answer the barber's latest question: only the newest message that has some carries
    // them, and only until the user has replied, so old choices don't pile up down the history.
    val chipsFor = remember(state.messages) {
        val lastUser = state.messages.indexOfLast { it.sender == ChatSender.USER }
        state.messages.withIndex().lastOrNull { it.value.quickReplies.isNotEmpty() }
            ?.takeIf { it.index > lastUser }?.value?.id
    }
    val lastIndex = rows.lastIndex + if (showTyping) 1 else 0
    // Opens at the newest message rather than scrolling down from the first one.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = rows.lastIndex.coerceAtLeast(0))
    LaunchedEffect(rows.size, showTyping) {
        if (lastIndex >= 0) listState.animateScrollToItem(lastIndex)
    }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
        // A short conversation sits at the bottom, by the message bar, like any chat.
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom)
    ) {
        items(rows, key = { it.key }) { row ->
            when (row) {
                is ChatRow.Day -> DayHeading(row.label)
                is ChatRow.Message -> MessageItem(
                    message = row.message,
                    showChips = row.message.id == chipsFor,
                    faceShape = faceShape,
                    canTryOn = canTryOn,
                    onQuickReplySelected = onQuickReplySelected,
                    onOpenHaircut = onOpenHaircut,
                    onTryOn = onTryOn,
                    onBarberCard = onBarberCard
                )
            }
        }
        if (showTyping) item(key = "typing") { TypingBubble() }
    }
}

@Composable
private fun DayHeading(label: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MessageItem(
    message: ChatMessage,
    showChips: Boolean,
    faceShape: FaceShape?,
    canTryOn: (Haircut) -> Boolean,
    onQuickReplySelected: (String) -> Unit,
    onOpenHaircut: (Haircut) -> Unit,
    onTryOn: (Haircut) -> Unit,
    onBarberCard: (Haircut) -> Unit
) {
    val isUser = message.sender == ChatSender.USER
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when {
            isUser -> UserBubble(message.text)
            message.haircutOptions.isNotEmpty() -> BarberNote(
                message = message,
                faceShape = faceShape,
                canTryOn = canTryOn,
                onOpenHaircut = onOpenHaircut,
                onTryOn = onTryOn,
                onBarberCard = onBarberCard
            )
            else -> BotBubble(message.text.withoutMarkdown())
        }
        if (showChips) QuickReplies(message.quickReplies, onQuickReplySelected)
    }
}

/** The barber's words: a white card with a hairline, its corner by the barber's side squared off. */
@Composable
private fun BotBubble(text: String) {
    Surface(
        shape = BotShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.widthIn(max = BUBBLE_MAX_WIDTH)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

/** The user's words in navy; in dark mode a step lighter than the navy shell, so it stands off the ground. */
@Composable
private fun UserBubble(text: String) {
    val shop = LocalShopColors.current
    Surface(
        shape = UserShape,
        color = if (shop.isDark) shop.indicator else shop.selectedFill,
        contentColor = shop.onSelectedFill,
        modifier = Modifier.widthIn(max = BUBBLE_MAX_WIDTH)
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickReplies(replies: List<String>, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        replies.forEach { reply ->
            AssistChip(
                onClick = { onSelect(reply) },
                label = { Text(reply) },
                shape = MaterialTheme.shapes.small,
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface
                ),
                border = AssistChipDefaults.assistChipBorder(
                    enabled = true,
                    borderColor = MaterialTheme.colorScheme.outline,
                    borderWidth = 1.5.dp
                )
            )
        }
    }
}

/** Three dots that lift one after another in a barber's bubble while a reply is on its way. */
@Composable
private fun TypingBubble() {
    val transition = rememberInfiniteTransition(label = "typing")
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = BotShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.semantics {
            contentDescription = "Your barber is typing"
            liveRegion = LiveRegionMode.Polite
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            repeat(3) { index ->
                val lift by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 0f,
                    animationSpec = infiniteRepeatable(
                        animation = keyframes {
                            durationMillis = 1200
                            0f at 0
                            1f at 200
                            0f at 400
                        },
                        initialStartOffset = StartOffset(index * 160)
                    ),
                    label = "dot$index"
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .graphicsLayer {
                            translationY = -4.dp.toPx() * lift
                            alpha = 0.4f + 0.6f * lift
                        }
                        .background(dotColor, CircleShape)
                )
            }
        }
    }
}

/**
 * The message bar, on white under a hairline. It sits above the gesture bar and rises with the
 * keyboard; Send stays greyed out until there's something to send.
 */
@Composable
private fun MessageBar(input: String, onInputChange: (String) -> Unit, onSend: () -> Unit) {
    val canSend = input.isNotBlank()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask your barber…") },
                shape = MaterialTheme.shapes.medium,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
            FilledIconButton(
                onClick = onSend,
                enabled = canSend,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
    }
}

private val BotShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomEnd = 8.dp, bottomStart = 2.dp)
private val UserShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomEnd = 2.dp, bottomStart = 8.dp)
private val BUBBLE_MAX_WIDTH = 300.dp
private const val OPEN_MILLIS = 220
private const val CLOSE_MILLIS = 160
