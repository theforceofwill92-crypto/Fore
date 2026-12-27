package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.ClubSetupEngine
import com.example.engine.FinanceEngine
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GolfFormat
import com.example.model.PairingChemistry
import com.example.model.Player
import com.example.model.RivalryRecord
import com.example.model.SportType
import com.example.model.TeamCupPlayerCareer
import com.example.model.TeamCupState
import com.example.model.TeamCupUndefeatedDuo
import com.example.model.TennisMatch
import com.example.model.Tournament
import com.example.model.Venue
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMint
import com.example.ui.theme.WimbledonPurple

@Composable
fun TournamentDetailDialog(
  tournament: Tournament,
  venue: Venue?,
  onDismiss: () -> Unit,
  onPlayNextRound: () -> Unit,
  onSimulateFullTournament: () -> Unit,
  onPurseChange: (Long) -> Unit,
  onBoostPurseBonus: () -> Unit,
  onInvestVenueCondition: () -> Unit,
  onToggleCut: () -> Unit,
  onToggleGolfFormat: () -> Unit,
  onCycleTennisFormat: () -> Unit,
  onCycleTennisSurface: () -> Unit,
  players: List<Player> = emptyList(),
  activeTeamCup: TeamCupState? = null,
  pairingHistory: List<PairingChemistry> = emptyList(),
  rivalryRecords: List<RivalryRecord> = emptyList(),
  careerLedger: List<TeamCupPlayerCareer> = emptyList(),
  undefeatedLedger: List<TeamCupUndefeatedDuo> = emptyList(),
  peakStreakNotes: List<String> = emptyList(),
  onStartTeamCup: (List<String>, List<String>) -> Unit = { _, _ -> },
  onSimTeamCupDay: () -> Unit = {}
) {
  var selectedTennisRound by remember(tournament.id, tournament.tennisCurrentRoundLabel) {
    mutableStateOf(
      if (tournament.status == EventStatus.COMPLETE) "FINAL"
      else tournament.tennisCurrentRoundLabel.ifBlank { "R16" }
    )
  }
  var showTennisBracket by remember(tournament.id) { mutableStateOf(true) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .heightIn(max = 680.dp),
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
      Column {
        // Luxury Header Strip
        val headerBg = if (tournament.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              SportBadge(tournament.sport)
              if (tournament.tier == EventTier.MAJOR_SLAM || tournament.tier == EventTier.TEAM_CUP) {
                MajorGoldTag(if (tournament.tier == EventTier.MAJOR_SLAM) "MAJOR" else "TEAM CUP")
              }
              StatusPill(tournament.status)
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("close_tournament_dialog")
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close telemetry",
                tint = Color.White
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = tournament.name,
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White
          )
          Text(
            text = "Week ${tournament.week} • ${venue?.name ?: "TBD"} • Purse ${FinanceEngine.formatMoneyCompact(tournament.purse)}",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.82f)
          )
          Spacer(modifier = Modifier.height(6.dp))
          val activeSetupLabel = if (tournament.sport == SportType.GOLF) {
            ClubSetupEngine.golfSetupBadge(ClubSetupEngine.effectiveGolfSetup(tournament, venue))
          } else {
            ClubSetupEngine.tennisSetupBadge(ClubSetupEngine.effectiveTennisSetup(tournament, venue))
          }
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.18f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
                .testTag("tournament_setup_badge")
            ) {
              Text(
                text = activeSetupLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                ),
                color = Color.White
              )
            }
            if (tournament.charterRelocated) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(ChampionshipGold.copy(alpha = 0.35f))
                  .padding(horizontal = 7.dp, vertical = 3.dp)
              ) {
                Text(
                  text = "BACKUP VENUE",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                  color = Color.White
                )
              }
            }
          }
        }

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          // Summary telemetry row for completed events
          if (tournament.status == EventStatus.COMPLETE) {
            item {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(28.dp))
                    Column {
                      Text("CHAMPION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      Text(
                        tournament.championName ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                      )
                      if (!tournament.runnerUpName.isNullOrBlank()) {
                        Text(
                          "Runner-Up: ${tournament.runnerUpName}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                    }
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                      Icon(Icons.Default.Tv, contentDescription = null, tint = TelemetryMint, modifier = Modifier.size(14.dp))
                      Text(
                        "${tournament.tvRating}M TV",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                      )
                    }
                    Text(
                      "Gate ${FinanceEngine.formatMoneyCompact(tournament.gateRevenue)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = AugustaEmerald
                    )
                    Text(
                      "${"%,d".format(tournament.attendance)} fans",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }
          }

          // International Team Cup Mode (Ryder / Laver Cup)
          if (tournament.tier == EventTier.TEAM_CUP) {
            item {
              TeamCupView(
                tournament = tournament,
                players = players,
                activeTeamCup = activeTeamCup,
                pairingHistory = pairingHistory,
                rivalryRecords = rivalryRecords,
                careerLedger = careerLedger,
                undefeatedLedger = undefeatedLedger,
                peakStreakNotes = peakStreakNotes,
                onStartCup = onStartTeamCup,
                onSimDay = onSimTeamCupDay
              )
            }
          }

          // Live Round-by-Round Play Button for Active / Upcoming standard events
          if (tournament.tier != EventTier.TEAM_CUP && tournament.status != EventStatus.COMPLETE) {
            item {
              val ctaLabel = when {
                tournament.sport == SportType.GOLF && tournament.golfFormat == GolfFormat.MATCH_PLAY -> "Sim Match Bracket"
                tournament.sport == SportType.GOLF -> "Sim Next Round (R${(tournament.currentRound + 1).coerceAtMost(4)})"
                tournament.tennisMatches.isEmpty() -> "Seed Draw & Sim"
                else -> "Sim Next Round"
              }
              val finishLabel = if (tournament.sport == SportType.GOLF) "Finish Tournament" else "Sim Entire Draw"
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                androidx.compose.material3.Button(
                  onClick = onPlayNextRound,
                  modifier = Modifier
                    .weight(1.15f)
                    .height(48.dp)
                    .testTag("play_next_round_button"),
                  colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = ChampionshipGold,
                    contentColor = Color.White
                  )
                ) {
                  Text(ctaLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                androidx.compose.material3.OutlinedButton(
                  onClick = onSimulateFullTournament,
                  modifier = Modifier
                    .weight(0.95f)
                    .height(48.dp)
                    .testTag("sim_full_tournament_button"),
                  border = BorderStroke(1.dp, if (tournament.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple)
                ) {
                  Text(
                    finishLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (tournament.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
              if (tournament.sport == SportType.GOLF && tournament.weatherLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  "Conditions: ${tournament.weatherLabel} • Course Par ${tournament.coursePar}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              if (tournament.playoffSummary.isNotBlank()) {
                Text(
                  tournament.playoffSummary,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = ChampionshipGold
                )
              }
            }
          }

          // Commissioner Configuration Controls for Upcoming / Active events
          if (tournament.status != EventStatus.COMPLETE) {
            item {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Text("COMMISSIONER EVENT SETTINGS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text("Total Purse", style = MaterialTheme.typography.titleSmall)
                    Text(
                      FinanceEngine.formatMoneyCompact(tournament.purse),
                      style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                      ),
                      color = ChampionshipGold
                    )
                  }
                  Slider(
                    value = (tournament.purse / 1_000_000f).coerceIn(1.5f, 12.0f),
                    onValueChange = { onPurseChange((it * 1_000_000L).toLong()) },
                    valueRange = 1.5f..12.0f,
                    steps = 20,
                    colors = SliderDefaults.colors(
                      thumbColor = ChampionshipGold,
                      activeTrackColor = if (tournament.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
                    )
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    androidx.compose.material3.OutlinedButton(
                      onClick = onBoostPurseBonus,
                      enabled = tournament.purse < 12_000_000L,
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("boost_purse_button")
                    ) {
                      Text("+$500K Purse", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    androidx.compose.material3.OutlinedButton(
                      onClick = onInvestVenueCondition,
                      enabled = (venue?.turfLevel ?: 5) < 5,
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("invest_turf_button")
                    ) {
                      val cond = venue?.conditionScore ?: 0
                      Text(
                        if ((venue?.turfLevel ?: 5) >= 5) "Turf $cond" else "Turf+ ($cond)",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                      )
                    }
                  }
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                  if (tournament.sport == SportType.GOLF) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Column {
                        Text("Format", style = MaterialTheme.typography.titleSmall)
                        Text(tournament.golfFormat.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                      FilterChip(
                        selected = tournament.golfFormat == GolfFormat.MATCH_PLAY,
                        onClick = onToggleGolfFormat,
                        label = { Text(if (tournament.golfFormat == GolfFormat.STROKE_PLAY) "Switch to Match" else "Switch to Stroke") }
                      )
                    }
                    if (tournament.golfFormat == GolfFormat.STROKE_PLAY) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Column {
                          Text("36-Hole Cut", style = MaterialTheme.typography.titleSmall)
                          Text("Top 10 + ties advance to weekend", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                          checked = tournament.enableCut,
                          onCheckedChange = { onToggleCut() }
                        )
                      }
                    }
                  } else {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Column {
                        Text("Match Format", style = MaterialTheme.typography.titleSmall)
                        Text(tournament.tennisFormat.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                      FilterChip(
                        selected = tournament.tennisFormat.setsToWin == 3,
                        onClick = onCycleTennisFormat,
                        label = { Text(if (tournament.tennisFormat.setsToWin == 3) "Best of 5" else "Best of 3") }
                      )
                    }
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Column {
                        Text("Court Surface", style = MaterialTheme.typography.titleSmall)
                        Text("Weights player Clay/Grass/Hard ratings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                      FilterChip(
                        selected = true,
                        onClick = onCycleTennisSurface,
                        label = { Text(tournament.tennisSurface.label) }
                      )
                    }
                  }
                }
              }
            }
          }

          // GOLF RESULTS (Live in-progress OR Completed)
          if (tournament.sport == SportType.GOLF) {
            if (tournament.golfFormat == GolfFormat.MATCH_PLAY && tournament.golfMatchPlayBouts.isNotEmpty()) {
              item {
                Text("MATCH-PLAY BRACKET RESULTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              items(tournament.golfMatchPlayBouts.reversed()) { bout ->
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(AugustaEmerald.copy(alpha = 0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                      Text(bout.roundLabel, style = MaterialTheme.typography.labelSmall, color = AugustaEmerald)
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                      Text(
                        bout.playerAName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                          fontWeight = if (bout.winnerId == bout.playerAId) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (bout.winnerId == bout.playerAId) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        bout.playerBName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                          fontWeight = if (bout.winnerId == bout.playerBId) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (bout.winnerId == bout.playerBId) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                      )
                    }
                    Text(
                      bout.resultLabel,
                      style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                      color = ChampionshipGold
                    )
                  }
                }
              }
            } else if (tournament.golfLeaderboard.isNotEmpty()) {
              item {
                GolfLeaderboardTable(tournament = tournament)
              }
            }
          }

          // TENNIS RESULTS (Interactive Bracket View OR Round-filtered Match List)
          if (tournament.sport == SportType.TENNIS && tournament.tennisMatches.isNotEmpty()) {
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                FilterChip(
                  selected = showTennisBracket,
                  onClick = { showTennisBracket = true },
                  label = { Text("Bracket View", style = MaterialTheme.typography.labelMedium) },
                  modifier = Modifier.testTag("tennis_toggle_bracket")
                )
                FilterChip(
                  selected = !showTennisBracket,
                  onClick = { showTennisBracket = false },
                  label = { Text("Match Cards", style = MaterialTheme.typography.labelMedium) },
                  modifier = Modifier.testTag("tennis_toggle_list")
                )
              }
            }
            if (showTennisBracket) {
              item {
                TennisBracketView(
                  matches = tournament.tennisMatches,
                  surface = tournament.tennisSurface
                )
              }
            } else {
              val availRounds = tournament.tennisMatches.map { it.roundLabel }.distinct()
              item {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  availRounds.forEach { rnd ->
                    FilterChip(
                      selected = selectedTennisRound == rnd,
                      onClick = { selectedTennisRound = rnd },
                      label = { Text(rnd, style = MaterialTheme.typography.labelMedium) }
                    )
                  }
                }
              }
              val matchesForRound = tournament.tennisMatches.filter { it.roundLabel == selectedTennisRound }
              items(matchesForRound) { match ->
                TennisMatchTelemetryCard(match)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TennisMatchTelemetryCard(match: TennisMatch) {
  val aWon = match.winnerId == match.playerAId
  val upset = isTennisUpset(match)
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (upset) AlertCrimson.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, when {
      upset -> AlertCrimson
      match.roundLabel == "FINAL" -> ChampionshipGold
      else -> MaterialTheme.colorScheme.outlineVariant
    })
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          "${match.roundLabel} • ${match.durationMinutes} min" + (if (upset) " • UPSET" else ""),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (upset) FontWeight.Bold else FontWeight.Medium),
          color = if (upset) AlertCrimson else WimbledonPurple
        )
        Text(
          match.sets.joinToString("  ") { it.formatted() },
          style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface
        )
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      MatchPlayerLine(
        seed = match.seedA,
        name = match.playerAName,
        isWinner = aWon,
        sets = match.sets.map { it.gamesA to it.tiebreakA }
      )
      MatchPlayerLine(
        seed = match.seedB,
        name = match.playerBName,
        isWinner = !aWon,
        sets = match.sets.map { it.gamesB to it.tiebreakB }
      )
      if (match.isCompleted) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Aces ${match.acesA}-${match.acesB}", style = MaterialTheme.typography.labelSmall)
          Text("W ${match.winnersA}-${match.winnersB}", style = MaterialTheme.typography.labelSmall)
          Text("BP ${match.breakPointsWonA}/${match.breakPointsOppA} vs ${match.breakPointsWonB}/${match.breakPointsOppB}", style = MaterialTheme.typography.labelSmall)
        }
      } else {
        Text(
          "Scheduled match — tap Play ${match.roundLabel} above",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
private fun MatchPlayerLine(
  seed: Int,
  name: String,
  isWinner: Boolean,
  sets: List<Pair<Int, Int?>>
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      "[$seed]",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(30.dp)
    )
    Text(
      text = name,
      style = MaterialTheme.typography.bodyMedium.copy(
        fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Normal
      ),
      color = if (isWinner) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      sets.forEach { (g, _) ->
        Text(
          text = g.toString(),
          style = MaterialTheme.typography.labelLarge.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Medium
          ),
          color = if (isWinner) WimbledonPurple else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.width(14.dp)
        )
      }
    }
  }
}
