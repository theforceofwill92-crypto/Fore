package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.engine.GameEngine
import com.example.engine.SaveGuard
import com.example.engine.SaveRepository
import com.example.engine.SoundFeedbackEngine
import com.example.model.AppTab
import com.example.model.BrandCategory
import com.example.model.CharterRuling
import com.example.model.CommissionerArchetype
import com.example.model.CongressBloc
import com.example.model.CongressPushType
import com.example.model.CrossoverFormat
import com.example.model.DecisionOption
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.GolfFormat
import com.example.model.GolfSetupSpec
import com.example.model.IntegrityRuling
import com.example.model.RivalOfferAction
import com.example.model.RuleId
import com.example.model.SaveHealthState
import com.example.model.SaveSlotMeta
import com.example.model.SaveStatusSnapshot
import com.example.model.SportType
import com.example.model.StartingEra
import com.example.model.TennisFormat
import com.example.model.TennisSetupSpec
import com.example.model.TennisSurface
import com.example.model.TourDivision
import com.example.model.TourFocus
import com.example.model.UpgradeType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class GameUiState(
  val gameState: GameState,
  val activeTab: AppTab = AppTab.HQ,
  val activeSlotId: String? = null,
  val saveSlots: List<SaveSlotMeta> = emptyList(),
  val saveStatus: SaveStatusSnapshot = SaveStatusSnapshot(),
  val selectedTournamentId: String? = null,
  val selectedPlayerId: String? = null,
  val showDecisionDialog: Boolean = false,
  val showSetupModal: Boolean = false,
  val showCommandPalette: Boolean = false,
  val financeSubTabRequest: Int? = null,
  val isMuted: Boolean = false,
  val toastMessage: String? = null,
  val toastNonce: Long = 0L
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

  private val saveRepo = SaveRepository(application.applicationContext)
  private val soundEngine = SoundFeedbackEngine(application.applicationContext)

  private val _uiState = MutableStateFlow(
    run {
      val pointerSlot = saveRepo.getActiveSlotId()
      val loadAttempt = pointerSlot?.let { saveRepo.loadFromSlot(it) }
      val initialLoaded = if (loadAttempt != null && loadAttempt.isSuccess) {
        SaveGuard.normalizeLeagueState(loadAttempt.getOrThrow())
      } else {
        SaveGuard.normalizeLeagueState(GameEngine.createNewGame())
      }
      val resolvedSlot = if (loadAttempt != null && loadAttempt.isSuccess) pointerSlot else null
      val initialStatus = when {
        resolvedSlot != null -> SaveStatusSnapshot(
          state = SaveHealthState.SAVED,
          slotId = resolvedSlot,
          message = "Loaded ${saveRepo.labelFor(resolvedSlot)}",
          updatedAt = initialLoaded.lastSavedTimestamp
        )
        loadAttempt != null && loadAttempt.isFailure -> SaveStatusSnapshot(
          state = SaveHealthState.ERROR,
          slotId = pointerSlot,
          message = loadAttempt.exceptionOrNull()?.message ?: "Save load error",
          updatedAt = System.currentTimeMillis()
        )
        else -> SaveStatusSnapshot(
          state = SaveHealthState.IDLE,
          slotId = null,
          message = "Unsaved session",
          updatedAt = 0L
        )
      }
      GameUiState(
        gameState = initialLoaded,
        activeSlotId = resolvedSlot,
        saveSlots = saveRepo.listSlots(resolvedSlot),
        saveStatus = initialStatus,
        isMuted = soundEngine.isMuted
      )
    }
  )
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  fun toggleMute() {
    val muted = soundEngine.toggleMute()
    _uiState.update { it.copy(isMuted = muted) }
    notify(if (muted) "Tour audio muted" else "Tour audio enabled")
  }

  private fun commitState(
    next: GameState,
    message: String? = null,
    targetSlotOverride: String? = _uiState.value.activeSlotId,
    skipDiskWrite: Boolean = false
  ) {
    val normalized = SaveGuard.normalizeLeagueState(next)
    val slotId = targetSlotOverride
    if (skipDiskWrite || slotId == null) {
      _uiState.update { current ->
        current.copy(
          gameState = normalized,
          activeSlotId = slotId,
          saveSlots = saveRepo.listSlots(slotId),
          saveStatus = if (slotId == null) {
            SaveStatusSnapshot(SaveHealthState.IDLE, null, "In-memory session", System.currentTimeMillis())
          } else current.saveStatus,
          toastMessage = message ?: current.toastMessage,
          toastNonce = if (message != null) current.toastNonce + 1L else current.toastNonce
        )
      }
      return
    }

    _uiState.update {
      it.copy(
        saveStatus = SaveStatusSnapshot(
          state = SaveHealthState.SAVING,
          slotId = slotId,
          message = "Saving ${saveRepo.labelFor(slotId)}...",
          updatedAt = System.currentTimeMillis()
        )
      )
    }

    val commitResult = saveRepo.saveToSlot(slotId, normalized, setActive = true)
    val statusSnapshot = SaveGuard.buildStatusSnapshot(commitResult, saveRepo.labelFor(slotId))
    val toastOut = if (!commitResult.ok) {
      "Save failed (${saveRepo.labelFor(slotId)}): ${commitResult.error ?: "Storage error"}"
    } else {
      message
    }
    _uiState.update { current ->
      current.copy(
        gameState = normalized,
        activeSlotId = slotId,
        saveSlots = saveRepo.listSlots(slotId),
        saveStatus = statusSnapshot,
        toastMessage = toastOut ?: current.toastMessage,
        toastNonce = if (toastOut != null) current.toastNonce + 1L else current.toastNonce
      )
    }
  }

  private fun notify(message: String) {
    _uiState.update {
      it.copy(toastMessage = message, toastNonce = it.toastNonce + 1L)
    }
  }

  fun setCommandPaletteVisible(visible: Boolean) {
    _uiState.update { it.copy(showCommandPalette = visible) }
  }

  fun openFinanceTab(subTab: Int) {
    _uiState.update { it.copy(activeTab = AppTab.FINANCE, financeSubTabRequest = subTab) }
  }

  fun clearFinanceSubTabRequest() {
    _uiState.update { it.copy(financeSubTabRequest = null) }
  }

  fun runIntegrityAudit() {
    val (audited, summary) = GameEngine.runSeasonIntegrityAudit(_uiState.value.gameState)
    soundEngine.playPointTick()
    commitState(audited, summary)
  }

  fun clearToast() {
    _uiState.update { it.copy(toastMessage = null) }
  }

  fun selectTab(tab: AppTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun openTournament(tournamentId: String?) {
    _uiState.update { it.copy(selectedTournamentId = tournamentId) }
  }

  fun openPlayer(playerId: String?) {
    _uiState.update { it.copy(selectedPlayerId = playerId) }
  }

  fun setDecisionDialogVisible(visible: Boolean) {
    _uiState.update { it.copy(showDecisionDialog = visible) }
  }

  fun setSetupModalVisible(visible: Boolean) {
    _uiState.update { it.copy(showSetupModal = visible) }
  }

  fun advanceWeek() {
    val current = _uiState.value.gameState
    if (current.pendingDecision != null) {
      _uiState.update { it.copy(showDecisionDialog = true) }
      notify("Resolve the pending Commissioner Crisis before advancing.")
      return
    }
    val (next, msg) = GameEngine.advanceWeek(current)
    val shouldOpenCrisis = next.pendingDecision != null
    _uiState.update { it.copy(showDecisionDialog = shouldOpenCrisis) }
    val newlyCompletedMajor = next.tournaments.any { t ->
      val prev = current.tournaments.firstOrNull { it.id == t.id }
      t.tier == EventTier.MAJOR_SLAM && t.status == EventStatus.COMPLETE && prev?.status != EventStatus.COMPLETE
    }
    when {
      shouldOpenCrisis -> soundEngine.playCrisisChime()
      newlyCompletedMajor || next.pendingChampionReveal != null -> soundEngine.playChampionChord()
      else -> soundEngine.playPointTick()
    }
    commitState(next, msg)
  }

  fun clearPendingChampionReveal() {
    val current = _uiState.value.gameState
    if (current.pendingChampionReveal != null) {
      commitState(GameEngine.clearPendingChampionReveal(current))
    }
  }

  fun replayInductionCeremony(plaqueId: String) {
    val current = _uiState.value.gameState
    val (next, msg) = GameEngine.replayInductionCeremony(current, plaqueId)
    if (next !== current) {
      soundEngine.playChampionChord()
      commitState(next, msg, skipDiskWrite = true)
    } else {
      notify(msg)
    }
  }

  fun applySeasonBroadcastRenewal(offer: com.example.model.SeasonBroadcastOffer) {
    val (next, msg) = GameEngine.applySeasonBroadcastRenewal(_uiState.value.gameState, offer)
    soundEngine.playChampionChord()
    commitState(next, msg)
  }

  fun voteHallOfFame(playerId: String, induct: Boolean) {
    val (next, msg) = GameEngine.voteHallOfFame(_uiState.value.gameState, playerId, induct)
    if (induct) soundEngine.playChampionChord() else soundEngine.playPointTick()
    commitState(next, msg)
  }

  fun debugTriggerCrisis(decisionId: String) {
    val (next, msg) = GameEngine.debugTriggerCrisis(_uiState.value.gameState, decisionId)
    _uiState.update { it.copy(showDecisionDialog = true) }
    soundEngine.playCrisisChime()
    commitState(next, msg)
  }

  fun debugAddTreasury() {
    val (next, msg) = GameEngine.debugAddTreasury(_uiState.value.gameState)
    commitState(next, msg)
  }

  fun debugFastSimToNextMajor() {
    val (next, msg) = GameEngine.debugFastSimToNextMajor(_uiState.value.gameState)
    commitState(next, msg)
  }

  fun debugTriggerSeasonRecapPreview() {
    val s = _uiState.value.gameState
    val golfChamp = s.golfRanking.firstOrNull()?.name ?: "TBD"
    val tennisChamp = s.tennisRanking.firstOrNull()?.name ?: "TBD"
    val seasonLedger = s.ledger.filter { it.season == s.seasonYear }
    val snap = com.example.model.SeasonSnapshot(
      seasonYear = s.seasonYear,
      endingTreasury = s.treasury,
      endingApproval = s.commissionerApproval,
      golfChampion = golfChamp,
      tennisChampion = tennisChamp,
      totalRevenue = seasonLedger.sumOf { it.broadcastIncome + it.gateIncome + it.sponsorIncome },
      totalPurses = seasonLedger.sumOf { it.purseExpense },
      broadcastReach = s.totalBroadcastReach
    )
    commitState(s.copy(pendingSeasonRecap = snap), "Season Recap preview opened")
  }

  fun startTeamCup(tournamentId: String, bluePicks: List<String>, goldPicks: List<String>) {
    val (next, msg) = GameEngine.startTeamCup(_uiState.value.gameState, tournamentId, bluePicks, goldPicks)
    soundEngine.playPointTick()
    commitState(next, msg)
  }

  fun simTeamCupDay(tournamentId: String) {
    val current = _uiState.value.gameState
    val (next, msg) = GameEngine.simTeamCupDay(current, tournamentId)
    val event = next.tournaments.firstOrNull { it.id == tournamentId }
    when {
      event?.status == EventStatus.COMPLETE || next.pendingChampionReveal != null -> soundEngine.playChampionChord()
      event?.sport == SportType.GOLF -> soundEngine.playGolfPuttClink()
      event?.sport == SportType.TENNIS -> soundEngine.playTennisPop()
      else -> soundEngine.playPointTick()
    }
    commitState(next, msg)
  }

  fun openSponsorBiddingWar(category: BrandCategory? = null) {
    val (next, msg) = GameEngine.openSponsorBiddingWar(_uiState.value.gameState, category)
    soundEngine.playCrisisChime()
    commitState(next, msg)
  }

  fun acceptSponsorBid(bidId: String) {
    val (next, msg) = GameEngine.acceptSponsorBid(_uiState.value.gameState, bidId)
    soundEngine.playChampionChord()
    commitState(next, msg)
  }

  fun counterSponsorBid(bidId: String) {
    val current = _uiState.value.gameState
    val (next, msg) = GameEngine.counterSponsorBid(current, bidId)
    if (msg.contains("walked away", ignoreCase = true)) {
      soundEngine.playCrisisChime()
    } else {
      soundEngine.playPointTick()
    }
    commitState(next, msg)
  }

  fun resolveBrandDefection(defectionId: String, ruling: com.example.model.DefectionStatus) {
    val (next, msg) = GameEngine.resolveBrandDefection(_uiState.value.gameState, defectionId, ruling)
    when (ruling) {
      com.example.model.DefectionStatus.BLOCKED -> soundEngine.playCrisisChime()
      com.example.model.DefectionStatus.APPROVED_WITH_FEE -> soundEngine.playPointTick()
      com.example.model.DefectionStatus.WAIVED -> soundEngine.playChampionChord()
      com.example.model.DefectionStatus.PENDING -> {}
    }
    commitState(next, msg)
  }

  fun resolveBrandRenewal(renewalId: String, decision: com.example.model.RenewalDecision) {
    val (next, msg) = GameEngine.resolveBrandRenewal(_uiState.value.gameState, renewalId, decision)
    when {
      msg.contains("walked away", ignoreCase = true) -> soundEngine.playCrisisChime()
      decision == com.example.model.RenewalDecision.DECLINE_TO_MARKET -> soundEngine.playPointTick()
      else -> soundEngine.playChampionChord()
    }
    commitState(next, msg)
  }

  fun resolveClubCharter(demandId: String, ruling: CharterRuling) {
    val (next, msg) = GameEngine.resolveClubCharter(_uiState.value.gameState, demandId, ruling)
    when {
      msg.contains("REVOLT", ignoreCase = true) -> soundEngine.playCrisisChime()
      ruling == CharterRuling.CONCEDE -> soundEngine.playPointTick()
      ruling == CharterRuling.RELOCATE_BACKUP -> soundEngine.playPointTick()
      else -> soundEngine.playPointTick()
    }
    commitState(next, msg)
  }

  fun applyGolfSetup(tournamentId: String, setup: GolfSetupSpec) {
    val (next, msg) = GameEngine.applyGolfSetup(_uiState.value.gameState, tournamentId, setup)
    soundEngine.playGolfPuttClink()
    commitState(next, msg)
  }

  fun applyTennisSetup(tournamentId: String, setup: TennisSetupSpec) {
    val (next, msg) = GameEngine.applyTennisSetup(_uiState.value.gameState, tournamentId, setup)
    soundEngine.playTennisPop()
    commitState(next, msg)
  }

  fun acceptMediaBid(bidId: String) {
    val (next, msg) = GameEngine.acceptMediaBid(_uiState.value.gameState, bidId)
    soundEngine.playChampionChord()
    commitState(next, msg)
  }

  fun openMediaAuctions() {
    val current = _uiState.value.gameState
    val (next, items) = GameEngine.generateMediaAuctions(current)
    if (items.isNotEmpty()) {
      soundEngine.playCrisisChime()
      commitState(next, "Opened ${items.size} regional broadcast auction(s)")
    } else {
      notify("All 3 regional rights deals are currently locked in.")
    }
  }

  fun shiftTournamentWeek(tournamentId: String, deltaWeeks: Int = 1) {
    val (next, msg) = GameEngine.shiftTournamentWeek(_uiState.value.gameState, tournamentId, deltaWeeks)
    soundEngine.playPointTick()
    commitState(next, msg)
  }

  fun scheduleCrossoverExhibition(
    week: Int,
    format: CrossoverFormat,
    golferIds: List<String>,
    tennisPlayerIds: List<String>,
    nameOverride: String? = null
  ): Boolean {
    val current = _uiState.value.gameState
    val (next, msg) = GameEngine.scheduleCrossoverExhibition(current, week, format, golferIds, tennisPlayerIds, nameOverride)
    return if (next !== current) {
      soundEngine.playPointTick()
      commitState(next, msg)
      true
    } else {
      notify(msg)
      false
    }
  }

  fun simulateCrossoverExhibition(exhibitionId: String) {
    val (next, msg) = GameEngine.simulateCrossoverExhibition(_uiState.value.gameState, exhibitionId)
    soundEngine.playChampionChord()
    commitState(next, msg)
  }

  fun conveneRulesCongress() {
    val current = _uiState.value.gameState
    val (next, news) = GameEngine.conveneRulesCongress(current, force = true)
    soundEngine.playPointTick()
    commitState(next, if (news.isNotEmpty()) "Rules Congress session calibrated" else "Rules Congress updated")
  }

  fun lobbyCongressBloc(ruleId: RuleId, bloc: CongressBloc, pushType: CongressPushType) {
    val current = _uiState.value.gameState
    val (next, msg) = GameEngine.lobbyCongressBloc(current, ruleId, bloc, pushType)
    if (next !== current) {
      soundEngine.playPointTick()
      commitState(next, msg)
    } else {
      notify(msg)
    }
  }

  fun castCongressVote(
    ruleId: RuleId,
    commissionerPush: CongressPushType = CongressPushType.NONE,
    pushBloc: CongressBloc = CongressBloc.PLAYERS
  ) {
    val (next, msg) = GameEngine.castCongressVote(_uiState.value.gameState, ruleId, commissionerPush, pushBloc)
    if (msg.contains("ENACTED")) soundEngine.playChampionChord() else soundEngine.playCrisisChime()
    commitState(next, msg)
  }

  fun resolveIntegrityCase(caseId: String, ruling: IntegrityRuling) {
    val (next, msg) = GameEngine.resolveIntegrityCase(_uiState.value.gameState, caseId, ruling)
    when (ruling) {
      IntegrityRuling.SUSPEND -> soundEngine.playCrisisChime()
      IntegrityRuling.FINE -> soundEngine.playPointTick()
      IntegrityRuling.DISMISS -> soundEngine.playPointTick()
    }
    commitState(next, msg)
  }

  fun respondToRivalOffer(offerId: String, action: RivalOfferAction) {
    val current = _uiState.value.gameState
    val (next, msg) = GameEngine.respondToRivalOffer(current, offerId, action)
    if (next !== current) {
      when (action) {
        RivalOfferAction.MATCH_RETENTION_BONUS -> soundEngine.playChampionChord()
        RivalOfferAction.LET_WALK_AND_BAN -> soundEngine.playCrisisChime()
        RivalOfferAction.LET_WALK_OPEN_PATH -> soundEngine.playPointTick()
      }
      commitState(next, msg)
    } else {
      notify(msg)
    }
  }

  fun offerReentryAmnesty(playerId: String, waiveFine: Boolean) {
    val (next, msg) = GameEngine.offerReentryAmnesty(_uiState.value.gameState, playerId, waiveFine)
    soundEngine.playChampionChord()
    commitState(next, msg)
  }

  fun negotiateMergerTruce(paySettlement: Boolean = true) {
    val current = _uiState.value.gameState
    val (next, msg) = GameEngine.negotiateMergerTruce(current, paySettlement)
    if (next !== current) {
      soundEngine.playChampionChord()
      commitState(next, msg)
    } else {
      notify(msg)
    }
  }

  fun resolveDecision(option: DecisionOption) {
    val (next, msg) = GameEngine.resolveDecision(_uiState.value.gameState, option)
    _uiState.update { it.copy(showDecisionDialog = false) }
    soundEngine.playPointTick()
    commitState(next, msg)
  }

  fun playNextRound(tournamentId: String) {
    val current = _uiState.value.gameState
    val (next, msg) = GameEngine.playNextRound(current, tournamentId)
    if (next !== current) {
      val after = next.tournaments.firstOrNull { it.id == tournamentId }
      val justCompleted = after?.status == EventStatus.COMPLETE
      when {
        (justCompleted && after?.tier == EventTier.MAJOR_SLAM) || next.pendingChampionReveal != null -> soundEngine.playChampionChord()
        after?.sport == SportType.GOLF -> soundEngine.playGolfPuttClink()
        after?.sport == SportType.TENNIS -> soundEngine.playTennisPop()
        else -> soundEngine.playPointTick()
      }
      commitState(next, msg)
    } else {
      notify(msg)
    }
  }

  fun simulateFullTournament(tournamentId: String) {
    val current = _uiState.value.gameState
    val (next, msg) = GameEngine.simulateFullTournament(current, tournamentId)
    if (next !== current) {
      val after = next.tournaments.firstOrNull { it.id == tournamentId }
      when {
        after?.tier == EventTier.MAJOR_SLAM || next.pendingChampionReveal != null -> soundEngine.playChampionChord()
        after?.sport == SportType.GOLF -> soundEngine.playGolfPuttClink()
        after?.sport == SportType.TENNIS -> soundEngine.playTennisPop()
        else -> soundEngine.playPointTick()
      }
      commitState(next, msg)
    } else {
      notify(msg)
    }
  }

  fun adjustPurseAndVenue(
    tournamentId: String,
    newPurse: Long? = null,
    investVenueCondition: Boolean = false
  ) {
    val (next, msg) = GameEngine.adjustPurseAndVenue(
      state = _uiState.value.gameState,
      tournamentId = tournamentId,
      newPurse = newPurse,
      investVenueCondition = investVenueCondition
    )
    if (next !== _uiState.value.gameState) {
      commitState(next, msg)
    } else {
      notify(msg)
    }
  }

  fun upgradeVenue(venueId: String, type: UpgradeType) {
    val (next, msg) = GameEngine.upgradeVenue(_uiState.value.gameState, venueId, type)
    if (next !== _uiState.value.gameState) {
      commitState(next, msg)
    } else {
      notify(msg)
    }
  }

  fun adjustVenueTicketMultiplier(venueId: String, multiplier: Double) {
    val clamped = multiplier.coerceIn(0.7, 1.6)
    val current = _uiState.value.gameState
    val next = current.copy(
      venues = current.venues.map { v ->
        if (v.id == venueId) v.copy(ticketMultiplier = clamped) else v
      },
      lastSavedTimestamp = System.currentTimeMillis()
    )
    commitState(next)
  }

  fun toggleBroadcastDeal(dealId: String) {
    val (next, msg) = GameEngine.toggleBroadcastDeal(_uiState.value.gameState, dealId)
    if (next !== _uiState.value.gameState) commitState(next, msg) else notify(msg)
  }

  fun toggleSponsor(sponsorId: String) {
    val (next, msg) = GameEngine.toggleSponsor(_uiState.value.gameState, sponsorId)
    if (next !== _uiState.value.gameState) commitState(next, msg) else notify(msg)
  }

  fun boostPlayerMorale(playerId: String) {
    val (next, msg) = GameEngine.boostPlayerMorale(_uiState.value.gameState, playerId)
    if (next !== _uiState.value.gameState) commitState(next, msg) else notify(msg)
  }

  fun offerLoyaltyBonus(playerId: String) {
    val (next, msg) = GameEngine.offerLoyaltyBonus(_uiState.value.gameState, playerId)
    if (next !== _uiState.value.gameState) commitState(next, msg) else notify(msg)
  }

  fun issueConductFine(playerId: String) {
    val (next, msg) = GameEngine.issueConductFine(_uiState.value.gameState, playerId)
    if (next !== _uiState.value.gameState) commitState(next, msg) else notify(msg)
  }

  fun addExpansionEvent(
    name: String,
    sport: SportType,
    division: TourDivision,
    tier: EventTier,
    venueId: String,
    week: Int,
    purse: Long
  ): Boolean {
    val current = _uiState.value.gameState
    val (next, msg) = GameEngine.addExpansionEvent(current, name, sport, division, tier, venueId, week, purse)
    return if (next !== current) {
      commitState(next, msg)
      true
    } else {
      notify(msg)
      false
    }
  }

  fun updateEventPurse(tournamentId: String, newPurse: Long) {
    val clamped = newPurse.coerceIn(1_500_000L, 10_000_000L)
    val current = _uiState.value.gameState
    val next = current.copy(
      tournaments = current.tournaments.map { t ->
        if (t.id == tournamentId) t.copy(purse = clamped) else t
      }
    )
    commitState(next, "Purse updated to $${"%.1f".format(clamped / 1_000_000.0)}M")
  }

  fun toggleGolfCut(tournamentId: String) {
    val current = _uiState.value.gameState
    val next = current.copy(
      tournaments = current.tournaments.map { t ->
        if (t.id == tournamentId) t.copy(enableCut = !t.enableCut) else t
      }
    )
    commitState(next, "36-hole cut setting updated")
  }

  fun toggleGolfFormat(tournamentId: String) {
    val current = _uiState.value.gameState
    val next = current.copy(
      tournaments = current.tournaments.map { t ->
        if (t.id == tournamentId) {
          val fmt = if (t.golfFormat == GolfFormat.STROKE_PLAY) GolfFormat.MATCH_PLAY else GolfFormat.STROKE_PLAY
          t.copy(golfFormat = fmt, enableCut = fmt == GolfFormat.STROKE_PLAY)
        } else t
      }
    )
    commitState(next, "Golf format updated")
  }

  fun cycleTennisFormat(tournamentId: String) {
    val current = _uiState.value.gameState
    val next = current.copy(
      tournaments = current.tournaments.map { t ->
        if (t.id == tournamentId) {
          val fmt = if (t.tennisFormat == TennisFormat.BEST_OF_3) TennisFormat.BEST_OF_5 else TennisFormat.BEST_OF_3
          t.copy(tennisFormat = fmt)
        } else t
      }
    )
    commitState(next, "Match format updated")
  }

  fun cycleTennisSurface(tournamentId: String) {
    val current = _uiState.value.gameState
    val order = listOf(TennisSurface.HARD, TennisSurface.CLAY, TennisSurface.GRASS)
    val next = current.copy(
      tournaments = current.tournaments.map { t ->
        if (t.id == tournamentId) {
          val nextSurface = order[(order.indexOf(t.tennisSurface) + 1) % order.size]
          t.copy(tennisSurface = nextSurface)
        } else t
      }
    )
    commitState(next, "Court surface updated")
  }

  fun saveToSlot(slotId: String) {
    val cleanSlot = SaveGuard.sanitizeSlotId(slotId)
    val result = saveRepo.saveToSlot(cleanSlot, _uiState.value.gameState, setActive = true)
    val statusSnapshot = SaveGuard.buildStatusSnapshot(result, saveRepo.labelFor(cleanSlot))
    if (result.ok) {
      _uiState.update {
        it.copy(
          activeSlotId = cleanSlot,
          saveSlots = saveRepo.listSlots(cleanSlot),
          saveStatus = statusSnapshot
        )
      }
      notify("Saved to ${saveRepo.labelFor(cleanSlot)}")
    } else {
      _uiState.update { it.copy(saveStatus = statusSnapshot) }
      notify("Save failed: ${result.error ?: "unknown"}")
    }
  }

  fun saveActiveOrDefaultSlot() {
    val target = _uiState.value.activeSlotId ?: SaveGuard.PRIMARY_SLOTS.first()
    saveToSlot(target)
  }

  fun loadFromSlot(slotId: String) {
    val cleanSlot = SaveGuard.sanitizeSlotId(slotId)
    val res = saveRepo.loadFromSlot(cleanSlot)
    res.onSuccess { loaded ->
      saveRepo.setActiveSlotId(cleanSlot)
      _uiState.update {
        it.copy(
          showSetupModal = false,
          activeTab = AppTab.HQ,
          selectedTournamentId = null,
          selectedPlayerId = null,
          showDecisionDialog = false
        )
      }
      commitState(
        next = loaded,
        message = "Loaded ${saveRepo.labelFor(cleanSlot)}",
        targetSlotOverride = cleanSlot,
        skipDiskWrite = true
      )
      _uiState.update {
        it.copy(
          saveStatus = SaveStatusSnapshot(
            state = SaveHealthState.SAVED,
            slotId = cleanSlot,
            message = "Loaded ${saveRepo.labelFor(cleanSlot)}",
            updatedAt = System.currentTimeMillis()
          )
        )
      }
    }.onFailure { err ->
      val errMsg = err.message ?: "empty slot"
      _uiState.update {
        it.copy(
          saveStatus = SaveStatusSnapshot(
            state = SaveHealthState.ERROR,
            slotId = cleanSlot,
            message = "Load failed: $errMsg",
            updatedAt = System.currentTimeMillis()
          )
        )
      }
      notify("Load failed: $errMsg")
    }
  }

  fun deleteSlot(slotId: String) {
    val cleanSlot = SaveGuard.sanitizeSlotId(slotId)
    val (_, wasActive) = saveRepo.deleteSlot(cleanSlot)
    if (wasActive) {
      val fresh = SaveGuard.normalizeLeagueState(GameEngine.createNewGame())
      _uiState.update {
        it.copy(
          gameState = fresh,
          activeSlotId = null,
          activeTab = AppTab.HQ,
          selectedTournamentId = null,
          selectedPlayerId = null,
          showDecisionDialog = false,
          saveSlots = saveRepo.listSlots(null),
          saveStatus = SaveStatusSnapshot(
            state = SaveHealthState.IDLE,
            slotId = null,
            message = "Active slot cleared",
            updatedAt = System.currentTimeMillis()
          )
        )
      }
      notify("Deleted active ${saveRepo.labelFor(cleanSlot)} & reset session")
    } else {
      val activeNow = _uiState.value.activeSlotId
      _uiState.update { it.copy(saveSlots = saveRepo.listSlots(activeNow)) }
      notify("Deleted ${saveRepo.labelFor(cleanSlot)}")
    }
  }

  fun createNewTour(tourName: String, commissionerName: String, slotId: String = "slot_1") {
    startNewLeague(
      tourName = tourName,
      commissionerName = commissionerName,
      tourFocus = TourFocus.DUAL_COMMISSIONER,
      divisionMode = TourDivision.COMBINED,
      startingEra = StartingEra.MODERN_STREAMING,
      archetype = CommissionerArchetype.CORPORATE_MOGUL,
      slotId = slotId
    )
  }

  fun startNewLeague(
    tourName: String,
    commissionerName: String,
    tourFocus: TourFocus,
    divisionMode: TourDivision,
    startingEra: StartingEra,
    archetype: CommissionerArchetype,
    slotId: String = "slot_1"
  ) {
    val targetSlot = SaveGuard.sanitizeSlotId(slotId).let {
      if (it in SaveGuard.PRIMARY_SLOTS) it else SaveGuard.PRIMARY_SLOTS.first()
    }
    val fresh = GameEngine.startNewLeague(
      tourName = tourName,
      commissionerName = commissionerName,
      tourFocus = tourFocus,
      divisionMode = divisionMode,
      startingEra = startingEra,
      archetype = archetype
    )
    _uiState.update {
      it.copy(
        showSetupModal = false,
        activeTab = AppTab.HQ,
        selectedTournamentId = null,
        selectedPlayerId = null,
        showDecisionDialog = false
      )
    }
    commitState(
      next = fresh,
      message = "Launched ${fresh.tourName} in ${saveRepo.labelFor(targetSlot)}",
      targetSlotOverride = targetSlot
    )
  }

  fun exportJsonString(): String = saveRepo.exportJson(_uiState.value.gameState)

  fun importJsonString(rawJson: String): Boolean {
    val res = saveRepo.importJson(rawJson)
    return res.fold(
      onSuccess = { loaded ->
        val targetSlot = _uiState.value.activeSlotId ?: SaveGuard.PRIMARY_SLOTS.first()
        commitState(
          next = loaded,
          message = "Imported ${loaded.tourName} into ${saveRepo.labelFor(targetSlot)}",
          targetSlotOverride = targetSlot
        )
        true
      },
      onFailure = { err ->
        val msg = err.message ?: "Invalid JSON"
        _uiState.update {
          it.copy(
            saveStatus = SaveStatusSnapshot(
              state = SaveHealthState.ERROR,
              slotId = _uiState.value.activeSlotId,
              message = "Import failed: $msg",
              updatedAt = System.currentTimeMillis()
            )
          )
        }
        notify("Import error: $msg")
        false
      }
    )
  }
}
