package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.FinanceEngine
import com.example.model.GameState
import com.example.model.SportType
import com.example.model.UpgradeType
import com.example.model.Venue
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportBadge
import com.example.ui.components.SurfacePill
import com.example.ui.theme.AugustaDeep
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WimbledonPurple

@Composable
fun VenuesScreen(
  state: GameState,
  onUpgradeVenue: (String, UpgradeType) -> Unit,
  onAdjustTicketMultiplier: (String, Double) -> Unit,
  contentPadding: PaddingValues = PaddingValues(0.dp)
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 24.dp
    ),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      SectionHeader(
        title = "Country Club Estates",
        subtitle = "Reserve ${FinanceEngine.formatMoneyCompact(state.treasury)} • Weekly upkeep ${FinanceEngine.formatMoneyCompact(state.weeklyVenueUpkeep)}"
      )
    }

    items(state.venues, key = { it.id }) { venue ->
      VenueEstateCard(
        venue = venue,
        canAfford = { cost -> state.treasury >= cost },
        onUpgrade = { type -> onUpgradeVenue(venue.id, type) },
        onTicketChange = { mult -> onAdjustTicketMultiplier(venue.id, mult) }
      )
    }
  }
}

@Composable
private fun VenueEstateCard(
  venue: Venue,
  canAfford: (Long) -> Boolean,
  onUpgrade: (UpgradeType) -> Unit,
  onTicketChange: (Double) -> Unit
) {
  val bannerRes = when {
    venue.supportsGolf && venue.supportsTennis -> R.drawable.img_club_hero
    venue.supportsGolf -> R.drawable.img_golf_course
    else -> R.drawable.img_tennis_stadium
  }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    tonalElevation = 1.dp
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(126.dp)
      ) {
        Image(
          painter = painterResource(id = bannerRes),
          contentDescription = venue.name,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(Color.Transparent, AugustaDeep.copy(alpha = 0.85f))
              )
            )
        )
        Row(
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          if (venue.supportsGolf) SportBadge(SportType.GOLF)
          if (venue.supportsTennis) SportBadge(SportType.TENNIS)
          venue.primarySurface?.let { SurfacePill(it) }
        }
        Row(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .fillMaxWidth()
            .padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom
        ) {
          Column {
            Text(venue.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(
              "${venue.city}, ${venue.countryCode} • ${venue.surfaceOrStyle.label} • Cap ${"%,d".format(venue.effectiveCapacity)}",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.84f)
            )
          }
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(ChampionshipGold)
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Text(
              "${"★".repeat(venue.prestigeStars)} ${venue.prestige}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = Color.White
            )
          }
        }
      }

      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          VenueMiniMetric("Condition", "${venue.conditionScore}%")
          VenueMiniMetric("Broadcast", "${venue.broadcastQuality}")
          VenueMiniMetric("Hospitality", "${"%.2f".format(venue.hospitalityYield)}x")
          VenueMiniMetric("Upkeep", FinanceEngine.formatMoneyCompact(venue.weeklyMaintenance))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Ticket Pricing Yield Control
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("Ticket Price Multiplier", style = MaterialTheme.typography.labelLarge)
            Text(
              "${"%.2f".format(venue.ticketMultiplier)}x",
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
              color = ChampionshipGold
            )
          }
          Slider(
            value = venue.ticketMultiplier.toFloat(),
            onValueChange = { onTicketChange(it.toDouble()) },
            valueRange = 0.7f..1.6f,
            steps = 8,
            colors = SliderDefaults.colors(
              thumbColor = ChampionshipGold,
              activeTrackColor = if (venue.supportsGolf) AugustaEmerald else WimbledonPurple
            )
          )
        }

        // 2x2 Upgrade Action Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          UpgradeType.entries.chunked(2).forEach { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              pair.forEach { type ->
                val lvl = venue.levelFor(type)
                val cost = venue.upgradeCost(type)
                val maxed = lvl >= 5
                val affordable = !maxed && canAfford(cost)
                Surface(
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                  Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                      Text(type.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                      Text("L$lvl/5", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AugustaEmerald)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                      onClick = { onUpgrade(type) },
                      enabled = affordable,
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                      shape = RoundedCornerShape(8.dp),
                      contentPadding = PaddingValues(horizontal = 8.dp),
                      colors = ButtonDefaults.buttonColors(
                        containerColor = if (type == UpgradeType.BROADCAST) WimbledonPurple else AugustaEmerald
                      )
                    ) {
                      if (maxed) {
                        Text("MAX TIER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ChampagneWash)
                      } else {
                        Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(
                          " ${FinanceEngine.formatMoneyCompact(cost)}",
                          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VenueMiniMetric(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
      value,
      style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}
