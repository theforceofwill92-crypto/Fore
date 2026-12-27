package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Stadium
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.example.engine.FinanceEngine
import com.example.engine.GameEngine
import com.example.engine.TeamCupEngine
import com.example.model.AppTab
import com.example.model.CommissionerDecision
import com.example.model.DecisionCategory
import com.example.model.GameState
import com.example.model.Player
import com.example.model.SaveHealthState
import com.example.model.SaveStatusSnapshot
import com.example.model.SportType
import com.example.ui.components.CommandPaletteModal
import com.example.ui.components.DebugDrawerSheet
import com.example.ui.components.DecisionDialog
import com.example.ui.components.PlayerDetailDialog
import com.example.ui.components.SeasonRecapDialog
import com.example.ui.components.SetupModal
import com.example.ui.components.TournamentDetailDialog
import com.example.ui.components.TrophyRevealModal
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.GovernanceView
import com.example.ui.screens.LegacyArchiveScreen
import com.example.ui.screens.MediaCrossoverView
import com.example.ui.screens.RivalTourView
import com.example.ui.screens.TourScreen
import com.example.ui.screens.VenuesScreen
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AugustaEmerald
import com.example.ui.theme.BurnishedAmber
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TelemetryMint
import com.example.viewmodel.GameViewModel

private data class NavDestination(
  val tab: AppTab,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector
)

private val destinations = listOf(
  NavDestination(AppTab.HQ, "HQ", Icons.Filled.Home, Icons.Outlined.Home),
  NavDestination(AppTab.TOUR, "Tour", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
  NavDestination(AppTab.MEDIA, "Media", Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
  NavDestination(AppTab.RULES, "Rules", Icons.Filled.Gavel, Icons.Outlined.Gavel),
  NavDestination(AppTab.RIVAL, "Rival", Icons.Filled.CompareArrows, Icons.Outlined.CompareArrows),
  NavDestination(AppTab.CLUBS, "Clubs", Icons.Filled.Stadium, Icons.Outlined.Stadium),
  NavDestination(AppTab.FINANCE, "Finance", Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance),
  NavDestination(AppTab.LEGACY, "Legacy", Icons.Filled.WorkspacePremium, Icons.Outlined.WorkspacePremium)
)

@Composable
fun GildedTourApp(viewModel: GameViewModel = viewModel()) {
  val ui by viewModel.uiState.collectAsStateWithLifecycle()
  val state = ui.gameState
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  var showDebugDrawer by remember { mutableStateOf(false) }

  LaunchedEffect(ui.toastNonce) {
    ui.toastMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearToast()
    }
  }

  // Back returns secondary tabs to HQ before exiting
  BackHandler(enabled = ui.activeTab != AppTab.HQ && !ui.showCommandPalette) {
    viewModel.selectTab(AppTab.HQ)
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown &&
          event.key == Key.K &&
          (event.isCtrlPressed || event.isMetaPressed)
        ) {
          viewModel.setCommandPaletteVisible(!ui.showCommandPalette)
          true
        } else {
          false
        }
      }
  ) {
    val useRail = maxWidth >= 600.dp

    if (useRail) {
      Row(modifier = Modifier.fillMaxSize()) {
        NavigationRail(
          modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
          containerColor = MaterialTheme.colorScheme.surface
        ) {
          Spacer(modifier = Modifier.height(12.dp))
          destinations.forEach { dest ->
            val selected = ui.activeTab == dest.tab
            NavigationRailItem(
              selected = selected,
              onClick = { viewModel.selectTab(dest.tab) },
              icon = {
                Icon(
                  imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                  contentDescription = dest.label
                )
              },
              label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
              modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}")
            )
          }
        }
        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          snackbarHost = { SnackbarHost(snackbarHostState) },
          topBar = {
            BroadcastTopStrip(
              tourName = state.tourName,
              seasonYear = state.seasonYear,
              week = state.currentWeek,
              treasury = state.treasury,
              saveStatus = ui.saveStatus,
              isMuted = ui.isMuted,
              onOpenCommandPalette = { viewModel.setCommandPaletteVisible(true) },
              onTapSaveStatus = {
                scope.launch { snackbarHostState.showSnackbar(ui.saveStatus.message) }
              },
              onToggleMute = { viewModel.toggleMute() },
              onOpenDebug = { showDebugDrawer = true },
              onOpenSetup = { viewModel.setSetupModalVisible(true) }
            )
          }
        ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(top = innerPadding.calculateTopPadding()),
            contentAlignment = Alignment.TopCenter
          ) {
            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
              ScreenRouter(ui.activeTab, viewModel, innerPadding, onOpenDebugDrawer = { showDebugDrawer = true })
            }
          }
        }
      }
    } else {
      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          BroadcastTopStrip(
            tourName = state.tourName,
            seasonYear = state.seasonYear,
            week = state.currentWeek,
            treasury = state.treasury,
            saveStatus = ui.saveStatus,
            isMuted = ui.isMuted,
            onOpenCommandPalette = { viewModel.setCommandPaletteVisible(true) },
            onTapSaveStatus = {
              scope.launch { snackbarHostState.showSnackbar(ui.saveStatus.message) }
            },
            onToggleMute = { viewModel.toggleMute() },
            onOpenDebug = { showDebugDrawer = true },
            onOpenSetup = { viewModel.setSetupModalVisible(true) }
          )
        },
        bottomBar = {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
            modifier = Modifier
              .fillMaxWidth()
              .windowInsetsPadding(WindowInsets.navigationBars)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.spacedBy(2.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              destinations.forEach { dest ->
                val selected = ui.activeTab == dest.tab
                val tint = if (selected) AugustaEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                  modifier = Modifier
                    .widthIn(min = 58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { viewModel.selectTab(dest.tab) }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("nav_${dest.tab.name.lowercase()}"),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(12.dp))
                      .background(if (selected) AugustaEmerald.copy(alpha = 0.14f) else Color.Transparent)
                      .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = dest.label,
                      tint = tint,
                      modifier = Modifier.size(22.dp)
                    )
                  }
                  Text(
                    text = dest.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontSize = 10.sp,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = tint,
                    maxLines = 1,
                    softWrap = false
                  )
                }
              }
            }
          }
        }
      ) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(top = innerPadding.calculateTopPadding())
        ) {
          ScreenRouter(ui.activeTab, viewModel, innerPadding, onOpenDebugDrawer = { showDebugDrawer = true })
        }
      }
    }
  }

  // Detail Dialogs
  ui.selectedTournamentId?.let { tid ->
    state.tournaments.firstOrNull { it.id == tid }?.let { tournament ->
      TournamentDetailDialog(
        tournament = tournament,
        venue = state.venueById(tournament.venueId),
        onDismiss = { viewModel.openTournament(null) },
        onPlayNextRound = { viewModel.playNextRound(tournament.id) },
        onSimulateFullTournament = { viewModel.simulateFullTournament(tournament.id) },
        onPurseChange = { viewModel.updateEventPurse(tournament.id, it) },
        onBoostPurseBonus = {
          viewModel.adjustPurseAndVenue(
            tournamentId = tournament.id,
            newPurse = tournament.purse + 500_000L,
            investVenueCondition = false
          )
        },
        onInvestVenueCondition = {
          viewModel.adjustPurseAndVenue(
            tournamentId = tournament.id,
            newPurse = null,
            investVenueCondition = true
          )
        },
        onToggleCut = { viewModel.toggleGolfCut(tournament.id) },
        onToggleGolfFormat = { viewModel.toggleGolfFormat(tournament.id) },
        onCycleTennisFormat = { viewModel.cycleTennisFormat(tournament.id) },
        onCycleTennisSurface = { viewModel.cycleTennisSurface(tournament.id) },
        players = state.players,
        activeTeamCup = state.activeTeamCup,
        pairingHistory = state.pairingHistory,
        rivalryRecords = state.rivalryRecords,
        careerLedger = state.teamCupCareerLedger,
        undefeatedLedger = state.teamCupUndefeatedLedger,
        peakStreakNotes = state.teamCupPeakStreakNotes,
        onStartTeamCup = { bluePicks, goldPicks -> viewModel.startTeamCup(tournament.id, bluePicks, goldPicks) },
        onSimTeamCupDay = { viewModel.simTeamCupDay(tournament.id) }
      )
    }
  }

  ui.selectedPlayerId?.let { pid ->
    state.players.firstOrNull { it.id == pid }?.let { player ->
      val pMap = remember(state.players) { state.players.associateBy { it.id } }
      val activeTourBrands = remember(state.activeSponsorDeals) {
        state.activeSponsorDeals.values.filterNotNull().toSet()
      }
      val topPartner = remember(state.pairingHistory, player.id, pMap) {
        state.pairingHistory
          .filter { it.playerAId == player.id || it.playerBId == player.id }
          .maxByOrNull { it.chemistryScore }
          ?.let { rec ->
            val otherId = if (rec.playerAId == player.id) rec.playerBId else rec.playerAId
            val otherName = pMap[otherId]?.name ?: otherId
            val bonus = TeamCupEngine.chemistryBonusFromRecord(rec)
            val bonusLabel = if (bonus >= 0) "+$bonus" else "$bonus"
            "$otherName • Chem ${rec.chemistryScore} ($bonusLabel)"
          }
      }
      val topRival = remember(state.rivalryRecords, player.id, pMap) {
        state.rivalryRecords
          .filter { it.playerAId == player.id || it.playerBId == player.id }
          .maxByOrNull { it.heatLevel }
          ?.let { rec ->
            val otherId = if (rec.playerAId == player.id) rec.playerBId else rec.playerAId
            val otherName = pMap[otherId]?.name ?: otherId
            val tag = if (rec.isGrudgeMatch) " • GRUDGE" else ""
            "$otherName • Heat ${rec.heatLevel}$tag"
          }
      }
      PlayerDetailDialog(
        player = player,
        tournaments = state.tournaments,
        endorsedBrands = state.brandForPlayer(player.id),
        activeTourDealBrandIds = activeTourBrands,
        topPartnerSummary = topPartner,
        topRivalSummary = topRival,
        onOfferLoyaltyBonus = { viewModel.offerLoyaltyBonus(player.id) },
        onIssueConductFine = { viewModel.issueConductFine(player.id) },
        onDismiss = { viewModel.openPlayer(null) }
      )
    }
  }

  if (ui.showDecisionDialog) {
    state.pendingDecision?.let { decision ->
      val involvedStars = remember(decision.id, state.players) {
        selectInvolvedStars(state, decision)
      }
      DecisionDialog(
        decision = decision,
        involvedPlayers = involvedStars,
        onSelectOption = { viewModel.resolveDecision(it) },
        onDismiss = { viewModel.setDecisionDialogVisible(false) }
      )
    }
  }

  state.pendingSeasonRecap?.let { recap ->
    val offers = remember(recap.seasonYear, state.commissionerApproval, state.tourPrestige) {
      GameEngine.buildSeasonBroadcastOffers(state)
    }
    SeasonRecapDialog(
      recap = recap,
      offers = offers,
      onSelectOffer = { viewModel.applySeasonBroadcastRenewal(it) }
    )
  }

  if (showDebugDrawer) {
    DebugDrawerSheet(
      currentWeek = state.currentWeek,
      auditLog = state.auditLog,
      onRunAudit = { viewModel.runIntegrityAudit() },
      onAddTreasury = { viewModel.debugAddTreasury() },
      onFastSimToMajor = { viewModel.debugFastSimToNextMajor() },
      onPreviewSeasonRecap = { viewModel.debugTriggerSeasonRecapPreview() },
      onTriggerCrisis = { viewModel.debugTriggerCrisis(it) },
      onDismiss = { showDebugDrawer = false }
    )
  }

  if (ui.showSetupModal) {
    SetupModal(
      initialTourName = state.tourName,
      initialCommissionerName = state.commissionerName,
      saveSlots = ui.saveSlots,
      onLaunchLeague = { name, comm, focus, div, era, arch, slotId ->
        viewModel.startNewLeague(name, comm, focus, div, era, arch, slotId)
      },
      onLoadSlot = { viewModel.loadFromSlot(it) },
      onDismiss = { viewModel.setSetupModalVisible(false) }
    )
  }

  if (ui.showCommandPalette) {
    CommandPaletteModal(
      state = state,
      onSelectTab = { viewModel.selectTab(it) },
      onOpenPlayer = { viewModel.openPlayer(it) },
      onOpenTournament = { viewModel.openTournament(it) },
      onOpenCrisisDialog = { viewModel.setDecisionDialogVisible(true) },
      onOpenFinanceBrands = { viewModel.openFinanceTab(1) },
      onSaveActiveSlot = { viewModel.saveActiveOrDefaultSlot() },
      onRunIntegrityAudit = { viewModel.runIntegrityAudit() },
      onOpenSetupModal = { viewModel.setSetupModalVisible(true) },
      onDismiss = { viewModel.setCommandPaletteVisible(false) }
    )
  }

  state.pendingChampionReveal?.let { revealPayload ->
    TrophyRevealModal(
      payload = revealPayload,
      onDismiss = { viewModel.clearPendingChampionReveal() }
    )
  }
}

private fun selectInvolvedStars(state: GameState, decision: CommissionerDecision): List<Player> {
  val text = "${decision.title} ${decision.description}".lowercase()
  val golfHit = listOf("golf", "ball", "links", "greens", "fairway", "putting", "major").any { it in text }
  val tennisHit = listOf("tennis", "umpire", "hawk-eye", "court", "centre", "slam", "serve").any { it in text }
  val scoped = state.players.filter { !it.retired }.filter {
    when {
      golfHit && !tennisHit -> it.sport == SportType.GOLF
      tennisHit && !golfHit -> it.sport == SportType.TENNIS
      else -> true
    }
  }
  val sorted = when (decision.category) {
    DecisionCategory.RIVAL_TOUR -> scoped.sortedByDescending { it.rivalTourTemptation }
    DecisionCategory.INTEGRITY -> scoped.sortedByDescending { it.scandalRisk }
    else -> scoped.sortedBy { it.worldRank }
  }
  return sorted.take(3)
}

@Composable
private fun ScreenRouter(
  tab: AppTab,
  viewModel: GameViewModel,
  innerPadding: androidx.compose.foundation.layout.PaddingValues,
  onOpenDebugDrawer: () -> Unit
) {
  val ui by viewModel.uiState.collectAsStateWithLifecycle()
  val state = ui.gameState

  when (tab) {
    AppTab.HQ -> DashboardScreen(
      state = state,
      onAdvanceWeek = { viewModel.advanceWeek() },
      onOpenTournament = { viewModel.openTournament(it) },
      onPlayNextRound = { viewModel.playNextRound(it) },
      onOpenDecision = { viewModel.setDecisionDialogVisible(true) },
      onOpenPlayer = { viewModel.openPlayer(it) },
      onNavigateToTour = { viewModel.selectTab(AppTab.TOUR) },
      onNavigateToRival = { viewModel.selectTab(AppTab.RIVAL) },
      contentPadding = innerPadding
    )
    AppTab.TOUR -> TourScreen(
      state = state,
      onOpenTournament = { viewModel.openTournament(it) },
      onOpenPlayer = { viewModel.openPlayer(it) },
      onIncreasePurse = { tid, newPurse ->
        viewModel.adjustPurseAndVenue(
          tournamentId = tid,
          newPurse = newPurse,
          investVenueCondition = false
        )
      },
      onUpgradeVenueCondition = { tid ->
        viewModel.adjustPurseAndVenue(
          tournamentId = tid,
          newPurse = null,
          investVenueCondition = true
        )
      },
      onResolveCharter = { demandId, ruling ->
        viewModel.resolveClubCharter(demandId, ruling)
      },
      onApplyGolfSetup = { tid, setup ->
        viewModel.applyGolfSetup(tid, setup)
      },
      onApplyTennisSetup = { tid, setup ->
        viewModel.applyTennisSetup(tid, setup)
      },
      onShiftTournamentWeek = { tid, delta ->
        viewModel.shiftTournamentWeek(tid, delta)
      },
      onAddExpansionEvent = { name, sport, div, tier, venueId, week, purse ->
        viewModel.addExpansionEvent(name, sport, div, tier, venueId, week, purse)
      },
      contentPadding = innerPadding
    )
    AppTab.MEDIA -> MediaCrossoverView(
      state = state,
      onAcceptMediaBid = { viewModel.acceptMediaBid(it) },
      onRefreshAuctions = { viewModel.openMediaAuctions() },
      onShiftTournamentWeek = { tid, delta -> viewModel.shiftTournamentWeek(tid, delta) },
      onScheduleCrossover = { week, format, golfers, tennis ->
        viewModel.scheduleCrossoverExhibition(week, format, golfers, tennis)
      },
      onSimulateCrossover = { viewModel.simulateCrossoverExhibition(it) },
      contentPadding = innerPadding
    )
    AppTab.RULES -> GovernanceView(
      state = state,
      onConveneCongress = { viewModel.conveneRulesCongress() },
      onLobbyBloc = { ruleId, bloc, push -> viewModel.lobbyCongressBloc(ruleId, bloc, push) },
      onCallVote = { ruleId -> viewModel.castCongressVote(ruleId) },
      onResolveIntegrityCase = { caseId, ruling -> viewModel.resolveIntegrityCase(caseId, ruling) },
      contentPadding = innerPadding
    )
    AppTab.RIVAL -> RivalTourView(
      state = state,
      onRespondOffer = { offerId, action -> viewModel.respondToRivalOffer(offerId, action) },
      onOfferAmnesty = { playerId, waiveFine -> viewModel.offerReentryAmnesty(playerId, waiveFine) },
      onNegotiateMerger = { paySettlement -> viewModel.negotiateMergerTruce(paySettlement) },
      contentPadding = innerPadding
    )
    AppTab.CLUBS -> VenuesScreen(
      state = state,
      onUpgradeVenue = { vid, type -> viewModel.upgradeVenue(vid, type) },
      onAdjustTicketMultiplier = { vid, mult -> viewModel.adjustVenueTicketMultiplier(vid, mult) },
      contentPadding = innerPadding
    )
    AppTab.FINANCE -> FinanceScreen(
      state = state,
      onToggleBroadcastDeal = { viewModel.toggleBroadcastDeal(it) },
      onToggleSponsor = { viewModel.toggleSponsor(it) },
      onAcceptBrandBid = { viewModel.acceptSponsorBid(it) },
      onCounterBrandBid = { viewModel.counterSponsorBid(it) },
      onOpenBiddingWar = { viewModel.openSponsorBiddingWar(it) },
      onResolveBrandDefection = { id, ruling -> viewModel.resolveBrandDefection(id, ruling) },
      onResolveBrandRenewal = { id, decision -> viewModel.resolveBrandRenewal(id, decision) },
      subTabRequest = ui.financeSubTabRequest,
      onSubTabRequestConsumed = { viewModel.clearFinanceSubTabRequest() },
      contentPadding = innerPadding
    )
    AppTab.LEGACY -> LegacyArchiveScreen(
      state = state,
      slots = ui.saveSlots,
      onOpenPlayer = { viewModel.openPlayer(it) },
      onVoteHallOfFame = { pid, induct -> viewModel.voteHallOfFame(pid, induct) },
      onReplayInduction = { plaqueId -> viewModel.replayInductionCeremony(plaqueId) },
      onOpenDebugDrawer = onOpenDebugDrawer,
      onSaveToSlot = { viewModel.saveToSlot(it) },
      onLoadFromSlot = { viewModel.loadFromSlot(it) },
      onDeleteSlot = { viewModel.deleteSlot(it) },
      onOpenSetupWizard = { viewModel.setSetupModalVisible(true) },
      onExportJson = { viewModel.exportJsonString() },
      onImportJson = { viewModel.importJsonString(it) },
      contentPadding = innerPadding
    )
  }
}

@Composable
private fun BroadcastTopStrip(
  tourName: String,
  seasonYear: Int,
  week: Int,
  treasury: Long,
  saveStatus: SaveStatusSnapshot,
  isMuted: Boolean,
  onOpenCommandPalette: () -> Unit,
  onTapSaveStatus: () -> Unit,
  onToggleMute: () -> Unit,
  onOpenDebug: () -> Unit,
  onOpenSetup: () -> Unit
) {
  val statusDotColor = when (saveStatus.state) {
    SaveHealthState.SAVED -> TelemetryMint
    SaveHealthState.SAVING -> BurnishedAmber
    SaveHealthState.ERROR -> AlertCrimson
    SaveHealthState.IDLE -> MaterialTheme.colorScheme.outline
  }
  val statusShortLabel = when (saveStatus.state) {
    SaveHealthState.SAVED -> saveStatus.slotId?.replace("slot_", "S") ?: "Saved"
    SaveHealthState.SAVING -> "Saving"
    SaveHealthState.ERROR -> "Err!"
    SaveHealthState.IDLE -> "Live"
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surface)
      .windowInsetsPadding(WindowInsets.statusBars)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(end = 4.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Box(
            modifier = Modifier
              .size(9.dp)
              .clip(RoundedCornerShape(3.dp))
              .background(ChampionshipGold)
          )
          Text(
            text = tourName.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = "S$seasonYear W$week",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
          )
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(5.dp))
              .background(AugustaEmerald)
              .padding(horizontal = 5.dp, vertical = 1.dp)
          ) {
            Text(
              text = FinanceEngine.formatMoneyCompact(treasury),
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
              ),
              color = Color.White,
              maxLines = 1
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(6.dp))
              .clickable(onClick = onTapSaveStatus)
              .padding(horizontal = 4.dp, vertical = 2.dp)
              .testTag("header_save_status_badge")
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(statusDotColor)
            )
            Text(
              text = statusShortLabel,
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
              ),
              color = statusDotColor,
              maxLines = 1
            )
          }
        }
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onOpenCommandPalette,
          modifier = Modifier.testTag("open_command_palette_button")
        ) {
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Open Command Palette (Ctrl+K)",
            tint = AugustaEmerald,
            modifier = Modifier.size(20.dp)
          )
        }
        IconButton(
          onClick = onToggleMute,
          modifier = Modifier.testTag("sound_mute_toggle_button")
        ) {
          Icon(
            imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
            contentDescription = if (isMuted) "Unmute tour audio" else "Mute tour audio",
            tint = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else AugustaEmerald,
            modifier = Modifier.size(20.dp)
          )
        }
        IconButton(
          onClick = onOpenDebug,
          modifier = Modifier.testTag("open_top_debug_button")
        ) {
          Icon(
            imageVector = Icons.Default.BugReport,
            contentDescription = "Open Commissioner Sandbox",
            tint = ChampionshipGold,
            modifier = Modifier.size(20.dp)
          )
        }
        IconButton(
          onClick = onOpenSetup,
          modifier = Modifier.testTag("open_setup_modal_button")
        ) {
          Icon(
            imageVector = Icons.Default.Tune,
            contentDescription = "New League Setup & Save Slots",
            tint = AugustaEmerald,
            modifier = Modifier.size(20.dp)
          )
        }
      }
    }
    HorizontalDivider(color = ChampionshipGold.copy(alpha = 0.45f), thickness = 1.dp)
  }
}
