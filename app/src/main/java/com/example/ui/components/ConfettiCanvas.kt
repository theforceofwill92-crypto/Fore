package com.example.ui.components

import android.animation.ValueAnimator
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.EventTier
import com.example.model.TeamSide
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.WimbledonPurple
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
  val startXFrac: Float,
  val startYFrac: Float,
  val vx: Float,
  val vy: Float,
  val sizeDp: Float,
  val isRibbon: Boolean,
  val color: Color,
  val baseRotation: Float,
  val spinRate: Float,
  val phase: Float
)

/**
 * Lightweight Compose Canvas confetti burst tailored to championship moments.
 * Respects system reduced-motion settings and automatically disposes its frame loop.
 */
@Composable
fun ConfettiCanvas(
  triggerKey: String,
  tier: EventTier,
  winningSide: TeamSide? = null,
  modifier: Modifier = Modifier
) {
  val animationsEnabled = remember {
    try {
      ValueAnimator.areAnimatorsEnabled()
    } catch (_: Throwable) {
      true
    }
  }
  if (!animationsEnabled) return

  val palette = remember(tier, winningSide) {
    when {
      tier == EventTier.TEAM_CUP && winningSide == TeamSide.BLUE_CREST -> listOf(
        Color(0xFF1D4ED8),
        Color(0xFF60A5FA),
        ChampionshipGold,
        Color(0xFFFAF8F2)
      )
      tier == EventTier.TEAM_CUP && winningSide == TeamSide.GOLD_SOVEREIGN -> listOf(
        ChampionshipGold,
        Color(0xFFF59E0B),
        Color(0xFFFEF3C7),
        Color(0xFFFAF8F2)
      )
      tier == EventTier.TEAM_CUP -> listOf(
        Color(0xFF1D4ED8),
        ChampionshipGold,
        ChampagneWash,
        Color(0xFFFAF8F2)
      )
      else -> listOf(
        AugustaEmerald,
        WimbledonPurple,
        ChampionshipGold,
        Color(0xFFF59E0B),
        Color(0xFFFAF8F2)
      )
    }
  }

  val particles = remember(triggerKey, palette) {
    val rng = Random(triggerKey.hashCode())
    List(72) { idx ->
      val originLeft = idx % 2 == 0
      val angle = if (originLeft) {
        -PI * (0.18 + rng.nextDouble() * 0.34)
      } else {
        -PI * (0.48 + rng.nextDouble() * 0.34)
      }
      val speed = 0.42f + rng.nextFloat() * 0.65f
      ConfettiParticle(
        startXFrac = if (originLeft) 0.14f + rng.nextFloat() * 0.24f else 0.62f + rng.nextFloat() * 0.24f,
        startYFrac = 0.26f + rng.nextFloat() * 0.14f,
        vx = (cos(angle) * speed).toFloat() * (if (originLeft) 1f else -1f).let { dir ->
          // Fan outward and inward across the screen
          if (rng.nextFloat() < 0.65f) dir else -dir * 0.55f
        },
        vy = (sin(angle) * speed).toFloat() - 0.18f,
        sizeDp = 5f + rng.nextFloat() * 6f,
        isRibbon = idx % 3 != 0,
        color = palette[idx % palette.size],
        baseRotation = rng.nextFloat() * 360f,
        spinRate = (rng.nextFloat() - 0.5f) * 420f,
        phase = rng.nextFloat() * 6.28f
      )
    }
  }

  var elapsedSec by remember(triggerKey) { mutableFloatStateOf(0f) }

  LaunchedEffect(triggerKey) {
    val startNanos = withFrameNanos { it }
    while (elapsedSec < 4.2f) {
      val now = withFrameNanos { it }
      elapsedSec = ((now - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
    }
  }

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas
    val t = elapsedSec
    val gravity = 0.62f
    val fade = when {
      t < 2.6f -> 1f
      t >= 4.1f -> 0f
      else -> (1f - (t - 2.6f) / 1.5f).coerceIn(0f, 1f)
    }
    if (fade <= 0.01f) return@Canvas

    particles.forEach { p ->
      val driftX = sin(t * 2.8f + p.phase) * 0.025f
      val xFrac = p.startXFrac + p.vx * t * 0.68f + driftX
      val yFrac = p.startYFrac + p.vy * t + 0.5f * gravity * t * t
      if (yFrac > 1.08f || xFrac < -0.08f || xFrac > 1.08f) return@forEach

      val cx = xFrac * w
      val cy = yFrac * h
      val s = p.sizeDp * density
      val rot = p.baseRotation + p.spinRate * t
      val alpha = fade * (0.78f + 0.22f * cos(t * 6f + p.phase))

      rotate(degrees = rot, pivot = Offset(cx, cy)) {
        if (p.isRibbon) {
          drawRoundRect(
            color = p.color.copy(alpha = alpha),
            topLeft = Offset(cx - s * 0.7f, cy - s * 0.3f),
            size = Size(s * 1.4f, s * 0.6f),
            cornerRadius = CornerRadius(2f, 2f)
          )
        } else {
          drawCircle(
            color = p.color.copy(alpha = alpha),
            radius = s * 0.42f,
            center = Offset(cx, cy)
          )
        }
      }
    }
  }
}
