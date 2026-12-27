package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.TeamCupEngine
import com.example.model.Player
import com.example.model.SportType
import com.example.model.TeamCupPlayerCareer
import com.example.model.TeamCupUndefeatedDuo
import com.example.model.TeamSide
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.HardBlue
import com.example.ui.theme.HardSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMintSoft
import com.example.ui.theme.WimbledonPurple

@Composable
fun TeamCupHallOfFamePanel(
  players: List<Player>,
  careerLedger: List<TeamCupPlayerCareer>,
  undefeatedLedger: List<TeamCupUndefeatedDuo>,
  peakStreakNotes: List<String> = emptyList(),
  initialSport: SportType = SportType.GOLF,
  onOpenPlayer: ((String) -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  var selectedSport by remember(initialSport) { mutableStateOf(initialSport) }
  val pMap = remember(players) { players.associateBy { it.id } }
  val leaders = remember(careerLedger, selectedSport) {
    careerLedger
      .filter { it.sport == selectedSport }
      .sortedWith(
        compareByDescending<TeamCupPlayerCareer> { it.totalPoints }
          .thenByDescending { it.cupsWon }
          .thenByDescending { it.clinchingPoints }
      )
      .take(16)
  }
  val undefeated = remember(undefeatedLedger, selectedSport) {
    undefeatedLedger
      .filter { it.sport == selectedSport && it.streakActive }
      .sortedWith(
        compareByDescending<TeamCupUndefeatedDuo> { it.wins }
          .thenByDescending { it.pointsEarned }
      )
  }
  val sportAccent = if (selectedSport == SportType.GOLF) AugustaEmerald else WimbledonPurple
  val hScroll = rememberScrollState()

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("teamcup_hof_panel"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Sport Filter Chips
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
      SportType.entries.forEach { sp ->
        FilterChip(
          selected = selectedSport == sp,
          onClick = { selectedSport = sp },
          label = { Text(sp.label) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = if (sp == SportType.GOLF) AugustaEmerald else WimbledonPurple,
            selectedLabelColor = Color.White
          ),
          modifier = Modifier.testTag("teamcup_hof_filter_${sp.name.lowercase()}")
        )
      }
    }

    // All-Time Point Leaders Table with sticky-left player column
    Text(
      text = "ALL-TIME POINT LEADERS (${leaders.size})",
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold
      ),
      color = sportAccent
    )

    if (leaders.isEmpty()) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
      ) {
        Text(
          text = "Complete a ${selectedSport.label} Team Cup to enshrine career point leaders here.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(14.dp)
        )
      }
    } else {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Row(modifier = Modifier.fillMaxWidth()) {
          // Sticky Left Player Column
          Column(
            modifier = Modifier
              .width(128.dp)
              .background(MaterialTheme.colorScheme.surface)
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 34.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 10.dp, vertical = 6.dp),
              contentAlignment = Alignment.CenterStart
            ) {
              Text(
                "PLAYER",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            leaders.forEach { rec ->
              val name = pMap[rec.playerId]?.name ?: rec.playerId
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 44.dp)
                  .then(
                    if (onOpenPlayer != null) Modifier.clickable { onOpenPlayer(rec.playerId) } else Modifier
                  )
                  .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterStart
              ) {
                Text(
                  text = name,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
          }

          // Scrollable Stat Columns
          Column(
            modifier = Modifier
              .weight(1f)
              .horizontalScroll(hScroll)
          ) {
            Row(
              modifier = Modifier
                .heightIn(min = 34.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              HofHeaderCell("SIDE", 56.dp)
              HofHeaderCell("APPS", 44.dp)
              HofHeaderCell("PTS", 48.dp)
              HofHeaderCell("SINGLES", 68.dp)
              HofHeaderCell("PAIRED", 68.dp)
              HofHeaderCell("CLINCHERS", 72.dp)
              HofHeaderCell("CUPS", 46.dp)
            }
            leaders.forEach { rec ->
              val sideTag = if (rec.side == TeamSide.BLUE_CREST) "BLUE" else "GOLD"
              val sideColor = if (rec.side == TeamSide.BLUE_CREST) HardBlue else ChampionshipGold
              val singlesStr = "${rec.singlesWins}-${rec.singlesLosses}-${rec.singlesTies}"
              val pairedStr = "${rec.pairedWins}-${rec.pairedLosses}-${rec.pairedTies}"
              Row(
                modifier = Modifier
                  .heightIn(min = 44.dp)
                  .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = sideTag,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                  ),
                  color = sideColor,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.width(56.dp)
                )
                HofStatCell(rec.appearances.toString(), 44.dp)
                HofStatCell(TeamCupEngine.formatPoints(rec.totalPoints), 48.dp, highlight = sportAccent, bold = true)
                HofStatCell(singlesStr, 68.dp)
                HofStatCell(pairedStr, 68.dp)
                HofStatCell(rec.clinchingPoints.toString(), 72.dp, highlight = if (rec.clinchingPoints > 0) ChampionshipGold else MaterialTheme.colorScheme.onSurfaceVariant)
                HofStatCell(rec.cupsWon.toString(), 46.dp, highlight = if (rec.cupsWon > 0) AugustaEmerald else MaterialTheme.colorScheme.onSurfaceVariant, bold = rec.cupsWon > 0)
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
          }
        }
      }
    }

    // Undefeated Partnerships Showcase
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Icon(Icons.Default.Verified, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
      Text(
        text = "UNDEFEATED PARTNERSHIPS (${undefeated.size})",
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold
        ),
        color = ChampionshipGold
      )
    }

    if (undefeated.isEmpty()) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
      ) {
        Text(
          text = "Duos with 2+ paired matches and zero losses enter this showcase automatically.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(14.dp)
        )
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        undefeated.forEach { duo ->
          val nA = pMap[duo.playerAId]?.name ?: duo.playerAId
          val nB = pMap[duo.playerBId]?.name ?: duo.playerBId
          val bg = if (duo.side == TeamSide.BLUE_CREST) HardSoft.copy(alpha = 0.65f) else ChampagneWash.copy(alpha = 0.85f)
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = bg,
            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.7f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(14.dp))
                  Text(
                    text = "$nA / $nB",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                Text(
                  text = "${duo.side.label} • ${duo.wins}-0-${duo.ties} (${duo.matchesPlayed} matches) • ${TeamCupEngine.formatPoints(duo.pointsEarned)} pts",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(TelemetryMintSoft)
                  .padding(horizontal = 7.dp, vertical = 3.dp)
              ) {
                Text(
                  text = "ACTIVE",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                  ),
                  color = AugustaEmerald
                )
              }
            }
          }
        }
      }
    }

    if (peakStreakNotes.isNotEmpty()) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            "HISTORIC PEAK STREAKS",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          peakStreakNotes.take(4).forEach { note ->
            Text("• $note", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }
  }
}

@Composable
private fun HofHeaderCell(label: String, width: androidx.compose.ui.unit.Dp) {
  Text(
    text = label,
    style = MaterialTheme.typography.labelSmall.copy(
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 10.sp
    ),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
    modifier = Modifier.width(width)
  )
}

@Composable
private fun HofStatCell(
  text: String,
  width: androidx.compose.ui.unit.Dp,
  highlight: Color = MaterialTheme.colorScheme.onSurface,
  bold: Boolean = false
) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall.copy(
      fontFamily = JetBrainsMonoFamily,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
      fontFeatureSettings = "tnum"
    ),
    color = highlight,
    textAlign = TextAlign.Center,
    modifier = Modifier.width(width)
  )
}
