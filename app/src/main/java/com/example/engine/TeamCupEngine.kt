package com.example.engine

import com.example.model.EventStatus
import com.example.model.GameState
import com.example.model.PairingChemistry
import com.example.model.Player
import com.example.model.RivalryRecord
import com.example.model.SportType
import com.example.model.TeamCupMatch
import com.example.model.TeamCupPlayerCareer
import com.example.model.TeamCupSessionFormat
import com.example.model.TeamCupState
import com.example.model.TeamCupUndefeatedDuo
import com.example.model.TeamSide
import com.example.model.TennisSurface
import com.example.model.TourDivision
import com.example.model.Tournament
import com.example.model.Venue
import kotlin.math.abs
import kotlin.random.Random

/**
 * Ryder Cup (Golf, 16 pts total, 8.5 to win) and Laver Cup (Tennis, 24 pts total, 13 to win)
 * international Team Cup engine with persistent pairing chemistry and grudge-match rivalries.
 */
object TeamCupEngine {

  data class TeamCupDayOutput(
    val updatedTeamCup: TeamCupState,
    val updatedPlayers: List<Player>,
    val updatedPairingHistory: List<PairingChemistry>,
    val updatedRivalryRecords: List<RivalryRecord>,
    val grudgeHeadlines: List<Pair<String, String>>,
    val headline: String,
    val detail: String,
    val isComplete: Boolean
  )

  private val atlanticCountries = setOf(
    "USA", "GBR", "IRL", "SCO", "ESP", "FRA", "ITA", "GER", "NOR", "SWE",
    "POL", "SUI", "DEN", "NED", "BEL", "AUT", "CAN", "POR"
  )

  fun isAtlanticEligible(player: Player): Boolean = player.countryCode.uppercase() in atlanticCountries

  fun eligiblePlayers(tournament: Tournament, players: List<Player>): List<Player> {
    val strict = players.filter { p ->
      !p.retired && !p.bannedFromMajors && !p.onRivalTour &&
        p.sport == tournament.sport &&
        (tournament.division == TourDivision.COMBINED || p.division == tournament.division)
    }.sortedBy { it.worldRank }
    return if (strict.size >= 12) strict else players.filter { p ->
      !p.retired && !p.bannedFromMajors &&
        p.sport == tournament.sport &&
        (tournament.division == TourDivision.COMBINED || p.division == tournament.division)
    }.sortedBy { it.worldRank }
  }

  fun pairingKey(sport: SportType, idA: String, idB: String): String {
    val pair = listOf(idA, idB).sorted()
    return "pair_${sport.name.lowercase()}_${pair[0]}_${pair[1]}"
  }

  fun rivalryKey(sport: SportType, idA: String, idB: String): String {
    val pair = listOf(idA, idB).sorted()
    return "riv_${sport.name.lowercase()}_${pair[0]}_${pair[1]}"
  }

  fun chemistryBonusFromRecord(record: PairingChemistry?): Int {
    if (record == null) return 0
    val winRate = if (record.matchesPlayed > 0) record.wins.toDouble() / record.matchesPlayed else 0.5
    val raw = ((record.chemistryScore - 50) / 14.0) + ((winRate - 0.5) * 2.0)
    return raw.toInt().coerceIn(-2, 4)
  }

  fun initializeTeamCup(
    tournament: Tournament,
    players: List<Player>,
    bluePicks: List<String> = emptyList(),
    goldPicks: List<String> = emptyList(),
    pairingHistory: List<PairingChemistry> = emptyList(),
    rivalryRecords: List<RivalryRecord> = emptyList()
  ): TeamCupState {
    val pool = eligiblePlayers(tournament, players)
    val atlanticPool = pool.filter { isAtlanticEligible(it) }
    val worldPool = pool.filter { !isAtlanticEligible(it) }

    val blueBase = (atlanticPool + pool).distinctBy { it.id }
    val blueAuto = blueBase.take(4).map { it.id }
    val blueValidPicks = bluePicks.filter { id -> id !in blueAuto && pool.any { it.id == id } }.distinct().take(2)
    val blueRoster = (blueAuto + blueValidPicks + blueBase.map { it.id }.filter { it !in blueAuto && it !in blueValidPicks })
      .distinct()
      .take(6)

    val goldBase = (worldPool + pool).distinctBy { it.id }.filter { it.id !in blueRoster }
    val goldAuto = goldBase.take(4).map { it.id }
    val goldValidPicks = goldPicks.filter { id -> id !in blueRoster && id !in goldAuto && pool.any { it.id == id } }.distinct().take(2)
    val goldRoster = (goldAuto + goldValidPicks + goldBase.map { it.id }.filter { it !in goldAuto && it !in goldValidPicks })
      .distinct()
      .take(6)

    val rawMatches = when (tournament.sport) {
      SportType.GOLF -> buildRyderMatches(blueRoster, goldRoster)
      SportType.TENNIS -> buildLaverMatches(blueRoster, goldRoster)
    }

    val pMap = players.associateBy { it.id }
    val enrichedMatches = enrichMatchesWithChemistryAndRivalries(
      sport = tournament.sport,
      matches = rawMatches,
      pMap = pMap,
      pairingHistory = pairingHistory,
      rivalryRecords = rivalryRecords
    )

    val targetPoints = if (tournament.sport == SportType.GOLF) 8.5 else 13.0
    return TeamCupState(
      tournamentId = tournament.id,
      sport = tournament.sport,
      targetPoints = targetPoints,
      blueScore = 0.0,
      goldScore = 0.0,
      blueCaptainName = if (tournament.sport == SportType.GOLF) "Capt. Sinclair" else "Capt. Bellini",
      goldCaptainName = if (tournament.sport == SportType.GOLF) "Capt. Morales" else "Capt. Takahashi",
      blueRosterIds = blueRoster,
      goldRosterIds = goldRoster,
      matches = enrichedMatches,
      activeDay = 1,
      tiebreakTriggered = false
    )
  }

  private fun enrichMatchesWithChemistryAndRivalries(
    sport: SportType,
    matches: List<TeamCupMatch>,
    pMap: Map<String, Player>,
    pairingHistory: List<PairingChemistry>,
    rivalryRecords: List<RivalryRecord>
  ): List<TeamCupMatch> {
    val pairMap = pairingHistory.associateBy { pairingKey(it.sport, it.playerAId, it.playerBId) }
    val rivMap = rivalryRecords.associateBy { rivalryKey(it.sport, it.playerAId, it.playerBId) }

    return matches.map { m ->
      val chemA = if (m.sideAPlayerIds.size == 2) {
        pairMap[pairingKey(sport, m.sideAPlayerIds[0], m.sideAPlayerIds[1])]
      } else null
      val chemB = if (m.sideBPlayerIds.size == 2) {
        pairMap[pairingKey(sport, m.sideBPlayerIds[0], m.sideBPlayerIds[1])]
      } else null

      val bonusA = chemistryBonusFromRecord(chemA)
      val bonusB = chemistryBonusFromRecord(chemB)
      val displayBonus = when {
        chemA != null && chemB != null -> if (abs(bonusA) >= abs(bonusB)) bonusA else bonusB
        chemA != null -> bonusA
        chemB != null -> bonusB
        else -> 0
      }
      val displayScore = chemA?.chemistryScore ?: chemB?.chemistryScore ?: if (m.format.isDoubles) 50 else null

      val aLead = m.sideAPlayerIds.firstOrNull()
      val bLead = m.sideBPlayerIds.firstOrNull()
      val riv = if (aLead != null && bLead != null) rivMap[rivalryKey(sport, aLead, bLead)] else null
      val heat = riv?.heatLevel ?: 0
      val isGrudge = heat >= 65
      val headline = if (isGrudge && aLead != null && bLead != null) {
        val nameA = pMap[aLead]?.name ?: "Star A"
        val nameB = pMap[bLead]?.name ?: "Star B"
        "Grudge Match: $nameA vs $nameB (Heat $heat)"
      } else ""

      m.copy(
        pairingChemistryBonus = displayBonus,
        pairingChemistryScore = displayScore,
        isGrudgeMatch = isGrudge,
        rivalryHeat = heat,
        rivalryHeadline = headline
      )
    }
  }

  private fun buildRyderMatches(blue: List<String>, gold: List<String>): List<TeamCupMatch> {
    val list = mutableListOf<TeamCupMatch>()
    val b = blue.padToSize(6)
    val g = gold.padToSize(6)

    val foursomesPairs = listOf(0 to 1, 2 to 3, 4 to 5, 0 to 4)
    foursomesPairs.forEachIndexed { idx, (i1, i2) ->
      list += TeamCupMatch(
        id = "tc_g_d1_${idx + 1}",
        day = 1,
        format = TeamCupSessionFormat.FOURSOMES,
        pointValue = 1.0,
        sideAPlayerIds = listOf(b[i1], b[i2]),
        sideBPlayerIds = listOf(g[i1], g[i2])
      )
    }

    val fourBallPairs = listOf(0 to 2, 1 to 3, 4 to 5, 1 to 5)
    fourBallPairs.forEachIndexed { idx, (i1, i2) ->
      list += TeamCupMatch(
        id = "tc_g_d2_${idx + 1}",
        day = 2,
        format = TeamCupSessionFormat.FOUR_BALL,
        pointValue = 1.0,
        sideAPlayerIds = listOf(b[i1], b[i2]),
        sideBPlayerIds = listOf(g[i1], g[i2])
      )
    }

    for (idx in 0 until 8) {
      val bi = idx % b.size
      val gi = (idx + (if (idx >= 6) 1 else 0)) % g.size
      list += TeamCupMatch(
        id = "tc_g_d3_${idx + 1}",
        day = 3,
        format = TeamCupSessionFormat.GOLF_SINGLES,
        pointValue = 1.0,
        sideAPlayerIds = listOf(b[bi]),
        sideBPlayerIds = listOf(g[gi])
      )
    }
    return list
  }

  private fun buildLaverMatches(blue: List<String>, gold: List<String>): List<TeamCupMatch> {
    val list = mutableListOf<TeamCupMatch>()
    val b = blue.padToSize(6)
    val g = gold.padToSize(6)

    val pointValues = listOf(1.0, 2.0, 3.0)
    for (day in 1..3) {
      val pts = pointValues[day - 1]
      val offset = (day - 1) * 2
      for (s in 0 until 3) {
        val bi = (offset + s) % b.size
        val gi = (offset + s) % g.size
        list += TeamCupMatch(
          id = "tc_t_d${day}_s${s + 1}",
          day = day,
          format = TeamCupSessionFormat.TENNIS_SINGLES,
          pointValue = pts,
          sideAPlayerIds = listOf(b[bi]),
          sideBPlayerIds = listOf(g[gi])
        )
      }
      val bi1 = (day - 1) % b.size
      val bi2 = (day + 2) % b.size
      val gi1 = (day - 1) % g.size
      val gi2 = (day + 3) % g.size
      list += TeamCupMatch(
        id = "tc_t_d${day}_d1",
        day = day,
        format = TeamCupSessionFormat.TENNIS_DOUBLES,
        pointValue = pts,
        sideAPlayerIds = listOf(b[bi1], b[bi2]),
        sideBPlayerIds = listOf(g[gi1], g[gi2])
      )
    }
    return list
  }

  fun simulateTeamCupDay(
    teamCup: TeamCupState,
    players: List<Player>,
    venue: Venue,
    rng: Random = Random.Default,
    pairingHistory: List<PairingChemistry> = emptyList(),
    rivalryRecords: List<RivalryRecord> = emptyList()
  ): TeamCupDayOutput {
    val day = teamCup.activeDay.coerceIn(1, 3)
    val pMap = players.associateBy { it.id }
    val surface = venue.primarySurface ?: TennisSurface.HARD

    val pairMap = pairingHistory.associateBy { pairingKey(it.sport, it.playerAId, it.playerBId) }.toMutableMap()
    val rivMap = rivalryRecords.associateBy { rivalryKey(it.sport, it.playerAId, it.playerBId) }.toMutableMap()
    val grudgeHeadlines = mutableListOf<Pair<String, String>>()

    var blueScore = teamCup.blueScore
    var goldScore = teamCup.goldScore
    val boostPlayerIds = mutableSetOf<String>()

    val updatedMatches = teamCup.matches.map { m ->
      if (m.day != day || m.status == "COMPLETE") return@map m
      val sideA = m.sideAPlayerIds.mapNotNull { pMap[it] }
      val sideB = m.sideBPlayerIds.mapNotNull { pMap[it] }

      val chemA = if (m.sideAPlayerIds.size == 2) {
        pairMap[pairingKey(teamCup.sport, m.sideAPlayerIds[0], m.sideAPlayerIds[1])]
      } else null
      val chemB = if (m.sideBPlayerIds.size == 2) {
        pairMap[pairingKey(teamCup.sport, m.sideBPlayerIds[0], m.sideBPlayerIds[1])]
      } else null
      val chemBonusA = chemistryBonusFromRecord(chemA)
      val chemBonusB = chemistryBonusFromRecord(chemB)

      val aLead = m.sideAPlayerIds.firstOrNull()
      val bLead = m.sideBPlayerIds.firstOrNull()
      val existingRiv = if (aLead != null && bLead != null) rivMap[rivalryKey(teamCup.sport, aLead, bLead)] else null
      val isGrudge = m.isGrudgeMatch || (existingRiv?.heatLevel ?: 0) >= 65

      val resolved = when (m.format) {
        TeamCupSessionFormat.FOURSOMES -> resolveGolfMatch(m, sideA, sideB, isFourBall = false, chemBonusA, chemBonusB, isGrudge, rng)
        TeamCupSessionFormat.FOUR_BALL -> resolveGolfMatch(m, sideA, sideB, isFourBall = true, chemBonusA, chemBonusB, isGrudge, rng)
        TeamCupSessionFormat.GOLF_SINGLES -> resolveGolfMatch(m, sideA, sideB, isFourBall = false, 0, 0, isGrudge, rng)
        TeamCupSessionFormat.TENNIS_DOUBLES -> resolveTennisMatch(m, sideA, sideB, surface, isDoubles = true, chemBonusA, chemBonusB, isGrudge, rng)
        TeamCupSessionFormat.TENNIS_SINGLES -> resolveTennisMatch(m, sideA, sideB, surface, isDoubles = false, 0, 0, isGrudge, rng)
      }

      when (resolved.winnerSide) {
        TeamSide.BLUE_CREST -> {
          blueScore += m.pointValue
          boostPlayerIds += m.sideAPlayerIds
        }
        TeamSide.GOLD_SOVEREIGN -> {
          goldScore += m.pointValue
          boostPlayerIds += m.sideBPlayerIds
        }
        null -> {
          blueScore += m.pointValue / 2.0
          goldScore += m.pointValue / 2.0
        }
      }

      // Update pairing chemistry history for both squads on paired formats
      if (m.format.isDoubles) {
        if (m.sideAPlayerIds.size == 2) {
          val k = pairingKey(teamCup.sport, m.sideAPlayerIds[0], m.sideAPlayerIds[1])
          val prev = pairMap[k] ?: PairingChemistry(
            id = k,
            sport = teamCup.sport,
            side = TeamSide.BLUE_CREST,
            playerAId = m.sideAPlayerIds[0],
            playerBId = m.sideAPlayerIds[1]
          )
          val delta = when (resolved.winnerSide) {
            TeamSide.BLUE_CREST -> 12
            TeamSide.GOLD_SOVEREIGN -> -6
            null -> 4
          }
          pairMap[k] = prev.copy(
            matchesPlayed = prev.matchesPlayed + 1,
            wins = prev.wins + if (resolved.winnerSide == TeamSide.BLUE_CREST) 1 else 0,
            ties = prev.ties + if (resolved.winnerSide == null) 1 else 0,
            losses = prev.losses + if (resolved.winnerSide == TeamSide.GOLD_SOVEREIGN) 1 else 0,
            chemistryScore = (prev.chemistryScore + delta).coerceIn(0, 100)
          )
        }
        if (m.sideBPlayerIds.size == 2) {
          val k = pairingKey(teamCup.sport, m.sideBPlayerIds[0], m.sideBPlayerIds[1])
          val prev = pairMap[k] ?: PairingChemistry(
            id = k,
            sport = teamCup.sport,
            side = TeamSide.GOLD_SOVEREIGN,
            playerAId = m.sideBPlayerIds[0],
            playerBId = m.sideBPlayerIds[1]
          )
          val delta = when (resolved.winnerSide) {
            TeamSide.GOLD_SOVEREIGN -> 12
            TeamSide.BLUE_CREST -> -6
            null -> 4
          }
          pairMap[k] = prev.copy(
            matchesPlayed = prev.matchesPlayed + 1,
            wins = prev.wins + if (resolved.winnerSide == TeamSide.GOLD_SOVEREIGN) 1 else 0,
            ties = prev.ties + if (resolved.winnerSide == null) 1 else 0,
            losses = prev.losses + if (resolved.winnerSide == TeamSide.BLUE_CREST) 1 else 0,
            chemistryScore = (prev.chemistryScore + delta).coerceIn(0, 100)
          )
        }
      }

      // Update rivalry heat record between opposing lead stars
      if (aLead != null && bLead != null) {
        val k = rivalryKey(teamCup.sport, aLead, bLead)
        val sortedPair = listOf(aLead, bLead).sorted()
        val prev = rivMap[k] ?: RivalryRecord(
          id = k,
          sport = teamCup.sport,
          playerAId = sortedPair[0],
          playerBId = sortedPair[1],
          heatLevel = 25
        )
        val isCloseFinish = resolved.resultText.contains("1 UP") ||
          resolved.resultText.contains("TIED") ||
          resolved.resultText.contains("7-6") ||
          resolved.resultText.contains("6-7") ||
          resolved.resultText.count { it == '-' } >= 3
        val heatGain = if (isCloseFinish) 20 else 10
        val nextHeat = (prev.heatLevel + heatGain).coerceIn(0, 100)
        val aIsFirst = prev.playerAId == aLead
        val aWon = resolved.winnerSide == TeamSide.BLUE_CREST
        val bWon = resolved.winnerSide == TeamSide.GOLD_SOVEREIGN
        val nextRiv = prev.copy(
          meetings = prev.meetings + 1,
          playerAWins = prev.playerAWins + if ((aIsFirst && aWon) || (!aIsFirst && bWon)) 1 else 0,
          playerBWins = prev.playerBWins + if ((aIsFirst && bWon) || (!aIsFirst && aWon)) 1 else 0,
          ties = prev.ties + if (resolved.winnerSide == null) 1 else 0,
          heatLevel = nextHeat,
          lastResultText = resolved.resultText,
          isGrudgeMatch = nextHeat >= 65
        )
        rivMap[k] = nextRiv
        if (nextRiv.isGrudgeMatch && !prev.isGrudgeMatch) {
          val nA = pMap[aLead]?.name ?: "Star A"
          val nB = pMap[bLead]?.name ?: "Star B"
          grudgeHeadlines += ("Grudge Rivalry Ignited: $nA vs $nB!" to "Heat hit $nextHeat after a dramatic ${resolved.resultText} Team Cup clash.")
        }
      }

      resolved.copy(
        isGrudgeMatch = isGrudge || ((rivMap[if (aLead != null && bLead != null) rivalryKey(teamCup.sport, aLead, bLead) else ""]?.heatLevel ?: 0) >= 65),
        rivalryHeat = if (aLead != null && bLead != null) rivMap[rivalryKey(teamCup.sport, aLead, bLead)]?.heatLevel ?: 0 else 0,
        pairingChemistryScore = chemA?.chemistryScore ?: chemB?.chemistryScore ?: resolved.pairingChemistryScore,
        pairingChemistryBonus = if (abs(chemBonusA) >= abs(chemBonusB)) chemBonusA else chemBonusB
      )
    }.toMutableList()

    var tiebreakTriggered = teamCup.tiebreakTriggered
    val midpoint = if (teamCup.sport == SportType.GOLF) 8.0 else 12.0
    val day3Done = updatedMatches.filter { it.day == 3 }.all { it.status == "COMPLETE" }
    if (day3Done && abs(blueScore - goldScore) < 0.01 && abs(blueScore - midpoint) < 0.01 && !tiebreakTriggered) {
      tiebreakTriggered = true
      val aceA = pMap[teamCup.blueRosterIds.firstOrNull()]
      val aceB = pMap[teamCup.goldRosterIds.firstOrNull()]
      val tieWinner = if ((aceA?.overallRating ?: 80) + rng.nextInt(-6, 7) >= (aceB?.overallRating ?: 80)) {
        TeamSide.BLUE_CREST
      } else {
        TeamSide.GOLD_SOVEREIGN
      }
      if (tieWinner == TeamSide.BLUE_CREST) {
        blueScore += 1.0
        aceA?.id?.let { boostPlayerIds += it }
      } else {
        goldScore += 1.0
        aceB?.id?.let { boostPlayerIds += it }
      }
      updatedMatches += TeamCupMatch(
        id = "tc_sudden_death_${teamCup.tournamentId}",
        day = 3,
        format = if (teamCup.sport == SportType.GOLF) TeamCupSessionFormat.GOLF_SINGLES else TeamCupSessionFormat.TENNIS_SINGLES,
        pointValue = 1.0,
        sideAPlayerIds = listOfNotNull(aceA?.id),
        sideBPlayerIds = listOfNotNull(aceB?.id),
        status = "COMPLETE",
        resultText = if (teamCup.sport == SportType.GOLF) "Playoff Hole 1" else "Decider 10-8",
        winnerSide = tieWinner,
        isGrudgeMatch = true,
        rivalryHeat = 95,
        rivalryHeadline = "Sudden-Death Trophy Decider"
      )
    }

    val updatedPlayers = players.map { p ->
      val inRoster = p.id in teamCup.blueRosterIds || p.id in teamCup.goldRosterIds
      when {
        p.id in boostPlayerIds -> p.copy(
          morale = (p.morale + 5).coerceAtMost(100),
          starPower = (p.starPower + 2).coerceAtMost(100),
          fatigue = (p.fatigue + 6).coerceAtMost(95)
        )
        inRoster -> p.copy(
          morale = (p.morale + 1).coerceAtMost(100),
          fatigue = (p.fatigue + 5).coerceAtMost(95)
        )
        else -> p
      }
    }

    val clinched = blueScore >= teamCup.targetPoints || goldScore >= teamCup.targetPoints || day3Done
    val nextDay = if (day < 3 && !clinched) day + 1 else day

    val leaderText = when {
      blueScore > goldScore -> "${TeamSide.BLUE_CREST.label} leads ${formatPoints(blueScore)}–${formatPoints(goldScore)}"
      goldScore > blueScore -> "${TeamSide.GOLD_SOVEREIGN.label} leads ${formatPoints(goldScore)}–${formatPoints(blueScore)}"
      else -> "All square at ${formatPoints(blueScore)}–${formatPoints(goldScore)}"
    }
    val headline = if (clinched) {
      val winner = if (blueScore >= goldScore) TeamSide.BLUE_CREST else TeamSide.GOLD_SOVEREIGN
      "${winner.squadName} (${winner.label}) Wins the ${if (teamCup.sport == SportType.GOLF) "Cup" else "Shield"}!"
    } else {
      "Team Cup Day $day Complete: $leaderText"
    }
    val detail = if (tiebreakTriggered) {
      "Regulation finished tied at ${formatPoints(midpoint)}. Sudden-death playoff settled the trophy!"
    } else {
      "Venue: ${venue.name} • Target to clinch: ${formatPoints(teamCup.targetPoints)} pts."
    }

    return TeamCupDayOutput(
      updatedTeamCup = teamCup.copy(
        blueScore = blueScore,
        goldScore = goldScore,
        matches = updatedMatches,
        activeDay = nextDay,
        tiebreakTriggered = tiebreakTriggered
      ),
      updatedPlayers = updatedPlayers,
      updatedPairingHistory = pairMap.values.toList(),
      updatedRivalryRecords = rivMap.values.toList(),
      grudgeHeadlines = grudgeHeadlines,
      headline = headline,
      detail = detail,
      isComplete = clinched
    )
  }

  private fun resolveGolfMatch(
    match: TeamCupMatch,
    sideA: List<Player>,
    sideB: List<Player>,
    isFourBall: Boolean,
    chemBonusA: Int,
    chemBonusB: Int,
    isGrudge: Boolean,
    rng: Random
  ): TeamCupMatch {
    fun golfHolePower(squad: List<Player>, chemBonus: Int): Double {
      if (squad.isEmpty()) return 75.0
      val ratings = squad.map { p ->
        val g = p.golfRatings
        val base = if (g != null) {
          val clutchWeight = if (isGrudge) 0.24 else 0.12
          val approachWeight = if (isGrudge) 0.20 else 0.26
          val puttingWeight = if (isGrudge) 0.16 else 0.22
          g.drivingAccuracy * 0.22 + g.approach * approachWeight + g.shortGame * 0.18 + g.putting * puttingWeight + g.clutch * clutchWeight
        } else 75.0
        base - (p.fatigue * 0.08)
      }
      val core = if (isFourBall) {
        ratings.maxOrNull() ?: 75.0
      } else {
        val avg = ratings.average()
        val moraleChem = if (squad.size == 2 && squad.all { it.morale >= 70 }) 1.8 else 0.0
        avg + moraleChem
      }
      return core + chemBonus
    }

    var diff = 0
    var holesPlayed = 0
    val pA = golfHolePower(sideA, chemBonusA)
    val pB = golfHolePower(sideB, chemBonusB)
    val edge = (pA - pB) / 42.0

    for (hole in 1..18) {
      holesPlayed = hole
      val roll = rng.nextDouble(-1.0, 1.0) + edge
      if (roll > 0.34) diff += 1
      else if (roll < -0.34) diff -= 1
      val holesLeft = 18 - hole
      if (abs(diff) > holesLeft) break
    }

    val holesRemaining = 18 - holesPlayed
    val winner = when {
      diff > 0 -> TeamSide.BLUE_CREST
      diff < 0 -> TeamSide.GOLD_SOVEREIGN
      else -> null
    }
    val margin = abs(diff)
    val resultText = when {
      winner == null -> "TIED (½–½)"
      holesRemaining > 0 -> "$margin & $holesRemaining"
      else -> "$margin UP"
    }
    return match.copy(status = "COMPLETE", resultText = resultText, winnerSide = winner)
  }

  private fun resolveTennisMatch(
    match: TeamCupMatch,
    sideA: List<Player>,
    sideB: List<Player>,
    surface: TennisSurface,
    isDoubles: Boolean,
    chemBonusA: Int,
    chemBonusB: Int,
    isGrudge: Boolean,
    rng: Random
  ): TeamCupMatch {
    fun tennisPower(squad: List<Player>, chemBonus: Int): Double {
      if (squad.isEmpty()) return 75.0
      val avg = squad.map { p ->
        val t = p.tennisRatings
        val base = if (t != null) {
          val surf = t.surfaceRating(surface)
          if (isDoubles) {
            t.serve * 0.30 + t.returnGame * 0.25 + t.movement * 0.25 + surf * 0.20
          } else {
            t.serve * 0.22 + t.forehand * 0.18 + t.backhand * 0.14 + t.returnGame * 0.18 + t.movement * 0.12 + surf * 0.16
          }
        } else 75.0
        base + (if (p.morale >= 70) 1.0 else 0.0) - (p.fatigue * 0.07)
      }.average()
      return avg + chemBonus
    }

    val pA = tennisPower(sideA, chemBonusA)
    val pB = tennisPower(sideB, chemBonusB)
    var setsA = 0
    var setsB = 0
    val setStrings = mutableListOf<String>()
    while (setsA < 2 && setsB < 2) {
      val volatility = if (isGrudge) 40.0 else 52.0
      val winProbA = (0.5 + (pA - pB) / volatility).coerceIn(0.22, 0.80)
      val aWins = rng.nextDouble() < winProbA
      val tbChance = if (isGrudge) 0.45 else 0.22
      val isTiebreak = rng.nextDouble() < tbChance
      if (aWins) {
        setsA++
        setStrings += if (isTiebreak) "7-6" else "6-${listOf(2, 3, 4).random(rng)}"
      } else {
        setsB++
        setStrings += if (isTiebreak) "6-7" else "${listOf(2, 3, 4).random(rng)}-6"
      }
    }
    val winner = if (setsA > setsB) TeamSide.BLUE_CREST else TeamSide.GOLD_SOVEREIGN
    return match.copy(
      status = "COMPLETE",
      resultText = setStrings.joinToString(" "),
      winnerSide = winner
    )
  }

  fun formatPoints(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.1f", value)

  fun applyCupCompletionToTournament(tournament: Tournament, teamCup: TeamCupState): Tournament {
    val winner = if (teamCup.blueScore >= teamCup.goldScore) TeamSide.BLUE_CREST else TeamSide.GOLD_SOVEREIGN
    val runnerUp = if (winner == TeamSide.BLUE_CREST) TeamSide.GOLD_SOVEREIGN else TeamSide.BLUE_CREST
    return tournament.copy(
      status = EventStatus.COMPLETE,
      championName = "${winner.squadName} (${winner.label})",
      runnerUpName = "${runnerUp.squadName} (${formatPoints(teamCup.blueScore)}–${formatPoints(teamCup.goldScore)})"
    )
  }

  /**
   * Records a completed Team Cup (after Day 3 and any sudden-death tiebreak) into the persistent
   * Team Cup Hall-of-Fame career ledger and rebuilds the undefeated partnerships showcase.
   */
  fun recordTeamCupToLedger(state: GameState, completedCup: TeamCupState): GameState {
    val winningSide = if (completedCup.blueScore >= completedCup.goldScore) TeamSide.BLUE_CREST else TeamSide.GOLD_SOVEREIGN
    val careerMap = state.teamCupCareerLedger
      .associateBy { "${it.sport.name}_${it.playerId}" }
      .toMutableMap()

    // Ensure every rostered player gets an appearance and cup win credit if on the winning side
    fun ensureEntry(playerId: String, side: TeamSide): TeamCupPlayerCareer {
      val key = "${completedCup.sport.name}_$playerId"
      return careerMap[key] ?: TeamCupPlayerCareer(
        playerId = playerId,
        sport = completedCup.sport,
        side = side
      )
    }

    completedCup.blueRosterIds.forEach { pid ->
      val key = "${completedCup.sport.name}_$pid"
      val base = ensureEntry(pid, TeamSide.BLUE_CREST)
      careerMap[key] = base.copy(
        side = TeamSide.BLUE_CREST,
        appearances = base.appearances + 1,
        cupsWon = base.cupsWon + if (winningSide == TeamSide.BLUE_CREST) 1 else 0
      )
    }
    completedCup.goldRosterIds.forEach { pid ->
      val key = "${completedCup.sport.name}_$pid"
      val base = ensureEntry(pid, TeamSide.GOLD_SOVEREIGN)
      careerMap[key] = base.copy(
        side = TeamSide.GOLD_SOVEREIGN,
        appearances = base.appearances + 1,
        cupsWon = base.cupsWon + if (winningSide == TeamSide.GOLD_SOVEREIGN) 1 else 0
      )
    }

    // Walk completed matches in chronological order to identify the exact clinching match
    val completedMatches = completedCup.matches
      .filter { it.status == "COMPLETE" }
      .sortedBy { it.day }

    var runningBlue = 0.0
    var runningGold = 0.0
    var clinchingMatchId: String? = null
    for (m in completedMatches) {
      when (m.winnerSide) {
        TeamSide.BLUE_CREST -> runningBlue += m.pointValue
        TeamSide.GOLD_SOVEREIGN -> runningGold += m.pointValue
        null -> {
          runningBlue += m.pointValue / 2.0
          runningGold += m.pointValue / 2.0
        }
      }
      if (clinchingMatchId == null) {
        val reached = if (winningSide == TeamSide.BLUE_CREST) runningBlue >= completedCup.targetPoints else runningGold >= completedCup.targetPoints
        if (reached) clinchingMatchId = m.id
      }
    }

    // Accumulate per-player match stats & track exact pairing points earned this cup
    val cupPairPoints = mutableMapOf<String, Double>()
    for (m in completedMatches) {
      val isClinch = m.id == clinchingMatchId
      val isPaired = m.format.isDoubles
      val bluePts = when (m.winnerSide) {
        TeamSide.BLUE_CREST -> m.pointValue
        TeamSide.GOLD_SOVEREIGN -> 0.0
        null -> m.pointValue / 2.0
      }
      val goldPts = when (m.winnerSide) {
        TeamSide.GOLD_SOVEREIGN -> m.pointValue
        TeamSide.BLUE_CREST -> 0.0
        null -> m.pointValue / 2.0
      }

      if (isPaired && m.sideAPlayerIds.size == 2) {
        val k = pairingKey(completedCup.sport, m.sideAPlayerIds[0], m.sideAPlayerIds[1])
        cupPairPoints[k] = (cupPairPoints[k] ?: 0.0) + bluePts
      }
      if (isPaired && m.sideBPlayerIds.size == 2) {
        val k = pairingKey(completedCup.sport, m.sideBPlayerIds[0], m.sideBPlayerIds[1])
        cupPairPoints[k] = (cupPairPoints[k] ?: 0.0) + goldPts
      }

      m.sideAPlayerIds.forEach { pid ->
        val key = "${completedCup.sport.name}_$pid"
        val cur = ensureEntry(pid, TeamSide.BLUE_CREST)
        val isWin = m.winnerSide == TeamSide.BLUE_CREST
        val isLoss = m.winnerSide == TeamSide.GOLD_SOVEREIGN
        val isTie = m.winnerSide == null
        careerMap[key] = cur.copy(
          totalPoints = cur.totalPoints + bluePts,
          singlesWins = cur.singlesWins + if (!isPaired && isWin) 1 else 0,
          singlesLosses = cur.singlesLosses + if (!isPaired && isLoss) 1 else 0,
          singlesTies = cur.singlesTies + if (!isPaired && isTie) 1 else 0,
          pairedWins = cur.pairedWins + if (isPaired && isWin) 1 else 0,
          pairedLosses = cur.pairedLosses + if (isPaired && isLoss) 1 else 0,
          pairedTies = cur.pairedTies + if (isPaired && isTie) 1 else 0,
          clinchingPoints = cur.clinchingPoints + if (isClinch && isWin) 1 else 0
        )
      }

      m.sideBPlayerIds.forEach { pid ->
        val key = "${completedCup.sport.name}_$pid"
        val cur = ensureEntry(pid, TeamSide.GOLD_SOVEREIGN)
        val isWin = m.winnerSide == TeamSide.GOLD_SOVEREIGN
        val isLoss = m.winnerSide == TeamSide.BLUE_CREST
        val isTie = m.winnerSide == null
        careerMap[key] = cur.copy(
          totalPoints = cur.totalPoints + goldPts,
          singlesWins = cur.singlesWins + if (!isPaired && isWin) 1 else 0,
          singlesLosses = cur.singlesLosses + if (!isPaired && isLoss) 1 else 0,
          singlesTies = cur.singlesTies + if (!isPaired && isTie) 1 else 0,
          pairedWins = cur.pairedWins + if (isPaired && isWin) 1 else 0,
          pairedLosses = cur.pairedLosses + if (isPaired && isLoss) 1 else 0,
          pairedTies = cur.pairedTies + if (isPaired && isTie) 1 else 0,
          clinchingPoints = cur.clinchingPoints + if (isClinch && isWin) 1 else 0
        )
      }
    }

    // Rebuild undefeated partnerships ledger from pairingHistory
    val pMap = state.players.associateBy { it.id }
    val prevUndefeatedMap = state.teamCupUndefeatedLedger.associateBy { it.pairingId }
    val nextPeakNotes = state.teamCupPeakStreakNotes.toMutableList()
    val nextUndefeated = mutableListOf<TeamCupUndefeatedDuo>()

    for (pair in state.pairingHistory) {
      val prev = prevUndefeatedMap[pair.id]
      val earnedThisCup = cupPairPoints[pair.id] ?: 0.0
      val totalPts = if (prev != null) {
        prev.pointsEarned + earnedThisCup
      } else {
        maxOf(earnedThisCup, pair.wins * 1.0 + pair.ties * 0.5)
      }

      if (pair.matchesPlayed >= 2 && pair.losses == 0) {
        nextUndefeated += TeamCupUndefeatedDuo(
          pairingId = pair.id,
          sport = pair.sport,
          side = pair.side,
          playerAId = pair.playerAId,
          playerBId = pair.playerBId,
          matchesPlayed = pair.matchesPlayed,
          wins = pair.wins,
          ties = pair.ties,
          pointsEarned = totalPts,
          streakActive = true
        )
      } else if (prev != null && prev.streakActive && pair.losses > 0) {
        val nA = pMap[pair.playerAId]?.name ?: pair.playerAId
        val nB = pMap[pair.playerBId]?.name ?: pair.playerBId
        val note = "$nA / $nB (${pair.sport.label}) • Peak ${prev.wins}-0-${prev.ties} undefeated streak snapped"
        if (note !in nextPeakNotes) nextPeakNotes.add(0, note)
      }
    }

    val sortedUndefeated = nextUndefeated.sortedWith(
      compareByDescending<TeamCupUndefeatedDuo> { it.wins }
        .thenByDescending { it.pointsEarned }
    )
    val sortedCareer = careerMap.values.sortedWith(
      compareByDescending<TeamCupPlayerCareer> { it.totalPoints }
        .thenByDescending { it.cupsWon }
        .thenByDescending { it.clinchingPoints }
    )

    return state.copy(
      teamCupCareerLedger = sortedCareer,
      teamCupUndefeatedLedger = sortedUndefeated,
      teamCupPeakStreakNotes = nextPeakNotes.take(12)
    )
  }

  private fun List<String>.padToSize(minSize: Int): List<String> {
    if (isEmpty()) return emptyList()
    return List(maxOf(size, minSize)) { idx -> this[idx % size] }
  }
}
