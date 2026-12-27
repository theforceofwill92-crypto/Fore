package com.example.engine

import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.Player
import com.example.model.SportType
import com.example.model.TennisBallSpec
import com.example.model.TennisFormat
import com.example.model.TennisMatch
import com.example.model.TennisSetScore
import com.example.model.TennisSetupSpec
import com.example.model.TennisSurface
import com.example.model.TourDivision
import com.example.model.Tournament
import com.example.model.Venue
import kotlin.math.roundToInt
import kotlin.random.Random

data class TennisSimOutput(
  val updatedTournament: Tournament,
  val updatedPlayers: List<Player>,
  val headline: String,
  val detail: String,
  val justCompletedCareerGrandSlam: Boolean = false
)

data class TennisMatchResult(
  val match: TennisMatch,
  val fatigueGainA: Int,
  val fatigueGainB: Int
)

object TennisEngine {

  /**
   * Seeds top 8 players by worldRank into a power-of-2 single-elimination bracket
   * (32-player draw when >= 32 eligible, 16-player when >= 16, or 8-player for single-division fields).
   */
  fun initializeTennisDraw(
    tournament: Tournament,
    allPlayers: List<Player>,
    venue: Venue,
    rng: Random = Random.Default
  ): Tournament {
    val isSlam = tournament.tier == EventTier.MAJOR_SLAM
    val eligibleStrict = allPlayers
      .filter {
        it.sport == SportType.TENNIS && !it.retired && it.suspendedWeeksRemaining == 0 &&
          !(isSlam && it.bannedFromMajors) &&
          !(!isSlam && it.onRivalTour) &&
          (tournament.division == TourDivision.COMBINED || it.division == tournament.division)
      }
      .sortedWith(compareBy<Player> { it.worldRank }.thenByDescending { it.overallRating })
    val eligible = if (eligibleStrict.size >= 8) eligibleStrict else allPlayers
      .filter {
        it.sport == SportType.TENNIS && !it.retired && !(isSlam && it.bannedFromMajors) &&
          (tournament.division == TourDivision.COMBINED || it.division == tournament.division)
      }
      .sortedWith(compareBy<Player> { it.worldRank }.thenByDescending { it.overallRating })

    val bracketSize = when {
      eligible.size >= 32 -> 32
      eligible.size >= 16 -> 16
      else -> 8
    }

    val seededTop = eligible.take(8)
    val unseededRest = eligible.drop(8).take(bracketSize - 8).shuffled(rng)
    val field = seededTop + unseededRest
    val seedMap = seededTop.mapIndexed { idx, p -> p.id to (idx + 1) }.toMap()

    val drawOrder = when (bracketSize) {
      32 -> listOf(
        0, 31, 15, 16, 7, 24, 8, 23, 3, 28, 12, 19, 4, 27, 11, 20,
        1, 30, 14, 17, 6, 25, 9, 22, 2, 29, 13, 18, 5, 26, 10, 21
      )
      16 -> listOf(0, 15, 7, 8, 3, 12, 4, 11, 1, 14, 6, 9, 2, 13, 5, 10)
      else -> listOf(0, 7, 3, 4, 1, 6, 2, 5)
    }

    val openingRoundLabel = roundLabelForSize(bracketSize)
    val orderedPlayers = drawOrder.mapNotNull { field.getOrNull(it) }

    val pendingMatches = mutableListOf<TennisMatch>()
    for (i in orderedPlayers.indices step 2) {
      val a = orderedPlayers[i]
      val b = orderedPlayers.getOrNull(i + 1) ?: break
      pendingMatches.add(
        TennisMatch(
          id = "${tournament.id}_${openingRoundLabel}_${i / 2}",
          roundLabel = openingRoundLabel,
          playerAId = a.id,
          playerAName = a.name,
          playerBId = b.id,
          playerBName = b.name,
          seedA = seedMap[a.id] ?: 0,
          seedB = seedMap[b.id] ?: 0,
          sets = emptyList(),
          winnerId = "",
          winnerName = "",
          acesA = 0, acesB = 0, winnersA = 0, winnersB = 0, unforcedA = 0, unforcedB = 0,
          durationMinutes = 0,
          isCompleted = false
        )
      )
    }

    return tournament.copy(
      status = EventStatus.ACTIVE,
      tennisSurface = venue.primarySurface ?: tournament.tennisSurface,
      tennisCurrentRoundLabel = openingRoundLabel,
      currentRound = 0,
      tennisMatches = pendingMatches
    )
  }

  /**
   * Simulates a single Tennis match point-by-point using serve, returnGame, forehand,
   * backhand, movement, fatigue, and venue surface rating (Clay/Grass/Hard).
   * Tracks tiebreaks (7-pt at 6-6, 10-pt deciding tiebreak option), aces, winners,
   * break points converted/opportunities, and match fatigue delta.
   */
  fun simulateTennisMatch(
    id: String,
    roundLabel: String,
    playerA: Player,
    playerB: Player,
    seedA: Int,
    seedB: Int,
    venue: Venue,
    isBestOfFive: Boolean,
    surfaceOverride: TennisSurface? = null,
    setupOverride: TennisSetupSpec? = null,
    rng: Random = Random.Default
  ): TennisMatchResult {
    val surface = surfaceOverride ?: venue.primarySurface ?: TennisSurface.HARD
    val setup = setupOverride ?: venue.defaultTennisSetup ?: TennisSetupSpec()
    val tA = playerA.tennisRatings
    val tB = playerB.tennisRatings

    val isFastSetup = setup.courtPaceIndex >= 44 || setup.ballSpec == TennisBallSpec.FAST_LOW_BOUNCE
    val isSlowSetup = setup.courtPaceIndex <= 32 || setup.ballSpec == TennisBallSpec.HEAVY_FUZZ

    val surfA = tA?.surfaceRating(surface) ?: 78
    val surfB = tB?.surfaceRating(surface) ?: 78

    val setupHoldAdj = when {
      isFastSetup && !isSlowSetup -> 0.035
      isSlowSetup && !isFastSetup -> -0.03
      else -> 0.0
    }
    val surfaceHoldBase = (when (surface) {
      TennisSurface.GRASS -> 0.80
      TennisSurface.HARD -> 0.74
      TennisSurface.CLAY -> 0.67
    } + setupHoldAdj).coerceIn(0.62, 0.85)

    val setupCoreAdjA = when {
      isFastSetup && !isSlowSetup -> ((tA?.serve ?: 78) * 0.08 + (tA?.grassRating ?: 78) * 0.08)
      isSlowSetup && !isFastSetup -> ((tA?.movement ?: 78) * 0.06 + (tA?.returnGame ?: 78) * 0.05 + (tA?.clayRating ?: 78) * 0.07)
      else -> 0.0
    }
    val setupCoreAdjB = when {
      isFastSetup && !isSlowSetup -> ((tB?.serve ?: 78) * 0.08 + (tB?.grassRating ?: 78) * 0.08)
      isSlowSetup && !isFastSetup -> ((tB?.movement ?: 78) * 0.06 + (tB?.returnGame ?: 78) * 0.05 + (tB?.clayRating ?: 78) * 0.07)
      else -> 0.0
    }

    val coreA = (tA?.forehand ?: 78) * 0.25 + (tA?.backhand ?: 78) * 0.22 + (tA?.movement ?: 78) * 0.23 + surfA * 0.30 + setupCoreAdjA
    val coreB = (tB?.forehand ?: 78) * 0.25 + (tB?.backhand ?: 78) * 0.22 + (tB?.movement ?: 78) * 0.23 + surfB * 0.30 + setupCoreAdjB
    val fatigueEdge = (playerB.fatigue - playerA.fatigue) * 0.0012
    val formEdge = (playerA.recentForm - playerB.recentForm) * 0.004

    // Service point-win probability mapped to game hold probability
    val servePtsA = (0.61 + (surfaceHoldBase - 0.74) * 0.45 + (((tA?.serve ?: 80) - (tB?.returnGame ?: 80)) / 320.0) + ((coreA - coreB) / 420.0) + fatigueEdge + formEdge)
      .coerceIn(0.49, 0.79)
    val servePtsB = (0.61 + (surfaceHoldBase - 0.74) * 0.45 + (((tB?.serve ?: 80) - (tA?.returnGame ?: 80)) / 320.0) + ((coreB - coreA) / 420.0) - fatigueEdge - formEdge)
      .coerceIn(0.49, 0.79)

    val holdA = serviceHoldProbability(servePtsA)
    val holdB = serviceHoldProbability(servePtsB)

    val targetSets = if (isBestOfFive) 3 else 2
    val sets = mutableListOf<TennisSetScore>()
    var setsWonA = 0
    var setsWonB = 0
    var bpOppA = 0
    var bpWonA = 0
    var bpOppB = 0
    var bpWonB = 0

    var setNum = 1
    while (setsWonA < targetSets && setsWonB < targetSets) {
      val isDecidingSet = (setsWonA == targetSets - 1 && setsWonB == targetSets - 1)
      val useSuperTiebreak = isDecidingSet && !isBestOfFive
      val (score, stats) = simulateSetWithBreaks(
        setNumber = setNum,
        holdA = holdA,
        holdB = holdB,
        powerDiff = coreA - coreB,
        superTiebreak = useSuperTiebreak,
        rng = rng
      )
      sets.add(score)
      bpOppA += stats.bpOppA
      bpWonA += stats.bpWonA
      bpOppB += stats.bpOppB
      bpWonB += stats.bpWonB
      if (score.gamesA > score.gamesB) setsWonA++ else setsWonB++
      setNum++
    }

    val totalGames = sets.sumOf { it.gamesA + it.gamesB }
    val setupAceAdj = when {
      isFastSetup && !isSlowSetup -> 0.11
      isSlowSetup && !isFastSetup -> -0.08
      else -> 0.0
    }
    val aceFactor = (when (surface) {
      TennisSurface.GRASS -> 0.50
      TennisSurface.HARD -> 0.36
      TennisSurface.CLAY -> 0.16
    } + setupAceAdj).coerceIn(0.08, 0.68)

    val acesA = ((totalGames * 0.5) * aceFactor * ((tA?.serve ?: 80) / 82.0) * (0.75 + rng.nextDouble() * 0.55)).roundToInt().coerceAtLeast(1)
    val acesB = ((totalGames * 0.5) * aceFactor * ((tB?.serve ?: 80) / 82.0) * (0.75 + rng.nextDouble() * 0.55)).roundToInt().coerceAtLeast(1)
    val winnersA = (totalGames * (0.9 + rng.nextDouble() * 0.5) * ((tA?.forehand ?: 80) / 82.0)).roundToInt()
    val winnersB = (totalGames * (0.9 + rng.nextDouble() * 0.5) * ((tB?.forehand ?: 80) / 82.0)).roundToInt()
    val unforcedA = (totalGames * (0.72 + rng.nextDouble() * 0.52) * (92.0 / (tA?.backhand ?: 80))).roundToInt()
    val unforcedB = (totalGames * (0.72 + rng.nextDouble() * 0.52) * (92.0 / (tB?.backhand ?: 80))).roundToInt()
    val minPerGame = when (surface) {
      TennisSurface.CLAY -> 4.9
      TennisSurface.HARD -> 4.2
      TennisSurface.GRASS -> 3.6
    }
    val duration = (totalGames * (minPerGame + rng.nextDouble() * 0.65)).roundToInt()
    val fatigueCost = ((duration / 28.0).roundToInt() + if (isBestOfFive) 2 else 0).coerceIn(3, 14)

    val winnerIsA = setsWonA > setsWonB
    val match = TennisMatch(
      id = id,
      roundLabel = roundLabel,
      playerAId = playerA.id,
      playerAName = playerA.name,
      playerBId = playerB.id,
      playerBName = playerB.name,
      seedA = seedA,
      seedB = seedB,
      sets = sets,
      winnerId = if (winnerIsA) playerA.id else playerB.id,
      winnerName = if (winnerIsA) playerA.name else playerB.name,
      acesA = acesA,
      acesB = acesB,
      winnersA = winnersA,
      winnersB = winnersB,
      unforcedA = unforcedA,
      unforcedB = unforcedB,
      breakPointsWonA = bpWonA,
      breakPointsOppA = bpOppA.coerceAtLeast(bpWonA),
      breakPointsWonB = bpWonB,
      breakPointsOppB = bpOppB.coerceAtLeast(bpWonB),
      durationMinutes = duration,
      isCompleted = true
    )
    return TennisMatchResult(match, fatigueCost, fatigueCost)
  }

  /**
   * Advances all uncompleted matches in the active round of the draw.
   * Schedules the next round automatically, or crowns champion & distributes purse/points after Final.
   */
  fun simulateTennisRound(
    tournament: Tournament,
    allPlayers: List<Player>,
    venue: Venue,
    rng: Random = Random.Default
  ): TennisSimOutput {
    val activeTourney = if (tournament.tennisMatches.isEmpty()) {
      initializeTennisDraw(tournament, allPlayers, venue, rng)
    } else tournament

    val playerById = allPlayers.associateBy { it.id }.toMutableMap()
    val isBestOf5 = activeTourney.tennisFormat == TennisFormat.BEST_OF_5
    val pending = activeTourney.tennisMatches.filter { !it.isCompleted }
    val completedEarlier = activeTourney.tennisMatches.filter { it.isCompleted }

    if (pending.isEmpty()) {
      val finalM = completedEarlier.lastOrNull()
      return TennisSimOutput(
        updatedTournament = activeTourney.copy(status = EventStatus.COMPLETE),
        updatedPlayers = allPlayers,
        headline = "${finalM?.winnerName ?: activeTourney.championName ?: "Champion"} wins ${activeTourney.name}",
        detail = "Draw complete at ${venue.name}."
      )
    }

    val currentRoundLabel = pending.first().roundLabel
    val playedNow = mutableListOf<TennisMatch>()
    val winners = mutableListOf<Triple<String, String, Int>>() // id, name, seed

    val tennisSetup = ClubSetupEngine.effectiveTennisSetup(activeTourney, venue)
    for (m in pending) {
      val pA = playerById[m.playerAId] ?: continue
      val pB = playerById[m.playerBId] ?: continue
      val result = simulateTennisMatch(
        id = m.id,
        roundLabel = m.roundLabel,
        playerA = pA,
        playerB = pB,
        seedA = m.seedA,
        seedB = m.seedB,
        venue = venue,
        isBestOfFive = isBestOf5,
        surfaceOverride = activeTourney.tennisSurface,
        setupOverride = tennisSetup,
        rng = rng
      )
      playedNow.add(result.match)
      playerById[pA.id] = pA.copy(
        fatigue = (pA.fatigue + result.fatigueGainA).coerceIn(0, 100),
        stamina = (pA.stamina - result.fatigueGainA).coerceIn(30, 100)
      )
      playerById[pB.id] = pB.copy(
        fatigue = (pB.fatigue + result.fatigueGainB).coerceIn(0, 100),
        stamina = (pB.stamina - result.fatigueGainB).coerceIn(30, 100)
      )
      val winSeed = if (result.match.winnerId == m.playerAId) m.seedA else m.seedB
      winners.add(Triple(result.match.winnerId, result.match.winnerName, winSeed))
    }

    val allCompleted = completedEarlier + playedNow

    // More rounds remaining?
    if (winners.size >= 2) {
      val nextLabel = roundLabelForSize(winners.size)
      val nextPending = mutableListOf<TennisMatch>()
      for (i in winners.indices step 2) {
        val a = winners[i]
        val b = winners.getOrNull(i + 1) ?: break
        nextPending.add(
          TennisMatch(
            id = "${activeTourney.id}_${nextLabel}_${i / 2}",
            roundLabel = nextLabel,
            playerAId = a.first, playerAName = a.second,
            playerBId = b.first, playerBName = b.second,
            seedA = a.third, seedB = b.third,
            sets = emptyList(), winnerId = "", winnerName = "",
            acesA = 0, acesB = 0, winnersA = 0, winnersB = 0, unforcedA = 0, unforcedB = 0,
            durationMinutes = 0, isCompleted = false
          )
        )
      }
      return TennisSimOutput(
        updatedTournament = activeTourney.copy(
          status = EventStatus.ACTIVE,
          currentRound = activeTourney.currentRound + 1,
          tennisCurrentRoundLabel = nextLabel,
          tennisMatches = allCompleted + nextPending
        ),
        updatedPlayers = allPlayers.map { playerById[it.id] ?: it },
        headline = "${activeTourney.name}: $currentRoundLabel complete",
        detail = "${winners.size} players advance to $nextLabel on ${activeTourney.tennisSurface.label}."
      )
    }

    // Final completed — crown champion & award purse + ranking points
    val finalMatch = playedNow.last()
    val championId = finalMatch.winnerId
    val championName = finalMatch.winnerName
    val runnerUpName = if (finalMatch.playerAId == championId) finalMatch.playerBName else finalMatch.playerAName

    val winsMap = mutableMapOf<String, Int>().withDefault { 0 }
    val participants = mutableSetOf<String>()
    allCompleted.forEach { m ->
      participants.add(m.playerAId)
      participants.add(m.playerBId)
      winsMap[m.winnerId] = winsMap.getValue(m.winnerId) + 1
    }

    var completedCareerSlamNow = false
    val updatedPlayers = allPlayers.map { orig ->
      val p = playerById[orig.id] ?: orig
      if (p.id !in participants) return@map p
      val wins = winsMap.getValue(p.id)
      val maxWins = winsMap.values.maxOrNull() ?: 3
      val ratio = when {
        p.id == championId -> 1.0
        wins == maxWins - 1 -> 0.60
        wins == maxWins - 2 -> 0.36
        wins >= 1 -> 0.18
        else -> 0.08
      }
      val purseShare = when {
        p.id == championId -> 0.24
        wins == maxWins - 1 -> 0.135
        wins == maxWins - 2 -> 0.075
        wins >= 1 -> 0.04
        else -> 0.02
      }
      val pts = (activeTourney.winnerPoints * ratio).roundToInt().coerceAtLeast(10)
      val earnings = (activeTourney.purse * purseShare).toLong()
      val isWin = p.id == championId
      val baseUpdated = p.copy(
        seasonPoints = p.seasonPoints + pts,
        seasonEarnings = p.seasonEarnings + earnings,
        careerEarnings = p.careerEarnings + earnings,
        seasonWins = p.seasonWins + if (isWin) 1 else 0,
        majorsWon = p.majorsWon + if (isWin && activeTourney.tier == EventTier.MAJOR_SLAM) 1 else 0,
        morale = (p.morale + if (isWin) 8 else if (wins >= 2) 3 else -2).coerceIn(20, 100),
        recentForm = (p.recentForm + if (isWin) 3 else if (wins >= 2) 1 else -1).coerceIn(-10, 10)
      )
      if (isWin && activeTourney.tier == EventTier.MAJOR_SLAM) {
        val legOut = LegacyShowcaseEngine.recordMajorLegWin(baseUpdated, activeTourney)
        if (legOut.completedCareerGrandSlamNow) completedCareerSlamNow = true
        legOut.updatedPlayer
      } else {
        baseUpdated
      }
    }

    val scoreSummary = finalMatch.sets.joinToString(" ") { it.formatted() }
    return TennisSimOutput(
      updatedTournament = activeTourney.copy(
        status = EventStatus.COMPLETE,
        currentRound = activeTourney.currentRound + 1,
        championId = championId,
        championName = championName,
        runnerUpName = runnerUpName,
        tennisCurrentRoundLabel = "COMPLETE",
        tennisMatches = allCompleted
      ),
      updatedPlayers = updatedPlayers,
      headline = "$championName triumphs at ${activeTourney.name} ($scoreSummary)",
      detail = "Beat $runnerUpName on ${activeTourney.tennisSurface.label} in ${finalMatch.durationMinutes} min (Aces ${finalMatch.acesA}-${finalMatch.acesB}).",
      justCompletedCareerGrandSlam = completedCareerSlamNow
    )
  }

  /**
   * Simulates the entire Tennis tournament from current round through the Final.
   */
  fun simulate(
    tournament: Tournament,
    allPlayers: List<Player>,
    venue: Venue,
    rng: Random = Random.Default
  ): TennisSimOutput {
    var currentT = if (tournament.tennisMatches.isEmpty()) {
      initializeTennisDraw(tournament, allPlayers, venue, rng)
    } else tournament
    var currentPlayers = allPlayers
    var lastOut: TennisSimOutput? = null

    repeat(6) {
      if (currentT.status == EventStatus.COMPLETE) return@repeat
      val out = simulateTennisRound(currentT, currentPlayers, venue, rng)
      currentT = out.updatedTournament
      currentPlayers = out.updatedPlayers
      lastOut = out
    }
    return lastOut ?: simulateTennisRound(currentT, currentPlayers, venue, rng)
  }

  private fun roundLabelForSize(playersRemaining: Int): String = when {
    playersRemaining >= 32 -> "R32"
    playersRemaining >= 16 -> "R16"
    playersRemaining >= 8 -> "QF"
    playersRemaining >= 4 -> "SF"
    else -> "FINAL"
  }

  /**
   * Converts single service point-win probability `p` into exact mathematical probability
   * of holding a standard tennis service game (first to 4, win by 2).
   */
  private fun serviceHoldProbability(p: Double): Double {
    val q = 1.0 - p
    val p4 = p * p * p * p
    val deuce = 20.0 * p * p * p * q * q * q
    val winFromDeuce = (p * p) / (p * p + q * q)
    val hold = p4 + 4.0 * p4 * q + 10.0 * p4 * q * q + deuce * winFromDeuce
    return hold.coerceIn(0.45, 0.94)
  }

  private data class SetBreakStats(val bpOppA: Int, val bpWonA: Int, val bpOppB: Int, val bpWonB: Int)

  private fun simulateSetWithBreaks(
    setNumber: Int,
    holdA: Double,
    holdB: Double,
    powerDiff: Double,
    superTiebreak: Boolean,
    rng: Random
  ): Pair<TennisSetScore, SetBreakStats> {
    var gamesA = 0
    var gamesB = 0
    var aServes = setNumber % 2 == 1
    var bpOppA = 0; var bpWonA = 0
    var bpOppB = 0; var bpWonB = 0

    while (true) {
      val serverHolds = rng.nextDouble() < (if (aServes) holdA else holdB)
      if (aServes) {
        if (serverHolds) {
          gamesA++
          if (rng.nextDouble() < 0.28) bpOppB++ // saved break point
        } else {
          gamesB++
          val extra = if (rng.nextDouble() < 0.35) 1 else 0
          bpOppB += 1 + extra
          bpWonB++
        }
      } else {
        if (serverHolds) {
          gamesB++
          if (rng.nextDouble() < 0.28) bpOppA++ // saved break point
        } else {
          gamesA++
          val extra = if (rng.nextDouble() < 0.35) 1 else 0
          bpOppA += 1 + extra
          bpWonA++
        }
      }
      aServes = !aServes

      if ((gamesA >= 6 || gamesB >= 6) && kotlin.math.abs(gamesA - gamesB) >= 2) {
        return TennisSetScore(setNumber, gamesA, gamesB) to SetBreakStats(bpOppA, bpWonA, bpOppB, bpWonB)
      }

      if (gamesA == 6 && gamesB == 6) {
        val target = if (superTiebreak) 10 else 7
        val (tbA, tbB) = simulateTiebreak(target, powerDiff, rng)
        val setScore = if (tbA > tbB) TennisSetScore(setNumber, 7, 6, tbA, tbB)
        else TennisSetScore(setNumber, 6, 7, tbA, tbB)
        return setScore to SetBreakStats(bpOppA, bpWonA, bpOppB, bpWonB)
      }
    }
  }

  private fun simulateTiebreak(targetPts: Int, powerDiff: Double, rng: Random): Pair<Int, Int> {
    var ptsA = 0
    var ptsB = 0
    val probA = (0.50 + (powerDiff / 95.0)).coerceIn(0.32, 0.68)
    while (true) {
      if (rng.nextDouble() < probA) ptsA++ else ptsB++
      if ((ptsA >= targetPts || ptsB >= targetPts) && kotlin.math.abs(ptsA - ptsB) >= 2) {
        return ptsA to ptsB
      }
    }
  }
}
