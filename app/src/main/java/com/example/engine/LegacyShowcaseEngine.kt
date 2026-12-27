package com.example.engine

import com.example.model.ChampionshipRevealPayload
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.HallOfFamePlaque
import com.example.model.MajorLegKey
import com.example.model.Player
import com.example.model.SportType
import com.example.model.TeamSide
import com.example.model.Tournament

data class MajorLegWinUpdate(
  val updatedPlayer: Player,
  val completedCareerGrandSlamNow: Boolean
)

/**
 * Powers the Hall of Fame Showcase Wing (bronze legend plaques integrated with
 * rivalries, Team Cup pairings, and sponsor brands), individual Major/Grand Slam leg
 * tracking, and celebratory championship reveal payloads.
 */
object LegacyShowcaseEngine {

  /**
   * Shared helper invoked whenever a MAJOR_SLAM finishes in Golf or Tennis.
   * Increments repeat count for the leg key, adds distinct leg key to wonMajorLegs,
   * and returns completedCareerGrandSlamNow = true strictly on the 3 -> 4 transition.
   */
  fun recordMajorLegWin(player: Player, tournament: Tournament): MajorLegWinUpdate {
    if (tournament.tier != EventTier.MAJOR_SLAM) {
      return MajorLegWinUpdate(player, false)
    }
    val legKey = tournament.majorLegKey ?: return MajorLegWinUpdate(player, false)
    val beforeDistinct = player.wonMajorLegs.distinct()
    val nextCounts = player.majorLegWinCounts.toMutableMap()
    val prevCount = nextCounts[legKey.name] ?: 0
    nextCounts[legKey.name] = prevCount + 1

    val nextWonLegs = if (legKey in beforeDistinct) {
      beforeDistinct
    } else {
      beforeDistinct + legKey
    }
    val justCompleted = beforeDistinct.size == 3 && nextWonLegs.size == 4

    return MajorLegWinUpdate(
      updatedPlayer = player.copy(
        wonMajorLegs = nextWonLegs,
        majorLegWinCounts = nextCounts
      ),
      completedCareerGrandSlamNow = justCompleted
    )
  }

  /**
   * Returns a plaque for an inducted legend reading wonMajorLegs directly from Player,
   * and linking primary brand, fiercest rivalry, and highest-chemistry Team Cup partner.
   */
  fun buildHallOfFamePlaque(state: GameState, player: Player): HallOfFamePlaque {
    val pMap = state.players.associateBy { it.id }
    val distinctLegs = player.wonMajorLegs
      .filter { it.sport == player.sport }
      .distinct()
    val careerSlam = distinctLegs.size == 4

    // Primary endorsed brand (prioritize matching sport gear, then first active brand)
    val brandIdFromPlayer = player.endorsedBrandIds.values.firstOrNull { !it.isNullOrBlank() }
    val brandObj = brandIdFromPlayer?.let { id -> state.brands.firstOrNull { it.id == id } }
      ?: state.brands.firstOrNull { player.id in it.signedPlayerIds }
    val signatureBrandId = brandObj?.id

    // Fiercest career opponent from rivalryRecords (highest heatLevel, then meetings)
    val topRivalry = state.rivalryRecords
      .filter { it.playerAId == player.id || it.playerBId == player.id }
      .maxWithOrNull(compareBy({ it.heatLevel }, { it.meetings }))
    val rivalId = topRivalry?.let { r ->
      if (r.playerAId == player.id) r.playerBId else r.playerAId
    }
    val rivalHeat = topRivalry?.heatLevel ?: 0

    // Highest-chemistry Team Cup partner from pairingHistory
    val topPartner = state.pairingHistory
      .filter { it.playerAId == player.id || it.playerBId == player.id }
      .maxWithOrNull(compareBy({ it.chemistryScore }, { it.wins }))
    val topPartnerId = topPartner?.let { pc ->
      if (pc.playerAId == player.id) pc.playerBId else pc.playerAId
    }

    val titleNoun = if (player.sport == SportType.GOLF) "Major" else "Grand Slam"
    val slamNote = if (careerSlam) "Completed the Career Grand Slam. " else ""
    val brandNote = brandObj?.let { "Signature ${it.name} era. " } ?: ""
    val rivalNote = rivalId?.let { rid ->
      val rName = pMap[rid]?.name ?: rid
      "Fierce clashes vs. $rName (Heat $rivalHeat)."
    } ?: "Defined an unforgettable era of championship poise."

    val citation = "Amassed ${FinanceEngine.formatMoneyCompact(player.careerEarnings)} with " +
      "${player.majorsWon} $titleNoun title${if (player.majorsWon == 1) "" else "s"} and " +
      "${player.weeksAtWorldNo1} wk${if (player.weeksAtWorldNo1 == 1) "" else "s"} at #1. " +
      "$slamNote$brandNote$rivalNote"

    return HallOfFamePlaque(
      id = "plaque_${player.id}",
      playerId = player.id,
      inductedYear = state.seasonYear,
      sport = player.sport,
      division = player.division,
      careerEarnings = player.careerEarnings,
      majorsWon = player.majorsWon,
      weeksAtNumberOne = player.weeksAtWorldNo1,
      wonMajorLegs = distinctLegs,
      completedCareerGrandSlam = careerSlam,
      signatureBrandId = signatureBrandId,
      signatureRivalId = rivalId,
      signatureRivalHeat = rivalHeat,
      topTeamCupPartnerId = topPartnerId,
      inductionCitation = citation.trim()
    )
  }

  /**
   * Constructs a ChampionshipRevealPayload and sets it as pendingChampionReveal on GameState.
   * Called automatically when a Golf tournament, Tennis Final, or Team Cup finishes.
   */
  fun createChampionReveal(
    state: GameState,
    tournament: Tournament,
    championId: String?,
    winningScoreText: String,
    prizeMoney: Long,
    winningSide: TeamSide? = null,
    completedCareerGrandSlam: Boolean = false
  ): GameState {
    val championPlayer = championId?.let { id -> state.players.firstOrNull { it.id == id } }
    val pMap = state.players.associateBy { it.id }

    val winnerName = when {
      winningSide != null -> "${winningSide.squadName} (${winningSide.label})"
      championPlayer != null -> championPlayer.name
      else -> tournament.championName ?: "Champion"
    }
    val winnerCountry = when {
      winningSide != null -> if (winningSide == TeamSide.BLUE_CREST) "ATL" else "WLD"
      championPlayer != null -> championPlayer.countryCode
      else -> "INT"
    }

    val endorsedBrandName = championPlayer?.let { p ->
      val brandId = p.endorsedBrandIds.values.firstOrNull { !it.isNullOrBlank() }
      brandId?.let { id -> state.brands.firstOrNull { it.id == id }?.name }
        ?: state.brands.firstOrNull { p.id in it.signedPlayerIds }?.name
    }

    val rivalryHeadline = if (championPlayer != null) {
      val topRiv = state.rivalryRecords
        .filter { it.playerAId == championPlayer.id || it.playerBId == championPlayer.id }
        .maxByOrNull { it.heatLevel }
      topRiv?.takeIf { it.heatLevel >= 45 }?.let { rec ->
        val oppId = if (rec.playerAId == championPlayer.id) rec.playerBId else rec.playerAId
        val oppName = pMap[oppId]?.name ?: oppId
        if (rec.isGrudgeMatch) "Grudge Rivalry vs $oppName (Heat ${rec.heatLevel})"
        else "Rival Clash vs $oppName (Heat ${rec.heatLevel})"
      }
    } else if (winningSide != null && state.activeTeamCup?.tiebreakTriggered == true) {
      "Sudden-Death Trophy Decider"
    } else null

    val hasCareerSlam = completedCareerGrandSlam ||
      (tournament.tier == EventTier.MAJOR_SLAM &&
        championPlayer != null &&
        championPlayer.wonMajorLegs.distinct().size == 4 &&
        tournament.majorLegKey != null)

    val payload = ChampionshipRevealPayload(
      id = "rev_${tournament.id}_${System.currentTimeMillis() % 100_000}",
      tournamentId = tournament.id,
      tournamentName = tournament.name,
      sport = tournament.sport,
      tier = tournament.tier,
      winnerName = winnerName,
      winnerCountry = winnerCountry,
      winningScoreText = winningScoreText,
      prizeMoney = prizeMoney,
      completedCareerGrandSlam = hasCareerSlam,
      winningSide = winningSide,
      rivalryHeadline = rivalryHeadline,
      endorsedBrandName = endorsedBrandName,
      isInductionReplay = false
    )

    return state.copy(pendingChampionReveal = payload)
  }

  /**
   * Builds a replay payload so the commissioner can re-watch a retired legend's
   * Hall of Fame Induction Ceremony with ConfettiCanvas & TrophyRevealModal.
   */
  fun buildInductionReplayPayload(state: GameState, plaque: HallOfFamePlaque): ChampionshipRevealPayload {
    val pMap = state.players.associateBy { it.id }
    val player = pMap[plaque.playerId]
    val brandName = plaque.signatureBrandId?.let { bid -> state.brands.firstOrNull { it.id == bid }?.name }
    val rivalHeadline = plaque.signatureRivalId?.let { rid ->
      val rName = pMap[rid]?.name ?: rid
      "Signature Rivalry vs $rName (Heat ${plaque.signatureRivalHeat})"
    }

    return ChampionshipRevealPayload(
      id = "hof_replay_${plaque.id}",
      tournamentId = plaque.id,
      tournamentName = "Class of ${plaque.inductedYear} • Hall of Fame",
      sport = plaque.sport,
      tier = EventTier.MAJOR_SLAM,
      winnerName = player?.name ?: plaque.playerId,
      winnerCountry = player?.countryCode ?: "INT",
      winningScoreText = "${plaque.majorsWon} ${if (plaque.sport == SportType.GOLF) "Majors" else "Slams"} • ${plaque.weeksAtNumberOne} wks #1",
      prizeMoney = plaque.careerEarnings,
      completedCareerGrandSlam = plaque.completedCareerGrandSlam,
      winningSide = null,
      rivalryHeadline = rivalHeadline,
      endorsedBrandName = brandName,
      isInductionReplay = true
    )
  }

  /**
   * Ensures every ID in state.hallOfFameIds has a corresponding bronze HallOfFamePlaque
   * (helpful when loading older saves hydrated by SaveGuard).
   */
  fun ensurePlaquesHydrated(state: GameState): GameState {
    val existingByPlayer = state.hallOfFamePlaques.associateBy { it.playerId }
    val missingIds = state.hallOfFameIds.distinct().filter { it !in existingByPlayer }
    if (missingIds.isEmpty()) return state

    val built = missingIds.mapNotNull { pid ->
      val p = state.players.firstOrNull { it.id == pid } ?: return@mapNotNull null
      buildHallOfFamePlaque(state, p)
    }
    return if (built.isEmpty()) state else state.copy(
      hallOfFamePlaques = state.hallOfFamePlaques + built
    )
  }
}
