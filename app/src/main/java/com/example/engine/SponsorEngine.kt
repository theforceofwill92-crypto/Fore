package com.example.engine

import com.example.data.SponsorBrandsData
import com.example.model.BrandCategory
import com.example.model.BrandDefectionEvent
import com.example.model.BrandRenewalTalk
import com.example.model.CommissionerDecision
import com.example.model.DecisionOption
import com.example.model.DefectionReason
import com.example.model.DefectionStatus
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.NewsCategory
import com.example.model.NewsItem
import com.example.model.Player
import com.example.model.RenewalConcessionDemand
import com.example.model.RenewalDecision
import com.example.model.RenewalStatus
import com.example.model.SponsorBid
import com.example.model.SponsorBrand
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Equipment & Apparel Brand exclusivity bidding wars engine with cross-system crisis strictness
 * hooks and star player brand defection negotiations.
 */
object SponsorEngine {

  /**
   * Ensures saves created prior to v5 have the 9 seeded prestige brands, initial deals,
   * and per-player endorsedBrandIds hydrated cleanly.
   */
  fun ensureBrandsHydrated(state: GameState): GameState {
    val withBrands = if (state.brands.isEmpty()) {
      val seeded = SponsorBrandsData.seedBrands(state.players)
      val initialDeals = SponsorBrandsData.initialActiveDeals()
      generateSponsorBiddingWar(
        state.copy(brands = seeded, activeSponsorDeals = initialDeals),
        BrandCategory.LUXURY_APPAREL
      ).first
    } else state

    val needsPlayerSync = withBrands.players.any { it.endorsedBrandIds.isEmpty() }
    return if (needsPlayerSync) {
      withBrands.copy(players = syncPlayerEndorsementsFromBrands(withBrands.players, withBrands.brands))
    } else withBrands
  }

  fun syncPlayerEndorsementsFromBrands(
    players: List<Player>,
    brands: List<SponsorBrand>
  ): List<Player> {
    return players.map { p ->
      if (p.endorsedBrandIds.isNotEmpty()) return@map p
      val map = mutableMapOf<String, String?>()
      BrandCategory.entries.forEach { cat ->
        map[cat.name] = brands.firstOrNull { it.category == cat && p.id in it.signedPlayerIds }?.id
      }
      p.copy(endorsedBrandIds = map)
    }
  }

  fun generateSponsorBiddingWar(
    state: GameState,
    targetCategory: BrandCategory? = null,
    rng: Random = Random.Default
  ): Pair<GameState, String> {
    val working = if (state.brands.isEmpty()) {
      state.copy(brands = SponsorBrandsData.seedBrands(state.players))
    } else state

    val openCategory = targetCategory
      ?: BrandCategory.entries.firstOrNull { working.activeSponsorDeals[it.name] == null }
      ?: BrandCategory.entries[rng.nextInt(BrandCategory.entries.size)]

    val candidates = working.brands.filter { it.category == openCategory }
    if (candidates.isEmpty()) return working to "No brands available for ${openCategory.label}"

    val avgStarPower = if (working.players.isEmpty()) 72.0 else working.players.map { it.starPower }.average()
    val marketScale = (0.85 + (working.commissionerApproval / 220.0) + (avgStarPower / 320.0)).coerceIn(0.85, 1.48)

    val clauses = listOf(
      "Exclusive Tour Ball & Bag Rights",
      "Mandatory Major Championship Kit",
      "Global Broadcast Logo Placement",
      "Center Court Signage & Strings"
    )
    val newBids = candidates.mapIndexed { idx, brand ->
      val satisfactionFactor = (brand.renewalSatisfaction / 100.0).coerceIn(0.75, 1.10)
      val feeRaw = brand.annualOffer * marketScale * satisfactionFactor * (0.94 + rng.nextDouble() * 0.16)
      val bonusRaw = brand.signingBonus * marketScale * satisfactionFactor * (0.92 + rng.nextDouble() * 0.18)
      SponsorBid(
        id = "bid_${brand.id}_s${working.seasonYear}_w${working.currentWeek}_$idx",
        brandId = brand.id,
        category = openCategory,
        annualFee = ((feeRaw / 50_000.0).roundToLong() * 50_000L).coerceAtLeast(1_500_000L),
        signingBonus = ((bonusRaw / 50_000.0).roundToLong() * 50_000L).coerceAtLeast(500_000L),
        years = brand.contractYears,
        exclusivityClause = clauses[(idx + openCategory.ordinal) % clauses.size],
        expiresWeek = (working.currentWeek + 4).coerceAtMost(working.maxWeeks)
      )
    }

    val remainingOtherBids = working.pendingSponsorBids.filter { it.category != openCategory }
    val news = NewsItem(
      id = "n_bidwar_${openCategory.name}_${System.currentTimeMillis()}",
      week = working.currentWeek,
      season = working.seasonYear,
      category = NewsCategory.FINANCE,
      headline = "Bidding War Opens: ${openCategory.label}",
      detail = "${newBids.size} prestige suppliers submitted competing exclusive offers. Review under Brands & Gear."
    )

    return working.copy(
      pendingSponsorBids = remainingOtherBids + newBids,
      newsFeed = (listOf(news) + working.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Opened ${openCategory.label} bidding war (${newBids.size} offers)"
  }

  fun acceptSponsorBid(state: GameState, bidId: String): Pair<GameState, String> {
    val bid = state.pendingSponsorBids.firstOrNull { it.id == bidId }
      ?: return state to "Offer is no longer available"
    val brand = state.brands.firstOrNull { it.id == bid.brandId }
      ?: return state to "Brand not found"

    val updatedBrands = state.brands.map { b ->
      if (b.id == brand.id) {
        b.copy(
          annualOffer = bid.annualFee,
          signingBonus = bid.signingBonus,
          contractYears = bid.years,
          yearsRemaining = bid.years,
          renewalSatisfaction = 100,
          activeConcession = RenewalConcessionDemand.NONE
        )
      } else b
    }
    val nextDeals = state.activeSponsorDeals.toMutableMap().apply {
      put(bid.category.name, brand.id)
    }
    val nextDefectionsByCat = state.defectionCountByCategory.toMutableMap().apply {
      put(bid.category.name, 0)
    }
    val nextConcessions = state.activeConcessionsByCategory.toMutableMap().apply {
      remove(bid.category.name)
    }
    val nextRenewals = state.activeBrandRenewals.filterNot { it.category == bid.category && it.status == RenewalStatus.OPEN }
    val nextBids = state.pendingSponsorBids.filter { it.category != bid.category }
    val nextTreasury = state.treasury + bid.signingBonus
    val nextPrestige = (state.tourPrestige + (brand.prestige - 3)).coerceIn(25, 100)
    val nextPlayers = state.players.map { p ->
      val moraleShift = if (p.id in brand.signedPlayerIds) brand.moraleModifier else (brand.moraleModifier / 3)
      p.copy(morale = (p.morale + moraleShift).coerceIn(20, 100))
    }

    val news = NewsItem(
      id = "n_brand_sign_${brand.id}_${System.currentTimeMillis()}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.FINANCE,
      headline = "Signed Exclusive Deal: ${brand.name} (${bid.category.shortLabel})",
      detail = "${FinanceEngine.formatMoneyCompact(bid.annualFee)}/yr • ${FinanceEngine.formatMoneyCompact(bid.signingBonus)} signing bonus deposited into Treasury."
    )

    return state.copy(
      treasury = nextTreasury,
      tourPrestige = nextPrestige,
      players = nextPlayers,
      brands = updatedBrands,
      activeSponsorDeals = nextDeals,
      pendingSponsorBids = nextBids,
      activeBrandRenewals = nextRenewals,
      defectionCountByCategory = nextDefectionsByCat,
      activeConcessionsByCategory = nextConcessions,
      treasuryHistory = (state.treasuryHistory + (nextTreasury / 1_000_000.0)).takeLast(20),
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "Locked in ${brand.name}! +${FinanceEngine.formatMoneyCompact(bid.signingBonus)} bonus"
  }

  fun triggerCounterOffer(
    state: GameState,
    bidId: String,
    rng: Random = Random.Default
  ): Pair<GameState, String> {
    val bid = state.pendingSponsorBids.firstOrNull { it.id == bidId }
      ?: return state to "Offer expired"
    val brand = state.brands.firstOrNull { it.id == bid.brandId }
      ?: return state to "Brand not found"

    val walkAwayChance = (0.16 + (brand.strictness / 210.0) - (state.commissionerApproval / 420.0)).coerceIn(0.14, 0.58)
    val walkedAway = rng.nextDouble() < walkAwayChance

    return if (walkedAway) {
      val remaining = state.pendingSponsorBids.filter { it.id != bid.id }
      val news = NewsItem(
        id = "n_bid_walk_${brand.id}_${System.currentTimeMillis()}",
        week = state.currentWeek,
        season = state.seasonYear,
        category = NewsCategory.FINANCE,
        headline = "${brand.name} Walks Away From Counter-Offer!",
        detail = "Execs balked at the +15% demand and withdrew their ${bid.category.shortLabel} exclusivity proposal."
      )
      state.copy(
        pendingSponsorBids = remaining,
        newsFeed = (listOf(news) + state.newsFeed).take(40),
        lastSavedTimestamp = System.currentTimeMillis()
      ) to "${brand.name} walked away from the table!"
    } else {
      val raisedFee = ((bid.annualFee * 1.15) / 50_000.0).roundToLong() * 50_000L
      val raisedBonus = ((bid.signingBonus * 1.15) / 50_000.0).roundToLong() * 50_000L
      val updated = state.pendingSponsorBids.map { b ->
        if (b.id == bid.id) b.copy(annualFee = raisedFee, signingBonus = raisedBonus) else b
      }
      val news = NewsItem(
        id = "n_bid_raise_${brand.id}_${System.currentTimeMillis()}",
        week = state.currentWeek,
        season = state.seasonYear,
        category = NewsCategory.FINANCE,
        headline = "${brand.name} Accepts +15% Counter!",
        detail = "Raised to ${FinanceEngine.formatMoneyCompact(raisedFee)}/yr with ${FinanceEngine.formatMoneyCompact(raisedBonus)} bonus."
      )
      state.copy(
        pendingSponsorBids = updated,
        newsFeed = (listOf(news) + state.newsFeed).take(40),
        lastSavedTimestamp = System.currentTimeMillis()
      ) to "${brand.name} matched +15% (${FinanceEngine.formatMoneyCompact(raisedFee)}/yr)!"
    }
  }

  /**
   * Evaluates whether marquee stars (worldRank <= 12 or starPower >= 75) tied to the tour's active
   * supplier request a defection to a rival brand in the same category.
   */
  fun evaluatePlayerDefections(
    state: GameState,
    rollbackTriggered: Boolean = false,
    rng: Random = Random.Default
  ): Pair<GameState, NewsItem?> {
    if (state.brands.isEmpty()) return state to null
    val pendingPlayerIds = state.pendingDefections.filter { it.status == DefectionStatus.PENDING }.map { it.playerId }.toSet()
    if (pendingPlayerIds.size >= 3) return state to null

    val eligibleStars = state.players.filter { p ->
      !p.retired &&
        p.id !in pendingPlayerIds &&
        (p.worldRank <= 12 || p.starPower >= 75)
    }

    for (star in eligibleStars.shuffled(rng)) {
      for (category in BrandCategory.entries) {
        val tourBrand = state.brandForCategory(category) ?: continue
        val currentBrandId = star.endorsedBrandIds[category.name]
        if (currentBrandId != tourBrand.id) continue

        val rollbackActive = rollbackTriggered || state.equipmentRollbackActive || state.isRuleEnacted(com.example.model.RuleId.GOLF_BALL_ROLLBACK)
        val distanceBomberRisk = if (rollbackActive && (star.golfRatings?.drivingDistance ?: 0) >= 86) 14.0 else 0.0
        val riskScore = (100 - star.brandLoyalty) * 0.25 +
          (100 - star.morale) * 0.30 +
          tourBrand.strictness * 0.25 +
          (if (rollbackActive) 32.0 else 0.0) +
          distanceBomberRisk
        val chance = (riskScore / 260.0).coerceIn(0.04, 0.78)

        if (rng.nextDouble() < chance) {
          val rivalBrand = state.brands
            .filter { it.category == category && it.id != tourBrand.id }
            .maxByOrNull { it.signingBonus + it.signatureStatBonus * 500_000L } ?: continue

          val reason = when {
            rollbackTriggered || state.equipmentRollbackActive -> DefectionReason.EQUIPMENT_ROLLBACK
            star.morale < 65 -> DefectionReason.LOW_MORALE
            rivalBrand.prestige > tourBrand.prestige -> DefectionReason.PRESTIGE_JUMP
            else -> DefectionReason.BETTER_MONEY
          }
          val baseBuyout = (850_000L + (star.starPower * 12_000L)).coerceIn(950_000L, 2_500_000L)
          val capActive = state.activeConcessionsByCategory[category.name] == RenewalConcessionDemand.CAP_DEFECTIONS.name
          val buyout = if (capActive) ((baseBuyout * 1.35) / 10_000.0).roundToLong() * 10_000L else baseBuyout
          val event = BrandDefectionEvent(
            id = "def_${star.id}_${category.name}_w${state.currentWeek}_${System.currentTimeMillis() % 10000}",
            week = state.currentWeek,
            playerId = star.id,
            fromBrandId = tourBrand.id,
            toBrandId = rivalBrand.id,
            category = category,
            buyoutFee = buyout,
            reason = reason,
            status = DefectionStatus.PENDING
          )
          val news = NewsItem(
            id = "n_def_${event.id}",
            week = state.currentWeek,
            season = state.seasonYear,
            category = NewsCategory.FINANCE,
            headline = "Brand Defection Request: ${star.name} → ${rivalBrand.name}",
            detail = "${reason.label} • Buyout offer ${FinanceEngine.formatMoneyCompact(buyout)}. Rule under Brands & Gear."
          )
          return state.copy(
            pendingDefections = listOf(event) + state.pendingDefections,
            newsFeed = (listOf(news) + state.newsFeed).take(40),
            lastSavedTimestamp = System.currentTimeMillis()
          ) to news
        }
      }
    }
    return state to null
  }

  /**
   * Commissioner ruling on a star's request to break away from the tour's official supplier.
   */
  fun resolveBrandDefection(
    state: GameState,
    defectionId: String,
    ruling: DefectionStatus
  ): Pair<GameState, String> {
    val req = state.pendingDefections.firstOrNull { it.id == defectionId && it.status == DefectionStatus.PENDING }
      ?: return state to "Defection request not found"
    val player = state.players.firstOrNull { it.id == req.playerId }
      ?: return state to "Player not found"
    val fromBrand = state.brands.firstOrNull { it.id == req.fromBrandId }
    val toBrand = state.brands.firstOrNull { it.id == req.toBrandId }
      ?: return state to "Target brand not found"

    val remainingPending = state.pendingDefections.filter { it.id != req.id }

    return when (ruling) {
      DefectionStatus.APPROVED_WITH_FEE -> {
        val nextBrands = state.brands.map { b ->
          when (b.id) {
            req.fromBrandId -> b.copy(
              signedPlayerIds = b.signedPlayerIds.filter { it != req.playerId },
              renewalSatisfaction = (b.renewalSatisfaction - 10).coerceIn(50, 110)
            )
            req.toBrandId -> b.copy(
              signedPlayerIds = (b.signedPlayerIds + req.playerId).distinct()
            )
            else -> b
          }
        }
        val nextPlayers = state.players.map { p ->
          if (p.id == req.playerId) {
            val nextMap = p.endorsedBrandIds.toMutableMap().apply { put(req.category.name, req.toBrandId) }
            p.copy(
              endorsedBrandIds = nextMap,
              morale = (p.morale + 8).coerceAtMost(100),
              brandLoyalty = (p.brandLoyalty - 10).coerceAtLeast(15)
            )
          } else p
        }
        val news = NewsItem(
          id = "n_def_app_${req.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.FINANCE,
          headline = "${player.name} Cleared for ${toBrand.name} (+${FinanceEngine.formatMoneyCompact(req.buyoutFee)} Fee)",
          detail = "${fromBrand?.name ?: "Incumbent"} renewal satisfaction slipped -10."
        )
        val nextDefCounts = state.defectionCountByCategory.toMutableMap().apply {
          put(req.category.name, (this[req.category.name] ?: 0) + 1)
        }
        state.copy(
          treasury = state.treasury + req.buyoutFee,
          brands = nextBrands,
          players = nextPlayers,
          pendingDefections = remainingPending,
          defectionCountByCategory = nextDefCounts,
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "Approved defection • Collected ${FinanceEngine.formatMoneyCompact(req.buyoutFee)}"
      }

      DefectionStatus.WAIVED -> {
        val nextBrands = state.brands.map { b ->
          when (b.id) {
            req.fromBrandId -> b.copy(signedPlayerIds = b.signedPlayerIds.filter { it != req.playerId })
            req.toBrandId -> b.copy(signedPlayerIds = (b.signedPlayerIds + req.playerId).distinct())
            else -> b
          }
        }
        val nextPlayers = state.players.map { p ->
          if (p.id == req.playerId) {
            val nextMap = p.endorsedBrandIds.toMutableMap().apply { put(req.category.name, req.toBrandId) }
            p.copy(
              endorsedBrandIds = nextMap,
              morale = (p.morale + 12).coerceAtMost(100),
              rivalTourTemptation = (p.rivalTourTemptation - 8).coerceAtLeast(0),
              brandLoyalty = (p.brandLoyalty + 6).coerceAtMost(100)
            )
          } else p
        }
        val news = NewsItem(
          id = "n_def_waive_${req.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.BOARD,
          headline = "Buyout Waived: ${player.name} Signs With ${toBrand.name}",
          detail = "Commissioner goodwill lifts approval +4 and star morale +12."
        )
        val nextDefCounts = state.defectionCountByCategory.toMutableMap().apply {
          put(req.category.name, (this[req.category.name] ?: 0) + 1)
        }
        state.copy(
          commissionerApproval = (state.commissionerApproval + 4).coerceAtMost(100),
          brands = nextBrands,
          players = nextPlayers,
          pendingDefections = remainingPending,
          defectionCountByCategory = nextDefCounts,
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "Waived clause! ${player.name} thrilled (+4 approval)"
      }

      DefectionStatus.BLOCKED -> {
        val nextBrands = state.brands.map { b ->
          if (b.id == req.fromBrandId) b.copy(renewalSatisfaction = (b.renewalSatisfaction + 5).coerceAtMost(110)) else b
        }
        val nextPlayers = state.players.map { p ->
          if (p.id == req.playerId) {
            p.copy(
              morale = (p.morale - 15).coerceAtLeast(15),
              rivalTourTemptation = (p.rivalTourTemptation + 12).coerceAtMost(100),
              brandLoyalty = (p.brandLoyalty - 18).coerceAtLeast(10)
            )
          } else p
        }
        val news = NewsItem(
          id = "n_def_blk_${req.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.BOARD,
          headline = "${player.name}'s Move to ${toBrand.name} BLOCKED",
          detail = "Exclusivity enforced for ${fromBrand?.name ?: "supplier"}. Player morale -15, rival risk +12."
        )
        state.copy(
          brands = nextBrands,
          players = nextPlayers,
          pendingDefections = remainingPending,
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "Blocked defection • ${player.name} frustrated (-15 morale)"
      }

      DefectionStatus.PENDING -> state to "Select a valid ruling"
    }
  }

  fun applyBrandCrisisHook(
    state: GameState,
    decision: CommissionerDecision,
    option: DecisionOption
  ): Pair<GameState, NewsItem?> {
    val text = "${decision.title} ${decision.description}".lowercase()
    val relevantCategory = when {
      listOf("ball", "rollback", "equipment", "club").any { it in text } -> BrandCategory.GOLF_CLUBS_BALLS
      listOf("racquet", "string", "tension").any { it in text } -> BrandCategory.TENNIS_RACQUETS_STRINGS
      listOf("dress", "apparel", "attire", "kit", "uniform").any { it in text } -> BrandCategory.LUXURY_APPAREL
      else -> return state to null
    }
    val activeBrand = state.brandForCategory(relevantCategory) ?: return state to null
    val enforcedRulebook = listOf("bifurcate", "enforce", "ban", "strict", "adopt", "traditional", "audit").any {
      it in option.id.lowercase() || it in option.label.lowercase()
    }

    val deltaCash: Long
    val headline: String
    val detail: String
    if (activeBrand.strictness >= 65) {
      if (enforcedRulebook) {
        deltaCash = 1_100_000L
        headline = "${activeBrand.name} Rewards Rulebook Enforcement (+$1.1M)"
        detail = "Heritage supplier praised your strict ruling on ${relevantCategory.shortLabel} standards."
      } else {
        deltaCash = -650_000L
        headline = "${activeBrand.name} Fines Standards Relaxation (-$650K)"
        detail = "Strict partner withheld a heritage compliance bonus."
      }
    } else {
      if (enforcedRulebook) {
        deltaCash = -900_000L
        headline = "${activeBrand.name} Threatens Sponsorship Pull (-$900K)"
        detail = "Challenger gear brand protested restrictions on its flagship innovation."
      } else {
        deltaCash = 950_000L
        headline = "${activeBrand.name} Backs Innovation With Bonus (+$950K)"
        detail = "Your open equipment stance energized ${activeBrand.name}'s marketing campaign."
      }
    }

    val news = NewsItem(
      id = "n_brhook_${activeBrand.id}_${System.currentTimeMillis()}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.FINANCE,
      headline = headline,
      detail = detail
    )
    val ruleDelta = if (enforcedRulebook) 1 else -1
    val updated = state.copy(
      treasury = state.treasury + deltaCash,
      equipmentRollbackActive = state.equipmentRollbackActive || (relevantCategory == BrandCategory.GOLF_CLUBS_BALLS && enforcedRulebook),
      rulebookEnforcementsThisSeason = state.rulebookEnforcementsThisSeason + ruleDelta,
      newsFeed = (listOf(news) + state.newsFeed).take(40)
    )
    return updated to news
  }

  /**
   * Computes 0..100 Major / Grand Slam TV rating index from completed majors this season,
   * weighted by host venue condition, participating star popularity, and commissioner approval.
   */
  fun computeMajorTvRatingAvg(state: GameState): Int {
    val completedMajors = state.tournaments.filter { it.tier == EventTier.MAJOR_SLAM && it.status == EventStatus.COMPLETE }
    if (completedMajors.isEmpty()) {
      val fallback = (54 + (state.commissionerApproval * 0.25) + (state.tourPrestige * 0.14)).toInt()
      return fallback.coerceIn(45, 92)
    }
    val mediaReachAdj = if (state.mediaDeals.isEmpty()) 0.0 else state.mediaDeals.values.map { it.ratingReachBonus }.average() * 0.65
    val autoLinesBonus = if (state.isRuleEnacted(com.example.model.RuleId.ELECTRONIC_LINE_CALLING)) 2.0 else 0.0
    val hasBannedStars = state.players.any { it.onRivalTour && it.bannedFromMajors }
    val rivalMajorDrag = if (hasBannedStars) state.rivalTour.tvShareStealPct * 0.45 else 0.0
    val scores = completedMajors.map { t ->
      val venueCond = state.venueById(t.venueId)?.conditionScore ?: 78
      val participantIds = (t.golfLeaderboard.map { it.playerId } + t.tennisMatches.flatMap { listOf(it.playerAId, it.playerBId) }).toSet()
      val avgStar = if (participantIds.isNotEmpty()) {
        state.players.filter { it.id in participantIds }.map { it.starPower }.average()
      } else {
        state.players.filter { !it.retired && it.sport == t.sport }.map { it.starPower }.average().takeIf { !it.isNaN() } ?: 72.0
      }
      val raw = (t.tvRating * 5.2).coerceIn(28.0, 52.0) * 0.45 +
        venueCond * 0.20 +
        avgStar * 0.20 +
        state.commissionerApproval * 0.15
      (raw + 14.0 + mediaReachAdj + autoLinesBonus - rivalMajorDrag - t.charterTvRatingPenalty - t.windowCollisionPenalty).toInt().coerceIn(35, 99)
    }
    return scores.average().toInt().coerceIn(35, 99)
  }

  /**
   * Runs at Week 44 off-season rollover. Decrements active supplier term lengths and opens
   * multi-year BrandRenewalTalk negotiations for every deal entering its final year (yearsRemaining <= 1).
   */
  fun evaluateContractRenewals(state: GameState): Pair<GameState, List<NewsItem>> {
    if (state.brands.isEmpty()) return state to emptyList()
    val majorRating = computeMajorTvRatingAvg(state)
    val openCategories = state.activeBrandRenewals.filter { it.status == RenewalStatus.OPEN }.map { it.category }.toSet()
    val newTalks = mutableListOf<BrandRenewalTalk>()
    val renewalNews = mutableListOf<NewsItem>()

    val updatedBrands = state.brands.map { brand ->
      val isActive = state.activeSponsorDeals[brand.category.name] == brand.id
      if (!isActive) brand else brand.copy(yearsRemaining = (brand.yearsRemaining - 1).coerceAtLeast(0))
    }

    for (category in BrandCategory.entries) {
      val activeBrandId = state.activeSponsorDeals[category.name] ?: continue
      if (category in openCategories) continue
      val brand = updatedBrands.firstOrNull { it.id == activeBrandId } ?: continue
      if (brand.yearsRemaining > 1) continue

      val defections = state.defectionCountByCategory[category.name] ?: 0
      val defectionPenalty = defections * (if (brand.strictness >= 70) 14 else 10)
      val rulebookAdj = state.rulebookEnforcementsThisSeason * (if (brand.strictness >= 65) 4 else -2)
      val satisfaction = (75 + (majorRating - 65) - defectionPenalty + rulebookAdj).coerceIn(10, 100)

      val feeFactor = (0.78 + (satisfaction / 215.0)).coerceIn(0.78, 1.28)
      val proposedFee = ((brand.annualOffer * feeFactor) / 50_000.0).roundToLong() * 50_000L
      val proposedBonus = ((brand.signingBonus * feeFactor) / 50_000.0).roundToLong() * 50_000L
      val proposedYears = when {
        satisfaction >= 85 -> 4
        satisfaction >= 65 -> 3
        else -> 2
      }
      val concession = when {
        defections >= 2 -> RenewalConcessionDemand.CAP_DEFECTIONS
        satisfaction < 60 && brand.strictness >= 60 -> RenewalConcessionDemand.STRICTER_GEAR_RULES
        satisfaction < 60 -> RenewalConcessionDemand.EXTRA_MAJOR_LOGO
        else -> RenewalConcessionDemand.NONE
      }

      val talk = BrandRenewalTalk(
        id = "ren_${brand.id}_s${state.seasonYear}",
        brandId = brand.id,
        category = category,
        seasonYear = state.seasonYear,
        priorAnnualFee = brand.annualOffer,
        proposedAnnualFee = proposedFee.coerceAtLeast(1_500_000L),
        proposedSigningBonus = proposedBonus.coerceAtLeast(500_000L),
        proposedYears = proposedYears,
        defectionsDuringTerm = defections,
        majorTvRatingAvg = majorRating,
        sponsorSatisfaction = satisfaction,
        concessionDemand = concession,
        status = RenewalStatus.OPEN
      )
      newTalks += talk

      val demandNote = if (concession != RenewalConcessionDemand.NONE) " Demand: ${concession.label}." else ""
      renewalNews += NewsItem(
        id = "n_ren_${talk.id}",
        week = 1,
        season = state.seasonYear + 1,
        category = NewsCategory.FINANCE,
        headline = "Renewal Talks Open: ${brand.name} (${category.shortLabel})",
        detail = "Major TV Avg $majorRating • Defections $defections • Satisfaction $satisfaction/100.$demandNote"
      )
    }

    val syncedBrands = updatedBrands.map { b ->
      val matchedTalk = newTalks.firstOrNull { it.brandId == b.id }
      if (matchedTalk != null) b.copy(renewalSatisfaction = matchedTalk.sponsorSatisfaction) else b
    }

    val updated = state.copy(
      brands = syncedBrands,
      lastSeasonMajorRatingAvg = majorRating,
      rulebookEnforcementsThisSeason = 0,
      activeBrandRenewals = state.activeBrandRenewals.filter { it.status == RenewalStatus.OPEN } + newTalks
    )
    return updated to renewalNews
  }

  /**
   * Resolves an open multi-year brand contract renewal negotiation.
   */
  fun resolveBrandRenewal(
    state: GameState,
    renewalId: String,
    decision: RenewalDecision,
    rng: Random = Random.Default
  ): Pair<GameState, String> {
    val talk = state.activeBrandRenewals.firstOrNull { it.id == renewalId && it.status == RenewalStatus.OPEN }
      ?: return state to "Renewal talk not found"
    val brand = state.brands.firstOrNull { it.id == talk.brandId }
      ?: return state to "Brand not found"

    val remainingTalks = state.activeBrandRenewals.filter { it.id != talk.id }

    return when (decision) {
      RenewalDecision.ACCEPT_TERMS -> {
        val nextConcessions = state.activeConcessionsByCategory.toMutableMap().apply {
          if (talk.concessionDemand != RenewalConcessionDemand.NONE) {
            put(talk.category.name, talk.concessionDemand.name)
          } else {
            remove(talk.category.name)
          }
        }
        val nextDefections = state.defectionCountByCategory.toMutableMap().apply {
          put(talk.category.name, 0)
        }
        val nextBrands = state.brands.map { b ->
          if (b.id == brand.id) {
            val strictBoost = if (talk.concessionDemand == RenewalConcessionDemand.STRICTER_GEAR_RULES) 8 else 0
            b.copy(
              annualOffer = talk.proposedAnnualFee,
              signingBonus = talk.proposedSigningBonus,
              contractYears = talk.proposedYears,
              yearsRemaining = talk.proposedYears,
              strictness = (b.strictness + strictBoost).coerceAtMost(99),
              renewalSatisfaction = 100,
              activeConcession = talk.concessionDemand
            )
          } else b
        }
        val prestigeDelta = if (talk.concessionDemand == RenewalConcessionDemand.EXTRA_MAJOR_LOGO) 1 else 0
        val nextTreasury = state.treasury + talk.proposedSigningBonus
        val news = NewsItem(
          id = "n_ren_sig_${talk.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.FINANCE,
          headline = "Renewed: ${brand.name} (${talk.proposedYears}-Yr Extension)",
          detail = "${FinanceEngine.formatMoneyCompact(talk.proposedAnnualFee)}/yr • ${FinanceEngine.formatMoneyCompact(talk.proposedSigningBonus)} bonus" +
            if (talk.concessionDemand != RenewalConcessionDemand.NONE) " • Concession: ${talk.concessionDemand.label}" else "."
        )
        state.copy(
          treasury = nextTreasury,
          tourPrestige = (state.tourPrestige + prestigeDelta).coerceAtMost(100),
          brands = nextBrands,
          activeBrandRenewals = remainingTalks,
          defectionCountByCategory = nextDefections,
          activeConcessionsByCategory = nextConcessions,
          treasuryHistory = (state.treasuryHistory + (nextTreasury / 1_000_000.0)).takeLast(20),
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "Signed ${brand.name} for ${talk.proposedYears} years (+${FinanceEngine.formatMoneyCompact(talk.proposedSigningBonus)})"
      }

      RenewalDecision.COUNTER_FOR_MORE -> {
        val succeeds = talk.sponsorSatisfaction >= 70 || talk.majorTvRatingAvg >= 80
        if (succeeds) {
          val raisedFee = ((talk.proposedAnnualFee * 1.12) / 50_000.0).roundToLong() * 50_000L
          val nextDefections = state.defectionCountByCategory.toMutableMap().apply { put(talk.category.name, 0) }
          val nextConcessions = state.activeConcessionsByCategory.toMutableMap().apply { remove(talk.category.name) }
          val nextBrands = state.brands.map { b ->
            if (b.id == brand.id) {
              b.copy(
                annualOffer = raisedFee,
                signingBonus = talk.proposedSigningBonus,
                contractYears = talk.proposedYears,
                yearsRemaining = talk.proposedYears,
                renewalSatisfaction = 96,
                activeConcession = RenewalConcessionDemand.NONE
              )
            } else b
          }
          val nextTreasury = state.treasury + talk.proposedSigningBonus
          val news = NewsItem(
            id = "n_ren_cnt_ok_${talk.id}",
            week = state.currentWeek,
            season = state.seasonYear,
            category = NewsCategory.FINANCE,
            headline = "${brand.name} Accepts +12% Counter & Drops Demands!",
            detail = "Locked ${FinanceEngine.formatMoneyCompact(raisedFee)}/yr for ${talk.proposedYears} yrs."
          )
          state.copy(
            treasury = nextTreasury,
            brands = nextBrands,
            activeBrandRenewals = remainingTalks,
            defectionCountByCategory = nextDefections,
            activeConcessionsByCategory = nextConcessions,
            treasuryHistory = (state.treasuryHistory + (nextTreasury / 1_000_000.0)).takeLast(20),
            newsFeed = (listOf(news) + state.newsFeed).take(40),
            lastSavedTimestamp = System.currentTimeMillis()
          ) to "Counter succeeded! ${brand.name} raised to ${FinanceEngine.formatMoneyCompact(raisedFee)}/yr"
        } else {
          val nextDeals = state.activeSponsorDeals.toMutableMap().apply { put(talk.category.name, null) }
          val nextConcessions = state.activeConcessionsByCategory.toMutableMap().apply { remove(talk.category.name) }
          val nextDefections = state.defectionCountByCategory.toMutableMap().apply { put(talk.category.name, 0) }
          val walkedNews = NewsItem(
            id = "n_ren_walk_${talk.id}",
            week = state.currentWeek,
            season = state.seasonYear,
            category = NewsCategory.FINANCE,
            headline = "${brand.name} Walks Away From Renewal Counter!",
            detail = "Low leverage (Sat ${talk.sponsorSatisfaction} / TV ${talk.majorTvRatingAvg}). Open bidding war triggered for ${talk.category.shortLabel}."
          )
          val vacated = state.copy(
            activeSponsorDeals = nextDeals,
            activeBrandRenewals = remainingTalks,
            defectionCountByCategory = nextDefections,
            activeConcessionsByCategory = nextConcessions,
            newsFeed = (listOf(walkedNews) + state.newsFeed).take(40),
            lastSavedTimestamp = System.currentTimeMillis()
          )
          val (withWar, _) = generateSponsorBiddingWar(vacated, talk.category, rng)
          withWar to "${brand.name} walked away! Open bidding war launched."
        }
      }

      RenewalDecision.DECLINE_TO_MARKET -> {
        val nextDeals = state.activeSponsorDeals.toMutableMap().apply { put(talk.category.name, null) }
        val nextConcessions = state.activeConcessionsByCategory.toMutableMap().apply { remove(talk.category.name) }
        val nextDefections = state.defectionCountByCategory.toMutableMap().apply { put(talk.category.name, 0) }
        val endedNews = NewsItem(
          id = "n_ren_mkt_${talk.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.FINANCE,
          headline = "Tour Tests Open Market for ${talk.category.label}",
          detail = "Parted ways cleanly with ${brand.name} and invited rival suppliers to bid."
        )
        val vacated = state.copy(
          activeSponsorDeals = nextDeals,
          activeBrandRenewals = remainingTalks,
          defectionCountByCategory = nextDefections,
          activeConcessionsByCategory = nextConcessions,
          newsFeed = (listOf(endedNews) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        )
        val (withWar, _) = generateSponsorBiddingWar(vacated, talk.category, rng)
        withWar to "Opened ${talk.category.shortLabel} to rival bidders!"
      }
    }
  }

  fun brandSummary(brand: SponsorBrand): String {
    val style = when {
      brand.strictness >= 70 -> "Heritage Traditionalist"
      brand.strictness >= 40 -> "Balanced Flagship"
      else -> "Aggressive Challenger"
    }
    return "$style • ${brand.prestige}★ • +${brand.signatureStatBonus} Stat Bonus"
  }
}
