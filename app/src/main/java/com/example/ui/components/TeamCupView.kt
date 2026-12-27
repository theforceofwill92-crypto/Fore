package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.TeamCupEngine
import com.example.model.EventStatus
import com.example.model.PairingChemistry
import com.example.model.Player
import com.example.model.RivalryRecord
import com.example.model.SportType
import com.example.model.TeamCupMatch
import com.example.model.TeamCupPlayerCareer
import com.example.model.TeamCupState
import com.example.model.TeamCupUndefeatedDuo
import com.example.model.TeamSide
import com.example.model.Tournament
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertSoft
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.HardBlue
import com.example.ui.theme.HardSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMintSoft
import com.example.ui.theme.WimbledonPurple

@Composable
fun TeamCupView(
  tournament: Tournament,
  players: List<Player>,
  activeTeamCup: TeamCupState?,
  pairingHistory: List<PairingChemistry> = emptyList(),
  rivalryRecords: List<RivalryRecord> = emptyList(),
  careerLedger: List<TeamCupPlayerCareer> = emptyList(),
  undefeatedLedger: List<TeamCupUndefeatedDuo> = emptyList(),
  peakStreakNotes: List<String> = emptyList(),
  onStartCup: (bluePicks: List<String>, goldPicks: List<String>) -> Unit,
  onSimDay: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cup = activeTeamCup?.takeIf { it.tournamentId == tournament.id }
  val pMap = remember(players) { players.associateBy { it.id } }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (cup == null) {
      TeamCupDraftSelector(
        tournament = tournament,
        players = players,
        onLockSquads = onStartCup
      )
    } else {
      val totalPts = if (cup.sport == SportType.GOLF) 16.0 else 24.0
      val isComplete = tournament.status == EventStatus.COMPLETE ||
        cup.blueScore >= cup.targetPoints ||
        cup.goldScore >= cup.targetPoints ||
        cup.matches.filter { it.day == 3 }.all { it.status == "COMPLETE" }
      var selectedDay by remember(cup.activeDay) { mutableIntStateOf(cup.activeDay) }

      // Live Blue Crest vs. Gold Sovereign Scoreboard Bar
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, ChampionshipGold)
      ) {
        Column {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(Brush.horizontalGradient(listOf(HardBlue, Color(0xFF1E293B), ChampionshipGold)))
              .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(horizontalAlignment = Alignment.Start) {
              Text(
                text = TeamSide.BLUE_CREST.label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold
                ),
                color = HardSoft
              )
              Text(
                text = TeamCupEngine.formatPoints(cup.blueScore),
                style = MaterialTheme.typography.headlineLarge.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontFeatureSettings = "tnum",
                  fontWeight = FontWeight.Bold
                ),
                color = Color.White
              )
              Text(cup.blueCaptainName, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = if (isComplete) "FINAL" else "DAY ${cup.activeDay}/3",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold
                ),
                color = ChampagneWash
              )
              Text(
                text = "${TeamCupEngine.formatPoints(cup.targetPoints)} to clinch",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f)
              )
              if (cup.tiebreakTriggered) {
                Box(
                  modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ChampionshipGold)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                  Text("PLAYOFF", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = Color.White)
                }
              }
            }

            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = TeamSide.GOLD_SOVEREIGN.label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold
                ),
                color = ChampagneWash
              )
              Text(
                text = TeamCupEngine.formatPoints(cup.goldScore),
                style = MaterialTheme.typography.headlineLarge.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontFeatureSettings = "tnum",
                  fontWeight = FontWeight.Bold
                ),
                color = Color.White
              )
              Text(cup.goldCaptainName, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
            }
          }

          // Split progress bar toward cup target
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(10.dp)
              .background(MaterialTheme.colorScheme.surfaceVariant)
          ) {
            val blueFraction = (cup.blueScore / totalPts).toFloat().coerceIn(0f, 1f)
            val goldFraction = (cup.goldScore / totalPts).toFloat().coerceIn(0f, 1f)
            val remFraction = (1f - blueFraction - goldFraction).coerceAtLeast(0f)
            if (blueFraction > 0f) {
              Box(modifier = Modifier.weight(blueFraction).height(10.dp).background(HardBlue))
            }
            if (remFraction > 0f) {
              Box(modifier = Modifier.weight(remFraction).height(10.dp))
            }
            if (goldFraction > 0f) {
              Box(modifier = Modifier.weight(goldFraction).height(10.dp).background(ChampionshipGold))
            }
          }

          if (isComplete) {
            val winner = if (cup.blueScore >= cup.goldScore) TeamSide.BLUE_CREST else TeamSide.GOLD_SOVEREIGN
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .background(TelemetryMintSoft)
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(20.dp))
              Text(
                text = "${winner.squadName} (${winner.label}) claims the trophy!",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = AugustaEmerald
              )
            }
          }
        }
      }

      // Compact collapsible Team Cup Hall of Fame drawer in the header area
      TeamCupHofHeaderDrawer(
        sport = cup.sport,
        players = players,
        careerLedger = careerLedger,
        undefeatedLedger = undefeatedLedger,
        peakStreakNotes = peakStreakNotes
      )

      // Day 1 / 2 / 3 session tabs + Sim Day button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          for (d in 1..3) {
            val ptLabel = if (cup.sport == SportType.TENNIS) " (${d}pt)" else ""
            FilterChip(
              selected = selectedDay == d,
              onClick = { selectedDay = d },
              label = { Text("Day $d$ptLabel") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = if (cup.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple,
                selectedLabelColor = Color.White
              ),
              modifier = Modifier.testTag("teamcup_day_$d")
            )
          }
        }
        if (!isComplete) {
          Button(
            onClick = onSimDay,
            colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("teamcup_sim_day_btn")
          ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Sim Day ${cup.activeDay}", fontWeight = FontWeight.Bold)
          }
        }
      }

      val dayMatches = cup.matches.filter { it.day == selectedDay }
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        dayMatches.forEach { match ->
          TeamCupMatchCard(match, pMap)
        }
      }

      // Collapsible Rivalries & Pairings drawer summarizing top duos and feuds
      RivalriesAndPairingsDrawer(
        sport = cup.sport,
        pairingHistory = pairingHistory,
        rivalryRecords = rivalryRecords,
        pMap = pMap
      )
    }
  }
}

@Composable
private fun TeamCupDraftSelector(
  tournament: Tournament,
  players: List<Player>,
  onLockSquads: (bluePicks: List<String>, goldPicks: List<String>) -> Unit
) {
  val pool = remember(tournament.id, players) { TeamCupEngine.eligiblePlayers(tournament, players) }
  val atlanticAll = remember(pool) { (pool.filter { TeamCupEngine.isAtlanticEligible(it) } + pool).distinctBy { it.id } }
  val blueAuto = remember(atlanticAll) { atlanticAll.take(4) }
  val worldAll = remember(pool, blueAuto) {
    (pool.filter { !TeamCupEngine.isAtlanticEligible(it) } + pool)
      .distinctBy { it.id }
      .filter { p -> blueAuto.none { it.id == p.id } }
  }
  val goldAuto = remember(worldAll) { worldAll.take(4) }

  val blueCandidates = remember(atlanticAll, blueAuto, goldAuto) {
    atlanticAll.filter { p -> blueAuto.none { it.id == p.id } && goldAuto.none { it.id == p.id } }.take(6)
  }
  val goldCandidates = remember(worldAll, blueAuto, goldAuto) {
    worldAll.filter { p -> blueAuto.none { it.id == p.id } && goldAuto.none { it.id == p.id } }.take(6)
  }

  var bluePicks by remember { mutableStateOf(blueCandidates.take(2).map { it.id }) }
  var goldPicks by remember { mutableStateOf(goldCandidates.filter { it.id !in bluePicks }.take(2).map { it.id }) }

  val formatTitle = if (tournament.sport == SportType.GOLF) {
    "Ryder Cup Format • 16 pts total (8.5 to clinch)"
  } else {
    "Laver Cup Format • Escalating 1/2/3 pts (13 to clinch)"
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.5.dp, ChampionshipGold)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Column {
        Text(
          text = "CAPTAIN'S PICKS & SQUAD SELECTION",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = ChampionshipGold
        )
        Text(
          text = formatTitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      // Blue Crest Auto + Picks
      SquadPickSection(
        side = TeamSide.BLUE_CREST,
        accent = HardBlue,
        autoQualified = blueAuto,
        candidates = blueCandidates.filter { it.id !in goldPicks },
        selectedIds = bluePicks,
        onTogglePick = { pid ->
          bluePicks = if (pid in bluePicks) bluePicks - pid
          else if (bluePicks.size < 2) bluePicks + pid
          else bluePicks.drop(1) + pid
        }
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Gold Sovereign Auto + Picks
      SquadPickSection(
        side = TeamSide.GOLD_SOVEREIGN,
        accent = ChampionshipGold,
        autoQualified = goldAuto,
        candidates = goldCandidates.filter { it.id !in bluePicks },
        selectedIds = goldPicks,
        onTogglePick = { pid ->
          goldPicks = if (pid in goldPicks) goldPicks - pid
          else if (goldPicks.size < 2) goldPicks + pid
          else goldPicks.drop(1) + pid
        }
      )

      Button(
        onClick = { onLockSquads(bluePicks, goldPicks) },
        colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("teamcup_lock_squads_btn")
      ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Lock Squads & Launch Day 1", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun SquadPickSection(
  side: TeamSide,
  accent: Color,
  autoQualified: List<Player>,
  candidates: List<Player>,
  selectedIds: List<String>,
  onTogglePick: (String) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = "${side.label} (${side.squadName}) • Auto Top 4 + ${selectedIds.size}/2 Picks",
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
      color = accent
    )
    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      autoQualified.forEach { p ->
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
          Text(
            text = "${p.name} (#${p.worldRank})",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent
          )
        }
      }
    }
    Text(
      text = "Tap 2 Captain's Wildcards:",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      candidates.forEach { p ->
        val selected = p.id in selectedIds
        FilterChip(
          selected = selected,
          onClick = { onTogglePick(p.id) },
          label = { Text("${p.name} (${p.overallRating})") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent,
            selectedLabelColor = Color.White
          )
        )
      }
    }
  }
}

@Composable
private fun TeamCupMatchCard(
  match: TeamCupMatch,
  pMap: Map<String, Player>
) {
  val sideANames = match.sideAPlayerIds.mapNotNull { pMap[it]?.name }.joinToString(" / ").ifBlank { "Blue Pair" }
  val sideBNames = match.sideBPlayerIds.mapNotNull { pMap[it]?.name }.joinToString(" / ").ifBlank { "Gold Pair" }
  val complete = match.status == "COMPLETE"
  val borderColor = when (match.winnerSide) {
    TeamSide.BLUE_CREST -> HardBlue.copy(alpha = 0.65f)
    TeamSide.GOLD_SOVEREIGN -> ChampionshipGold.copy(alpha = 0.75f)
    null -> MaterialTheme.colorScheme.outlineVariant
  }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, borderColor)
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "${match.format.label.uppercase()} • ${TeamCupEngine.formatPoints(match.pointValue)} PT${if (match.pointValue > 1.0) "S" else ""}",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
              when (match.winnerSide) {
                TeamSide.BLUE_CREST -> HardSoft
                TeamSide.GOLD_SOVEREIGN -> ChampagneWash
                null -> MaterialTheme.colorScheme.surfaceVariant
              }
            )
            .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
          Text(
            text = if (complete) match.resultText else "SCHEDULED",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp
            ),
            color = when (match.winnerSide) {
              TeamSide.BLUE_CREST -> HardBlue
              TeamSide.GOLD_SOVEREIGN -> ChampionshipGold
              null -> MaterialTheme.colorScheme.onSurfaceVariant
            }
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = sideANames,
          style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = if (match.winnerSide == TeamSide.BLUE_CREST) FontWeight.Bold else FontWeight.Medium
          ),
          color = if (match.winnerSide == TeamSide.BLUE_CREST) HardBlue else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Text(
          text = "vs",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 8.dp)
        )
        Text(
          text = sideBNames,
          style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = if (match.winnerSide == TeamSide.GOLD_SOVEREIGN) FontWeight.Bold else FontWeight.Medium
          ),
          color = if (match.winnerSide == TeamSide.GOLD_SOVEREIGN) ChampionshipGold else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
      }

      // Chemistry pill and GRUDGE MATCH badge with heat meter
      if (match.pairingChemistryScore != null || match.isGrudgeMatch) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          match.pairingChemistryScore?.let { chemScore ->
            val sign = if (match.pairingChemistryBonus >= 0) "+" else ""
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(TelemetryMintSoft)
                .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
              Text(
                text = "Chem $chemScore • $sign${match.pairingChemistryBonus}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                ),
                color = AugustaEmerald
              )
            }
          }
          if (match.isGrudgeMatch) {
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AlertSoft)
                .padding(horizontal = 7.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(11.dp))
              Text(
                text = "GRUDGE MATCH • HEAT ${match.rivalryHeat}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                ),
                color = AlertCrimson
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RivalriesAndPairingsDrawer(
  sport: SportType,
  pairingHistory: List<PairingChemistry>,
  rivalryRecords: List<RivalryRecord>,
  pMap: Map<String, Player>
) {
  var expanded by remember { mutableStateOf(false) }
  val topPairs = remember(pairingHistory, sport) {
    pairingHistory.filter { it.sport == sport }.sortedByDescending { it.chemistryScore }.take(3)
  }
  val topFeuds = remember(rivalryRecords, sport) {
    rivalryRecords.filter { it.sport == sport }.sortedByDescending { it.heatLevel }.take(3)
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("teamcup_rivalries_drawer"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clickable { expanded = !expanded }
          .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Rivalries & Pairings (${topPairs.size} duos • ${topFeuds.size} feuds)",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface
        )
        Icon(
          imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
          contentDescription = if (expanded) "Collapse" else "Expand",
          tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      if (expanded) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            "TOP PAIRING CHEMISTRY",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = AugustaEmerald
          )
          if (topPairs.isEmpty()) {
            Text("Sim Day 1 or Day 2 to establish chemistry logs.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          } else {
            topPairs.forEach { duo ->
              val nA = pMap[duo.playerAId]?.name ?: "Pro A"
              val nB = pMap[duo.playerBId]?.name ?: "Pro B"
              val bonus = TeamCupEngine.chemistryBonusFromRecord(duo)
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("$nA / $nB (${duo.wins}-${duo.losses}-${duo.ties})", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("Chem ${duo.chemistryScore} (${if (bonus >= 0) "+" else ""}$bonus)", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), color = AugustaEmerald)
              }
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            "HOTTEST RIVALRIES",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = AlertCrimson
          )
          if (topFeuds.isEmpty()) {
            Text("No active feuds yet. Close Team Cup finishes spark rivalries.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          } else {
            topFeuds.forEach { riv ->
              val nA = pMap[riv.playerAId]?.name ?: "Pro A"
              val nB = pMap[riv.playerBId]?.name ?: "Pro B"
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("$nA vs $nB (${riv.playerAWins}-${riv.playerBWins})", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(
                  "${if (riv.isGrudgeMatch) "GRUDGE " else ""}Heat ${riv.heatLevel}",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                  color = if (riv.isGrudgeMatch) AlertCrimson else ChampionshipGold
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TeamCupHofHeaderDrawer(
  sport: SportType,
  players: List<Player>,
  careerLedger: List<TeamCupPlayerCareer>,
  undefeatedLedger: List<TeamCupUndefeatedDuo>,
  peakStreakNotes: List<String>
) {
  var expanded by remember { mutableStateOf(false) }
  val sportLegends = remember(careerLedger, sport) { careerLedger.count { it.sport == sport } }
  val activeStreaks = remember(undefeatedLedger, sport) { undefeatedLedger.count { it.sport == sport && it.streakActive } }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("teamcup_hof_drawer"),
    shape = RoundedCornerShape(14.dp),
    color = ChampagneWash.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.7f))
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clickable { expanded = !expanded }
          .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(18.dp))
          Text(
            text = "Team Cup Hall of Fame ($sportLegends stars • $activeStreaks streaks)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
        }
        Icon(
          imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
          contentDescription = if (expanded) "Collapse Hall of Fame" else "Expand Hall of Fame",
          tint = ChampionshipGold
        )
      }
      if (expanded) {
        HorizontalDivider(color = ChampionshipGold.copy(alpha = 0.35f))
        TeamCupHallOfFamePanel(
          players = players,
          careerLedger = careerLedger,
          undefeatedLedger = undefeatedLedger,
          peakStreakNotes = peakStreakNotes,
          initialSport = sport,
          modifier = Modifier.padding(12.dp)
        )
      }
    }
  }
}

