package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsGolf
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.engine.FinanceEngine
import com.example.model.CommissionerArchetype
import com.example.model.SaveSlotMeta
import com.example.model.StartingEra
import com.example.model.TourDivision
import com.example.model.TourFocus
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WimbledonPurple

@Composable
fun SetupModal(
  initialTourName: String,
  initialCommissionerName: String,
  saveSlots: List<SaveSlotMeta>,
  onLaunchLeague: (
    tourName: String,
    commissionerName: String,
    tourFocus: TourFocus,
    divisionMode: TourDivision,
    startingEra: StartingEra,
    archetype: CommissionerArchetype,
    slotId: String
  ) -> Unit,
  onLoadSlot: (String) -> Unit,
  onDismiss: () -> Unit
) {
  var activeTab by remember { mutableIntStateOf(0) } // 0 = New League, 1 = Load Slots
  var tourName by remember { mutableStateOf(initialTourName.ifBlank { "Gilded Tour" }) }
  var commissionerName by remember { mutableStateOf(initialCommissionerName.ifBlank { "Director Vance" }) }
  var tourFocus by remember { mutableStateOf(TourFocus.DUAL_COMMISSIONER) }
  var divisionMode by remember { mutableStateOf(TourDivision.COMBINED) }
  var startingEra by remember { mutableStateOf(StartingEra.MODERN_STREAMING) }
  var archetype by remember { mutableStateOf(CommissionerArchetype.CORPORATE_MOGUL) }
  var targetSlotId by remember { mutableStateOf("slot_1") }

  val previewTreasury = when (startingEra) {
    StartingEra.TRADITIONAL_PURIST -> 22_000_000L
    StartingEra.MODERN_STREAMING -> 28_500_000L
    StartingEra.GLOBAL_SUPER_TOUR -> 38_000_000L
  } + if (archetype == CommissionerArchetype.CORPORATE_MOGUL) 6_000_000L else 0L

  val previewPrestige = (when (startingEra) {
    StartingEra.TRADITIONAL_PURIST -> 78
    StartingEra.MODERN_STREAMING -> 70
    StartingEra.GLOBAL_SUPER_TOUR -> 74
  } + when (archetype) {
    CommissionerArchetype.PLAYERS_CHAMPION -> 0
    CommissionerArchetype.CORPORATE_MOGUL -> 2
    CommissionerArchetype.RULEBOOK_TRADITIONALIST -> 6
  }).coerceIn(40, 95)

  val previewApproval = (when (startingEra) {
    StartingEra.TRADITIONAL_PURIST -> 74
    StartingEra.MODERN_STREAMING -> 72
    StartingEra.GLOBAL_SUPER_TOUR -> 70
  } + when (archetype) {
    CommissionerArchetype.PLAYERS_CHAMPION -> 4
    CommissionerArchetype.CORPORATE_MOGUL -> -2
    CommissionerArchetype.RULEBOOK_TRADITIONALIST -> 2
  }).coerceIn(40, 95)

  val featuredSlots = remember(saveSlots) {
    val wanted = listOf("slot_1", "slot_2", "slot_3")
    wanted.mapNotNull { id -> saveSlots.firstOrNull { it.slotId == id } }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .heightIn(max = 720.dp),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f))
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Luxury Country Club Hero Header
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_club_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
          )
          Box(
            modifier = Modifier
              .matchParentSize()
              .background(
                Brush.verticalGradient(
                  listOf(
                    AugustaEmerald.copy(alpha = 0.72f),
                    AugustaEmerald.copy(alpha = 0.94f)
                  )
                )
              )
          )
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 12.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              MajorGoldTag("COMMISSIONER CHARTER")
              IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_setup_modal")
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Close setup wizard",
                  tint = Color.White
                )
              }
            }
            Text(
              text = "New League Setup",
              style = MaterialTheme.typography.headlineSmall,
              color = Color.White
            )
            Text(
              text = "Configure your Golf & Tennis oversight or resume a saved charter",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.85f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        // Mode Tabs: New Charter / Load Save
        TabRow(
          selectedTabIndex = activeTab,
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          contentColor = AugustaEmerald,
          indicator = { tabPositions ->
            SecondaryIndicator(
              modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
              color = ChampionshipGold
            )
          }
        ) {
          Tab(
            selected = activeTab == 0,
            onClick = { activeTab = 0 },
            modifier = Modifier
              .height(48.dp)
              .testTag("setup_tab_new"),
            text = {
              Text(
                "New Charter",
                style = MaterialTheme.typography.labelLarge,
                color = if (activeTab == 0) AugustaEmerald else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          )
          Tab(
            selected = activeTab == 1,
            onClick = { activeTab = 1 },
            modifier = Modifier
              .height(48.dp)
              .testTag("setup_tab_load"),
            text = {
              Text(
                "Load Slot",
                style = MaterialTheme.typography.labelLarge,
                color = if (activeTab == 1) AugustaEmerald else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          )
        }

        if (activeTab == 0) {
          Column(
            modifier = Modifier
              .weight(1f, fill = false)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            // 1. Commissioner Identity
            Text("COMMISSIONER PROFILE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = tourName,
                onValueChange = { tourName = it },
                label = { Text("League Name") },
                singleLine = true,
                modifier = Modifier
                  .weight(1f)
                  .testTag("setup_league_name_input")
              )
              OutlinedTextField(
                value = commissionerName,
                onValueChange = { commissionerName = it },
                label = { Text("Commissioner") },
                singleLine = true,
                modifier = Modifier
                  .weight(1f)
                  .testTag("setup_commissioner_input")
              )
            }

            // 2. Tour Focus
            Text("TOUR OVERSIGHT FOCUS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FocusSelectCard(
                label = "Golf",
                subtitle = "12 events",
                icon = Icons.Default.SportsGolf,
                accent = AugustaEmerald,
                selected = tourFocus == TourFocus.GOLF_ONLY,
                onClick = { tourFocus = TourFocus.GOLF_ONLY },
                modifier = Modifier
                  .weight(1f)
                  .testTag("setup_focus_golf")
              )
              FocusSelectCard(
                label = "Tennis",
                subtitle = "12 events",
                icon = Icons.Default.SportsTennis,
                accent = WimbledonPurple,
                selected = tourFocus == TourFocus.TENNIS_ONLY,
                onClick = { tourFocus = TourFocus.TENNIS_ONLY },
                modifier = Modifier
                  .weight(1f)
                  .testTag("setup_focus_tennis")
              )
              FocusSelectCard(
                label = "Dual Tour",
                subtitle = "24 events",
                icon = Icons.Default.EmojiEvents,
                accent = ChampionshipGold,
                selected = tourFocus == TourFocus.DUAL_COMMISSIONER,
                onClick = { tourFocus = TourFocus.DUAL_COMMISSIONER },
                modifier = Modifier
                  .weight(1f)
                  .testTag("setup_focus_dual")
              )
            }

            // 3. Division Mode
            Text("DIVISION FORMAT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TourDivision.entries.forEach { div ->
                val selected = divisionMode == div
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { divisionMode = div }
                    .testTag("setup_division_${div.name.lowercase()}"),
                  shape = RoundedCornerShape(10.dp),
                  color = if (selected) AugustaEmerald else MaterialTheme.colorScheme.surfaceVariant,
                  border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) ChampionshipGold else MaterialTheme.colorScheme.outlineVariant
                  )
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = div.label,
                      style = MaterialTheme.typography.labelLarge,
                      color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                  }
                }
              }
            }

            // 4. Starting Era
            Text("STARTING ERA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              StartingEra.entries.forEach { era ->
                OptionSelectBanner(
                  title = era.label,
                  subtitle = era.tagline,
                  selected = startingEra == era,
                  onClick = { startingEra = era },
                  modifier = Modifier.testTag("setup_era_${era.name.lowercase()}")
                )
              }
            }

            // 5. Commissioner Archetype
            Text("COMMISSIONER ARCHETYPE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              CommissionerArchetype.entries.forEach { arch ->
                val icon = when (arch) {
                  CommissionerArchetype.PLAYERS_CHAMPION -> Icons.Default.Groups
                  CommissionerArchetype.CORPORATE_MOGUL -> Icons.Default.AccountBalance
                  CommissionerArchetype.RULEBOOK_TRADITIONALIST -> Icons.Default.Gavel
                }
                OptionSelectBanner(
                  title = arch.label,
                  subtitle = arch.tagline,
                  selected = archetype == arch,
                  icon = icon,
                  onClick = { archetype = arch },
                  modifier = Modifier.testTag("setup_archetype_${arch.name.lowercase()}")
                )
              }
            }
            // 6. Save Slot Assignment (strictly isolated)
            Text("SAVE SLOT ASSIGNMENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("slot_1" to "Slot 1", "slot_2" to "Slot 2", "slot_3" to "Slot 3").forEach { (sid, label) ->
                val selected = targetSlotId == sid
                val existing = saveSlots.firstOrNull { it.slotId == sid }?.takeIf { !it.isEmpty }
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { targetSlotId = sid }
                    .testTag("setup_slot_$sid"),
                  shape = RoundedCornerShape(10.dp),
                  color = if (selected) AugustaEmerald else MaterialTheme.colorScheme.surfaceVariant,
                  border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) ChampionshipGold else MaterialTheme.colorScheme.outlineVariant
                  )
                ) {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                      text = if (existing != null) "Overwrite" else "Empty",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (selected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1
                    )
                  }
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          // Sticky Footer with Live Charter Preview & Launch CTA
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              PreviewStatPill("TREASURY", FinanceEngine.formatMoneyCompact(previewTreasury), AugustaEmerald)
              PreviewStatPill("PRESTIGE", "$previewPrestige", WimbledonPurple)
              PreviewStatPill("APPROVAL", "$previewApproval", ChampionshipGold)
            }
            Button(
              onClick = {
                onLaunchLeague(
                  tourName,
                  commissionerName,
                  tourFocus,
                  divisionMode,
                  startingEra,
                  archetype,
                  targetSlotId
                )
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("launch_league_button"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = ChampionshipGold,
                contentColor = Color.White
              )
            ) {
              Text(
                "Launch in ${targetSlotId.replace("_", " ").replaceFirstChar { it.uppercase() }}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
              )
            }
          }
        } else {
          // Load Existing Save Slots Tab
          Column(
            modifier = Modifier
              .weight(1f, fill = false)
              .verticalScroll(rememberScrollState())
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Text(
              "Select a saved commissioner slot to resume your career immediately.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            featuredSlots.forEach { slot ->
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(
                  1.dp,
                  if (slot.isActive && !slot.isEmpty) ChampionshipGold else MaterialTheme.colorScheme.outlineVariant
                )
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = if (slot.isEmpty) MaterialTheme.colorScheme.onSurfaceVariant else AugustaEmerald,
                        modifier = Modifier.size(16.dp)
                      )
                      Text(slot.label, style = MaterialTheme.typography.titleSmall)
                    }
                    if (slot.isEmpty) {
                      Text(
                        "Empty slot",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    } else {
                      Text(
                        "${slot.tourName} • S${slot.seasonYear} W${slot.currentWeek}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                      )
                      Text(
                        "${FinanceEngine.formatMoneyCompact(slot.treasury)} • Appr ${slot.approval}",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontFamily = JetBrainsMonoFamily,
                          fontWeight = FontWeight.Bold
                        ),
                        color = AugustaEmerald
                      )
                    }
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  OutlinedButton(
                    onClick = { onLoadSlot(slot.slotId) },
                    enabled = !slot.isEmpty,
                    modifier = Modifier
                      .height(48.dp)
                      .testTag("setup_load_${slot.slotId}")
                  ) {
                    Text("Load")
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
private fun FocusSelectCard(
  label: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier
      .height(82.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp)
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
      )
    }
  }
}

@Composable
private fun OptionSelectBanner(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 56.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = if (selected) AugustaEmerald.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(
      width = if (selected) 1.75.dp else 1.dp,
      color = if (selected) ChampionshipGold else MaterialTheme.colorScheme.outlineVariant
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (icon != null) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) AugustaEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
          )
        }
        Column {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      if (selected) {
        Icon(
          imageVector = Icons.Default.CheckCircle,
          contentDescription = "Selected",
          tint = ChampionshipGold,
          modifier = Modifier.size(20.dp)
        )
      }
    }
  }
}

@Composable
private fun PreviewStatPill(label: String, value: String, color: Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
      value,
      style = MaterialTheme.typography.titleSmall.copy(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold
      ),
      color = color
    )
  }
}
