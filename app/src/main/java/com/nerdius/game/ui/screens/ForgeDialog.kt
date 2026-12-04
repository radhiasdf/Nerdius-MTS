package com.nerdius.game.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nerdius.game.ui.theme.*
import com.nerdius.game.ui.viewmodel.ForgeUiState

@Composable
fun ForgeDialog(
    forgeState: ForgeUiState,
    onUploadPdf: (pdfUri: Uri, apiKey: String) -> Unit,
    onDismiss: () -> Unit
) {
    var apiKeyText by remember { mutableStateOf("") }
    var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedPdfUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("FORGE PDF EXPEDITION", fontWeight = FontWeight.Bold, color = GoldAccent)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Upload PDF materi kuliah/sekolah (maks 25 MB) untuk dibuatkan 3 chapter x 10 soal quiz oleh Gemini AI!",
                    fontSize = 13.sp,
                    color = TextLight
                )

                OutlinedTextField(
                    value = apiKeyText,
                    onValueChange = { apiKeyText = it },
                    label = { Text("Gemini API Key") },
                    placeholder = { Text("AIzaSy...") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldAccent,
                        unfocusedBorderColor = GoldBorder,
                        focusedLabelColor = GoldAccent,
                        focusedTextColor = TextLight,
                        unfocusedTextColor = TextLight
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { pdfPickerLauncher.launch("application/pdf") },
                    colors = ButtonDefaults.buttonColors(containerColor = PlankWood),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (selectedPdfUri != null) "PDF TERPILIH ✓" else "PILIH FILE PDF",
                        color = if (selectedPdfUri != null) GoldAccent else TextLight
                    )
                }

                if (forgeState is ForgeUiState.Error) {
                    Text(
                        text = forgeState.message,
                        color = HpRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (forgeState is ForgeUiState.Forging) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = GoldAccent, modifier = Modifier.size(20.dp))
                        Text(forgeState.progressMessage, fontSize = 12.sp, color = TextLight)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedPdfUri?.let { uri ->
                        onUploadPdf(uri, apiKeyText)
                    }
                },
                enabled = selectedPdfUri != null && forgeState !is ForgeUiState.Forging,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
            ) {
                Text("BUAT EKSPEDISI", color = DarkBackground, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("BATAL", color = TextMuted)
            }
        },
        containerColor = CardBackground
    )
}
