package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GolfCourse
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.FinanceEngine
import com.example.model.SeasonBroadcastOffer
import com.example.model.SeasonSnapshot
import com.example.ui.theme.AugustaDeep
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMintSoft
import com.example.ui.theme.WimbledonPurple
import com.example.ui.theme.WimbledonSoft

@Composable
fun SeasonRecapDialog(
  recap: SeasonSnapshot,
  offers: List<SeasonBroadcastOffer>,
  onSelectOffer: (SeasonBroadcastOffer) -> Unit
) {
  Dialog(
    onDismissRequest = { /* Commissioner must select a broadcast renewal deal to launch the new season */ },
    properties = DialogProperties(
      dismissOnBackPress = false,
      dismissOnClickOutside = false,
      usePlatformDefaultWidth = false
    )
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .heightIn(max = 780.dp)
        .testTag("season_recap_modal"),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(2.dp, ChampionshipGold)
    ) {
      Column {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.horizontalGradient(listOf(AugustaDeep, AugustaEmerald, WimbledonPurple))
            )
            .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = ChampionshipGold,
                modifier = Modifier.size(22.dp)
              )
              Text(
                text = "END-OF-SEASON RECAP • ${recap.seasonYear}",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold
                ),
                color = ChampagneWash
              )
            }
            Text(
              text = "Champions Crowned & Broadcast Renewal",
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
              color = Color.White
            )
            Text(
              text = "Review season performance and ratify next year's television agreement.",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.85f)
            )
          }
        }

        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // Players of the Year
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            ChampionCard(
              modifier = Modifier.weight(1f),
              sportLabel = "GOLF POTY",
              name = recap.golfChampion,
              bg = TelemetryMintSoft,
              accent = AugustaEmerald,
              icon = Icons.Default.GolfCourse
            )
            ChampionCard(
              modifier = Modifier.weight(1f),
              sportLabel = "TENNIS POTY",
              name = recap.tennisChampion,
              bg = WimbledonSoft,
              accent = WimbledonPurple,
              icon = Icons.Default.SportsTennis
            )
          }

          // Season KPI summary
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            SummaryMetric(
              modifier = Modifier.weight(1f),
              label = "REVENUE",
              value = FinanceEngine.formatMoneyCompact(recap.totalRevenue)
            )
            SummaryMetric(
              modifier = Modifier.weight(1f),
              label = "PURSES",
              value = FinanceEngine.formatMoneyCompact(recap.totalPurses)
            )
            SummaryMetric(
              modifier = Modifier.weight(1f),
              label = "REACH",
              value = "${"%.1f".format(recap.broadcastReach)}M"
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            SummaryMetric(
              modifier = Modifier.weight(1f),
              label = "TREASURY",
              value = FinanceEngine.formatMoneyCompact(recap.endingTreasury)
            )
            SummaryMetric(
              modifier = Modifier.weight(1f),
              label = "APPROVAL",
              value = "${recap.endingApproval}%"
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Default.LiveTv,
              contentDescription = null,
              tint = WimbledonPurple,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = "SELECT TV BROADCAST RENEWAL DEAL",
              style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
              ),
              color = MaterialTheme.colorScheme.onSurface
            )
          }

          offers.forEachIndexed { idx, offer ->
            val borderTint = when (idx) {
              0 -> ChampionshipGold
              1 -> WimbledonPurple
              else -> AugustaEmerald
            }
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("season_tv_offer_${offer.id}")
                .clickable { onSelectOffer(offer) },
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.3.dp, borderTint.copy(alpha = 0.65f))
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = offer.title,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = offer.summary,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.padding(top = 4.dp)
                ) {
                  OfferPill("+${FinanceEngine.formatMoneyCompact(offer.weeklyFeeDelta)}/wk", TelemetryMintSoft, AugustaEmerald)
                  OfferPill("+${"%.1f".format(offer.reachBonusMillions)}M", WimbledonSoft, WimbledonPurple)
                  OfferPill("Appr +${offer.approvalDelta}", ChampagneWash, ChampionshipGold)
                  OfferPill("Prs +${offer.prestigeDelta}", TelemetryMintSoft, AugustaEmerald)
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
        }
      }
    }
  }
}

@Composable
private fun ChampionCard(
  modifier: Modifier,
  sportLabel: String,
  name: String,
  bg: Color,
  accent: Color,
  icon: androidx.compose.ui.graphics.vector.ImageVector
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = bg,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        Text(
          text = sportLabel,
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = accent
        )
      }
      Text(
        text = name,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2
      )
    }
  }
}

@Composable
private fun SummaryMetric(
  modifier: Modifier,
  label: String,
  value: String
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum"
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1
      )
    }
  }
}

@Composable
private fun OfferPill(text: String, bg: Color, fg: Color) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(bg)
      .padding(horizontal = 7.dp, vertical = 3.dp)
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
      ),
      color = fg
    )
  }
}
