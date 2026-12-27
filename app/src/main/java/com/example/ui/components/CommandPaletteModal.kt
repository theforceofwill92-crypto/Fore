package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GolfCourse
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppTab
import com.example.model.CharterStatus
import com.example.model.DefectionStatus
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.IntegrityCaseStatus
import com.example.model.RenewalStatus
import com.example.model.RivalOfferStatus
import com.example.model.SportType
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertSoft
import com.example.ui.theme.AugustaDeep
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.BurnishedAmber
import com.example.ui.theme.ChampagneWash
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMintSoft
import com.example.ui.theme.WimbledonPurple
import com.example.ui.theme.WimbledonSoft

enum class CommandCategory(val label: String) {
  ALL("All"),
  RULINGS("Rulings"),
  PLAYERS("Players"),
  EVENTS("Events"),
  TABS("Tabs")
}

private data class CommandItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val badge: String,
  val category: CommandCategory,
  val icon: ImageVector,
  val accent: Color,
  val badgeBg: Color,
  val keywords: String,
  val onExecute: () -> Unit
)

/**
 * Pure fuzzy scorer: favors exact prefix, word prefix, substring match, and ordered subsequences.
 * Returns -1 when query does not match target.
 */
internal fun commandFuzzyScore(query: String, target: String): Int {
  val q = query.trim().lowercase()
  if (q.isEmpty()) return 0
  val t = target.lowercase()

  val directIdx = t.indexOf(q)
  if (directIdx == 0) return 1000 - t.length.coerceAtMost(200)
  if (directIdx > 0) {
    val atWordBoundary = t[directIdx - 1] == ' ' || t[directIdx - 1] == '•' || t[directIdx - 1] == '-'
    return (if (atWordBoundary) 850 else 680) - directIdx.coerceAtMost(150)
  }

  // Ordered subsequence fuzzy match
  var qi = 0
  var score = 400
  var lastMatch = -1
  for (ti in t.indices) {
    if (qi < q.length && t[ti] == q[qi]) {
      if (lastMatch >= 0 && ti == lastMatch + 1) score += 18
      else if (ti == 0 || t[ti - 1] == ' ') score += 12
      lastMatch = ti
      qi++
    }
  }
  return if (qi == q.length) score - (t.length / 4) else -1
}

@Composable
fun CommandPaletteModal(
  state: GameState,
  onSelectTab: (AppTab) -> Unit,
  onOpenPlayer: (String) -> Unit,
  onOpenTournament: (String) -> Unit,
  onOpenCrisisDialog: () -> Unit,
  onOpenFinanceBrands: () -> Unit,
  onSaveActiveSlot: () -> Unit,
  onRunIntegrityAudit: () -> Unit,
  onOpenSetupModal: () -> Unit,
  onDismiss: () -> Unit
) {
  var query by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(CommandCategory.ALL) }
  var highlightedIndex by remember { mutableIntStateOf(0) }
  val focusRequester = remember { FocusRequester() }
  val listState = rememberLazyListState()

  val allItems = remember(
    state.players,
    state.tournaments,
    state.activeTeamCup,
    state.pendingDecision,
    state.pendingDefections,
    state.activeBrandRenewals,
    state.pendingClubCharters,
    state.openIntegrityCases,
    state.pendingRivalOffers,
    state.currentWeek
  ) {
    buildCommandIndex(
      state = state,
      onSelectTab = onSelectTab,
      onOpenPlayer = onOpenPlayer,
      onOpenTournament = onOpenTournament,
      onOpenCrisisDialog = onOpenCrisisDialog,
      onOpenFinanceBrands = onOpenFinanceBrands,
      onSaveActiveSlot = onSaveActiveSlot,
      onRunIntegrityAudit = onRunIntegrityAudit,
      onOpenSetupModal = onOpenSetupModal
    )
  }

  val filteredItems = remember(allItems, query, selectedCategory) {
    val categoryFiltered = if (selectedCategory == CommandCategory.ALL) {
      allItems
    } else {
      allItems.filter { it.category == selectedCategory }
    }
    if (query.isBlank()) {
      categoryFiltered.take(40)
    } else {
      categoryFiltered
        .mapNotNull { item ->
          val titleScore = commandFuzzyScore(query, item.title)
          val metaScore = commandFuzzyScore(query, "${item.subtitle} ${item.keywords}")
          val best = maxOf(titleScore, if (metaScore >= 0) metaScore - 120 else -1)
          if (best >= 0) item to best else null
        }
        .sortedByDescending { it.second }
        .map { it.first }
        .take(40)
    }
  }

  LaunchedEffect(filteredItems.size) {
    highlightedIndex = if (filteredItems.isEmpty()) 0 else highlightedIndex.coerceIn(0, filteredItems.lastIndex)
  }

  LaunchedEffect(highlightedIndex) {
    if (filteredItems.isNotEmpty() && highlightedIndex in filteredItems.indices) {
      listState.animateScrollToItem(highlightedIndex)
    }
  }

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }

  val handleKey: (androidx.compose.ui.input.key.KeyEvent) -> Boolean = { event ->
    if (event.type == KeyEventType.KeyDown) {
      when (event.key) {
        Key.Escape -> {
          onDismiss()
          true
        }
        Key.DirectionDown -> {
          if (filteredItems.isNotEmpty()) {
            highlightedIndex = (highlightedIndex + 1) % filteredItems.size
          }
          true
        }
        Key.DirectionUp -> {
          if (filteredItems.isNotEmpty()) {
            highlightedIndex = if (highlightedIndex <= 0) filteredItems.lastIndex else highlightedIndex - 1
          }
          true
        }
        Key.Enter, Key.NumPadEnter -> {
          filteredItems.getOrNull(highlightedIndex)?.let { item ->
            item.onExecute()
            onDismiss()
          }
          true
        }
        else -> false
      }
    } else false
  }

  val rulingCount = remember(allItems) { allItems.count { it.category == CommandCategory.RULINGS } }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .heightIn(max = 640.dp)
        .onPreviewKeyEvent(handleKey)
        .testTag("command_palette_modal"),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.5.dp, ChampionshipGold.copy(alpha = 0.7f)),
      shadowElevation = 14.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Luxury Command Header
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(AugustaDeep)
            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Search,
              contentDescription = null,
              tint = ChampionshipGold,
              modifier = Modifier.size(18.dp)
            )
            Column {
              Text(
                text = "COMMISSIONER COMMAND",
                style = MaterialTheme.typography.labelLarge.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.8.sp
                ),
                color = Color.White
              )
              Text(
                text = "Players, events, pending rulings & quick jumps",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f)
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("command_palette_close")
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close command palette",
              tint = Color.White
            )
          }
        }

        // Instant Search Field
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedTextField(
            value = query,
            onValueChange = {
              query = it
              highlightedIndex = 0
            },
            placeholder = {
              Text(
                "Jump to player, major, ruling, or tab...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = AugustaEmerald
              )
            },
            trailingIcon = {
              if (query.isNotEmpty()) {
                IconButton(onClick = { query = ""; highlightedIndex = 0 }) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = ChampionshipGold,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(
              onGo = {
                filteredItems.getOrNull(highlightedIndex)?.let { item ->
                  item.onExecute()
                  onDismiss()
                }
              }
            ),
            modifier = Modifier
              .fillMaxWidth()
              .focusRequester(focusRequester)
              .testTag("command_palette_input")
          )

          // Category Filter Chips
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            CommandCategory.entries.forEach { cat ->
              val selected = selectedCategory == cat
              val label = if (cat == CommandCategory.RULINGS && rulingCount > 0) {
                "${cat.label} ($rulingCount)"
              } else {
                cat.label
              }
              Surface(
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    selectedCategory = cat
                    highlightedIndex = 0
                  }
                  .testTag("command_cat_${cat.name.lowercase()}"),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) AugustaEmerald else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                  1.dp,
                  if (selected) ChampionshipGold else MaterialTheme.colorScheme.outlineVariant
                )
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                  )
                }
              }
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Results List
        if (filteredItems.isEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 36.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.size(32.dp)
            )
            Text(
              text = "No matching commands or athletes",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "Try searching a player name, Major, Rival, Charter, or tab.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        } else {
          LazyColumn(
            state = listState,
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f, fill = false),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            itemsIndexed(filteredItems, key = { _, item -> item.id }) { idx, item ->
              val isHighlighted = idx == highlightedIndex
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 52.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    item.onExecute()
                    onDismiss()
                  }
                  .testTag("cmd_item_${item.id}"),
                shape = RoundedCornerShape(12.dp),
                color = if (isHighlighted) {
                  ChampagneWash.copy(alpha = 0.85f)
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                border = BorderStroke(
                  width = if (isHighlighted) 1.5.dp else 1.dp,
                  color = if (isHighlighted) ChampionshipGold else Color.Transparent
                )
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(34.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(item.badgeBg),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = item.icon,
                      contentDescription = null,
                      tint = item.accent,
                      modifier = Modifier.size(18.dp)
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.SemiBold
                      ),
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = item.subtitle,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(item.badgeBg)
                      .padding(horizontal = 7.dp, vertical = 3.dp)
                  ) {
                    Text(
                      text = item.badge,
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                      ),
                      color = item.accent,
                      maxLines = 1
                    )
                  }
                }
              }
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Subtle Footer Hints
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "↑↓ Navigate  •  ↵ Jump  •  Esc Close",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontSize = 10.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = "${filteredItems.size} result${if (filteredItems.size == 1) "" else "s"}",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp
            ),
            color = AugustaEmerald
          )
        }
      }
    }
  }
}

private fun buildCommandIndex(
  state: GameState,
  onSelectTab: (AppTab) -> Unit,
  onOpenPlayer: (String) -> Unit,
  onOpenTournament: (String) -> Unit,
  onOpenCrisisDialog: () -> Unit,
  onOpenFinanceBrands: () -> Unit,
  onSaveActiveSlot: () -> Unit,
  onRunIntegrityAudit: () -> Unit,
  onOpenSetupModal: () -> Unit
): List<CommandItem> = buildList {
  val playerNames = state.players.associateBy({ it.id }, { it.name })

  // 1. Pending Rulings (highest urgency first)
  state.pendingDecision?.let { dec ->
    add(
      CommandItem(
        id = "ruling_crisis_${dec.id}",
        title = dec.title,
        subtitle = "${dec.category.label} Crisis • ${dec.options.size} rulings pending",
        badge = "CRISIS",
        category = CommandCategory.RULINGS,
        icon = Icons.Default.Warning,
        accent = AlertCrimson,
        badgeBg = AlertSoft,
        keywords = "crisis ruling decision urgent ${dec.category.label} ${dec.description}",
        onExecute = onOpenCrisisDialog
      )
    )
  }

  state.pendingRivalOffers
    .filter { it.status == RivalOfferStatus.PENDING }
    .forEach { offer ->
      val pName = playerNames[offer.playerId] ?: offer.playerId
      add(
        CommandItem(
          id = "ruling_rival_${offer.id}",
          title = "Rival Poach: $pName",
          subtitle = "${state.rivalTour.name} offer • Bonus $${offer.guaranteedBonus / 1_000_000L}M",
          badge = "RIVAL",
          category = CommandCategory.RULINGS,
          icon = Icons.Default.CompareArrows,
          accent = AlertCrimson,
          badgeBg = AlertSoft,
          keywords = "rival breakaway poach defection offer sovereign $pName",
          onExecute = { onSelectTab(AppTab.RIVAL) }
        )
      )
    }

  state.openIntegrityCases
    .filter { it.status == IntegrityCaseStatus.OPEN }
    .forEach { ic ->
      val pName = playerNames[ic.playerId] ?: ic.playerId
      add(
        CommandItem(
          id = "ruling_integrity_${ic.id}",
          title = "Integrity Case: $pName",
          subtitle = "${ic.category.label} • Evidence ${ic.evidenceStrength}%",
          badge = "RULES",
          category = CommandCategory.RULINGS,
          icon = Icons.Default.Shield,
          accent = WimbledonPurple,
          badgeBg = WimbledonSoft,
          keywords = "integrity case fine suspend rules discipline ${ic.category.label} $pName",
          onExecute = { onSelectTab(AppTab.RULES) }
        )
      )
    }

  state.pendingDefections
    .filter { it.status == DefectionStatus.PENDING }
    .forEach { def ->
      val pName = playerNames[def.playerId] ?: def.playerId
      add(
        CommandItem(
          id = "ruling_defect_${def.id}",
          title = "Brand Defection: $pName",
          subtitle = "${def.category.shortLabel} • ${def.reason.label}",
          badge = "BRAND",
          category = CommandCategory.RULINGS,
          icon = Icons.Default.Gavel,
          accent = BurnishedAmber,
          badgeBg = ChampagneWash,
          keywords = "brand defection sponsor gear buyout $pName ${def.category.label}",
          onExecute = onOpenFinanceBrands
        )
      )
    }

  state.activeBrandRenewals
    .filter { it.status == RenewalStatus.OPEN }
    .forEach { ren ->
      val bName = state.brands.firstOrNull { it.id == ren.brandId }?.name ?: ren.brandId
      add(
        CommandItem(
          id = "ruling_renewal_${ren.id}",
          title = "Brand Renewal: $bName",
          subtitle = "${ren.category.shortLabel} • ${ren.proposedYears} yr talk open",
          badge = "RENEW",
          category = CommandCategory.RULINGS,
          icon = Icons.Default.AccountBalance,
          accent = ChampionshipGold,
          badgeBg = ChampagneWash,
          keywords = "brand renewal contract sponsor deal $bName ${ren.category.label}",
          onExecute = onOpenFinanceBrands
        )
      )
    }

  state.pendingClubCharters
    .filter { it.status == CharterStatus.PENDING }
    .forEach { ch ->
      val vName = state.venueById(ch.venueId)?.name ?: ch.venueId
      add(
        CommandItem(
          id = "ruling_charter_${ch.id}",
          title = "Club Charter: $vName",
          subtitle = "${ch.demandType.label} • Wk ${ch.week}",
          badge = "CLUB",
          category = CommandCategory.RULINGS,
          icon = Icons.Default.Stadium,
          accent = BurnishedAmber,
          badgeBg = ChampagneWash,
          keywords = "club charter board demand venue $vName ${ch.demandType.label}",
          onExecute = { onSelectTab(AppTab.TOUR) }
        )
      )
    }

  // 2. Navigation Tabs + Quick Actions
  val tabSpecs = listOf(
    Triple(AppTab.HQ, "Dashboard & Weekly Advance", Icons.Default.Home),
    Triple(AppTab.TOUR, "Schedule, Rankings & Club Setup", Icons.Default.EmojiEvents),
    Triple(AppTab.MEDIA, "Broadcast Auctions & Crossovers", Icons.Default.LiveTv),
    Triple(AppTab.RULES, "Rules Congress & Integrity Unit", Icons.Default.Gavel),
    Triple(AppTab.RIVAL, "Rival Breakaway Tour Desk", Icons.Default.CompareArrows),
    Triple(AppTab.CLUBS, "Country Club Estates & Upgrades", Icons.Default.Stadium),
    Triple(AppTab.FINANCE, "Treasury, Deals & Sponsor Brands", Icons.Default.AccountBalance),
    Triple(AppTab.LEGACY, "Records, Hall of Fame & Save Vault", Icons.Default.WorkspacePremium)
  )
  tabSpecs.forEach { (tab, subtitle, icon) ->
    add(
      CommandItem(
        id = "tab_${tab.name.lowercase()}",
        title = "${tab.label} Tab",
        subtitle = subtitle,
        badge = "TAB",
        category = CommandCategory.TABS,
        icon = icon,
        accent = AugustaEmerald,
        badgeBg = TelemetryMintSoft,
        keywords = "tab navigate jump ${tab.label} $subtitle",
        onExecute = { onSelectTab(tab) }
      )
    )
  }

  add(
    CommandItem(
      id = "action_save_slot",
      title = "Save Active Career Slot",
      subtitle = "Commit verified atomic backup to disk",
      badge = "SAVE",
      category = CommandCategory.TABS,
      icon = Icons.Default.Save,
      accent = AugustaEmerald,
      badgeBg = TelemetryMintSoft,
      keywords = "save backup slot persist vault",
      onExecute = onSaveActiveSlot
    )
  )
  add(
    CommandItem(
      id = "action_run_audit",
      title = "Run Season Integrity Audit",
      subtitle = "Prune orphans, clamp ratings & rebuild ranks 1..N",
      badge = "AUDIT",
      category = CommandCategory.TABS,
      icon = Icons.Default.Bolt,
      accent = ChampionshipGold,
      badgeBg = ChampagneWash,
      keywords = "audit integrity repair clamp ranks health",
      onExecute = onRunIntegrityAudit
    )
  )
  add(
    CommandItem(
      id = "action_open_setup",
      title = "New League Setup & Save Slots",
      subtitle = "Launch career in Slot 1, 2, or 3",
      badge = "SETUP",
      category = CommandCategory.TABS,
      icon = Icons.Default.Tune,
      accent = WimbledonPurple,
      badgeBg = WimbledonSoft,
      keywords = "new league setup wizard slot career load",
      onExecute = onOpenSetupModal
    )
  )

  // 3. Active Team Cup + Live / Upcoming Tournaments
  state.activeTeamCup?.let { cup ->
    val eventName = state.tournaments.firstOrNull { it.id == cup.tournamentId }?.name ?: "Team Cup"
    add(
      CommandItem(
        id = "teamcup_${cup.tournamentId}",
        title = eventName,
        subtitle = "Active Team Cup • Blue ${cup.blueScore} – Gold ${cup.goldScore} • Day ${cup.activeDay}",
        badge = "CUP",
        category = CommandCategory.EVENTS,
        icon = Icons.Default.EmojiEvents,
        accent = ChampionshipGold,
        badgeBg = ChampagneWash,
        keywords = "team cup ryder laver ${cup.sport.label} $eventName",
        onExecute = { onOpenTournament(cup.tournamentId) }
      )
    )
  }

  state.tournaments
    .filter { it.status != EventStatus.COMPLETE }
    .sortedWith(compareBy<com.example.model.Tournament> { if (it.status == EventStatus.ACTIVE) 0 else 1 }.thenBy { it.week })
    .forEach { t ->
      val venueName = state.venueById(t.venueId)?.name ?: t.venueId
      val isMajor = t.tier == EventTier.MAJOR_SLAM
      val isTeamCup = t.tier == EventTier.TEAM_CUP
      val badge = when {
        t.status == EventStatus.ACTIVE -> "LIVE"
        isMajor -> "MAJOR"
        isTeamCup -> "CUP"
        else -> "WK ${t.week}"
      }
      add(
        CommandItem(
          id = "event_${t.id}",
          title = t.name,
          subtitle = "Week ${t.week} • ${t.sport.label} • $venueName",
          badge = badge,
          category = CommandCategory.EVENTS,
          icon = if (t.sport == SportType.GOLF) Icons.Default.GolfCourse else Icons.Default.SportsTennis,
          accent = when {
            isMajor -> ChampionshipGold
            t.sport == SportType.GOLF -> AugustaEmerald
            else -> WimbledonPurple
          },
          badgeBg = when {
            isMajor -> ChampagneWash
            t.sport == SportType.GOLF -> TelemetryMintSoft
            else -> WimbledonSoft
          },
          keywords = "tournament event ${t.sport.label} ${t.tier.label} $venueName week ${t.week}",
          onExecute = { onOpenTournament(t.id) }
        )
      )
    }

  // 4. All Active Players (opens Player Dossier)
  state.players
    .filter { !it.retired }
    .sortedWith(compareBy<com.example.model.Player> { it.worldRank }.thenBy { it.sport.name })
    .forEach { p ->
      val statusTag = when {
        p.bannedFromMajors -> " • BANNED"
        p.onRivalTour -> " • RIVAL"
        p.suspendedWeeksRemaining > 0 -> " • SUSP"
        else -> ""
      }
      add(
        CommandItem(
          id = "player_${p.id}",
          title = p.name,
          subtitle = "#${p.worldRank} ${p.division.label} ${p.sport.label} • OVR ${p.overallRating} • ${p.countryCode}$statusTag",
          badge = "#${p.worldRank}",
          category = CommandCategory.PLAYERS,
          icon = if (p.sport == SportType.GOLF) Icons.Default.GolfCourse else Icons.Default.SportsTennis,
          accent = if (p.sport == SportType.GOLF) AugustaEmerald else WimbledonPurple,
          badgeBg = if (p.sport == SportType.GOLF) TelemetryMintSoft else WimbledonSoft,
          keywords = "${p.name} ${p.countryCode} ${p.sport.label} ${p.division.label} ${p.archetype} player dossier",
          onExecute = { onOpenPlayer(p.id) }
        )
      )
    }
}
