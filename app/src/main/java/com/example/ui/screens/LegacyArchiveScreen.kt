package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GolfCourse
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.engine.FinanceEngine
import com.example.model.GameState
import com.example.model.HallOfFamePlaque
import com.example.model.Player
import com.example.model.SaveSlotMeta
import com.example.model.SeasonSnapshot
import com.example.model.SponsorBrand
import com.example.model.SportType
import com.example.model.TeamCupPlayerCareer
import com.example.model.TeamCupUndefeatedDuo
import com.example.ui.components.HallOfFameWingView
import com.example.ui.components.SectionHeader
import com.example.ui.components.TeamCupHallOfFamePanel
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMintSoft
import com.example.ui.theme.WimbledonPurple
import com.example.ui.theme.WimbledonSoft

@Composable
fun LegacyArchiveScreen(
  state: GameState,
  slots: List<SaveSlotMeta>,
  onOpenPlayer: (String) -> Unit,
  onVoteHallOfFame: (String, Boolean) -> Unit,
  onReplayInduction: (String) -> Unit = {},
  onOpenDebugDrawer: () -> Unit,
  onSaveToSlot: (String) -> Unit,
  onLoadFromSlot: (String) -> Unit,
  onDeleteSlot: (String) -> Unit,
  onOpenSetupWizard: () -> Unit,
  onExportJson: () -> String,
  onImportJson: (String) -> Boolean,
  contentPadding: PaddingValues = PaddingValues(0.dp)
) {
  var selectedSection by remember { mutableIntStateOf(0) } // 0 = Records, 1 = Hall of Fame, 2 = Vault
  val sections = listOf("Records", "Hall of Fame", "Vault")

  val majorsLeaders = remember(state.players) {
    state.players
      .filter { it.majorsWon > 0 || it.careerEarnings > 0L }
      .sortedWith(compareByDescending<Player> { it.majorsWon }.thenByDescending { it.careerEarnings })
      .take(10)
  }
  val careerSlamClub = remember(state.players) {
    state.players.filter { it.majorsWon >= 4 }.sortedByDescending { it.majorsWon }
  }
  val moneyLeaders = remember(state.players) {
    state.players.sortedByDescending { it.seasonEarnings }.take(8)
  }
  val nominees = remember(state.players, state.hofNomineeIds) {
    state.hofNomineeIds.mapNotNull { id -> state.players.firstOrNull { it.id == id } }
  }
  val inducted = remember(state.players, state.hallOfFameIds) {
    state.players
      .filter { it.hallOfFame || it.id in state.hallOfFameIds }
      .sortedWith(compareByDescending<Player> { it.majorsWon }.thenByDescending { it.careerEarnings })
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      SectionHeader(
        title = "Legacy & Archive",
        subtitle = "Record books, Hall of Fame & Save Vault",
        trailing = {
          Surface(
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("open_debug_drawer_btn")
              .clickable { onOpenDebugDrawer() },
            shape = RoundedCornerShape(999.dp),
            color = ChampagneWash,
            border = BorderStroke(1.dp, ChampionshipGold)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Icon(
                imageVector = Icons.Default.BugReport,
                contentDescription = "Open Commissioner Sandbox",
                tint = ChampionshipGold,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = "Sandbox",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = ChampionshipGold
              )
            }
          }
        }
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        sections.forEachIndexed { idx, label ->
          val active = selectedSection == idx
          val badgeCount = if (idx == 1 && nominees.isNotEmpty()) " (${nominees.size})" else ""
          Box(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(9.dp))
              .background(if (active) AugustaEmerald else Color.Transparent)
              .testTag("legacy_tab_${label.lowercase().replace(" ", "_")}")
              .clickable { selectedSection = idx },
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "$label$badgeCount",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
              ),
              color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1
            )
          }
        }
      }
    }

    when (selectedSection) {
      0 -> RecordsTab(
        majorsLeaders = majorsLeaders,
        careerSlamClub = careerSlamClub,
        moneyLeaders = moneyLeaders,
        seasonArchive = state.seasonArchive,
        seasonYear = state.seasonYear,
        onOpenPlayer = onOpenPlayer,
        contentPadding = contentPadding
      )
      1 -> HallOfFameTab(
        allPlayers = state.players,
        brands = state.brands,
        plaques = state.hallOfFamePlaques,
        nominees = nominees,
        inducted = inducted,
        careerLedger = state.teamCupCareerLedger,
        undefeatedLedger = state.teamCupUndefeatedLedger,
        peakStreakNotes = state.teamCupPeakStreakNotes,
        onOpenPlayer = onOpenPlayer,
        onVoteHallOfFame = onVoteHallOfFame,
        onReplayInduction = onReplayInduction,
        contentPadding = contentPadding
      )
      else -> SavesScreen(
        state = state,
        slots = slots,
        onSaveToSlot = onSaveToSlot,
        onLoadFromSlot = onLoadFromSlot,
        onDeleteSlot = onDeleteSlot,
        onOpenSetupWizard = onOpenSetupWizard,
        onExportJson = onExportJson,
        onImportJson = onImportJson,
        contentPadding = contentPadding
      )
    }
  }
}

@Composable
private fun RecordsTab(
  majorsLeaders: List<Player>,
  careerSlamClub: List<Player>,
  moneyLeaders: List<Player>,
  seasonArchive: List<SeasonSnapshot>,
  seasonYear: Int,
  onOpenPlayer: (String) -> Unit,
  contentPadding: PaddingValues
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 4.dp,
      bottom = contentPadding.calculateBottomPadding() + 24.dp
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Career Grand Slam Club
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ChampagneWash.copy(alpha = 0.7f),
        border = BorderStroke(1.2.dp, ChampionshipGold)
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(20.dp))
            Text(
              text = "Career Grand Slam Achievers (4+ Majors/Slams)",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface
            )
          }
          if (careerSlamClub.isEmpty()) {
            Text(
              text = "No player has captured 4+ Majors or Slams yet. Keep simulating seasons to crown immortals.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            careerSlamClub.forEach { p ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.surface)
                  .clickable { onOpenPlayer(p.id) }
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = p.name,
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "${p.majorsWon} TITLES • ${p.sport.label.uppercase()}",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                  ),
                  color = ChampionshipGold
                )
              }
            }
          }
        }
      }
    }

    // All-Time Major / Slam Leaders
    item {
      Text(
        text = "ALL-TIME MAJOR & GRAND SLAM LEADERS",
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold
        ),
        color = AugustaEmerald
      )
    }
    items(majorsLeaders, key = { "maj_${it.id}" }) { p ->
      RecordLeaderRow(
        player = p,
        metric = "${p.majorsWon} Majors",
        subMetric = "Career ${FinanceEngine.formatMoneyCompact(p.careerEarnings)}",
        onClick = { onOpenPlayer(p.id) }
      )
    }

    // Single-Season Money Leaders
    item {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "SEASON $seasonYear MONEY LEADERS",
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold
        ),
        color = WimbledonPurple
      )
    }
    items(moneyLeaders, key = { "mon_${it.id}" }) { p ->
      RecordLeaderRow(
        player = p,
        metric = FinanceEngine.formatMoneyCompact(p.seasonEarnings),
        subMetric = "${p.seasonWins} wins • ${p.seasonPoints} pts",
        onClick = { onOpenPlayer(p.id) }
      )
    }

    // Season History Archive
    item {
      Spacer(modifier = Modifier.height(4.dp))
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Text(
          text = "SEASON ARCHIVE (${seasonArchive.size})",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
    if (seasonArchive.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant
        ) {
          Text(
            text = "Completed seasons will be enshrined here after Week 44.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
          )
        }
      }
    } else {
      items(seasonArchive.reversed(), key = { "arch_${it.seasonYear}" }) { snap ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Season ${snap.seasonYear}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = "Rev ${FinanceEngine.formatMoneyCompact(snap.totalRevenue)}",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontFeatureSettings = "tnum"
                ),
                color = AugustaEmerald
              )
            }
            Text(
              text = "Golf: ${snap.golfChampion}  •  Tennis: ${snap.tennisChampion}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "Approval ${snap.endingApproval}% • Reach ${"%.1f".format(snap.broadcastReach)}M • Purses ${FinanceEngine.formatMoneyCompact(snap.totalPurses)}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HallOfFameTab(
  allPlayers: List<Player>,
  brands: List<SponsorBrand>,
  plaques: List<HallOfFamePlaque>,
  nominees: List<Player>,
  inducted: List<Player>,
  careerLedger: List<TeamCupPlayerCareer>,
  undefeatedLedger: List<TeamCupUndefeatedDuo>,
  peakStreakNotes: List<String>,
  onOpenPlayer: (String) -> Unit,
  onVoteHallOfFame: (String, Boolean) -> Unit,
  onReplayInduction: (String) -> Unit,
  contentPadding: PaddingValues
) {
  var hofMode by remember { mutableIntStateOf(0) } // 0 = Showcase Wing, 1 = Ballot, 2 = Team Cup HOF

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 4.dp,
      bottom = contentPadding.calculateBottomPadding() + 24.dp
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        listOf(
          Triple("Wing", if (plaques.isNotEmpty()) " (${plaques.size})" else "", "hof_mode_wing"),
          Triple("Ballot", if (nominees.isNotEmpty()) " (${nominees.size})" else "", "hof_mode_ballot"),
          Triple("Cup HOF", if (careerLedger.isNotEmpty()) " (${careerLedger.size})" else "", "hof_mode_teamcup")
        ).forEachIndexed { idx, (label, badge, tag) ->
          val active = hofMode == idx
          Box(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(if (active) ChampionshipGold else Color.Transparent)
              .testTag(tag)
              .clickable { hofMode = idx },
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "$label$badge",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
              ),
              color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1
            )
          }
        }
      }
    }

    if (hofMode == 0) {
      item {
        HallOfFameWingView(
          plaques = plaques,
          players = allPlayers,
          brands = brands,
          onOpenPlayer = onOpenPlayer,
          onReplayCeremony = onReplayInduction
        )
      }
      return@LazyColumn
    }

    if (hofMode == 2) {
      item {
        TeamCupHallOfFamePanel(
          players = allPlayers,
          careerLedger = careerLedger,
          undefeatedLedger = undefeatedLedger,
          peakStreakNotes = peakStreakNotes,
          onOpenPlayer = onOpenPlayer
        )
      }
      return@LazyColumn
    }

    item {
      Text(
        text = "COMMISSIONER BALLOT (${nominees.size} PENDING)",
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold
        ),
        color = ChampionshipGold
      )
    }

    if (nominees.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant
        ) {
          Text(
            text = "No active nominations. Retiring legends with 4+ Majors/Slams, 50+ weeks at World #1, or $35M+ career earnings appear here automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
          )
        }
      }
    } else {
      items(nominees, key = { "nom_${it.id}" }) { nominee ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.5.dp, ChampionshipGold)
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenPlayer(nominee.id) },
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = nominee.name,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "${nominee.sport.label} • ${nominee.majorsWon} Majors/Slams • ${nominee.weeksAtWorldNo1} wks #1",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Text(
                text = FinanceEngine.formatMoneyCompact(nominee.careerEarnings),
                style = MaterialTheme.typography.labelMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold
                ),
                color = ChampionshipGold
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = { onVoteHallOfFame(nominee.id, true) },
                colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("hof_induct_${nominee.id}")
              ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(5.dp))
                Text("Induct", fontWeight = FontWeight.Bold)
              }
              OutlinedButton(
                onClick = { onVoteHallOfFame(nominee.id, false) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("hof_defer_${nominee.id}")
              ) {
                Text("Defer Vote")
              }
            }
          }
        }
      }
    }

    item {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(2.dp))
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = WimbledonPurple, modifier = Modifier.size(18.dp))
        Text(
          text = "INDUCTED LEGENDS (${inducted.size})",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = WimbledonPurple
        )
      }
    }

    if (inducted.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant
        ) {
          Text(
            text = "The Hall of Fame Wing awaits its inaugural inductee.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
          )
        }
      }
    } else {
      items(inducted, key = { "hof_${it.id}" }) { legend ->
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenPlayer(legend.id) },
          shape = RoundedCornerShape(14.dp),
          color = if (legend.sport == SportType.GOLF) TelemetryMintSoft.copy(alpha = 0.55f) else WimbledonSoft.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f))
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Default.EmojiEvents,
              contentDescription = null,
              tint = ChampionshipGold,
              modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = legend.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = "${legend.sport.label} • ${legend.majorsWon} Majors • ${legend.weeksAtWorldNo1} wks #1",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Text(
              text = FinanceEngine.formatMoneyCompact(legend.careerEarnings),
              style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
              ),
              color = AugustaEmerald
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RecordLeaderRow(
  player: Player,
  metric: String,
  subMetric: String,
  onClick: () -> Unit
) {
  val icon = if (player.sport == SportType.GOLF) Icons.Default.GolfCourse else Icons.Default.SportsTennis
  val accent = if (player.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 56.dp)
      .clickable { onClick() },
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = player.name,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = subMetric,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Text(
        text = metric,
        style = MaterialTheme.typography.labelLarge.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum"
        ),
        color = accent
      )
    }
  }
}
