package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.InitialEventsData
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WimbledonPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugDrawerSheet(
  currentWeek: Int,
  auditLog: List<String> = emptyList(),
  onRunAudit: () -> Unit = {},
  onAddTreasury: () -> Unit,
  onFastSimToMajor: () -> Unit,
  onPreviewSeasonRecap: () -> Unit,
  onTriggerCrisis: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val crises = remember(currentWeek) {
    InitialEventsData.decisionPoolWithThreeRulings(currentWeek)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("debug_drawer_sheet")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = Icons.Default.BugReport,
          contentDescription = null,
          tint = ChampionshipGold,
          modifier = Modifier.size(22.dp)
        )
        Column {
          Text(
            text = "Commissioner Sandbox",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "Instant testing controls for treasury, majors, recaps, and all ${crises.size} crises.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = {
            onAddTreasury()
            onDismiss()
          },
          colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("debug_add_treasury_btn")
        ) {
          Icon(Icons.Default.AttachMoney, contentDescription = null, modifier = Modifier.size(18.dp))
          Text("+$50M", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
        Button(
          onClick = {
            onFastSimToMajor()
            onDismiss()
          },
          colors = ButtonDefaults.buttonColors(containerColor = WimbledonPurple),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("debug_fast_sim_major_btn")
        ) {
          Icon(Icons.Default.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
          Text("Next Major", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
      }

      OutlinedButton(
        onClick = {
          onPreviewSeasonRecap()
          onDismiss()
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ChampionshipGold),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("debug_preview_recap_btn")
      ) {
        Icon(Icons.Default.LiveTv, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.size(6.dp))
        Text(
          text = "Preview End-of-Season Recap & TV Deal",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = ChampionshipGold
        )
      }

      OutlinedButton(
        onClick = {
          onRunAudit()
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AugustaEmerald),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("debug_run_audit_btn")
      ) {
        Text(
          text = "Run Season Integrity Audit",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = AugustaEmerald
        )
      }

      if (auditLog.isNotEmpty()) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
          ) {
            Text(
              text = "INTEGRITY HEALTH LOG",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
              ),
              color = AugustaEmerald
            )
            auditLog.take(3).forEach { line ->
              Text(
                text = line,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Text(
        text = "TRIGGER CRISIS EVENT (${crises.size})",
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 320.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        items(crises, key = { it.id }) { dec ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("debug_trigger_${dec.id}")
              .clickable {
                onTriggerCrisis(dec.id)
                onDismiss()
              },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Gavel,
                contentDescription = null,
                tint = WimbledonPurple,
                modifier = Modifier.size(18.dp)
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = dec.title,
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1
                )
                Text(
                  text = "${dec.category.label} • ${dec.options.size} rulings",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(ChampagneWash)
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Text(
                  text = "RUN",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                  ),
                  color = ChampionshipGold
                )
              }
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
