package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.FinanceEngine
import com.example.model.CharterRuling
import com.example.model.ClubCharterDemand
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.GolfSetupSpec
import com.example.model.Player
import com.example.model.SportType
import com.example.model.TennisSetupSpec
import com.example.model.TourDivision
import com.example.model.Tournament
import com.example.model.Venue
import com.example.ui.components.ClubCharterSetupDesk
import com.example.ui.components.ExpansionEventDialog
import com.example.ui.components.MajorGoldTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.SurfacePill
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.BurnishedAmber
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMint
import com.example.ui.theme.WimbledonPurple

@Composable
fun TourScreen(
  state: GameState,
  onOpenTournament: (String) -> Unit,
  onOpenPlayer: (String) -> Unit,
  onIncreasePurse: (String, Long) -> Unit = { _, _ -> },
  onUpgradeVenueCondition: (String) -> Unit = {},
  onResolveCharter: (String, CharterRuling) -> Unit = { _, _ -> },
  onApplyGolfSetup: (String, GolfSetupSpec) -> Unit = { _, _ -> },
  onApplyTennisSetup: (String, TennisSetupSpec) -> Unit = { _, _ -> },
  onShiftTournamentWeek: (String, Int) -> Unit = { _, _ -> },
  onAddExpansionEvent: (
    name: String,
    sport: SportType,
    division: TourDivision,
    tier: EventTier,
    venueId: String,
    week: Int,
    purse: Long
  ) -> Boolean = { _, _, _, _, _, _, _ -> false },
  contentPadding: PaddingValues = PaddingValues(0.dp)
) {
  var subMode by remember { mutableIntStateOf(0) } // 0 = Calendar & Venues, 1 = Roster & Rankings
  var calendarFilter by remember { mutableStateOf("ALL") } // ALL, GOLF, TENNIS, MAJORS
  var rankSport by remember { mutableStateOf(SportType.GOLF) }
  var rankDivision by remember { mutableStateOf(TourDivision.COMBINED) } // COMBINED acts as All
  var searchQuery by remember { mutableStateOf("") }
  var showExpansionDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 24.dp
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      SectionHeader(
        title = if (subMode == 0) "Schedule & Venues" else "Roster & World Rankings",
        subtitle = if (subMode == 0) {
          "Season ${state.seasonYear} • ${state.tournaments.size} events across 44 weeks"
        } else {
          "Filter by sport & division • Tap any pro for full dossier"
        },
        trailing = if (subMode == 0) {
          {
            Button(
              onClick = { showExpansionDialog = true },
              modifier = Modifier
                .height(48.dp)
                .testTag("open_expansion_event_button"),
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = Color.White),
              contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Expand", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
          }
        } else null
      )
    }

    item {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf("Calendar", "Rankings").forEachIndexed { idx, label ->
          SegmentedButton(
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
            onClick = { subMode = idx },
            selected = subMode == idx,
            modifier = Modifier
              .height(48.dp)
              .testTag("tour_tab_$label")
          ) {
            Text(label)
          }
        }
      }
    }

    if (subMode == 0) {
      // CALENDAR & VENUES VIEW (44-week Schedule grouped by Quarters)
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf("ALL" to "All Events", "GOLF" to "Golf", "TENNIS" to "Tennis", "MAJORS" to "Majors & Slams").forEach { (key, label) ->
            FilterChip(
              selected = calendarFilter == key,
              onClick = { calendarFilter = key },
              label = { Text(label) },
              modifier = Modifier.testTag("cal_filter_${key.lowercase()}")
            )
          }
        }
      }

      val filtered = state.tournaments.filter { t ->
        when (calendarFilter) {
          "GOLF" -> t.sport == SportType.GOLF
          "TENNIS" -> t.sport == SportType.TENNIS
          "MAJORS" -> t.tier == EventTier.MAJOR_SLAM || t.tier == EventTier.TEAM_CUP
          else -> true
        }
      }.sortedBy { it.week }

      val quarters = listOf(
        Triple("Q1 • Weeks 1–11", 1..11, "Opening Swing"),
        Triple("Q2 • Weeks 12–22", 12..22, "Masters & Clay Season"),
        Triple("Q3 • Weeks 23–33", 23..33, "Grass & Links Swing"),
        Triple("Q4 • Weeks 34–44", 34..44, "Slam Finale & Cups")
      )

      quarters.forEach { (qTitle, weekRange, qSubtitle) ->
        val eventsInQuarter = filtered.filter { it.week in weekRange }
        if (eventsInQuarter.isNotEmpty()) {
          item(key = "header_$qTitle") {
            QuarterHeader(title = qTitle, subtitle = qSubtitle, count = eventsInQuarter.size)
          }
          val collidingWeeks = com.example.engine.BroadcastCrossoverEngine
            .detectWindowCollisions(state, applyPenalty = false).second.map { it.week }.toSet()
          items(eventsInQuarter, key = { it.id }) { t ->
            TourCalendarRow(
              tournament = t,
              venue = state.venueById(t.venueId),
              charterDemand = state.pendingClubCharters.firstOrNull { it.tournamentId == t.id },
              isCurrentWeek = t.week == state.currentWeek,
              isWindowCollision = t.tier == EventTier.MAJOR_SLAM && t.week in collidingWeeks,
              onClick = { onOpenTournament(t.id) },
              onIncreasePurse = { onIncreasePurse(t.id, t.purse + 500_000L) },
              onUpgradeTurf = { onUpgradeVenueCondition(t.id) },
              onShiftWeek = { onShiftTournamentWeek(t.id, 1) },
              onResolveCharter = onResolveCharter,
              onApplyGolfSetup = onApplyGolfSetup,
              onApplyTennisSetup = onApplyTennisSetup
            )
          }
        }
      }
    } else {
      // ROSTER & RANKINGS VIEW
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            SportType.entries.forEach { s ->
              FilterChip(
                selected = rankSport == s,
                onClick = { rankSport = s },
                label = { Text(s.label) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = if (s == SportType.GOLF) AugustaEmerald else WimbledonPurple,
                  selectedLabelColor = Color.White
                ),
                modifier = Modifier.testTag("rank_sport_${s.name.lowercase()}")
              )
            }
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(
              TourDivision.COMBINED to "All Divisions",
              TourDivision.MENS to "Men's",
              TourDivision.WOMENS to "Women's"
            ).forEach { (div, label) ->
              FilterChip(
                selected = rankDivision == div,
                onClick = { rankDivision = div },
                label = { Text(label) },
                modifier = Modifier.testTag("rank_div_${div.name.lowercase()}")
              )
            }
          }
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search player, country, or archetype") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("rankings_search_input")
          )
        }
      }

      val q = searchQuery.trim()
      val baseList = if (rankSport == SportType.TENNIS) state.tennisRanking else state.golfRanking
      val filteredPros = baseList.filter { p ->
        !p.retired &&
          (rankDivision == TourDivision.COMBINED || p.division == rankDivision) &&
          (q.isEmpty() ||
            p.name.contains(q, ignoreCase = true) ||
            p.countryCode.contains(q, ignoreCase = true) ||
            p.archetype.contains(q, ignoreCase = true))
      }

      if (filteredPros.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
          ) {
            Text(
              "No players match \"$searchQuery\".",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp)
            )
          }
        }
      } else {
        item {
          WorldRankingsStickyTable(
            players = filteredPros,
            sport = rankSport,
            onPlayerClick = onOpenPlayer
          )
        }
      }
    }
  }

  if (showExpansionDialog) {
    ExpansionEventDialog(
      state = state,
      onCreateEvent = onAddExpansionEvent,
      onDismiss = { showExpansionDialog = false }
    )
  }
}

@Composable
private fun QuarterHeader(title: String, subtitle: String, count: Int) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column {
      Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelLarge.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold
        ),
        color = AugustaEmerald
      )
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(999.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
      Text(
        "$count event${if (count == 1) "" else "s"}",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun TourCalendarRow(
  tournament: Tournament,
  venue: Venue?,
  charterDemand: ClubCharterDemand?,
  isCurrentWeek: Boolean,
  isWindowCollision: Boolean,
  onClick: () -> Unit,
  onIncreasePurse: () -> Unit,
  onUpgradeTurf: () -> Unit,
  onShiftWeek: () -> Unit,
  onResolveCharter: (String, CharterRuling) -> Unit,
  onApplyGolfSetup: (String, GolfSetupSpec) -> Unit,
  onApplyTennisSetup: (String, TennisSetupSpec) -> Unit
) {
  val isMajor = tournament.tier == EventTier.MAJOR_SLAM
  val borderColor = when {
    isCurrentWeek -> ChampionshipGold
    isMajor && tournament.sport == SportType.GOLF -> ChampionshipGold.copy(alpha = 0.85f)
    isMajor && tournament.sport == SportType.TENNIS -> WimbledonPurple.copy(alpha = 0.85f)
    else -> MaterialTheme.colorScheme.outlineVariant
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("event_row_${tournament.week}")
      .clickable { onClick() },
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(width = if (isCurrentWeek || isMajor) 1.75.dp else 1.dp, color = borderColor)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .width(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
              when {
                isCurrentWeek -> ChampionshipGold
                isMajor && tournament.sport == SportType.TENNIS -> WimbledonPurple
                isMajor -> AugustaEmerald
                else -> MaterialTheme.colorScheme.surfaceVariant
              }
            )
            .padding(vertical = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              "WK",
              style = MaterialTheme.typography.labelSmall,
              color = if (isCurrentWeek || isMajor) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              tournament.week.toString(),
              style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Bold
              ),
              color = if (isCurrentWeek || isMajor) Color.White else MaterialTheme.colorScheme.onSurface
            )
          }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            SportBadge(tournament.sport)
            if (isMajor || tournament.tier == EventTier.TEAM_CUP) {
              MajorGoldTag(if (isMajor) (if (tournament.sport == SportType.GOLF) "MAJOR" else "SLAM") else "TEAM CUP")
            }
            if (tournament.sport == SportType.TENNIS) {
              SurfacePill(tournament.tennisSurface)
            }
            if (isWindowCollision) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(AlertCrimson)
                  .padding(horizontal = 5.dp, vertical = 2.dp)
              ) {
                Text(
                  "COLLISION",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                  color = Color.White
                )
              }
            }
          }
          Text(
            tournament.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            "${venue?.name ?: "TBD"} • Cond ${venue?.conditionScore ?: 0} • ${tournament.division.label}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          if (tournament.status == EventStatus.COMPLETE && tournament.championName != null) {
            Text(
              "Champion: ${tournament.championName}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = AugustaEmerald
            )
          }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
          StatusPill(tournament.status)
          Text(
            FinanceEngine.formatMoneyCompact(tournament.purse),
            style = MaterialTheme.typography.labelMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              fontFeatureSettings = "tnum",
              fontWeight = FontWeight.Bold
            ),
            color = ChampionshipGold
          )
        }
      }

      if (tournament.status == EventStatus.UPCOMING) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = onIncreasePurse,
            enabled = tournament.purse < 12_000_000L,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("cal_purse_${tournament.id}"),
            shape = RoundedCornerShape(8.dp)
          ) {
            Icon(Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("+$500K Purse", style = MaterialTheme.typography.labelSmall, maxLines = 1)
          }
          OutlinedButton(
            onClick = onUpgradeTurf,
            enabled = (venue?.turfLevel ?: 5) < 5,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("cal_turf_${tournament.id}"),
            shape = RoundedCornerShape(8.dp)
          ) {
            Icon(Icons.Default.Grass, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              if ((venue?.turfLevel ?: 5) >= 5) "Turf Max" else "Upgrade Venue",
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1
            )
          }
        }
        if (isWindowCollision) {
          OutlinedButton(
            onClick = onShiftWeek,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("cal_shift_${tournament.id}"),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, AlertCrimson)
          ) {
            Text(
              "Resolve Collision: Shift Week (+1)",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = AlertCrimson
            )
          }
        }
        ClubCharterSetupDesk(
          tournament = tournament,
          venue = venue,
          charterDemand = charterDemand,
          onResolveCharter = onResolveCharter,
          onApplyGolfSetup = onApplyGolfSetup,
          onApplyTennisSetup = onApplyTennisSetup
        )
      }
    }
  }
}

@Composable
private fun WorldRankingsStickyTable(
  players: List<Player>,
  sport: SportType,
  onPlayerClick: (String) -> Unit
) {
  val accent = if (sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
  val hScroll = rememberScrollState()

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "${sport.label.uppercase()} WORLD RANKINGS (${players.size})",
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold
        ),
        color = accent
      )
      Text(
        text = "Player pinned • Swipe stats",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("world_rankings_sticky_table"),
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header row: sticky rank + player on left, horizontally scrollable metric headers on right
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(accent),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            modifier = Modifier
              .padding(start = 10.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            RankHeaderCell("#", 38.dp, TextAlign.Start)
            RankHeaderCell("PLAYER", 126.dp, TextAlign.Start)
          }
          Box(
            modifier = Modifier
              .width(1.dp)
              .height(22.dp)
              .background(Color.White.copy(alpha = 0.25f))
          )
          Row(
            modifier = Modifier
              .weight(1f)
              .horizontalScroll(hScroll)
              .padding(start = 8.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            RankHeaderCell("PTS", 56.dp, TextAlign.End)
            RankHeaderCell("EARNINGS", 74.dp, TextAlign.End)
            RankHeaderCell("MAJ", 38.dp, TextAlign.Center)
            RankHeaderCell("MORALE", 78.dp, TextAlign.Center)
            RankHeaderCell("RIVAL", 62.dp, TextAlign.Center)
            RankHeaderCell("OVR", 40.dp, TextAlign.Center)
            RankHeaderCell("WINS", 40.dp, TextAlign.Center)
            RankHeaderCell("AGE", 36.dp, TextAlign.Center)
          }
        }

        players.forEachIndexed { idx, player ->
          val displayRank = idx + 1
          val delta = player.rankDelta
          val rivalColor = when {
            player.rivalTourTemptation >= 55 -> AlertCrimson
            player.rivalTourTemptation >= 32 -> BurnishedAmber
            else -> TelemetryMint
          }
          val rowBg = when {
            displayRank == 1 -> ChampionshipGold.copy(alpha = 0.10f)
            idx % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
            else -> MaterialTheme.colorScheme.surface
          }

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(rowBg)
              .clickable { onPlayerClick(player.id) }
              .testTag("ranking_player_${player.id}")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              // Sticky Left Rank + Player Name column
              Row(
                modifier = Modifier
                  .background(rowBg)
                  .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(
                  modifier = Modifier.width(38.dp),
                  horizontalAlignment = Alignment.Start
                ) {
                  Text(
                    text = "$displayRank",
                    style = MaterialTheme.typography.labelLarge.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontFeatureSettings = "tnum",
                      fontWeight = FontWeight.Bold
                    ),
                    color = if (displayRank <= 3) ChampionshipGold else MaterialTheme.colorScheme.onSurface
                  )
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    when {
                      delta > 0 -> {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Moved up", tint = TelemetryMint, modifier = Modifier.size(10.dp))
                        Text("$delta", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = JetBrainsMonoFamily), color = TelemetryMint)
                      }
                      delta < 0 -> {
                        Icon(Icons.Default.ArrowDownward, contentDescription = "Moved down", tint = AlertCrimson, modifier = Modifier.size(10.dp))
                        Text("${-delta}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = JetBrainsMonoFamily), color = AlertCrimson)
                      }
                      else -> {
                        Icon(Icons.Default.Remove, contentDescription = "No change", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(10.dp))
                      }
                    }
                  }
                }
                Column(modifier = Modifier.width(126.dp)) {
                  Text(
                    text = player.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${player.countryCode} • ${player.division.label}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              Box(
                modifier = Modifier
                  .width(1.dp)
                  .height(30.dp)
                  .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
              )

              // Horizontally scrollable metrics pane sharing hScroll state
              Row(
                modifier = Modifier
                  .weight(1f)
                  .horizontalScroll(hScroll)
                  .padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "${player.seasonPoints}",
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                  ),
                  color = accent,
                  textAlign = TextAlign.End,
                  modifier = Modifier.width(56.dp)
                )
                Text(
                  text = FinanceEngine.formatMoneyCompact(player.seasonEarnings),
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum"
                  ),
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.End,
                  modifier = Modifier.width(74.dp)
                )
                Box(modifier = Modifier.width(38.dp), contentAlignment = Alignment.Center) {
                  if (player.majorsWon > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                      Icon(Icons.Default.EmojiEvents, contentDescription = "Majors won", tint = ChampionshipGold, modifier = Modifier.size(11.dp))
                      Text(
                        "${player.majorsWon}",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontFamily = JetBrainsMonoFamily,
                          fontWeight = FontWeight.Bold
                        ),
                        color = ChampionshipGold
                      )
                    }
                  } else {
                    Text("—", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
                Row(
                  modifier = Modifier
                    .width(78.dp)
                    .padding(horizontal = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .height(6.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .background(MaterialTheme.colorScheme.surfaceVariant)
                  ) {
                    Box(
                      modifier = Modifier
                        .fillMaxWidth((player.morale / 100f).coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (player.morale >= 70) TelemetryMint else if (player.morale >= 50) BurnishedAmber else AlertCrimson)
                    )
                  }
                  Text(
                    "${player.morale}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Box(modifier = Modifier.width(62.dp), contentAlignment = Alignment.Center) {
                  Row(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(rivalColor.copy(alpha = 0.14f))
                      .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                  ) {
                    if (player.rivalTourTemptation >= 45) {
                      Icon(Icons.Default.Warning, contentDescription = "Poaching risk", tint = rivalColor, modifier = Modifier.size(10.dp))
                    }
                    Text(
                      "${player.rivalTourTemptation}%",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                      ),
                      color = rivalColor
                    )
                  }
                }
                Text(
                  text = "${player.overallRating}",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                  ),
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.width(40.dp)
                )
                Text(
                  text = "${player.seasonWins}",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.width(40.dp)
                )
                Text(
                  text = "${player.age}",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.width(36.dp)
                )
              }
            }
            if (idx < players.lastIndex) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RankHeaderCell(text: String, width: Dp, align: TextAlign) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall.copy(
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 10.sp
    ),
    color = Color.White,
    textAlign = align,
    modifier = Modifier.width(width),
    maxLines = 1
  )
}
