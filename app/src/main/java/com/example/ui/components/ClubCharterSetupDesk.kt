package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ClubSetupEngine
import com.example.model.CharterRuling
import com.example.model.CharterStatus
import com.example.model.ClubCharterDemand
import com.example.model.GolfFirmness
import com.example.model.GolfSetupSpec
import com.example.model.SportType
import com.example.model.TennisBallSpec
import com.example.model.TennisRoofPolicy
import com.example.model.TennisSetupSpec
import com.example.model.Tournament
import com.example.model.Venue
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.BurnishedAmber
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMint
import com.example.ui.theme.WimbledonPurple

/**
 * Expandable Club Charter & Setup Desk embedded inside upcoming event cards on TourScreen.
 * Handles autonomous member-board charter rulings and Golf/Tennis setup tuning.
 */
@Composable
fun ClubCharterSetupDesk(
  tournament: Tournament,
  venue: Venue?,
  charterDemand: ClubCharterDemand?,
  onResolveCharter: (String, CharterRuling) -> Unit,
  onApplyGolfSetup: (String, GolfSetupSpec) -> Unit,
  onApplyTennisSetup: (String, TennisSetupSpec) -> Unit
) {
  val hasPendingCharter = charterDemand?.status == CharterStatus.PENDING
  var expanded by remember(tournament.id, hasPendingCharter) { mutableStateOf(hasPendingCharter) }

  val accent = if (tournament.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
  val boardSat = venue?.boardSatisfaction ?: 72
  val strictness = venue?.charterStrictness ?: 55
  val boardColor = when {
    boardSat < 35 -> AlertCrimson
    boardSat < 65 -> BurnishedAmber
    else -> TelemetryMint
  }

  val setupBadge = if (tournament.sport == SportType.GOLF) {
    ClubSetupEngine.golfSetupBadge(ClubSetupEngine.effectiveGolfSetup(tournament, venue))
  } else {
    ClubSetupEngine.tennisSetupBadge(ClubSetupEngine.effectiveTennisSetup(tournament, venue))
  }

  Column(modifier = Modifier.fillMaxWidth()) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(10.dp))
        .clickable { expanded = !expanded }
        .testTag("charter_desk_toggle_${tournament.id}"),
      shape = RoundedCornerShape(10.dp),
      color = if (hasPendingCharter) AlertCrimson.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      border = BorderStroke(
        width = if (hasPendingCharter) 1.25.dp else 1.dp,
        color = if (hasPendingCharter) AlertCrimson.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
      )
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = if (hasPendingCharter) Icons.Default.Gavel else Icons.Default.Tune,
          contentDescription = null,
          tint = if (hasPendingCharter) AlertCrimson else accent,
          modifier = Modifier.size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = if (hasPendingCharter) "CHARTER DISPUTE • ACTION REQ" else "Charter & Setup Desk",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
              ),
              color = if (hasPendingCharter) AlertCrimson else MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          Text(
            text = "$setupBadge • Board $boardSat%",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Icon(
          imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
          contentDescription = if (expanded) "Collapse setup desk" else "Expand setup desk",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp)
        )
      }
    }

    AnimatedVisibility(visible = expanded) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // Member Board Meter
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  "MEMBER BOARD SATISFACTION",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  "$boardSat% • Strict $strictness",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                  ),
                  color = boardColor
                )
              }
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant)
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth((boardSat / 100f).coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(boardColor)
                )
              }
            }
            if (tournament.charterRelocated) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(ChampionshipGold.copy(alpha = 0.16f))
                  .padding(horizontal = 6.dp, vertical = 3.dp)
              ) {
                Text(
                  "RELOCATED",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                  color = ChampionshipGold
                )
              }
            }
          }

          // Charter Demand Panel
          if (charterDemand != null) {
            if (charterDemand.status == CharterStatus.PENDING) {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = AlertCrimson.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.5f))
              ) {
                Column(
                  modifier = Modifier.padding(10.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(16.dp))
                    Text(
                      "Board Ultimatum: ${charterDemand.demandType.label}",
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                      color = AlertCrimson
                    )
                  }
                  Text(
                    "${charterDemand.demandType.impactSummary} • Temperament ${charterDemand.boardTemperament}/100",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Button(
                      onClick = { onResolveCharter(charterDemand.id, CharterRuling.CONCEDE) },
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("charter_concede_${charterDemand.id}"),
                      shape = RoundedCornerShape(8.dp),
                      colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald, contentColor = Color.White),
                      contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                      Text("Concede", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                    OutlinedButton(
                      onClick = { onResolveCharter(charterDemand.id, CharterRuling.OVERRULE) },
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("charter_overrule_${charterDemand.id}"),
                      shape = RoundedCornerShape(8.dp),
                      border = BorderStroke(1.dp, AlertCrimson),
                      contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                      Text("Overrule", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AlertCrimson, maxLines = 1)
                    }
                    OutlinedButton(
                      onClick = { onResolveCharter(charterDemand.id, CharterRuling.RELOCATE_BACKUP) },
                      modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("charter_relocate_${charterDemand.id}"),
                      shape = RoundedCornerShape(8.dp),
                      border = BorderStroke(1.dp, ChampionshipGold),
                      contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                      Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(13.dp))
                      Spacer(modifier = Modifier.width(2.dp))
                      Text("Relocate", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ChampionshipGold, maxLines = 1)
                    }
                  }
                }
              }
            } else {
              val statusTint = when (charterDemand.status) {
                CharterStatus.CONCEDED -> TelemetryMint
                CharterStatus.BOYCOTTED -> AlertCrimson
                else -> ChampionshipGold
              }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(statusTint.copy(alpha = 0.12f))
                  .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  "Charter: ${charterDemand.demandType.label}",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  charterDemand.status.label.uppercase(),
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                  ),
                  color = statusTint
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

          // Setup Tuning Controls
          if (tournament.sport == SportType.GOLF) {
            val current = ClubSetupEngine.effectiveGolfSetup(tournament, venue)
            val impact = ClubSetupEngine.golfArchetypeImpact(current)

            SetupSelectorRow(
              label = "STIMPMETER (GREEN SPEED)",
              items = ClubSetupEngine.STIMP_OPTIONS,
              selected = current.stimpmeter,
              itemLabel = { if (it % 1.0 == 0.0) "${it.toInt()}" else "%.1f".format(it) },
              accent = AugustaEmerald,
              tagPrefix = "golf_stimp_${tournament.id}",
              onSelect = { onApplyGolfSetup(tournament.id, current.copy(stimpmeter = it)) }
            )
            SetupSelectorRow(
              label = "ROUGH DEPTH (INCHES)",
              items = ClubSetupEngine.ROUGH_OPTIONS,
              selected = current.roughInches,
              itemLabel = { "${"%.1f".format(it)}\"" },
              accent = AugustaEmerald,
              tagPrefix = "golf_rough_${tournament.id}",
              onSelect = { onApplyGolfSetup(tournament.id, current.copy(roughInches = it)) }
            )
            SetupSelectorRow(
              label = "SURFACE FIRMNESS",
              items = GolfFirmness.entries,
              selected = current.firmness,
              itemLabel = { it.label },
              accent = AugustaEmerald,
              tagPrefix = "golf_firm_${tournament.id}",
              onSelect = { onApplyGolfSetup(tournament.id, current.copy(firmness = it)) }
            )
            ArchetypeImpactPills(
              favored = impact.favored,
              penalized = impact.penalized,
              summary = impact.summary
            )
          } else {
            val current = ClubSetupEngine.effectiveTennisSetup(tournament, venue)
            val impact = ClubSetupEngine.tennisArchetypeImpact(current)

            SetupSelectorRow(
              label = "COURT PACE INDEX (CPI)",
              items = ClubSetupEngine.CPI_OPTIONS,
              selected = current.courtPaceIndex,
              itemLabel = { "$it" },
              accent = WimbledonPurple,
              tagPrefix = "tennis_cpi_${tournament.id}",
              onSelect = { onApplyTennisSetup(tournament.id, current.copy(courtPaceIndex = it)) }
            )
            SetupSelectorRow(
              label = "BALL SPECIFICATION",
              items = TennisBallSpec.entries,
              selected = current.ballSpec,
              itemLabel = { it.label },
              accent = WimbledonPurple,
              tagPrefix = "tennis_ball_${tournament.id}",
              onSelect = { onApplyTennisSetup(tournament.id, current.copy(ballSpec = it)) }
            )
            SetupSelectorRow(
              label = "ROOF POLICY",
              items = TennisRoofPolicy.entries,
              selected = current.roofPolicy,
              itemLabel = { it.label },
              accent = WimbledonPurple,
              tagPrefix = "tennis_roof_${tournament.id}",
              onSelect = { onApplyTennisSetup(tournament.id, current.copy(roofPolicy = it)) }
            )
            ArchetypeImpactPills(
              favored = impact.favored,
              penalized = impact.penalized,
              summary = impact.summary
            )
          }
        }
      }
    }
  }
}

@Composable
private fun <T> SetupSelectorRow(
  label: String,
  items: List<T>,
  selected: T,
  itemLabel: (T) -> String,
  accent: Color,
  tagPrefix: String,
  onSelect: (T) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = JetBrainsMonoFamily
      ),
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      items.forEachIndexed { idx, item ->
        val isSel = item == selected
        FilterChip(
          selected = isSel,
          onClick = { onSelect(item) },
          label = {
            Text(
              itemLabel(item),
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
              ),
              maxLines = 1
            )
          },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent,
            selectedLabelColor = Color.White
          ),
          modifier = Modifier.testTag("${tagPrefix}_$idx")
        )
      }
    }
  }
}

@Composable
private fun ArchetypeImpactPills(
  favored: List<String>,
  penalized: List<String>,
  summary: String
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(
      text = summary,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      favored.forEach { label ->
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(TelemetryMint.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
          Text(
            "▲ $label",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = TelemetryMint,
            maxLines = 1
          )
        }
      }
      penalized.forEach { label ->
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(AlertCrimson.copy(alpha = 0.12f))
            .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
          Text(
            "▼ $label",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = AlertCrimson,
            maxLines = 1
          )
        }
      }
    }
  }
}
