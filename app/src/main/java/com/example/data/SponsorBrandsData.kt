package com.example.data

import com.example.model.BrandCategory
import com.example.model.Player
import com.example.model.SponsorBrand
import com.example.model.SportType

/**
 * Seeds 9 fictionalized prestige brands across Golf Clubs/Balls, Tennis Racquets/Strings,
 * and Luxury Apparel — blending heritage traditionalists with aggressive upstart challengers.
 */
object SponsorBrandsData {

  fun seedBrands(players: List<Player> = emptyList()): List<SponsorBrand> {
    val golfers = players.filter { it.sport == SportType.GOLF }.map { it.id }
    val tennisPros = players.filter { it.sport == SportType.TENNIS }.map { it.id }
    val allIds = players.map { it.id }

    fun sliceRoundRobin(ids: List<String>, bucket: Int, buckets: Int = 3): List<String> =
      ids.filterIndexed { idx, _ -> idx % buckets == bucket }

    return listOf(
      // Golf Clubs & Balls (3)
      SponsorBrand(
        id = "br_st_andrew_forge",
        name = "Caledonia Forged",
        category = BrandCategory.GOLF_CLUBS_BALLS,
        prestige = 5,
        annualOffer = 6_400_000L,
        signingBonus = 2_200_000L,
        contractYears = 3,
        strictness = 88,
        moraleModifier = 2,
        signatureStatBonus = 1,
        signedPlayerIds = sliceRoundRobin(golfers, 0)
      ),
      SponsorBrand(
        id = "br_apex_aero",
        name = "Apex Aero Golf",
        category = BrandCategory.GOLF_CLUBS_BALLS,
        prestige = 4,
        annualOffer = 8_200_000L,
        signingBonus = 3_800_000L,
        contractYears = 2,
        strictness = 42,
        moraleModifier = 5,
        signatureStatBonus = 2,
        signedPlayerIds = sliceRoundRobin(golfers, 1)
      ),
      SponsorBrand(
        id = "br_velo_strike",
        name = "VeloStrike Labs",
        category = BrandCategory.GOLF_CLUBS_BALLS,
        prestige = 3,
        annualOffer = 9_600_000L,
        signingBonus = 5_200_000L,
        contractYears = 2,
        strictness = 22,
        moraleModifier = 7,
        signatureStatBonus = 2,
        signedPlayerIds = sliceRoundRobin(golfers, 2)
      ),

      // Tennis Racquets & Strings (3)
      SponsorBrand(
        id = "br_wimbly_wood",
        name = "Harrow & Crown",
        category = BrandCategory.TENNIS_RACQUETS_STRINGS,
        prestige = 5,
        annualOffer = 6_100_000L,
        signingBonus = 2_000_000L,
        contractYears = 3,
        strictness = 84,
        moraleModifier = 2,
        signatureStatBonus = 1,
        signedPlayerIds = sliceRoundRobin(tennisPros, 0)
      ),
      SponsorBrand(
        id = "br_stratos_carbon",
        name = "Stratos Carbon",
        category = BrandCategory.TENNIS_RACQUETS_STRINGS,
        prestige = 4,
        annualOffer = 7_900_000L,
        signingBonus = 3_500_000L,
        contractYears = 2,
        strictness = 48,
        moraleModifier = 5,
        signatureStatBonus = 2,
        signedPlayerIds = sliceRoundRobin(tennisPros, 1)
      ),
      SponsorBrand(
        id = "br_pulse_poly",
        name = "Pulse Poly Tech",
        category = BrandCategory.TENNIS_RACQUETS_STRINGS,
        prestige = 3,
        annualOffer = 9_100_000L,
        signingBonus = 4_900_000L,
        contractYears = 2,
        strictness = 25,
        moraleModifier = 6,
        signatureStatBonus = 2,
        signedPlayerIds = sliceRoundRobin(tennisPros, 2)
      ),

      // Luxury Apparel (3)
      SponsorBrand(
        id = "br_maison_savile",
        name = "Maison Savile",
        category = BrandCategory.LUXURY_APPAREL,
        prestige = 5,
        annualOffer = 7_200_000L,
        signingBonus = 3_000_000L,
        contractYears = 3,
        strictness = 91,
        moraleModifier = 3,
        signatureStatBonus = 1,
        signedPlayerIds = sliceRoundRobin(allIds, 0)
      ),
      SponsorBrand(
        id = "br_solstice_club",
        name = "Solstice Atelier",
        category = BrandCategory.LUXURY_APPAREL,
        prestige = 4,
        annualOffer = 8_800_000L,
        signingBonus = 4_200_000L,
        contractYears = 2,
        strictness = 50,
        moraleModifier = 6,
        signatureStatBonus = 1,
        signedPlayerIds = sliceRoundRobin(allIds, 1)
      ),
      SponsorBrand(
        id = "br_nova_kinetic",
        name = "Nova Kinetic",
        category = BrandCategory.LUXURY_APPAREL,
        prestige = 3,
        annualOffer = 10_400_000L,
        signingBonus = 5_800_000L,
        contractYears = 2,
        strictness = 20,
        moraleModifier = 8,
        signatureStatBonus = 2,
        signedPlayerIds = sliceRoundRobin(allIds, 2)
      )
    )
  }

  fun initialActiveDeals(): Map<String, String?> = mapOf(
    BrandCategory.GOLF_CLUBS_BALLS.name to "br_st_andrew_forge",
    BrandCategory.TENNIS_RACQUETS_STRINGS.name to "br_stratos_carbon",
    BrandCategory.LUXURY_APPAREL.name to null // Open bidding war on Day 1!
  )
}
