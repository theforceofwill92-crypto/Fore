package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tv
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.FinanceEngine
import com.example.engine.RankingsEconomyEngine
import com.example.model.CharterStatus
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.NewsCategory
import com.example.model.NewsItem
import com.example.model.Player
import com.example.model.SportType
import com.example.model.Tournament
import com.example.ui.components.ApprovalArcGauge
import com.example.ui.components.KpiTelemetryCard
import com.example.ui.components.MajorGoldTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.SparklineChart
import com.example.ui.components.SportBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.SurfacePill
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AugustaDeep
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.BurnishedAmber
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMint
import com.example.ui.theme.WimbledonPurple
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
  state: GameState,
  onAdvanceWeek: () -> Unit,
  onOpenTournament: (String) -> Unit,
  onPlayNextRound: (String) -> Unit = onOpenTournament,
  onOpenDecision: () -> Unit,
  onOpenPlayer: (String) -> Unit,
  onNavigateToTour: () -> Unit,
  onNavigateToRival: () -> Unit = {},
  contentPadding: PaddingValues = PaddingValues(0.dp)
) {
  val activeEvents = state.tournaments.filter {
    it.week == state.currentWeek || it.status == EventStatus.ACTIVE
  }.distinctBy { it.id }
  val primaryEvent = activeEvents.firstOrNull { it.status != EventStatus.COMPLETE }
    ?: state.tournaments.firstOrNull { it.status != EventStatus.COMPLETE }

  val weeklyTvSponsorNet = state.weeklyBroadcastIncome +
    state.weeklySponsorIncome +
    RankingsEconomyEngine.weeklyCorporateHospitality(state) -
    state.weeklyVenueUpkeep -
    state.weeklyTourOps

  val rivalThreat = state.averageRivalTemptation
  val avgScandal = remember(state.players) {
    val active = state.players.filter { !it.retired }
    if (active.isEmpty()) 0 else active.map { it.scandalRisk }.average().toInt()
  }

  var rankingSportTab by remember { mutableStateOf(SportType.GOLF) }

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
    // 1. HERO BANNER + TOP KPI BAR (Week/Year, Treasury, Approval %, Weekly Net, Rival Threat %)
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(198.dp)
          .clip(RoundedCornerShape(20.dp))
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_club_hero),
          contentDescription = "Gilded Tour country club estate",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  AugustaDeep.copy(alpha = 0.56f),
                  AugustaDeep.copy(alpha = 0.80f),
                  AugustaDeep.copy(alpha = 0.95f)
                )
              )
            )
        )
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
          verticalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(ChampionshipGold)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                  Text(
                    "S${state.seasonYear} • WK ${state.currentWeek}/${state.maxWeeks}",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontFeatureSettings = "tnum",
                      fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                  )
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                  Text(
                    state.tourFocus.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneWash
                  )
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = state.tourName,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "${state.commissionerName} • ${state.divisionMode.label} • Prestige ${state.tourPrestige}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.84f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            ApprovalArcGauge(value = state.commissionerApproval, sizeDp = 74.dp)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                "TREASURY BALANCE",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f)
              )
              Text(
                FinanceEngine.formatMoneyCompact(state.treasury),
                style = MaterialTheme.typography.titleLarge.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontFeatureSettings = "tnum",
                  fontWeight = FontWeight.Bold,
                  fontSize = 22.sp
                ),
                color = ChampagneWash
              )
            }
            Button(
              onClick = onAdvanceWeek,
              modifier = Modifier
                .height(48.dp)
                .testTag("advance_week_button"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = ChampionshipGold,
                contentColor = Color.White
              )
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (state.currentWeek == state.maxWeeks) "Finish Season" else "Sim Week",
                style = MaterialTheme.typography.labelLarge
              )
            }
          }
        }
      }
    }

    // 2. TOP KPI BAR — Tabular Numbers (Treasury, Approval %, Weekly TV/Sponsor Net, Rival Threat %, Wk/Yr)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          KpiTelemetryCard(
            label = "TV / Sponsor Net",
            value = FinanceEngine.formatMoneyCompact(weeklyTvSponsorNet),
            subtext = "Reach ${"%.1f".format(state.totalBroadcastReach)}M viewers",
            icon = Icons.Default.Tv,
            accentColor = if (weeklyTvSponsorNet >= 0) TelemetryMint else AlertCrimson,
            modifier = Modifier.weight(1f)
          )
          KpiTelemetryCard(
            label = "Rival Tour Threat",
            value = "$rivalThreat%",
            subtext = when {
              rivalThreat >= 55 -> "High poaching alert"
              rivalThreat >= 32 -> "Monitor star morale"
              else -> "Tour loyalty strong"
            },
            icon = Icons.Default.Warning,
            accentColor = when {
              rivalThreat >= 55 -> AlertCrimson
              rivalThreat >= 32 -> BurnishedAmber
              else -> AugustaEmerald
            },
            modifier = Modifier.weight(1f)
          )
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          CompactKpiPill("APPROVAL", "${state.commissionerApproval}%", AugustaEmerald)
          CompactKpiPill("TREASURY", FinanceEngine.formatMoneyCompact(state.treasury), ChampionshipGold)
          CompactKpiPill("SCANDAL RISK", "$avgScandal%", if (avgScandal >= 35) AlertCrimson else WimbledonPurple)
          CompactKpiPill("MORALE", "${state.averageMorale}%", TelemetryMint)
          CompactKpiPill("SEASON", "${state.seasonYear} W${state.currentWeek}", Color(0xFF334155))
        }
      }
    }

    // 3. ANIMATED TOUR WIRE & BREAKING NEWS TICKER
    item {
      BreakingNewsTicker(
        news = state.newsFeed,
        rivalThreat = rivalThreat,
        avgScandal = avgScandal
      )
    }

    // 3b. ACTIVE RIVAL POACHING ALERT BANNER
    val pendingPoaches = state.pendingRivalOffers.filter { it.status == com.example.model.RivalOfferStatus.PENDING }
    if (pendingPoaches.isNotEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color(0xFFFEE2E2),
          border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f)),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigateToRival() }
            .testTag("hq_rival_poach_alert")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Rival poaching alert",
                tint = AlertCrimson,
                modifier = Modifier.size(22.dp)
              )
              Column {
                Text(
                  text = "${pendingPoaches.size} Active Poaching Offer(s)",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = AlertCrimson
                )
                Text(
                  text = "${state.rivalTour.name} is bidding for your stars • TV drain -${"%.1f".format(state.rivalTour.tvShareStealPct)}%",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF7F1D1D)
                )
              }
            }
            Text(
              text = "Respond",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = AlertCrimson
            )
          }
        }
      }
    }

    // 4. THIS WEEK ON TOUR ACTION CARD (Enter Control, Sim Round, Sim Week)
    item {
      SectionHeader(
        title = "This Week on Tour",
        subtitle = "Enter live control, step a round, or advance the week",
        trailing = {
          Surface(
            modifier = Modifier
              .clickable { onNavigateToTour() }
              .testTag("full_tour_link"),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
          ) {
            Text(
              "Full Tour",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = AugustaEmerald,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
          }
        }
      )
    }

    if (primaryEvent != null) {
      item {
        ThisWeekActionCard(
          tournament = primaryEvent,
          venueName = state.venueById(primaryEvent.venueId)?.name ?: "TBD",
          isCurrentWeek = primaryEvent.week == state.currentWeek,
          onEnterControl = { onOpenTournament(primaryEvent.id) },
          onSimRound = { onPlayNextRound(primaryEvent.id) },
          onSimWeek = onAdvanceWeek
        )
      }
    }

    // Secondary active event card if dual-sport week has more than one active tournament
    val secondaryActive = activeEvents.filter { it.id != primaryEvent?.id && it.status != EventStatus.COMPLETE }
    if (secondaryActive.isNotEmpty()) {
      items(secondaryActive, key = { it.id }) { ev ->
        ThisWeekActionCard(
          tournament = ev,
          venueName = state.venueById(ev.venueId)?.name ?: "TBD",
          isCurrentWeek = ev.week == state.currentWeek,
          onEnterControl = { onOpenTournament(ev.id) },
          onSimRound = { onPlayNextRound(ev.id) },
          onSimWeek = onAdvanceWeek
        )
      }
    }

    // 5. PENDING COMMISSIONER MEMOS CARD
    item {
      val pending = state.pendingDecision
      if (pending != null) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_decision_banner")
            .clickable { onOpenDecision() },
          shape = RoundedCornerShape(16.dp),
          color = WimbledonPurple,
          border = BorderStroke(1.5.dp, BurnishedAmber)
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(ChampionshipGold.copy(alpha = 0.28f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.Gavel, contentDescription = "Commissioner Memo", tint = BurnishedAmber)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "PENDING COMMISSIONER MEMO • ${pending.category.label.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ChampagneWash
              )
              Text(
                pending.title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                "Tap to review ${pending.options.size} ruling options before advancing",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Icon(
              Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = "Open decision memo",
              tint = BurnishedAmber
            )
          }
        }
      } else {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Icon(
              Icons.Default.CheckCircle,
              contentDescription = null,
              tint = TelemetryMint,
              modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
              Text("No Pending Commissioner Memos", style = MaterialTheme.typography.titleSmall)
              Text(
                "Desk clear • Rival threat $rivalThreat% • Avg scandal risk $avgScandal%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Icon(Icons.Default.Shield, contentDescription = null, tint = AugustaEmerald, modifier = Modifier.size(20.dp))
          }
        }
      }
    }

    // 5b. URGENT CLUB CHARTER ALERTS BANNER
    val pendingCharters = state.pendingClubCharters.filter { it.status == CharterStatus.PENDING }
    if (pendingCharters.isNotEmpty()) {
      item(key = "urgent_charter_alert_banner") {
        val leadCharter = pendingCharters.first()
        val venueName = state.venueById(leadCharter.venueId)?.name ?: "Host Club"
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("urgent_charter_banner")
            .clickable { onNavigateToTour() },
          shape = RoundedCornerShape(14.dp),
          color = AlertCrimson.copy(alpha = 0.10f),
          border = BorderStroke(1.5.dp, AlertCrimson.copy(alpha = 0.7f))
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(AlertCrimson.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.Warning, contentDescription = "Club Charter Alert", tint = AlertCrimson, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "${pendingCharters.size} URGENT CLUB CHARTER ${if (pendingCharters.size == 1) "ALERT" else "ALERTS"}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold
                ),
                color = AlertCrimson
              )
              Text(
                "$venueName • ${leadCharter.demandType.label} (Wk ${leadCharter.week})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                "Tap to rule Concede, Overrule, or Relocate in Tour",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Icon(
              Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = "Open charter alerts",
              tint = AlertCrimson
            )
          }
        }
      }
    }

    // 6. TOP 5 WORLD RANKINGS QUICK-ACCESS CARD (Golf & Tennis)
    item {
      TopFiveRankingsCard(
        golfTop5 = state.golfRanking.take(5),
        tennisTop5 = state.tennisRanking.take(5),
        selectedSport = rankingSportTab,
        onSelectSport = { rankingSportTab = it },
        onOpenPlayer = onOpenPlayer
      )
    }

    // 7. TREASURY TRAJECTORY SPARKLINE
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text("TREASURY TRAJECTORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text("Unified Reserve ($ Millions)", style = MaterialTheme.typography.titleSmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.AccountBalance, contentDescription = null, tint = AugustaEmerald, modifier = Modifier.size(16.dp))
              Text(
                FinanceEngine.formatMoneyCompact(state.treasury),
                style = MaterialTheme.typography.labelLarge.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontFeatureSettings = "tnum",
                  fontWeight = FontWeight.Bold
                ),
                color = AugustaEmerald
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          SparklineChart(
            values = state.treasuryHistory.ifEmpty { listOf(state.treasury / 1_000_000.0) },
            lineColor = TelemetryMint,
            modifier = Modifier
              .fillMaxWidth()
              .height(60.dp)
          )
        }
      }
    }

    // 8. FULL BROADCAST WIRE FEED
    item {
      SectionHeader(title = "Tour Wire Archive", subtitle = "Recent champions, upsets & board rulings")
    }
    items(state.newsFeed.take(6), key = { it.id }) { item ->
      val badgeColor = when (item.category) {
        NewsCategory.GOLF -> AugustaEmerald
        NewsCategory.TENNIS -> WimbledonPurple
        NewsCategory.FINANCE -> ChampionshipGold
        NewsCategory.BOARD -> Color(0xFF334155)
        NewsCategory.VENUE -> TelemetryMint
      }
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(4.dp))
              .background(badgeColor.copy(alpha = 0.14f))
              .padding(horizontal = 6.dp, vertical = 3.dp)
          ) {
            Text(
              "W${item.week} ${item.category.label}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = badgeColor
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              item.headline,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              item.detail,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CompactKpiPill(label: String, value: String, color: Color) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        value,
        style = MaterialTheme.typography.labelMedium.copy(
          fontFamily = JetBrainsMonoFamily,
          fontFeatureSettings = "tnum",
          fontWeight = FontWeight.Bold
        ),
        color = color
      )
    }
  }
}

@Composable
private fun BreakingNewsTicker(
  news: List<NewsItem>,
  rivalThreat: Int,
  avgScandal: Int
) {
  val items = remember(news, rivalThreat, avgScandal) {
    buildList {
      news.take(5).forEach { n ->
        val kind = when {
          n.headline.contains("upset", ignoreCase = true) -> "UPSET"
          n.headline.contains("rival", ignoreCase = true) || n.headline.contains("strike", ignoreCase = true) -> "ALERT"
          n.headline.contains("scandal", ignoreCase = true) || n.headline.contains("inquiry", ignoreCase = true) -> "SCANDAL"
          n.category == NewsCategory.GOLF -> "GOLF"
          n.category == NewsCategory.TENNIS -> "TENNIS"
          else -> "WIRE"
        }
        add(kind to n.headline)
      }
      if (rivalThreat >= 45) {
        add("ALERT" to "Rival breakaway threat elevated to $rivalThreat% — monitor star contracts.")
      }
      if (avgScandal >= 30) {
        add("SCANDAL" to "Tour-wide conduct risk at $avgScandal% — integrity desk on standby.")
      }
      if (isEmpty()) {
        add("WIRE" to "Tour broadcast feed online. Advance week to generate live headlines.")
      }
    }
  }

  var index by remember(items.size) { mutableIntStateOf(0) }
  LaunchedEffect(items) {
    while (items.size > 1) {
      delay(4200L)
      index = (index + 1) % items.size
    }
  }

  val (badge, headline) = items[index.coerceIn(0, items.lastIndex)]
  val badgeColor = when (badge) {
    "ALERT", "SCANDAL" -> AlertCrimson
    "UPSET" -> ChampionshipGold
    "GOLF" -> TelemetryMint
    "TENNIS" -> Color(0xFFC084FC)
    else -> BurnishedAmber
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .height(50.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable { if (items.size > 1) index = (index + 1) % items.size }
      .testTag("breaking_news_ticker"),
    shape = RoundedCornerShape(12.dp),
    color = AugustaDeep,
    border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.55f))
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .background(badgeColor)
          .padding(horizontal = 7.dp, vertical = 3.dp)
      ) {
        Icon(Icons.Default.Newspaper, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
        Text(
          badge,
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
          ),
          color = Color.White
        )
      }
      AnimatedContent(
        targetState = headline,
        transitionSpec = {
          (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
        },
        modifier = Modifier.weight(1f),
        label = "ticker_headline"
      ) { text ->
        Text(
          text = text,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Text(
        text = "${index + 1}/${items.size}",
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
        color = Color.White.copy(alpha = 0.6f)
      )
    }
  }
}

@Composable
private fun ThisWeekActionCard(
  tournament: Tournament,
  venueName: String,
  isCurrentWeek: Boolean,
  onEnterControl: () -> Unit,
  onSimRound: () -> Unit,
  onSimWeek: () -> Unit
) {
  val accent = if (tournament.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("this_week_card_${tournament.id}"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.5.dp, ChampionshipGold),
    tonalElevation = 2.dp
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          SportBadge(tournament.sport)
          if (tournament.tier == EventTier.MAJOR_SLAM || tournament.tier == EventTier.TEAM_CUP) {
            MajorGoldTag(if (tournament.tier == EventTier.MAJOR_SLAM) "MAJOR" else "TEAM CUP")
          }
          if (tournament.sport == SportType.TENNIS) {
            SurfacePill(tournament.tennisSurface)
          }
        }
        StatusPill(tournament.status)
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          tournament.name,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            "${if (isCurrentWeek) "LIVE WEEK" else "UP NEXT"} • Wk ${tournament.week} • $venueName",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
          Text(
            "Purse ${FinanceEngine.formatMoneyCompact(tournament.purse)}",
            style = MaterialTheme.typography.labelMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              fontFeatureSettings = "tnum",
              fontWeight = FontWeight.Bold
            ),
            color = ChampionshipGold
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = onEnterControl,
          modifier = Modifier
            .weight(1.25f)
            .height(48.dp)
            .testTag("enter_tournament_control"),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
        ) {
          Text("Enter Control", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
        OutlinedButton(
          onClick = onSimRound,
          enabled = tournament.status != EventStatus.COMPLETE,
          modifier = Modifier
            .weight(0.9f)
            .height(48.dp)
            .testTag("quick_sim_round"),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, ChampionshipGold)
        ) {
          Icon(Icons.Default.Bolt, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(3.dp))
          Text("Sim Rd", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ChampionshipGold, maxLines = 1)
        }
        OutlinedButton(
          onClick = onSimWeek,
          modifier = Modifier
            .weight(0.9f)
            .height(48.dp)
            .testTag("quick_sim_week"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Icon(Icons.Default.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(3.dp))
          Text("Sim Wk", style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun TopFiveRankingsCard(
  golfTop5: List<Player>,
  tennisTop5: List<Player>,
  selectedSport: SportType,
  onSelectSport: (SportType) -> Unit,
  onOpenPlayer: (String) -> Unit
) {
  val list = if (selectedSport == SportType.GOLF) golfTop5 else tennisTop5
  val accent = if (selectedSport == SportType.GOLF) AugustaEmerald else WimbledonPurple

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(20.dp))
          Text("Top 5 World Rankings", style = MaterialTheme.typography.titleMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = selectedSport == SportType.GOLF,
            onClick = { onSelectSport(SportType.GOLF) },
            label = { Text("Golf", style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = AugustaEmerald,
              selectedLabelColor = Color.White
            ),
            modifier = Modifier.testTag("top5_tab_golf")
          )
          FilterChip(
            selected = selectedSport == SportType.TENNIS,
            onClick = { onSelectSport(SportType.TENNIS) },
            label = { Text("Tennis", style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = WimbledonPurple,
              selectedLabelColor = Color.White
            ),
            modifier = Modifier.testTag("top5_tab_tennis")
          )
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      list.forEachIndexed { idx, player ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onOpenPlayer(player.id) }
            .padding(horizontal = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .size(26.dp)
              .clip(CircleShape)
              .background(if (idx == 0) ChampionshipGold else accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
          ) {
            Text(
              "${idx + 1}",
              style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
              ),
              color = if (idx == 0) Color.White else accent
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              player.name,
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              "${player.countryCode} • ${player.archetype} • ${player.seasonWins}W",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          Text(
            "${player.seasonPoints} pts",
            style = MaterialTheme.typography.labelMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              fontFeatureSettings = "tnum",
              fontWeight = FontWeight.Bold
            ),
            color = accent
          )
        }
      }
    }
  }
}
