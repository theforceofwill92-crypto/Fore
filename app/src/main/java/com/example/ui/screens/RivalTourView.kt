package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TvOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.engine.FinanceEngine
import com.example.engine.RivalTourEngine
import com.example.model.GameState
import com.example.model.Player
import com.example.model.RivalContractOffer
import com.example.model.RivalOfferAction
import com.example.model.RivalOfferStatus
import com.example.model.RivalTourState
import com.example.model.RivalTruceStatus
import com.example.model.SportType
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertSoft
import com.example.ui.theme.AugustaDeep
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
fun RivalTourView(
  state: GameState,
  onRespondOffer: (String, RivalOfferAction) -> Unit,
  onOfferAmnesty: (String, Boolean) -> Unit,
  onNegotiateMerger: (Boolean) -> Unit,
  contentPadding: PaddingValues = PaddingValues(0.dp)
) {
  val rival = state.rivalTour
  val playersById = remember(state.players) { state.players.associateBy { it.id } }
  val pendingOffers = remember(state.pendingRivalOffers) {
    state.pendingRivalOffers.filter { it.status == RivalOfferStatus.PENDING }
  }
  val defectedStars = remember(state.players, rival.rosterIds) {
    state.players.filter { it.onRivalTour || it.id in rival.rosterIds }
      .sortedBy { it.worldRank }
  }
  val mergerReady = RivalTourEngine.canNegotiateMerger(rival)

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 28.dp
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      RivalHeroBanner(
        rival = rival,
        defectedCount = defectedStars.size,
        pendingCount = pendingOffers.size
      )
    }

    // TV Share Drain Gauge Card
    item {
      TvShareDrainCard(rival = rival)
    }

    // Active Poaching Offers
    item {
      RivalSectionHeader(
        icon = Icons.Default.Warning,
        title = "Active Poaching Offers",
        subtitle = "${pendingOffers.size} pending breakaway contract(s)",
        accent = if (pendingOffers.isNotEmpty()) AlertCrimson else AugustaEmerald
      )
    }

    if (pendingOffers.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Default.Shield,
          title = if (rival.truceStatus == RivalTruceStatus.MERGED) "Tour Reunified" else "No Active Poaching Bids",
          detail = if (rival.truceStatus == RivalTruceStatus.MERGED) {
            "All breakaway operations have ended under the historic merger."
          } else {
            "Stars with temptation ≥ 55 (boosted by low morale, blocked brand moves, or ball rollback) attract bids."
          },
          accent = TelemetryMint
        )
      }
    } else {
      items(pendingOffers, key = { it.id }) { offer ->
        PoachingOfferCard(
          offer = offer,
          player = playersById[offer.playerId],
          treasury = state.treasury,
          onRespond = { action -> onRespondOffer(offer.id, action) }
        )
      }
    }

    // Defected Star Roster & Amnesty Controls
    item {
      Spacer(modifier = Modifier.height(2.dp))
      RivalSectionHeader(
        icon = Icons.Default.Block,
        title = "Defected Star Roster",
        subtitle = "${defectedStars.size} athlete(s) signed to ${rival.name}",
        accent = ChampionshipGold
      )
    }

    if (defectedStars.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Default.CheckCircle,
          title = "Zero Defections",
          detail = "Every active star remains loyal to ${state.tourName}.",
          accent = AugustaEmerald
        )
      }
    } else {
      items(defectedStars, key = { it.id }) { player ->
        DefectedStarCard(
          player = player,
          onCollectAndReinstate = { onOfferAmnesty(player.id, false) },
          onWaiveFine = { onOfferAmnesty(player.id, true) }
        )
      }
    }

    // Merger Truce Panel
    item {
      Spacer(modifier = Modifier.height(2.dp))
      MergerTruceCard(
        rival = rival,
        tourName = state.tourName,
        treasury = state.treasury,
        mergerReady = mergerReady,
        onPaySettlement = { onNegotiateMerger(true) },
        onShareSlots = { onNegotiateMerger(false) }
      )
    }
  }
}

@Composable
private fun RivalHeroBanner(
  rival: RivalTourState,
  defectedCount: Int,
  pendingCount: Int
) {
  val isMerged = rival.truceStatus == RivalTruceStatus.MERGED
  val gradColors = if (isMerged) {
    listOf(AugustaDeep, AugustaEmerald, TelemetryMint.copy(alpha = 0.75f))
  } else {
    listOf(Color(0xFF2B0A0E), Color(0xFF7F1D1D), ChampionshipGold.copy(alpha = 0.8f))
  }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = Color(0xFF2B0A0E),
    modifier = Modifier.fillMaxWidth()
  ) {
    Box(
      modifier = Modifier
        .background(Brush.linearGradient(gradColors))
        .padding(18.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
              Icon(
                imageVector = if (isMerged) Icons.Default.Handshake else Icons.Default.CompareArrows,
                contentDescription = "Rival breakaway tour",
                tint = BurnishedAmber,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = if (isMerged) "UNIFIED CIRCUIT" else "BREAKAWAY RIVAL",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.sp
                ),
                color = BurnishedAmber
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = rival.name,
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
              color = Color.White
            )
            Text(
              text = if (isMerged) {
                "Merged • All stars reinstated & TV share restored"
              } else {
                "Aggression ${rival.aggression}/100 • $defectedCount defected • $pendingCount active bid(s)"
              },
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.84f)
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = 0.35f)
          ) {
            Text(
              text = rival.truceStatus.label.uppercase(),
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
              ),
              color = if (isMerged) TelemetryMint else BurnishedAmber,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          RivalHeroChip("WAR CHEST", FinanceEngine.formatMoneyCompact(rival.warChest), BurnishedAmber, Modifier.weight(1f))
          RivalHeroChip("EVENTS", "${rival.eventsHeld}", Color.White, Modifier.weight(1f))
          RivalHeroChip("AGGRESSION", "${rival.aggression}", if (rival.aggression >= 65) AlertSoft else Color.White, Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun RivalHeroChip(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = Color.Black.copy(alpha = 0.3f),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 9.sp),
        color = Color.White.copy(alpha = 0.72f),
        maxLines = 1
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
        color = valueColor,
        maxLines = 1
      )
    }
  }
}

@Composable
private fun TvShareDrainCard(rival: RivalTourState) {
  val drainPct = rival.tvShareStealPct.coerceIn(0.0, 25.0)
  val fillFraction = (drainPct / 25.0).toFloat().coerceIn(0.02f, 1f)
  val barColor = when {
    drainPct >= 14.0 -> AlertCrimson
    drainPct >= 6.0 -> ChampionshipGold
    else -> TelemetryMint
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, barColor.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(
            imageVector = Icons.Default.TvOff,
            contentDescription = "TV share drain",
            tint = barColor,
            modifier = Modifier.size(20.dp)
          )
          Text(
            text = "TV Share Drain Gauge",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
        }
        Text(
          text = "-${"%.1f".format(drainPct)}% / 25%",
          style = MaterialTheme.typography.titleSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = barColor
        )
      }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(9.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(fillFraction)
            .height(9.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(barColor)
        )
      }
      Text(
        text = "Scales with Top-20 stars on ${rival.name} and trims live broadcast & crossover ratings.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun PoachingOfferCard(
  offer: RivalContractOffer,
  player: Player?,
  treasury: Long,
  onRespond: (RivalOfferAction) -> Unit
) {
  val playerName = player?.name ?: offer.playerId
  val retentionCost = (offer.guaranteedBonus * 0.25).toLong()
  val canAffordRetention = treasury >= retentionCost

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.2.dp, AlertCrimson.copy(alpha = 0.55f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("rival_offer_${offer.id}")
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (player != null) {
              RivalBadge(
                label = "${player.sport.label.uppercase()} #${player.worldRank}",
                bg = if (player.sport == SportType.GOLF) TelemetryMintSoft else WimbledonSoft,
                fg = if (player.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
              )
            }
            RivalBadge(label = "WK ${offer.week} OFFER", bg = AlertSoft, fg = AlertCrimson)
          }
          Text(
            text = playerName,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "${FinanceEngine.formatMoneyCompact(offer.guaranteedBonus)} guaranteed • ${FinanceEngine.formatMoneyCompact(offer.annualSalary)}/yr • ${offer.years} yrs",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Icon(
          imageVector = Icons.Default.Paid,
          contentDescription = "Rival offer",
          tint = ChampionshipGold,
          modifier = Modifier.size(22.dp)
        )
      }

      Button(
        onClick = { onRespond(RivalOfferAction.MATCH_RETENTION_BONUS) },
        enabled = canAffordRetention,
        colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("rival_retain_${offer.id}")
      ) {
        Text(
          text = "Pay Retention (${FinanceEngine.formatMoneyCompact(retentionCost)}) • +8 Morale",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = { onRespond(RivalOfferAction.LET_WALK_AND_BAN) },
          colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("rival_ban_${offer.id}")
        ) {
          Text(
            text = "Ban from Majors",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1
          )
        }
        OutlinedButton(
          onClick = { onRespond(RivalOfferAction.LET_WALK_OPEN_PATH) },
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("rival_open_${offer.id}")
        ) {
          Text(
            text = "Allow Open Path",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1
          )
        }
      }
    }
  }
}

@Composable
private fun DefectedStarCard(
  player: Player,
  onCollectAndReinstate: () -> Unit,
  onWaiveFine: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.4f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("defected_star_${player.id}")
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RivalBadge(
              label = "${player.sport.label.uppercase()} #${player.worldRank}",
              bg = if (player.sport == SportType.GOLF) TelemetryMintSoft else WimbledonSoft,
              fg = if (player.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
            )
            RivalBadge(
              label = if (player.bannedFromMajors) "MAJOR BAN" else "OPEN PATH",
              bg = if (player.bannedFromMajors) AlertSoft else ChampagneWash,
              fg = if (player.bannedFromMajors) AlertCrimson else ChampionshipGold
            )
          }
          Text(
            text = player.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "Re-entry fine due: ${FinanceEngine.formatMoneyCompact(player.reentryFineDue)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onCollectAndReinstate,
          colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("amnesty_collect_${player.id}")
        ) {
          Text(
            text = "Fine & Re-Enter",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1
          )
        }
        OutlinedButton(
          onClick = onWaiveFine,
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("amnesty_waive_${player.id}")
        ) {
          Text(
            text = "Waive Fine",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1
          )
        }
      }
    }
  }
}

@Composable
private fun MergerTruceCard(
  rival: RivalTourState,
  tourName: String,
  treasury: Long,
  mergerReady: Boolean,
  onPaySettlement: () -> Unit,
  onShareSlots: () -> Unit
) {
  val isMerged = rival.truceStatus == RivalTruceStatus.MERGED
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (mergerReady || isMerged) 1.5.dp else 1.dp,
      color = if (isMerged) TelemetryMint else if (mergerReady) ChampionshipGold else MaterialTheme.colorScheme.outlineVariant
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("merger_truce_panel")
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
          imageVector = Icons.Default.Handshake,
          contentDescription = "Merger truce talks",
          tint = if (isMerged) TelemetryMint else ChampionshipGold,
          modifier = Modifier.size(24.dp)
        )
        Column {
          Text(
            text = "Merger Truce Negotiations",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = if (isMerged) {
              "$tourName and ${rival.name} are officially unified."
            } else if (mergerReady) {
              "Window open! Fold ${rival.rosterIds.size} star(s) back & drop TV drain to 0%."
            } else {
              "Unlocks when War Chest ≤ ${FinanceEngine.formatMoneyCompact(RivalTourEngine.TRUCE_WAR_CHEST_THRESHOLD)} or ${RivalTourEngine.TRUCE_EVENTS_THRESHOLD} events held."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      if (!isMerged) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = onPaySettlement,
            enabled = mergerReady && treasury >= RivalTourEngine.MERGER_SETTLEMENT_FEE,
            colors = ButtonDefaults.buttonColors(containerColor = AugustaEmerald),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("merger_settlement_button")
          ) {
            Text(
              text = "Pay $6M Merger",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              maxLines = 1
            )
          }
          OutlinedButton(
            onClick = onShareSlots,
            enabled = mergerReady,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("merger_slots_button")
          ) {
            Text(
              text = "Share Slots (-3 Bd)",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              maxLines = 1
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RivalSectionHeader(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  accent: Color
) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Box(
      modifier = Modifier
        .size(36.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(accent.copy(alpha = 0.14f)),
      contentAlignment = Alignment.Center
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
    }
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun EmptyStateCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  detail: String,
  accent: Color
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(26.dp))
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = detail,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
private fun RivalBadge(label: String, bg: Color, fg: Color) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(bg)
      .padding(horizontal = 7.dp, vertical = 3.dp)
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = JetBrainsMonoFamily,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold
      ),
      color = fg,
      maxLines = 1
    )
  }
}
