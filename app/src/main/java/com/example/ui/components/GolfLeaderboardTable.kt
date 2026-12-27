package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.FinanceEngine
import com.example.engine.GolfEngine
import com.example.model.EventStatus
import com.example.model.GolfPlayerResult
import com.example.model.Tournament
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily

private val STICKY_GOLF_POS_WIDTH = 36.dp
private val STICKY_GOLF_NAME_WIDTH = 122.dp
private val GOLF_ROW_HEIGHT = 48.dp

@Composable
fun GolfLeaderboardTable(
  tournament: Tournament,
  modifier: Modifier = Modifier
) {
  val rows = tournament.golfLeaderboard
  val currentRound = tournament.currentRound
  val isComplete = tournament.status == EventStatus.COMPLETE
  val showProjectedCut = tournament.enableCut && currentRound in 1..2 && rows.size > 4
  val projectedCutIndex = remember(rows, showProjectedCut) {
    if (!showProjectedCut) -1
    else {
      val cutIdx = ((rows.size + 1) / 2) - 1
      val cutScore = rows.getOrNull(cutIdx)?.totalStrokes ?: Int.MAX_VALUE
      rows.indexOfLast { it.totalStrokes <= cutScore }
    }
  }
  val hScroll = rememberScrollState()
  var expandedPlayerId by remember { mutableStateOf<String?>(null) }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = if (isComplete) "FINAL 72-HOLE LEADERBOARD" else "LIVE LEADERBOARD • THRU R$currentRound",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        text = "Swipe stats • Tap row",
        style = MaterialTheme.typography.labelSmall,
        color = AugustaEmerald
      )
    }

    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("golf_leaderboard_table")
      ) {
        // Sticky header row: Fixed POS/PLAYER on left + Horizontally scrolling telemetry headers
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(AugustaEmerald),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            modifier = Modifier
              .padding(start = 10.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            HeaderCell("POS", STICKY_GOLF_POS_WIDTH, TextAlign.Start)
            HeaderCell("PLAYER", STICKY_GOLF_NAME_WIDTH, TextAlign.Start)
          }
          Box(
            modifier = Modifier
              .width(1.dp)
              .height(22.dp)
              .background(Color.White.copy(alpha = 0.25f))
          )
          Row(
            modifier = Modifier
              .weight(1f)
              .horizontalScroll(hScroll)
              .padding(start = 8.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            HeaderCell("TOTAL", 52.dp, TextAlign.End)
            HeaderCell("THRU", 44.dp, TextAlign.Center)
            HeaderCell("R1", 34.dp, TextAlign.Center)
            HeaderCell("R2", 34.dp, TextAlign.Center)
            HeaderCell("R3", 34.dp, TextAlign.Center)
            HeaderCell("R4", 34.dp, TextAlign.Center)
            HeaderCell(if (isComplete) "PURSE" else "PROJ PURSE", 84.dp, TextAlign.End)
          }
        }

        // Data rows: Sticky left POS+PLAYER paired with synchronized horizontal scroll right pane
        rows.forEachIndexed { idx, row ->
          val rMap = row.rounds.associateBy { it.roundNumber }
          val thruLabel = when {
            !row.madeCut -> "CUT"
            row.rounds.isEmpty() -> "—"
            row.rounds.size >= 4 -> "F"
            else -> "R${row.rounds.size}"
          }
          val projPurse = when {
            !row.madeCut -> 0L
            isComplete -> row.earnings
            else -> GolfEngine.projectedPurseForPosition(tournament.purse, row.position)
          }
          val isExpanded = expandedPlayerId == row.playerId
          val rowBg = when {
            row.position == 1 && row.madeCut -> ChampionshipGold.copy(alpha = 0.11f)
            !row.madeCut -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
            idx % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
            else -> MaterialTheme.colorScheme.surface
          }

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(rowBg)
              .clickable {
                expandedPlayerId = if (isExpanded) null else row.playerId
              }
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = GOLF_ROW_HEIGHT),
              verticalAlignment = Alignment.CenterVertically
            ) {
              // Sticky Left Column (POS + PLAYER)
              Row(
                modifier = Modifier
                  .background(rowBg)
                  .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = if (row.madeCut) "${row.position}" else "CUT",
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                  ),
                  color = when {
                    !row.madeCut -> AlertCrimson
                    row.position == 1 -> ChampionshipGold
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier.width(STICKY_GOLF_POS_WIDTH)
                )
                Column(modifier = Modifier.width(STICKY_GOLF_NAME_WIDTH)) {
                  Text(
                    text = row.playerName,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (row.madeCut) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = row.countryCode + if (row.playoffHoles > 0) " • PO(${row.playoffHoles}H)" else "",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (row.playoffHoles > 0) ChampionshipGold else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }

              // Subtle divider separating sticky identity from scrollable telemetry
              Box(
                modifier = Modifier
                  .width(1.dp)
                  .height(28.dp)
                  .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
              )

              // Horizontally scrollable telemetry cells sharing hScroll state
              Row(
                modifier = Modifier
                  .weight(1f)
                  .horizontalScroll(hScroll)
                  .padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = if (row.madeCut && row.rounds.isNotEmpty()) GolfEngine.formatToPar(row.toPar) else "—",
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                  ),
                  color = when {
                    !row.madeCut -> AlertCrimson
                    row.toPar < 0 -> AugustaEmerald
                    else -> MaterialTheme.colorScheme.onSurface
                  },
                  textAlign = TextAlign.End,
                  modifier = Modifier.width(52.dp)
                )
                Text(
                  text = thruLabel,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = if (thruLabel == "CUT") FontWeight.Bold else FontWeight.Normal
                  ),
                  color = if (thruLabel == "CUT") AlertCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.width(44.dp)
                )
                for (r in 1..4) {
                  val strokes = rMap[r]?.totalStrokes
                  Text(
                    text = strokes?.toString() ?: "—",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontFamily = JetBrainsMonoFamily,
                      fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(34.dp)
                  )
                }
                Text(
                  text = if (projPurse > 0L) FinanceEngine.formatMoneyCompact(projPurse) else "—",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                  ),
                  color = if (row.position == 1 && row.madeCut) ChampionshipGold else AugustaEmerald,
                  textAlign = TextAlign.End,
                  modifier = Modifier.width(84.dp)
                )
              }
            }

            // Expandable 18-hole scorecard with its own horizontal scroll so mobile stays clean
            AnimatedVisibility(visible = isExpanded && row.rounds.isNotEmpty()) {
              GolferHoleByHoleScorecard(row, tournament.holePars)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }

          // Projected Cut Line indicator after R1 or R2
          if (showProjectedCut && idx == projectedCutIndex && idx < rows.lastIndex) {
            val cutScoreStr = GolfEngine.formatToPar(row.toPar)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .background(AlertCrimson.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = if (currentRound == 2) "✂ 36-HOLE CUT LINE ($cutScoreStr)" else "✂ PROJECTED CUT LINE ($cutScoreStr)",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp
                ),
                color = AlertCrimson
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HeaderCell(text: String, width: Dp, align: TextAlign) {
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
private fun GolferHoleByHoleScorecard(row: GolfPlayerResult, pars: List<Int>) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(5.dp)
  ) {
    Text(
      "E:${row.eagles}  B:${row.birdies}  P:${row.pars}  Bo:${row.bogeys}  2B:${row.doubleBogeys}",
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold
      ),
      color = AugustaEmerald
    )
    row.rounds.forEach { round ->
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Text(
          "R${round.roundNumber}",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          modifier = Modifier.width(24.dp)
        )
        round.holes.forEachIndexed { idx, score ->
          val par = pars.getOrElse(idx) { 4 }
          val diff = score - par
          val cellBg = when {
            diff <= -2 -> ChampionshipGold
            diff == -1 -> AugustaEmerald
            diff >= 2 -> AlertCrimson
            diff == 1 -> AlertCrimson.copy(alpha = 0.25f)
            else -> Color.Transparent
          }
          val cellFg = when {
            diff <= -1 || diff >= 2 -> Color.White
            else -> MaterialTheme.colorScheme.onSurface
          }
          Box(
            modifier = Modifier
              .size(21.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(cellBg),
            contentAlignment = Alignment.Center
          ) {
            Text(
              "$score",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp
              ),
              color = cellFg
            )
          }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          "${round.totalStrokes}",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold
          ),
          color = MaterialTheme.colorScheme.onSurface
        )
      }
    }
    Spacer(modifier = Modifier.height(2.dp))
  }
}
