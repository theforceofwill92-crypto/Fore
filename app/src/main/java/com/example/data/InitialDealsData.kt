package com.example.data

import com.example.model.BroadcastDeal
import com.example.model.DealTier
import com.example.model.SponsorDeal

object InitialDealsData {

  fun createBroadcastDeals(): List<BroadcastDeal> = listOf(
    BroadcastDeal(
      id = "bd_albion",
      networkName = "Meridian Sports Network",
      tier = DealTier.NATIONAL,
      coverage = "DUAL",
      weeklyFee = 1_450_000L,
      dualBundleBonus = 320_000L,
      prestigeRequirement = 55,
      audienceReachMillions = 14.2,
      approvalModifier = 2,
      weeksRemaining = 14,
      totalWeeks = 14,
      isActive = true
    ),
    BroadcastDeal(
      id = "bd_green_tv",
      networkName = "Fairway & Green TV",
      tier = DealTier.REGIONAL,
      coverage = "GOLF",
      weeklyFee = 680_000L,
      dualBundleBonus = 0L,
      prestigeRequirement = 45,
      audienceReachMillions = 6.4,
      approvalModifier = 1,
      weeksRemaining = 10,
      totalWeeks = 10,
      isActive = true
    ),
    BroadcastDeal(
      id = "bd_euro_court",
      networkName = "Continental Court HD",
      tier = DealTier.NATIONAL,
      coverage = "TENNIS",
      weeklyFee = 920_000L,
      dualBundleBonus = 0L,
      prestigeRequirement = 62,
      audienceReachMillions = 9.8,
      approvalModifier = 2,
      weeksRemaining = 16,
      totalWeeks = 16,
      isActive = false
    ),
    BroadcastDeal(
      id = "bd_aurelia",
      networkName = "Aurelia Global Streaming",
      tier = DealTier.GLOBAL,
      coverage = "DUAL",
      weeklyFee = 2_350_000L,
      dualBundleBonus = 580_000L,
      prestigeRequirement = 76,
      audienceReachMillions = 29.5,
      approvalModifier = 4,
      weeksRemaining = 20,
      totalWeeks = 20,
      isActive = false
    ),
    BroadcastDeal(
      id = "bd_crown",
      networkName = "Crown Sovereign Broadcast",
      tier = DealTier.FLAGSHIP,
      coverage = "DUAL",
      weeklyFee = 3_400_000L,
      dualBundleBonus = 900_000L,
      prestigeRequirement = 86,
      audienceReachMillions = 44.0,
      approvalModifier = 6,
      weeksRemaining = 24,
      totalWeeks = 24,
      isActive = false
    )
  )

  fun createSponsors(): List<SponsorDeal> = listOf(
    SponsorDeal(
      id = "sp_chronos",
      brandName = "Chronos Genève",
      sector = "Horology",
      weeklyFee = 480_000L,
      approvalRequirement = 50,
      moraleBonus = 1,
      prestigeBonus = 2,
      weeksRemaining = 16,
      isActive = true
    ),
    SponsorDeal(
      id = "sp_alder",
      brandName = "Alder Private Wealth",
      sector = "Banking",
      weeklyFee = 620_000L,
      approvalRequirement = 68,
      moraleBonus = 0,
      prestigeBonus = 3,
      weeksRemaining = 12,
      isActive = false
    ),
    SponsorDeal(
      id = "sp_veloce",
      brandName = "Veloce Grand Touring",
      sector = "Automotive",
      weeklyFee = 750_000L,
      approvalRequirement = 74,
      moraleBonus = 2,
      prestigeBonus = 4,
      weeksRemaining = 18,
      isActive = false
    ),
    SponsorDeal(
      id = "sp_solaris",
      brandName = "Solaris Club Aviation",
      sector = "Charter Travel",
      weeklyFee = 910_000L,
      approvalRequirement = 82,
      moraleBonus = 4,
      prestigeBonus = 5,
      weeksRemaining = 20,
      isActive = false
    )
  )
}
