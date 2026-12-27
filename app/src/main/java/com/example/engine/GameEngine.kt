package com.example.engine

import com.example.data.InitialCalendarData
import com.example.data.InitialDealsData
import com.example.data.InitialEventsData
import com.example.data.InitialRosterData
import com.example.data.InitialVenuesData
import com.example.data.SponsorBrandsData
import com.example.model.BrandCategory
import com.example.model.BroadcastDeal
import com.example.model.CommissionerArchetype
import com.example.model.CommissionerDecision
import com.example.model.DecisionCategory
import com.example.model.DecisionOption
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.GolfFormat
import com.example.model.NewsCategory
import com.example.model.NewsItem
import com.example.model.SeasonBroadcastOffer
import com.example.model.SeasonSnapshot
import com.example.model.SportType
import com.example.model.StartingEra
import com.example.model.TourDivision
import com.example.model.TourFocus
import com.example.model.Tournament
import com.example.model.UpgradeType
import kotlin.math.roundToLong
import kotlin.random.Random

object GameEngine {

  fun createNewGame(
    tourName: String = "Gilded Tour",
    commissionerName: String = "Director Vance"
  ): GameState = startNewLeague(
    tourName = tourName,
    commissionerName = commissionerName,
    tourFocus = TourFocus.DUAL_COMMISSIONER,
    divisionMode = TourDivision.COMBINED,
    startingEra = StartingEra.MODERN_STREAMING,
    archetype = CommissionerArchetype.CORPORATE_MOGUL
  )

  fun startNewLeague(
    tourName: String = "Gilded Tour",
    commissionerName: String = "Director Vance",
    tourFocus: TourFocus = TourFocus.DUAL_COMMISSIONER,
    divisionMode: TourDivision = TourDivision.COMBINED,
    startingEra: StartingEra = StartingEra.MODERN_STREAMING,
    archetype: CommissionerArchetype = CommissionerArchetype.CORPORATE_MOGUL
  ): GameState {
    val cleanTourName = tourName.trim().ifBlank { "Gilded Tour" }
    val cleanCommName = commissionerName.trim().ifBlank { "Director Vance" }

    val eraTreasury = when (startingEra) {
      StartingEra.TRADITIONAL_PURIST -> 22_000_000L
      StartingEra.MODERN_STREAMING -> 28_500_000L
      StartingEra.GLOBAL_SUPER_TOUR -> 38_000_000L
    }
    val eraPrestige = when (startingEra) {
      StartingEra.TRADITIONAL_PURIST -> 78
      StartingEra.MODERN_STREAMING -> 70
      StartingEra.GLOBAL_SUPER_TOUR -> 74
    }
    val eraApproval = when (startingEra) {
      StartingEra.TRADITIONAL_PURIST -> 74
      StartingEra.MODERN_STREAMING -> 72
      StartingEra.GLOBAL_SUPER_TOUR -> 70
    }
    val purseScale = when (startingEra) {
      StartingEra.TRADITIONAL_PURIST -> 0.85
      StartingEra.MODERN_STREAMING -> 1.0
      StartingEra.GLOBAL_SUPER_TOUR -> 1.25
    }
    val eraScandalDelta = when (startingEra) {
      StartingEra.TRADITIONAL_PURIST -> -4
      StartingEra.MODERN_STREAMING -> 0
      StartingEra.GLOBAL_SUPER_TOUR -> 6
    }
    val eraRivalDelta = when (startingEra) {
      StartingEra.TRADITIONAL_PURIST -> -10
      StartingEra.MODERN_STREAMING -> 0
      StartingEra.GLOBAL_SUPER_TOUR -> 18
    }
    val eraMoraleDelta = when (startingEra) {
      StartingEra.TRADITIONAL_PURIST -> 2
      StartingEra.MODERN_STREAMING -> 0
      StartingEra.GLOBAL_SUPER_TOUR -> 4
    }

    val archTreasury = if (archetype == CommissionerArchetype.CORPORATE_MOGUL) 6_000_000L else 0L
    val archApproval = when (archetype) {
      CommissionerArchetype.PLAYERS_CHAMPION -> 4
      CommissionerArchetype.CORPORATE_MOGUL -> -2
      CommissionerArchetype.RULEBOOK_TRADITIONALIST -> 2
    }
    val archPrestige = when (archetype) {
      CommissionerArchetype.PLAYERS_CHAMPION -> 0
      CommissionerArchetype.CORPORATE_MOGUL -> 2
      CommissionerArchetype.RULEBOOK_TRADITIONALIST -> 6
    }
    val archMorale = when (archetype) {
      CommissionerArchetype.PLAYERS_CHAMPION -> 8
      CommissionerArchetype.CORPORATE_MOGUL -> -2
      CommissionerArchetype.RULEBOOK_TRADITIONALIST -> -2
    }
    val archRival = when (archetype) {
      CommissionerArchetype.PLAYERS_CHAMPION -> -10
      CommissionerArchetype.CORPORATE_MOGUL -> 2
      CommissionerArchetype.RULEBOOK_TRADITIONALIST -> -4
    }
    val archScandal = if (archetype == CommissionerArchetype.RULEBOOK_TRADITIONALIST) -8 else 0

    val startingTreasury = (eraTreasury + archTreasury).coerceAtLeast(12_000_000L)
    val startingPrestige = (eraPrestige + archPrestige).coerceIn(40, 95)
    val startingApproval = (eraApproval + archApproval).coerceIn(40, 95)

    val adjustedPlayers = InitialRosterData.createInitialPlayers().map { p ->
      p.copy(
        morale = (p.morale + eraMoraleDelta + archMorale).coerceIn(30, 100),
        scandalRisk = (p.scandalRisk + eraScandalDelta + archScandal).coerceIn(2, 95),
        rivalTourTemptation = (p.rivalTourTemptation + eraRivalDelta + archRival).coerceIn(2, 95)
      )
    }

    val calendar = buildCalendarForLeague(
      seasonYear = 2026,
      tourFocus = tourFocus,
      divisionMode = divisionMode,
      purseScale = purseScale
    )

    val deals = InitialDealsData.createBroadcastDeals().map { deal ->
      when (startingEra) {
        StartingEra.MODERN_STREAMING -> if (deal.coverage == "DUAL" && deal.isActive) {
          deal.copy(audienceReachMillions = (deal.audienceReachMillions * 1.12))
        } else deal
        else -> deal
      }
    }

    val openingEvent = calendar.firstOrNull { it.status == EventStatus.ACTIVE } ?: calendar.firstOrNull()
    val newsItems = buildList {
      add(
        NewsItem(
          id = "n_init_1",
          week = 1,
          season = 2026,
          category = NewsCategory.BOARD,
          headline = "2026 $cleanTourName Season Opens (${tourFocus.label})",
          detail = "$cleanCommName (${archetype.label}) leads the ${divisionMode.label} tour in the ${startingEra.label} era across ${calendar.size} events."
        )
      )
      if (openingEvent != null) {
        add(
          NewsItem(
            id = "n_init_2",
            week = openingEvent.week,
            season = 2026,
            category = if (openingEvent.sport == SportType.GOLF) NewsCategory.GOLF else NewsCategory.TENNIS,
            headline = "${openingEvent.name} highlights Opening Stretch",
            detail = "Week ${openingEvent.week} • ${openingEvent.tier.label} • Purse ${FinanceEngine.formatMoneyCompact(openingEvent.purse)}."
          )
        )
      }
    }

    val seededBrands = SponsorBrandsData.seedBrands(adjustedPlayers)
    val syncedPlayers = SponsorEngine.syncPlayerEndorsementsFromBrands(adjustedPlayers, seededBrands)
    val baseState = GameState(
      tourName = cleanTourName,
      commissionerName = cleanCommName,
      seasonYear = 2026,
      currentWeek = 1,
      maxWeeks = 44,
      divisionMode = divisionMode,
      tourFocus = tourFocus,
      startingEra = startingEra,
      commissionerArchetype = archetype,
      treasury = startingTreasury,
      commissionerApproval = startingApproval,
      tourPrestige = startingPrestige,
      players = syncedPlayers,
      venues = InitialVenuesData.createInitialVenues(),
      tournaments = calendar,
      broadcastDeals = deals,
      sponsors = InitialDealsData.createSponsors(),
      brands = seededBrands,
      activeSponsorDeals = SponsorBrandsData.initialActiveDeals(),
      mediaDeals = BroadcastCrossoverEngine.seedInitialMediaDeals(),
      rulebook = GovernanceIntegrityEngine.seedRulebook(),
      rivalTour = RivalTourEngine.seedInitialRivalTour(),
      newsFeed = newsItems,
      treasuryHistory = listOf(startingTreasury / 1_000_000.0),
      approvalHistory = listOf(startingApproval.toDouble()),
      saveVersion = 11
    )
    val withWar = SponsorEngine.generateSponsorBiddingWar(baseState, BrandCategory.LUXURY_APPAREL).first
    val withCharters = ClubSetupEngine.evaluateClubCharters(withWar).first
    return BroadcastCrossoverEngine.generateMediaAuctions(withCharters).first
  }

  private fun buildCalendarForLeague(
    seasonYear: Int,
    tourFocus: TourFocus,
    divisionMode: TourDivision,
    purseScale: Double = 1.0
  ): List<Tournament> {
    val filtered = InitialCalendarData.createSeasonCalendar(seasonYear)
      .filter { t ->
        when (tourFocus) {
          TourFocus.GOLF_ONLY -> t.sport == SportType.GOLF
          TourFocus.TENNIS_ONLY -> t.sport == SportType.TENNIS
          TourFocus.DUAL_COMMISSIONER -> true
        }
      }
      .map { t ->
        val adjustedDivision = when (divisionMode) {
          TourDivision.MENS -> TourDivision.MENS
          TourDivision.WOMENS -> TourDivision.WOMENS
          TourDivision.COMBINED -> t.division
        }
        val scaledPurse = ((t.purse * purseScale) / 100_000.0).roundToLong() * 100_000L
        t.copy(
          division = adjustedDivision,
          purse = scaledPurse.coerceIn(1_500_000L, 12_000_000L),
          status = EventStatus.UPCOMING
        )
      }
    if (filtered.isEmpty()) return filtered
    val firstActiveIndex = filtered.indexOfFirst { it.week == 1 }.takeIf { it >= 0 } ?: 0
    return filtered.mapIndexed { idx, t ->
      if (idx == firstActiveIndex) t.copy(status = EventStatus.ACTIVE) else t
    }
  }

  fun advanceWeek(state: GameState, rng: Random = Random.Default): Pair<GameState, String> {
    var working = state
    val newNews = mutableListOf<NewsItem>()
    var eventGateIncome = 0L
    var eventPurseExpense = 0L

    // 1. Simulate any ACTIVE event in the current week that hasn't completed
    val activeIdx = working.tournaments.indexOfFirst { it.week == working.currentWeek && it.status != EventStatus.COMPLETE }
    if (activeIdx >= 0) {
      val tourney = working.tournaments[activeIdx]
      val venue = working.venueById(tourney.venueId) ?: working.venues.first()
      val telemetry = FinanceEngine.estimateEventRevenue(tourney, venue, working)
      eventGateIncome = telemetry.gateRevenue
      eventPurseExpense = tourney.purse

      val updatedTourneyBase = tourney.copy(
        attendance = telemetry.attendance,
        gateRevenue = telemetry.gateRevenue,
        tvRating = telemetry.tvRating
      )

      val (finishedTourney, updatedPlayers, headline, detail, justCareerSlam) = when (tourney.sport) {
        SportType.GOLF -> {
          val out = GolfEngine.simulate(
            updatedTourneyBase,
            working.players,
            venue,
            rng,
            golfBallRollback = working.isRuleEnacted(com.example.model.RuleId.GOLF_BALL_ROLLBACK)
          )
          SimResultBundle(out.updatedTournament, out.updatedPlayers, out.headline, out.detail, out.justCompletedCareerGrandSlam)
        }
        SportType.TENNIS -> {
          val out = TennisEngine.simulate(updatedTourneyBase, working.players, venue, rng)
          SimResultBundle(out.updatedTournament, out.updatedPlayers, out.headline, out.detail, out.justCompletedCareerGrandSlam)
        }
      }

      val updatedTournaments = working.tournaments.toMutableList().apply { set(activeIdx, finishedTourney) }
      val updatedVenues = working.venues.map { v ->
        if (v.id == venue.id) {
          v.copy(
            eventsHosted = v.eventsHosted + 1,
            lifetimeRevenue = v.lifetimeRevenue + telemetry.gateRevenue
          )
        } else v
      }

      newNews.add(
        NewsItem(
          id = "n_${working.seasonYear}_${working.currentWeek}_${tourney.id}",
          week = working.currentWeek,
          season = working.seasonYear,
          category = if (tourney.sport == SportType.GOLF) NewsCategory.GOLF else NewsCategory.TENNIS,
          headline = headline,
          detail = "$detail • TV ${telemetry.tvRating}M • Gate ${FinanceEngine.formatMoneyCompact(telemetry.gateRevenue)}"
        )
      )

      working = working.copy(
        tournaments = updatedTournaments,
        players = updatedPlayers,
        venues = updatedVenues
      )
      if (finishedTourney.status == EventStatus.COMPLETE) {
        working = attachChampionReveal(working, finishedTourney, justCareerSlam)
      }
    }

    // 2. Unified Weekly Finances (Broadcast + Corporate Hospitality + Sponsors + Gate - Purses - Upkeep - Ops)
    val broadcastIncome = working.weeklyBroadcastIncome
    val hospitalityIncome = RankingsEconomyEngine.weeklyCorporateHospitality(working)
    val sponsorIncome = working.weeklySponsorIncome
    val venueUpkeep = working.weeklyVenueUpkeep
    val tourOps = working.weeklyTourOps
    val netCash = (broadcastIncome + hospitalityIncome + eventGateIncome + sponsorIncome) - (eventPurseExpense + venueUpkeep + tourOps)
    val nextTreasury = working.treasury + netCash
    val ledgerEntry = FinanceEngine.buildWeeklyEntry(working, eventGateIncome, eventPurseExpense, nextTreasury)

    // 3. Approval drift + rolling point decay + off-week fatigue recovery
    val approvalDelta = buildApprovalDelta(working, netCash)
    val nextApproval = (working.commissionerApproval + approvalDelta).coerceIn(10, 100)
    val sponsorMoraleLift = working.activeSponsors.sumOf { it.moraleBonus }
    val activeParticipantIds = working.tournaments
      .filter { it.week == working.currentWeek }
      .flatMap { t ->
        t.golfLeaderboard.map { it.playerId } +
          t.tennisMatches.flatMap { listOf(it.playerAId, it.playerBId) }
      }.toSet()
    val nextPlayers = RankingsEconomyEngine.applyWeeklyDecayAndRecovery(
      players = working.players,
      activeParticipantIds = activeParticipantIds,
      sponsorMoraleLift = sponsorMoraleLift
    )

    // 4. Decrement active contract durations (auto-renew warning news if expiring)
    val nextDeals = working.broadcastDeals.map { deal ->
      if (!deal.isActive) deal else {
        val left = (deal.weeksRemaining - 1).coerceAtLeast(0)
        if (left == 0) {
          newNews.add(
            NewsItem(
              id = "n_exp_${deal.id}_${working.currentWeek}",
              week = working.currentWeek,
              season = working.seasonYear,
              category = NewsCategory.FINANCE,
              headline = "${deal.networkName} contract expired",
              detail = "Visit Finance to negotiate a new broadcast partnership."
            )
          )
        }
        deal.copy(weeksRemaining = left, isActive = left > 0)
      }
    }

    val nextSponsors = working.sponsors.map { sp ->
      if (!sp.isActive) sp else {
        val left = (sp.weeksRemaining - 1).coerceAtLeast(0)
        sp.copy(weeksRemaining = left, isActive = left > 0)
      }
    }

    val nextWeek = working.currentWeek + 1
    val historyTreasury = (working.treasuryHistory + (nextTreasury / 1_000_000.0)).takeLast(20)
    val historyApproval = (working.approvalHistory + nextApproval.toDouble()).takeLast(20)

    // 5. Handle Season Rollover vs Next Week
    if (nextWeek > working.maxWeeks) {
      val golfChamp = working.golfRanking.firstOrNull()?.name ?: "TBD"
      val tennisChamp = working.tennisRanking.firstOrNull()?.name ?: "TBD"
      val seasonLedger = (working.ledger + ledgerEntry).filter { it.season == working.seasonYear }
      val totalRev = seasonLedger.sumOf { it.broadcastIncome + it.gateIncome + it.sponsorIncome }
      val totalPurses = seasonLedger.sumOf { it.purseExpense }
      val snapshot = SeasonSnapshot(
        seasonYear = working.seasonYear,
        endingTreasury = nextTreasury,
        endingApproval = nextApproval,
        golfChampion = golfChamp,
        tennisChampion = tennisChamp,
        totalRevenue = totalRev,
        totalPurses = totalPurses,
        broadcastReach = working.totalBroadcastReach
      )
      val newYear = working.seasonYear + 1
      val (rolloverPlayers, nextHofIds, progressionNotes) = RankingsEconomyEngine.runOffSeasonProgression(
        players = nextPlayers,
        existingHofIds = working.hallOfFameIds,
        seasonYear = newYear,
        rng = rng
      )
      progressionNotes.take(4).forEachIndexed { i, note ->
        newNews.add(
          NewsItem(
            id = "n_prog_${newYear}_$i",
            week = 1,
            season = newYear,
            category = NewsCategory.BOARD,
            headline = note,
            detail = "Off-season roster update for Season $newYear."
          )
        )
      }
      newNews.add(
        0,
        NewsItem(
          id = "n_season_$newYear",
          week = 1,
          season = newYear,
          category = NewsCategory.BOARD,
          headline = "Season $newYear Commences — Champions Crowned!",
          detail = "Golf Champion: $golfChamp • Tennis Champion: $tennisChamp. Standings decayed & rookies drafted."
        )
      )

      val autoNominees = rolloverPlayers
        .filter { p ->
          p.id !in nextHofIds &&
            (p.majorsWon >= 4 || p.weeksAtWorldNo1 >= 50 || (p.retired && p.careerEarnings >= 35_000_000L))
        }
        .map { it.id }

      val rolledState = working.copy(
        seasonYear = newYear,
        currentWeek = 1,
        treasury = nextTreasury,
        commissionerApproval = nextApproval,
        tourPrestige = (working.tourPrestige + 2).coerceIn(30, 100),
        players = rolloverPlayers,
        hallOfFameIds = nextHofIds,
        hofNomineeIds = (working.hofNomineeIds + autoNominees).distinct(),
        pendingSeasonRecap = snapshot,
        tournaments = buildCalendarForLeague(
          seasonYear = newYear,
          tourFocus = working.tourFocus,
          divisionMode = working.divisionMode,
          purseScale = when (working.startingEra) {
            StartingEra.TRADITIONAL_PURIST -> 0.85
            StartingEra.MODERN_STREAMING -> 1.0
            StartingEra.GLOBAL_SUPER_TOUR -> 1.25
          }
        ),
        broadcastDeals = nextDeals,
        sponsors = nextSponsors,
        pendingDecision = null,
        pendingClubCharters = emptyList(),
        newsFeed = (newNews + working.newsFeed).take(40),
        ledger = (working.ledger + ledgerEntry).takeLast(64),
        treasuryHistory = historyTreasury,
        approvalHistory = historyApproval,
        seasonArchive = listOf(snapshot) + working.seasonArchive,
        lastSavedTimestamp = System.currentTimeMillis()
      )
      val (withRenewals, renewalNews) = SponsorEngine.evaluateContractRenewals(rolledState)
      val mergedRenewals = if (renewalNews.isNotEmpty()) {
        withRenewals.copy(newsFeed = (renewalNews + withRenewals.newsFeed).take(40))
      } else withRenewals
      val withBidWar = SponsorEngine.generateSponsorBiddingWar(mergedRenewals, null, rng).first
      val withPlaques = LegacyShowcaseEngine.ensurePlaquesHydrated(withBidWar)
      val tickedMedia = BroadcastCrossoverEngine.tickSeasonMediaDeals(withPlaques)
      val (withMediaAuctions, mediaNews) = BroadcastCrossoverEngine.generateMediaAuctions(tickedMedia, rng)
      val (auditedRollover, auditLine) = SaveGuard.runSeasonIntegrityAudit(withMediaAuctions)
      val renewalHint = if (renewalNews.isNotEmpty()) " ${renewalNews.size} brand renewal(s) open!" else ""
      val mediaHint = if (mediaNews.isNotEmpty()) " ${mediaNews.size} media auction(s)!" else ""
      return auditedRollover to "Season $newYear started! $auditLine$renewalHint$mediaHint"
    }

    // Activate next week's tournament
    val activatedTournaments = working.tournaments.map { t ->
      if (t.week == nextWeek && t.status == EventStatus.UPCOMING) t.copy(status = EventStatus.ACTIVE) else t
    }

    // Dynamic CrisisEvent check weighted by player scandalRisk and rivalTourTemptation
    val pendingDecision = if (working.pendingDecision == null) {
      maybeTriggerCrisis(working, nextPlayers, nextWeek, rng)
    } else {
      working.pendingDecision
    }

    val preDefectionState = working.copy(
      currentWeek = nextWeek,
      treasury = nextTreasury,
      commissionerApproval = nextApproval,
      players = nextPlayers,
      tournaments = activatedTournaments,
      broadcastDeals = nextDeals,
      sponsors = nextSponsors,
      pendingDecision = pendingDecision,
      newsFeed = (newNews + working.newsFeed).take(40),
      ledger = (working.ledger + ledgerEntry).takeLast(64),
      treasuryHistory = historyTreasury,
      approvalHistory = historyApproval,
      lastSavedTimestamp = System.currentTimeMillis()
    )
    val (postDefectionState, _) = SponsorEngine.evaluatePlayerDefections(preDefectionState, false, rng)
    val (postCharterState, charterNews) = ClubSetupEngine.evaluateClubCharters(postDefectionState, rng)
    val (postCollisionState, collisions) = BroadcastCrossoverEngine.detectWindowCollisions(postCharterState, applyPenalty = true)
    val (postCongressState, congressNews) = GovernanceIntegrityEngine.conveneRulesCongress(postCollisionState)
    val (postIntegrityState, newIntegrityCase) = GovernanceIntegrityEngine.evaluateIntegrityCases(postCongressState, rng)
    val (postRivalState, newRivalOffer) = RivalTourEngine.tickRivalTour(postIntegrityState, rng)

    // Auto-simulate any crossover exhibition booked for the week just completed
    var finalState = postRivalState
    val dueCrossovers = finalState.scheduledCrossovers.filter { it.week == working.currentWeek && it.status == "SCHEDULED" }
    dueCrossovers.forEach { ex ->
      finalState = BroadcastCrossoverEngine.simulateCrossoverExhibition(finalState, ex.id, rng).first
    }

    val netStr = FinanceEngine.formatMoneyCompact(netCash)
    val charterHint = if (charterNews.isNotEmpty()) " • ${charterNews.size} Charter Alert(s)" else ""
    val colHint = if (collisions.isNotEmpty()) " • ${collisions.size} Collision(s)" else ""
    val congressHint = if (congressNews.isNotEmpty()) " • Rules Congress Open!" else ""
    val integrityHint = if (newIntegrityCase != null) " • Integrity Case" else ""
    val rivalHint = if (newRivalOffer != null) " • Rival Poach!" else ""
    return finalState to "Week $nextWeek live • Net $netStr$charterHint$colHint$congressHint$integrityHint$rivalHint"
  }

  /**
   * Steps a single live round for a Golf Stroke-Play event (R1 -> R2+Cut -> R3 -> R4+Playoff)
   * or Tennis knockout draw (R32/R16 -> QF -> SF -> FINAL).
   */
  fun playNextRound(
    state: GameState,
    tournamentId: String,
    rng: Random = Random.Default
  ): Pair<GameState, String> {
    val idx = state.tournaments.indexOfFirst { it.id == tournamentId }
    if (idx < 0) return state to "Tournament not found"
    val t = state.tournaments[idx]
    if (t.status == EventStatus.COMPLETE) return state to "Tournament already completed"
    val venue = state.venueById(t.venueId) ?: state.venues.first()

    val (updatedTourney, updatedPlayers, headline, detail, justCareerSlam) = when (t.sport) {
      SportType.GOLF -> {
        val rollback = state.isRuleEnacted(com.example.model.RuleId.GOLF_BALL_ROLLBACK)
        if (t.golfFormat == com.example.model.GolfFormat.MATCH_PLAY) {
          val out = GolfEngine.simulate(t, state.players, venue, rng, golfBallRollback = rollback)
          SimResultBundle(out.updatedTournament, out.updatedPlayers, out.headline, out.detail, out.justCompletedCareerGrandSlam)
        } else {
          val nextRound = (t.currentRound + 1).coerceIn(1, 4)
          val out = GolfEngine.simulateGolfRound(t, state.players, venue, nextRound, rng, golfBallRollback = rollback)
          SimResultBundle(out.updatedTournament, out.updatedPlayers, out.headline, out.detail, out.justCompletedCareerGrandSlam)
        }
      }
      SportType.TENNIS -> {
        val out = TennisEngine.simulateTennisRound(t, state.players, venue, rng)
        SimResultBundle(out.updatedTournament, out.updatedPlayers, out.headline, out.detail, out.justCompletedCareerGrandSlam)
      }
    }

    val updatedTournaments = state.tournaments.toMutableList().apply { set(idx, updatedTourney) }
    val rankedPlayers = if (updatedTourney.status == EventStatus.COMPLETE) {
      RankingsEconomyEngine.recomputeWorldRanks(updatedPlayers)
    } else updatedPlayers

    val news = NewsItem(
      id = "n_rnd_${tournamentId}_${updatedTourney.currentRound}_${System.currentTimeMillis()}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = if (t.sport == SportType.GOLF) NewsCategory.GOLF else NewsCategory.TENNIS,
      headline = headline,
      detail = detail
    )

    val baseNext = state.copy(
      tournaments = updatedTournaments,
      players = rankedPlayers,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    )
    val nextWithReveal = if (updatedTourney.status == EventStatus.COMPLETE) {
      attachChampionReveal(baseNext, updatedTourney, justCareerSlam)
    } else baseNext
    return nextWithReveal to headline
  }

  /**
   * Completes an entire Golf or Tennis tournament immediately without advancing the week.
   * Updates venue hosting stats, world rankings, and immediate gate/purse treasury impact.
   */
  fun simulateFullTournament(
    state: GameState,
    tournamentId: String,
    rng: Random = Random.Default
  ): Pair<GameState, String> {
    val idx = state.tournaments.indexOfFirst { it.id == tournamentId }
    if (idx < 0) return state to "Tournament not found"
    val tourney = state.tournaments[idx]
    if (tourney.status == EventStatus.COMPLETE) return state to "Tournament already completed"
    val venue = state.venueById(tourney.venueId) ?: state.venues.first()

    val telemetry = FinanceEngine.estimateEventRevenue(tourney, venue, state)
    val base = tourney.copy(
      attendance = telemetry.attendance,
      gateRevenue = telemetry.gateRevenue,
      tvRating = telemetry.tvRating
    )

    val (finishedTourney, updatedPlayers, headline, detail, justCareerSlam) = when (tourney.sport) {
      SportType.GOLF -> {
        val rollback = state.isRuleEnacted(com.example.model.RuleId.GOLF_BALL_ROLLBACK)
        if (base.golfFormat == GolfFormat.MATCH_PLAY || base.currentRound == 0) {
          val out = GolfEngine.simulate(base, state.players, venue, rng, golfBallRollback = rollback)
          SimResultBundle(out.updatedTournament, out.updatedPlayers, out.headline, out.detail, out.justCompletedCareerGrandSlam)
        } else {
          var liveT = base
          var livePlayers = state.players
          var lastHeadline = ""
          var lastDetail = ""
          var completedSlam = false
          while (liveT.status != EventStatus.COMPLETE && liveT.currentRound < 4) {
            val out = GolfEngine.simulateGolfRound(liveT, livePlayers, venue, liveT.currentRound + 1, rng, golfBallRollback = rollback)
            liveT = out.updatedTournament
            livePlayers = out.updatedPlayers
            lastHeadline = out.headline
            lastDetail = out.detail
            if (out.justCompletedCareerGrandSlam) completedSlam = true
          }
          SimResultBundle(liveT, livePlayers, lastHeadline, lastDetail, completedSlam)
        }
      }
      SportType.TENNIS -> {
        var liveT = base
        var livePlayers = state.players
        var lastHeadline = ""
        var lastDetail = ""
        var completedSlam = false
        var guard = 0
        while (liveT.status != EventStatus.COMPLETE && guard < 8) {
          val out = TennisEngine.simulateTennisRound(liveT, livePlayers, venue, rng)
          liveT = out.updatedTournament
          livePlayers = out.updatedPlayers
          lastHeadline = out.headline
          lastDetail = out.detail
          if (out.justCompletedCareerGrandSlam) completedSlam = true
          guard++
        }
        SimResultBundle(liveT, livePlayers, lastHeadline, lastDetail, completedSlam)
      }
    }

    val updatedTournaments = state.tournaments.toMutableList().apply { set(idx, finishedTourney) }
    val updatedVenues = state.venues.map { v ->
      if (v.id == venue.id) {
        v.copy(
          eventsHosted = v.eventsHosted + 1,
          lifetimeRevenue = v.lifetimeRevenue + telemetry.gateRevenue
        )
      } else v
    }
    val rankedPlayers = RankingsEconomyEngine.recomputeWorldRanks(updatedPlayers)
    val eventNet = telemetry.gateRevenue - finishedTourney.purse
    val news = NewsItem(
      id = "n_sim_${tournamentId}_${System.currentTimeMillis()}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = if (tourney.sport == SportType.GOLF) NewsCategory.GOLF else NewsCategory.TENNIS,
      headline = headline,
      detail = "$detail • TV ${telemetry.tvRating}M • Gate ${FinanceEngine.formatMoneyCompact(telemetry.gateRevenue)}"
    )

    val baseNext = state.copy(
      treasury = state.treasury + eventNet,
      tournaments = updatedTournaments,
      venues = updatedVenues,
      players = rankedPlayers,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    )
    val nextWithReveal = if (finishedTourney.status == EventStatus.COMPLETE) {
      attachChampionReveal(baseNext, finishedTourney, justCareerSlam)
    } else baseNext
    return nextWithReveal to "${finishedTourney.name} Complete — Champ: ${finishedTourney.championName ?: "TBD"}"
  }

  /**
   * Adjusts a tournament purse (boosting player morale and tour prestige when increased)
   * and/or invests in the host venue's playing surface condition.
   */
  fun adjustPurseAndVenue(
    state: GameState,
    tournamentId: String,
    newPurse: Long? = null,
    investVenueCondition: Boolean = false
  ): Pair<GameState, String> {
    val idx = state.tournaments.indexOfFirst { it.id == tournamentId }
    if (idx < 0) return state to "Tournament not found"
    val tourney = state.tournaments[idx]
    if (tourney.status == EventStatus.COMPLETE) return state to "Cannot edit a completed event"

    var working = state
    val notes = mutableListOf<String>()

    if (newPurse != null) {
      val clamped = newPurse.coerceIn(1_500_000L, 12_000_000L)
      val delta = clamped - tourney.purse
      val updatedTournaments = working.tournaments.toMutableList().apply {
        set(idx, tourney.copy(purse = clamped))
      }
      if (delta >= 400_000L) {
        val moraleLift = (delta / 500_000L).toInt().coerceIn(1, 5)
        val prestigeLift = if (delta >= 1_000_000L) 2 else 1
        val nextPlayers = working.players.map { p ->
          if (p.sport == tourney.sport && !p.retired) {
            p.copy(
              morale = (p.morale + moraleLift).coerceAtMost(100),
              rivalTourTemptation = (p.rivalTourTemptation - moraleLift).coerceAtLeast(0)
            )
          } else p
        }
        val news = NewsItem(
          id = "n_purse_${tournamentId}_${System.currentTimeMillis()}",
          week = working.currentWeek,
          season = working.seasonYear,
          category = NewsCategory.FINANCE,
          headline = "${tourney.name} purse raised to ${FinanceEngine.formatMoneyCompact(clamped)}",
          detail = "+$moraleLift morale for ${tourney.sport.label} roster & +$prestigeLift prestige."
        )
        working = working.copy(
          tournaments = updatedTournaments,
          players = nextPlayers,
          tourPrestige = (working.tourPrestige + prestigeLift).coerceAtMost(100),
          commissionerApproval = (working.commissionerApproval + 1).coerceAtMost(100),
          newsFeed = (listOf(news) + working.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        )
        notes.add("Purse raised to ${FinanceEngine.formatMoneyCompact(clamped)} (+$moraleLift morale)")
      } else {
        working = working.copy(
          tournaments = updatedTournaments,
          lastSavedTimestamp = System.currentTimeMillis()
        )
        notes.add("Purse set to ${FinanceEngine.formatMoneyCompact(clamped)}")
      }
    }

    if (investVenueCondition) {
      val (upgraded, msg) = upgradeVenue(working, tourney.venueId, UpgradeType.TURF)
      if (upgraded !== working) {
        working = upgraded
      }
      notes.add(msg)
    }

    return working to notes.joinToString(" • ").ifBlank { "No changes applied" }
  }

  fun resolveDecision(state: GameState, option: DecisionOption): Pair<GameState, String> {
    val dec = state.pendingDecision ?: return state to "No pending decision"
    val nextTreasury = state.treasury + option.treasuryDelta
    val nextApproval = (state.commissionerApproval + option.approvalDelta).coerceIn(10, 100)
    val nextPrestige = (state.tourPrestige + option.prestigeDelta).coerceIn(25, 100)
    val nextPlayers = state.players.map { p ->
      p.copy(
        morale = (p.morale + option.moraleDelta).coerceIn(20, 100),
        rivalTourTemptation = (p.rivalTourTemptation + option.rivalTourTemptationDelta).coerceIn(0, 100)
      )
    }
    val news = NewsItem(
      id = "n_dec_${dec.id}_${state.currentWeek}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.BOARD,
      headline = option.newsHeadline,
      detail = "Approval ${signed(option.approvalDelta)} • Morale ${signed(option.moraleDelta)} • Rival Risk ${signed(option.rivalTourTemptationDelta)} • ${FinanceEngine.formatMoneyCompact(option.treasuryDelta)}"
    )
    val baseResolved = state.copy(
      treasury = nextTreasury,
      commissionerApproval = nextApproval,
      tourPrestige = nextPrestige,
      players = nextPlayers,
      pendingDecision = null,
      usedDecisionIds = state.usedDecisionIds + dec.id,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    )
    val (hookedState, brandNote) = SponsorEngine.applyBrandCrisisHook(baseResolved, dec, option)
    val isGearCrisis = brandNote != null
    val (defectionState, defNote) = if (isGearCrisis) {
      SponsorEngine.evaluatePlayerDefections(
        state = hookedState,
        rollbackTriggered = hookedState.equipmentRollbackActive && !state.equipmentRollbackActive
      )
    } else hookedState to null
    val toast = buildString {
      append("Decision enacted: ${option.label}")
      if (brandNote != null) append(" • ${brandNote.headline}")
      if (defNote != null) append(" • ${defNote.headline}")
    }
    return defectionState to toast
  }

  fun startTeamCup(
    state: GameState,
    tournamentId: String,
    bluePicks: List<String> = emptyList(),
    goldPicks: List<String> = emptyList()
  ): Pair<GameState, String> {
    val tournament = state.tournaments.firstOrNull { it.id == tournamentId }
      ?: return state to "Team Cup event not found"
    val cup = TeamCupEngine.initializeTeamCup(
      tournament = tournament,
      players = state.players,
      bluePicks = bluePicks,
      goldPicks = goldPicks,
      pairingHistory = state.pairingHistory,
      rivalryRecords = state.rivalryRecords
    )
    val updatedEvents = state.tournaments.map {
      if (it.id == tournamentId && it.status == EventStatus.UPCOMING) it.copy(status = EventStatus.ACTIVE) else it
    }
    return state.copy(
      activeTeamCup = cup,
      tournaments = updatedEvents,
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "${tournament.name} squads locked! Ready for Day 1."
  }

  fun simTeamCupDay(
    state: GameState,
    tournamentId: String,
    rng: Random = Random.Default
  ): Pair<GameState, String> {
    val tournament = state.tournaments.firstOrNull { it.id == tournamentId }
      ?: return state to "Team Cup event not found"
    val currentCup = state.activeTeamCup?.takeIf { it.tournamentId == tournamentId }
      ?: TeamCupEngine.initializeTeamCup(
        tournament = tournament,
        players = state.players,
        pairingHistory = state.pairingHistory,
        rivalryRecords = state.rivalryRecords
      )
    val venue = state.venueById(tournament.venueId) ?: state.venues.first()

    val out = TeamCupEngine.simulateTeamCupDay(
      teamCup = currentCup,
      players = state.players,
      venue = venue,
      rng = rng,
      pairingHistory = state.pairingHistory,
      rivalryRecords = state.rivalryRecords
    )
    val updatedEvents = state.tournaments.map { t ->
      if (t.id == tournamentId) {
        if (out.isComplete) TeamCupEngine.applyCupCompletionToTournament(t, out.updatedTeamCup)
        else t.copy(status = EventStatus.ACTIVE)
      } else t
    }
    val mainNews = NewsItem(
      id = "n_tc_${tournamentId}_d${currentCup.activeDay}_${System.currentTimeMillis()}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = if (tournament.sport == SportType.GOLF) NewsCategory.GOLF else NewsCategory.TENNIS,
      headline = out.headline,
      detail = out.detail
    )
    val rivalryNews = out.grudgeHeadlines.mapIndexed { idx, (hl, dt) ->
      NewsItem(
        id = "n_riv_${tournamentId}_d${currentCup.activeDay}_${idx}_${System.currentTimeMillis()}",
        week = state.currentWeek,
        season = state.seasonYear,
        category = if (tournament.sport == SportType.GOLF) NewsCategory.GOLF else NewsCategory.TENNIS,
        headline = hl,
        detail = dt
      )
    }
    val postCupState = state.copy(
      activeTeamCup = out.updatedTeamCup,
      players = out.updatedPlayers,
      tournaments = updatedEvents,
      pairingHistory = out.updatedPairingHistory,
      rivalryRecords = out.updatedRivalryRecords,
      newsFeed = (rivalryNews + listOf(mainNews) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    )
    val finalCupState = if (out.isComplete) {
      val withLedger = TeamCupEngine.recordTeamCupToLedger(postCupState, out.updatedTeamCup)
      val winningSide = if (out.updatedTeamCup.blueScore >= out.updatedTeamCup.goldScore) {
        com.example.model.TeamSide.BLUE_CREST
      } else {
        com.example.model.TeamSide.GOLD_SOVEREIGN
      }
      val scoreText = "${TeamCupEngine.formatPoints(out.updatedTeamCup.blueScore)}–${TeamCupEngine.formatPoints(out.updatedTeamCup.goldScore)}"
      LegacyShowcaseEngine.createChampionReveal(
        state = withLedger,
        tournament = tournament,
        championId = null,
        winningScoreText = scoreText,
        prizeMoney = tournament.purse,
        winningSide = winningSide,
        completedCareerGrandSlam = false
      )
    } else postCupState
    return finalCupState to out.headline
  }

  fun resolveBrandDefection(
    state: GameState,
    defectionId: String,
    ruling: com.example.model.DefectionStatus
  ): Pair<GameState, String> = SponsorEngine.resolveBrandDefection(state, defectionId, ruling)

  fun resolveBrandRenewal(
    state: GameState,
    renewalId: String,
    decision: com.example.model.RenewalDecision,
    rng: Random = Random.Default
  ): Pair<GameState, String> = SponsorEngine.resolveBrandRenewal(state, renewalId, decision, rng)

  fun resolveClubCharter(
    state: GameState,
    demandId: String,
    ruling: com.example.model.CharterRuling
  ): Pair<GameState, String> = ClubSetupEngine.resolveClubCharter(state, demandId, ruling)

  fun applyGolfSetup(
    state: GameState,
    tournamentId: String,
    setup: com.example.model.GolfSetupSpec
  ): Pair<GameState, String> = ClubSetupEngine.applyGolfSetup(state, tournamentId, setup)

  fun applyTennisSetup(
    state: GameState,
    tournamentId: String,
    setup: com.example.model.TennisSetupSpec
  ): Pair<GameState, String> = ClubSetupEngine.applyTennisSetup(state, tournamentId, setup)

  fun generateMediaAuctions(
    state: GameState,
    rng: Random = Random.Default
  ): Pair<GameState, List<NewsItem>> = BroadcastCrossoverEngine.generateMediaAuctions(state, rng)

  fun acceptMediaBid(
    state: GameState,
    bidId: String
  ): Pair<GameState, String> = BroadcastCrossoverEngine.acceptMediaBid(state, bidId)

  fun shiftTournamentWeek(
    state: GameState,
    tournamentId: String,
    deltaWeeks: Int = 1
  ): Pair<GameState, String> = BroadcastCrossoverEngine.shiftTournamentWeek(state, tournamentId, deltaWeeks)

  fun scheduleCrossoverExhibition(
    state: GameState,
    week: Int,
    format: com.example.model.CrossoverFormat,
    golferIds: List<String>,
    tennisPlayerIds: List<String>,
    nameOverride: String? = null
  ): Pair<GameState, String> = BroadcastCrossoverEngine.scheduleCrossoverExhibition(
    state, week, format, golferIds, tennisPlayerIds, nameOverride
  )

  fun simulateCrossoverExhibition(
    state: GameState,
    exhibitionId: String,
    rng: Random = Random.Default
  ): Pair<GameState, String> = BroadcastCrossoverEngine.simulateCrossoverExhibition(state, exhibitionId, rng)

  fun conveneRulesCongress(
    state: GameState,
    force: Boolean = false
  ): Pair<GameState, List<NewsItem>> = GovernanceIntegrityEngine.conveneRulesCongress(state, force)

  fun lobbyCongressBloc(
    state: GameState,
    ruleId: com.example.model.RuleId,
    bloc: com.example.model.CongressBloc,
    pushType: com.example.model.CongressPushType
  ): Pair<GameState, String> = GovernanceIntegrityEngine.lobbyCongressBloc(state, ruleId, bloc, pushType)

  fun castCongressVote(
    state: GameState,
    ruleId: com.example.model.RuleId,
    commissionerPush: com.example.model.CongressPushType = com.example.model.CongressPushType.NONE,
    pushBloc: com.example.model.CongressBloc = com.example.model.CongressBloc.PLAYERS
  ): Pair<GameState, String> = GovernanceIntegrityEngine.castCongressVote(state, ruleId, commissionerPush, pushBloc)

  fun resolveIntegrityCase(
    state: GameState,
    caseId: String,
    ruling: com.example.model.IntegrityRuling
  ): Pair<GameState, String> = GovernanceIntegrityEngine.resolveIntegrityCase(state, caseId, ruling)

  fun respondToRivalOffer(
    state: GameState,
    offerId: String,
    action: com.example.model.RivalOfferAction
  ): Pair<GameState, String> = RivalTourEngine.respondToRivalOffer(state, offerId, action)

  fun offerReentryAmnesty(
    state: GameState,
    playerId: String,
    waiveFine: Boolean
  ): Pair<GameState, String> = RivalTourEngine.offerReentryAmnesty(state, playerId, waiveFine)

  fun negotiateMergerTruce(
    state: GameState,
    paySettlement: Boolean = true
  ): Pair<GameState, String> = RivalTourEngine.negotiateMergerTruce(state, paySettlement)

  fun openSponsorBiddingWar(
    state: GameState,
    category: BrandCategory? = null,
    rng: Random = Random.Default
  ): Pair<GameState, String> = SponsorEngine.generateSponsorBiddingWar(state, category, rng)

  fun acceptSponsorBid(state: GameState, bidId: String): Pair<GameState, String> =
    SponsorEngine.acceptSponsorBid(state, bidId)

  fun counterSponsorBid(
    state: GameState,
    bidId: String,
    rng: Random = Random.Default
  ): Pair<GameState, String> = SponsorEngine.triggerCounterOffer(state, bidId, rng)

  fun upgradeVenue(state: GameState, venueId: String, type: UpgradeType): Pair<GameState, String> {
    val venue = state.venueById(venueId) ?: return state to "Venue not found"
    val cost = venue.upgradeCost(type)
    if (cost == 0L) return state to "${type.label} already at max tier"
    if (state.treasury < cost) return state to "Insufficient treasury (${FinanceEngine.formatMoneyCompact(cost)} needed)"

    val updatedVenues = state.venues.map { v ->
      if (v.id != venueId) v else when (type) {
        UpgradeType.TURF -> v.copy(turfLevel = v.turfLevel + 1, prestige = (v.prestige + 2).coerceAtMost(99))
        UpgradeType.STADIUM -> v.copy(stadiumLevel = v.stadiumLevel + 1, prestige = (v.prestige + 2).coerceAtMost(99), weeklyMaintenance = v.weeklyMaintenance + 8_000L)
        UpgradeType.BROADCAST -> v.copy(broadcastLevel = v.broadcastLevel + 1, prestige = (v.prestige + 2).coerceAtMost(99), weeklyMaintenance = v.weeklyMaintenance + 6_000L)
        UpgradeType.HOSPITALITY -> v.copy(hospitalityLevel = v.hospitalityLevel + 1, prestige = (v.prestige + 1).coerceAtMost(99), weeklyMaintenance = v.weeklyMaintenance + 5_000L)
      }
    }
    val news = NewsItem(
      id = "n_upg_${venueId}_${type.name}_${System.currentTimeMillis()}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.VENUE,
      headline = "${venue.name} upgrades ${type.label}",
      detail = "Capital investment of ${FinanceEngine.formatMoneyCompact(cost)} lifts club prestige and revenue yield."
    )
    return state.copy(
      treasury = state.treasury - cost,
      tourPrestige = (state.tourPrestige + 1).coerceAtMost(100),
      venues = updatedVenues,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "${venue.name}: ${type.label} upgraded!"
  }

  fun toggleBroadcastDeal(state: GameState, dealId: String): Pair<GameState, String> {
    val deal = state.broadcastDeals.firstOrNull { it.id == dealId } ?: return state to "Deal not found"
    if (deal.isActive) {
      val penalty = deal.weeklyFee / 2
      val nextDeals = state.broadcastDeals.map {
        if (it.id == dealId) it.copy(isActive = false, weeksRemaining = it.totalWeeks) else it
      }
      return state.copy(
        treasury = state.treasury - penalty,
        commissionerApproval = (state.commissionerApproval - 3).coerceIn(10, 100),
        broadcastDeals = nextDeals,
        lastSavedTimestamp = System.currentTimeMillis()
      ) to "Ended ${deal.networkName} (${FinanceEngine.formatMoneyCompact(penalty)} exit fee)"
    } else {
      if (state.tourPrestige < deal.prestigeRequirement) {
        return state to "Requires Tour Prestige ${deal.prestigeRequirement}+ (currently ${state.tourPrestige})"
      }
      val nextDeals = state.broadcastDeals.map {
        if (it.id == dealId) it.copy(isActive = true, weeksRemaining = it.totalWeeks) else it
      }
      val bonusNote = if (deal.isDualSport) " (dual-sport bonus active!)" else ""
      val news = NewsItem(
        id = "n_bd_${deal.id}_${System.currentTimeMillis()}",
        week = state.currentWeek,
        season = state.seasonYear,
        category = NewsCategory.FINANCE,
        headline = "Tour signs ${deal.networkName}",
        detail = "${FinanceEngine.formatMoneyCompact(deal.weeklyFee + deal.dualBundleBonus)}/wk rights package$bonusNote."
      )
      return state.copy(
        broadcastDeals = nextDeals,
        commissionerApproval = (state.commissionerApproval + deal.approvalModifier).coerceIn(10, 100),
        newsFeed = (listOf(news) + state.newsFeed).take(40),
        lastSavedTimestamp = System.currentTimeMillis()
      ) to "Signed ${deal.networkName}!"
    }
  }

  fun toggleSponsor(state: GameState, sponsorId: String): Pair<GameState, String> {
    val sp = state.sponsors.firstOrNull { it.id == sponsorId } ?: return state to "Sponsor not found"
    if (sp.isActive) {
      return state.copy(
        sponsors = state.sponsors.map { if (it.id == sponsorId) it.copy(isActive = false) else it },
        lastSavedTimestamp = System.currentTimeMillis()
      ) to "Concluded partnership with ${sp.brandName}"
    }
    if (state.commissionerApproval < sp.approvalRequirement) {
      return state to "Requires Approval ${sp.approvalRequirement}+ (currently ${state.commissionerApproval})"
    }
    val nextSponsors = state.sponsors.map { if (it.id == sponsorId) it.copy(isActive = true, weeksRemaining = 16) else it }
    val news = NewsItem(
      id = "n_sp_${sp.id}_${System.currentTimeMillis()}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.FINANCE,
      headline = "${sp.brandName} joins Gilded Tour partner roster",
      detail = "Contributes ${FinanceEngine.formatMoneyCompact(sp.weeklyFee)}/wk across Golf & Tennis."
    )
    return state.copy(
      sponsors = nextSponsors,
      tourPrestige = (state.tourPrestige + sp.prestigeBonus).coerceAtMost(100),
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Partnered with ${sp.brandName}!"
  }

  fun boostPlayerMorale(state: GameState, playerId: String): Pair<GameState, String> {
    val cost = 250_000L
    if (state.treasury < cost) return state to "Need $250K for player hospitality & charter bonus"
    val player = state.players.firstOrNull { it.id == playerId } ?: return state to "Player not found"
    val nextPlayers = state.players.map {
      if (it.id == playerId) {
        it.copy(morale = (it.morale + 10).coerceAtMost(100), stamina = (it.stamina + 8).coerceAtMost(100))
      } else it
    }
    return state.copy(
      treasury = state.treasury - cost,
      players = nextPlayers,
      commissionerApproval = (state.commissionerApproval + 1).coerceAtMost(100),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "${player.name} morale boosted (+10)"
  }

  /**
   * Pays a $500K loyalty bonus to reduce rival poaching temptation and raise morale.
   */
  fun offerLoyaltyBonus(state: GameState, playerId: String): Pair<GameState, String> {
    val cost = 500_000L
    if (state.treasury < cost) return state to "Need $500K in treasury to offer loyalty bonus"
    val player = state.players.firstOrNull { it.id == playerId } ?: return state to "Player not found"
    val nextPlayers = state.players.map {
      if (it.id == playerId) {
        it.copy(
          morale = (it.morale + 12).coerceAtMost(100),
          rivalTourTemptation = (it.rivalTourTemptation - 18).coerceAtLeast(0),
          careerEarnings = it.careerEarnings + cost
        )
      } else it
    }
    val news = NewsItem(
      id = "n_loyal_${playerId}_${System.currentTimeMillis()}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = if (player.sport == SportType.GOLF) NewsCategory.GOLF else NewsCategory.TENNIS,
      headline = "${player.name} inks $500K tour loyalty bonus",
      detail = "Morale +12 • Rival poaching temptation dropped by 18 points."
    )
    return state.copy(
      treasury = state.treasury - cost,
      players = nextPlayers,
      commissionerApproval = (state.commissionerApproval + 1).coerceAtMost(100),
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "${player.name} accepted $500K loyalty bonus (-18 rival risk)"
  }

  /**
   * Levies a $250K conduct fine to lower scandal risk at the cost of slight morale & rival friction.
   */
  fun issueConductFine(state: GameState, playerId: String): Pair<GameState, String> {
    val fine = 250_000L
    val player = state.players.firstOrNull { it.id == playerId } ?: return state to "Player not found"
    val nextPlayers = state.players.map {
      if (it.id == playerId) {
        it.copy(
          scandalRisk = (it.scandalRisk - 18).coerceAtLeast(0),
          morale = (it.morale - 6).coerceAtLeast(20),
          rivalTourTemptation = (it.rivalTourTemptation + 6).coerceAtMost(100)
        )
      } else it
    }
    val news = NewsItem(
      id = "n_fine_${playerId}_${System.currentTimeMillis()}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.BOARD,
      headline = "Commissioner fines ${player.name} $250K for conduct",
      detail = "Scandal risk -18 • Locker morale -6 • Rival risk +6."
    )
    return state.copy(
      treasury = state.treasury + fine,
      players = nextPlayers,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Issued $250K conduct fine to ${player.name}"
  }

  /**
   * Creates a custom expansion tournament on an open week (1..44).
   */
  fun addExpansionEvent(
    state: GameState,
    name: String,
    sport: SportType,
    division: TourDivision,
    tier: EventTier,
    venueId: String,
    week: Int,
    purse: Long
  ): Pair<GameState, String> {
    val cleanName = name.trim()
    if (cleanName.isBlank()) return state to "Enter a tournament name"
    if (week !in 1..state.maxWeeks) return state to "Week must be between 1 and ${state.maxWeeks}"
    if (state.tournaments.any { it.week == week }) return state to "Week $week already has a scheduled event"

    val venue = state.venueById(venueId) ?: return state to "Select a valid host venue"
    val launchFee = when (tier) {
      EventTier.TOUR_500 -> 400_000L
      EventTier.SIGNATURE_1000 -> 750_000L
      EventTier.TEAM_CUP -> 900_000L
      EventTier.MAJOR_SLAM -> 1_200_000L
    }
    if (state.treasury < launchFee) {
      return state to "Need ${FinanceEngine.formatMoneyCompact(launchFee)} expansion charter fee"
    }

    val pts = when (tier) {
      EventTier.TOUR_500 -> 500
      EventTier.SIGNATURE_1000 -> 1000
      EventTier.TEAM_CUP -> 1200
      EventTier.MAJOR_SLAM -> 2000
    }
    val newEvent = Tournament(
      id = "t_exp_${state.seasonYear}_w${week}_${System.currentTimeMillis() % 10_000}",
      name = cleanName,
      week = week,
      sport = sport,
      division = division,
      tier = tier,
      venueId = venue.id,
      purse = purse.coerceIn(1_500_000L, 12_000_000L),
      winnerPoints = pts,
      status = if (week == state.currentWeek) EventStatus.ACTIVE else EventStatus.UPCOMING,
      golfFormat = GolfFormat.STROKE_PLAY,
      enableCut = sport == SportType.GOLF && tier != EventTier.TEAM_CUP,
      coursePar = venue.par,
      tennisSurface = venue.primarySurface ?: com.example.model.TennisSurface.HARD,
      tennisFormat = if (tier == EventTier.MAJOR_SLAM) com.example.model.TennisFormat.BEST_OF_5 else com.example.model.TennisFormat.BEST_OF_3
    )

    val updatedCalendar = (state.tournaments + newEvent).sortedBy { it.week }
    val news = NewsItem(
      id = "n_exp_${newEvent.id}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = if (sport == SportType.GOLF) NewsCategory.GOLF else NewsCategory.TENNIS,
      headline = "Expansion Event Added: $cleanName (Week $week)",
      detail = "${tier.label} at ${venue.name} • Purse ${FinanceEngine.formatMoneyCompact(newEvent.purse)} • Fee ${FinanceEngine.formatMoneyCompact(launchFee)}"
    )
    return state.copy(
      treasury = state.treasury - launchFee,
      tourPrestige = (state.tourPrestige + 1).coerceAtMost(100),
      tournaments = updatedCalendar,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Added $cleanName on Week $week"
  }

  fun buildSeasonBroadcastOffers(state: GameState): List<SeasonBroadcastOffer> {
    val ratingBonus = ((state.commissionerApproval - 65) * 15_000L).coerceAtLeast(0L)
    val prestigeReach = (state.tourPrestige / 35.0)
    return listOf(
      SeasonBroadcastOffer(
        id = "offer_flagship",
        title = "Global Flagship Simulcast",
        summary = "Maximum weekly rights fee & worldwide reach tied to your approval rating.",
        weeklyFeeDelta = 260_000L + ratingBonus,
        reachBonusMillions = 4.5 + prestigeReach,
        approvalDelta = 2,
        prestigeDelta = 4
      ),
      SeasonBroadcastOffer(
        id = "offer_streaming",
        title = "Modern Streaming Expansion",
        summary = "Balances cash growth with younger digital demographics and dual-sport synergy.",
        weeklyFeeDelta = 175_000L + (ratingBonus / 2),
        reachBonusMillions = 6.2 + prestigeReach,
        approvalDelta = 4,
        prestigeDelta = 2
      ),
      SeasonBroadcastOffer(
        id = "offer_heritage",
        title = "Heritage Network Renewal",
        summary = "Conservative commercial fee with prestige & traditionalist approval lift.",
        weeklyFeeDelta = 90_000L,
        reachBonusMillions = 2.0,
        approvalDelta = 5,
        prestigeDelta = 5
      )
    )
  }

  fun applySeasonBroadcastRenewal(state: GameState, offer: SeasonBroadcastOffer): Pair<GameState, String> {
    val updatedDeals = state.broadcastDeals.mapIndexed { idx, d ->
      if (d.isActive || (state.activeBroadcastDeals.isEmpty() && idx == 0)) {
        d.copy(
          isActive = true,
          weeksRemaining = d.totalWeeks,
          weeklyFee = (d.weeklyFee + offer.weeklyFeeDelta).coerceAtLeast(250_000L),
          audienceReachMillions = d.audienceReachMillions + offer.reachBonusMillions / state.activeBroadcastDeals.size.coerceAtLeast(1)
        )
      } else d
    }
    val news = NewsItem(
      id = "n_tv_renew_${state.seasonYear}_${System.currentTimeMillis()}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.FINANCE,
      headline = "Season ${state.seasonYear} TV Deal: ${offer.title}",
      detail = "+${FinanceEngine.formatMoneyCompact(offer.weeklyFeeDelta)}/wk rights • +${"%.1f".format(offer.reachBonusMillions)}M reach."
    )
    return state.copy(
      broadcastDeals = updatedDeals,
      commissionerApproval = (state.commissionerApproval + offer.approvalDelta).coerceIn(10, 100),
      tourPrestige = (state.tourPrestige + offer.prestigeDelta).coerceIn(25, 100),
      pendingSeasonRecap = null,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Signed ${offer.title} for Season ${state.seasonYear}"
  }

  fun voteHallOfFame(state: GameState, playerId: String, induct: Boolean): Pair<GameState, String> {
    val player = state.players.firstOrNull { it.id == playerId } ?: return state to "Player not found"
    val nextNominees = state.hofNomineeIds.filter { it != playerId }
    if (!induct) {
      return state.copy(
        hofNomineeIds = nextNominees,
        lastSavedTimestamp = System.currentTimeMillis()
      ) to "Deferred ${player.name}'s Hall of Fame vote"
    }
    val nextHofIds = (state.hallOfFameIds + playerId).distinct()
    val nextPlayers = state.players.map {
      if (it.id == playerId) it.copy(hallOfFame = true) else it
    }
    val news = NewsItem(
      id = "n_hof_${playerId}_${System.currentTimeMillis()}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.BOARD,
      headline = "${player.name} inducted into Gilded Tour Hall of Fame!",
      detail = "${player.majorsWon} Majors/Slams • ${player.weeksAtWorldNo1} weeks at #1 • Career ${FinanceEngine.formatMoneyCompact(player.careerEarnings)}"
    )
    val inductedPlayer = nextPlayers.firstOrNull { it.id == playerId } ?: player
    val intermediate = state.copy(
      players = nextPlayers,
      hallOfFameIds = nextHofIds,
      hofNomineeIds = nextNominees,
      tourPrestige = (state.tourPrestige + 3).coerceAtMost(100),
      commissionerApproval = (state.commissionerApproval + 2).coerceAtMost(100),
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    )
    val plaque = LegacyShowcaseEngine.buildHallOfFamePlaque(intermediate, inductedPlayer)
    val nextPlaques = intermediate.hallOfFamePlaques.filterNot { it.playerId == playerId } + plaque
    return intermediate.copy(hallOfFamePlaques = nextPlaques) to "Inducted ${player.name} into Hall of Fame!"
  }

  fun clearPendingChampionReveal(state: GameState): GameState =
    state.copy(pendingChampionReveal = null)

  fun replayInductionCeremony(state: GameState, plaqueId: String): Pair<GameState, String> {
    val plaque = state.hallOfFamePlaques.firstOrNull { it.id == plaqueId || it.playerId == plaqueId }
      ?: return state to "Hall of Fame plaque not found"
    val payload = LegacyShowcaseEngine.buildInductionReplayPayload(state, plaque)
    return state.copy(pendingChampionReveal = payload) to "Replaying ${payload.winnerName}'s induction ceremony"
  }

  fun debugTriggerCrisis(state: GameState, decisionId: String): Pair<GameState, String> {
    val dec = InitialEventsData.decisionPoolWithThreeRulings(state.currentWeek)
      .firstOrNull { it.id == decisionId } ?: return state to "Crisis not found"
    return state.copy(
      pendingDecision = dec,
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Triggered crisis: ${dec.title}"
  }

  fun debugAddTreasury(state: GameState, amount: Long = 50_000_000L): Pair<GameState, String> {
    val nextTreasury = state.treasury + amount
    return state.copy(
      treasury = nextTreasury,
      treasuryHistory = (state.treasuryHistory + (nextTreasury / 1_000_000.0)).takeLast(20),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Sandbox: Added ${FinanceEngine.formatMoneyCompact(amount)} to treasury"
  }

  fun runSeasonIntegrityAudit(state: GameState): Pair<GameState, String> =
    SaveGuard.runSeasonIntegrityAudit(state)

  fun debugFastSimToNextMajor(state: GameState, rng: Random = Random.Default): Pair<GameState, String> {
    var working = state
    repeat(44) {
      val dec = working.pendingDecision
      if (dec != null) {
        working = resolveDecision(working, dec.options.first()).first
      }
      val (next, _) = advanceWeek(working, rng)
      working = next
      val majorLive = working.tournaments.firstOrNull {
        it.week == working.currentWeek && it.tier == EventTier.MAJOR_SLAM && it.status != EventStatus.COMPLETE
      }
      if (majorLive != null) {
        return working to "Fast-simmed to ${majorLive.name} (Week ${majorLive.week})"
      }
    }
    return working to "Fast-simmed to Week ${working.currentWeek} (S${working.seasonYear})"
  }

  private fun maybeTriggerCrisis(
    state: GameState,
    players: List<com.example.model.Player>,
    nextWeek: Int,
    rng: Random
  ): CommissionerDecision? {
    val active = players.filter { !it.retired }
    if (active.isEmpty()) return null
    val autoLinesActive = state.isRuleEnacted(com.example.model.RuleId.ELECTRONIC_LINE_CALLING)
    val unused = InitialEventsData.decisionPoolWithThreeRulings(nextWeek).filter {
      it.id !in state.usedDecisionIds && !(autoLinesActive && it.id == "crisis_hawkeye_failure")
    }
    if (unused.isEmpty()) return null

    val avgScandal = active.map { it.scandalRisk }.average()
    val maxScandal = active.maxOf { it.scandalRisk }
    val avgRival = active.map { it.rivalTourTemptation }.average()
    val maxRival = active.maxOf { it.rivalTourTemptation }

    val riskBoost = ((avgScandal - 10.0) / 100.0).coerceAtLeast(0.0) * 0.45 +
      ((avgRival - 15.0) / 100.0).coerceAtLeast(0.0) * 0.55 +
      (if (maxRival >= 65 || maxScandal >= 55) 0.22 else 0.0)
    val chance = (0.28 + riskBoost).coerceIn(0.20, 0.94)

    if (rng.nextDouble() >= chance && !(nextWeek % 3 == 0 && riskBoost > 0.12)) {
      return null
    }

    val prioritized = when {
      maxRival >= 55 || avgRival >= 35.0 ->
        unused.filter { it.category == DecisionCategory.RIVAL_TOUR || it.category == DecisionCategory.PLAYER_RELATIONS }
      maxScandal >= 45 || avgScandal >= 25.0 ->
        unused.filter { it.category == DecisionCategory.INTEGRITY || it.category == DecisionCategory.PLAYER_RELATIONS }
      else -> unused
    }
    val pool = prioritized.ifEmpty { unused }
    return pool[rng.nextInt(pool.size)]
  }

  private fun buildApprovalDelta(state: GameState, netCash: Long): Int {
    var delta = 0
    if (netCash > 0) delta += 1 else if (netCash < -2_500_000L) delta -= 2
    if (state.averageMorale >= 80) delta += 1 else if (state.averageMorale < 62) delta -= 2
    if (state.treasury < 0L) delta -= 4
    return delta.coerceIn(-4, 3)
  }

  private fun attachChampionReveal(
    state: GameState,
    finishedTourney: Tournament,
    justCompletedCareerGrandSlam: Boolean
  ): GameState {
    val scoreText = when (finishedTourney.sport) {
      SportType.GOLF -> {
        if (finishedTourney.golfFormat == GolfFormat.MATCH_PLAY) {
          "Match Play Champion"
        } else {
          val winnerRow = finishedTourney.golfLeaderboard.firstOrNull { it.playerId == finishedTourney.championId }
            ?: finishedTourney.golfLeaderboard.minByOrNull { it.position }
          winnerRow?.let { "${GolfEngine.formatToPar(it.toPar)} (${it.totalStrokes})" } ?: "Champion"
        }
      }
      SportType.TENNIS -> {
        val finalMatch = finishedTourney.tennisMatches.lastOrNull { it.isCompleted && it.roundLabel.equals("Final", ignoreCase = true) }
          ?: finishedTourney.tennisMatches.lastOrNull { it.isCompleted }
        finalMatch?.sets?.joinToString(" ") { it.formatted() }?.ifBlank { "Final Winner" } ?: "Final Winner"
      }
    }
    val prizeMoney = when (finishedTourney.sport) {
      SportType.GOLF -> GolfEngine.projectedPurseForPosition(finishedTourney.purse, 1)
      SportType.TENNIS -> (finishedTourney.purse * 0.24).toLong()
    }
    return LegacyShowcaseEngine.createChampionReveal(
      state = state,
      tournament = finishedTourney,
      championId = finishedTourney.championId,
      winningScoreText = scoreText,
      prizeMoney = prizeMoney,
      winningSide = null,
      completedCareerGrandSlam = justCompletedCareerGrandSlam
    )
  }

  private fun signed(value: Int): String = if (value >= 0) "+$value" else "$value"

  private data class SimResultBundle<A, B, C, D>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val justCareerSlam: Boolean
  )
}
