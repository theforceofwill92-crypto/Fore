package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EventStatus
import com.example.model.SportType
import com.example.model.TennisSurface
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.BurnishedAmber
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ClaySoft
import com.example.ui.theme.ClayTerracotta
import com.example.ui.theme.GrassEmerald
import com.example.ui.theme.HardBlue
import com.example.ui.theme.HardSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMint
import com.example.ui.theme.TelemetryMintSoft
import com.example.ui.theme.WimbledonPurple
import com.example.ui.theme.WimbledonSoft

@Composable
fun SportBadge(sport: SportType, modifier: Modifier = Modifier) {
  val bg = if (sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
  val label = if (sport == SportType.GOLF) "GOLF" else "TENNIS"
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(4.dp))
      .background(bg)
      .padding(horizontal = 7.dp, vertical = 3.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = Color.White,
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp
      ),
      maxLines = 1
    )
  }
}

@Composable
fun SurfacePill(surface: TennisSurface, modifier: Modifier = Modifier) {
  val (bg, fg) = when (surface) {
    TennisSurface.CLAY -> ClaySoft to ClayTerracotta
    TennisSurface.GRASS -> TelemetryMintSoft to GrassEmerald
    TennisSurface.HARD -> HardSoft to HardBlue
  }
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(4.dp))
      .background(bg)
      .padding(horizontal = 7.dp, vertical = 3.dp)
  ) {
    Text(
      text = surface.label.uppercase(),
      color = fg,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      maxLines = 1
    )
  }
}

@Composable
fun StatusPill(status: EventStatus, modifier: Modifier = Modifier) {
  val (bg, fg, dot) = when (status) {
    EventStatus.ACTIVE -> Triple(ChampagneWash, Color(0xFF92400E), ChampionshipGold)
    EventStatus.COMPLETE -> Triple(TelemetryMintSoft, AugustaEmerald, TelemetryMint)
    EventStatus.UPCOMING -> Triple(
      MaterialTheme.colorScheme.surfaceVariant,
      MaterialTheme.colorScheme.onSurfaceVariant,
      MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(999.dp))
      .background(bg)
      .padding(horizontal = 8.dp, vertical = 3.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp)
  ) {
    Box(
      modifier = Modifier
        .size(6.dp)
        .clip(CircleShape)
        .background(dot)
    )
    Text(
      text = status.label.uppercase(),
      color = fg,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      maxLines = 1
    )
  }
}

@Composable
fun MajorGoldTag(text: String = "MAJOR", modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(4.dp))
      .background(
        Brush.horizontalGradient(listOf(ChampionshipGold, BurnishedAmber))
      )
      .padding(horizontal = 7.dp, vertical = 3.dp)
  ) {
    Text(
      text = text,
      color = Color.White,
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp
      ),
      maxLines = 1
    )
  }
}

@Composable
fun KpiTelemetryCard(
  label: String,
  value: String,
  subtext: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    tonalElevation = 1.dp
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = label.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Box(
          modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(15.dp)
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.copy(
          fontFamily = JetBrainsMonoFamily,
          fontFeatureSettings = "tnum",
          fontWeight = FontWeight.Bold,
          fontSize = 19.sp
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1
      )
      Text(
        text = subtext,
        style = MaterialTheme.typography.bodySmall,
        color = accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun ApprovalArcGauge(
  value: Int,
  modifier: Modifier = Modifier,
  sizeDp: Dp = 84.dp,
  trackColor: Color = Color.White.copy(alpha = 0.18f)
) {
  val clamped = value.coerceIn(0, 100)
  val arcColor = when {
    clamped >= 75 -> TelemetryMint
    clamped >= 50 -> BurnishedAmber
    else -> Color(0xFFF87171)
  }
  Box(modifier = modifier.size(sizeDp), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val stroke = 8.dp.toPx()
      val inset = stroke / 2f
      val arcSize = Size(size.width - stroke, size.height - stroke)
      drawArc(
        color = trackColor,
        startAngle = 135f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = stroke, cap = StrokeCap.Round)
      )
      drawArc(
        color = arcColor,
        startAngle = 135f,
        sweepAngle = 270f * (clamped / 100f),
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = stroke, cap = StrokeCap.Round)
      )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "$clamped",
        style = MaterialTheme.typography.titleLarge.copy(
          fontFamily = JetBrainsMonoFamily,
          fontFeatureSettings = "tnum",
          fontWeight = FontWeight.Bold
        ),
        color = Color.White
      )
      Text(
        text = "APPR",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        color = Color.White.copy(alpha = 0.72f)
      )
    }
  }
}

@Composable
fun SparklineChart(
  values: List<Double>,
  lineColor: Color,
  modifier: Modifier = Modifier
) {
  val safeValues = if (values.size >= 2) values else listOf(values.firstOrNull() ?: 0.0, values.firstOrNull() ?: 0.0)
  val minVal = safeValues.minOrNull() ?: 0.0
  val maxVal = safeValues.maxOrNull() ?: 1.0
  val span = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val padY = 4.dp.toPx()
    val usableH = (h - padY * 2f).coerceAtLeast(1f)
    val stepX = w / (safeValues.size - 1).coerceAtLeast(1)

    val points = safeValues.mapIndexed { idx, v ->
      val x = idx * stepX
      val norm = ((v - minVal) / span).toFloat()
      val y = padY + usableH * (1f - norm)
      Offset(x, y)
    }

    val linePath = Path().apply {
      moveTo(points.first().x, points.first().y)
      points.drop(1).forEach { lineTo(it.x, it.y) }
    }

    val fillPath = Path().apply {
      addPath(linePath)
      lineTo(points.last().x, h)
      lineTo(points.first().x, h)
      close()
    }

    drawPath(
      path = fillPath,
      brush = Brush.verticalGradient(
        colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
      )
    )
    drawPath(
      path = linePath,
      color = lineColor,
      style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
    )
    val last = points.last()
    drawCircle(color = lineColor, radius = 4.dp.toPx(), center = last)
    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = last)
  }
}

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  trailing: (@Composable () -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      if (!subtitle.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
    if (trailing != null) {
      Spacer(modifier = Modifier.width(8.dp))
      trailing()
    }
  }
}

@Composable
fun AttributeBarRow(
  label: String,
  value: Int,
  barColor: Color,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(84.dp),
      maxLines = 1
    )
    Box(
      modifier = Modifier
        .weight(1f)
        .height(7.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth((value / 100f).coerceIn(0f, 1f))
          .height(7.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(barColor)
      )
    }
    Text(
      text = value.toString(),
      style = MaterialTheme.typography.labelMedium.copy(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold
      ),
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.width(28.dp)
    )
  }
}
