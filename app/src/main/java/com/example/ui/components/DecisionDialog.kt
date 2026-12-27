package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GolfCourse
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.FinanceEngine
import com.example.model.CommissionerDecision
import com.example.model.DecisionCategory
import com.example.model.DecisionOption
import com.example.model.Player
import com.example.model.SportType
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertSoft
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ClaySoft
import com.example.ui.theme.ClayTerracotta
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMintSoft
import com.example.ui.theme.WimbledonPurple
import com.example.ui.theme.WimbledonSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DecisionDialog(
  decision: CommissionerDecision,
  involvedPlayers: List<Player> = emptyList(),
  onSelectOption: (DecisionOption) -> Unit,
  onDismiss: () -> Unit
) {
  val sportScope = remember(decision.id, decision.title, decision.description) {
    inferCrisisSportScope(decision)
  }
  val urgency = remember(decision.category) {
    when (decision.category) {
      DecisionCategory.RIVAL_TOUR, DecisionCategory.INTEGRITY -> CrisisUrgency("CRITICAL", AlertCrimson, AlertSoft)
      DecisionCategory.PLAYER_RELATIONS, DecisionCategory.BROADCAST -> CrisisUrgency("HIGH", ClayTerracotta, ClaySoft)
      DecisionCategory.VENUE_OPS, DecisionCategory.SPONSORSHIP -> CrisisUrgency("ELEVATED", ChampionshipGold, ChampagneWash)
    }
  }
  val headerColor = when (sportScope) {
    CrisisSportScope.GOLF -> AugustaEmerald
    CrisisSportScope.TENNIS -> WimbledonPurple
    CrisisSportScope.DUAL -> WimbledonPurple
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .heightIn(max = 760.dp)
        .testTag("crisis_modal"),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, ChampionshipGold)
    ) {
      Column {
        // High-impact crisis banner header
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(headerColor)
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              imageVector = Icons.Default.Gavel,
              contentDescription = null,
              tint = ChampionshipGold,
              modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "CRISIS BRIEFING • ${decision.category.label.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold
                ),
                color = ChampagneWash,
                maxLines = 1
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                SportScopeBadge(sportScope)
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(urgency.bg)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Warning,
                      contentDescription = null,
                      tint = urgency.fg,
                      modifier = Modifier.size(11.dp)
                    )
                    Text(
                      text = urgency.label,
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                      ),
                      color = urgency.fg
                    )
                  }
                }
              }
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("crisis_close_button")
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close crisis modal", tint = Color.White)
          }
        }

        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Text(
            text = decision.title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = decision.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          if (involvedPlayers.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "INVOLVED STARS",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                involvedPlayers.forEach { star ->
                  val chipBg = if (star.sport == SportType.GOLF) TelemetryMintSoft else WimbledonSoft
                  val chipFg = if (star.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = chipBg,
                    border = BorderStroke(1.dp, chipFg.copy(alpha = 0.25f))
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = chipFg,
                        modifier = Modifier.size(13.dp)
                      )
                      Text(
                        text = "${star.name} (#${star.worldRank})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = chipFg
                      )
                    }
                  }
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          Text(
            text = "COMMISSIONER RULINGS (${decision.options.size})",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = AugustaEmerald
          )

          decision.options.forEachIndexed { index, opt ->
            val accentColor = when (index) {
              0 -> AugustaEmerald
              1 -> WimbledonPurple
              else -> ChampionshipGold
            }
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("decision_option_${opt.id}")
                .clickable { onSelectOption(opt) },
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.45f))
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(accentColor)
                      .padding(horizontal = 7.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = "OPTION ${index + 1}",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                      ),
                      color = Color.White
                    )
                  }
                  Text(
                    text = opt.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                  )
                }
                Text(
                  text = opt.summary,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.padding(top = 4.dp)
                ) {
                  ImpactChip(
                    text = "Treasury ${if (opt.treasuryDelta >= 0) "+" else ""}${FinanceEngine.formatMoneyCompact(opt.treasuryDelta)}",
                    positive = opt.treasuryDelta >= 0,
                    neutral = opt.treasuryDelta == 0L
                  )
                  ImpactChip(
                    text = "Approval ${signedInt(opt.approvalDelta)}",
                    positive = opt.approvalDelta > 0,
                    neutral = opt.approvalDelta == 0
                  )
                  ImpactChip(
                    text = "Morale ${signedInt(opt.moraleDelta)}",
                    positive = opt.moraleDelta > 0,
                    neutral = opt.moraleDelta == 0
                  )
                  if (opt.rivalTourTemptationDelta != 0) {
                    ImpactChip(
                      text = "Rival ${signedInt(opt.rivalTourTemptationDelta)}%",
                      positive = opt.rivalTourTemptationDelta < 0,
                      neutral = false
                    )
                  }
                  if (opt.prestigeDelta != 0) {
                    ImpactChip(
                      text = "Prestige ${signedInt(opt.prestigeDelta)}",
                      positive = opt.prestigeDelta > 0,
                      neutral = false
                    )
                  }
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
        }
      }
    }
  }
}

private enum class CrisisSportScope(val label: String) {
  GOLF("GOLF"),
  TENNIS("TENNIS"),
  DUAL("DUAL TOUR")
}

private data class CrisisUrgency(
  val label: String,
  val fg: Color,
  val bg: Color
)

private fun inferCrisisSportScope(decision: CommissionerDecision): CrisisSportScope {
  val text = "${decision.title} ${decision.description}".lowercase()
  val isGolf = listOf("golf", "ball", "links", "greens", "fairway", "putting", "major").any { it in text }
  val isTennis = listOf("tennis", "umpire", "hawk-eye", "court", "centre", "slam", "serve", "tiebreak").any { it in text }
  return when {
    isGolf && !isTennis -> CrisisSportScope.GOLF
    isTennis && !isGolf -> CrisisSportScope.TENNIS
    else -> CrisisSportScope.DUAL
  }
}

@Composable
private fun SportScopeBadge(scope: CrisisSportScope) {
  val icon = when (scope) {
    CrisisSportScope.GOLF -> Icons.Default.GolfCourse
    CrisisSportScope.TENNIS -> Icons.Default.SportsTennis
    CrisisSportScope.DUAL -> Icons.Default.Public
  }
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(4.dp))
      .background(Color.White.copy(alpha = 0.18f))
      .padding(horizontal = 6.dp, vertical = 2.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
      Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
      Text(
        text = scope.label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold
        ),
        color = Color.White
      )
    }
  }
}

@Composable
private fun ImpactChip(text: String, positive: Boolean, neutral: Boolean = false) {
  val bg = when {
    neutral -> MaterialTheme.colorScheme.surface
    positive -> TelemetryMintSoft
    else -> AlertSoft
  }
  val fg = when {
    neutral -> MaterialTheme.colorScheme.onSurfaceVariant
    positive -> AugustaEmerald
    else -> AlertCrimson
  }
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(bg)
      .padding(horizontal = 8.dp, vertical = 4.dp)
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
      ),
      color = fg
    )
  }
}

private fun signedInt(value: Int): String = if (value >= 0) "+$value" else "$value"
