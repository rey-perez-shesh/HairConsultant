package com.hairconsultant.app.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.hairconsultant.app.data.analysis.HairLengthScale
import com.hairconsultant.app.domain.model.FaceShape
import com.hairconsultant.app.domain.model.Haircut
import com.hairconsultant.app.ui.theme.ImageWell
import com.hairconsultant.app.ui.theme.InkLight
import com.hairconsultant.app.ui.theme.InkMutedLight
import com.hairconsultant.app.ui.theme.OnShell
import com.hairconsultant.app.ui.theme.OnShellMuted
import com.hairconsultant.app.ui.theme.Gold
import com.hairconsultant.app.ui.theme.ShellNavy
import com.hairconsultant.app.ui.theme.SurfaceLight
import com.hairconsultant.app.ui.theme.TileLine
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.hairconsultant.app.ui.theme.shellGrain
import com.hairconsultant.app.ui.theme.mirrorWell

/**
 * The chosen cut opened as a card to show the barber: the user's preview [image], what to ask for,
 * its length in inches and why it suits their [faceShape]. Share sends the card itself as a picture.
 */
@Composable
fun BarberCardDialog(haircut: Haircut, faceShape: FaceShape?, image: Any?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var sharing by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BarberCard(
                haircut = haircut,
                faceShape = faceShape,
                image = image,
                // Recorded as it's drawn, so Share sends exactly the card on screen.
                modifier = Modifier.drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // The dialog's scrim is dark in both themes, so the light text reads on it.
                TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = OnShell)) {
                    Text("Close")
                }
                Button(
                    onClick = {
                        sharing = true
                        scope.launch {
                            try {
                                shareCard(context, layer, haircut)
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                Log.w(TAG, "Couldn't share the barber card", error)
                            } finally {
                                sharing = false
                            }
                        }
                    },
                    enabled = !sharing
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Share", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/**
 * The card itself: a paper ticket in both themes (it's shared as a picture, so it looks the same
 * on anyone's phone), with the barbershop's navy header and gold for the one thing to ask for.
 */
@Composable
fun BarberCard(haircut: Haircut, faceShape: FaceShape?, image: Any?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ShellNavy)
                .shellGrain(ShellNavy)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "HAIRCONSULTANT",
                style = MaterialTheme.typography.titleLarge,
                color = OnShell,
                modifier = Modifier.weight(1f)
            )
            Text("BARBER CARD", style = MaterialTheme.typography.labelMedium, color = OnShellMuted, letterSpacing = 1.5.sp)
        }
        BarberPoleStripe(modifier = Modifier.fillMaxWidth().height(POLE_HEIGHT), ground = ShellNavy)
        if (image != null) {
            AsyncImage(
                // Software bitmap: Share records the card, which older Androids can't do with hardware ones.
                model = ImageRequest.Builder(context).data(image).allowHardware(false).crossfade(true).build(),
                contentDescription = "Your preview of the ${haircut.name}",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(PREVIEW_ASPECT_RATIO)
                    .mirrorWell(ImageWell),
                contentScale = ContentScale.Fit
            )
        }
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text("ASK FOR", style = MaterialTheme.typography.labelMedium, color = Gold, letterSpacing = 1.5.sp)
                Text(
                    haircut.name.uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkLight,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Detail("LENGTH", HairLengthScale.forBarber(haircut))
            faceShape?.let { shape ->
                val fits = shape in haircut.recommendedFaceShapes
                Detail("FACE", "${shape.displayName} face" + if (fits) " · a recommended fit" else "")
            }
            haircut.description.takeIf { it.isNotBlank() }?.let { Detail("WHY", it) }
            TearLine()
            Text(
                "Show this card to your barber.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMutedLight
            )
        }
    }
}

@Composable
private fun Detail(label: String, value: String) {
    Row {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = InkMutedLight,
            letterSpacing = 1.sp,
            modifier = Modifier.width(72.dp).padding(top = 2.dp)
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, color = InkLight, modifier = Modifier.weight(1f))
    }
}

/** A dashed rule, like the tear-off line on a barbershop ticket. */
@Composable
private fun TearLine() {
    Canvas(modifier = Modifier.fillMaxWidth().height(2.dp)) {
        drawLine(
            color = TileLine,
            start = Offset(0f, size.height / 2),
            end = Offset(size.width, size.height / 2),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
        )
    }
}

/** Saves the recorded card as a PNG the share sheet can read (see res/xml/file_paths.xml), then opens it. */
private suspend fun shareCard(context: Context, layer: GraphicsLayer, haircut: Haircut) {
    val captured = layer.toImageBitmap().asAndroidBitmap()
    val file = withContext(Dispatchers.IO) {
        val bitmap = if (captured.config == Bitmap.Config.HARDWARE) captured.copy(Bitmap.Config.ARGB_8888, false) else captured
        File(File(context.cacheDir, CARDS_DIR).apply { mkdirs() }, "barber_card.png").also { file ->
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "Ask for: ${haircut.name} (${HairLengthScale.forBarber(haircut)})")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(send, "Share barber card"))
    } catch (error: ActivityNotFoundException) {
        Log.w(TAG, "No app to share the barber card with", error)
    }
}

private const val TAG = "BarberCard"
private const val CARDS_DIR = "cards"

/** Generated previews are portrait 3:4, like the photos they're made from. */
private const val PREVIEW_ASPECT_RATIO = 3f / 4f
