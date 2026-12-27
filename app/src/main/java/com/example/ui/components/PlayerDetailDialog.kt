package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.FinanceEngine
import com.example.model.MajorLegKey
import com.example.model.Player
import com.example.model.SponsorBrand
import com.example.model.SportType
import com.example.model.Tournament
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ClayTerracotta
import com.example.ui.theme.GrassEmerald
import com.example.ui.theme.HardBlue
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMint
import com.example.ui.theme.WimbledonPurple
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerDetailDialog(
  player: Player,
  tournaments: List<Tournament> = emptyList(),
  endorsedBrands: List<SponsorBrand> = emptyList(),
  activeTourDealBrandIds: Set<String> = emptySet(),
  topPartnerSummary: String? = null,
  topRivalSummary: String? = null,
  onOfferLoyaltyBonus: () -> Unit,
  onIssueConductFine: () -> Unit,
  onDismiss: () -> Unit
) {
  val accent = if (player.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
  val radarStats: List<Pair<String, Int>> = when (player.sport) {
    SportType.GOLF -> player.golfRatings?.let { g ->
      listOf(
        "Driving" to ((g.drivingDistance + g.drivingAccuracy) / 2),
        "Approach" to g.approach,
        "Short" to g.shortGame,
        "Putting" to g.putting,
        "Clutch" to g.clutch
      )
    } ?: emptyList()
    SportType.TENNIS -> player.tennisRatings?.let { t ->
      listOf(
        "Serve" to t.serve,
        "Forehand" to t.forehand,
        "Backhand" to t.backhand,
        "Return" to t.returnGame,
        "Movement" to t.movement
      )
    } ?: emptyList()
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .heightIn(max = 700.dp),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f))
    ) {
      Column {
        // Header strip
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(accent)
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              SportBadge(player.sport)
              Text(
                "${player.division.label} • ${player.countryCode} • Age ${player.age}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
              )
              if (player.hallOfFame) {
                MajorGoldTag("HOF")
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(player.name, style = MaterialTheme.typography.headlineSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(player.archetype, style = MaterialTheme.typography.bodySmall, color = ChampionshipGold)
          }
          Column(horizontalAlignment = Alignment.End) {
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("close_player_dossier")
            ) {
              Icon(Icons.Default.Close, contentDescription = "Close dossier", tint = Color.White)
            }
            Text(
              "OVR ${player.overallRating}",
              style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
              ),
              color = ChampionshipGold
            )
          }
        }

        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "ENDORSEMENTS & BRAND LOYALTY",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = "Loyalty ${player.brandLoyalty}%",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                ),
                color = if (player.brandLoyalty >= 65) AugustaEmerald else AlertCrimson
              )
            }
            if (endorsedBrands.isNotEmpty()) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                endorsedBrands.forEach { brand ->
                  val isIndependent = activeTourDealBrandIds.isNotEmpty() && brand.id !in activeTourDealBrandIds
                  val badgeBg = if (isIndependent) ChampionshipGold.copy(alpha = 0.14f) else accent.copy(alpha = 0.12f)
                  val badgeFg = if (isIndependent) ChampionshipGold else accent
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("player_brand_${brand.id}")
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(13.dp))
                      Text(
                        text = "${brand.name} • ${if (isIndependent) "Independent Deal" else brand.category.shortLabel} (+${brand.signatureStatBonus})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg
                      )
                    }
                  }
                }
              }
            }
            if (!topPartnerSummary.isNullOrBlank() || !topRivalSummary.isNullOrBlank()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                if (!topPartnerSummary.isNullOrBlank()) {
                  Text(
                    text = "Partner: $topPartnerSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = AugustaEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                }
                if (!topRivalSummary.isNullOrBlank()) {
                  Text(
                    text = "Rival: $topRivalSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = AlertCrimson,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                }
              }
            }
          }

          // Career Trophy Cabinet
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f))
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(18.dp))
                Text(
                  "CAREER TROPHY CABINET",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = ChampionshipGold
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                MiniStat("World Rank", "#${player.worldRank}")
                MiniStat(if (player.sport == SportType.GOLF) "Majors" else "Slams", "${player.majorsWon}")
                MiniStat("Season W", "${player.seasonWins}")
                MiniStat("Career", FinanceEngine.formatMoneyCompact(player.careerEarnings))
              }
              if (player.majorsWon > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  repeat(player.majorsWon.coerceAtMost(8)) {
                    Box(
                      modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ChampionshipGold.copy(alpha = 0.18f)),
                      contentAlignment = Alignment.Center
                    ) {
                      Icon(Icons.Default.EmojiEvents, contentDescription = "Major trophy", tint = ChampionshipGold, modifier = Modifier.size(13.dp))
                    }
                  }
                }
              }
            }
          }

          // Career Grand Slam Live Leg Tracker
          CareerGrandSlamTrackerCard(
            player = player,
            tournaments = tournaments,
            accentColor = accent
          )

          // Attribute Radar Chart
          if (radarStats.size >= 5) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
              Text(
                if (player.sport == SportType.GOLF) "GOLF SKILL RADAR" else "TENNIS SKILL RADAR",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start)
              )
              Spacer(modifier = Modifier.height(6.dp))
              AttributeRadarChart(
                stats = radarStats,
                accentColor = accent,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(180.dp)
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Text("STATUS & RISK TELEMETRY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          AttributeBarRow("Morale", player.morale, TelemetryMint)
          AttributeBarRow("Fatigue", player.fatigue, ChampionshipGold)
          AttributeBarRow("Scandal Risk", player.scandalRisk, AlertCrimson)
          AttributeBarRow("Rival Pull", player.rivalTourTemptation, WimbledonPurple)

          player.golfRatings?.let { g ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("GOLF ATTRIBUTES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AttributeBarRow("Distance", g.drivingDistance, AugustaEmerald)
            AttributeBarRow("Accuracy", g.drivingAccuracy, AugustaEmerald)
            AttributeBarRow("Approach", g.approach, AugustaEmerald)
            AttributeBarRow("Short Game", g.shortGame, AugustaEmerald)
            AttributeBarRow("Putting", g.putting, AugustaEmerald)
            AttributeBarRow("Clutch", g.clutch, ChampionshipGold)
          }

          player.tennisRatings?.let { t ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("TENNIS ATTRIBUTES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AttributeBarRow("Serve", t.serve, WimbledonPurple)
            AttributeBarRow("Forehand", t.forehand, WimbledonPurple)
            AttributeBarRow("Backhand", t.backhand, WimbledonPurple)
            AttributeBarRow("Return", t.returnGame, WimbledonPurple)
            AttributeBarRow("Movement", t.movement, WimbledonPurple)
            Text("SURFACE SPLITS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AttributeBarRow("Clay", t.clayRating, ClayTerracotta)
            AttributeBarRow("Grass", t.grassRating, GrassEmerald)
            AttributeBarRow("Hard", t.hardRating, HardBlue)
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Commissioner Actions Footer
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = onOfferLoyaltyBonus,
            modifier = Modifier
              .weight(1.15f)
              .height(48.dp)
              .testTag("offer_loyalty_bonus_button"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = Color.White)
          ) {
            Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text("Loyalty Bonus", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
          }
          OutlinedButton(
            onClick = onIssueConductFine,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("issue_conduct_fine_button"),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, AlertCrimson)
          ) {
            Icon(Icons.Default.Gavel, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text("Conduct Fine", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AlertCrimson, maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun AttributeRadarChart(
  stats: List<Pair<String, Int>>,
  accentColor: Color,
  modifier: Modifier = Modifier
) {
  val ringColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
  val labelColor = MaterialTheme.colorScheme.onSurface
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.size(144.dp)) {
      val cx = size.width / 2f
      val cy = size.height / 2f
      val maxR = minOf(cx, cy) * 0.88f
      val n = stats.size
      val startAngle = -PI / 2.0

      // Concentric web rings
      listOf(0.4f, 0.7f, 1.0f).forEach { scale ->
        val path = Path()
        for (i in 0 until n) {
          val a = startAngle + (2.0 * PI * i / n)
          val x = cx + (maxR * scale * cos(a)).toFloat()
          val y = cy + (maxR * scale * sin(a)).toFloat()
          if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = ringColor, style = Stroke(width = 1.dp.toPx()))
      }

      // Axis spokes
      for (i in 0 until n) {
        val a = startAngle + (2.0 * PI * i / n)
        val x = cx + (maxR * cos(a)).toFloat()
        val y = cy + (maxR * sin(a)).toFloat()
        drawLine(ringColor, Offset(cx, cy), Offset(x, y), strokeWidth = 1.dp.toPx())
      }

      // Stat polygon (mapped 45..100 so differences are vivid)
      val statPath = Path()
      val pts = stats.mapIndexed { i, (_, value) ->
        val a = startAngle + (2.0 * PI * i / n)
        val norm = ((value - 45f) / 55f).coerceIn(0.15f, 1f)
        Offset(
          cx + (maxR * norm * cos(a)).toFloat(),
          cy + (maxR * norm * sin(a)).toFloat()
        )
      }
      pts.forEachIndexed { idx, pt ->
        if (idx == 0) statPath.moveTo(pt.x, pt.y) else statPath.lineTo(pt.x, pt.y)
      }
      statPath.close()
      drawPath(statPath, color = accentColor.copy(alpha = 0.24f))
      drawPath(statPath, color = accentColor, style = Stroke(width = 2.dp.toPx()))
      pts.forEach { pt ->
        drawCircle(accentColor, radius = 3.5.dp.toPx(), center = pt)
        drawCircle(Color.White, radius = 1.5.dp.toPx(), center = pt)
      }
    }

    // Perimeter labels positioned cleanly around the chart
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        RadarTag(stats[0].first, stats[0].second, accentColor, labelColor)
      }
      Spacer(modifier = Modifier.height(50.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        RadarTag(stats[4].first, stats[4].second, accentColor, labelColor)
        RadarTag(stats[1].first, stats[1].second, accentColor, labelColor)
      }
      Spacer(modifier = Modifier.height(50.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        RadarTag(stats[3].first, stats[3].second, accentColor, labelColor)
        RadarTag(stats[2].first, stats[2].second, accentColor, labelColor)
      }
    }
  }
}

@Composable
private fun RadarTag(label: String, value: Int, accent: Color, fg: Color) {
  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
      .padding(horizontal = 6.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(3.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = fg)
    Text(
      "$value",
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp
      ),
      color = accent
    )
  }
}

@Composable
private fun MiniStat(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
      value,
      style = MaterialTheme.typography.titleSmall.copy(
        fontFamily = JetBrainsMonoFamily,
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.Bold
      ),
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

@Composable
private fun CareerGrandSlamTrackerCard(
  player: Player,
  tournaments: List<Tournament>,
  accentColor: Color
) {
  val legs = MajorLegKey.legsForSport(player.sport)
  val wonDistinct = player.wonMajorLegs.filter { it.sport == player.sport }.toSet()
  val wonCount = wonDistinct.size
  val missingLegs = legs.filter { it !in wonDistinct }
  val statusLabel = when (wonCount) {
    4 -> "4 / 4 — CAREER GRAND SLAM"
    3 -> "3 / 4 — 1 LEG AWAY"
    else -> "$wonCount / 4 LEGS"
  }
  val statusColor = when (wonCount) {
    4 -> ChampionshipGold
    3 -> Color(0xFFD97706)
    else -> accentColor
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("career_grand_slam_tracker"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (wonCount == 4) 1.5.dp else 1.dp,
      color = if (wonCount >= 3) ChampionshipGold else MaterialTheme.colorScheme.outlineVariant
    )
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "CAREER GRAND SLAM",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
          ),
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = statusColor.copy(alpha = 0.14f),
          border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.55f))
        ) {
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontFeatureSettings = "tnum",
              fontWeight = FontWeight.Bold,
              fontSize = 9.sp
            ),
            color = statusColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        legs.forEach { leg ->
          val winCount = player.majorLegWinCounts[leg.name] ?: if (leg in wonDistinct) 1 else 0
          val won = leg in wonDistinct || winCount > 0
          val matchEvent = tournaments.firstOrNull { it.majorLegKey == leg }
          val shortName = (matchEvent?.name ?: leg.defaultLabel)
            .replace("Championships", "Champ")
            .replace("Championship", "Champ")
            .replace("Magnolia National ", "")
            .replace("The Open at ", "The Open ")
          val dashedBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(
                if (won) ChampionshipGold.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              )
              .testTag("slam_leg_${leg.name}")
          ) {
            if (!won) {
              Canvas(modifier = Modifier.matchParentSize()) {
                drawRoundRect(
                  color = dashedBorder,
                  cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                  style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                  )
                )
              }
            }
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 7.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.EmojiEvents,
                  contentDescription = leg.defaultLabel,
                  tint = if (won) ChampionshipGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                  modifier = Modifier.size(13.dp)
                )
                if (winCount > 1) {
                  Text(
                    text = "x$winCount",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontFeatureSettings = "tnum",
                      fontWeight = FontWeight.Bold,
                      fontSize = 9.sp
                    ),
                    color = ChampionshipGold
                  )
                }
              }
              Text(
                text = leg.shortCode,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                ),
                color = if (won) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = if (won) shortName else "NEEDED",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontSize = 8.sp,
                  fontWeight = if (won) FontWeight.Medium else FontWeight.Bold
                ),
                color = if (won) MaterialTheme.colorScheme.onSurfaceVariant else dashedBorder,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
              )
            }
          }
        }
      }

      if (wonCount == 3 && missingLegs.size == 1) {
        val needed = missingLegs.first()
        val calEvent = tournaments.firstOrNull { it.majorLegKey == needed }
        val eventName = calEvent?.name ?: needed.defaultLabel
        val weekSuffix = calEvent?.let { " (Week ${it.week})" } ?: ""
        Text(
          text = "Missing leg: $eventName$weekSuffix — win to complete the Career Grand Slam.",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = Color(0xFFD97706),
          modifier = Modifier.testTag("slam_missing_callout")
        )
      }
    }
  }
}
