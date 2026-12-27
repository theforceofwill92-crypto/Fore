package com.example.engine

import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.Tournament
import com.example.model.Venue
import com.example.model.WeeklyFinanceEntry
import kotlin.math.roundToInt

data class EventRevenueTelemetry(
  val attendance: Int,
  val gateRevenue: Long,
  val tvRating: Double
)

object FinanceEngine {

  fun estimateEventRevenue(
    tournament: Tournament,
    venue: Venue,
    state: GameState
  ): EventRevenueTelemetry {
    val tierDemand = when (tournament.tier) {
      EventTier.TOUR_500 -> 0.76
      EventTier.TEAM_CUP -> 0.90
      EventTier.SIGNATURE_1000 -> 0.92
      EventTier.MAJOR_SLAM -> 1.00
    }
    val pricePenalty = (1.0 - (venue.ticketMultiplier - 1.0) * 0.42).coerceIn(0.55, 1.18)
    val fillRate = (tierDemand * pricePenalty * (0.85 + state.tourPrestige / 450.0)).coerceIn(0.45, 0.99)
    val attendance = (venue.effectiveCapacity * fillRate).roundToInt()

    val avgTicket = when (tournament.tier) {
      EventTier.TOUR_500 -> 110.0
      EventTier.TEAM_CUP -> 195.0
      EventTier.SIGNATURE_1000 -> 185.0
      EventTier.MAJOR_SLAM -> 295.0
    }
    val baseGate = attendance * avgTicket * venue.ticketMultiplier
    val hospitalityBonus = baseGate * 0.34 * venue.hospitalityYield
    val gateRevenue = ((baseGate + hospitalityBonus) * tournament.charterGateMultiplier).toLong()

    val reachBoost = (state.totalBroadcastReach / 20.0).coerceIn(0.5, 3.0)
    val tvRatingRaw = (((2.2 + (venue.broadcastQuality / 38.0) + (tournament.tier.prestigeBonus * 0.28)) * reachBoost * 0.75) -
      (tournament.charterTvRatingPenalty * 0.35) -
      (tournament.windowCollisionPenalty * 0.28)) * RivalTourEngine.tvShareMultiplier(state)
    val tvRating = tvRatingRaw.coerceIn(0.8, 14.8)

    return EventRevenueTelemetry(
      attendance = attendance,
      gateRevenue = gateRevenue,
      tvRating = (tvRating * 10).roundToInt() / 10.0
    )
  }

  fun buildWeeklyEntry(
    state: GameState,
    eventGateIncome: Long,
    eventPurseExpense: Long,
    endingTreasury: Long
  ): WeeklyFinanceEntry {
    val broadcastIncome = state.weeklyBroadcastIncome
    val hospitalityIncome = RankingsEconomyEngine.weeklyCorporateHospitality(state)
    val sponsorIncome = state.weeklySponsorIncome
    val venueUpkeep = state.weeklyVenueUpkeep
    val tourOps = state.weeklyTourOps
    val net = (broadcastIncome + hospitalityIncome + eventGateIncome + sponsorIncome) - (eventPurseExpense + venueUpkeep + tourOps)
    return WeeklyFinanceEntry(
      week = state.currentWeek,
      season = state.seasonYear,
      broadcastIncome = broadcastIncome,
      hospitalityIncome = hospitalityIncome,
      gateIncome = eventGateIncome,
      sponsorIncome = sponsorIncome,
      purseExpense = eventPurseExpense,
      venueUpkeep = venueUpkeep,
      tourOps = tourOps,
      netCashflow = net,
      endingTreasury = endingTreasury
    )
  }

  fun formatMoneyCompact(amount: Long): String {
    val abs = kotlin.math.abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
      abs >= 1_000_000L -> String.format("%s$%.2fM", sign, abs / 1_000_000.0)
      abs >= 1_000L -> String.format("%s$%dK", sign, abs / 1_000L)
      else -> "$sign$$abs"
    }
  }

  fun formatMoneyExact(amount: Long): String {
    val abs = kotlin.math.abs(amount)
    val sign = if (amount < 0) "-" else ""
    return "$sign$${"%,d".format(abs)}"
  }
}
