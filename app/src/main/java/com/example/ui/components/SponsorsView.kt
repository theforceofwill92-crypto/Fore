package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.FinanceEngine
import com.example.engine.SponsorEngine
import com.example.model.BrandCategory
import com.example.model.BrandDefectionEvent
import com.example.model.BrandRenewalTalk
import com.example.model.DefectionStatus
import com.example.model.GameState
import com.example.model.Player
import com.example.model.RenewalConcessionDemand
import com.example.model.RenewalDecision
import com.example.model.RenewalStatus
import com.example.model.SponsorBid
import com.example.model.SponsorBrand
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertSoft
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.BurnishedAmber
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMint
import com.example.ui.theme.TelemetryMintSoft
import com.example.ui.theme.WimbledonPurple
import com.example.ui.theme.WimbledonSoft

@Composable
fun SponsorsView(
  state: GameState,
  onAcceptBid: (String) -> Unit,
  onCounterBid: (String) -> Unit,
  onOpenBiddingWar: (BrandCategory) -> Unit,
  onResolveDefection: (String, DefectionStatus) -> Unit = { _, _ -> },
  onResolveRenewal: (String, RenewalDecision) -> Unit = { _, _ -> },
  contentPadding: PaddingValues = PaddingValues(0.dp)
) {
  val brandMap = state.brands.associateBy { it.id }
  val playerMap = state.players.associateBy { it.id }
  val pendingDefections = state.pendingDefections.filter { it.status == DefectionStatus.PENDING }
  val openRenewals = state.activeBrandRenewals.filter { it.status == RenewalStatus.OPEN }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("sponsors_view"),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 8.dp,
      bottom = contentPadding.calculateBottomPadding() + 24.dp
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Weekly brand revenue summary card
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = WimbledonPurple,
        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.6f))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              "EXCLUSIVE GEAR & APPAREL INCOME",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
              ),
              color = ChampagneWash
            )
            Text(
              "${FinanceEngine.formatMoneyCompact(state.weeklyBrandDealIncome)}/wk",
              style = MaterialTheme.typography.headlineMedium.copy(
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
              .padding(horizontal = 10.dp, vertical = 5.dp)
          ) {
            Text(
              "${state.pendingSponsorBids.size} live bids",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = ChampagneWash
            )
          }
        }
      }
    }

    // Active Exclusive Supplier Slots (3 categories)
    item {
      Text(
        "ACTIVE EXCLUSIVE SUPPLIERS",
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold
        ),
        color = AugustaEmerald
      )
    }

    items(BrandCategory.entries, key = { "cat_${it.name}" }) { category ->
      val activeBrand = state.brandForCategory(category)
      ActiveBrandCategoryCard(
        category = category,
        brand = activeBrand,
        onOpenBidding = { onOpenBiddingWar(category) }
      )
    }

    // Expiring Contract Renewals Panel
    item {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(4.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(Icons.Default.Handshake, contentDescription = null, tint = WimbledonPurple, modifier = Modifier.size(18.dp))
        Text(
          "EXPIRING CONTRACT RENEWALS (${openRenewals.size})",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = WimbledonPurple
        )
      }
    }

    if (openRenewals.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant
        ) {
          Text(
            "No brand deals entering their final year. Renewals open automatically after Week 44 based on Major TV ratings (Last Avg: ${state.lastSeasonMajorRatingAvg}) and defection counts.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
          )
        }
      }
    } else {
      items(openRenewals, key = { "ren_${it.id}" }) { talk ->
        RenewalTalkCard(
          talk = talk,
          brand = brandMap[talk.brandId],
          onAccept = { onResolveRenewal(talk.id, RenewalDecision.ACCEPT_TERMS) },
          onCounter = { onResolveRenewal(talk.id, RenewalDecision.COUNTER_FOR_MORE) },
          onDecline = { onResolveRenewal(talk.id, RenewalDecision.DECLINE_TO_MARKET) }
        )
      }
    }

    // Player Defection Requests Queue
    item {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(4.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(Icons.Default.Warning, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(18.dp))
        Text(
          "PLAYER DEFECTION REQUESTS (${pendingDefections.size})",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = AlertCrimson
        )
      }
    }

    if (pendingDefections.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant
        ) {
          Text(
            "No marquee stars are currently petitioning to leave your official suppliers.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
          )
        }
      }
    } else {
      items(pendingDefections, key = { "def_${it.id}" }) { req ->
        DefectionRequestCard(
          req = req,
          player = playerMap[req.playerId],
          fromBrand = brandMap[req.fromBrandId],
          toBrand = brandMap[req.toBrandId],
          onApprove = { onResolveDefection(req.id, DefectionStatus.APPROVED_WITH_FEE) },
          onWaive = { onResolveDefection(req.id, DefectionStatus.WAIVED) },
          onBlock = { onResolveDefection(req.id, DefectionStatus.BLOCKED) }
        )
      }
    }

    // Pending Bidding Wars section
    item {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(4.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(Icons.Default.Gavel, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(18.dp))
        Text(
          "LIVE EXCLUSIVITY BIDDING WARS (${state.pendingSponsorBids.size})",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = ChampionshipGold
        )
      }
    }

    if (state.pendingSponsorBids.isEmpty()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant
        ) {
          Text(
            "No open bidding wars. Tap \"Spark Bidding War\" on any supplier category above to invite competing offers.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
          )
        }
      }
    } else {
      val grouped = state.pendingSponsorBids.groupBy { it.category }
      grouped.forEach { (category, bids) ->
        item(key = "hdr_${category.name}") {
          Text(
            category.label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
        }
        item(key = "row_${category.name}") {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            bids.forEach { bid ->
              val brand = brandMap[bid.brandId]
              if (brand != null) {
                BiddingWarCard(
                  bid = bid,
                  brand = brand,
                  onAccept = { onAcceptBid(bid.id) },
                  onCounter = { onCounterBid(bid.id) }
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
private fun ActiveBrandCategoryCard(
  category: BrandCategory,
  brand: SponsorBrand?,
  onOpenBidding: () -> Unit
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      1.dp,
      if (brand != null) AugustaEmerald.copy(alpha = 0.45f) else ChampionshipGold.copy(alpha = 0.7f)
    )
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            category.label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = brand?.name ?: "Open Tender — No Exclusive Deal",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (brand != null) MaterialTheme.colorScheme.onSurface else ChampionshipGold
          )
        }
        if (brand != null) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            repeat(brand.prestige) {
              Icon(Icons.Default.Star, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(13.dp))
            }
          }
        }
      }

      if (brand != null) {
        Text(
          SponsorEngine.brandSummary(brand),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            "Annual: ${FinanceEngine.formatMoneyCompact(brand.annualOffer)}",
            style = MaterialTheme.typography.labelMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = AugustaEmerald
          )
          Text(
            "Morale +${brand.moraleModifier} • Strictness ${brand.strictness}%",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = if (brand.strictness >= 65) WimbledonPurple else BurnishedAmber
          )
        }
      }

      OutlinedButton(
        onClick = onOpenBidding,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("spark_bid_${category.name.lowercase()}")
      ) {
        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (brand == null) "Open Bidding War" else "Renegotiate / Spark Bidding War", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun BiddingWarCard(
  bid: SponsorBid,
  brand: SponsorBrand,
  onAccept: () -> Unit,
  onCounter: () -> Unit
) {
  val strictColor = when {
    brand.strictness >= 70 -> AlertCrimson
    brand.strictness >= 40 -> BurnishedAmber
    else -> TelemetryMint
  }

  Surface(
    modifier = Modifier
      .width(270.dp)
      .testTag("bid_card_${bid.id}"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.3.dp, ChampionshipGold.copy(alpha = 0.7f))
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          brand.name,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          "${bid.years} yr",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = WimbledonPurple,
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(WimbledonSoft)
            .padding(horizontal = 6.dp, vertical = 2.dp)
        )
      }
      Text(
        bid.exclusivityClause,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text("ANNUAL FEE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            FinanceEngine.formatMoneyCompact(bid.annualFee),
            style = MaterialTheme.typography.titleSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = AugustaEmerald
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text("SIGNING BONUS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            FinanceEngine.formatMoneyCompact(bid.signingBonus),
            style = MaterialTheme.typography.titleSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = ChampionshipGold
          )
        }
      }

      // Strictness meter
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Rulebook Strictness", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text("${brand.strictness}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), color = strictColor)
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
              .fillMaxWidth((brand.strictness / 100f).coerceIn(0f, 1f))
              .height(6.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(strictColor)
          )
        }
      }

      Text(
        "Morale +${brand.moraleModifier} • +${brand.signatureStatBonus} star rating bonus • Exp W${bid.expiresWeek}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onAccept,
          colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("accept_bid_${bid.id}")
        ) {
          Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Accept", fontWeight = FontWeight.Bold, maxLines = 1)
        }
        OutlinedButton(
          onClick = onCounter,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, ChampionshipGold),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("counter_bid_${bid.id}")
        ) {
          Icon(Icons.Default.TrendingUp, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(3.dp))
          Text("+15%", color = ChampionshipGold, fontWeight = FontWeight.Bold, maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun DefectionRequestCard(
  req: BrandDefectionEvent,
  player: Player?,
  fromBrand: SponsorBrand?,
  toBrand: SponsorBrand?,
  onApprove: () -> Unit,
  onWaive: () -> Unit,
  onBlock: () -> Unit
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("defection_card_${req.id}"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.5.dp, AlertCrimson.copy(alpha = 0.65f))
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = player?.name ?: "Tour Star",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "${fromBrand?.name ?: "Incumbent"} → ${toBrand?.name ?: "Rival"} (${req.category.shortLabel})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(AlertSoft)
            .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
          Text(
            text = req.reason.label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp
            ),
            color = AlertCrimson
          )
        }
      }

      Text(
        text = "Buyout Offer: ${FinanceEngine.formatMoneyCompact(req.buyoutFee)} • Target Stat Bonus +${toBrand?.signatureStatBonus ?: 1} • Morale +8 (Fee) / +12 (Waive) / -15 (Block)",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(
          onClick = onApprove,
          colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          modifier = Modifier
            .weight(1.1f)
            .heightIn(min = 48.dp)
            .testTag("def_approve_${req.id}")
        ) {
          Text("Approve Fee", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
        OutlinedButton(
          onClick = onWaive,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          modifier = Modifier
            .weight(0.9f)
            .heightIn(min = 48.dp)
            .testTag("def_waive_${req.id}")
        ) {
          Text("Waive", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
        OutlinedButton(
          onClick = onBlock,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, AlertCrimson),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          modifier = Modifier
            .weight(0.9f)
            .heightIn(min = 48.dp)
            .testTag("def_block_${req.id}")
        ) {
          Text("Block", color = AlertCrimson, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun RenewalTalkCard(
  talk: BrandRenewalTalk,
  brand: SponsorBrand?,
  onAccept: () -> Unit,
  onCounter: () -> Unit,
  onDecline: () -> Unit
) {
  val satColor = when {
    talk.sponsorSatisfaction >= 75 -> AugustaEmerald
    talk.sponsorSatisfaction >= 55 -> ChampionshipGold
    else -> AlertCrimson
  }
  val satFraction = (talk.sponsorSatisfaction / 100f).coerceIn(0f, 1f)

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("renewal_card_${talk.id}"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.5.dp, WimbledonPurple.copy(alpha = 0.7f))
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = brand?.name ?: "Incumbent Supplier",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "${talk.category.label} • ${talk.proposedYears}-Yr Extension",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(WimbledonSoft)
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = "S${talk.seasonYear}",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = WimbledonPurple
          )
        }
      }

      // Fee & Bonus Comparison Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text("OFFERED ANNUAL", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            "${FinanceEngine.formatMoneyCompact(talk.proposedAnnualFee)}/yr",
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
            color = AugustaEmerald
          )
          Text(
            "Prior: ${FinanceEngine.formatMoneyCompact(talk.priorAnnualFee)}/yr",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text("SIGNING BONUS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            FinanceEngine.formatMoneyCompact(talk.proposedSigningBonus),
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
            color = ChampionshipGold
          )
          Text(
            "TV Avg ${talk.majorTvRatingAvg} • Defections ${talk.defectionsDuringTerm}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = if (talk.defectionsDuringTerm >= 2) AlertCrimson else MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      // Sponsor Satisfaction Gauge
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text(
            "SPONSOR SATISFACTION",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            "${talk.sponsorSatisfaction}/100",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
            color = satColor
          )
        }
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(satFraction)
              .height(8.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(satColor)
          )
        }
      }

      // Concession Demand Badge
      if (talk.concessionDemand != RenewalConcessionDemand.NONE) {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(AlertSoft)
            .padding(horizontal = 9.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(Icons.Default.Warning, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(14.dp))
          Text(
            text = "DEMAND: ${talk.concessionDemand.label}",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp
            ),
            color = AlertCrimson
          )
        }
      }

      // 3 Action Buttons
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(
          onClick = onAccept,
          colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
          modifier = Modifier
            .weight(1.05f)
            .heightIn(min = 48.dp)
            .testTag("ren_accept_${talk.id}")
        ) {
          Text("Sign Renewal", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
        OutlinedButton(
          onClick = onCounter,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, ChampionshipGold),
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
          modifier = Modifier
            .weight(1.0f)
            .heightIn(min = 48.dp)
            .testTag("ren_counter_${talk.id}")
        ) {
          Text("Counter +12%", color = ChampionshipGold, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
        OutlinedButton(
          onClick = onDecline,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, AlertCrimson),
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
          modifier = Modifier
            .weight(1.05f)
            .heightIn(min = 48.dp)
            .testTag("ren_market_${talk.id}")
        ) {
          Text("Test Market", color = AlertCrimson, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
      }
    }
  }
}

