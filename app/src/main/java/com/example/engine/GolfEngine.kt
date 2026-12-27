package com.example.engine

import com.example.model.EventStatus
import com.example.model.GolfFirmness
import com.example.model.GolfFormat
import com.example.model.GolfMatchPlayBout
import com.example.model.GolfPlayerResult
import com.example.model.GolfRoundScore
import com.example.model.GolfSetupSpec
import com.example.model.Player
import com.example.model.SportType
import com.example.model.TourDivision
import com.example.model.Tournament
import com.example.model.Venue
import com.example.model.VenueStyle
import kotlin.math.roundToInt
import kotlin.random.Random

data class GolfSimOutput(
  val updatedTournament: Tournament,
  val updatedPlayers: List<Player>,
  val headline: String,
  val detail: String,
  val justCompletedCareerGrandSlam: Boolean = false
)

object GolfEngine {

  private val strokePayoutShares = listOf(
    0.18, 0.109, 0.069, 0.049, 0.041, 0.036, 0.032, 0.029, 0.027, 0.025,
    0.023, 0.021, 0.019, 0.017, 0.015, 0.014, 0.013, 0.012, 0.011, 0.010,
    0.009, 0.0085, 0.008, 0.0075
  )

  fun projectedPurseForPosition(purse: Long, position: Int): Long {
    if (position <= 0) return 0L
    val share = strokePayoutShares.getOrElse(position - 1) { 0.007 }
    return (purse * share).toLong()
  }

  private val strokeBasePoints = listOf(
    500, 300, 190, 135, 110, 100, 90, 85, 80, 75,
    70, 65, 60, 55, 50, 45, 40, 35, 32, 29, 26, 23, 20, 18
  )

  private val weatherProfiles = listOf(
    "Calm & Crisp" to -0.02,
    "Gentle Breeze" to 0.0,
    "Warm Sunshine" to -0.015,
    "Coastal Gusts" to 0.05,
    "Firm Links Wind" to 0.075,
    "Overcast & Soft" to -0.01
  )

  /**
   * Initializes eligible field based on tournament division, sets course par (70, 71, or 72),
   * generates matching 18-hole par card, and locks weather difficulty modifier.
   */
  fun initializeGolfTournament(
    tournament: Tournament,
    allPlayers: List<Player>,
    venue: Venue,
    rng: Random = Random.Default
  ): Tournament {
    val field = eligibleField(tournament, allPlayers)
    val par = venue.par.coerceIn(70, 72)
    val pars = buildParCard(par, venue.surfaceOrStyle, rng)
    val (weatherName, weatherMod) = when (venue.surfaceOrStyle) {
      VenueStyle.LINKS -> weatherProfiles.drop(3).random(rng)
      VenueStyle.DESERT -> weatherProfiles.take(3).random(rng)
      else -> weatherProfiles.random(rng)
    }

    val seededBoard = field.mapIndexed { idx, p ->
      GolfPlayerResult(
        playerId = p.id,
        playerName = p.name,
        countryCode = p.countryCode,
        rounds = emptyList(),
        totalStrokes = 0,
        toPar = 0,
        madeCut = true,
        position = idx + 1,
        birdies = 0,
        eagles = 0,
        pars = 0,
        bogeys = 0,
        doubleBogeys = 0,
        earnings = 0L,
        pointsAwarded = 0
      )
    }

    return tournament.copy(
      status = EventStatus.ACTIVE,
      coursePar = par,
      holePars = pars,
      weatherLabel = weatherName,
      weatherModifier = weatherMod,
      currentRound = 0,
      playoffSummary = "",
      golfLeaderboard = seededBoard
    )
  }

  /**
   * Simulates a single 18-hole round (1..4) for all active golfers.
   * - Round 2 enforces the 36-hole cut (top 50% rounded up + ties).
   * - Round 4 activates clutch boost for contenders within 3 strokes of the lead,
   *   resolves sudden-death playoff holes if tied for 1st, distributes purse & points.
   */
  fun simulateGolfRound(
    tournament: Tournament,
    allPlayers: List<Player>,
    venue: Venue,
    roundNumber: Int,
    rng: Random = Random.Default,
    golfBallRollback: Boolean = false
  ): GolfSimOutput {
    val initialized = if (tournament.golfLeaderboard.isEmpty() || tournament.holePars.size != 18) {
      initializeGolfTournament(tournament, allPlayers, venue, rng)
    } else {
      tournament
    }

    val playerById = allPlayers.associateBy { it.id }
    val pars = initialized.holePars
    val parTotal = pars.sum()
    val leadStrokesBeforeRound = initialized.golfLeaderboard
      .filter { it.madeCut && it.rounds.isNotEmpty() }
      .minOfOrNull { it.totalStrokes }

    val golfSetup = ClubSetupEngine.effectiveGolfSetup(initialized, venue)

    val updatedRows = initialized.golfLeaderboard.map { row ->
      if (!row.madeCut) return@map row
      val player = playerById[row.playerId] ?: return@map row
      val strokesBehind = leadStrokesBeforeRound?.let { row.totalStrokes - it } ?: 99
      val inContentionR4 = roundNumber == 4 && strokesBehind <= 3
      val round = simulate18Holes(
        player = player,
        pars = pars,
        roundNumber = roundNumber,
        venue = venue,
        weatherModifier = initialized.weatherModifier,
        inContentionR4 = inContentionR4,
        setup = golfSetup,
        golfBallRollback = golfBallRollback,
        rng = rng
      )

      val newRounds = row.rounds + round
      var eagles = 0
      var birdies = 0
      var parCount = 0
      var bogeys = 0
      var doubles = 0
      newRounds.forEach { rd ->
        rd.holes.forEachIndexed { idx, s ->
          val diff = s - pars[idx]
          when {
            diff <= -2 -> eagles++
            diff == -1 -> birdies++
            diff == 0 -> parCount++
            diff == 1 -> bogeys++
            else -> doubles++
          }
        }
      }
      val total = newRounds.sumOf { it.totalStrokes }
      row.copy(
        rounds = newRounds,
        totalStrokes = total,
        toPar = total - (parTotal * newRounds.size),
        eagles = eagles,
        birdies = birdies,
        pars = parCount,
        bogeys = bogeys,
        doubleBogeys = doubles
      )
    }

    // Apply 36-hole cut after Round 2: top 50% (rounded up) + ties advance
    val postCutRows = if (roundNumber == 2 && initialized.enableCut && updatedRows.size > 4) {
      val sortedAfter2 = updatedRows.sortedBy { it.totalStrokes }
      val cutIndex = ((sortedAfter2.size + 1) / 2) - 1
      val cutScore = sortedAfter2[cutIndex.coerceIn(0, sortedAfter2.lastIndex)].totalStrokes
      sortedAfter2.map { row ->
        row.copy(madeCut = row.totalStrokes <= cutScore)
      }
    } else {
      updatedRows
    }

    val ordered = postCutRows.sortedWith(
      compareByDescending<GolfPlayerResult> { it.madeCut }
        .thenBy { it.totalStrokes }
        .thenByDescending { it.birdies }
    ).mapIndexed { idx, row -> row.copy(position = idx + 1) }

    if (roundNumber < 4) {
      val leader = ordered.first()
      val cutNote = if (roundNumber == 2 && initialized.enableCut) {
        val cutCount = ordered.count { !it.madeCut }
        " Cut line enforced: $cutCount missed the weekend."
      } else ""
      return GolfSimOutput(
        updatedTournament = initialized.copy(
          status = EventStatus.ACTIVE,
          currentRound = roundNumber,
          golfLeaderboard = ordered
        ),
        updatedPlayers = allPlayers,
        headline = "${initialized.name} — Round $roundNumber Leader: ${leader.playerName} (${formatToPar(leader.toPar)})",
        detail = "${initialized.weatherLabel} at ${venue.name}.$cutNote"
      )
    }

    // Final Round: resolve sudden-death playoff if tied for 1st
    val topScore = ordered.first().totalStrokes
    val tiedLeaders = ordered.filter { it.madeCut && it.totalStrokes == topScore }
    var playoffSummary = ""
    var winnerId = ordered.first().playerId
    var playoffHolesCount = 0

    if (tiedLeaders.size > 1) {
      val (champ, holesPlayed) = resolveSuddenDeathPlayoff(
        contenders = tiedLeaders.mapNotNull { playerById[it.playerId] },
        venue = venue,
        rng = rng
      )
      winnerId = champ.id
      playoffHolesCount = holesPlayed
      playoffSummary = "${champ.name} won sudden-death playoff on hole $holesPlayed (${tiedLeaders.size}-way tie)"
    }

    val reordered = ordered.sortedWith(
      compareByDescending<GolfPlayerResult> { it.madeCut }
        .thenBy { if (it.playerId == winnerId) -1 else 0 }
        .thenBy { it.totalStrokes }
    )

    val winnerPtsBase = initialized.winnerPoints
    val finalLeaderboard = reordered.mapIndexed { idx, res ->
      val position = idx + 1
      val earnings = if (res.madeCut) {
        val share = strokePayoutShares.getOrElse(idx) { 0.007 }
        (initialized.purse * share).toLong()
      } else 0L
      val pts = if (res.madeCut) {
        val ratio = strokeBasePoints.getOrElse(idx) { 14 } / 500.0
        (winnerPtsBase * ratio).roundToInt().coerceAtLeast(10)
      } else 0
      res.copy(
        position = position,
        earnings = earnings,
        pointsAwarded = pts,
        playoffHoles = if (res.playerId == winnerId) playoffHolesCount else 0
      )
    }

    val champion = finalLeaderboard.first()
    val runnerUp = finalLeaderboard.getOrNull(1)
    val cutCount = finalLeaderboard.count { !it.madeCut }
    val resById = finalLeaderboard.associateBy { it.playerId }

    var completedCareerSlamNow = false
    val updatedPlayers = allPlayers.map { player ->
      val res = resById[player.id] ?: return@map player
      val isWin = res.position == 1
      val fatigueGain = if (res.madeCut) 9 else 4
      val moraleDelta = when {
        isWin -> 8
        res.position <= 5 -> 3
        !res.madeCut -> -4
        else -> 0
      }
      val baseUpdated = player.copy(
        seasonPoints = player.seasonPoints + res.pointsAwarded,
        seasonEarnings = player.seasonEarnings + res.earnings,
        careerEarnings = player.careerEarnings + res.earnings,
        seasonWins = player.seasonWins + if (isWin) 1 else 0,
        majorsWon = player.majorsWon + if (isWin && initialized.tier == com.example.model.EventTier.MAJOR_SLAM) 1 else 0,
        morale = (player.morale + moraleDelta).coerceIn(20, 100),
        stamina = (player.stamina - fatigueGain).coerceIn(30, 100),
        fatigue = (player.fatigue + fatigueGain).coerceIn(0, 100),
        recentForm = (player.recentForm + if (res.position <= 3) 2 else if (!res.madeCut) -2 else 0).coerceIn(-10, 10)
      )
      if (isWin && initialized.tier == com.example.model.EventTier.MAJOR_SLAM) {
        val legOut = LegacyShowcaseEngine.recordMajorLegWin(baseUpdated, initialized)
        if (legOut.completedCareerGrandSlamNow) completedCareerSlamNow = true
        legOut.updatedPlayer
      } else {
        baseUpdated
      }
    }

    val parLabel = formatToPar(champion.toPar)
    val cutNote = if (initialized.enableCut) "$cutCount missed 36-hole cut." else "No-cut signature field."
    val playoffSuffix = if (playoffHolesCount > 0) " in $playoffHolesCount-hole playoff" else ""

    return GolfSimOutput(
      updatedTournament = initialized.copy(
        status = EventStatus.COMPLETE,
        currentRound = 4,
        championId = champion.playerId,
        championName = champion.playerName,
        runnerUpName = runnerUp?.playerName,
        playoffSummary = playoffSummary,
        golfLeaderboard = finalLeaderboard
      ),
      updatedPlayers = updatedPlayers,
      headline = "${champion.playerName} captures ${initialized.name} at $parLabel$playoffSuffix",
      detail = "Shot ${champion.totalStrokes} (${initialized.weatherLabel}) ahead of ${runnerUp?.playerName ?: "the field"}. $cutNote",
      justCompletedCareerGrandSlam = completedCareerSlamNow
    )
  }

  /**
   * Simulates an entire Golf tournament (Stroke Play rounds 1..4 OR Match-Play bracket).
   */
  fun simulate(
    tournament: Tournament,
    allPlayers: List<Player>,
    venue: Venue,
    rng: Random = Random.Default,
    golfBallRollback: Boolean = false
  ): GolfSimOutput {
    if (tournament.golfFormat == GolfFormat.MATCH_PLAY) {
      return simulateMatchPlay(tournament, allPlayers, eligibleField(tournament, allPlayers), venue, rng)
    }
    var currentTourney = if (tournament.currentRound in 1..3 && tournament.golfLeaderboard.isNotEmpty()) {
      tournament
    } else {
      initializeGolfTournament(tournament, allPlayers, venue, rng)
    }
    val startRound = (currentTourney.currentRound + 1).coerceIn(1, 4)
    var lastOut: GolfSimOutput? = null
    for (r in startRound..4) {
      lastOut = simulateGolfRound(currentTourney, allPlayers, venue, r, rng, golfBallRollback)
      currentTourney = lastOut.updatedTournament
    }
    return lastOut ?: simulateGolfRound(currentTourney, allPlayers, venue, 4, rng, golfBallRollback)
  }

  private fun eligibleField(tournament: Tournament, allPlayers: List<Player>): List<Player> {
    val isMajor = tournament.tier == com.example.model.EventTier.MAJOR_SLAM
    val eligible = allPlayers.filter {
      it.sport == SportType.GOLF && !it.retired && it.suspendedWeeksRemaining == 0 &&
        !(isMajor && it.bannedFromMajors) &&
        !(!isMajor && it.onRivalTour) &&
        (tournament.division == TourDivision.COMBINED || it.division == tournament.division)
    }
    return eligible.ifEmpty {
      allPlayers.filter {
        it.sport == SportType.GOLF && !it.retired && !(isMajor && it.bannedFromMajors) &&
          (tournament.division == TourDivision.COMBINED || it.division == tournament.division)
      }
    }
  }

  private fun buildParCard(par: Int, style: VenueStyle, rng: Random): List<Int> {
    val par3Count = if (par == 70) 5 else 4
    val par5Count = when (par) {
      70 -> 3
      71 -> 3
      else -> 4
    }
    val par4Count = 18 - par3Count - par5Count
    val pool = MutableList(par3Count) { 3 } + MutableList(par5Count) { 5 } + MutableList(par4Count) { 4 }
    val card = pool.shuffled(rng).toMutableList()
    // Ensure hole 18 is dramatic par 4 or 5 for Parkland/Desert
    if (style != VenueStyle.LINKS && card[17] == 3) {
      val swapIdx = card.indexOfFirst { it >= 4 }
      if (swapIdx >= 0) {
        val tmp = card[17]
        card[17] = card[swapIdx]
        card[swapIdx] = tmp
      }
    }
    return card
  }

  private fun simulate18Holes(
    player: Player,
    pars: List<Int>,
    roundNumber: Int,
    venue: Venue,
    weatherModifier: Double,
    inContentionR4: Boolean,
    setup: GolfSetupSpec = GolfSetupSpec(),
    golfBallRollback: Boolean = false,
    rng: Random
  ): GolfRoundScore {
    val g = player.golfRatings ?: return GolfRoundScore(roundNumber, pars, pars.sum(), 0)

    // Golf Ball Rollback trims driving distance impact by 8% and elevates approach & short game
    val effDistance = if (golfBallRollback) g.drivingDistance * 0.92 else g.drivingDistance.toDouble()
    val effApproach = if (golfBallRollback) (g.approach * 1.09).coerceAtMost(99.0) else g.approach.toDouble()
    val effShortGame = if (golfBallRollback) (g.shortGame * 1.09).coerceAtMost(99.0) else g.shortGame.toDouble()

    // Style-specific skill weighting
    val baseStyleScore = when (venue.surfaceOrStyle) {
      VenueStyle.LINKS -> g.drivingAccuracy * 0.24 + effShortGame * 0.26 + g.putting * 0.22 + effApproach * 0.16 + effDistance * 0.04 + g.clutch * 0.08
      VenueStyle.DESERT -> effDistance * 0.28 + effApproach * 0.24 + g.putting * 0.22 + effShortGame * 0.12 + g.drivingAccuracy * 0.08 + g.clutch * 0.06
      else -> effApproach * 0.26 + effDistance * 0.16 + g.drivingAccuracy * 0.16 + effShortGame * 0.14 + g.putting * 0.18 + g.clutch * 0.10
    }

    // Course setup tuning hooks (Stimpmeter / Firmness / Rough depth)
    val isLightning = setup.stimpmeter >= 13.5 || setup.firmness == GolfFirmness.BAKED
    val isThickRough = setup.roughInches >= 3.5
    val isSoftReceptive = setup.stimpmeter <= 11.5 && setup.firmness == GolfFirmness.SOFT
    val setupSkillDelta = buildDoubleSum(
      if (isLightning) ((g.putting - 76) * 0.11 + (g.shortGame - 76) * 0.09) else 0.0,
      if (isThickRough) ((g.drivingAccuracy - 76) * 0.13 - (g.drivingDistance - 78) * 0.05) else 0.0,
      if (isSoftReceptive) ((g.drivingDistance - 76) * 0.07) else 0.0
    )
    val styleScore = baseStyleScore + setupSkillDelta
    val setupDifficulty = (if (isLightning) 0.022 else 0.0) +
      (if (isThickRough) 0.018 else 0.0) +
      (if (isSoftReceptive) -0.015 else 0.0)
    val missedGreenPenalty = if (isLightning && g.shortGame < 78) {
      ((78 - g.shortGame) * 0.0022).coerceAtLeast(0.0)
    } else 0.0

    val skillNorm = ((styleScore - 74.0) / 22.0).coerceIn(-0.45, 1.05)
    val fatiguePenalty = (player.fatigue / 100.0) * 0.045
    val moraleBoost = (player.morale - 70.0) / 240.0
    val formBoost = player.recentForm * 0.012
    val clutchBoost = if (inContentionR4) ((g.clutch - 72.0) / 140.0) else 0.0
    val turfBoost = (venue.turfLevel - 3) * 0.012

    val holes = pars.map { par ->
      val eagleChance = (if (par == 5) 0.022 + skillNorm * 0.022 + (g.drivingDistance - 80) * 0.0008 else 0.003)
        .coerceIn(0.002, 0.065)
      val birdieChance = (0.165 + skillNorm * 0.135 + moraleBoost + formBoost + clutchBoost + turfBoost - fatiguePenalty - (weatherModifier + setupDifficulty) * 0.65)
        .coerceIn(0.04, 0.42)
      val bogeyChance = (0.205 - skillNorm * 0.095 - moraleBoost * 0.6 - clutchBoost * 0.7 + fatiguePenalty + (weatherModifier + setupDifficulty) * 0.9 + missedGreenPenalty)
        .coerceIn(0.05, 0.42)
      val doubleChance = (0.025 - skillNorm * 0.011 + (weatherModifier + setupDifficulty) * 0.2 + fatiguePenalty * 0.3 + missedGreenPenalty * 0.35)
        .coerceIn(0.005, 0.08)

      val roll = rng.nextDouble()
      val delta = when {
        roll < eagleChance -> -2
        roll < eagleChance + birdieChance -> -1
        roll < eagleChance + birdieChance + bogeyChance -> 1
        roll < eagleChance + birdieChance + bogeyChance + doubleChance -> 2
        else -> 0
      }
      (par + delta).coerceAtLeast(1)
    }

    val total = holes.sum()
    return GolfRoundScore(
      roundNumber = roundNumber,
      holes = holes,
      totalStrokes = total,
      toPar = total - pars.sum()
    )
  }

  private fun resolveSuddenDeathPlayoff(
    contenders: List<Player>,
    venue: Venue,
    rng: Random
  ): Pair<Player, Int> {
    var active = contenders
    var hole = 0
    while (active.size > 1 && hole < 8) {
      hole++
      val scored = active.map { p ->
        val clutch = p.golfRatings?.clutch ?: 80
        val putting = p.golfRatings?.putting ?: 80
        val chanceBirdie = (0.22 + (clutch + putting - 160) * 0.004 - (if (venue.surfaceOrStyle == VenueStyle.LINKS) 0.03 else 0.0)).coerceIn(0.10, 0.48)
        val chanceBogey = (0.14 - (clutch - 80) * 0.003).coerceIn(0.04, 0.26)
        val roll = rng.nextDouble()
        val delta = when {
          roll < chanceBirdie -> -1
          roll < chanceBirdie + chanceBogey -> 1
          else -> 0
        }
        p to delta
      }
      val best = scored.minOf { it.second }
      active = scored.filter { it.second == best }.map { it.first }
    }
    val winner = if (active.size == 1) active.first() else active.maxByOrNull { (it.golfRatings?.clutch ?: 80) + rng.nextInt(10) } ?: contenders.first()
    return winner to hole.coerceAtLeast(1)
  }

  private fun simulateMatchPlay(
    tournament: Tournament,
    allPlayers: List<Player>,
    field: List<Player>,
    venue: Venue,
    rng: Random
  ): GolfSimOutput {
    val bracketSize = if (field.size >= 16) 16 else 8
    val seeds = field.sortedWith(
      compareBy<Player> { it.worldRank }.thenByDescending { it.overallRating }
    ).take(bracketSize)

    val seedOrder = if (bracketSize == 16) {
      listOf(0, 15, 7, 8, 3, 12, 4, 11, 1, 14, 6, 9, 2, 13, 5, 10)
    } else {
      listOf(0, 7, 3, 4, 1, 6, 2, 5)
    }
    var currentRound = seedOrder.mapNotNull { seeds.getOrNull(it) }
    val roundsLabels = if (bracketSize == 16) listOf("R16", "QF", "SF", "FINAL") else listOf("QF", "SF", "FINAL")
    val bouts = mutableListOf<GolfMatchPlayBout>()
    val winsCount = mutableMapOf<String, Int>().withDefault { 0 }
    val eliminatedAt = mutableMapOf<String, String>()

    for (label in roundsLabels) {
      if (currentRound.size < 2) break
      val nextRound = mutableListOf<Player>()
      for (i in currentRound.indices step 2) {
        val a = currentRound[i]
        val b = currentRound[i + 1]
        val (winner, margin) = simulateMatchBout(a, b, venue, rng)
        val loser = if (winner.id == a.id) b else a
        winsCount[winner.id] = winsCount.getValue(winner.id) + 1
        eliminatedAt[loser.id] = label
        bouts.add(
          GolfMatchPlayBout(label, a.id, a.name, b.id, b.name, winner.id, margin)
        )
        nextRound.add(winner)
      }
      currentRound = nextRound
    }

    val champion = currentRound.first()
    val finalBout = bouts.lastOrNull()
    val runnerUpName = if (finalBout?.playerAId == champion.id) finalBout.playerBName else finalBout?.playerAName

    val leaderboard = seeds.map { p ->
      val wins = winsCount.getValue(p.id)
      val roundOut = if (p.id == champion.id) "CHAMPION" else eliminatedAt[p.id] ?: "R16"
      val pos = when (wins) {
        4 -> 1; 3 -> 2; 2 -> 3; 1 -> 5; else -> 9
      }
      val share = when (wins) {
        4 -> 0.22; 3 -> 0.13; 2 -> 0.08; 1 -> 0.045; else -> 0.025
      }
      val pts = when (wins) {
        4 -> tournament.winnerPoints
        3 -> (tournament.winnerPoints * 0.62).roundToInt()
        2 -> (tournament.winnerPoints * 0.37).roundToInt()
        1 -> (tournament.winnerPoints * 0.20).roundToInt()
        else -> (tournament.winnerPoints * 0.10).roundToInt()
      }
      GolfPlayerResult(
        playerId = p.id, playerName = p.name, countryCode = p.countryCode,
        rounds = emptyList(), totalStrokes = 0, toPar = 0, madeCut = true,
        position = pos, birdies = 0, eagles = 0, pars = 0, bogeys = 0, doubleBogeys = 0,
        earnings = (tournament.purse * share).toLong(), pointsAwarded = pts,
        matchPlayWins = wins, eliminatedRound = roundOut
      )
    }.sortedWith(compareBy<GolfPlayerResult> { it.position }.thenByDescending { it.matchPlayWins })

    val resById = leaderboard.associateBy { it.playerId }
    var completedCareerSlamNow = false
    val updatedPlayers = allPlayers.map { player ->
      val res = resById[player.id] ?: return@map player
      val isWin = res.playerId == champion.id
      val fGain = 3 + res.matchPlayWins * 2
      val baseUpdated = player.copy(
        seasonPoints = player.seasonPoints + res.pointsAwarded,
        seasonEarnings = player.seasonEarnings + res.earnings,
        careerEarnings = player.careerEarnings + res.earnings,
        seasonWins = player.seasonWins + if (isWin) 1 else 0,
        majorsWon = player.majorsWon + if (isWin && tournament.tier == com.example.model.EventTier.MAJOR_SLAM) 1 else 0,
        morale = (player.morale + if (isWin) 7 else if (res.matchPlayWins >= 2) 3 else -1).coerceIn(20, 100),
        stamina = (player.stamina - fGain).coerceIn(30, 100),
        fatigue = (player.fatigue + fGain).coerceIn(0, 100),
        recentForm = (player.recentForm + if (isWin) 3 else if (res.matchPlayWins >= 2) 1 else 0).coerceIn(-10, 10)
      )
      if (isWin && tournament.tier == com.example.model.EventTier.MAJOR_SLAM) {
        val legOut = LegacyShowcaseEngine.recordMajorLegWin(baseUpdated, tournament)
        if (legOut.completedCareerGrandSlamNow) completedCareerSlamNow = true
        legOut.updatedPlayer
      } else {
        baseUpdated
      }
    }

    return GolfSimOutput(
      updatedTournament = tournament.copy(
        status = EventStatus.COMPLETE,
        currentRound = 4,
        championId = champion.id,
        championName = champion.name,
        runnerUpName = runnerUpName,
        golfLeaderboard = leaderboard,
        golfMatchPlayBouts = bouts
      ),
      updatedPlayers = updatedPlayers,
      headline = "${champion.name} wins ${tournament.name} (${finalBout?.resultLabel ?: "1UP"})",
      detail = "Outlasted ${runnerUpName ?: "a loaded bracket"} in match play at ${venue.name}.",
      justCompletedCareerGrandSlam = completedCareerSlamNow
    )
  }

  private fun simulateMatchBout(a: Player, b: Player, venue: Venue, rng: Random): Pair<Player, String> {
    val ga = a.golfRatings
    val gb = b.golfRatings
    val ratingA = (ga?.overall ?: 75) + a.recentForm * 0.8 + (a.morale - 70) * 0.08 + (ga?.clutch ?: 78) * 0.14 - a.fatigue * 0.08
    val ratingB = (gb?.overall ?: 75) + b.recentForm * 0.8 + (b.morale - 70) * 0.08 + (gb?.clutch ?: 78) * 0.14 - b.fatigue * 0.08
    val holeEdgeA = ((ratingA - ratingB) / 40.0).coerceIn(-0.18, 0.18)

    var holesUpA = 0
    for (hole in 1..18) {
      val roll = rng.nextDouble()
      val winAProb = (0.34 + holeEdgeA).coerceIn(0.14, 0.54)
      val winBProb = (0.34 - holeEdgeA).coerceIn(0.14, 0.54)
      when {
        roll < winAProb -> holesUpA++
        roll < winAProb + winBProb -> holesUpA--
      }
      val holesLeft = 18 - hole
      if (kotlin.math.abs(holesUpA) > holesLeft) {
        val winner = if (holesUpA > 0) a else b
        val lead = kotlin.math.abs(holesUpA)
        return winner to if (holesLeft == 0) "${lead}UP" else "$lead&$holesLeft"
      }
    }
    val winner = if (rng.nextDouble() < (0.5 + holeEdgeA * 1.4).coerceIn(0.25, 0.75)) a else b
    return winner to "${19 + rng.nextInt(0, 3)}th"
  }

  private fun buildDoubleSum(a: Double, b: Double, c: Double): Double = a + b + c

  fun formatToPar(toPar: Int): String = when {
    toPar == 0 -> "E"
    toPar > 0 -> "+$toPar"
    else -> "$toPar"
  }
}
