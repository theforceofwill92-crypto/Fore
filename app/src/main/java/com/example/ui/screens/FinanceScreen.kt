package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.FinanceEngine
import com.example.model.BrandCategory
import com.example.model.BroadcastDeal
import com.example.model.DefectionStatus
import com.example.model.GameState
import com.example.model.RenewalDecision
import com.example.model.RenewalStatus
import com.example.model.SponsorDeal
import com.example.ui.components.SectionHeader
import com.example.ui.components.SparklineChart
import com.example.ui.components.SponsorsView
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AugustaDeep
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMint
import com.example.ui.theme.WimbledonPurple

@Composable
fun FinanceScreen(
  state: GameState,
  onToggleBroadcastDeal: (String) -> Unit,
  onToggleSponsor: (String) -> Unit,
  onAcceptBrandBid: (String) -> Unit = {},
  onCounterBrandBid: (String) -> Unit = {},
  onOpenBiddingWar: (BrandCategory) -> Unit = {},
  onResolveBrandDefection: (String, DefectionStatus) -> Unit = { _, _ -> },
  onResolveBrandRenewal: (String, RenewalDecision) -> Unit = { _, _ -> },
  subTabRequest: Int? = null,
  onSubTabRequestConsumed: () -> Unit = {},
  contentPadding: PaddingValues = PaddingValues(0.dp)
) {
  val totalWeeklyRev = state.weeklyBroadcastIncome + state.weeklySponsorIncome
  val totalWeeklyExp = state.weeklyVenueUpkeep + state.weeklyTourOps
  var subTab by remember { mutableIntStateOf(0) } // 0 = Treasury & Media, 1 = Brands & Gear
  androidx.compose.runtime.LaunchedEffect(subTabRequest) {
    if (subTabRequest != null) {
      subTab = subTabRequest.coerceIn(0, 1)
      onSubTabRequestConsumed()
    }
  }
  val pendingDefectionCount = state.pendingDefections.count { it.status == DefectionStatus.PENDING }
  val openRenewalCount = state.activeBrandRenewals.count { it.status == RenewalStatus.OPEN }
  val totalBrandAlerts = state.pendingSponsorBids.size + pendingDefectionCount + openRenewalCount
  val bidBadge = if (totalBrandAlerts > 0) " ($totalBrandAlerts)" else ""

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      listOf("Treasury & Media", "Brands & Gear$bidBadge").forEachIndexed { idx, label ->
        val active = subTab == idx
        Box(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) AugustaEmerald else Color.Transparent)
            .testTag(if (idx == 0) "finance_tab_treasury" else "finance_tab_brands")
            .clickable { subTab = idx },
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
          )
        }
      }
    }

    if (subTab == 1) {
      SponsorsView(
        state = state,
        onAcceptBid = onAcceptBrandBid,
        onCounterBid = onCounterBrandBid,
        onOpenBiddingWar = onOpenBiddingWar,
        onResolveDefection = onResolveBrandDefection,
        onResolveRenewal = onResolveBrandRenewal,
        contentPadding = contentPadding
      )
      return@Column
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = 4.dp,
        bottom = contentPadding.calculateBottomPadding() + 24.dp
      ),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
    // EXECUTIVE LOUNGE BANNER
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(148.dp)
          .clip(RoundedCornerShape(18.dp))
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_commissioner_lounge),
          contentDescription = "Executive broadcast suite",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.horizontalGradient(
                listOf(AugustaDeep.copy(alpha = 0.92f), AugustaDeep.copy(alpha = 0.65f))
              )
            )
        )
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
          verticalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            "UNIFIED TREASURY & MEDIA DESK",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = ChampagneWash
          )
          Text(
            FinanceEngine.formatMoneyExact(state.treasury),
            style = MaterialTheme.typography.headlineMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 24.sp
            ),
            color = Color.White
          )
          Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
              "Rev/wk: ${FinanceEngine.formatMoneyCompact(totalWeeklyRev)}",
              style = MaterialTheme.typography.labelMedium,
              color = TelemetryMint
            )
            Text(
              "Fixed/wk: ${FinanceEngine.formatMoneyCompact(totalWeeklyExp)}",
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFFCA5A5)
            )
          }
        }
      }
    }

    // WEEKLY INCOME STATEMENT
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("RECURRING WEEKLY P&L", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          LedgerLine("Broadcast Rights & Dual Bonus", state.weeklyBroadcastIncome, positive = true)
          LedgerLine("Corporate Hospitality Suites", com.example.engine.RankingsEconomyEngine.weeklyCorporateHospitality(state), positive = true)
          LedgerLine("Luxury Sponsor Retainers", state.weeklySponsorIncome, positive = true)
          LedgerLine("Country Club Maintenance", -state.weeklyVenueUpkeep, positive = false)
          LedgerLine("Unified Tour Operations", -state.weeklyTourOps, positive = false)
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          val baselineNet = (totalWeeklyRev + com.example.engine.RankingsEconomyEngine.weeklyCorporateHospitality(state)) - totalWeeklyExp
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Baseline (pre-gate/purse)", style = MaterialTheme.typography.titleSmall)
            Text(
              FinanceEngine.formatMoneyCompact(baselineNet),
              style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
              color = if (baselineNet >= 0) AugustaEmerald else AlertCrimson
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          SparklineChart(
            values = state.treasuryHistory.ifEmpty { listOf(state.treasury / 1_000_000.0) },
            lineColor = ChampionshipGold,
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
          )
        }
      }
    }

    // BROADCAST DEALS
    item {
      SectionHeader(
        title = "Broadcast Rights Desk",
        subtitle = "Reach: ${"%.1f".format(state.totalBroadcastReach)}M • Dual-sport bundles unlock bonuses"
      )
    }
    items(state.broadcastDeals, key = { it.id }) { deal ->
      BroadcastDealCard(
        deal = deal,
        tourPrestige = state.tourPrestige,
        onToggle = { onToggleBroadcastDeal(deal.id) }
      )
    }

    // SPONSORS
    item {
      SectionHeader(
        title = "Prestige Partners",
        subtitle = "Approval ${state.commissionerApproval}/100 unlocks flagship brands"
      )
    }
    items(state.sponsors, key = { it.id }) { sponsor ->
      SponsorCard(
        sponsor = sponsor,
        approval = state.commissionerApproval,
        onToggle = { onToggleSponsor(sponsor.id) }
      )
    }

    // SEASON ARCHIVE
    if (state.seasonArchive.isNotEmpty()) {
      item {
        SectionHeader(title = "Past Seasons Ledger", subtitle = "Archived dual-sport champions & reserves")
      }
      items(state.seasonArchive, key = { it.seasonYear }) { snap ->
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Season ${snap.seasonYear}", style = MaterialTheme.typography.titleSmall)
              Text(FinanceEngine.formatMoneyCompact(snap.endingTreasury), style = MaterialTheme.typography.labelMedium, color = AugustaEmerald)
            }
            Text("Golf: ${snap.golfChampion}  •  Tennis: ${snap.tennisChampion}", style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    }
  }
  }
}

@Composable
private fun LedgerLine(label: String, amount: Long, positive: Boolean) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
      FinanceEngine.formatMoneyCompact(amount),
      style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
      color = if (positive) AugustaEmerald else AlertCrimson
    )
  }
}

@Composable
private fun BroadcastDealCard(
  deal: BroadcastDeal,
  tourPrestige: Int,
  onToggle: () -> Unit
) {
  val eligible = deal.isActive || tourPrestige >= deal.prestigeRequirement
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(if (deal.isActive) 1.5.dp else 1.dp, if (deal.isActive) WimbledonPurple else MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(deal.networkName, style = MaterialTheme.typography.titleMedium)
            if (deal.isDualSport) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(ChampagneWash)
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text("DUAL BONUS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF92400E))
              }
            }
          }
          Text(
            "${deal.tier.label} • ${deal.coverage} • ${deal.audienceReachMillions}M reach • Prs ${deal.prestigeRequirement}+",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          val totalWeekly = deal.weeklyFee + if (deal.isDualSport) deal.dualBundleBonus else 0L
          Text(
            "${FinanceEngine.formatMoneyCompact(totalWeekly)}/wk",
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
            color = AugustaEmerald
          )
          Text(
            if (deal.isActive) "${deal.weeksRemaining} wks remaining" else "${deal.totalWeeks}-week term",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        if (deal.isActive) {
          OutlinedButton(onClick = onToggle, modifier = Modifier.height(48.dp)) {
            Text("Terminate")
          }
        } else {
          Button(
            onClick = onToggle,
            enabled = eligible,
            modifier = Modifier.height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = WimbledonPurple)
          ) {
            Text(if (eligible) "Sign Deal" else "Need Prs ${deal.prestigeRequirement}")
          }
        }
      }
    }
  }
}

@Composable
private fun SponsorCard(
  sponsor: SponsorDeal,
  approval: Int,
  onToggle: () -> Unit
) {
  val eligible = sponsor.isActive || approval >= sponsor.approvalRequirement
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(if (sponsor.isActive) 1.5.dp else 1.dp, if (sponsor.isActive) ChampionshipGold else MaterialTheme.colorScheme.outlineVariant)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(sponsor.brandName, style = MaterialTheme.typography.titleMedium)
        Text(
          "${sponsor.sector} • +${sponsor.prestigeBonus} Prs • Appr ${sponsor.approvalRequirement}+",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
          "${FinanceEngine.formatMoneyCompact(sponsor.weeklyFee)}/wk",
          style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
          color = ChampionshipGold
        )
      }
      if (sponsor.isActive) {
        OutlinedButton(onClick = onToggle, modifier = Modifier.height(48.dp)) {
          Text("Active")
        }
      } else {
        Button(
          onClick = onToggle,
          enabled = eligible,
          modifier = Modifier.height(48.dp),
          colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald)
        ) {
          Text(if (eligible) "Partner" else "Appr ${sponsor.approvalRequirement}+")
        }
      }
    }
  }
}
