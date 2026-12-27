package com.example.engine

import com.example.model.BrandCategory
import com.example.model.CongressBloc
import com.example.model.CongressPushType
import com.example.model.EventStatus
import com.example.model.GameState
import com.example.model.IntegrityCase
import com.example.model.IntegrityCaseStatus
import com.example.model.IntegrityCategory
import com.example.model.IntegrityRuling
import com.example.model.NewsCategory
import com.example.model.NewsItem
import com.example.model.RuleId
import com.example.model.RulePolicyState
import com.example.model.RuleSportScope
import com.example.model.SportType
import com.example.model.TourDivision
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Manages the Annual Rules Congress (Week 22 governance voting across Player/Club/Sponsor blocs)
 * and the Integrity Unit disciplinary docket.
 */
object GovernanceIntegrityEngine {

  const val CONGRESS_WEEK = 22
  const val APPROVAL_PUSH_COST = 5
  const val TREASURY_LOBBY_COST = 2_000_000L
  const val LOBBY_BLOC_SWING = 15

  fun seedRulebook(): Map<String, RulePolicyState> = linkedMapOf(
    RuleId.SHOT_SERVE_CLOCK.name to RulePolicyState(
      id = RuleId.SHOT_SERVE_CLOCK,
      title = "Strict Shot & Serve Clock",
      description = "Cuts Slow Play cases 65%, adds +6 strict sponsor satisfaction, trims player morale -3.",
      sport = RuleSportScope.BOTH,
      enacted = false,
      lastVotedYear = 0,
      playerBlocSupport = 38,
      clubBlocSupport = 52,
      sponsorBlocSupport = 62
    ),
    RuleId.ELECTRONIC_LINE_CALLING.name to RulePolicyState(
      id = RuleId.ELECTRONIC_LINE_CALLING,
      title = "Mandatory Electronic Line Calling",
      description = "Eliminates Tennis blown-call crises & adds +2 Major TV avg; dips club boards -5.",
      sport = RuleSportScope.TENNIS,
      enacted = false,
      lastVotedYear = 0,
      playerBlocSupport = 62,
      clubBlocSupport = 34,
      sponsorBlocSupport = 56
    ),
    RuleId.GOLF_BALL_ROLLBACK.name to RulePolicyState(
      id = RuleId.GOLF_BALL_ROLLBACK,
      title = "Championship Golf Ball Rollback",
      description = "Cuts driving distance impact 8%, elevates approach & short game; risks bomber defections.",
      sport = RuleSportScope.GOLF,
      enacted = false,
      lastVotedYear = 0,
      playerBlocSupport = 32,
      clubBlocSupport = 66,
      sponsorBlocSupport = 48
    ),
    RuleId.EQUAL_PURSE_MANDATE.name to RulePolicyState(
      id = RuleId.EQUAL_PURSE_MANDATE,
      title = "Equal Purse Mandate",
      description = "Equalizes Combined payouts, +7 approval, +8 women's morale; +$220K/wk tour overhead.",
      sport = RuleSportScope.BOTH,
      enacted = false,
      lastVotedYear = 0,
      playerBlocSupport = 58,
      clubBlocSupport = 40,
      sponsorBlocSupport = 46
    )
  )

  /**
   * Hydrates pre-v9 saves with the 4 default un-enacted RulePolicyState entries.
   */
  fun ensureGovernanceHydrated(state: GameState): GameState {
    if (state.rulebook.size >= RuleId.entries.size) return state
    val merged = seedRulebook().toMutableMap()
    state.rulebook.forEach { (k, v) -> merged[k] = v }
    return state.copy(rulebook = merged)
  }

  /**
   * Computes live weighted bloc support from average player morale, venue boardSatisfaction,
   * and sponsor brand strictness. Opens automatically at Week 22 each season (if not yet convened).
   */
  fun conveneRulesCongress(
    state: GameState,
    force: Boolean = false
  ): Pair<GameState, List<NewsItem>> {
    val hydrated = ensureGovernanceHydrated(state)
    if (!force && (hydrated.currentWeek < CONGRESS_WEEK || hydrated.congressConvenedYear >= hydrated.seasonYear)) {
      return hydrated to emptyList()
    }

    val activePlayers = hydrated.players.filter { !it.retired }
    val avgMorale = activePlayers.map { it.morale }.average().takeIf { !it.isNaN() } ?: 72.0
    val womenMorale = activePlayers.filter { it.division == TourDivision.WOMENS }
      .map { it.morale }.average().takeIf { !it.isNaN() } ?: avgMorale
    val avgBoardSat = hydrated.venues.map { it.boardSatisfaction }.average().takeIf { !it.isNaN() } ?: 72.0
    val avgCharterStrict = hydrated.venues.map { it.charterStrictness }.average().takeIf { !it.isNaN() } ?: 55.0
    val avgBrandStrict = hydrated.brands.map { it.strictness }.average().takeIf { !it.isNaN() } ?: 58.0
    val avgGolfDist = activePlayers.mapNotNull { it.golfRatings?.drivingDistance }
      .average().takeIf { !it.isNaN() } ?: 82.0

    val updatedBook = hydrated.rulebook.mapValues { (key, policy) ->
      val (pSup, cSup, sSup) = when (policy.id) {
        RuleId.SHOT_SERVE_CLOCK -> Triple(
          (avgMorale * 0.42 + 8).roundToInt(),
          (avgBoardSat * 0.60 + 10).roundToInt(),
          (avgBrandStrict * 0.72 + 20).roundToInt()
        )
        RuleId.ELECTRONIC_LINE_CALLING -> Triple(
          (avgMorale * 0.72 + 12).roundToInt(),
          (avgBoardSat * 0.50 - avgCharterStrict * 0.16 + 8).roundToInt(),
          (avgBrandStrict * 0.48 + 30).roundToInt()
        )
        RuleId.GOLF_BALL_ROLLBACK -> Triple(
          (avgMorale * 0.48 - (avgGolfDist - 78.0) * 1.4).roundToInt(),
          (avgBoardSat * 0.52 + avgCharterStrict * 0.42).roundToInt(),
          (avgBrandStrict * 0.76 + 4).roundToInt()
        )
        RuleId.EQUAL_PURSE_MANDATE -> Triple(
          (womenMorale * 0.55 + avgMorale * 0.25 + 6).roundToInt(),
          (avgBoardSat * 0.56 - avgCharterStrict * 0.12 + 8).roundToInt(),
          (avgBrandStrict * 0.42 + 24).roundToInt()
        )
      }
      policy.copy(
        playerBlocSupport = pSup.coerceIn(12, 95),
        clubBlocSupport = cSup.coerceIn(12, 95),
        sponsorBlocSupport = sSup.coerceIn(12, 95)
      )
    }

    val news = NewsItem(
      id = "n_congress_s${hydrated.seasonYear}_w${hydrated.currentWeek}_${System.currentTimeMillis() % 1000}",
      week = hydrated.currentWeek,
      season = hydrated.seasonYear,
      category = NewsCategory.BOARD,
      headline = "Season ${hydrated.seasonYear} Rules Congress Convened!",
      detail = "Blocs calibrated from Morale (${avgMorale.roundToInt()}), Club Boards (${avgBoardSat.roundToInt()}) & Brand Strictness (${avgBrandStrict.roundToInt()})."
    )

    return hydrated.copy(
      rulebook = updatedBook,
      congressConvenedYear = hydrated.seasonYear,
      newsFeed = (listOf(news) + hydrated.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to listOf(news)
  }

  /**
   * Swings a specific voting bloc (Players, Clubs, or Sponsors) by +15 before the floor vote,
   * costing either -5 Commissioner Approval or $2M Treasury lobbying.
   */
  fun lobbyCongressBloc(
    state: GameState,
    ruleId: RuleId,
    bloc: CongressBloc,
    pushType: CongressPushType
  ): Pair<GameState, String> {
    val hydrated = ensureGovernanceHydrated(state)
    val policy = hydrated.rulebook[ruleId.name] ?: return hydrated to "Rule policy not found"
    if (pushType == CongressPushType.NONE) return hydrated to "Select a lobbying push method"

    if (pushType == CongressPushType.APPROVAL && hydrated.commissionerApproval < APPROVAL_PUSH_COST + 10) {
      return hydrated to "Insufficient Commissioner Approval to spend -$APPROVAL_PUSH_COST"
    }
    if (pushType == CongressPushType.TREASURY && hydrated.treasury < TREASURY_LOBBY_COST) {
      return hydrated to "Need $2.00M Treasury funds for lobbying push"
    }

    val boostedPolicy = when (bloc) {
      CongressBloc.PLAYERS -> policy.copy(playerBlocSupport = (policy.playerBlocSupport + LOBBY_BLOC_SWING).coerceIn(0, 100))
      CongressBloc.CLUBS -> policy.copy(clubBlocSupport = (policy.clubBlocSupport + LOBBY_BLOC_SWING).coerceIn(0, 100))
      CongressBloc.SPONSORS -> policy.copy(sponsorBlocSupport = (policy.sponsorBlocSupport + LOBBY_BLOC_SWING).coerceIn(0, 100))
    }
    val nextBook = hydrated.rulebook.toMutableMap().apply { put(ruleId.name, boostedPolicy) }
    val nextApproval = if (pushType == CongressPushType.APPROVAL) {
      (hydrated.commissionerApproval - APPROVAL_PUSH_COST).coerceIn(10, 100)
    } else hydrated.commissionerApproval
    val nextTreasury = if (pushType == CongressPushType.TREASURY) {
      hydrated.treasury - TREASURY_LOBBY_COST
    } else hydrated.treasury
    val costLabel = if (pushType == CongressPushType.APPROVAL) "-5 Approval" else "-$2.00M"

    val news = NewsItem(
      id = "n_lobby_${ruleId.name}_${bloc.name}_${System.currentTimeMillis() % 10_000}",
      week = hydrated.currentWeek,
      season = hydrated.seasonYear,
      category = NewsCategory.BOARD,
      headline = "Congress Lobby: ${bloc.label} +$LOBBY_BLOC_SWING on ${policy.id.shortLabel}",
      detail = "Spent $costLabel to lift weighted tally to ${boostedPolicy.weightedSupport}%."
    )

    return hydrated.copy(
      rulebook = nextBook,
      commissionerApproval = nextApproval,
      treasury = nextTreasury,
      treasuryHistory = if (pushType == CongressPushType.TREASURY) {
        (hydrated.treasuryHistory + (nextTreasury / 1_000_000.0)).takeLast(20)
      } else hydrated.treasuryHistory,
      newsFeed = (listOf(news) + hydrated.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Lobbied ${bloc.label} (+$LOBBY_BLOC_SWING) • Now ${boostedPolicy.weightedSupport}%"
  }

  /**
   * Tallies the Rules Congress floor vote (Players 40%, Clubs 30%, Sponsors 30%; passes at >= 50).
   * Optionally applies a last-second commissionerPush before tallying.
   */
  fun castCongressVote(
    state: GameState,
    ruleId: RuleId,
    commissionerPush: CongressPushType = CongressPushType.NONE,
    pushBloc: CongressBloc = CongressBloc.PLAYERS
  ): Pair<GameState, String> {
    var working = ensureGovernanceHydrated(state)
    if (commissionerPush != CongressPushType.NONE) {
      val (pushed, pushMsg) = lobbyCongressBloc(working, ruleId, pushBloc, commissionerPush)
      if (pushed === working) return working to pushMsg
      working = pushed
    }

    val policy = working.rulebook[ruleId.name] ?: return working to "Rule not found"
    val tally = policy.weightedSupport
    val passed = tally >= 50
    val wasEnacted = policy.enacted

    val updatedPolicy = policy.copy(
      enacted = passed,
      lastVotedYear = working.seasonYear
    )
    val nextBook = working.rulebook.toMutableMap().apply { put(ruleId.name, updatedPolicy) }
    var nextState = working.copy(
      rulebook = nextBook,
      congressConvenedYear = maxOf(working.congressConvenedYear, working.seasonYear)
    )

    // Apply live rule mechanics when enacted for the first time (or re-affirmed from inactive)
    if (passed && !wasEnacted) {
      nextState = applyRuleEnactmentEffects(nextState, ruleId)
    }

    val statusText = if (passed) "ENACTED" else "DEFEATED"
    val news = NewsItem(
      id = "n_vote_${ruleId.name}_s${working.seasonYear}_${System.currentTimeMillis() % 10_000}",
      week = working.currentWeek,
      season = working.seasonYear,
      category = NewsCategory.BOARD,
      headline = "Congress Vote $statusText: ${policy.title} ($tally%)",
      detail = "P ${policy.playerBlocSupport}% (40%) • C ${policy.clubBlocSupport}% (30%) • S ${policy.sponsorBlocSupport}% (30%)."
    )

    return nextState.copy(
      newsFeed = (listOf(news) + nextState.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "${policy.id.shortLabel} $statusText ($tally% weighted vote)"
  }

  private fun applyRuleEnactmentEffects(state: GameState, ruleId: RuleId): GameState {
    return when (ruleId) {
      RuleId.SHOT_SERVE_CLOCK -> {
        val updatedBrands = state.brands.map { b ->
          if (b.strictness >= 65) b.copy(renewalSatisfaction = (b.renewalSatisfaction + 6).coerceIn(15, 110)) else b
        }
        val updatedPlayers = state.players.map { p ->
          if (!p.retired) p.copy(morale = (p.morale - 3).coerceIn(20, 100)) else p
        }
        state.copy(
          brands = updatedBrands,
          players = updatedPlayers,
          rulebookEnforcementsThisSeason = state.rulebookEnforcementsThisSeason + 1
        )
      }

      RuleId.ELECTRONIC_LINE_CALLING -> {
        val updatedVenues = state.venues.map { v ->
          if (v.charterStrictness >= 60 || v.supportsTennis) {
            v.copy(boardSatisfaction = (v.boardSatisfaction - 5).coerceIn(15, 100))
          } else v
        }
        state.copy(
          venues = updatedVenues,
          lastSeasonMajorRatingAvg = (state.lastSeasonMajorRatingAvg + 2).coerceIn(35, 99),
          rulebookEnforcementsThisSeason = state.rulebookEnforcementsThisSeason + 1
        )
      }

      RuleId.GOLF_BALL_ROLLBACK -> {
        val updatedBrands = state.brands.map { b ->
          if (b.category == BrandCategory.GOLF_CLUBS_BALLS && b.strictness >= 65) {
            b.copy(renewalSatisfaction = (b.renewalSatisfaction + 8).coerceIn(15, 110))
          } else b
        }
        val updatedPlayers = state.players.map { p ->
          if (!p.retired && p.sport == SportType.GOLF && (p.golfRatings?.drivingDistance ?: 0) >= 86) {
            p.copy(
              brandLoyalty = (p.brandLoyalty - 10).coerceAtLeast(15),
              rivalTourTemptation = (p.rivalTourTemptation + 7).coerceAtMost(100),
              morale = (p.morale - 4).coerceIn(20, 100)
            )
          } else p
        }
        state.copy(
          brands = updatedBrands,
          players = updatedPlayers,
          equipmentRollbackActive = true,
          rulebookEnforcementsThisSeason = state.rulebookEnforcementsThisSeason + 1
        )
      }

      RuleId.EQUAL_PURSE_MANDATE -> {
        val mensAvg = state.tournaments
          .filter { it.division == TourDivision.MENS && it.status != EventStatus.COMPLETE }
          .map { it.purse }.average().takeIf { !it.isNaN() }?.roundToLong() ?: 4_500_000L
        val updatedTourneys = state.tournaments.map { t ->
          if (t.status != EventStatus.COMPLETE && t.division == TourDivision.WOMENS && t.purse < mensAvg) {
            t.copy(purse = mensAvg)
          } else t
        }
        val updatedPlayers = state.players.map { p ->
          if (!p.retired && p.division == TourDivision.WOMENS) {
            p.copy(morale = (p.morale + 8).coerceIn(20, 100))
          } else p
        }
        state.copy(
          tournaments = updatedTourneys,
          players = updatedPlayers,
          commissionerApproval = (state.commissionerApproval + 7).coerceIn(10, 100)
        )
      }
    }
  }

  /**
   * Generates weekly Integrity Unit cases scaled by player scandalRisk and enacted rules.
   * SHOT_SERVE_CLOCK cuts SLOW_PLAY chance by 65%; ELECTRONIC_LINE_CALLING cuts LINE_CALL_DISSENT by 70%.
   */
  fun evaluateIntegrityCases(
    state: GameState,
    rng: Random = Random.Default
  ): Pair<GameState, IntegrityCase?> {
    val openCount = state.openIntegrityCases.count { it.status == IntegrityCaseStatus.OPEN }
    if (openCount >= 5) return state to null

    val openPlayerIds = state.openIntegrityCases
      .filter { it.status == IntegrityCaseStatus.OPEN }
      .map { it.playerId }.toSet()
    val candidates = state.players.filter { !it.retired && it.suspendedWeeksRemaining == 0 && it.id !in openPlayerIds }
    if (candidates.isEmpty()) return state to null

    val avgScandal = candidates.map { it.scandalRisk }.average()
    val spawnChance = (0.18 + (avgScandal / 110.0)).coerceIn(0.18, 0.72)
    if (rng.nextDouble() >= spawnChance) return state to null

    val suspect = candidates.sortedByDescending { it.scandalRisk + rng.nextInt(0, 28) }.first()
    val shotClockActive = state.isRuleEnacted(RuleId.SHOT_SERVE_CLOCK)
    val autoLinesActive = state.isRuleEnacted(RuleId.ELECTRONIC_LINE_CALLING)
    val rollbackActive = state.isRuleEnacted(RuleId.GOLF_BALL_ROLLBACK)

    val weightedCategories = mutableListOf<Pair<IntegrityCategory, Int>>()
    val slowWeight = if (shotClockActive) 11 else 32 // ~65% reduction
    weightedCategories.add(IntegrityCategory.SLOW_PLAY to slowWeight)

    val equipWeight = if (suspect.sport == SportType.GOLF && rollbackActive && (suspect.golfRatings?.drivingDistance ?: 0) >= 84) 38 else 20
    weightedCategories.add(IntegrityCategory.EQUIPMENT_NONCOMPLIANCE to equipWeight)

    if (suspect.sport == SportType.TENNIS) {
      val dissentWeight = if (autoLinesActive) 8 else 28
      weightedCategories.add(IntegrityCategory.LINE_CALL_DISSENT to dissentWeight)
    }
    weightedCategories.add(IntegrityCategory.BETTING_ALERT to (12 + suspect.scandalRisk / 3))

    val totalWeight = weightedCategories.sumOf { it.second }
    var roll = rng.nextInt(totalWeight)
    var chosen = weightedCategories.first().first
    for ((cat, w) in weightedCategories) {
      if (roll < w) {
        chosen = cat
        break
      }
      roll -= w
    }

    val evidence = (32 + (suspect.scandalRisk * 0.55).roundToInt() + rng.nextInt(-10, 22)).coerceIn(18, 98)
    val proposedFine = when (chosen) {
      IntegrityCategory.SLOW_PLAY -> 150_000L
      IntegrityCategory.EQUIPMENT_NONCOMPLIANCE -> 350_000L
      IntegrityCategory.LINE_CALL_DISSENT -> 225_000L
      IntegrityCategory.BETTING_ALERT -> 650_000L
    }
    val suspensionWeeks = when (chosen) {
      IntegrityCategory.SLOW_PLAY -> 1
      IntegrityCategory.EQUIPMENT_NONCOMPLIANCE -> 2
      IntegrityCategory.LINE_CALL_DISSENT -> 1
      IntegrityCategory.BETTING_ALERT -> 4
    }

    val newCase = IntegrityCase(
      id = "int_${suspect.id}_w${state.currentWeek}_${rng.nextInt(100, 999)}",
      week = state.currentWeek,
      sport = suspect.sport,
      playerId = suspect.id,
      category = chosen,
      evidenceStrength = evidence,
      proposedFine = proposedFine,
      suspensionWeeks = suspensionWeeks,
      status = IntegrityCaseStatus.OPEN
    )
    val news = NewsItem(
      id = "n_int_${newCase.id}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.BOARD,
      headline = "Integrity Docket: ${suspect.name} (${chosen.label})",
      detail = "Evidence $evidence/100 • Proposed ${FinanceEngine.formatMoneyCompact(proposedFine)} fine or ${suspensionWeeks}-wk ban."
    )

    return state.copy(
      openIntegrityCases = (listOf(newCase) + state.openIntegrityCases).take(20),
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to newCase
  }

  /**
   * Executes a commissioner ruling (FINE, SUSPEND, or DISMISS) on an open Integrity Unit case.
   */
  fun resolveIntegrityCase(
    state: GameState,
    caseId: String,
    ruling: IntegrityRuling
  ): Pair<GameState, String> {
    val target = state.openIntegrityCases.firstOrNull { it.id == caseId && it.status == IntegrityCaseStatus.OPEN }
      ?: return state to "Integrity case not found or already closed"
    val player = state.players.firstOrNull { it.id == target.playerId }
      ?: return state to "Player not found"

    val nextStatus = when (ruling) {
      IntegrityRuling.FINE -> IntegrityCaseStatus.FINED
      IntegrityRuling.SUSPEND -> IntegrityCaseStatus.SUSPENDED
      IntegrityRuling.DISMISS -> IntegrityCaseStatus.DISMISSED
    }
    val updatedCases = state.openIntegrityCases.map {
      if (it.id == target.id) it.copy(status = nextStatus) else it
    }
    val activeBrandIds = state.activeSponsorDeals.values.filterNotNull().toSet()

    return when (ruling) {
      IntegrityRuling.FINE -> {
        val strongEvidence = target.evidenceStrength >= 50
        val approvalDelta = if (strongEvidence) 2 else -2
        val sponsorDelta = if (strongEvidence) 3 else 0
        val nextTreasury = state.treasury + target.proposedFine
        val updatedPlayers = state.players.map { p ->
          if (p.id == player.id) p.copy(
            morale = (p.morale - 6).coerceIn(20, 100),
            scandalRisk = (p.scandalRisk - 10).coerceAtLeast(2)
          ) else p
        }
        val updatedBrands = state.brands.map { b ->
          if (b.id in activeBrandIds) b.copy(renewalSatisfaction = (b.renewalSatisfaction + sponsorDelta).coerceIn(15, 110)) else b
        }
        val news = NewsItem(
          id = "n_intr_fine_${target.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.FINANCE,
          headline = "${player.name} Fined ${FinanceEngine.formatMoneyCompact(target.proposedFine)} (${target.category.label})",
          detail = "Integrity ruling deposited into Treasury • Scandal risk trimmed -10."
        )
        state.copy(
          treasury = nextTreasury,
          commissionerApproval = (state.commissionerApproval + approvalDelta).coerceIn(10, 100),
          players = updatedPlayers,
          brands = updatedBrands,
          openIntegrityCases = updatedCases,
          treasuryHistory = (state.treasuryHistory + (nextTreasury / 1_000_000.0)).takeLast(20),
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "Fined ${player.name} ${FinanceEngine.formatMoneyCompact(target.proposedFine)}"
      }

      IntegrityRuling.SUSPEND -> {
        val strongEvidence = target.evidenceStrength >= 45
        val approvalDelta = if (strongEvidence) 4 else -4
        val sponsorDelta = if (strongEvidence) 6 else 1
        val updatedPlayers = state.players.map { p ->
          if (p.id == player.id) p.copy(
            suspendedWeeksRemaining = maxOf(p.suspendedWeeksRemaining, target.suspensionWeeks),
            morale = (p.morale - 14).coerceIn(15, 100),
            scandalRisk = (p.scandalRisk - 22).coerceAtLeast(2),
            rivalTourTemptation = (p.rivalTourTemptation + 10).coerceAtMost(100)
          ) else p
        }
        val updatedBrands = state.brands.map { b ->
          if (b.id in activeBrandIds) b.copy(renewalSatisfaction = (b.renewalSatisfaction + sponsorDelta).coerceIn(15, 110)) else b
        }
        val news = NewsItem(
          id = "n_intr_sus_${target.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.BOARD,
          headline = "${player.name} Suspended ${target.suspensionWeeks} Wk(s) (${target.category.label})",
          detail = "Ineligible for upcoming fields • Sponsors +$sponsorDelta satisfaction."
        )
        state.copy(
          commissionerApproval = (state.commissionerApproval + approvalDelta).coerceIn(10, 100),
          players = updatedPlayers,
          brands = updatedBrands,
          openIntegrityCases = updatedCases,
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "Suspended ${player.name} for ${target.suspensionWeeks} week(s)"
      }

      IntegrityRuling.DISMISS -> {
        val weakEvidence = target.evidenceStrength < 50
        val approvalDelta = if (weakEvidence) 2 else -5
        val sponsorDelta = if (weakEvidence) 0 else -5
        val updatedPlayers = state.players.map { p ->
          if (p.id == player.id) p.copy(
            morale = (p.morale + 5).coerceIn(20, 100),
            scandalRisk = (p.scandalRisk + if (weakEvidence) 0 else 6).coerceAtMost(99)
          ) else p
        }
        val updatedBrands = state.brands.map { b ->
          if (b.id in activeBrandIds) b.copy(renewalSatisfaction = (b.renewalSatisfaction + sponsorDelta).coerceIn(15, 110)) else b
        }
        val news = NewsItem(
          id = "n_intr_dis_${target.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.BOARD,
          headline = "Integrity Case Dismissed: ${player.name}",
          detail = if (weakEvidence) "Insufficient evidence (${target.evidenceStrength}/100); player cleared." else "Dismissal sparked sponsor backlash ($sponsorDelta sat)."
        )
        state.copy(
          commissionerApproval = (state.commissionerApproval + approvalDelta).coerceIn(10, 100),
          players = updatedPlayers,
          brands = updatedBrands,
          openIntegrityCases = updatedCases,
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "Dismissed case against ${player.name}"
      }
    }
  }
}
