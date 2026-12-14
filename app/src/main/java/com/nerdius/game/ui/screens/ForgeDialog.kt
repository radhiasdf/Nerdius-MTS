package com.nerdius.game.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nerdius.game.audio.LocalSound
import com.nerdius.game.audio.Sfx
import com.nerdius.game.ui.components.*
import com.nerdius.game.ui.viewmodel.ForgeUiState

/** Pick a PDF and let Gemini turn it into a 3-chapter expedition. */
@Composable
fun ForgeDialog(
    forgeState: ForgeUiState,
    needsApiKey: Boolean,
    onUploadPdf: (pdfUri: Uri, apiKey: String) -> Unit,
    onOpenNewExpedition: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var apiKey by remember { mutableStateOf("") }
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    val sound = LocalSound.current
    // Fanfare when Gemini finishes, a buzz if it fails.
    LaunchedEffect(forgeState) {
        when (forgeState) {
            is ForgeUiState.Success -> sound?.play(Sfx.Victory)
            is ForgeUiState.Error -> sound?.play(Sfx.Wrong)
            else -> Unit
        }
    }
    val pdfName = remember(pdfUri) {
        pdfUri?.let { uri ->
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "Selected PDF"
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) pdfUri = uri }
    val forging = forgeState is ForgeUiState.Forging

    Dialog(
        onDismissRequest = { if (!forging) onDismiss() },
        properties = DialogProperties(dismissOnClickOutside = !forging, dismissOnBackPress = !forging),
    ) {
        val parchment = Color(0xFFFFF1D7)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFDBA864))
                .padding(4.dp)
                .background(Color(0xFF61391F), RoundedCornerShape(12.dp))
                .padding(3.dp)
                .background(parchment, RoundedCornerShape(10.dp))
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TitlePill("The Study Forge", 22.sp)

            when (forgeState) {
                is ForgeUiState.Success -> {
                    Text(
                        "\"${forgeState.expeditionTitle}\" is ready!\nIts islands are waiting in your expeditions.",
                        style = bodyText(15.sp, WebColors.ink, FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                    GameGoldButton("Explore it", Modifier.fillMaxWidth().heightIn(min = 48.dp), fontSize = 20.sp, onClick = onOpenNewExpedition)
                    CloseLink("Close", onDismiss)
                }

                is ForgeUiState.Forging -> {
                    CircularProgressIndicator(color = Color(0xFFB37332), strokeWidth = 4.dp, modifier = Modifier.size(42.dp))
                    Text(
                        forgeState.progressMessage,
                        style = bodyText(14.sp, WebColors.ink, FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                }

                else -> {
                    Text(
                        "Upload your study PDF (max 10 MB). Gemini turns it into 3 chapters with up to 10 quiz questions each.",
                        style = bodyText(14.sp, WebColors.muted),
                        textAlign = TextAlign.Center,
                    )
                    if (needsApiKey) {
                        ParchmentField(apiKey, { apiKey = it }, "Gemini API key")
                    }
                    PdfPickButton(pdfName) { picker.launch("application/pdf") }
                    if (forgeState is ForgeUiState.Error) {
                        Text(
                            forgeState.message,
                            style = bodyText(13.sp, Color(0xFFB3261E), FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                    }
                    GameGoldButton(
                        "Forge expedition",
                        Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        enabled = pdfUri != null && (!needsApiKey || apiKey.isNotBlank()),
                        fontSize = 20.sp,
                        sound = Sfx.Fire,
                    ) { pdfUri?.let { onUploadPdf(it, apiKey) } }
                    CloseLink("Cancel", onDismiss)
                }
            }
        }
    }
}

@Composable
private fun PdfPickButton(fileName: String?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .pressable(pressedOffset = 1.dp, onClick = onClick)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF6C3713), Color(0xFF4A220A))))
            .border(2.dp, Color(0xFFB37332), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AssetImage(GameArt.pdf, Modifier.size(34.dp))
        Text(
            fileName ?: "Choose a PDF",
            style = gameText(15.sp, Color(0xFFFFF1D0)),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        GameIconGlyph(GameIcon.Upload, 18.dp, Color(0xFFFFD899))
    }
}

@Composable
private fun ParchmentField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    val shape = RoundedCornerShape(10.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        textStyle = bodyText(15.sp, WebColors.ink, FontWeight.Bold),
        cursorBrush = SolidColor(WebColors.ink),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(2.dp, Color(0xFFAD9979), shape)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        decorationBox = { inner ->
            if (value.isEmpty()) Text(placeholder, style = bodyText(15.sp, Color(0xFFA08C70)))
            inner()
        },
    )
}

@Composable
private fun CloseLink(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = gameText(15.sp, Color(0xFF785A3A)),
        modifier = Modifier
            .pressable(pressedOffset = 1.dp, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
    )
}
