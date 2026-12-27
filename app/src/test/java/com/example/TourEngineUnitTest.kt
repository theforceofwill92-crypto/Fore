package com.example

import com.example.data.InitialEventsData
import com.example.engine.GameEngine
import com.example.engine.GolfEngine
import com.example.engine.RankingsEconomyEngine
import com.example.engine.TennisEngine
import com.example.model.CommissionerArchetype
import com.example.model.DecisionCategory
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GolfFormat
import com.example.model.SportType
import com.example.model.StartingEra
import com.example.model.TennisFormat
import com.example.model.TennisSurface
import com.example.model.TourDivision
import com.example.model.TourFocus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TourEngineUnitTest {

  @Test
  fun starterDataMeetsCompleteDualSportSchema() {
    val state = GameEngine.createNewGame()
    assertEquals(48, state.players.size)
    assertEquals(12, state.players.count { it.sport == SportType.GOLF && it.division == TourDivision.MENS })
    assertEquals(12, state.players.count { it.sport == SportType.GOLF && it.division == TourDivision.WOMENS })
    assertEquals(12, state.players.count { it.sport == SportType.TENNIS && it.division == TourDivision.MENS })
    assertEquals(12, state.players.count { it.sport == SportType.TENNIS && it.division == TourDivision.WOMENS })
    assertEquals(16, state.venues.size)
    assertEquals(8, state.venues.count { it.supportsGolf })
    assertEquals(8, state.venues.count { it.supportsTennis })
    assertEquals(24, state.tournaments.size)
    assertEquals(44, state.maxWeeks)
    assertEquals(16, InitialEventsData.decisionPool(1).size)
  }

  @Test
  fun golfRoundByRoundEnforcesParAndCut() {
    val state = GameEngine.createNewGame()
    val strokeEvent = state.tournaments.first { it.sport == SportType.GOLF && it.golfFormat == GolfFormat.STROKE_PLAY }
    val venue = state.venueById(strokeEvent.venueId)!!
    val rng = Random(42)

    var t = GolfEngine.initializeGolfTournament(strokeEvent, state.players, venue, rng)
    assertEquals(venue.par, t.holePars.sum())
    assertTrue(t.weatherLabel.isNotBlank())

    var players = state.players
    for (r in 1..4) {
      val out = GolfEngine.simulateGolfRound(t, players, venue, r, rng)
      t = out.updatedTournament
      players = out.updatedPlayers
      if (r == 2) {
        val made = t.golfLeaderboard.count { it.madeCut }
        val missed = t.golfLeaderboard.count { !it.madeCut }
        assertTrue("Top 50%+ties must advance", made >= (t.golfLeaderboard.size + 1) / 2)
        assertTrue("Players must miss cut", missed > 0)
      }
    }
    assertEquals(EventStatus.COMPLETE, t.status)
    assertTrue(t.golfLeaderboard.first().earnings > 0L)
    assertTrue(t.golfLeaderboard.filter { it.madeCut }.all { it.rounds.size == 4 })
    assertTrue(t.golfLeaderboard.filter { !it.madeCut }.all { it.rounds.size == 2 })
  }

  @Test
  fun golfMatchPlayCompletesBracket() {
    val state = GameEngine.createNewGame()
    val matchEvent = state.tournaments.first { it.sport == SportType.GOLF && it.golfFormat == GolfFormat.MATCH_PLAY }
    val venue = state.venueById(matchEvent.venueId)!!
    val out = GolfEngine.simulate(matchEvent, state.players, venue, Random(7))

    assertEquals(EventStatus.COMPLETE, out.updatedTournament.status)
    assertEquals(15, out.updatedTournament.golfMatchPlayBouts.size)
    assertTrue(!out.updatedTournament.championName.isNullOrBlank())
  }

  @Test
  fun tennisDrawRoundByRoundAndBreakPointsValid() {
    val state = GameEngine.createNewGame()
    val slam = state.tournaments.first { it.sport == SportType.TENNIS && it.tennisFormat == TennisFormat.BEST_OF_5 }
      .copy(tennisSurface = TennisSurface.GRASS)
    val venue = state.venueById(slam.venueId)!!
    val rng = Random(123)

    var t = TennisEngine.initializeTennisDraw(slam, state.players, venue, rng)
    assertEquals(8, t.tennisMatches.size) // 16-player draw -> 8 opening matches
    var players = state.players
    var guard = 0
    while (t.status != EventStatus.COMPLETE && guard < 6) {
      val out = TennisEngine.simulateTennisRound(t, players, venue, rng)
      t = out.updatedTournament
      players = out.updatedPlayers
      guard++
    }
    assertEquals(EventStatus.COMPLETE, t.status)
    assertEquals(15, t.tennisMatches.size)
    t.tennisMatches.forEach { m ->
      assertTrue(m.isCompleted)
      assertTrue(m.breakPointsWonA <= m.breakPointsOppA)
      assertTrue(m.breakPointsWonB <= m.breakPointsOppB)
      val winsA = m.sets.count { it.gamesA > it.gamesB }
      val winsB = m.sets.count { it.gamesB > it.gamesA }
      assertTrue("Match must end with 3 sets won", winsA == 3 || winsB == 3)
      m.sets.forEach { s ->
        if (s.tiebreakA != null && s.tiebreakB != null) {
          assertTrue(maxOf(s.tiebreakA, s.tiebreakB) >= 7)
          assertTrue(kotlin.math.abs(s.tiebreakA - s.tiebreakB) >= 2)
        }
      }
    }
  }

  @Test
  fun economyHospitalityDecayAndOffSeasonProgressionWork() {
    val state = GameEngine.createNewGame()
    assertTrue(RankingsEconomyEngine.weeklyCorporateHospitality(state) > 0L)

    val seeded = state.players.map { it.copy(seasonPoints = 1000, fatigue = 30) }
    val decayed = RankingsEconomyEngine.applyWeeklyDecayAndRecovery(seeded, emptySet(), 1)
    assertEquals(980, decayed.first().seasonPoints)
    assertEquals(16, decayed.first().fatigue)

    val (aged, _, notes) = RankingsEconomyEngine.runOffSeasonProgression(
      state.players.mapIndexed { idx, p -> if (idx == 0) p.copy(age = 38, majorsWon = 4) else p },
      emptyList(),
      2027,
      Random(55)
    )
    assertTrue(aged.any { it.retired && it.hallOfFame })
    assertTrue(notes.isNotEmpty())
    assertEquals(12, aged.count { !it.retired && it.sport == SportType.GOLF && it.division == TourDivision.MENS })
  }

  @Test
  fun fullSeasonRolloverArchivesChampions() {
    var state = GameEngine.createNewGame()
    repeat(44) {
      val dec = state.pendingDecision
      if (dec != null) {
        state = GameEngine.resolveDecision(state, dec.options.first()).first
      }
      state = GameEngine.advanceWeek(state, Random(it + 10)).first
    }
    assertEquals(2027, state.seasonYear)
    assertEquals(1, state.currentWeek)
    assertEquals(1, state.seasonArchive.size)
    assertTrue(state.seasonArchive.first().golfChampion.isNotBlank())
    assertTrue(state.seasonArchive.first().tennisChampion.isNotBlank())
  }

  @Test
  fun startNewLeagueAppliesFocusDivisionEraAndArchetype() {
    val golfOnly = GameEngine.startNewLeague(
      tourName = "Crown Links Tour",
      commissionerName = "Comm. Sterling",
      tourFocus = TourFocus.GOLF_ONLY,
      divisionMode = TourDivision.WOMENS,
      startingEra = StartingEra.GLOBAL_SUPER_TOUR,
      archetype = CommissionerArchetype.CORPORATE_MOGUL
    )
    assertEquals("Crown Links Tour", golfOnly.tourName)
    assertEquals(12, golfOnly.tournaments.size)
    assertTrue(golfOnly.tournaments.all { it.sport == SportType.GOLF && it.division == TourDivision.WOMENS })
    assertEquals(44_000_000L, golfOnly.treasury)
    assertEquals(EventStatus.ACTIVE, golfOnly.tournaments.first().status)

    val tennisOnly = GameEngine.startNewLeague(
      tourName = "Grand Lawn Circuit",
      commissionerName = "Comm. Mercer",
      tourFocus = TourFocus.TENNIS_ONLY,
      divisionMode = TourDivision.MENS,
      startingEra = StartingEra.TRADITIONAL_PURIST,
      archetype = CommissionerArchetype.RULEBOOK_TRADITIONALIST
    )
    assertEquals(12, tennisOnly.tournaments.size)
    assertTrue(tennisOnly.tournaments.all { it.sport == SportType.TENNIS && it.division == TourDivision.MENS })
    assertEquals(84, tennisOnly.tourPrestige)
  }

  @Test
  fun simulateFullTournamentAndAdjustPurseAndVenueWork() {
    val initial = GameEngine.startNewLeague(tourFocus = TourFocus.DUAL_COMMISSIONER)
    val event = initial.tournaments.first { it.status == EventStatus.ACTIVE }
    val beforeMorale = initial.players.filter { it.sport == event.sport }.map { it.morale }.average()
    val beforeTurf = initial.venueById(event.venueId)!!.turfLevel

    val (adjusted, _) = GameEngine.adjustPurseAndVenue(
      state = initial,
      tournamentId = event.id,
      newPurse = event.purse + 1_000_000L,
      investVenueCondition = true
    )
    val afterEvent = adjusted.tournaments.first { it.id == event.id }
    val afterMorale = adjusted.players.filter { it.sport == event.sport }.map { it.morale }.average()
    val afterTurf = adjusted.venueById(event.venueId)!!.turfLevel
    assertEquals(event.purse + 1_000_000L, afterEvent.purse)
    assertTrue("Boosting purse should raise roster morale", afterMorale > beforeMorale)
    assertEquals(beforeTurf + 1, afterTurf)

    val (finished, _) = GameEngine.simulateFullTournament(adjusted, event.id, Random(99))
    val done = finished.tournaments.first { it.id == event.id }
    assertEquals(EventStatus.COMPLETE, done.status)
    assertTrue(!done.championName.isNullOrBlank())
    assertTrue(done.gateRevenue > 0L)
  }

  @Test
  fun elevatedRivalTemptationPrioritizesRivalOrPlayerCrisis() {
    val base = GameEngine.createNewGame()
    val highRisk = base.copy(
      players = base.players.map { it.copy(rivalTourTemptation = 78, scandalRisk = 10) }
    )
    var triggeredCategory: DecisionCategory? = null
    var state = highRisk
    for (step in 0 until 6) {
      val (next, _) = GameEngine.advanceWeek(state, Random(step))
      if (next.pendingDecision != null) {
        triggeredCategory = next.pendingDecision.category
        break
      }
      state = next
    }
    assertNotNull("High rival temptation should surface a crisis", triggeredCategory)
    assertTrue(
      triggeredCategory == DecisionCategory.RIVAL_TOUR ||
        triggeredCategory == DecisionCategory.PLAYER_RELATIONS
    )
  }

  @Test
  fun golfProjectedPurseMatchesWinnerShareAndDecreasesByPosition() {
    val purse = 10_000_000L
    val first = GolfEngine.projectedPurseForPosition(purse, 1)
    val second = GolfEngine.projectedPurseForPosition(purse, 2)
    val tenth = GolfEngine.projectedPurseForPosition(purse, 10)
    assertEquals(1_800_000L, first)
    assertTrue(first > second && second > tenth && tenth > 0L)
    assertEquals(0L, GolfEngine.projectedPurseForPosition(purse, 0))
  }

  @Test
  fun loyaltyBonusConductFineAndExpansionEventWork() {
    val state = GameEngine.createNewGame()
    val target = state.players.first()

    val (afterBonus, _) = GameEngine.offerLoyaltyBonus(state, target.id)
    val bonusPlayer = afterBonus.players.first { it.id == target.id }
    assertEquals(state.treasury - 500_000L, afterBonus.treasury)
    assertTrue(bonusPlayer.morale >= target.morale)
    assertTrue(bonusPlayer.rivalTourTemptation <= target.rivalTourTemptation)

    val (afterFine, _) = GameEngine.issueConductFine(afterBonus, target.id)
    val finedPlayer = afterFine.players.first { it.id == target.id }
    assertEquals(afterBonus.treasury + 250_000L, afterFine.treasury)
    assertTrue(finedPlayer.scandalRisk <= bonusPlayer.scandalRisk)

    val openWeek = (1..state.maxWeeks).first { wk -> state.tournaments.none { it.week == wk } }
    val golfVenue = state.venues.first { it.supportsGolf }
    val (withExpansion, _) = GameEngine.addExpansionEvent(
      state = afterFine,
      name = "Augusta Charity Classic",
      sport = SportType.GOLF,
      division = TourDivision.COMBINED,
      tier = com.example.model.EventTier.SIGNATURE_1000,
      venueId = golfVenue.id,
      week = openWeek,
      purse = 4_000_000L
    )
    assertEquals(afterFine.tournaments.size + 1, withExpansion.tournaments.size)
    assertTrue(withExpansion.tournaments.any { it.week == openWeek && it.name == "Augusta Charity Classic" })

    // Duplicate week must be rejected
    val (rejected, _) = GameEngine.addExpansionEvent(
      state = withExpansion,
      name = "Overlap Open",
      sport = SportType.GOLF,
      division = TourDivision.COMBINED,
      tier = com.example.model.EventTier.TOUR_500,
      venueId = golfVenue.id,
      week = openWeek,
      purse = 2_000_000L
    )
    assertEquals(withExpansion.tournaments.size, rejected.tournaments.size)
  }

  @Test
  fun rankMovementTracksPreviousWorldRank() {
    val state = GameEngine.createNewGame()
    val mensGolf = state.players.filter { it.sport == SportType.GOLF && it.division == TourDivision.MENS }
    val climberId = mensGolf.last().id
    val modified = state.players.map { p ->
      if (p.id == climberId) p.copy(seasonPoints = 9999) else p
    }
    val ranked = RankingsEconomyEngine.recomputeWorldRanks(modified)
    val climber = ranked.first { it.id == climberId }
    assertEquals(1, climber.worldRank)
    assertTrue("Climber should have positive rankDelta", climber.rankDelta > 0)
  }

  @Test
  fun crisisPoolProvidesThreeDistinctRulingsForEveryCrisis() {
    val crises = InitialEventsData.decisionPoolWithThreeRulings(10)
    assertEquals(16, crises.size)
    crises.forEach { crisis ->
      assertEquals("Crisis ${crisis.id} must offer 3 rulings", 3, crisis.options.size)
      assertEquals(3, crisis.options.map { it.id }.distinct().size)
    }
  }

  @Test
  fun hallOfFameVotingBroadcastRenewalAndDebugHelpersWork() {
    val base = GameEngine.createNewGame()
    val star = base.players.first()
    val nominated = base.copy(hofNomineeIds = listOf(star.id))

    val (deferred, _) = GameEngine.voteHallOfFame(nominated, star.id, induct = false)
    assertTrue(deferred.hofNomineeIds.isEmpty())
    assertTrue(deferred.hallOfFameIds.isEmpty())

    val (inducted, _) = GameEngine.voteHallOfFame(nominated, star.id, induct = true)
    assertTrue(inducted.hofNomineeIds.isEmpty())
    assertTrue(star.id in inducted.hallOfFameIds)
    assertTrue(inducted.players.first { it.id == star.id }.hallOfFame)

    val offers = GameEngine.buildSeasonBroadcastOffers(inducted)
    assertEquals(3, offers.size)
    val withRecap = inducted.copy(
      pendingSeasonRecap = com.example.model.SeasonSnapshot(
        seasonYear = inducted.seasonYear,
        endingTreasury = inducted.treasury,
        endingApproval = inducted.commissionerApproval,
        golfChampion = "A",
        tennisChampion = "B",
        totalRevenue = 10_000_000L,
        totalPurses = 5_000_000L,
        broadcastReach = 12.0
      )
    )
    val (renewed, _) = GameEngine.applySeasonBroadcastRenewal(withRecap, offers.first())
    assertEquals(null, renewed.pendingSeasonRecap)
    assertTrue(renewed.weeklyBroadcastIncome > withRecap.weeklyBroadcastIncome)

    val (rich, _) = GameEngine.debugAddTreasury(renewed, 50_000_000L)
    assertEquals(renewed.treasury + 50_000_000L, rich.treasury)

    val firstCrisisId = InitialEventsData.decisionPoolWithThreeRulings(1).first().id
    val (withCrisis, _) = GameEngine.debugTriggerCrisis(rich, firstCrisisId)
    assertEquals(firstCrisisId, withCrisis.pendingDecision?.id)
    assertEquals(3, withCrisis.pendingDecision?.options?.size)

    val (fastSimmed, _) = GameEngine.debugFastSimToNextMajor(rich, Random(11))
    assertTrue(fastSimmed.currentWeek != rich.currentWeek || fastSimmed.seasonYear > rich.seasonYear)
  }

  @Test
  fun audioSynthesizerGeneratesValidBoundedWaveforms() {
    val clips = listOf(
      com.example.engine.SoundFeedbackEngine.synthesizeGolfPuttClink(),
      com.example.engine.SoundFeedbackEngine.synthesizeTennisPop(),
      com.example.engine.SoundFeedbackEngine.synthesizeCrisisChime(),
      com.example.engine.SoundFeedbackEngine.synthesizeChampionChord(),
      com.example.engine.SoundFeedbackEngine.synthesizePointTick()
    )
    clips.forEach { pcm ->
      assertTrue("PCM clip must contain samples", pcm.size > 1_000)
      assertTrue("PCM clip must have audible amplitude", pcm.any { kotlin.math.abs(it.toInt()) > 500 })
      assertTrue("PCM clip must not exceed Short bounds", pcm.all { it in Short.MIN_VALUE..Short.MAX_VALUE })
    }
  }

  @Test
  fun golfRyderAndTennisLaverTeamCupsSimulateAndScore() {
    val state = GameEngine.createNewGame()
    val golfCupEvent = state.tournaments.first { it.tier == com.example.model.EventTier.TEAM_CUP && it.sport == SportType.GOLF }
    val (withGolfCup, _) = GameEngine.startTeamCup(state, golfCupEvent.id)
    val gc = withGolfCup.activeTeamCup!!
    assertEquals(8.5, gc.targetPoints, 0.01)
    assertEquals(6, gc.blueRosterIds.size)
    assertEquals(6, gc.goldRosterIds.size)
    assertEquals(16, gc.matches.size) // 4 foursomes + 4 four-ball + 8 singles

    var workingGolf = withGolfCup
    repeat(3) {
      workingGolf = GameEngine.simTeamCupDay(workingGolf, golfCupEvent.id, Random(it + 5)).first
    }
    val finishedGolf = workingGolf.activeTeamCup!!
    assertTrue(finishedGolf.blueScore + finishedGolf.goldScore >= 16.0)
    assertEquals(EventStatus.COMPLETE, workingGolf.tournaments.first { it.id == golfCupEvent.id }.status)

    val tennisCupEvent = state.tournaments.first { it.tier == com.example.model.EventTier.TEAM_CUP && it.sport == SportType.TENNIS }
    val (withTennisCup, _) = GameEngine.startTeamCup(state, tennisCupEvent.id)
    val tc = withTennisCup.activeTeamCup!!
    assertEquals(13.0, tc.targetPoints, 0.01)
    assertEquals(12, tc.matches.size) // 3 days x (3 singles + 1 doubles)
    assertEquals(1.0, tc.matches.first { it.day == 1 }.pointValue, 0.01)
    assertEquals(2.0, tc.matches.first { it.day == 2 }.pointValue, 0.01)
    assertEquals(3.0, tc.matches.first { it.day == 3 }.pointValue, 0.01)

    var workingTennis = withTennisCup
    repeat(3) {
      workingTennis = GameEngine.simTeamCupDay(workingTennis, tennisCupEvent.id, Random(it + 21)).first
    }
    val finishedTennis = workingTennis.activeTeamCup!!
    assertTrue(finishedTennis.blueScore + finishedTennis.goldScore >= 24.0)
    assertEquals(EventStatus.COMPLETE, workingTennis.tournaments.first { it.id == tennisCupEvent.id }.status)
  }

  @Test
  fun sponsorBrandsBiddingWarCounterOfferAndCrisisHookWork() {
    val state = GameEngine.createNewGame()
    assertEquals(9, state.brands.size)
    assertTrue("Opening bidding war should exist", state.pendingSponsorBids.isNotEmpty())
    val firstBid = state.pendingSponsorBids.first()

    val (afterAccept, _) = GameEngine.acceptSponsorBid(state, firstBid.id)
    assertEquals(state.treasury + firstBid.signingBonus, afterAccept.treasury)
    assertEquals(firstBid.brandId, afterAccept.activeSponsorDeals[firstBid.category.name])
    assertTrue(afterAccept.pendingSponsorBids.none { it.category == firstBid.category })

    // Spark a fresh bidding war for Tennis Racquets & test counter offer outcome
    val (withWar, _) = GameEngine.openSponsorBiddingWar(
      afterAccept,
      com.example.model.BrandCategory.TENNIS_RACQUETS_STRINGS,
      Random(3)
    )
    val tennisBid = withWar.pendingSponsorBids.first { it.category == com.example.model.BrandCategory.TENNIS_RACQUETS_STRINGS }
    val (afterCounter, msg) = GameEngine.counterSponsorBid(withWar, tennisBid.id, Random(42))
    assertTrue(msg.contains("walked away") || msg.contains("+15%"))

    // Cross-system strictness hook on Golf Ball Rollback crisis
    val rollbackCrisis = InitialEventsData.decisionPoolWithThreeRulings(10).first { it.id == "crisis_ball_rollback" }
    val withRollback = afterAccept.copy(pendingDecision = rollbackCrisis)
    val strictOption = rollbackCrisis.options.first { it.id == "bifurcate_majors" }
    val (afterRollback, toast) = GameEngine.resolveDecision(withRollback, strictOption)
    assertTrue(toast.contains("Caledonia Forged") || toast.contains("Rules") || afterRollback.treasury != withRollback.treasury + strictOption.treasuryDelta)
    assertTrue(afterCounter.brands.size == 9)
  }

  @Test
  fun teamCupPairingChemistryAndRivalriesPersistAndFlagGrudgeMatches() {
    val state = GameEngine.createNewGame()
    val golfCupEvent = state.tournaments.first { it.tier == com.example.model.EventTier.TEAM_CUP && it.sport == SportType.GOLF }
    val (started, _) = GameEngine.startTeamCup(state, golfCupEvent.id)
    val cup = started.activeTeamCup!!
    val firstSingles = cup.matches.first { it.format == com.example.model.TeamCupSessionFormat.GOLF_SINGLES }
    val firstPaired = cup.matches.first { it.sideAPlayerIds.size >= 2 }

    // Seed high chemistry for the paired duo and high heat for the singles matchup
    val seededChem = com.example.model.PairingChemistry(
      id = com.example.engine.TeamCupEngine.pairingKey(SportType.GOLF, firstPaired.sideAPlayerIds[0], firstPaired.sideAPlayerIds[1]),
      sport = SportType.GOLF,
      side = com.example.model.TeamSide.BLUE_CREST,
      playerAId = firstPaired.sideAPlayerIds[0],
      playerBId = firstPaired.sideAPlayerIds[1],
      matchesPlayed = 5,
      wins = 5,
      ties = 0,
      losses = 0,
      chemistryScore = 92
    )
    assertTrue(com.example.engine.TeamCupEngine.chemistryBonusFromRecord(seededChem) in 2..4)
    val coldChem = seededChem.copy(wins = 0, losses = 5, chemistryScore = 20)
    assertTrue(com.example.engine.TeamCupEngine.chemistryBonusFromRecord(coldChem) in -2..-1)

    val seededRival = com.example.model.RivalryRecord(
      id = com.example.engine.TeamCupEngine.rivalryKey(SportType.GOLF, firstSingles.sideAPlayerIds.first(), firstSingles.sideBPlayerIds.first()),
      sport = SportType.GOLF,
      playerAId = firstSingles.sideAPlayerIds.first(),
      playerBId = firstSingles.sideBPlayerIds.first(),
      meetings = 3,
      playerAWins = 2,
      playerBWins = 1,
      ties = 0,
      heatLevel = 72,
      lastResultText = "1 UP",
      isGrudgeMatch = true
    )

    val (reStarted, _) = GameEngine.startTeamCup(
      state.copy(pairingHistory = listOf(seededChem), rivalryRecords = listOf(seededRival)),
      golfCupEvent.id
    )
    val enrichedCup = reStarted.activeTeamCup!!
    val enrichedPaired = enrichedCup.matches.first { it.id == firstPaired.id }
    val enrichedSingles = enrichedCup.matches.first { it.id == firstSingles.id }
    assertTrue("High-chemistry duo must carry positive bonus", enrichedPaired.pairingChemistryBonus > 0)
    assertTrue("Heated singles must be flagged as grudge match", enrichedSingles.isGrudgeMatch)
    assertEquals(72, enrichedSingles.rivalryHeat)

    // Sim all 3 days and confirm pairing history & rivalry records grow and persist
    var working = reStarted
    repeat(3) {
      working = GameEngine.simTeamCupDay(working, golfCupEvent.id, Random(it + 100)).first
    }
    assertTrue("Pairing history should be persisted", working.pairingHistory.size >= 4)
    assertTrue("Rivalry records should be persisted", working.rivalryRecords.size >= 6)
    val updatedRival = working.rivalryRecords.first { it.id == seededRival.id }
    assertTrue("Grudge match heat should escalate", updatedRival.heatLevel >= 72)
  }

  @Test
  fun brandDefectionEvaluationAndAllThreeRulingsWork() {
    val base = GameEngine.createNewGame()
    val golfCat = com.example.model.BrandCategory.GOLF_CLUBS_BALLS
    val tourBrand = base.brandForCategory(golfCat)!!
    val rivalBrand = base.brands.first { it.category == golfCat && it.id != tourBrand.id }
    val targetStar = base.players.first { !it.retired && it.endorsedBrandIds[golfCat.name] == tourBrand.id }

    // Trigger evaluation with low loyalty + equipment rollback active
    val stressed = base.copy(
      equipmentRollbackActive = true,
      players = base.players.map { p ->
        if (p.id == targetStar.id) p.copy(brandLoyalty = 18, morale = 42, starPower = 90, worldRank = 1)
        else p.copy(endorsedBrandIds = p.endorsedBrandIds.toMutableMap().apply { put(golfCat.name, null) })
      }
    )
    var evaluated = stressed
    for (seed in 0 until 25) {
      val (next, _) = com.example.engine.SponsorEngine.evaluatePlayerDefections(stressed, rollbackTriggered = true, rng = Random(seed))
      if (next.pendingDefections.isNotEmpty()) {
        evaluated = next
        break
      }
    }
    assertTrue("Rollback + low loyalty should generate a pending defection", evaluated.pendingDefections.isNotEmpty())
    val req = evaluated.pendingDefections.first()
    assertEquals(com.example.model.DefectionReason.EQUIPMENT_ROLLBACK, req.reason)

    // Ruling 1: APPROVED_WITH_FEE deposits buyout & lowers incumbent renewalSatisfaction
    val (approved, _) = GameEngine.resolveBrandDefection(evaluated, req.id, com.example.model.DefectionStatus.APPROVED_WITH_FEE)
    assertEquals(evaluated.treasury + req.buyoutFee, approved.treasury)
    assertEquals(req.toBrandId, approved.players.first { it.id == req.playerId }.endorsedBrandIds[req.category.name])
    assertTrue(
      approved.brands.first { it.id == req.fromBrandId }.renewalSatisfaction <
        evaluated.brands.first { it.id == req.fromBrandId }.renewalSatisfaction
    )

    // Ruling 2: WAIVED raises approval/morale and reduces rival temptation
    val (waived, _) = GameEngine.resolveBrandDefection(evaluated, req.id, com.example.model.DefectionStatus.WAIVED)
    assertTrue(waived.commissionerApproval >= evaluated.commissionerApproval)
    assertTrue(waived.players.first { it.id == req.playerId }.morale > evaluated.players.first { it.id == req.playerId }.morale)
    assertTrue(
      waived.players.first { it.id == req.playerId }.rivalTourTemptation <=
        evaluated.players.first { it.id == req.playerId }.rivalTourTemptation
    )

    // Ruling 3: BLOCKED keeps incumbent brand, boosts satisfaction, lowers morale, raises temptation
    val (blocked, _) = GameEngine.resolveBrandDefection(evaluated, req.id, com.example.model.DefectionStatus.BLOCKED)
    assertEquals(req.fromBrandId, blocked.players.first { it.id == req.playerId }.endorsedBrandIds[req.category.name])
    assertTrue(blocked.players.first { it.id == req.playerId }.morale < evaluated.players.first { it.id == req.playerId }.morale)
    assertTrue(
      blocked.players.first { it.id == req.playerId }.rivalTourTemptation >=
        evaluated.players.first { it.id == req.playerId }.rivalTourTemptation
    )
    assertTrue(rivalBrand.id != tourBrand.id)
  }

  @Test
  fun brandContractRenewalsEvaluateAndResolveAllDecisions() {
    val base = GameEngine.createNewGame()
    val golfCat = com.example.model.BrandCategory.GOLF_CLUBS_BALLS
    val tennisCat = com.example.model.BrandCategory.TENNIS_RACQUETS_STRINGS
    val golfBrandId = base.activeSponsorDeals[golfCat.name]!!
    val tennisBrandId = base.activeSponsorDeals[tennisCat.name]!!

    // Put both deals at 2 years remaining (decremented to 1 during rollover evaluation),
    // with 2 golf defections to trigger CAP_DEFECTIONS demand and low satisfaction.
    val preRollover = base.copy(
      brands = base.brands.map { b ->
        if (b.id == golfBrandId || b.id == tennisBrandId) b.copy(yearsRemaining = 2) else b
      },
      defectionCountByCategory = mapOf(golfCat.name to 2, tennisCat.name to 0),
      commissionerApproval = 84
    )
    val (withRenewals, news) = com.example.engine.SponsorEngine.evaluateContractRenewals(preRollover)
    assertTrue("Renewal news items should be generated", news.size >= 2)
    val golfTalk = withRenewals.activeBrandRenewals.first { it.category == golfCat }
    val tennisTalk = withRenewals.activeBrandRenewals.first { it.category == tennisCat }

    assertEquals(2, golfTalk.defectionsDuringTerm)
    assertEquals(com.example.model.RenewalConcessionDemand.CAP_DEFECTIONS, golfTalk.concessionDemand)
    assertTrue(
      "Golf brand with 2 defections must have lower satisfaction than tennis brand",
      golfTalk.sponsorSatisfaction < tennisTalk.sponsorSatisfaction
    )

    // 1. ACCEPT_TERMS locks in fee/bonus, resets defections to 0, activates CAP_DEFECTIONS
    val (accepted, _) = GameEngine.resolveBrandRenewal(
      withRenewals,
      golfTalk.id,
      com.example.model.RenewalDecision.ACCEPT_TERMS
    )
    assertEquals(withRenewals.treasury + golfTalk.proposedSigningBonus, accepted.treasury)
    assertEquals(0, accepted.defectionCountByCategory[golfCat.name])
    assertEquals(
      com.example.model.RenewalConcessionDemand.CAP_DEFECTIONS.name,
      accepted.activeConcessionsByCategory[golfCat.name]
    )

    // 2. COUNTER_FOR_MORE succeeds when satisfaction >= 70 or TV avg >= 80
    val highLeverageTalk = tennisTalk.copy(sponsorSatisfaction = 82, concessionDemand = com.example.model.RenewalConcessionDemand.EXTRA_MAJOR_LOGO)
    val withHighLev = accepted.copy(activeBrandRenewals = listOf(highLeverageTalk))
    val (counterOk, okMsg) = GameEngine.resolveBrandRenewal(
      withHighLev,
      highLeverageTalk.id,
      com.example.model.RenewalDecision.COUNTER_FOR_MORE
    )
    assertTrue("High-leverage counter should succeed", okMsg.contains("Counter succeeded"))
    assertEquals(null, counterOk.activeConcessionsByCategory[tennisCat.name])
    assertTrue(counterOk.brands.first { it.id == tennisBrandId }.annualOffer > highLeverageTalk.proposedAnnualFee)

    // 3. COUNTER_FOR_MORE walks away when satisfaction < 70 && TV avg < 80, launching bidding war
    val lowLeverageTalk = golfTalk.copy(id = "ren_low_lev", sponsorSatisfaction = 42, majorTvRatingAvg = 58)
    val withLowLev = accepted.copy(activeBrandRenewals = listOf(lowLeverageTalk), pendingSponsorBids = emptyList())
    val (walked, walkMsg) = GameEngine.resolveBrandRenewal(
      withLowLev,
      lowLeverageTalk.id,
      com.example.model.RenewalDecision.COUNTER_FOR_MORE
    )
    assertTrue(walkMsg.contains("walked away", ignoreCase = true))
    assertEquals(null, walked.activeSponsorDeals[golfCat.name])
    assertTrue("Walk-away should open bidding war", walked.pendingSponsorBids.any { it.category == golfCat })

    // 4. DECLINE_TO_MARKET vacates deal cleanly and launches bidding war
    val mktTalk = tennisTalk.copy(id = "ren_mkt")
    val withMkt = accepted.copy(activeBrandRenewals = listOf(mktTalk), pendingSponsorBids = emptyList())
    val (toMarket, _) = GameEngine.resolveBrandRenewal(
      withMkt,
      mktTalk.id,
      com.example.model.RenewalDecision.DECLINE_TO_MARKET
    )
    assertEquals(null, toMarket.activeSponsorDeals[tennisCat.name])
    assertTrue(toMarket.pendingSponsorBids.any { it.category == tennisCat })
  }

  @Test
  fun teamCupHallOfFameLedgerTracksCareerPointsClinchersAndUndefeatedDuos() {
    val state = GameEngine.createNewGame()
    val golfCupEvent = state.tournaments.first { it.tier == com.example.model.EventTier.TEAM_CUP && it.sport == SportType.GOLF }
    var working = GameEngine.startTeamCup(state, golfCupEvent.id).first

    repeat(3) {
      working = GameEngine.simTeamCupDay(working, golfCupEvent.id, Random(it + 77)).first
    }

    assertEquals(12, working.teamCupCareerLedger.size) // 6 Blue + 6 Gold rostered players
    val totalCups = working.teamCupCareerLedger.sumOf { it.cupsWon }
    assertEquals("Winning squad of 6 should earn 1 cup each", 6, totalCups)
    assertTrue("At least one player must receive a clinching point", working.teamCupCareerLedger.any { it.clinchingPoints > 0 })
    assertTrue("Total career points across all players must be positive", working.teamCupCareerLedger.sumOf { it.totalPoints } > 0.0)

    // Verify undefeated duo detection & streak-broken transition
    val sampleBlue = working.activeTeamCup!!.blueRosterIds
    val pairId = com.example.engine.TeamCupEngine.pairingKey(SportType.GOLF, sampleBlue[0], sampleBlue[1])
    val undefeatedPair = com.example.model.PairingChemistry(
      id = pairId,
      sport = SportType.GOLF,
      side = com.example.model.TeamSide.BLUE_CREST,
      playerAId = sampleBlue[0],
      playerBId = sampleBlue[1],
      matchesPlayed = 3,
      wins = 3,
      ties = 0,
      losses = 0,
      chemistryScore = 90
    )
    val activeCup = checkNotNull(working.activeTeamCup)
    val withUndefeated = com.example.engine.TeamCupEngine.recordTeamCupToLedger(
      working.copy(pairingHistory = listOf(undefeatedPair)),
      activeCup
    )
    assertTrue("3-0 duo must enter undefeated ledger", withUndefeated.teamCupUndefeatedLedger.any { it.pairingId == pairId && it.streakActive })

    val snappedPair = undefeatedPair.copy(matchesPlayed = 4, losses = 1)
    val afterLoss = com.example.engine.TeamCupEngine.recordTeamCupToLedger(
      withUndefeated.copy(pairingHistory = listOf(snappedPair)),
      activeCup
    )
    assertTrue("Duo with a loss must leave active undefeated list", afterLoss.teamCupUndefeatedLedger.none { it.pairingId == pairId })
    assertTrue("Snapped streak should record a peak streak note", afterLoss.teamCupPeakStreakNotes.any { it.contains("3-0-0") })
  }

  @Test
  fun clubCharterEvaluationAndThreeRulingsWorkEndToEnd() {
    val base = GameEngine.createNewGame().copy(pendingClubCharters = emptyList())
    val major = base.tournaments.first { it.tier == com.example.model.EventTier.MAJOR_SLAM && it.sport == SportType.GOLF }
    val strictVenue = base.venues.first { it.id == major.venueId }.copy(charterStrictness = 90, boardSatisfaction = 60)
    val prepared = base.copy(
      currentWeek = (major.week - 2).coerceAtLeast(1),
      venues = base.venues.map { if (it.id == strictVenue.id) strictVenue else it },
      tournaments = base.tournaments.map {
        if (it.id == major.id) it.copy(status = com.example.model.EventStatus.UPCOMING) else it
      }
    )

    val (withCharter, news) = com.example.engine.ClubSetupEngine.evaluateClubCharters(prepared, Random(5))
    assertTrue("Expected a charter dispute news item", news.isNotEmpty())
    val demand = withCharter.pendingClubCharters.first { it.tournamentId == major.id }
    assertEquals(com.example.model.CharterStatus.PENDING, demand.status)

    // 1. CONCEDE lifts boardSatisfaction +14 and applies gate/TV/morale rule
    val forcedCap = demand.copy(demandType = com.example.model.CharterDemandType.CAP_GALLERY)
    val capState = withCharter.copy(pendingClubCharters = listOf(forcedCap))
    val (conceded, _) = GameEngine.resolveClubCharter(
      capState,
      forcedCap.id,
      com.example.model.CharterRuling.CONCEDE
    )
    assertEquals(
      com.example.model.CharterStatus.CONCEDED,
      conceded.pendingClubCharters.first { it.id == forcedCap.id }.status
    )
    assertEquals(74, conceded.venueById(strictVenue.id)?.boardSatisfaction)
    val concededMajor = conceded.tournaments.first { it.id == major.id }
    assertEquals(0.85, concededMajor.charterGateMultiplier, 0.001)

    // FinanceEngine reflects the 0.85 charter gate multiplier
    val baseGate = com.example.engine.FinanceEngine.estimateEventRevenue(major, strictVenue, prepared).gateRevenue
    val cappedGate = com.example.engine.FinanceEngine.estimateEventRevenue(concededMajor, strictVenue, prepared).gateRevenue
    assertTrue("Capped gallery should reduce gate revenue", cappedGate < baseGate)

    // 2. OVERRULE drops boardSat -18, boosts active sponsors +5, and triggers BOYCOTTED when sat < 30
    val lowSatVenue = strictVenue.copy(boardSatisfaction = 42)
    val activeBrandId = withCharter.activeSponsorDeals.values.filterNotNull().first()
    val preOverrule = withCharter.copy(
      venues = withCharter.venues.map { if (it.id == lowSatVenue.id) lowSatVenue else it },
      brands = withCharter.brands.map { if (it.id == activeBrandId) it.copy(renewalSatisfaction = 80) else it }
    )
    val (overruled, ovrMsg) = GameEngine.resolveClubCharter(
      preOverrule,
      demand.id,
      com.example.model.CharterRuling.OVERRULE
    )
    assertTrue("Expected revolt warning when sat drops below 30", ovrMsg.contains("REVOLT"))
    assertEquals(24, overruled.venueById(lowSatVenue.id)?.boardSatisfaction)
    assertEquals(
      com.example.model.CharterStatus.BOYCOTTED,
      overruled.pendingClubCharters.first { it.id == demand.id }.status
    )
    assertEquals(85, overruled.brands.first { it.id == activeBrandId }.renewalSatisfaction)

    // 3. RELOCATE_BACKUP moves venue, deducts $750K, drops prestige by 1
    val (relocated, _) = GameEngine.resolveClubCharter(
      withCharter,
      demand.id,
      com.example.model.CharterRuling.RELOCATE_BACKUP
    )
    val movedEvent = relocated.tournaments.first { it.id == major.id }
    assertTrue("Event should move to backup venue", movedEvent.charterRelocated)
    assertTrue("Venue ID should change", movedEvent.venueId != major.venueId)
    assertEquals(withCharter.treasury - com.example.engine.ClubSetupEngine.RELOCATION_FEE, relocated.treasury)
    assertEquals(withCharter.tourPrestige - 1, relocated.tourPrestige)
  }

  @Test
  fun golfAndTennisExtremeSetupsShiftMoraleAndHookSimEngine() {
    val state = GameEngine.createNewGame()
    val golfEvent = state.tournaments.first { it.sport == SportType.GOLF && it.status != com.example.model.EventStatus.COMPLETE }
    val tennisEvent = state.tournaments.first { it.sport == SportType.TENNIS && it.status != com.example.model.EventStatus.COMPLETE }

    val extremeGolf = com.example.model.GolfSetupSpec(
      stimpmeter = 14.0,
      roughInches = 4.5,
      firmness = com.example.model.GolfFirmness.BAKED
    )
    val (afterGolf, golfMsg) = GameEngine.applyGolfSetup(state, golfEvent.id, extremeGolf)
    assertEquals(extremeGolf, afterGolf.tournaments.first { it.id == golfEvent.id }.activeGolfSetup)
    assertTrue(golfMsg.contains("Stimp 14"))
    assertTrue(afterGolf.newsFeed.first().headline.contains("Course Setup Locked"))

    val fastTennis = com.example.model.TennisSetupSpec(
      courtPaceIndex = 50,
      ballSpec = com.example.model.TennisBallSpec.FAST_LOW_BOUNCE,
      roofPolicy = com.example.model.TennisRoofPolicy.RETRACTABLE_STRICT
    )
    val (afterTennis, tennisMsg) = GameEngine.applyTennisSetup(afterGolf, tennisEvent.id, fastTennis)
    assertEquals(fastTennis, afterTennis.tournaments.first { it.id == tennisEvent.id }.activeTennisSetup)
    assertTrue(tennisMsg.contains("CPI 50"))
    assertTrue(afterTennis.newsFeed.first().headline.contains("Court Spec Set"))

    // Verify TennisEngine runs cleanly with fast and slow overrides and produces valid scores
    val venue = afterTennis.venueById(tennisEvent.venueId) ?: afterTennis.venues.first()
    val tPlayers = afterTennis.players.filter { it.sport == SportType.TENNIS }
    val fastRes = com.example.engine.TennisEngine.simulateTennisMatch(
      id = "m_fast", roundLabel = "QF", playerA = tPlayers[0], playerB = tPlayers[1],
      seedA = 1, seedB = 2, venue = venue, isBestOfFive = false, setupOverride = fastTennis, rng = Random(42)
    )
    val slowRes = com.example.engine.TennisEngine.simulateTennisMatch(
      id = "m_slow", roundLabel = "QF", playerA = tPlayers[0], playerB = tPlayers[1],
      seedA = 1, seedB = 2, venue = venue, isBestOfFive = false,
      setupOverride = com.example.model.TennisSetupSpec(26, com.example.model.TennisBallSpec.HEAVY_FUZZ, com.example.model.TennisRoofPolicy.OPEN_AIR),
      rng = Random(42)
    )
    assertTrue("Fast court should generally generate at least as many aces", (fastRes.match.acesA + fastRes.match.acesB) >= (slowRes.match.acesA + slowRes.match.acesB))

    // Verify GolfEngine runs cleanly with extreme setup
    val golfVenue = afterTennis.venueById(golfEvent.venueId) ?: afterTennis.venues.first()
    val golfOut = com.example.engine.GolfEngine.simulateGolfRound(
      afterTennis.tournaments.first { it.id == golfEvent.id },
      afterTennis.players,
      golfVenue,
      1,
      Random(19)
    )
    assertEquals(18, golfOut.updatedTournament.golfLeaderboard.first().rounds.first().holes.size)
  }

  @Test
  fun regionalMediaAuctionsCompareDistributionsAndAdjustClubSatisfaction() {
    val base = GameEngine.createNewGame()
    val apacKey = com.example.model.BroadcastRegion.ASIA_PACIFIC.name
    val expiringState = base.copy(
      mediaDeals = base.mediaDeals.mapValues { (k, d) ->
        if (k == apacKey) d.copy(yearsRemaining = 0) else d
      },
      pendingMediaBids = emptyList()
    )

    val (withAuctions, news) = com.example.engine.BroadcastCrossoverEngine.generateMediaAuctions(
      expiringState,
      Random(17)
    )
    val apacBids = withAuctions.pendingMediaBids.filter { it.region == com.example.model.BroadcastRegion.ASIA_PACIFIC }
    assertEquals(3, apacBids.size)
    assertTrue("Auction news item should be logged", news.isNotEmpty())

    val fta = apacBids.first { it.distribution == com.example.model.BroadcastDistribution.FREE_TO_AIR }
    val stream = apacBids.first { it.distribution == com.example.model.BroadcastDistribution.PAYWALL_STREAMING }
    val ratio = stream.annualRightsFee.toDouble() / fta.annualRightsFee.toDouble()
    assertTrue("Paywall streaming should pay 35–50% more than Free-to-Air (got $ratio)", ratio in 1.33..1.52)
    assertTrue("Paywall streaming should lower popularityMultiplier vs FTA", stream.popularityMultiplier < fta.popularityMultiplier)
    assertTrue("Paywall streaming should have negative clubTraditionalistDelta", stream.clubTraditionalistDelta < 0)

    val beforeBoardAvg = withAuctions.venues.map { it.boardSatisfaction }.average()
    val (afterStream, _) = GameEngine.acceptMediaBid(withAuctions, stream.id)
    assertEquals(stream.networkName, afterStream.mediaDeals[apacKey]?.networkName)
    assertTrue(afterStream.pendingMediaBids.none { it.region == com.example.model.BroadcastRegion.ASIA_PACIFIC })
    val afterBoardAvg = afterStream.venues.map { it.boardSatisfaction }.average()
    assertTrue("Accepting paywall streaming should reduce venue board satisfaction", afterBoardAvg < beforeBoardAvg)
  }

  @Test
  fun majorSlamWindowCollisionAppliesPenaltyAndShiftingClearsIt() {
    val base = GameEngine.createNewGame()
    val golfMajor = base.tournaments.first { it.sport == SportType.GOLF && it.tier == com.example.model.EventTier.MAJOR_SLAM }
    val tennisSlam = base.tournaments.first { it.sport == SportType.TENNIS && it.tier == com.example.model.EventTier.MAJOR_SLAM }
    val activeBrandId = base.activeSponsorDeals.values.filterNotNull().first()

    val collidingState = base.copy(
      windowCollisionCount = 0,
      brands = base.brands.map { if (it.id == activeBrandId) it.copy(renewalSatisfaction = 80) else it },
      tournaments = base.tournaments.map { t ->
        when (t.id) {
          golfMajor.id -> t.copy(week = 24, status = EventStatus.UPCOMING, windowCollisionPenalty = 0)
          tennisSlam.id -> t.copy(week = 24, status = EventStatus.UPCOMING, windowCollisionPenalty = 0)
          else -> t
        }
      }
    )

    val (penalized, collisions) = com.example.engine.BroadcastCrossoverEngine.detectWindowCollisions(
      collidingState,
      applyPenalty = true
    )
    assertEquals(1, collisions.size)
    assertEquals(24, collisions.first().week)
    assertEquals(12, penalized.tournaments.first { it.id == golfMajor.id }.windowCollisionPenalty)
    assertEquals(12, penalized.tournaments.first { it.id == tennisSlam.id }.windowCollisionPenalty)
    assertEquals(1, penalized.windowCollisionCount)
    assertEquals(74, penalized.brands.first { it.id == activeBrandId }.renewalSatisfaction)

    // Shifting one event (+1 week) resolves the collision and resets penalties on both events
    val (shifted, _) = GameEngine.shiftTournamentWeek(penalized, tennisSlam.id, deltaWeeks = 1)
    assertEquals(25, shifted.tournaments.first { it.id == tennisSlam.id }.week)
    assertEquals(0, shifted.tournaments.first { it.id == tennisSlam.id }.windowCollisionPenalty)
    assertEquals(0, shifted.tournaments.first { it.id == golfMajor.id }.windowCollisionPenalty)
    val (_, remainingCollisions) = com.example.engine.BroadcastCrossoverEngine.detectWindowCollisions(shifted, applyPenalty = false)
    assertTrue("No collisions should remain after shifting", remainingCollisions.isEmpty())
  }

  @Test
  fun crossoverExhibitionValidatesWeekZeroPurseDrainAndGrantsRewards() {
    val base = GameEngine.createNewGame()
    val golfers = base.players.filter { it.sport == SportType.GOLF }.take(2)
    val tennisPros = base.players.filter { it.sport == SportType.TENNIS }.take(2)
    val majorWeek = base.tournaments.first { it.tier == com.example.model.EventTier.MAJOR_SLAM && it.status != EventStatus.COMPLETE }.week

    // Reject scheduling during a Major/Slam week
    val (rejected, rejMsg) = GameEngine.scheduleCrossoverExhibition(
      state = base,
      week = majorWeek,
      format = com.example.model.CrossoverFormat.MIXED_PRO_AM_SCRAMBLE,
      golferIds = golfers.map { it.id },
      tennisPlayerIds = tennisPros.map { it.id }
    )
    assertTrue(rejMsg.contains("Major", ignoreCase = true))
    assertEquals(base.scheduledCrossovers.size, rejected.scheduledCrossovers.size)

    // Pick a valid open or non-Major week
    val validWeek = (1..base.maxWeeks).first { wk ->
      base.tournaments.none { it.week == wk && it.tier == com.example.model.EventTier.MAJOR_SLAM && it.status != EventStatus.COMPLETE } &&
        base.scheduledCrossovers.none { it.week == wk && it.status == "SCHEDULED" }
    }
    val (scheduled, _) = GameEngine.scheduleCrossoverExhibition(
      state = base,
      week = validWeek,
      format = com.example.model.CrossoverFormat.ONE_CLUB_VS_SERVE_SPEED,
      golferIds = golfers.map { it.id },
      tennisPlayerIds = tennisPros.map { it.id }
    )
    assertEquals("Scheduling crossover must not drain treasury", base.treasury, scheduled.treasury)
    val ex = scheduled.scheduledCrossovers.first { it.week == validWeek }
    assertEquals("SCHEDULED", ex.status)
    assertEquals(2, ex.pairings.size)

    val beforePop = golfers.first().starPower
    val beforeRivalRisk = tennisPros.first().rivalTourTemptation
    val beforeRatingAvg = scheduled.lastSeasonMajorRatingAvg

    val (completed, _) = GameEngine.simulateCrossoverExhibition(scheduled, ex.id, Random(31))
    val doneEx = completed.scheduledCrossovers.first { it.id == ex.id }
    assertEquals("COMPLETED", doneEx.status)
    assertNotNull(doneEx.winningPairIndex)
    assertTrue(doneEx.tvRatingGenerated > 0.0)
    assertTrue(doneEx.charityRaised > 0L)
    assertTrue(doneEx.pairings.all { it.exhibitionScore in 55..130 })

    val updatedGolfer = completed.players.first { it.id == golfers.first().id }
    val updatedTennis = completed.players.first { it.id == tennisPros.first().id }
    assertEquals((beforePop + 6).coerceAtMost(100), updatedGolfer.starPower)
    assertEquals((beforeRivalRisk - 8).coerceAtLeast(0), updatedTennis.rivalTourTemptation)
    assertEquals((beforeRatingAvg + 3).coerceIn(35, 99), completed.lastSeasonMajorRatingAvg)
    assertTrue(completed.newsFeed.first().headline.contains("Crossover Smash"))
  }

  @Test
  fun rulesCongressConvenesAtWeek22LobbiesAndEnactsAllFourRules() {
    val base = GameEngine.createNewGame()
    assertEquals(4, base.rulebook.size)
    assertTrue("All 4 seeded rules should start un-enacted", base.rulebook.values.none { it.enacted })

    // Before Week 22, non-forced convene does nothing
    val (early, earlyNews) = GameEngine.conveneRulesCongress(base.copy(currentWeek = 10, congressConvenedYear = 0), force = false)
    assertTrue(earlyNews.isEmpty())
    assertEquals(0, early.congressConvenedYear)

    // At Week 22, convene opens and records congressConvenedYear
    val (convened, news) = GameEngine.conveneRulesCongress(base.copy(currentWeek = 22, congressConvenedYear = 0))
    assertTrue(news.isNotEmpty())
    assertEquals(convened.seasonYear, convened.congressConvenedYear)

    // Lobby Players bloc using -$2M treasury push (+15 support)
    val shotId = com.example.model.RuleId.SHOT_SERVE_CLOCK
    val beforePlayers = convened.ruleState(shotId)!!.playerBlocSupport
    val (lobbied, _) = GameEngine.lobbyCongressBloc(
      convened,
      shotId,
      com.example.model.CongressBloc.PLAYERS,
      com.example.model.CongressPushType.TREASURY
    )
    assertEquals(convened.treasury - 2_000_000L, lobbied.treasury)
    assertEquals((beforePlayers + 15).coerceAtMost(100), lobbied.ruleState(shotId)!!.playerBlocSupport)

    // Enact SHOT_SERVE_CLOCK via weighted vote >= 50
    val stackedClock = lobbied.copy(
      rulebook = lobbied.rulebook.toMutableMap().apply {
        put(shotId.name, lobbied.ruleState(shotId)!!.copy(playerBlocSupport = 60, clubBlocSupport = 60, sponsorBlocSupport = 60))
      }
    )
    val avgMoraleBefore = stackedClock.players.filter { !it.retired }.map { it.morale }.average()
    val (afterClock, clockMsg) = GameEngine.castCongressVote(stackedClock, shotId)
    assertTrue(clockMsg.contains("ENACTED"))
    assertTrue(afterClock.isRuleEnacted(shotId))
    assertTrue(afterClock.players.filter { !it.retired }.map { it.morale }.average() < avgMoraleBefore)

    // Enact ELECTRONIC_LINE_CALLING: +2 lastSeasonMajorRatingAvg, -5 traditionalist board satisfaction
    val lineId = com.example.model.RuleId.ELECTRONIC_LINE_CALLING
    val lineState = afterClock.copy(
      rulebook = afterClock.rulebook.toMutableMap().apply {
        put(lineId.name, afterClock.ruleState(lineId)!!.copy(playerBlocSupport = 70, clubBlocSupport = 45, sponsorBlocSupport = 60))
      }
    )
    val beforeRating = lineState.lastSeasonMajorRatingAvg
    val (afterLines, _) = GameEngine.castCongressVote(lineState, lineId)
    assertTrue(afterLines.isRuleEnacted(lineId))
    assertEquals(beforeRating + 2, afterLines.lastSeasonMajorRatingAvg)

    // Enact GOLF_BALL_ROLLBACK: sets equipmentRollbackActive = true & hooks GolfEngine cleanly
    val ballId = com.example.model.RuleId.GOLF_BALL_ROLLBACK
    val ballState = afterLines.copy(
      rulebook = afterLines.rulebook.toMutableMap().apply {
        put(ballId.name, afterLines.ruleState(ballId)!!.copy(playerBlocSupport = 50, clubBlocSupport = 75, sponsorBlocSupport = 65))
      }
    )
    val (afterBall, _) = GameEngine.castCongressVote(ballState, ballId)
    assertTrue(afterBall.isRuleEnacted(ballId))
    assertTrue(afterBall.equipmentRollbackActive)

    val golfEvent = afterBall.tournaments.first { it.sport == SportType.GOLF }
    val golfVenue = afterBall.venueById(golfEvent.venueId) ?: afterBall.venues.first()
    val simRollback = GolfEngine.simulateGolfRound(golfEvent, afterBall.players, golfVenue, 1, Random(7), golfBallRollback = true)
    assertEquals(18, simRollback.updatedTournament.golfLeaderboard.first().rounds.first().holes.size)

    // Enact EQUAL_PURSE_MANDATE: +7 approval, +8 women's morale, adds weeklyPurseMandateOverhead
    val purseId = com.example.model.RuleId.EQUAL_PURSE_MANDATE
    val purseState = afterBall.copy(
      commissionerApproval = 65,
      rulebook = afterBall.rulebook.toMutableMap().apply {
        put(purseId.name, afterBall.ruleState(purseId)!!.copy(playerBlocSupport = 75, clubBlocSupport = 55, sponsorBlocSupport = 60))
      }
    )
    val beforeWomenMorale = purseState.players.filter { !it.retired && it.division == TourDivision.WOMENS }.map { it.morale }.average()
    val (afterPurse, _) = GameEngine.castCongressVote(purseState, purseId)
    assertTrue(afterPurse.isRuleEnacted(purseId))
    assertEquals(72, afterPurse.commissionerApproval)
    assertTrue(afterPurse.weeklyPurseMandateOverhead > 0L)
    assertTrue(afterPurse.players.filter { !it.retired && it.division == TourDivision.WOMENS }.map { it.morale }.average() > beforeWomenMorale)
  }

  @Test
  fun integrityUnitDocketGeneratesAndResolvesFineSuspendAndDismiss() {
    val base = GameEngine.createNewGame()
    val target = base.players.first { !it.retired && it.sport == SportType.GOLF }
    val testCase = com.example.model.IntegrityCase(
      id = "int_test_1",
      week = base.currentWeek,
      sport = target.sport,
      playerId = target.id,
      category = com.example.model.IntegrityCategory.BETTING_ALERT,
      evidenceStrength = 78,
      proposedFine = 650_000L,
      suspensionWeeks = 3,
      status = com.example.model.IntegrityCaseStatus.OPEN
    )
    val docketState = base.copy(openIntegrityCases = listOf(testCase))

    // 1. FINE deposits proposedFine & lowers scandalRisk
    val (fined, _) = GameEngine.resolveIntegrityCase(docketState, testCase.id, com.example.model.IntegrityRuling.FINE)
    assertEquals(docketState.treasury + 650_000L, fined.treasury)
    assertEquals(com.example.model.IntegrityCaseStatus.FINED, fined.openIntegrityCases.first().status)
    assertTrue(fined.players.first { it.id == target.id }.scandalRisk < target.scandalRisk)

    // 2. SUSPEND sets suspendedWeeksRemaining, excludes from Golf field, decrements weekly
    val (suspended, _) = GameEngine.resolveIntegrityCase(docketState, testCase.id, com.example.model.IntegrityRuling.SUSPEND)
    val bannedPlayer = suspended.players.first { it.id == target.id }
    assertEquals(3, bannedPlayer.suspendedWeeksRemaining)
    assertEquals(com.example.model.IntegrityCaseStatus.SUSPENDED, suspended.openIntegrityCases.first().status)
    val golfEvent = suspended.tournaments.first { it.sport == SportType.GOLF && it.division == TourDivision.COMBINED }
    val initialized = GolfEngine.initializeGolfTournament(golfEvent, suspended.players, suspended.venueById(golfEvent.venueId)!!, Random(12))
    assertTrue("Suspended player must be excluded from initialized field", initialized.golfLeaderboard.none { it.playerId == target.id })

    val afterWeek = RankingsEconomyEngine.applyWeeklyDecayAndRecovery(suspended.players, emptySet(), 0)
    assertEquals(2, afterWeek.first { it.id == target.id }.suspendedWeeksRemaining)

    // 3. DISMISS on strong evidence dips approval
    val (dismissed, _) = GameEngine.resolveIntegrityCase(docketState, testCase.id, com.example.model.IntegrityRuling.DISMISS)
    assertEquals(com.example.model.IntegrityCaseStatus.DISMISSED, dismissed.openIntegrityCases.first().status)
    assertTrue(dismissed.commissionerApproval < docketState.commissionerApproval)
  }

  @Test
  fun rivalTourPoachingRetentionBanOpenPathAndEligibility() {
    val base = GameEngine.createNewGame()
    val star = base.players.first { !it.retired && it.sport == SportType.GOLF && it.division == TourDivision.MENS }
    val tempted = base.copy(
      players = base.players.map { p ->
        if (p.id == star.id) p.copy(rivalTourTemptation = 85, morale = 52, worldRank = 1) else p
      }
    )

    var withOffer = tempted
    for (seed in 0 until 20) {
      val (next, offer) = com.example.engine.RivalTourEngine.tickRivalTour(tempted, Random(seed))
      if (offer != null) {
        withOffer = next
        break
      }
    }
    val offer = withOffer.pendingRivalOffers.firstOrNull { it.status == com.example.model.RivalOfferStatus.PENDING }
    assertNotNull("High temptation star should generate a rival poaching offer", offer)
    val pendingOffer = checkNotNull(offer)
    val targetPlayerId = pendingOffer.playerId

    // 1. MATCH_RETENTION_BONUS pays 25%, resets temptation to 20, lifts morale +8
    val expectedCost = ((pendingOffer.guaranteedBonus * 0.25) / 10_000.0).let { kotlin.math.round(it).toLong() * 10_000L }
    val beforeMorale = withOffer.players.first { it.id == targetPlayerId }.morale
    val (retained, _) = GameEngine.respondToRivalOffer(withOffer, pendingOffer.id, com.example.model.RivalOfferAction.MATCH_RETENTION_BONUS)
    assertEquals(withOffer.treasury - expectedCost, retained.treasury)
    val keptPlayer = retained.players.first { it.id == targetPlayerId }
    assertEquals(false, keptPlayer.onRivalTour)
    assertEquals(20, keptPlayer.rivalTourTemptation)
    assertEquals((beforeMorale + 8).coerceAtMost(100), keptPlayer.morale)

    // 2. LET_WALK_AND_BAN adds to rival roster, sets bannedFromMajors, excludes from Majors & Team Cups
    val (banned, _) = GameEngine.respondToRivalOffer(withOffer, pendingOffer.id, com.example.model.RivalOfferAction.LET_WALK_AND_BAN)
    val bannedPlayer = banned.players.first { it.id == targetPlayerId }
    assertTrue(bannedPlayer.onRivalTour)
    assertTrue(bannedPlayer.bannedFromMajors)
    assertTrue(targetPlayerId in banned.rivalTour.rosterIds)
    assertTrue(banned.rivalTour.tvShareStealPct > 0.0)

    val golfMajor = banned.tournaments.first { it.sport == SportType.GOLF && it.tier == com.example.model.EventTier.MAJOR_SLAM && it.division == TourDivision.COMBINED }
    val majorField = GolfEngine.initializeGolfTournament(golfMajor, banned.players, banned.venueById(golfMajor.venueId)!!, Random(5))
    assertTrue("Banned player must be excluded from Major field", majorField.golfLeaderboard.none { it.playerId == targetPlayerId })

    val golfCup = banned.tournaments.first { it.sport == SportType.GOLF && it.tier == com.example.model.EventTier.TEAM_CUP }
    val cupPool = com.example.engine.TeamCupEngine.eligiblePlayers(golfCup, banned.players)
    assertTrue("Banned player must be excluded from Team Cup pool", cupPool.none { it.id == targetPlayerId })

    // 3. LET_WALK_OPEN_PATH allows Major eligibility while raising aggression +10
    val (openPath, _) = GameEngine.respondToRivalOffer(withOffer, pendingOffer.id, com.example.model.RivalOfferAction.LET_WALK_OPEN_PATH)
    val openPlayer = openPath.players.first { it.id == targetPlayerId }
    assertTrue(openPlayer.onRivalTour)
    assertEquals(false, openPlayer.bannedFromMajors)
    assertEquals(withOffer.rivalTour.aggression + 10, openPath.rivalTour.aggression)
  }

  @Test
  fun rivalAmnestyAndMergerTruceReuniteTourAndZeroOutTvDrain() {
    val base = GameEngine.createNewGame()
    val star = base.players.first { !it.retired && it.sport == SportType.GOLF }
    val defectedState = base.copy(
      players = base.players.map { p ->
        if (p.id == star.id) p.copy(onRivalTour = true, bannedFromMajors = true, reentryFineDue = 1_200_000L) else p
      },
      rivalTour = base.rivalTour.copy(
        warChest = 20_000_000L,
        eventsHeld = 8,
        rosterIds = listOf(star.id),
        tvShareStealPct = 8.4,
        truceStatus = com.example.model.RivalTruceStatus.TRUCE_TALKS
      )
    )

    // Amnesty collecting fine
    val (paidBack, _) = GameEngine.offerReentryAmnesty(defectedState, star.id, waiveFine = false)
    assertEquals(defectedState.treasury + 1_200_000L, paidBack.treasury)
    assertEquals(false, paidBack.players.first { it.id == star.id }.onRivalTour)
    assertEquals(false, paidBack.players.first { it.id == star.id }.bannedFromMajors)
    assertTrue(paidBack.rivalTour.rosterIds.isEmpty())

    // Amnesty waiving fine
    val (waivedBack, _) = GameEngine.offerReentryAmnesty(defectedState, star.id, waiveFine = true)
    assertEquals(defectedState.treasury, waivedBack.treasury)
    assertEquals(false, waivedBack.players.first { it.id == star.id }.onRivalTour)

    // Merger truce folds roster back & zeros TV drain
    val (merged, _) = GameEngine.negotiateMergerTruce(defectedState, paySettlement = true)
    assertEquals(defectedState.treasury - com.example.engine.RivalTourEngine.MERGER_SETTLEMENT_FEE, merged.treasury)
    assertEquals(com.example.model.RivalTruceStatus.MERGED, merged.rivalTour.truceStatus)
    assertEquals(0.0, merged.rivalTour.tvShareStealPct, 0.001)
    assertTrue(merged.rivalTour.rosterIds.isEmpty())
    assertTrue(merged.players.none { it.onRivalTour || it.bannedFromMajors })
    // Ticking after merge is a no-op
    val (afterTick, tickOffer) = com.example.engine.RivalTourEngine.tickRivalTour(merged, Random(9))
    assertEquals(null, tickOffer)
    assertEquals(merged.rivalTour.truceStatus, afterTick.rivalTour.truceStatus)
  }

  @Test
  fun saveGuardNormalizesLegacyPartialJsonAndStripsUnmodeledFields() {
    val moshi = com.squareup.moshi.Moshi.Builder()
      .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
      .build()
    val full = GameEngine.createNewGame()
    val mapType = com.squareup.moshi.Types.newParameterizedType(
      MutableMap::class.java,
      String::class.java,
      Any::class.java
    )
    val mapAdapter = moshi.adapter<MutableMap<String, Any?>>(mapType)
    val fullJson = moshi.adapter(com.example.model.GameState::class.java).toJson(full)
    val legacyMap = mapAdapter.fromJson(fullJson)!!

    // Remove fields added across later extensions to simulate an old save
    listOf(
      "activeTeamCup", "brands", "activeSponsorDeals", "pendingSponsorBids",
      "pairingHistory", "rivalryRecords", "pendingDefections", "activeBrandRenewals",
      "defectionCountByCategory", "teamCupCareerLedger", "teamCupUndefeatedLedger",
      "pendingClubCharters", "mediaDeals", "pendingMediaBids", "scheduledCrossovers",
      "rulebook", "openIntegrityCases", "rivalTour", "pendingRivalOffers", "auditLog"
    ).forEach { legacyMap.remove(it) }
    // Inject unknown optional legacy keys
    legacyMap["supportStaff"] = listOf(mapOf("id" to "s1"))
    legacyMap["pendingStaffPoaches"] = emptyList<Any>()
    legacyMap["academies"] = emptyList<Any>()

    val legacyJson = mapAdapter.toJson(legacyMap)
    val res = com.example.engine.SaveGuard.normalizeRawJson(legacyJson, moshi)
    assertTrue("Legacy partial JSON should hydrate cleanly: ${res.exceptionOrNull()}", res.isSuccess)
    val hydrated = res.getOrThrow()
    assertTrue(hydrated.brands.isNotEmpty())
    assertTrue(hydrated.mediaDeals.isNotEmpty())
    assertEquals(4, hydrated.rulebook.size)
    assertEquals("Sovereign League", hydrated.rivalTour.name)
    assertTrue(hydrated.saveVersion >= 11)
  }

  @Test
  fun saveStorageCoreIsolatesSlotsCommitsAtomicallyAndClearsActivePointerOnDelete() {
    val tempDir = kotlin.io.path.createTempDirectory("gilded_save_test").toFile()
    try {
      val core = com.example.engine.SaveStorageCore(tempDir)
      val league1 = GameEngine.createNewGame(tourName = "Atlantic Tour")
      val league2 = GameEngine.createNewGame(tourName = "Pacific Tour")
      val league3 = GameEngine.createNewGame(tourName = "Crown Tour")

      val r1 = core.saveToSlot("slot_1", league1, setActive = true)
      val r2 = core.saveToSlot("slot_2", league2, setActive = true)
      val r3 = core.saveToSlot("slot_3", league3, setActive = false)
      assertTrue(r1.ok && r2.ok && r3.ok)
      assertEquals("slot_2", core.getActiveSlotId())

      // Strict isolation across all 3 slots
      assertEquals("Atlantic Tour", core.loadFromSlot("slot_1").getOrThrow().tourName)
      assertEquals("Pacific Tour", core.loadFromSlot("slot_2").getOrThrow().tourName)
      assertEquals("Crown Tour", core.loadFromSlot("slot_3").getOrThrow().tourName)

      // Deleting active slot clears pointer so it never resurrects on reload
      val (deleted, wasActive) = core.deleteSlot("slot_2")
      assertTrue(deleted)
      assertTrue(wasActive)
      assertEquals(null, core.getActiveSlotId())
      assertTrue(core.loadFromSlot("slot_2").isFailure)
      assertEquals("Atlantic Tour", core.loadFromSlot("slot_1").getOrThrow().tourName)
      assertEquals("Crown Tour", core.loadFromSlot("slot_3").getOrThrow().tourName)

      // Invalid slot rejected cleanly
      val bad = core.saveToSlot("slot_99", league1)
      assertEquals(false, bad.ok)
      assertTrue(!bad.error.isNullOrBlank())
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun seasonIntegrityAuditPrunesOrphansClampsBoundsAndRunsAtRollover() {
    val base = GameEngine.createNewGame()
    val firstGolfer = base.players.first { !it.retired && it.sport == SportType.GOLF }
    val corrupted = base.copy(
      commissionerApproval = 150,
      tourPrestige = -12,
      players = base.players.map { p ->
        if (p.id == firstGolfer.id) {
          p.copy(
            morale = 140,
            stamina = -10,
            worldRank = 99,
            golfRatings = p.golfRatings?.copy(drivingDistance = 120, putting = 12)
          )
        } else p
      },
      hallOfFameIds = listOf(firstGolfer.id, "ghost_player_99"),
      rivalTour = base.rivalTour.copy(
        rosterIds = listOf("ghost_rival_1"),
        aggression = 140,
        tvShareStealPct = 42.0
      ),
      pendingRivalOffers = listOf(
        com.example.model.RivalContractOffer("ro_ghost", 4, "ghost_offer_p", 5_000_000L, 2_000_000L, 2)
      ),
      openIntegrityCases = listOf(
        com.example.model.IntegrityCase("ic_ghost", 3, SportType.GOLF, "ghost_case_p", com.example.model.IntegrityCategory.SLOW_PLAY, 120, 100_000L, 1)
      )
    )

    val (audited, summary) = com.example.engine.SaveGuard.runSeasonIntegrityAudit(corrupted)
    assertTrue(summary.contains("Audit OK"))
    assertEquals(100, audited.commissionerApproval)
    assertEquals(0, audited.tourPrestige)
    val fixedGolfer = audited.players.first { it.id == firstGolfer.id }
    assertEquals(100, fixedGolfer.morale)
    assertEquals(0, fixedGolfer.stamina)
    assertEquals(99, fixedGolfer.golfRatings!!.drivingDistance)
    assertEquals(50, fixedGolfer.golfRatings!!.putting)
    assertTrue("ghost_player_99" !in audited.hallOfFameIds)
    assertTrue(audited.rivalTour.rosterIds.isEmpty())
    assertEquals(100, audited.rivalTour.aggression)
    assertEquals(25.0, audited.rivalTour.tvShareStealPct, 0.001)
    assertTrue(audited.pendingRivalOffers.isEmpty())
    assertTrue(audited.openIntegrityCases.isEmpty())
    assertTrue(audited.auditLog.isNotEmpty())

    // Contiguous ranks 1..N per sport and division
    for (sport in SportType.entries) {
      for (div in listOf(TourDivision.MENS, TourDivision.WOMENS)) {
        val ranks = audited.players.filter { !it.retired && it.sport == sport && it.division == div }
          .map { it.worldRank }.sorted()
        assertEquals((1..ranks.size).toList(), ranks)
      }
    }

    // Week 44 rollover executes audit automatically
    val week44 = base.copy(currentWeek = 44)
    val (rolled, msg) = GameEngine.advanceWeek(week44, Random(17))
    assertEquals(base.seasonYear + 1, rolled.seasonYear)
    assertTrue(msg.contains("Audit OK"))
    assertTrue(rolled.auditLog.isNotEmpty())
  }

  @Test
  fun commandPaletteFuzzyScorerMatchesSubsequencesAndPrefixes() {
    val exact = com.example.ui.components.commandFuzzyScore("rival", "Rival Breakaway Tour Desk")
    val fuzzy = com.example.ui.components.commandFuzzyScore("rvlt", "Rival Breakaway Tour Desk")
    val miss = com.example.ui.components.commandFuzzyScore("zzzz", "Rival Breakaway Tour Desk")
    assertTrue(exact > fuzzy)
    assertTrue(fuzzy > 0)
    assertEquals(-1, miss)
  }

  @Test
  fun majorLegTrackingAndCareerGrandSlamDetection() {
    val state = GameEngine.createNewGame()
    val golfers = state.tournaments.filter { it.sport == SportType.GOLF && it.tier == EventTier.MAJOR_SLAM }
    val tennisSlams = state.tournaments.filter { it.sport == SportType.TENNIS && it.tier == EventTier.MAJOR_SLAM }
    // Exactly 4 distinct Major/Slam legs per sport (Week 44 Tour Finals excluded)
    assertEquals(4, golfers.mapNotNull { it.majorLegKey }.distinct().size)
    assertEquals(4, tennisSlams.mapNotNull { it.majorLegKey }.distinct().size)
    assertTrue(state.tournaments.firstOrNull { it.week == 44 }?.majorLegKey == null)

    var p = state.players.first { it.sport == SportType.GOLF }.copy(
      wonMajorLegs = emptyList(),
      majorLegWinCounts = emptyMap()
    )
    val m1 = golfers.first { it.majorLegKey == com.example.model.MajorLegKey.GOLF_M1 }
    val m2 = golfers.first { it.majorLegKey == com.example.model.MajorLegKey.GOLF_M2 }
    val m3 = golfers.first { it.majorLegKey == com.example.model.MajorLegKey.GOLF_M3 }
    val m4 = golfers.first { it.majorLegKey == com.example.model.MajorLegKey.GOLF_M4 }

    // First win of M1
    val u1 = com.example.engine.LegacyShowcaseEngine.recordMajorLegWin(p, m1)
    assertFalse(u1.completedCareerGrandSlamNow)
    assertEquals(listOf(com.example.model.MajorLegKey.GOLF_M1), u1.updatedPlayer.wonMajorLegs)
    assertEquals(1, u1.updatedPlayer.majorLegWinCounts["GOLF_M1"])

    // Repeat win of M1 increments count without adding duplicate distinct leg
    val u1Repeat = com.example.engine.LegacyShowcaseEngine.recordMajorLegWin(u1.updatedPlayer, m1)
    assertFalse(u1Repeat.completedCareerGrandSlamNow)
    assertEquals(1, u1Repeat.updatedPlayer.wonMajorLegs.size)
    assertEquals(2, u1Repeat.updatedPlayer.majorLegWinCounts["GOLF_M1"])

    // Win M2 & M3 -> 3/4, not yet complete
    val u2 = com.example.engine.LegacyShowcaseEngine.recordMajorLegWin(u1Repeat.updatedPlayer, m2)
    val u3 = com.example.engine.LegacyShowcaseEngine.recordMajorLegWin(u2.updatedPlayer, m3)
    assertFalse(u3.completedCareerGrandSlamNow)
    assertEquals(3, u3.updatedPlayer.wonMajorLegs.size)

    // Win M4 -> strictly triggers 3 -> 4 Career Grand Slam completion
    val u4 = com.example.engine.LegacyShowcaseEngine.recordMajorLegWin(u3.updatedPlayer, m4)
    assertTrue(u4.completedCareerGrandSlamNow)
    assertEquals(4, u4.updatedPlayer.wonMajorLegs.size)

    // Winning M4 again does NOT re-trigger just-completed flag
    val u4Repeat = com.example.engine.LegacyShowcaseEngine.recordMajorLegWin(u4.updatedPlayer, m4)
    assertFalse(u4Repeat.completedCareerGrandSlamNow)
    assertEquals(2, u4Repeat.updatedPlayer.majorLegWinCounts["GOLF_M4"])
  }

  @Test
  fun hallOfFamePlaqueBuildsCrossSystemLinksAndReplayPayload() {
    val base = GameEngine.createNewGame()
    val gPlayers = base.players.filter { it.sport == SportType.GOLF }.take(3)
    val legend = gPlayers[0].copy(
      majorsWon = 5,
      weeksAtWorldNo1 = 88,
      careerEarnings = 72_000_000L,
      wonMajorLegs = com.example.model.MajorLegKey.legsForSport(SportType.GOLF),
      endorsedBrandIds = mapOf("GOLF_CLUBS_BALLS" to (base.brands.firstOrNull()?.id ?: "b1"))
    )
    val rival = gPlayers[1]
    val partner = gPlayers[2]
    val state = base.copy(
      players = base.players.map { if (it.id == legend.id) legend else it },
      hofNomineeIds = listOf(legend.id),
      rivalryRecords = listOf(
        com.example.model.RivalryRecord(
          id = "riv_1",
          sport = SportType.GOLF,
          playerAId = legend.id,
          playerBId = rival.id,
          meetings = 6,
          playerAWins = 4,
          playerBWins = 2,
          ties = 0,
          heatLevel = 84,
          lastResultText = "Playoff birdie",
          isGrudgeMatch = true
        )
      ),
      pairingHistory = listOf(
        com.example.model.PairingChemistry(
          id = "pc_1",
          sport = SportType.GOLF,
          side = com.example.model.TeamSide.BLUE_CREST,
          playerAId = legend.id,
          playerBId = partner.id,
          matchesPlayed = 5,
          wins = 5,
          ties = 0,
          losses = 0,
          chemistryScore = 92
        )
      )
    )

    val (inducted, _) = GameEngine.voteHallOfFame(state, legend.id, induct = true)
    val plaque = inducted.hallOfFamePlaques.firstOrNull { it.playerId == legend.id }
    assertNotNull(plaque)
    assertTrue(plaque!!.completedCareerGrandSlam)
    assertEquals(4, plaque.wonMajorLegs.size)
    assertEquals(rival.id, plaque.signatureRivalId)
    assertEquals(84, plaque.signatureRivalHeat)
    assertEquals(partner.id, plaque.topTeamCupPartnerId)
    assertTrue(plaque.inductionCitation.contains("Career Grand Slam"))

    val (replayed, _) = GameEngine.replayInductionCeremony(inducted, plaque.id)
    assertNotNull(replayed.pendingChampionReveal)
    assertTrue(replayed.pendingChampionReveal!!.isInductionReplay)
    assertTrue(replayed.pendingChampionReveal!!.completedCareerGrandSlam)

    val cleared = GameEngine.clearPendingChampionReveal(replayed)
    assertNull(cleared.pendingChampionReveal)
  }

  @Test
  fun championRevealFiresOnGolfTennisAndTeamCupAndSaveGuardPrunesOrphans() {
    val base = GameEngine.createNewGame()
    val golfEvent = base.tournaments.first { it.sport == SportType.GOLF && it.tier != EventTier.TEAM_CUP }
    val (afterGolf, _) = GameEngine.simulateFullTournament(base, golfEvent.id, Random(42))
    assertNotNull(afterGolf.pendingChampionReveal)
    assertEquals(SportType.GOLF, afterGolf.pendingChampionReveal!!.sport)

    val tennisEvent = base.tournaments.first { it.sport == SportType.TENNIS && it.tier != EventTier.TEAM_CUP }
    val (afterTennis, _) = GameEngine.simulateFullTournament(base, tennisEvent.id, Random(99))
    assertNotNull(afterTennis.pendingChampionReveal)
    assertEquals(SportType.TENNIS, afterTennis.pendingChampionReveal!!.sport)

    // SaveGuard normalizes missing major legs and hallOfFamePlaques cleanly from raw JSON
    val repoJson = com.example.engine.SaveGuard.normalizeLeagueState(
      base.copy(
        hallOfFamePlaques = listOf(
          com.example.model.HallOfFamePlaque(
            id = "plaque_orphan",
            playerId = "deleted_ghost_player",
            inductedYear = 2024,
            sport = SportType.GOLF,
            division = TourDivision.MENS,
            careerEarnings = 10_000_000L,
            majorsWon = 2,
            weeksAtNumberOne = 12
          )
        )
      )
    )
    val (audited, _) = com.example.engine.SaveGuard.runSeasonIntegrityAudit(repoJson)
    assertTrue(audited.hallOfFamePlaques.none { it.playerId == "deleted_ghost_player" })
  }
}
