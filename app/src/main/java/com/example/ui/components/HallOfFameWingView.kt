package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.FinanceEngine
import com.example.model.HallOfFamePlaque
import com.example.model.MajorLegKey
import com.example.model.Player
import com.example.model.SponsorBrand
import com.example.model.SportType
import com.example.ui.theme.AugustaDeep
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WimbledonPurple

/**
 * Dedicated Hall of Fame Showcase Wing displaying brushed-bronze Legend Plaques
 * linked with Major/Slam medallions, sponsor brands, rivalries, and Team Cup partners.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HallOfFameWingView(
  plaques: List<HallOfFamePlaque>,
  players: List<Player>,
  brands: List<SponsorBrand>,
  onOpenPlayer: (String) -> Unit,
  onReplayCeremony: (String) -> Unit
) {
  var sportFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Golf, 2 = Tennis
  var honorFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Career Slam, 2 = Retired Legends

  val playerMap = remember(players) { players.associateBy { it.id } }
  val brandMap = remember(brands) { brands.associateBy { it.id } }

  val filteredPlaques = remember(plaques, playerMap, sportFilter, honorFilter) {
    plaques.filter { plaque ->
      val sportOk = when (sportFilter) {
        1 -> plaque.sport == SportType.GOLF
        2 -> plaque.sport == SportType.TENNIS
        else -> true
      }
      val player = playerMap[plaque.playerId]
      val honorOk = when (honorFilter) {
        1 -> plaque.completedCareerGrandSlam
        2 -> player?.retired == true || plaque.inductedYear > 0
        else -> true
      }
      sportOk && honorOk
    }.sortedWith(
      compareByDescending<HallOfFamePlaque> { it.completedCareerGrandSlam }
        .thenByDescending { it.majorsWon }
        .thenByDescending { it.careerEarnings }
    )
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("hall_of_fame_wing"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Showcase Banner
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      color = Color.Transparent,
      border = BorderStroke(1.2.dp, ChampionshipGold.copy(alpha = 0.65f))
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.linearGradient(
              listOf(AugustaDeep, Color(0xFF1F2A24), WimbledonPurple.copy(alpha = 0.92f))
            )
          )
          .padding(16.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
              Text(
                text = "SHOWCASE WING",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.sp
                ),
                color = ChampionshipGold
              )
            }
            Text(
              text = "Bronze Legend Plaques",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color.White
            )
            Text(
              text = "Tap any plaque to replay the induction ceremony.",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.78f)
            )
          }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = ChampionshipGold.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.55f))
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = "${plaques.size}",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontFeatureSettings = "tnum",
                  fontWeight = FontWeight.Bold
                ),
                color = ChampionshipGold
              )
              Text(
                text = "PLAQUES",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = JetBrainsMonoFamily),
                color = Color.White.copy(alpha = 0.8f)
              )
            }
          }
        }
      }
    }

    // Filter Chips (Sport & Honor)
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      listOf("All Sports" to 0, "Golf" to 1, "Tennis" to 2).forEach { (label, idx) ->
        FilterChip(
          selected = sportFilter == idx,
          onClick = { sportFilter = idx },
          label = { Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = if (idx == 2) WimbledonPurple else AugustaEmerald,
            selectedLabelColor = Color.White
          ),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("hof_filter_sport_${label.lowercase().replace(" ", "_")}")
        )
      }
      listOf("All Honors" to 0, "Career Slam" to 1, "Retired Legends" to 2).forEach { (label, idx) ->
        FilterChip(
          selected = honorFilter == idx,
          onClick = { honorFilter = idx },
          label = { Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = ChampionshipGold,
            selectedLabelColor = Color(0xFF1A1408)
          ),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("hof_filter_honor_${label.lowercase().replace(" ", "_")}")
        )
      }
    }

    if (filteredPlaques.isEmpty()) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(30.dp))
          Text(
            text = if (plaques.isEmpty()) {
              "No plaques cast yet"
            } else {
              "No plaques match current filters"
            },
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = if (plaques.isEmpty()) {
              "Induct legends from the Legends Ballot or retire icons at Season Rollover to enshrine their bronze plaques here."
            } else {
              "Adjust the Sport or Honor chips above to view enshrined immortals."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    } else {
      filteredPlaques.forEach { plaque ->
        val legend = playerMap[plaque.playerId]
        val brandName = plaque.signatureBrandId?.let { brandMap[it]?.name }
        val rivalName = plaque.signatureRivalId?.let { playerMap[it]?.name ?: it }
        val partnerName = plaque.topTeamCupPartnerId?.let { playerMap[it]?.name ?: it }

        LegendPlaqueCard(
          plaque = plaque,
          playerName = legend?.name ?: plaque.playerId,
          countryCode = legend?.countryCode ?: "INT",
          brandName = brandName,
          rivalName = rivalName,
          partnerName = partnerName,
          onOpenDossier = { onOpenPlayer(plaque.playerId) },
          onReplayCeremony = { onReplayCeremony(plaque.id) }
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegendPlaqueCard(
  plaque: HallOfFamePlaque,
  playerName: String,
  countryCode: String,
  brandName: String?,
  rivalName: String?,
  partnerName: String?,
  onOpenDossier: () -> Unit,
  onReplayCeremony: () -> Unit
) {
  val accent = if (plaque.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
  val legs = MajorLegKey.legsForSport(plaque.sport)

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable { onReplayCeremony() }
      .testTag("hof_plaque_${plaque.playerId}"),
    shape = RoundedCornerShape(18.dp),
    color = Color.Transparent,
    border = BorderStroke(
      width = if (plaque.completedCareerGrandSlam) 2.dp else 1.3.dp,
      brush = Brush.linearGradient(
        listOf(
          ChampionshipGold,
          Color(0xFF92400E),
          ChampionshipGold.copy(alpha = 0.7f)
        )
      )
    ),
    shadowElevation = 4.dp
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            listOf(
              Color(0xFF231D14),
              Color(0xFF17130D),
              accent.copy(alpha = 0.36f)
            )
          )
        )
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Plaque header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "CLASS OF ${plaque.inductedYear} • $countryCode",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
              ),
              color = ChampionshipGold
            )
            if (plaque.completedCareerGrandSlam) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = ChampionshipGold,
                border = BorderStroke(0.5.dp, Color(0xFFFEF3C7))
              ) {
                Text(
                  text = "CAREER SLAM",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                  ),
                  color = Color(0xFF1A1408),
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }
          }
          Text(
            text = playerName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color(0xFFFDF8ED),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color.White.copy(alpha = 0.1f),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable { onReplayCeremony() }
            .testTag("replay_induction_${plaque.playerId}")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
          ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "Replay induction ceremony", tint = ChampionshipGold, modifier = Modifier.size(16.dp))
            Text(
              text = "Ceremony",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = ChampionshipGold
            )
          }
        }
      }

      // 4 Major / Slam Medallions
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        legs.forEach { leg ->
          val won = leg in plaque.wonMajorLegs
          Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            color = if (won) ChampionshipGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
            border = BorderStroke(
              width = 1.dp,
              color = if (won) ChampionshipGold else Color.White.copy(alpha = 0.18f)
            )
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = leg.defaultLabel,
                tint = if (won) ChampionshipGold else Color.White.copy(alpha = 0.28f),
                modifier = Modifier.size(14.dp)
              )
              Text(
                text = leg.shortCode,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                ),
                color = if (won) Color(0xFFFEF3C7) else Color.White.copy(alpha = 0.45f),
                maxLines = 1
              )
            }
          }
        }
      }

      // Core stats strip
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(Color.Black.copy(alpha = 0.32f))
          .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        PlaqueStat(if (plaque.sport == SportType.GOLF) "MAJORS" else "SLAMS", "${plaque.majorsWon}")
        PlaqueStat("WKS #1", "${plaque.weeksAtNumberOne}")
        PlaqueStat("EARNINGS", FinanceEngine.formatMoneyCompact(plaque.careerEarnings), ChampionshipGold)
      }

      // Cross-system badges: Brand / Rivalry / Team Cup Partner
      if (brandName != null || rivalName != null || partnerName != null) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          brandName?.let {
            PlaqueBadge(icon = Icons.Default.WorkspacePremium, text = it, tint = ChampionshipGold)
          }
          rivalName?.let {
            PlaqueBadge(
              icon = Icons.Default.LocalFireDepartment,
              text = "vs $it (${plaque.signatureRivalHeat})",
              tint = Color(0xFFFCA5A5)
            )
          }
          partnerName?.let {
            PlaqueBadge(icon = Icons.Default.Groups, text = "Duo: $it", tint = Color(0xFF6EE7B7))
          }
        }
      }

      if (plaque.inductionCitation.isNotBlank()) {
        Text(
          text = "\"${plaque.inductionCitation}\"",
          style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
          color = Color(0xFFE7DFCE)
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = Color.Transparent,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable { onOpenDossier() }
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Inspect Dossier",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.width(2.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun PlaqueStat(label: String, value: String, valueColor: Color = Color.White) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontSize = 9.sp,
        fontFamily = JetBrainsMonoFamily
      ),
      color = Color.White.copy(alpha = 0.6f)
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge.copy(
        fontFamily = JetBrainsMonoFamily,
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.Bold
      ),
      color = valueColor
    )
  }
}

@Composable
private fun PlaqueBadge(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  text: String,
  tint: Color
) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = Color.White.copy(alpha = 0.08f),
    border = BorderStroke(0.8.dp, tint.copy(alpha = 0.45f))
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
        color = Color(0xFFFAF6EE),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}
