package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.FinanceEngine
import com.example.model.GameState
import com.example.model.SaveSlotMeta
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WimbledonPurple
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavesScreen(
  state: GameState,
  slots: List<SaveSlotMeta>,
  onSaveToSlot: (String) -> Unit,
  onLoadFromSlot: (String) -> Unit,
  onDeleteSlot: (String) -> Unit,
  onOpenSetupWizard: () -> Unit,
  onExportJson: () -> String,
  onImportJson: (String) -> Boolean,
  contentPadding: PaddingValues = PaddingValues(0.dp)
) {
  val context = LocalContext.current
  var showPasteImport by remember { mutableStateOf(false) }
  var statusNote by remember { mutableStateOf<String?>(null) }

  val exportFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(onExportJson().toByteArray(Charsets.UTF_8))
        }
      }.onSuccess {
        statusNote = "Exported JSON backup file successfully."
      }.onFailure {
        statusNote = "File export failed: ${it.message}"
      }
    }
  }

  val importFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
      }.onSuccess { jsonText ->
        val ok = onImportJson(jsonText)
        statusNote = if (ok) "Backup file imported successfully." else "Invalid save file structure."
      }.onFailure {
        statusNote = "Could not read file: ${it.message}"
      }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 24.dp
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      SectionHeader(
        title = "Save Vault & JSON Tools",
        subtitle = "Multi-slot local storage with portable JSON export/import"
      )
    }

    // JSON Export / Import / New Tour Card
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "ACTIVE: ${state.tourName} • S${state.seasonYear} WK ${state.currentWeek} • ${state.tourFocus.label}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = AugustaEmerald
          )
          Text(
            "${state.commissionerName} (${state.commissionerArchetype.label}) • ${state.startingEra.label}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { exportFileLauncher.launch("gilded_tour_s${state.seasonYear}_w${state.currentWeek}.json") },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("export_json_button"),
              colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald)
            ) {
              Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Export File")
            }
            Button(
              onClick = { importFileLauncher.launch(arrayOf("application/json", "text/plain")) },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("import_json_button"),
              colors = ButtonDefaults.buttonColors(containerColor = WimbledonPurple)
            ) {
              Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Import File")
            }
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Gilded Tour Save JSON", onExportJson()))
                statusNote = "JSON copied to clipboard."
              },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
            ) {
              Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Copy JSON")
            }
            OutlinedButton(
              onClick = { showPasteImport = true },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
            ) {
              Text("Paste JSON")
            }
          }
          OutlinedButton(
            onClick = onOpenSetupWizard,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("open_new_league_wizard")
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Start Fresh Tour Career")
          }
          statusNote?.let { note ->
            Text(note, style = MaterialTheme.typography.bodySmall, color = ChampionshipGold)
          }
        }
      }
    }

    item {
      SectionHeader(title = "Save Slots", subtitle = "3 isolated commissioner slots (verified atomic commits)")
    }

    items(slots, key = { it.slotId }) { slot ->
      SaveSlotCard(
        slot = slot,
        onSave = { onSaveToSlot(slot.slotId) },
        onLoad = { onLoadFromSlot(slot.slotId) },
        onDelete = { onDeleteSlot(slot.slotId) }
      )
    }
  }

  if (showPasteImport) {
    var pasteText by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showPasteImport = false },
      title = { Text("Import JSON Save") },
      text = {
        OutlinedTextField(
          value = pasteText,
          onValueChange = { pasteText = it },
          label = { Text("Paste exported save JSON") },
          modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
        )
      },
      confirmButton = {
        Button(onClick = {
          if (onImportJson(pasteText)) {
            showPasteImport = false
          }
        }) {
          Text("Import")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPasteImport = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun SaveSlotCard(
  slot: SaveSlotMeta,
  onSave: () -> Unit,
  onLoad: () -> Unit,
  onDelete: () -> Unit
) {
  val dateStr = if (slot.updatedAt > 0L) {
    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(slot.updatedAt))
  } else ""

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.5.dp, if (slot.isActive) ChampionshipGold else MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(slot.label, style = MaterialTheme.typography.titleMedium)
            if (slot.isActive) {
              Text(
                text = "ACTIVE",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold
                ),
                color = ChampionshipGold
              )
            }
          }
          if (slot.isEmpty) {
            Text("Empty slot", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          } else {
            Text(
              "${slot.tourName} • S${slot.seasonYear} W${slot.currentWeek} • $dateStr",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              "${FinanceEngine.formatMoneyCompact(slot.treasury)} • Appr ${slot.approval}",
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
              color = AugustaEmerald
            )
          }
        }
        if (!slot.isEmpty) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_${slot.slotId}")
          ) {
            Icon(
              Icons.Default.Delete,
              contentDescription = if (slot.isActive) "Delete active slot and reset session" else "Delete slot",
              tint = AlertCrimson
            )
          }
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onSave,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("save_${slot.slotId}"),
          colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald)
        ) {
          Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Save")
        }
        OutlinedButton(
          onClick = onLoad,
          enabled = !slot.isEmpty,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("load_${slot.slotId}")
        ) {
          Text("Load")
        }
      }
    }
  }
}
