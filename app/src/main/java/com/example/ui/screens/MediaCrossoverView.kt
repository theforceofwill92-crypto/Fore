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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.engine.BroadcastCrossoverEngine
import com.example.engine.FinanceEngine
import com.example.engine.RankingsEconomyEngine
import com.example.engine.WindowCollision
import com.example.model.BroadcastBidOffer
import com.example.model.BroadcastDistribution
import com.example.model.BroadcastRegion
import com.example.model.CrossoverExhibition
import com.example.model.CrossoverFormat
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.Player
import com.example.model.RegionalMediaDeal
import com.example.model.SportType
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AugustaDeep
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.BurnishedAmber
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMint
import com.example.ui.theme.WimbledonPurple

@Composable
fun MediaCrossoverView(
  state: GameState,
  onAcceptMediaBid: (String) -> Unit,
  onRefreshAuctions: () -> Unit,
  onShiftTournamentWeek: (String, Int) -> Unit,
  onScheduleCrossover: (Int, CrossoverFormat, List<String>, List<String>) -> Boolean,
  onSimulateCrossover: (String) -> Unit,
  contentPadding: PaddingValues = PaddingValues(0.dp)
) {
  val collisions = remember(state.tournaments) {
    BroadcastCrossoverEngine.detectWindowCollisions(state, applyPenalty = false).second
  }
  val totalAnnualRights = state.mediaDeals.values.sumOf { it.annualRightsFee }
  val avgPopMult = RankingsEconomyEngine.regionalPopularityMultiplier(state)
  val totalReachBonus = state.mediaDeals.values.sumOf { it.ratingReachBonus }

  val topGolfers = remember(state.players) { state.golfRanking.filter { !it.retired }.take(8) }
  val topTennis = remember(state.players) { state.tennisRanking.filter { !it.retired }.take(8) }
  val majorWeeks = remember(state.tournaments) {
    state.tournaments.filter { it.tier == EventTier.MAJOR_SLAM && it.status != EventStatus.COMPLETE }
      .map { it.week }.toSet()
  }
  val openNonMajorWeeks = remember(state.currentWeek, majorWeeks, state.scheduledCrossovers) {
    val bookedWeeks = state.scheduledCrossovers.filter { it.status == "SCHEDULED" }.map { it.week }.toSet()
    (state.currentWeek..state.maxWeeks).filter { it !in majorWeeks && it !in bookedWeeks }.take(12)
  }

  var selectedFormat by remember { mutableStateOf(CrossoverFormat.ONE_CLUB_VS_SERVE_SPEED) }
  var selectedWeek by remember(openNonMajorWeeks) {
    mutableIntStateOf(openNonMajorWeeks.firstOrNull() ?: state.currentWeek)
  }
  var golferPickerIdx by remember { mutableIntStateOf(0) }
  var tennisPickerIdx by remember { mutableIntStateOf(0) }
  val draftedPairs = remember(topGolfers, topTennis) {
    mutableStateListOf<Pair<String, String>>().apply {
      if (topGolfers.size >= 2 && topTennis.size >= 2) {
        add(topGolfers[0].id to topTennis[0].id)
        add(topGolfers[1].id to topTennis[1].id)
      }
    }
  }
  val playerById = remember(state.players) { state.players.associateBy { it.id } }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 28.dp
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // HERO STUDIO STRIP
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.horizontalGradient(listOf(AugustaDeep, WimbledonPurple.copy(alpha = 0.92f)))
            )
            .padding(16.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.LiveTv, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(22.dp))
                Column {
                  Text(
                    "GLOBAL MEDIA & CROSSOVERS",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontWeight = FontWeight.Bold
                    ),
                    color = ChampagneWash
                  )
                  Text(
                    "Rights Auctions • Collision Guard • Prime-Time Duos",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f)
                  )
                }
              }
              if (collisions.isNotEmpty()) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(AlertCrimson)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                  Text(
                    "${collisions.size} CLASH",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                  )
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              StudioKpi("ANNUAL RIGHTS", "${FinanceEngine.formatMoneyCompact(totalAnnualRights)}/yr", ChampionshipGold)
              StudioKpi("POP MULT", "%.2fx".format(avgPopMult), TelemetryMint)
              StudioKpi("REACH BONUS", "${if (totalReachBonus >= 0) "+" else ""}$totalReachBonus", Color.White)
              StudioKpi("COLLISIONS", "${state.windowCollisionCount}", if (state.windowCollisionCount > 0) BurnishedAmber else TelemetryMint)
            }
          }
        }
      }
    }

    // TOP PANEL: REGIONAL BROADCAST RIGHTS & AUCTIONS
    item {
      SectionHeader(
        title = "Global Broadcast Windows",
        subtitle = "Free-to-Air maximizes reach • Paywall Streaming pays +35–50% fee",
        trailing = {
          OutlinedButton(
            onClick = onRefreshAuctions,
            modifier = Modifier
              .height(48.dp)
              .testTag("check_media_auctions_button"),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ChampionshipGold)
          ) {
            Text(
              "Auctions",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = ChampionshipGold
            )
          }
        }
      )
    }

    items(BroadcastRegion.entries, key = { it.name }) { region ->
      val deal = state.mediaDealFor(region)
      val regionBids = state.pendingMediaBids.filter { it.region == region }
      RegionalMediaCard(
        region = region,
        deal = deal,
        pendingBids = regionBids,
        onAcceptBid = onAcceptMediaBid
      )
    }

    // MIDDLE PANEL: WINDOW COLLISION DETECTOR
    item {
      SectionHeader(
        title = "Window Collision Detector",
        subtitle = "Flags overlapping Golf Major & Tennis Slam weeks (-12 rating hit)"
      )
    }

    if (collisions.isEmpty()) {
      item {
        val nextMajors = state.tournaments
          .filter { it.tier == EventTier.MAJOR_SLAM && it.status != EventStatus.COMPLETE }
          .sortedBy { it.week }
          .take(4)
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("collision_clear_card"),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, TelemetryMint.copy(alpha = 0.45f))
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TelemetryMint, modifier = Modifier.size(22.dp))
              Column {
                Text("Zero Major/Slam Collisions", style = MaterialTheme.typography.titleSmall)
                Text(
                  "All Golf Majors & Tennis Slams occupy protected broadcast windows.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            if (nextMajors.isNotEmpty()) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                nextMajors.forEach { ev ->
                  val tint = if (ev.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .background(tint.copy(alpha = 0.10f))
                      .padding(horizontal = 9.dp, vertical = 5.dp)
                  ) {
                    Text(
                      "W${ev.week} • ${ev.name}",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = tint,
                      maxLines = 1
                    )
                  }
                }
              }
            }
          }
        }
      }
    } else {
      items(collisions, key = { "col_${it.week}_${it.golfMajor.id}_${it.tennisSlam.id}" }) { col ->
        WindowCollisionCard(
          collision = col,
          onShiftEvent = { tid -> onShiftTournamentWeek(tid, 1) }
        )
      }
    }

    // BOTTOM PANEL: DUAL-SPORT CROSSOVER BUILDER
    item {
      SectionHeader(
        title = "Dual-Sport Crossover Builder",
        subtitle = "Pair 2–4 Golf & Tennis stars • Zero purse drain • +6 pop & -8 rival risk"
      )
    }

    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.25.dp, ChampionshipGold.copy(alpha = 0.65f))
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "EXHIBITION FORMAT",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            CrossoverFormat.entries.forEach { fmt ->
              FilterChip(
                selected = selectedFormat == fmt,
                onClick = { selectedFormat = fmt },
                label = { Text(fmt.shortLabel, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ChampionshipGold,
                  selectedLabelColor = Color.White
                ),
                modifier = Modifier.testTag("crossover_format_${fmt.name.lowercase()}")
              )
            }
          }
          Text(
            selectedFormat.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Text(
            "OPEN / NON-MAJOR WEEK",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            openNonMajorWeeks.forEach { wk ->
              FilterChip(
                selected = selectedWeek == wk,
                onClick = { selectedWeek = wk },
                label = { Text("Wk $wk", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily)) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = AugustaEmerald,
                  selectedLabelColor = Color.White
                ),
                modifier = Modifier.testTag("crossover_week_$wk")
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

          Text(
            "LINEUP (${draftedPairs.size}/4 DUOS)",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          draftedPairs.forEachIndexed { idx, (gId, tId) ->
            val g = playerById[gId]
            val t = playerById[tId]
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  "Duo #${idx + 1}: ${g?.name ?: "Golfer"} × ${t?.name ?: "Tennis Pro"}",
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  "Golf PWR ${g?.golfRatings?.drivingDistance ?: 0} • Tennis SRV ${t?.tennisRatings?.serve ?: 0}",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              if (draftedPairs.size > 2) {
                IconButton(onClick = { draftedPairs.removeAt(idx) }) {
                  Icon(Icons.Default.Close, contentDescription = "Remove pairing", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                }
              }
            }
          }

          // Quick Add Duo Row
          if (draftedPairs.size < 4 && topGolfers.isNotEmpty() && topTennis.isNotEmpty()) {
            val pickG = topGolfers[golferPickerIdx % topGolfers.size]
            val pickT = topTennis[tennisPickerIdx % topTennis.size]
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedButton(
                onClick = { golferPickerIdx = (golferPickerIdx + 1) % topGolfers.size },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
              ) {
                Text(pickG.name.substringAfterLast(" "), maxLines = 1, style = MaterialTheme.typography.labelSmall)
              }
              OutlinedButton(
                onClick = { tennisPickerIdx = (tennisPickerIdx + 1) % topTennis.size },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
              ) {
                Text(pickT.name.substringAfterLast(" "), maxLines = 1, style = MaterialTheme.typography.labelSmall)
              }
              OutlinedButton(
                onClick = {
                  val usedG = draftedPairs.map { it.first }.toSet()
                  val usedT = draftedPairs.map { it.second }.toSet()
                  val candG = if (pickG.id !in usedG) pickG else topGolfers.firstOrNull { it.id !in usedG }
                  val candT = if (pickT.id !in usedT) pickT else topTennis.firstOrNull { it.id !in usedT }
                  if (candG != null && candT != null) {
                    draftedPairs.add(candG.id to candT.id)
                  }
                },
                modifier = Modifier.height(48.dp).testTag("add_crossover_pair_button"),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, AugustaEmerald)
              ) {
                Icon(Icons.Default.Add, contentDescription = "Add duo", tint = AugustaEmerald, modifier = Modifier.size(16.dp))
                Text("Duo", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AugustaEmerald)
              }
            }
          }

          Button(
            onClick = {
              val ok = onScheduleCrossover(
                selectedWeek,
                selectedFormat,
                draftedPairs.map { it.first },
                draftedPairs.map { it.second }
              )
              if (ok && openNonMajorWeeks.size > 1) {
                selectedWeek = openNonMajorWeeks.firstOrNull { it != selectedWeek } ?: selectedWeek
              }
            },
            enabled = draftedPairs.size in 2..4 && openNonMajorWeeks.isNotEmpty(),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("schedule_crossover_button"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = WimbledonPurple, contentColor = Color.White)
          ) {
            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Book Made-for-TV Night (Wk $selectedWeek)", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }

    // SCHEDULED & COMPLETED CROSSOVERS
    if (state.scheduledCrossovers.isNotEmpty()) {
      item {
        SectionHeader(
          title = "Crossover Exhibitions",
          subtitle = "${state.scheduledCrossovers.size} prime-time special(s)"
        )
      }
      items(state.scheduledCrossovers, key = { it.id }) { ex ->
        CrossoverExhibitionCard(
          exhibition = ex,
          playerById = playerById,
          onSimulate = { onSimulateCrossover(ex.id) }
        )
      }
    }
  }
}

@Composable
private fun StudioKpi(label: String, value: String, color: Color) {
  Column {
    Text(
      label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
      color = Color.White.copy(alpha = 0.65f)
    )
    Text(
      value,
      style = MaterialTheme.typography.labelLarge.copy(
        fontFamily = JetBrainsMonoFamily,
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.Bold
      ),
      color = color
    )
  }
}

@Composable
private fun RegionalMediaCard(
  region: BroadcastRegion,
  deal: RegionalMediaDeal?,
  pendingBids: List<BroadcastBidOffer>,
  onAcceptBid: (String) -> Unit
) {
  val hasAuction = pendingBids.isNotEmpty()
  val distTint = when (deal?.distribution) {
    BroadcastDistribution.FREE_TO_AIR -> TelemetryMint
    BroadcastDistribution.PAYWALL_STREAMING -> WimbledonPurple
    BroadcastDistribution.HYBRID_CABLE -> ChampionshipGold
    null -> AlertCrimson
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("media_region_${region.name.lowercase()}"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(if (hasAuction) 1.5.dp else 1.dp, if (hasAuction) ChampionshipGold else MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.Public, contentDescription = null, tint = distTint, modifier = Modifier.size(20.dp))
          Column {
            Text(region.label, style = MaterialTheme.typography.titleMedium)
            Text(
              deal?.networkName ?: "Rights Expiring — Auction Open",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        if (deal != null) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(distTint.copy(alpha = 0.14f))
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Text(
              "${deal.distribution.shortLabel} • ${deal.yearsRemaining}y",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
              ),
              color = distTint
            )
          }
        }
      }

      if (deal != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            "${FinanceEngine.formatMoneyCompact(deal.annualRightsFee)}/yr",
            style = MaterialTheme.typography.titleSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = AugustaEmerald
          )
          Text(
            "Pop ${"%.2fx".format(deal.popularityMultiplier)} • Reach ${if (deal.ratingReachBonus >= 0) "+" else ""}${deal.ratingReachBonus} • Clubs ${if (deal.clubTraditionalistDelta >= 0) "+" else ""}${deal.clubTraditionalistDelta}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      if (hasAuction) {
        HorizontalDivider(color = ChampionshipGold.copy(alpha = 0.45f))
        Text(
          "OPEN RIGHTS AUCTION (${pendingBids.size} COMPETING OFFERS)",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = ChampionshipGold
        )
        pendingBids.forEach { bid ->
          val bidTint = when (bid.distribution) {
            BroadcastDistribution.FREE_TO_AIR -> TelemetryMint
            BroadcastDistribution.HYBRID_CABLE -> ChampionshipGold
            BroadcastDistribution.PAYWALL_STREAMING -> WimbledonPurple
          }
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = bidTint.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, bidTint.copy(alpha = 0.45f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  "${bid.networkName} (${bid.distribution.label})",
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  "${FinanceEngine.formatMoneyCompact(bid.annualRightsFee)}/yr • ${bid.years} yrs • Pop ${"%.2fx".format(bid.popularityMultiplier)} • Reach ${if (bid.ratingReachBonus >= 0) "+" else ""}${bid.ratingReachBonus} • Clubs ${if (bid.clubTraditionalistDelta >= 0) "+" else ""}${bid.clubTraditionalistDelta}",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Button(
                onClick = { onAcceptBid(bid.id) },
                modifier = Modifier
                  .height(48.dp)
                  .testTag("accept_media_bid_${bid.id}"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = bidTint, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 10.dp)
              ) {
                Text("Sign", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WindowCollisionCard(
  collision: WindowCollision,
  onShiftEvent: (String) -> Unit
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("collision_card_w${collision.week}"),
    shape = RoundedCornerShape(14.dp),
    color = AlertCrimson.copy(alpha = 0.08f),
    border = BorderStroke(1.5.dp, AlertCrimson.copy(alpha = 0.7f))
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Warning, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(20.dp))
        Column {
          Text(
            "MAJOR / SLAM COLLISION — WEEK ${collision.week}",
            style = MaterialTheme.typography.labelMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = AlertCrimson
          )
          Text(
            "-12 rating cannibalization • -6 sponsor satisfaction until separated",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onShiftEvent(collision.golfMajor.id) },
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("shift_event_${collision.golfMajor.id}"),
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, AugustaEmerald)
        ) {
          Text(
            "Shift Golf +1 Wk",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = AugustaEmerald,
            maxLines = 1
          )
        }
        OutlinedButton(
          onClick = { onShiftEvent(collision.tennisSlam.id) },
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("shift_event_${collision.tennisSlam.id}"),
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, WimbledonPurple)
        ) {
          Text(
            "Shift Tennis +1 Wk",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = WimbledonPurple,
            maxLines = 1
          )
        }
      }
    }
  }
}

@Composable
private fun CrossoverExhibitionCard(
  exhibition: CrossoverExhibition,
  playerById: Map<String, Player>,
  onSimulate: () -> Unit
) {
  val completed = exhibition.status == "COMPLETED"
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("crossover_card_${exhibition.id}"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, if (completed) TelemetryMint.copy(alpha = 0.6f) else ChampionshipGold)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(exhibition.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(
            "Wk ${exhibition.week} • ${exhibition.format.label}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        if (completed) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Default.Tv, contentDescription = null, tint = TelemetryMint, modifier = Modifier.size(14.dp))
            Text(
              "${exhibition.tvRatingGenerated}M TV",
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
              color = TelemetryMint
            )
          }
        }
      }

      val ordered = exhibition.pairings.mapIndexed { idx, p -> idx to p }
        .sortedByDescending { it.second.exhibitionScore }
      ordered.forEachIndexed { rank, (origIdx, pair) ->
        val isWin = completed && exhibition.winningPairIndex == origIdx
        val gName = playerById[pair.golferId]?.name ?: pair.golferId
        val tName = playerById[pair.tennisPlayerId]?.name ?: pair.tennisPlayerId
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isWin) ChampionshipGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            if (isWin) {
              Icon(Icons.Default.EmojiEvents, contentDescription = "Winner", tint = ChampionshipGold, modifier = Modifier.size(15.dp))
            } else {
              Text("#${rank + 1}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              "$gName × $tName",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (isWin) FontWeight.Bold else FontWeight.Medium),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          Text(
            if (completed) "${pair.exhibitionScore} pts" else "Chem ${pair.chemistry}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
            color = if (isWin) ChampionshipGold else MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      if (completed) {
        Text(
          "Charity Raised: ${FinanceEngine.formatMoneyCompact(exhibition.charityRaised)} • Stars +6 pop / -8 rival risk • +3 momentum",
          style = MaterialTheme.typography.labelSmall,
          color = TelemetryMint
        )
      } else {
        Button(
          onClick = onSimulate,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("sim_crossover_${exhibition.id}"),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = Color.White)
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Simulate Made-for-TV Night", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}
