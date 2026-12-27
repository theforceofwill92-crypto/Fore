package com.example.engine

import com.example.model.BroadcastBidOffer
import com.example.model.BroadcastDistribution
import com.example.model.BroadcastRegion
import com.example.model.CrossoverExhibition
import com.example.model.CrossoverFormat
import com.example.model.CrossoverPairing
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.NewsCategory
import com.example.model.NewsItem
import com.example.model.Player
import com.example.model.RegionalMediaDeal
import com.example.model.SportType
import com.example.model.Tournament
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

data class WindowCollision(
  val week: Int,
  val golfMajor: Tournament,
  val tennisSlam: Tournament
)

/**
 * Manages regional Global Broadcast Window Auctions (Free-to-Air vs. Hybrid Cable vs. Paywall Streaming),
 * Major/Grand Slam schedule collision checks, and Dual-Sport Crossover Exhibitions.
 */
object BroadcastCrossoverEngine {

  private val networkNamesByRegion: Map<BroadcastRegion, Map<BroadcastDistribution, String>> = mapOf(
    BroadcastRegion.NORTH_AMERICA to mapOf(
      BroadcastDistribution.FREE_TO_AIR to "Continental One",
      BroadcastDistribution.HYBRID_CABLE to "Apex Sports Network",
      BroadcastDistribution.PAYWALL_STREAMING to "VeloStream+ Live"
    ),
    BroadcastRegion.EUROPE to mapOf(
      BroadcastDistribution.FREE_TO_AIR to "EuroVision Sport",
      BroadcastDistribution.HYBRID_CABLE to "Crown Sky Sports",
      BroadcastDistribution.PAYWALL_STREAMING to "Meridian Stream+"
    ),
    BroadcastRegion.ASIA_PACIFIC to mapOf(
      BroadcastDistribution.FREE_TO_AIR to "Pacific Public TV",
      BroadcastDistribution.HYBRID_CABLE to "Horizon Asia Sports",
      BroadcastDistribution.PAYWALL_STREAMING to "PulsePlay+ APAC"
    )
  )

  private val regionBaseAnnualFee: Map<BroadcastRegion, Long> = mapOf(
    BroadcastRegion.NORTH_AMERICA to 18_500_000L,
    BroadcastRegion.EUROPE to 14_200_000L,
    BroadcastRegion.ASIA_PACIFIC to 10_600_000L
  )

  fun seedInitialMediaDeals(): Map<String, RegionalMediaDeal> = mapOf(
    BroadcastRegion.NORTH_AMERICA.name to RegionalMediaDeal(
      region = BroadcastRegion.NORTH_AMERICA,
      networkName = "Apex Sports Network",
      distribution = BroadcastDistribution.HYBRID_CABLE,
      annualRightsFee = 21_400_000L,
      yearsRemaining = 2,
      popularityMultiplier = 1.02,
      ratingReachBonus = 4,
      clubTraditionalistDelta = 0
    ),
    BroadcastRegion.EUROPE.name to RegionalMediaDeal(
      region = BroadcastRegion.EUROPE,
      networkName = "EuroVision Sport",
      distribution = BroadcastDistribution.FREE_TO_AIR,
      annualRightsFee = 14_800_000L,
      yearsRemaining = 1,
      popularityMultiplier = 1.18,
      ratingReachBonus = 8,
      clubTraditionalistDelta = 5
    ),
    BroadcastRegion.ASIA_PACIFIC.name to RegionalMediaDeal(
      region = BroadcastRegion.ASIA_PACIFIC,
      networkName = "Horizon Asia Sports",
      distribution = BroadcastDistribution.HYBRID_CABLE,
      annualRightsFee = 11_400_000L,
      yearsRemaining = 0, // Expiring immediately so auction desk opens live on Turn 1
      popularityMultiplier = 1.00,
      ratingReachBonus = 3,
      clubTraditionalistDelta = 0
    )
  )

  /**
   * Ensures pre-v8 saves seamlessly gain the 3 regional media rights slots and any due auctions.
   */
  fun ensureMediaHydrated(state: GameState): GameState {
    val withDeals = if (state.mediaDeals.isEmpty()) {
      state.copy(mediaDeals = seedInitialMediaDeals())
    } else state
    val hasExpiring = BroadcastRegion.entries.any { r ->
      val d = withDeals.mediaDeals[r.name]
      (d == null || d.yearsRemaining <= 0) && withDeals.pendingMediaBids.none { it.region == r }
    }
    return if (hasExpiring) generateMediaAuctions(withDeals).first else withDeals
  }

  /**
   * Decrements active regional media term lengths at Week 44 off-season rollover.
   */
  fun tickSeasonMediaDeals(state: GameState): GameState {
    val updatedDeals = state.mediaDeals.mapValues { (_, deal) ->
      deal.copy(yearsRemaining = (deal.yearsRemaining - 1).coerceAtLeast(0))
    }
    return state.copy(mediaDeals = updatedDeals)
  }

  /**
   * Fires when any region's yearsRemaining == 0 (or when forced for an open auction).
   * Generates 3 competing offers: FREE_TO_AIR, HYBRID_CABLE, PAYWALL_STREAMING.
   */
  fun generateMediaAuctions(
    state: GameState,
    rng: Random = Random.Default
  ): Pair<GameState, List<NewsItem>> {
    val newBids = mutableListOf<BroadcastBidOffer>()
    val newsItems = mutableListOf<NewsItem>()
    val existingPendingRegions = state.pendingMediaBids.map { it.region }.toSet()

    val prestigeScale = (0.85 + state.tourPrestige / 240.0 + state.lastSeasonMajorRatingAvg / 380.0)
      .coerceIn(0.88, 1.55)

    for (region in BroadcastRegion.entries) {
      val activeDeal = state.mediaDeals[region.name]
      if (activeDeal != null && activeDeal.yearsRemaining > 0) continue
      if (region in existingPendingRegions) continue

      val baseFee = ((regionBaseAnnualFee[region] ?: 12_000_000L) * prestigeScale)
      val ftaFee = ((baseFee / 100_000.0).roundToLong() * 100_000L)
      val cableFee = (((baseFee * (1.16 + rng.nextDouble() * 0.08)) / 100_000.0).roundToLong() * 100_000L)
      val streamMult = 1.35 + rng.nextDouble() * 0.15 // 35-50% more annualRightsFee
      val streamFee = (((baseFee * streamMult) / 100_000.0).roundToLong() * 100_000L)
      val names = networkNamesByRegion[region].orEmpty()

      val offers = listOf(
        BroadcastBidOffer(
          id = "mbid_${region.name}_FTA_s${state.seasonYear}_w${state.currentWeek}",
          region = region,
          networkName = names[BroadcastDistribution.FREE_TO_AIR] ?: "${region.shortLabel} Free TV",
          distribution = BroadcastDistribution.FREE_TO_AIR,
          annualRightsFee = ftaFee,
          years = 3,
          popularityMultiplier = 1.18,
          ratingReachBonus = 8,
          clubTraditionalistDelta = 5,
          expiresWeek = (state.currentWeek + 6).coerceAtMost(state.maxWeeks)
        ),
        BroadcastBidOffer(
          id = "mbid_${region.name}_HYB_s${state.seasonYear}_w${state.currentWeek}",
          region = region,
          networkName = names[BroadcastDistribution.HYBRID_CABLE] ?: "${region.shortLabel} Cable",
          distribution = BroadcastDistribution.HYBRID_CABLE,
          annualRightsFee = cableFee,
          years = 3,
          popularityMultiplier = 1.02,
          ratingReachBonus = 4,
          clubTraditionalistDelta = 0,
          expiresWeek = (state.currentWeek + 6).coerceAtMost(state.maxWeeks)
        ),
        BroadcastBidOffer(
          id = "mbid_${region.name}_STR_s${state.seasonYear}_w${state.currentWeek}",
          region = region,
          networkName = names[BroadcastDistribution.PAYWALL_STREAMING] ?: "${region.shortLabel} Stream+",
          distribution = BroadcastDistribution.PAYWALL_STREAMING,
          annualRightsFee = streamFee,
          years = 2,
          popularityMultiplier = 0.86,
          ratingReachBonus = -4,
          clubTraditionalistDelta = -6,
          expiresWeek = (state.currentWeek + 6).coerceAtMost(state.maxWeeks)
        )
      )
      newBids.addAll(offers)
      newsItems.add(
        NewsItem(
          id = "n_mauc_${region.name}_s${state.seasonYear}_w${state.currentWeek}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.FINANCE,
          headline = "Media Auction Open: ${region.label} Rights",
          detail = "Free-to-Air, Hybrid Cable & Paywall Streaming (+35–50% fee) bids ready under Media tab."
        )
      )
    }

    if (newBids.isEmpty()) return state to emptyList()
    return state.copy(
      pendingMediaBids = state.pendingMediaBids + newBids,
      newsFeed = (newsItems + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to newsItems
  }

  /**
   * Accepts a regional broadcast auction bid, updating active mediaDeals and club traditionalist satisfaction.
   */
  fun acceptMediaBid(state: GameState, bidId: String): Pair<GameState, String> {
    val bid = state.pendingMediaBids.firstOrNull { it.id == bidId }
      ?: return state to "Broadcast offer is no longer available"

    val deal = RegionalMediaDeal(
      region = bid.region,
      networkName = bid.networkName,
      distribution = bid.distribution,
      annualRightsFee = bid.annualRightsFee,
      yearsRemaining = bid.years,
      popularityMultiplier = bid.popularityMultiplier,
      ratingReachBonus = bid.ratingReachBonus,
      clubTraditionalistDelta = bid.clubTraditionalistDelta
    )

    val nextDeals = state.mediaDeals.toMutableMap().apply { put(bid.region.name, deal) }
    val remainingBids = state.pendingMediaBids.filter { it.region != bid.region }
    val updatedVenues = if (bid.clubTraditionalistDelta != 0) {
      state.venues.map { v ->
        v.copy(boardSatisfaction = (v.boardSatisfaction + bid.clubTraditionalistDelta).coerceIn(0, 100))
      }
    } else state.venues

    val prestigeDelta = when (bid.distribution) {
      BroadcastDistribution.FREE_TO_AIR -> 2
      BroadcastDistribution.HYBRID_CABLE -> 0
      BroadcastDistribution.PAYWALL_STREAMING -> -1
    }
    val ratingLift = when (bid.distribution) {
      BroadcastDistribution.FREE_TO_AIR -> 2
      BroadcastDistribution.HYBRID_CABLE -> 1
      BroadcastDistribution.PAYWALL_STREAMING -> -1
    }

    val deltaStr = if (bid.clubTraditionalistDelta >= 0) "+${bid.clubTraditionalistDelta}" else "${bid.clubTraditionalistDelta}"
    val news = NewsItem(
      id = "n_mdeal_${bid.region.name}_${System.currentTimeMillis() % 100_000}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.FINANCE,
      headline = "${bid.region.label} Deal Signed: ${bid.networkName} (${bid.distribution.shortLabel})",
      detail = "${FinanceEngine.formatMoneyCompact(bid.annualRightsFee)}/yr (${bid.years} yrs) • Reach ${if (bid.ratingReachBonus >= 0) "+" else ""}${bid.ratingReachBonus} • Club Boards $deltaStr."
    )

    return state.copy(
      mediaDeals = nextDeals,
      pendingMediaBids = remainingBids,
      venues = updatedVenues,
      tourPrestige = (state.tourPrestige + prestigeDelta).coerceIn(25, 100),
      lastSeasonMajorRatingAvg = (state.lastSeasonMajorRatingAvg + ratingLift).coerceIn(35, 99),
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Signed ${bid.networkName} for ${bid.region.shortLabel} (${FinanceEngine.formatMoneyCompact(bid.annualRightsFee)}/yr)"
  }

  /**
   * Scans the calendar for weeks containing BOTH a Golf MAJOR_SLAM and a Tennis MAJOR_SLAM.
   * When applyPenalty = true, unpenalized colliding events incur -12 rating cannibalization,
   * windowCollisionCount increments, and active brand renewalSatisfaction drops by 6.
   */
  fun detectWindowCollisions(
    state: GameState,
    applyPenalty: Boolean = false
  ): Pair<GameState, List<WindowCollision>> {
    val activeMajorsByWeek = state.tournaments
      .filter { it.status != EventStatus.COMPLETE && it.tier == EventTier.MAJOR_SLAM }
      .groupBy { it.week }

    val collisions = mutableListOf<WindowCollision>()
    val newlyPenalizedIds = mutableSetOf<String>()

    for ((week, events) in activeMajorsByWeek.entries.sortedBy { it.key }) {
      val golfMajors = events.filter { it.sport == SportType.GOLF }
      val tennisSlams = events.filter { it.sport == SportType.TENNIS }
      if (golfMajors.isNotEmpty() && tennisSlams.isNotEmpty()) {
        val g = golfMajors.first()
        val t = tennisSlams.first()
        collisions.add(WindowCollision(week, g, t))
        if (applyPenalty && (g.windowCollisionPenalty == 0 || t.windowCollisionPenalty == 0)) {
          newlyPenalizedIds.add(g.id)
          newlyPenalizedIds.add(t.id)
        }
      }
    }

    if (!applyPenalty || newlyPenalizedIds.isEmpty()) {
      return state to collisions
    }

    val updatedTourneys = state.tournaments.map { ev ->
      if (ev.id in newlyPenalizedIds) ev.copy(windowCollisionPenalty = 12) else ev
    }
    val activeDealIds = state.activeSponsorDeals.values.filterNotNull().toSet()
    val updatedBrands = state.brands.map { b ->
      if (b.id in activeDealIds) {
        b.copy(renewalSatisfaction = (b.renewalSatisfaction - 6).coerceIn(15, 110))
      } else b
    }
    val newsItems = collisions.filter { it.golfMajor.id in newlyPenalizedIds || it.tennisSlam.id in newlyPenalizedIds }.map { col ->
      NewsItem(
        id = "n_col_w${col.week}_s${state.seasonYear}",
        week = state.currentWeek,
        season = state.seasonYear,
        category = NewsCategory.BOARD,
        headline = "Window Collision Wk ${col.week}: ${col.golfMajor.name} vs. ${col.tennisSlam.name}!",
        detail = "-12 rating cannibalization & -6 sponsor satisfaction. Shift one event under Media → Collisions."
      )
    }
    val updated = state.copy(
      tournaments = updatedTourneys,
      brands = updatedBrands,
      windowCollisionCount = state.windowCollisionCount + newsItems.size,
      newsFeed = (newsItems + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    )
    return updated to collisions
  }

  /**
   * Shifts a tournament forward (or backward if at Week 44) by deltaWeeks to resolve a Major/Slam collision.
   */
  fun shiftTournamentWeek(
    state: GameState,
    tournamentId: String,
    deltaWeeks: Int = 1
  ): Pair<GameState, String> {
    val idx = state.tournaments.indexOfFirst { it.id == tournamentId }
    if (idx < 0) return state to "Tournament not found"
    val target = state.tournaments[idx]
    if (target.status == EventStatus.COMPLETE) return state to "Cannot move a completed event"

    var nextWeek = (target.week + deltaWeeks).coerceIn(1, state.maxWeeks)
    if (nextWeek == target.week) {
      nextWeek = if (target.week >= state.maxWeeks) (target.week - 1).coerceAtLeast(1) else target.week + 1
    }

    val updatedTourneys = state.tournaments.map { t ->
      if (t.id == tournamentId) {
        t.copy(
          week = nextWeek,
          status = if (nextWeek == state.currentWeek) EventStatus.ACTIVE else EventStatus.UPCOMING,
          windowCollisionPenalty = 0
        )
      } else t
    }

    // Also clear penalty on former colliding partner(s) if no longer colliding on target.week
    val stillCollidesOldWeek = updatedTourneys.any {
      it.week == target.week && it.status != EventStatus.COMPLETE && it.tier == EventTier.MAJOR_SLAM && it.sport == target.sport
    }
    val cleanedTourneys = updatedTourneys.map { t ->
      if (t.week == target.week && t.tier == EventTier.MAJOR_SLAM && !stillCollidesOldWeek) {
        t.copy(windowCollisionPenalty = 0)
      } else t
    }.sortedBy { it.week }

    val news = NewsItem(
      id = "n_shift_${target.id}_w$nextWeek",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.BOARD,
      headline = "Schedule Shifted: ${target.name} → Week $nextWeek",
      detail = "Moved from Week ${target.week} to protect Major/Slam broadcast window."
    )
    return state.copy(
      tournaments = cleanedTourneys,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Moved ${target.name} to Week $nextWeek"
  }

  /**
   * Schedules a made-for-TV Dual-Sport Crossover Exhibition pairing 2..4 Golf & Tennis stars.
   * Allowed on open weeks or non-Major weeks; does NOT drain the main purse treasury.
   */
  fun scheduleCrossoverExhibition(
    state: GameState,
    week: Int,
    format: CrossoverFormat,
    golferIds: List<String>,
    tennisPlayerIds: List<String>,
    nameOverride: String? = null
  ): Pair<GameState, String> {
    if (week !in 1..state.maxWeeks) return state to "Select a week between 1 and ${state.maxWeeks}"
    val hasMajorOnWeek = state.tournaments.any { it.week == week && it.tier == EventTier.MAJOR_SLAM && it.status != EventStatus.COMPLETE }
    if (hasMajorOnWeek) return state to "Cannot schedule a crossover during a Major/Slam week"
    if (state.scheduledCrossovers.any { it.week == week && it.status == "SCHEDULED" }) {
      return state to "Week $week already hosts a scheduled crossover night"
    }
    val pairCount = minOf(golferIds.size, tennisPlayerIds.size)
    if (pairCount !in 2..4 || golferIds.distinct().size < pairCount || tennisPlayerIds.distinct().size < pairCount) {
      return state to "Select 2 to 4 unique Golf & Tennis star pairings"
    }

    val playerById = state.players.associateBy { it.id }
    val pairings = (0 until pairCount).map { i ->
      val g = playerById[golferIds[i]]
      val t = playerById[tennisPlayerIds[i]]
      val countryBonus = if (g != null && t != null && g.countryCode == t.countryCode) 10 else 0
      val moraleAvg = if (g != null && t != null) (g.morale + t.morale) / 2 else 74
      val chemistry = (54 + countryBonus + ((moraleAvg - 65) / 2)).coerceIn(40, 96)
      CrossoverPairing(
        golferId = golferIds[i],
        tennisPlayerId = tennisPlayerIds[i],
        chemistry = chemistry,
        exhibitionScore = 0
      )
    }

    val name = nameOverride?.trim()?.takeIf { it.isNotEmpty() }
      ?: "Gilded Lights: ${format.shortLabel} (Wk $week)"
    val exhibition = CrossoverExhibition(
      id = "xov_s${state.seasonYear}_w${week}_${System.currentTimeMillis() % 10_000}",
      week = week,
      name = name,
      format = format,
      pairings = pairings,
      status = "SCHEDULED"
    )
    val news = NewsItem(
      id = "n_xov_sch_${exhibition.id}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.BOARD,
      headline = "Crossover Booked: $name",
      detail = "${pairings.size} Golf-Tennis star duos • ${format.label} • Prime-time Week $week (zero purse drain)."
    )

    return state.copy(
      scheduledCrossovers = (listOf(exhibition) + state.scheduledCrossovers).sortedBy { it.week },
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Scheduled $name for Week $week!"
  }

  /**
   * Simulates a Dual-Sport Crossover Exhibition using Golf (drivingDistance + putting + clutch)
   * and Tennis (serve + movement + popularity). Grants +6 popularity, -8 rivalTourTemptation,
   * and +3 regular-season momentum lift into lastSeasonMajorRatingAvg.
   */
  fun simulateCrossoverExhibition(
    state: GameState,
    exhibitionId: String,
    rng: Random = Random.Default
  ): Pair<GameState, String> {
    val ex = state.scheduledCrossovers.firstOrNull { it.id == exhibitionId }
      ?: return state to "Crossover exhibition not found"
    if (ex.status == "COMPLETED") return state to "Exhibition already completed"

    val playerById = state.players.associateBy { it.id }
    val scoredPairings = ex.pairings.map { pair ->
      val g = playerById[pair.golferId]
      val t = playerById[pair.tennisPlayerId]
      val gDist = g?.golfRatings?.drivingDistance ?: 78
      val gPutt = g?.golfRatings?.putting ?: 78
      val gClutch = g?.golfRatings?.clutch ?: 78
      val tServe = t?.tennisRatings?.serve ?: 78
      val tMove = t?.tennisRatings?.movement ?: 78
      val popAvg = ((g?.starPower ?: 72) + (t?.starPower ?: 72)) / 2.0

      val rawScore = (gDist * 0.22 + gPutt * 0.22 + gClutch * 0.18 +
        tServe * 0.20 + tMove * 0.16 + popAvg * 0.18 +
        pair.chemistry * 0.12 + rng.nextDouble(-6.0, 9.5))
      pair.copy(exhibitionScore = rawScore.roundToInt().coerceIn(55, 130))
    }

    val winIdx = scoredPairings.indices.maxByOrNull { scoredPairings[it].exhibitionScore } ?: 0
    val winningPair = scoredPairings[winIdx]
    val winnerLabel = "${playerById[winningPair.golferId]?.name ?: "Golfer"} & ${playerById[winningPair.tennisPlayerId]?.name ?: "Tennis Pro"}"

    val participantIds = scoredPairings.flatMap { listOf(it.golferId, it.tennisPlayerId) }.toSet()
    val avgPop = state.players.filter { it.id in participantIds }.map { it.starPower }.average().takeIf { !it.isNaN() } ?: 75.0
    val reachBonus = state.mediaDeals.values.sumOf { it.ratingReachBonus } * 0.15
    val popMult = RankingsEconomyEngine.regionalPopularityMultiplier(state)
    val rivalMult = RivalTourEngine.tvShareMultiplier(state)
    val tvRating = (((4.2 + (avgPop - 65.0) * 0.14 + reachBonus) * popMult * rivalMult)).coerceIn(2.2, 14.5)
    val tvRatingRounded = (tvRating * 10).roundToInt() / 10.0
    val charityRaised = ((650_000L + (avgPop * 16_000L).toLong() + rng.nextLong(150_000L, 450_000L)) / 10_000L) * 10_000L

    val updatedPlayers = state.players.map { p ->
      if (p.id in participantIds) {
        p.copy(
          starPower = (p.starPower + 6).coerceAtMost(100),
          rivalTourTemptation = (p.rivalTourTemptation - 8).coerceAtLeast(0),
          morale = (p.morale + 4).coerceAtMost(100)
        )
      } else p
    }

    val completed = ex.copy(
      pairings = scoredPairings,
      status = "COMPLETED",
      winningPairIndex = winIdx,
      tvRatingGenerated = tvRatingRounded,
      charityRaised = charityRaised
    )
    val updatedExhibitions = state.scheduledCrossovers.map { if (it.id == ex.id) completed else it }

    val news = NewsItem(
      id = "n_xov_win_${ex.id}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.BOARD,
      headline = "Crossover Smash: $winnerLabel Win ${ex.format.shortLabel}!",
      detail = "TV ${tvRatingRounded}M • Raised ${FinanceEngine.formatMoneyCompact(charityRaised)} for charity • Stars +6 pop, -8 rival risk."
    )

    return state.copy(
      players = updatedPlayers,
      scheduledCrossovers = updatedExhibitions,
      lastSeasonMajorRatingAvg = (state.lastSeasonMajorRatingAvg + 3).coerceIn(35, 99),
      tourPrestige = (state.tourPrestige + 1).coerceAtMost(100),
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "$winnerLabel win ${ex.format.shortLabel}! TV ${tvRatingRounded}M"
  }

  fun distributionSummary(d: BroadcastDistribution): String = when (d) {
    BroadcastDistribution.FREE_TO_AIR -> "Max Reach • Traditionalist Boost"
    BroadcastDistribution.HYBRID_CABLE -> "Balanced Rights & Reach"
    BroadcastDistribution.PAYWALL_STREAMING -> "+35–50% Fee • Lower Reach"
  }
}
