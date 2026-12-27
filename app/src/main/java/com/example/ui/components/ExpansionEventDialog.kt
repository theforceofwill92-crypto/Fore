package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.FinanceEngine
import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.SportType
import com.example.model.TourDivision
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WimbledonPurple

@Composable
fun ExpansionEventDialog(
  state: GameState,
  onCreateEvent: (
    name: String,
    sport: SportType,
    division: TourDivision,
    tier: EventTier,
    venueId: String,
    week: Int,
    purse: Long
  ) -> Boolean,
  onDismiss: () -> Unit
) {
  val openWeeks = remember(state.tournaments, state.maxWeeks) {
    val used = state.tournaments.map { it.week }.toSet()
    (1..state.maxWeeks).filter { it !in used }
  }

  var name by remember { mutableStateOf("Emerald Invitational") }
  var sport by remember { mutableStateOf(SportType.GOLF) }
  var division by remember { mutableStateOf(TourDivision.COMBINED) }
  var tier by remember { mutableStateOf(EventTier.SIGNATURE_1000) }
  var selectedWeek by remember(openWeeks) { mutableIntStateOf(openWeeks.firstOrNull() ?: 1) }
  var purseMillions by remember { mutableFloatStateOf(3.5f) }

  val matchingVenues = remember(sport, state.venues) {
    state.venues.filter { if (sport == SportType.GOLF) it.supportsGolf else it.supportsTennis }
  }
  var selectedVenueId by remember(matchingVenues) {
    mutableStateOf(matchingVenues.firstOrNull()?.id ?: "")
  }

  val charterFee = when (tier) {
    EventTier.TOUR_500 -> 400_000L
    EventTier.SIGNATURE_1000 -> 750_000L
    EventTier.TEAM_CUP -> 900_000L
    EventTier.MAJOR_SLAM -> 1_200_000L
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .heightIn(max = 680.dp),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f))
    ) {
      Column {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(if (sport == SportType.GOLF) AugustaEmerald else WimbledonPurple)
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            MajorGoldTag("EXPANSION CHARTER")
            Text(
              "Add Expansion Event",
              style = MaterialTheme.typography.headlineSmall,
              color = Color.White
            )
            Text(
              "${openWeeks.size} open weeks remaining in Season ${state.seasonYear}",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.85f)
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
          }
        }

        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Tournament Name") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("expansion_event_name_input")
          )

          Text("SPORT & DIVISION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SportType.entries.forEach { s ->
              FilterChip(
                selected = sport == s,
                onClick = { sport = s },
                label = { Text(s.label) },
                modifier = Modifier.testTag("expansion_sport_${s.name.lowercase()}")
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TourDivision.entries.forEach { d ->
              FilterChip(
                selected = division == d,
                onClick = { division = d },
                label = { Text(d.label) }
              )
            }
          }

          Text("EVENT TIER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            EventTier.entries.forEach { t ->
              FilterChip(
                selected = tier == t,
                onClick = { tier = t },
                label = { Text(t.label) }
              )
            }
          }

          Text("OPEN CALENDAR WEEK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          if (openWeeks.isEmpty()) {
            Text("All 44 weeks are currently booked.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          } else {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              openWeeks.forEach { wk ->
                FilterChip(
                  selected = selectedWeek == wk,
                  onClick = { selectedWeek = wk },
                  label = { Text("W$wk") },
                  modifier = Modifier.testTag("expansion_week_$wk")
                )
              }
            }
          }

          Text("HOST VENUE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            matchingVenues.forEach { v ->
              FilterChip(
                selected = selectedVenueId == v.id,
                onClick = { selectedVenueId = v.id },
                label = { Text(v.name) }
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("Starting Purse", style = MaterialTheme.typography.titleSmall)
            Text(
              FinanceEngine.formatMoneyCompact((purseMillions * 1_000_000L).toLong()),
              style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
              color = ChampionshipGold
            )
          }
          Slider(
            value = purseMillions,
            onValueChange = { purseMillions = it },
            valueRange = 1.5f..10.0f,
            steps = 16,
            colors = SliderDefaults.colors(
              thumbColor = ChampionshipGold,
              activeTrackColor = if (sport == SportType.GOLF) AugustaEmerald else WimbledonPurple
            )
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("Charter Launch Fee", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              FinanceEngine.formatMoneyCompact(charterFee),
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
              color = AugustaEmerald
            )
          }
          Button(
            onClick = {
              val ok = onCreateEvent(
                name,
                sport,
                division,
                tier,
                selectedVenueId,
                selectedWeek,
                (purseMillions * 1_000_000L).toLong()
              )
              if (ok) onDismiss()
            },
            enabled = openWeeks.isNotEmpty() && selectedVenueId.isNotBlank() && name.isNotBlank(),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("confirm_expansion_event_button"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = Color.White)
          ) {
            Text("Create Expansion Event", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
          }
        }
      }
    }
  }
}
