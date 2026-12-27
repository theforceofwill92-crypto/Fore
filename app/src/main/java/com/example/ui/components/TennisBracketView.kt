package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TennisMatch
import com.example.model.TennisSurface
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WimbledonPurple

private val ROUND_ORDER = listOf("R32", "R16", "QF", "SF", "FINAL")

fun isTennisUpset(match: TennisMatch): Boolean {
  if (!match.isCompleted || match.winnerId.isBlank()) return false
  val winnerSeed = if (match.winnerId == match.playerAId) match.seedA else match.seedB
  val loserSeed = if (match.winnerId == match.playerAId) match.seedB else match.seedA
  return when {
    winnerSeed == 0 && loserSeed in 1..8 -> true
    winnerSeed > 0 && loserSeed > 0 && winnerSeed >= loserSeed + 2 -> true
    else -> false
  }
}

@Composable
fun TennisBracketView(
  matches: List<TennisMatch>,
  surface: TennisSurface,
  modifier: Modifier = Modifier
) {
  val roundGroups = remember(matches) {
    ROUND_ORDER.mapNotNull { label ->
      val list = matches.filter { it.roundLabel == label }
      if (list.isEmpty()) null else label to list
    }
  }
  val upsetCount = remember(matches) { matches.count { isTennisUpset(it) } }
  var selectedMatchId by remember(matches) {
    mutableStateOf(matches.lastOrNull { it.isCompleted }?.id ?: matches.firstOrNull()?.id)
  }
  val selectedMatch = matches.firstOrNull { it.id == selectedMatchId }
  val boxScoreScroll = rememberScrollState()

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // Bracket Header with Surface Pill & Upset counter
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
          "DRAW BRACKET • SWIPE",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SurfacePill(surface)
      }
      if (upsetCount > 0) {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(AlertCrimson.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
          Icon(Icons.Default.Whatshot, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(12.dp))
          Text(
            "$upsetCount UPSET${if (upsetCount == 1) "" else "S"}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = AlertCrimson
          )
        }
      }
    }

    // Horizontally scrollable bracket columns with connector lines
    val scrollState = rememberScrollState()
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(scrollState)
        .padding(vertical = 4.dp)
        .testTag("tennis_bracket_scroll"),
      verticalAlignment = Alignment.CenterVertically
    ) {
      roundGroups.forEachIndexed { colIdx, (roundLabel, roundMatches) ->
        val slotHeightDp = (92 * (1 shl colIdx)).coerceAtMost(260)
        Column(
          modifier = Modifier.width(196.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(if (roundLabel == "FINAL") ChampionshipGold else WimbledonPurple.copy(alpha = 0.14f))
              .padding(horizontal = 10.dp, vertical = 3.dp)
          ) {
            Text(
              text = roundLabel,
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
              ),
              color = if (roundLabel == "FINAL") Color.White else WimbledonPurple
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            roundMatches.forEach { match ->
              Box(
                modifier = Modifier
                  .height(slotHeightDp.dp)
                  .fillMaxWidth(),
                contentAlignment = Alignment.Center
              ) {
                BracketMatchNode(
                  match = match,
                  isSelected = match.id == selectedMatchId,
                  onClick = { selectedMatchId = match.id }
                )
              }
            }
          }
        }

        if (colIdx < roundGroups.lastIndex) {
          val connectorCount = roundMatches.size / 2
          val pairHeightDp = ((92 * (1 shl colIdx)).coerceAtMost(260)) * 2 + 8
          val connectorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
          Column(
            modifier = Modifier
              .width(22.dp)
              .padding(top = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            repeat(connectorCount.coerceAtLeast(1)) {
              Canvas(
                modifier = Modifier
                  .width(22.dp)
                  .height(pairHeightDp.dp)
              ) {
                val topY = size.height * 0.25f
                val botY = size.height * 0.75f
                val midY = size.height * 0.5f
                val midX = size.width * 0.5f
                val sw = 1.5.dp.toPx()
                drawLine(connectorColor, Offset(0f, topY), Offset(midX, topY), strokeWidth = sw)
                drawLine(connectorColor, Offset(0f, botY), Offset(midX, botY), strokeWidth = sw)
                drawLine(connectorColor, Offset(midX, topY), Offset(midX, botY), strokeWidth = sw)
                drawLine(connectorColor, Offset(midX, midY), Offset(size.width, midY), strokeWidth = sw)
              }
            }
          }
        }
      }
    }

    // Selected match live telemetry card
    selectedMatch?.let { m ->
      SelectedBracketMatchTelemetry(m)
    }

    // Sticky-player horizontal scrolling box-score table for narrow mobile screens
    val completed = remember(matches) { matches.filter { it.isCompleted }.reversed() }
    if (completed.isNotEmpty()) {
      Text(
        text = "MATCH BOX SCORES (PLAYER PINNED • SWIPE RIGHT)",
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp
        ),
        color = WimbledonPurple
      )
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag("tennis_sticky_box_scores")
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(WimbledonPurple),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              "PLAYER",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
              ),
              color = Color.White,
              modifier = Modifier
                .width(136.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp)
            )
            Box(
              modifier = Modifier
                .width(1.dp)
                .height(20.dp)
                .background(Color.White.copy(alpha = 0.25f))
            )
            Row(
              modifier = Modifier
                .weight(1f)
                .horizontalScroll(boxScoreScroll)
                .padding(horizontal = 8.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              BoxHeader("RD", 44.dp)
              BoxHeader("SETS", 104.dp, TextAlign.Start)
              BoxHeader("ACES", 40.dp)
              BoxHeader("WIN", 38.dp)
              BoxHeader("UE", 36.dp)
              BoxHeader("BP", 48.dp)
              BoxHeader("MIN", 40.dp)
            }
          }

          completed.take(10).forEach { match ->
            val aWon = match.winnerId == match.playerAId
            val isSel = match.id == selectedMatchId
            val rowBg = if (isSel) WimbledonPurple.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .clickable { selectedMatchId = match.id }
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(
                  modifier = Modifier
                    .width(136.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                  Text(
                    text = match.playerAName,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = if (aWon) FontWeight.Bold else FontWeight.Normal,
                      fontSize = 11.sp
                    ),
                    color = if (aWon) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = match.playerBName,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = if (!aWon) FontWeight.Bold else FontWeight.Normal,
                      fontSize = 11.sp
                    ),
                    color = if (!aWon) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                Box(
                  modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                )
                Row(
                  modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(boxScoreScroll)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  BoxCell(match.roundLabel, 44.dp, if (match.roundLabel == "FINAL") ChampionshipGold else WimbledonPurple, true)
                  BoxCell(
                    match.sets.joinToString(" ") { it.formatted() },
                    104.dp,
                    MaterialTheme.colorScheme.onSurface,
                    true,
                    TextAlign.Start
                  )
                  BoxCell("${match.acesA}/${match.acesB}", 40.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                  BoxCell("${match.winnersA}/${match.winnersB}", 38.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                  BoxCell("${match.unforcedA}/${match.unforcedB}", 36.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                  BoxCell("${match.breakPointsWonA}/${match.breakPointsOppA}", 48.dp, AugustaEmerald)
                  BoxCell("${match.durationMinutes}m", 40.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BoxHeader(text: String, width: androidx.compose.ui.unit.Dp, align: TextAlign = TextAlign.Center) {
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

@Composable
private fun BoxCell(
  text: String,
  width: androidx.compose.ui.unit.Dp,
  color: Color,
  bold: Boolean = false,
  align: TextAlign = TextAlign.Center
) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall.copy(
      fontFamily = JetBrainsMonoFamily,
      fontFeatureSettings = "tnum",
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
      fontSize = 10.sp
    ),
    color = color,
    textAlign = align,
    modifier = Modifier.width(width),
    maxLines = 1
  )
}

@Composable
private fun BracketMatchNode(
  match: TennisMatch,
  isSelected: Boolean,
  onClick: () -> Unit
) {
  val upset = isTennisUpset(match)
  val aWon = match.isCompleted && match.winnerId == match.playerAId
  val bWon = match.isCompleted && match.winnerId == match.playerBId
  val borderColor = when {
    isSelected -> ChampionshipGold
    upset -> AlertCrimson
    match.roundLabel == "FINAL" -> ChampionshipGold.copy(alpha = 0.75f)
    else -> MaterialTheme.colorScheme.outlineVariant
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .testTag("bracket_match_${match.id}"),
    shape = RoundedCornerShape(10.dp),
    color = if (upset) AlertCrimson.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surface,
    border = BorderStroke(if (isSelected || upset) 1.5.dp else 1.dp, borderColor),
    tonalElevation = if (isSelected) 3.dp else 0.dp
  ) {
    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      if (upset || match.roundLabel == "FINAL") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (upset) {
            Text(
              "UPSET",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
              ),
              color = AlertCrimson
            )
          } else {
            Spacer(modifier = Modifier.width(1.dp))
          }
          if (match.roundLabel == "FINAL" && match.isCompleted) {
            Icon(Icons.Default.EmojiEvents, contentDescription = "Champion", tint = ChampionshipGold, modifier = Modifier.size(13.dp))
          }
        }
      }
      BracketPlayerRow(match.seedA, match.playerAName, aWon, match.sets.map { it.gamesA }, match.isCompleted)
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
      BracketPlayerRow(match.seedB, match.playerBName, bWon, match.sets.map { it.gamesB }, match.isCompleted)
    }
  }
}

@Composable
private fun BracketPlayerRow(
  seed: Int,
  name: String,
  isWinner: Boolean,
  games: List<Int>,
  completed: Boolean
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    if (seed in 1..8) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(3.dp))
          .background(WimbledonPurple.copy(alpha = 0.14f))
          .padding(horizontal = 3.dp, vertical = 1.dp)
      ) {
        Text(
          "$seed",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp
          ),
          color = WimbledonPurple
        )
      }
    }
    Text(
      text = name,
      style = MaterialTheme.typography.labelMedium.copy(
        fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Normal,
        fontSize = 11.sp
      ),
      color = when {
        !completed -> MaterialTheme.colorScheme.onSurface
        isWinner -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
      },
      modifier = Modifier.weight(1f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    if (completed) {
      Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        games.forEach { g ->
          Text(
            "$g",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontFeatureSettings = "tnum",
              fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Normal,
              fontSize = 10.sp
            ),
            color = if (isWinner) WimbledonPurple else MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

@Composable
private fun SelectedBracketMatchTelemetry(match: TennisMatch) {
  val upset = isTennisUpset(match)
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    border = BorderStroke(1.dp, if (upset) AlertCrimson else MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          "${match.roundLabel} MATCH CARD" + (if (match.isCompleted) " • ${match.durationMinutes} min" else " • SCHEDULED"),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = if (upset) AlertCrimson else WimbledonPurple
        )
        if (match.isCompleted) {
          Text(
            match.sets.joinToString("  ") { it.formatted() },
            style = MaterialTheme.typography.labelMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              fontFeatureSettings = "tnum",
              fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
          )
        }
      }
      Text(
        "${if (match.seedA > 0) "[${match.seedA}] " else ""}${match.playerAName} vs ${if (match.seedB > 0) "[${match.seedB}] " else ""}${match.playerBName}",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
      )
      if (match.isCompleted) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Aces: ${match.acesA}–${match.acesB}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text("Winners: ${match.winnersA}–${match.winnersB}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            "BP: ${match.breakPointsWonA}/${match.breakPointsOppA} vs ${match.breakPointsWonB}/${match.breakPointsOppB}",
            style = MaterialTheme.typography.labelSmall,
            color = AugustaEmerald
          )
        }
      } else {
        Text(
          "Tap Sim Next Round or Sim Entire Draw above to play this match.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}
