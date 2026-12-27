package com.example.engine

import com.example.model.DefectionStatus
import com.example.model.GameState
import com.example.model.NewsCategory
import com.example.model.NewsItem
import com.example.model.RivalContractOffer
import com.example.model.RivalOfferAction
import com.example.model.RivalOfferStatus
import com.example.model.RivalTourState
import com.example.model.RivalTruceStatus
import com.example.model.RuleId
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Manages the active Rival Breakaway Tour ("Sovereign League"), weekly poaching offers,
 * Major/Team Cup ban enforcement, re-entry amnesty fines, and merger truce talks.
 */
object RivalTourEngine {

  const val MERGER_SETTLEMENT_FEE = 6_000_000L
  const val TRUCE_WAR_CHEST_THRESHOLD = 28_000_000L
  const val TRUCE_EVENTS_THRESHOLD = 8

  fun seedInitialRivalTour(): RivalTourState = RivalTourState(
    name = "Sovereign League",
    warChest = 42_000_000L,
    aggression = 48,
    rosterIds = emptyList(),
    eventsHeld = 0,
    tvShareStealPct = 0.0,
    truceStatus = RivalTruceStatus.COLD_WAR
  )

  /**
   * Ensures pre-v10 saves receive a valid initialized RivalTourState.
   */
  fun ensureRivalHydrated(state: GameState): GameState {
    return if (state.rivalTour.name.isBlank()) {
      state.copy(rivalTour = seedInitialRivalTour())
    } else state
  }

  /**
   * Computes remaining broadcast multiplier after rival TV share theft (0..25%).
   */
  fun tvShareMultiplier(state: GameState): Double =
    (1.0 - (state.rivalTour.tvShareStealPct / 100.0)).coerceIn(0.75, 1.0)

  fun canNegotiateMerger(rival: RivalTourState): Boolean =
    rival.truceStatus != RivalTruceStatus.MERGED &&
      (rival.warChest <= TRUCE_WAR_CHEST_THRESHOLD ||
        rival.eventsHeld >= TRUCE_EVENTS_THRESHOLD ||
        rival.truceStatus == RivalTruceStatus.TRUCE_TALKS)

  /**
   * Runs weekly during advanceWeek (skipped when MERGED).
   * Adjusts warChest & tvShareStealPct from Top-20 stars on rival roster and generates poaching offers.
   */
  fun tickRivalTour(
    state: GameState,
    rng: Random = Random.Default
  ): Pair<GameState, RivalContractOffer?> {
    val rival = state.rivalTour
    if (rival.truceStatus == RivalTruceStatus.MERGED) return state to null

    val playerById = state.players.associateBy { it.id }
    val defectedPlayers = rival.rosterIds.mapNotNull { playerById[it] }
    val top20Count = defectedPlayers.count { it.worldRank <= 20 }
    val otherCount = (defectedPlayers.size - top20Count).coerceAtLeast(0)

    val computedSteal = (top20Count * 2.8 + otherCount * 1.1).coerceIn(0.0, 25.0)
    val tvStealRounded = (computedSteal * 10.0).roundToInt() / 10.0

    // Stage rival events every 3 weeks once stars have joined, draining war chest over time
    val stageEvent = defectedPlayers.isNotEmpty() && (state.currentWeek % 3 == 0)
    val nextEventsHeld = rival.eventsHeld + if (stageEvent) 1 else 0
    val burn = if (stageEvent) 2_800_000L - (top20Count * 180_000L) else 450_000L
    val nextWarChest = (rival.warChest - burn.coerceAtLeast(250_000L)).coerceAtLeast(0L)

    val readyForTruce = nextWarChest <= TRUCE_WAR_CHEST_THRESHOLD || nextEventsHeld >= TRUCE_EVENTS_THRESHOLD

    val pendingOffers = state.pendingRivalOffers.filter { it.status == RivalOfferStatus.PENDING }
    val pendingPlayerIds = pendingOffers.map { it.playerId }.toSet()

    // Amplifiers from blocked brand defections, enacted golf ball rollback, or low morale
    val rollbackEnacted = state.isRuleEnacted(RuleId.GOLF_BALL_ROLLBACK)
    val blockedDefectionBoost = state.pendingDefections.count { it.status == DefectionStatus.BLOCKED } * 8
    val candidate = if (pendingOffers.size < 3 && nextWarChest >= 4_000_000L) {
      state.players
        .filter { !it.retired && !it.onRivalTour && it.id !in pendingPlayerIds }
        .map { p ->
          val effTemp = p.rivalTourTemptation +
            (if (p.morale < 65) 10 else 0) +
            (if (rollbackEnacted && (p.golfRatings?.drivingDistance ?: 0) >= 85) 10 else 0) +
            blockedDefectionBoost
          p to effTemp
        }
        .filter { it.second >= 55 }
        .sortedByDescending { it.second + rng.nextInt(0, 14) }
        .firstOrNull()
    } else null

    val poachChance = (0.28 + (rival.aggression / 160.0)).coerceIn(0.25, 0.85)
    val newOffer = if (candidate != null && rng.nextDouble() < poachChance) {
      val target = candidate.first
      val baseBonus = (2_200_000L + (target.starPower * 45_000L) + ((20 - target.worldRank.coerceAtMost(20)) * 120_000L))
        .coerceIn(2_000_000L, 9_500_000L)
      val roundedBonus = ((baseBonus / 100_000.0).roundToLong() * 100_000L)
      val annualSalary = ((roundedBonus * 0.45) / 50_000.0).roundToLong() * 50_000L
      RivalContractOffer(
        id = "rivo_${target.id}_w${state.currentWeek}_${rng.nextInt(100, 999)}",
        week = state.currentWeek,
        playerId = target.id,
        guaranteedBonus = roundedBonus,
        annualSalary = annualSalary,
        years = rng.nextInt(2, 5),
        status = RivalOfferStatus.PENDING
      )
    } else null

    val nextStatus = when {
      readyForTruce -> RivalTruceStatus.TRUCE_TALKS
      newOffer != null || pendingOffers.isNotEmpty() -> RivalTruceStatus.ACTIVE_POACHING
      else -> RivalTruceStatus.COLD_WAR
    }

    val updatedRival = rival.copy(
      warChest = nextWarChest,
      eventsHeld = nextEventsHeld,
      tvShareStealPct = maxOf(rival.tvShareStealPct, tvStealRounded).coerceIn(0.0, 25.0),
      truceStatus = nextStatus
    )
    val nextOffers = if (newOffer != null) {
      (listOf(newOffer) + state.pendingRivalOffers).take(24)
    } else state.pendingRivalOffers

    val newsItems = mutableListOf<NewsItem>()
    if (newOffer != null) {
      val name = playerById[newOffer.playerId]?.name ?: "Star Player"
      newsItems.add(
        NewsItem(
          id = "n_rivo_${newOffer.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.BOARD,
          headline = "Poaching Alert: ${rival.name} Offers $name ${FinanceEngine.formatMoneyCompact(newOffer.guaranteedBonus)}!",
          detail = "${newOffer.years}-yr breakaway contract (${FinanceEngine.formatMoneyCompact(newOffer.annualSalary)}/yr). Respond under Rival Tour."
        )
      )
    }
    if (readyForTruce && rival.truceStatus != RivalTruceStatus.TRUCE_TALKS) {
      newsItems.add(
        NewsItem(
          id = "n_truce_open_w${state.currentWeek}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.BOARD,
          headline = "Merger Truce Window Opens With ${rival.name}!",
          detail = "War chest dipped to ${FinanceEngine.formatMoneyCompact(nextWarChest)} ($nextEventsHeld events held). Negotiate reunification under Rival Tour."
        )
      )
    }

    return state.copy(
      rivalTour = updatedRival,
      pendingRivalOffers = nextOffers,
      newsFeed = if (newsItems.isNotEmpty()) (newsItems + state.newsFeed).take(40) else state.newsFeed,
      lastSavedTimestamp = System.currentTimeMillis()
    ) to newOffer
  }

  /**
   * Commissioner response to a pending RivalContractOffer.
   */
  fun respondToRivalOffer(
    state: GameState,
    offerId: String,
    action: RivalOfferAction
  ): Pair<GameState, String> {
    val offer = state.pendingRivalOffers.firstOrNull { it.id == offerId && it.status == RivalOfferStatus.PENDING }
      ?: return state to "Rival offer not found or already resolved"
    val player = state.players.firstOrNull { it.id == offer.playerId }
      ?: return state to "Player not found"
    val rival = state.rivalTour

    return when (action) {
      RivalOfferAction.MATCH_RETENTION_BONUS -> {
        val cost = ((offer.guaranteedBonus * 0.25) / 10_000.0).roundToLong() * 10_000L
        if (state.treasury < cost) {
          return state to "Need ${FinanceEngine.formatMoneyCompact(cost)} to match retention bonus"
        }
        val nextTreasury = state.treasury - cost
        val nextOffers = state.pendingRivalOffers.map {
          if (it.id == offer.id) it.copy(status = RivalOfferStatus.COUNTERED_STAYED) else it
        }
        val nextPlayers = state.players.map { p ->
          if (p.id == player.id) p.copy(
            onRivalTour = false,
            bannedFromMajors = false,
            rivalTourTemptation = 20,
            morale = (p.morale + 8).coerceIn(20, 100)
          ) else p
        }
        val news = NewsItem(
          id = "n_riv_keep_${offer.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.FINANCE,
          headline = "${player.name} Stays! Matched ${FinanceEngine.formatMoneyCompact(cost)} Retention",
          detail = "Declined ${rival.name}'s breakaway bid • Temptation reset to 20, morale +8."
        )
        state.copy(
          treasury = nextTreasury,
          players = nextPlayers,
          pendingRivalOffers = nextOffers,
          treasuryHistory = (state.treasuryHistory + (nextTreasury / 1_000_000.0)).takeLast(20),
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "Retained ${player.name} (-${FinanceEngine.formatMoneyCompact(cost)})"
      }

      RivalOfferAction.LET_WALK_AND_BAN -> {
        val fineDue = ((offer.guaranteedBonus * 0.25) / 10_000.0).roundToLong() * 10_000L
        val stealBump = if (player.worldRank <= 20) 2.6 else 1.2
        val nextRoster = (rival.rosterIds + player.id).distinct()
        val nextSteal = (rival.tvShareStealPct + stealBump).coerceIn(0.0, 25.0)
        val nextOffers = state.pendingRivalOffers.map {
          if (it.id == offer.id) it.copy(status = RivalOfferStatus.DEFECTED) else it
        }
        val nextPlayers = state.players.map { p ->
          if (p.id == player.id) p.copy(
            onRivalTour = true,
            bannedFromMajors = true,
            reentryFineDue = fineDue,
            morale = (p.morale - 6).coerceIn(20, 100)
          ) else p
        }
        val nextVenues = state.venues.map { v ->
          if (v.charterStrictness >= 60) v.copy(boardSatisfaction = (v.boardSatisfaction + 4).coerceAtMost(100)) else v
        }
        val activeBrandIds = state.activeSponsorDeals.values.filterNotNull().toSet()
        val nextBrands = state.brands.map { b ->
          if (b.id in activeBrandIds && b.strictness >= 65) {
            b.copy(renewalSatisfaction = (b.renewalSatisfaction + 4).coerceAtMost(110))
          } else b
        }
        val nextRival = rival.copy(
          rosterIds = nextRoster,
          tvShareStealPct = (nextSteal * 10.0).roundToInt() / 10.0,
          truceStatus = if (rival.truceStatus == RivalTruceStatus.COLD_WAR) RivalTruceStatus.ACTIVE_POACHING else rival.truceStatus
        )
        val news = NewsItem(
          id = "n_riv_ban_${offer.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.BOARD,
          headline = "${player.name} Defects to ${rival.name} — BANNED FROM MAJORS",
          detail = "Excluded from Majors & Team Cups. Clubs & strict sponsors approve; TV share drain now ${nextRival.tvShareStealPct}%."
        )
        state.copy(
          players = nextPlayers,
          venues = nextVenues,
          brands = nextBrands,
          rivalTour = nextRival,
          pendingRivalOffers = nextOffers,
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "${player.name} banned from Majors & Team Cups"
      }

      RivalOfferAction.LET_WALK_OPEN_PATH -> {
        val fineDue = ((offer.guaranteedBonus * 0.15) / 10_000.0).roundToLong() * 10_000L
        val stealBump = if (player.worldRank <= 20) 1.4 else 0.7
        val nextRoster = (rival.rosterIds + player.id).distinct()
        val nextSteal = (rival.tvShareStealPct + stealBump).coerceIn(0.0, 25.0)
        val nextOffers = state.pendingRivalOffers.map {
          if (it.id == offer.id) it.copy(status = RivalOfferStatus.DEFECTED) else it
        }
        val nextPlayers = state.players.map { p ->
          if (p.id == player.id) p.copy(
            onRivalTour = true,
            bannedFromMajors = false,
            reentryFineDue = fineDue
          ) else p
        }
        val nextRival = rival.copy(
          rosterIds = nextRoster,
          aggression = (rival.aggression + 10).coerceAtMost(100),
          tvShareStealPct = (nextSteal * 10.0).roundToInt() / 10.0,
          truceStatus = if (rival.truceStatus == RivalTruceStatus.COLD_WAR) RivalTruceStatus.ACTIVE_POACHING else rival.truceStatus
        )
        val news = NewsItem(
          id = "n_riv_open_${offer.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.BOARD,
          headline = "Open Path: ${player.name} Joins ${rival.name}, Keeps Major Eligibility",
          detail = "Preserves Major TV appeal & avoids antitrust heat, but ${rival.name} aggression climbs to ${nextRival.aggression}."
        )
        state.copy(
          players = nextPlayers,
          commissionerApproval = (state.commissionerApproval + 2).coerceIn(10, 100),
          rivalTour = nextRival,
          pendingRivalOffers = nextOffers,
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "${player.name} granted open Major path (rival aggression +10)"
      }
    }
  }

  /**
   * Returns a defected player back to the main tour, collecting reentryFineDue unless waived.
   */
  fun offerReentryAmnesty(
    state: GameState,
    playerId: String,
    waiveFine: Boolean
  ): Pair<GameState, String> {
    val player = state.players.firstOrNull { it.id == playerId } ?: return state to "Player not found"
    if (!player.onRivalTour && player.id !in state.rivalTour.rosterIds) {
      return state to "${player.name} is already on the main tour"
    }

    val collectedFine = if (waiveFine) 0L else player.reentryFineDue
    val nextTreasury = state.treasury + collectedFine
    val nextRoster = state.rivalTour.rosterIds.filter { it != player.id }
    val stealDrop = if (player.worldRank <= 20) 2.5 else 1.1
    val nextSteal = if (nextRoster.isEmpty()) 0.0 else (state.rivalTour.tvShareStealPct - stealDrop).coerceAtLeast(0.0)

    val nextPlayers = state.players.map { p ->
      if (p.id == player.id) p.copy(
        onRivalTour = false,
        bannedFromMajors = false,
        reentryFineDue = 0L,
        rivalTourTemptation = 22,
        morale = (p.morale + if (waiveFine) 8 else 2).coerceIn(20, 100)
      ) else p
    }
    val nextRival = state.rivalTour.copy(
      rosterIds = nextRoster,
      tvShareStealPct = (nextSteal * 10.0).roundToInt() / 10.0
    )
    val news = NewsItem(
      id = "n_riv_amnesty_${player.id}_w${state.currentWeek}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.BOARD,
      headline = "${player.name} Returns to ${state.tourName}!",
      detail = if (waiveFine) "Re-entry fine waived under Commissioner Amnesty (+8 morale)." else "Paid ${FinanceEngine.formatMoneyCompact(collectedFine)} re-entry fine into Treasury."
    )
    return state.copy(
      treasury = nextTreasury,
      commissionerApproval = (state.commissionerApproval + if (waiveFine) 2 else 1).coerceIn(10, 100),
      players = nextPlayers,
      rivalTour = nextRival,
      treasuryHistory = if (collectedFine > 0) (state.treasuryHistory + (nextTreasury / 1_000_000.0)).takeLast(20) else state.treasuryHistory,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to if (waiveFine) "${player.name} reinstated (fine waived)" else "${player.name} reinstated (+${FinanceEngine.formatMoneyCompact(collectedFine)})"
  }

  /**
   * Executes a Merger Truce folding all rival players back into the main tour and dropping tvShareStealPct to 0.
   * Trades either a $6M settlement (paySettlement = true) or shared calendar slots (slight board friction).
   */
  fun negotiateMergerTruce(
    state: GameState,
    paySettlement: Boolean = true
  ): Pair<GameState, String> {
    val rival = state.rivalTour
    if (rival.truceStatus == RivalTruceStatus.MERGED) {
      return state to "${rival.name} has already merged"
    }
    if (!canNegotiateMerger(rival)) {
      return state to "Truce locked until war chest ≤ ${FinanceEngine.formatMoneyCompact(TRUCE_WAR_CHEST_THRESHOLD)} or $TRUCE_EVENTS_THRESHOLD events held"
    }
    if (paySettlement && state.treasury < MERGER_SETTLEMENT_FEE) {
      return state to "Need ${FinanceEngine.formatMoneyCompact(MERGER_SETTLEMENT_FEE)} for settlement (or choose Shared Slots)"
    }

    val nextTreasury = if (paySettlement) state.treasury - MERGER_SETTLEMENT_FEE else state.treasury
    val nextPlayers = state.players.map { p ->
      if (p.onRivalTour || p.bannedFromMajors || p.id in rival.rosterIds) {
        p.copy(
          onRivalTour = false,
          bannedFromMajors = false,
          reentryFineDue = 0L,
          rivalTourTemptation = 16,
          morale = (p.morale + 7).coerceIn(20, 100)
        )
      } else p.copy(rivalTourTemptation = (p.rivalTourTemptation - 12).coerceAtLeast(5))
    }
    val nextVenues = if (!paySettlement) {
      state.venues.map { v -> v.copy(boardSatisfaction = (v.boardSatisfaction - 3).coerceIn(15, 100)) }
    } else state.venues
    val nextRival = rival.copy(
      rosterIds = emptyList(),
      tvShareStealPct = 0.0,
      aggression = 0,
      truceStatus = RivalTruceStatus.MERGED
    )
    val clearedOffers = state.pendingRivalOffers.map {
      if (it.status == RivalOfferStatus.PENDING) it.copy(status = RivalOfferStatus.COUNTERED_STAYED) else it
    }
    val termsText = if (paySettlement) {
      "${FinanceEngine.formatMoneyCompact(MERGER_SETTLEMENT_FEE)} one-time settlement"
    } else {
      "shared calendar slots (-3 club board sat)"
    }
    val news = NewsItem(
      id = "n_merger_s${state.seasonYear}_w${state.currentWeek}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.BOARD,
      headline = "HISTORIC MERGER: ${rival.name} Reunites With ${state.tourName}!",
      detail = "Settled via $termsText. All stars reinstated & TV share drain dropped to 0%."
    )
    return state.copy(
      treasury = nextTreasury,
      commissionerApproval = (state.commissionerApproval + 8).coerceIn(10, 100),
      tourPrestige = (state.tourPrestige + 4).coerceAtMost(100),
      players = nextPlayers,
      venues = nextVenues,
      rivalTour = nextRival,
      pendingRivalOffers = clearedOffers,
      treasuryHistory = if (paySettlement) (state.treasuryHistory + (nextTreasury / 1_000_000.0)).takeLast(20) else state.treasuryHistory,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Historic Merger Complete! TV share drain reset to 0%"
  }
}
