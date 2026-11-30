package com.example.code.ui.entrant

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Saves the selected receipt to a destination chosen in Android's document picker. */
@Composable
internal fun rememberReservationCsvExporter(): (String, String) -> Unit {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var pendingCsv by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val csv = pendingCsv
        pendingCsv = null
        if (uri != null && csv != null) {
            scope.launch {
                val message = try {
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri, "wt")
                            ?: throw IOException("No output stream")
                        stream.bufferedWriter(Charsets.UTF_8).use { it.write(csv) }
                    }
                    "CSV saved."
                } catch (_: IOException) {
                    "Could not save the CSV. Try exporting again."
                } catch (_: SecurityException) {
                    "Could not save the CSV. Try another location."
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }
    return { filename, csv ->
        if (pendingCsv == null) {
            pendingCsv = csv
            try {
                picker.launch(filename)
            } catch (_: android.content.ActivityNotFoundException) {
                pendingCsv = null
                Toast.makeText(context, "No file picker is available.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
