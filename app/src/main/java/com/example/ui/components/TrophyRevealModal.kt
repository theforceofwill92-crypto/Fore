package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.FinanceEngine
import com.example.model.ChampionshipRevealPayload
import com.example.model.EventTier
import com.example.model.SportType
import com.example.model.TeamSide
import com.example.ui.theme.AugustaDeep
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WimbledonPurple

/**
 * Full-screen animated trophy reveal dialog layered over ConfettiCanvas.
 * Supports Golf (Claret Jug), Tennis (Gilded Chalice), Team Cup (Twin-Handled Cup),
 * and Hall of Fame Induction replays.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrophyRevealModal(
  payload: ChampionshipRevealPayload,
  onDismiss: () -> Unit
) {
  val enterScale = remember(payload.id) { Animatable(0.76f) }
  val enterAlpha = remember(payload.id) { Animatable(0f) }

  LaunchedEffect(payload.id) {
    enterAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
    enterScale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
  }

  val shimmerTransition = rememberInfiniteTransition(label = "trophy_shimmer")
  val glowPulse = shimmerTransition.animateFloat(
    initialValue = 0.72f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
    label = "glow_pulse"
  )

  val accentPrimary = when {
    payload.tier == EventTier.TEAM_CUP && payload.winningSide == TeamSide.BLUE_CREST -> Color(0xFF1D4ED8)
    payload.tier == EventTier.TEAM_CUP && payload.winningSide == TeamSide.GOLD_SOVEREIGN -> ChampionshipGold
    payload.sport == SportType.GOLF -> AugustaEmerald
    else -> WimbledonPurple
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = false
    )
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              AugustaDeep.copy(alpha = 0.94f),
              Color(0xFF0A1410).copy(alpha = 0.96f),
              accentPrimary.copy(alpha = 0.92f)
            )
          )
        )
        .testTag("trophy_reveal_modal"),
      contentAlignment = Alignment.Center
    ) {
      ConfettiCanvas(
        triggerKey = payload.id,
        tier = payload.tier,
        winningSide = payload.winningSide,
        modifier = Modifier.fillMaxSize()
      )

      Surface(
        modifier = Modifier
          .fillMaxWidth(0.9f)
          .scale(enterScale.value)
          .alpha(enterAlpha.value),
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF101915).copy(alpha = 0.94f),
        border = BorderStroke(1.6.dp, ChampionshipGold.copy(alpha = 0.75f)),
        shadowElevation = 18.dp
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          // Ribbon badge
          val ribbonLabel = when {
            payload.isInductionReplay -> "HALL OF FAME INDUCTION"
            payload.completedCareerGrandSlam -> "CAREER GRAND SLAM"
            payload.tier == EventTier.TEAM_CUP -> "TEAM CUP CHAMPIONS"
            payload.tier == EventTier.MAJOR_SLAM && payload.sport == SportType.GOLF -> "MAJOR CHAMPION"
            payload.tier == EventTier.MAJOR_SLAM -> "GRAND SLAM CHAMPION"
            else -> "TOURNAMENT CHAMPION"
          }
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = ChampionshipGold.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, ChampionshipGold)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Icon(
                imageVector = if (payload.completedCareerGrandSlam || payload.isInductionReplay) {
                  Icons.Default.MilitaryTech
                } else {
                  Icons.Default.EmojiEvents
                },
                contentDescription = null,
                tint = ChampionshipGold,
                modifier = Modifier.size(15.dp)
              )
              Text(
                text = ribbonLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.sp
                ),
                color = ChampionshipGold
              )
            }
          }

          Text(
            text = payload.tournamentName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center
          )

          // Shimmering Trophy Pedestal
          Box(
            modifier = Modifier
              .size(156.dp)
              .padding(vertical = 2.dp),
            contentAlignment = Alignment.Center
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val cx = size.width / 2f
              val cy = size.height / 2f
              drawCircle(
                brush = Brush.radialGradient(
                  colors = listOf(
                    ChampionshipGold.copy(alpha = 0.42f * glowPulse.value),
                    accentPrimary.copy(alpha = 0.16f * glowPulse.value),
                    Color.Transparent
                  ),
                  center = Offset(cx, cy * 0.92f),
                  radius = size.minDimension * 0.56f
                ),
                radius = size.minDimension * 0.56f,
                center = Offset(cx, cy * 0.92f)
              )
              // Draw sport-specific trophy silhouette
              when {
                payload.tier == EventTier.TEAM_CUP -> drawTeamCupSilhouette(cx, cy)
                payload.sport == SportType.GOLF -> drawClaretJugSilhouette(cx, cy)
                else -> drawTennisChaliceSilhouette(cx, cy)
              }
            }
          }

          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = payload.winnerName,
              style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold
              ),
              color = Color.White,
              textAlign = TextAlign.Center
            )
            Text(
              text = "${payload.winnerCountry} • ${payload.sport.label.uppercase()}",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
              ),
              color = ChampionshipGold
            )
          }

          // Score & Purse Pill Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            RevealStatTile(
              label = if (payload.isInductionReplay) "LEGACY" else "WINNING SCORE",
              value = payload.winningScoreText,
              modifier = Modifier.weight(1f)
            )
            RevealStatTile(
              label = if (payload.isInductionReplay) "CAREER EARNINGS" else "CHAMPION PURSE",
              value = FinanceEngine.formatMoneyCompact(payload.prizeMoney),
              valueColor = ChampionshipGold,
              modifier = Modifier.weight(1f)
            )
          }

          // Sponsor & Rivalry Callout Pills
          if (!payload.endorsedBrandName.isNullOrBlank() || !payload.rivalryHeadline.isNullOrBlank()) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
              verticalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              payload.endorsedBrandName?.takeIf { it.isNotBlank() }?.let { brand ->
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = Color.White.copy(alpha = 0.08f),
                  border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f))
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(13.dp))
                    Text(
                      text = brand,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = Color.White
                    )
                  }
                }
              }
              payload.rivalryHeadline?.takeIf { it.isNotBlank() }?.let { rival ->
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = Color(0xFFB91C1C).copy(alpha = 0.2f),
                  border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.55f))
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(13.dp))
                    Text(
                      text = rival,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = Color(0xFFFEE2E2)
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(4.dp))

          Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = ChampionshipGold,
              contentColor = Color(0xFF14110A)
            ),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 50.dp)
              .testTag("dismiss_trophy_reveal")
          ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (payload.isInductionReplay) "Close Ceremony" else "Continue Tour",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RevealStatTile(
  label: String,
  value: String,
  valueColor: Color = Color.White,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.07f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = 9.sp,
          fontFamily = JetBrainsMonoFamily
        ),
        color = Color.White.copy(alpha = 0.65f)
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge.copy(
          fontFamily = JetBrainsMonoFamily,
          fontFeatureSettings = "tnum",
          fontWeight = FontWeight.Bold
        ),
        color = valueColor,
        textAlign = TextAlign.Center,
        maxLines = 2
      )
    }
  }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawClaretJugSilhouette(cx: Float, cy: Float) {
  val gold = Brush.linearGradient(
    listOf(Color(0xFFFEF3C7), ChampionshipGold, Color(0xFF92400E)),
    start = Offset(cx - 48f, cy - 80f),
    end = Offset(cx + 48f, cy + 80f)
  )
  // Jug body
  val body = Path().apply {
    moveTo(cx - 26f, cy - 102f)
    lineTo(cx + 26f, cy - 102f)
    lineTo(cx + 20f, cy - 58f)
    cubicTo(cx + 68f, cy - 30f, cx + 62f, cy + 48f, cx + 24f, cy + 68f)
    lineTo(cx - 24f, cy + 68f)
    cubicTo(cx - 62f, cy + 48f, cx - 68f, cy - 30f, cx - 20f, cy - 58f)
    close()
  }
  drawPath(body, brush = gold)
  // Lid knob
  drawCircle(brush = gold, radius = 12f, center = Offset(cx, cy - 114f))
  // Handle arc
  val handle = Path().apply {
    moveTo(cx + 22f, cy - 78f)
    cubicTo(cx + 88f, cy - 84f, cx + 92f, cy + 20f, cx + 44f, cy + 32f)
  }
  drawPath(handle, color = ChampionshipGold, style = Stroke(width = 11f))
  // Pedestal base
  drawRoundRect(
    brush = gold,
    topLeft = Offset(cx - 38f, cy + 68f),
    size = Size(76f, 20f),
    cornerRadius = CornerRadius(6f, 6f)
  )
  drawRoundRect(
    color = Color(0xFF451A03),
    topLeft = Offset(cx - 52f, cy + 90f),
    size = Size(104f, 34f),
    cornerRadius = CornerRadius(8f, 8f)
  )
  drawRoundRect(
    color = ChampionshipGold.copy(alpha = 0.8f),
    topLeft = Offset(cx - 32f, cy + 100f),
    size = Size(64f, 12f),
    cornerRadius = CornerRadius(4f, 4f)
  )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTennisChaliceSilhouette(cx: Float, cy: Float) {
  val gold = Brush.linearGradient(
    listOf(Color(0xFFFEF3C7), ChampionshipGold, Color(0xFFB45309)),
    start = Offset(cx - 64f, cy - 92f),
    end = Offset(cx + 64f, cy + 72f)
  )
  // Handles
  val leftHandle = Path().apply {
    moveTo(cx - 54f, cy - 72f)
    cubicTo(cx - 108f, cy - 72f, cx - 104f, cy - 6f, cx - 44f, cy - 2f)
  }
  val rightHandle = Path().apply {
    moveTo(cx + 54f, cy - 72f)
    cubicTo(cx + 108f, cy - 72f, cx + 104f, cy - 6f, cx + 44f, cy - 2f)
  }
  drawPath(leftHandle, color = ChampionshipGold, style = Stroke(width = 10f))
  drawPath(rightHandle, color = ChampionshipGold, style = Stroke(width = 10f))
  // Cup bowl
  val cup = Path().apply {
    moveTo(cx - 60f, cy - 92f)
    lineTo(cx + 60f, cy - 92f)
    cubicTo(cx + 58f, cy - 2f, cx + 32f, cy + 28f, cx + 16f, cy + 32f)
    lineTo(cx - 16f, cy + 32f)
    cubicTo(cx - 32f, cy + 28f, cx - 58f, cy - 2f, cx - 60f, cy - 92f)
    close()
  }
  drawPath(cup, brush = gold)
  // Stem & Base
  drawRect(brush = gold, topLeft = Offset(cx - 13f, cy + 32f), size = Size(26f, 44f))
  drawRoundRect(
    brush = gold,
    topLeft = Offset(cx - 46f, cy + 74f),
    size = Size(92f, 20f),
    cornerRadius = CornerRadius(6f, 6f)
  )
  drawRoundRect(
    color = Color(0xFF3B0764),
    topLeft = Offset(cx - 56f, cy + 96f),
    size = Size(112f, 28f),
    cornerRadius = CornerRadius(8f, 8f)
  )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTeamCupSilhouette(cx: Float, cy: Float) {
  val gold = Brush.linearGradient(
    listOf(Color(0xFFFEF3C7), ChampionshipGold, Color(0xFF92400E)),
    start = Offset(cx - 72f, cy - 96f),
    end = Offset(cx + 72f, cy + 88f)
  )
  // Broad ceremonial twin-handled cup
  val leftWing = Path().apply {
    moveTo(cx - 58f, cy - 82f)
    cubicTo(cx - 118f, cy - 90f, cx - 116f, cy + 8f, cx - 42f, cy + 16f)
  }
  val rightWing = Path().apply {
    moveTo(cx + 58f, cy - 82f)
    cubicTo(cx + 118f, cy - 90f, cx + 116f, cy + 8f, cx + 42f, cy + 16f)
  }
  drawPath(leftWing, color = ChampionshipGold, style = Stroke(width = 12f))
  drawPath(rightWing, color = ChampionshipGold, style = Stroke(width = 12f))
  val bowl = Path().apply {
    moveTo(cx - 66f, cy - 94f)
    lineTo(cx + 66f, cy - 94f)
    cubicTo(cx + 62f, cy + 16f, cx + 36f, cy + 44f, cx + 18f, cy + 46f)
    lineTo(cx - 18f, cy + 46f)
    cubicTo(cx - 36f, cy + 44f, cx - 62f, cy + 16f, cx - 66f, cy - 94f)
    close()
  }
  drawPath(bowl, brush = gold)
  drawCircle(color = Color(0xFF1D4ED8), radius = 14f, center = Offset(cx, cy - 42f))
  drawCircle(color = Color(0xFFFEF3C7), radius = 6f, center = Offset(cx, cy - 42f))
  drawRect(brush = gold, topLeft = Offset(cx - 16f, cy + 46f), size = Size(32f, 34f))
  drawRoundRect(
    color = Color(0xFF0F172A),
    topLeft = Offset(cx - 62f, cy + 80f),
    size = Size(124f, 40f),
    cornerRadius = CornerRadius(10f, 10f)
  )
  drawRoundRect(
    color = ChampionshipGold.copy(alpha = 0.85f),
    topLeft = Offset(cx - 40f, cy + 94f),
    size = Size(80f, 12f),
    cornerRadius = CornerRadius(4f, 4f)
  )
}
