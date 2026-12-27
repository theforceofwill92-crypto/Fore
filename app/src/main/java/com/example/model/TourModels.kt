package com.example.model

enum class SportType(val label: String) {
  GOLF("Golf"),
  TENNIS("Tennis")
}

enum class TourDivision(val label: String) {
  MENS("Men's"),
  WOMENS("Women's"),
  COMBINED("Combined")
}

enum class TourFocus(val label: String, val tagline: String) {
  GOLF_ONLY("Golf Only", "12 championship links & parkland events"),
  TENNIS_ONLY("Tennis Only", "12 Grand Slam, clay, grass & hard events"),
  DUAL_COMMISSIONER("Dual Tour", "Full 24-event unified Golf & Tennis calendar")
}

enum class StartingEra(val label: String, val tagline: String) {
  TRADITIONAL_PURIST("Traditional Purist", "High prestige • Low rival risk • Tighter treasury"),
  MODERN_STREAMING("Modern Streaming", "Balanced cashflow • Live digital reach bonus"),
  GLOBAL_SUPER_TOUR("Global Super Tour", "Huge treasury & purses • High breakaway pressure")
}

enum class CommissionerArchetype(val label: String, val tagline: String) {
  PLAYERS_CHAMPION("Player's Champion", "+8 morale • Lower rival temptation • +4 approval"),
  CORPORATE_MOGUL("Corporate Mogul", "+$6M treasury • Stronger commercial leverage"),
  RULEBOOK_TRADITIONALIST("Rulebook Traditionalist", "+6 prestige • Lower scandal risk across tour")
}

enum class GolfFormat(val label: String) {
  STROKE_PLAY("Stroke Play"),
  MATCH_PLAY("Match Play")
}

enum class TennisSurface(val label: String) {
  CLAY("Clay"),
  GRASS("Grass"),
  HARD("Hard")
}

enum class TennisFormat(val label: String, val setsToWin: Int) {
  BEST_OF_3("Best of 3", 2),
  BEST_OF_5("Best of 5", 3)
}

enum class VenueStyle(val label: String, val mappedSurface: TennisSurface? = null) {
  LINKS("Links"),
  PARKLAND("Parkland"),
  DESERT("Desert"),
  CLAY("Clay", TennisSurface.CLAY),
  GRASS("Grass", TennisSurface.GRASS),
  HARD("Hard", TennisSurface.HARD),
  INDOOR_HARD("Indoor Hard", TennisSurface.HARD)
}

enum class EventTier(val label: String, val pointsMultiplier: Double, val prestigeBonus: Int) {
  TOUR_500("Tour 500", 1.0, 3),
  SIGNATURE_1000("Signature 1000", 1.85, 7),
  TEAM_CUP("Team Cup", 1.5, 6),
  MAJOR_SLAM("Major / Slam", 3.0, 12)
}

enum class EventStatus(val label: String) {
  UPCOMING("Upcoming"),
  ACTIVE("Live Now"),
  COMPLETE("Complete")
}

enum class DealTier(val label: String) {
  REGIONAL("Regional"),
  NATIONAL("National"),
  GLOBAL("Global"),
  FLAGSHIP("Flagship")
}

enum class DecisionCategory(val label: String) {
  BROADCAST("Broadcast"),
  PLAYER_RELATIONS("Players"),
  VENUE_OPS("Venue Ops"),
  INTEGRITY("Integrity"),
  SPONSORSHIP("Commercial"),
  RIVAL_TOUR("Rival Tour")
}

enum class NewsCategory(val label: String) {
  GOLF("GOLF"),
  TENNIS("TENNIS"),
  FINANCE("FINANCE"),
  BOARD("BOARD"),
  VENUE("CLUB")
}

enum class AppTab(val label: String) {
  HQ("HQ"),
  TOUR("Tour"),
  MEDIA("Media"),
  RULES("Rules"),
  RIVAL("Rival"),
  CLUBS("Clubs"),
  FINANCE("Finance"),
  LEGACY("Legacy")
}

enum class UpgradeType(val label: String) {
  TURF("Turf & Surface"),
  STADIUM("Gallery & Stands"),
  BROADCAST("Broadcast Rig"),
  HOSPITALITY("Hospitality Suites")
}

data class GolfRatings(
  val drivingDistance: Int, // 50..99
  val drivingAccuracy: Int, // 50..99
  val approach: Int,        // 50..99
  val shortGame: Int,       // 50..99
  val putting: Int,         // 50..99
  val clutch: Int           // 50..99
) {
  val overall: Int
    get() = (
      drivingDistance * 0.16 +
        drivingAccuracy * 0.16 +
        approach * 0.22 +
        shortGame * 0.16 +
        putting * 0.18 +
        clutch * 0.12
      ).toInt()
}

data class TennisRatings(
  val serve: Int,       // 50..99
  val forehand: Int,    // 50..99
  val backhand: Int,    // 50..99
  val returnGame: Int,  // 50..99
  val movement: Int,    // 50..99
  val clayRating: Int,  // 50..99
  val grassRating: Int, // 50..99
  val hardRating: Int   // 50..99
) {
  val overall: Int
    get() = (
      serve * 0.17 +
        forehand * 0.15 +
        backhand * 0.13 +
        returnGame * 0.17 +
        movement * 0.14 +
        ((clayRating + grassRating + hardRating) / 3.0) * 0.24
      ).toInt()

  fun surfaceRating(surface: TennisSurface): Int = when (surface) {
    TennisSurface.CLAY -> clayRating
    TennisSurface.GRASS -> grassRating
    TennisSurface.HARD -> hardRating
  }
}

data class Player(
  val id: String,
  val name: String,
  val countryCode: String,
  val sport: SportType,
  val division: TourDivision = TourDivision.MENS,
  val archetype: String = "All-Rounder",
  val age: Int,
  val worldRank: Int = 1,
  val previousWorldRank: Int = worldRank,
  val morale: Int,                  // 0..100
  val stamina: Int,                 // 0..100 (inverse of fatigue)
  val fatigue: Int = 10,            // 0..100
  val scandalRisk: Int = 12,        // 0..100
  val starPower: Int,               // 0..100 (popularity)
  val rivalTourTemptation: Int = 18,// 0..100
  val retired: Boolean = false,
  val hallOfFame: Boolean = false,
  val seasonPoints: Int = 0,
  val seasonEarnings: Long = 0L,
  val careerEarnings: Long = 0L,
  val seasonWins: Int = 0,
  val majorsWon: Int = 0,
  val weeksAtWorldNo1: Int = 0,
  val recentForm: Int = 0,          // -10..10
  val golfRatings: GolfRatings? = null,
  val tennisRatings: TennisRatings? = null,
  val endorsedBrandIds: Map<String, String?> = emptyMap(),
  val brandLoyalty: Int = 72,       // 0..100
  val suspendedWeeksRemaining: Int = 0,
  val onRivalTour: Boolean = false,
  val bannedFromMajors: Boolean = false,
  val reentryFineDue: Long = 0L,
  val wonMajorLegs: List<MajorLegKey> = emptyList(),
  val majorLegWinCounts: Map<String, Int> = emptyMap()
) {
  val rankDelta: Int
    get() = previousWorldRank - worldRank

  val overallRating: Int
    get() = when (sport) {
      SportType.GOLF -> golfRatings?.overall ?: 75
      SportType.TENNIS -> tennisRatings?.overall ?: 75
    }
}

data class Venue(
  val id: String,
  val name: String,
  val city: String,
  val countryCode: String,
  val supportsGolf: Boolean,
  val supportsTennis: Boolean,
  val surfaceOrStyle: VenueStyle = VenueStyle.PARKLAND,
  val primarySurface: TennisSurface? = surfaceOrStyle.mappedSurface,
  val prestigeStars: Int = 4, // 1..5 stars
  val par: Int = 72,
  val baseCapacity: Int,
  val prestige: Int, // 0..100
  val weeklyMaintenance: Long,
  val turfLevel: Int, // 1..5
  val stadiumLevel: Int, // 1..5
  val broadcastLevel: Int, // 1..5
  val hospitalityLevel: Int, // 1..5
  val ticketMultiplier: Double = 1.0,
  val eventsHosted: Int = 0,
  val lifetimeRevenue: Long = 0L,
  val boardSatisfaction: Int = 72,
  val charterStrictness: Int = 55,
  val defaultGolfSetup: GolfSetupSpec? = null,
  val defaultTennisSetup: TennisSetupSpec? = null
) {
  val effectiveCapacity: Int
    get() = (baseCapacity * (1.0 + (stadiumLevel - 1) * 0.18)).toInt()

  val conditionScore: Int
    get() = (64 + (turfLevel * 7)).coerceIn(50, 99)

  val broadcastQuality: Int
    get() = (58 + (broadcastLevel * 8)).coerceIn(50, 99)

  val hospitalityYield: Double
    get() = 1.0 + (hospitalityLevel - 1) * 0.28

  fun levelFor(type: UpgradeType): Int = when (type) {
    UpgradeType.TURF -> turfLevel
    UpgradeType.STADIUM -> stadiumLevel
    UpgradeType.BROADCAST -> broadcastLevel
    UpgradeType.HOSPITALITY -> hospitalityLevel
  }

  fun upgradeCost(type: UpgradeType): Long {
    val current = levelFor(type)
    if (current >= 5) return 0L
    val base = when (type) {
      UpgradeType.TURF -> 450_000L
      UpgradeType.STADIUM -> 1_100_000L
      UpgradeType.BROADCAST -> 720_000L
      UpgradeType.HOSPITALITY -> 880_000L
    }
    return (base * (1.0 + (current - 1) * 0.55) * (0.85 + prestige / 250.0)).toLong()
  }
}

data class BroadcastDeal(
  val id: String,
  val networkName: String,
  val tier: DealTier,
  val coverage: String, // "DUAL", "GOLF", "TENNIS"
  val weeklyFee: Long,
  val dualBundleBonus: Long,
  val prestigeRequirement: Int,
  val audienceReachMillions: Double,
  val approvalModifier: Int,
  val weeksRemaining: Int,
  val totalWeeks: Int,
  val isActive: Boolean = false
) {
  val isDualSport: Boolean get() = coverage == "DUAL"
}

data class SponsorDeal(
  val id: String,
  val brandName: String,
  val sector: String,
  val weeklyFee: Long,
  val approvalRequirement: Int,
  val moraleBonus: Int,
  val prestigeBonus: Int,
  val weeksRemaining: Int,
  val isActive: Boolean = false
)

data class GolfRoundScore(
  val roundNumber: Int,
  val holes: List<Int>,
  val totalStrokes: Int,
  val toPar: Int
)

data class GolfPlayerResult(
  val playerId: String,
  val playerName: String,
  val countryCode: String,
  val rounds: List<GolfRoundScore>,
  val totalStrokes: Int,
  val toPar: Int,
  val madeCut: Boolean,
  val position: Int,
  val birdies: Int,
  val eagles: Int,
  val pars: Int = 0,
  val bogeys: Int,
  val doubleBogeys: Int = 0,
  val earnings: Long,
  val pointsAwarded: Int,
  val playoffHoles: Int = 0,
  val matchPlayWins: Int = 0,
  val eliminatedRound: String = ""
)

data class GolfMatchPlayBout(
  val roundLabel: String,
  val playerAId: String,
  val playerAName: String,
  val playerBId: String,
  val playerBName: String,
  val winnerId: String,
  val resultLabel: String
)

data class TennisSetScore(
  val setNumber: Int,
  val gamesA: Int,
  val gamesB: Int,
  val tiebreakA: Int? = null,
  val tiebreakB: Int? = null
) {
  fun formatted(): String = if (tiebreakA != null && tiebreakB != null) {
    val loserTb = minOf(tiebreakA, tiebreakB)
    "$gamesA-$gamesB($loserTb)"
  } else {
    "$gamesA-$gamesB"
  }
}

data class TennisMatch(
  val id: String,
  val roundLabel: String,
  val playerAId: String,
  val playerAName: String,
  val playerBId: String,
  val playerBName: String,
  val seedA: Int,
  val seedB: Int,
  val sets: List<TennisSetScore>,
  val winnerId: String,
  val winnerName: String,
  val acesA: Int,
  val acesB: Int,
  val winnersA: Int,
  val winnersB: Int,
  val unforcedA: Int,
  val unforcedB: Int,
  val breakPointsWonA: Int = 0,
  val breakPointsOppA: Int = 0,
  val breakPointsWonB: Int = 0,
  val breakPointsOppB: Int = 0,
  val durationMinutes: Int,
  val isCompleted: Boolean = true
)

data class Tournament(
  val id: String,
  val name: String,
  val week: Int, // 1..44
  val sport: SportType,
  val division: TourDivision = TourDivision.COMBINED,
  val tier: EventTier,
  val venueId: String,
  val purse: Long,
  val winnerPoints: Int = 500,
  val status: EventStatus = EventStatus.UPCOMING,
  val golfFormat: GolfFormat = GolfFormat.STROKE_PLAY,
  val enableCut: Boolean = true,
  val coursePar: Int = 72,
  val weatherLabel: String = "Clear & Mild",
  val weatherModifier: Double = 0.0,
  val currentRound: Int = 0,
  val playoffSummary: String = "",
  val holePars: List<Int> = listOf(4, 4, 3, 5, 4, 3, 4, 5, 4, 4, 4, 3, 5, 4, 5, 3, 4, 4),
  val tennisSurface: TennisSurface = TennisSurface.HARD,
  val tennisFormat: TennisFormat = TennisFormat.BEST_OF_3,
  val tennisCurrentRoundLabel: String = "",
  val championId: String? = null,
  val championName: String? = null,
  val runnerUpName: String? = null,
  val attendance: Int = 0,
  val gateRevenue: Long = 0L,
  val tvRating: Double = 0.0,
  val golfLeaderboard: List<GolfPlayerResult> = emptyList(),
  val golfMatchPlayBouts: List<GolfMatchPlayBout> = emptyList(),
  val tennisMatches: List<TennisMatch> = emptyList(),
  val activeGolfSetup: GolfSetupSpec? = null,
  val activeTennisSetup: TennisSetupSpec? = null,
  val alternateVenueId: String? = null,
  val charterGateMultiplier: Double = 1.0,
  val charterTvRatingPenalty: Int = 0,
  val charterRelocated: Boolean = false,
  val windowCollisionPenalty: Int = 0,
  val majorLegKey: MajorLegKey? = null
)

data class DecisionOption(
  val id: String,
  val label: String,
  val summary: String,
  val treasuryDelta: Long,
  val approvalDelta: Int,
  val moraleDelta: Int,
  val rivalTourTemptationDelta: Int = 0,
  val prestigeDelta: Int = 0,
  val newsHeadline: String
)

data class CommissionerDecision(
  val id: String,
  val title: String,
  val description: String,
  val category: DecisionCategory,
  val weekCreated: Int,
  val options: List<DecisionOption>
)

data class NewsItem(
  val id: String,
  val week: Int,
  val season: Int,
  val category: NewsCategory,
  val headline: String,
  val detail: String
)

data class WeeklyFinanceEntry(
  val week: Int,
  val season: Int,
  val broadcastIncome: Long,
  val hospitalityIncome: Long = 0L,
  val gateIncome: Long,
  val sponsorIncome: Long,
  val purseExpense: Long,
  val venueUpkeep: Long,
  val tourOps: Long,
  val netCashflow: Long,
  val endingTreasury: Long
)

data class SeasonSnapshot(
  val seasonYear: Int,
  val endingTreasury: Long,
  val endingApproval: Int,
  val golfChampion: String,
  val tennisChampion: String,
  val totalRevenue: Long,
  val totalPurses: Long,
  val broadcastReach: Double
)

data class SeasonBroadcastOffer(
  val id: String,
  val title: String,
  val summary: String,
  val weeklyFeeDelta: Long,
  val reachBonusMillions: Double,
  val approvalDelta: Int,
  val prestigeDelta: Int
)

enum class TeamSide(val label: String, val squadName: String) {
  BLUE_CREST("Blue Crest", "Team Atlantic"),
  GOLD_SOVEREIGN("Gold Sovereign", "Team World")
}

enum class TeamCupSessionFormat(val label: String, val isDoubles: Boolean) {
  FOURSOMES("Foursomes", true),
  FOUR_BALL("Four-Ball", true),
  GOLF_SINGLES("Singles", false),
  TENNIS_DOUBLES("Doubles", true),
  TENNIS_SINGLES("Singles", false)
}

data class TeamCupMatch(
  val id: String,
  val day: Int, // 1, 2, or 3
  val format: TeamCupSessionFormat,
  val pointValue: Double,
  val sideAPlayerIds: List<String>,
  val sideBPlayerIds: List<String>,
  val status: String = "SCHEDULED", // SCHEDULED, COMPLETE
  val resultText: String = "",
  val winnerSide: TeamSide? = null, // null when TIED or SCHEDULED
  val pairingChemistryBonus: Int = 0,
  val pairingChemistryScore: Int? = null,
  val isGrudgeMatch: Boolean = false,
  val rivalryHeat: Int = 0,
  val rivalryHeadline: String = ""
)

data class TeamCupState(
  val tournamentId: String,
  val sport: SportType,
  val targetPoints: Double,
  val blueScore: Double = 0.0,
  val goldScore: Double = 0.0,
  val blueCaptainName: String = "Capt. Sinclair",
  val goldCaptainName: String = "Capt. Morales",
  val blueRosterIds: List<String> = emptyList(),
  val goldRosterIds: List<String> = emptyList(),
  val matches: List<TeamCupMatch> = emptyList(),
  val activeDay: Int = 1,
  val tiebreakTriggered: Boolean = false
)

enum class BrandCategory(val label: String, val shortLabel: String) {
  GOLF_CLUBS_BALLS("Golf Clubs & Balls", "Golf Gear"),
  TENNIS_RACQUETS_STRINGS("Tennis Racquets & Strings", "Tennis Gear"),
  LUXURY_APPAREL("Luxury Apparel", "Apparel")
}

data class SponsorBrand(
  val id: String,
  val name: String,
  val category: BrandCategory,
  val prestige: Int, // 1..5
  val annualOffer: Long,
  val signingBonus: Long,
  val contractYears: Int,
  val strictness: Int, // 0..100
  val moraleModifier: Int,
  val signatureStatBonus: Int,
  val signedPlayerIds: List<String> = emptyList(),
  val renewalSatisfaction: Int = 100,
  val yearsRemaining: Int = contractYears,
  val activeConcession: RenewalConcessionDemand = RenewalConcessionDemand.NONE
)

data class PairingChemistry(
  val id: String,
  val sport: SportType,
  val side: TeamSide,
  val playerAId: String,
  val playerBId: String,
  val matchesPlayed: Int = 0,
  val wins: Int = 0,
  val ties: Int = 0,
  val losses: Int = 0,
  val chemistryScore: Int = 50 // 0..100
)

data class RivalryRecord(
  val id: String,
  val sport: SportType,
  val playerAId: String,
  val playerBId: String,
  val meetings: Int = 0,
  val playerAWins: Int = 0,
  val playerBWins: Int = 0,
  val ties: Int = 0,
  val heatLevel: Int = 20, // 0..100
  val lastResultText: String = "",
  val isGrudgeMatch: Boolean = false
)

enum class DefectionReason(val label: String) {
  BETTER_MONEY("Bigger Deal"),
  EQUIPMENT_ROLLBACK("Equipment Ban"),
  LOW_MORALE("Low Morale"),
  PRESTIGE_JUMP("Prestige Jump")
}

enum class DefectionStatus(val label: String) {
  PENDING("Pending"),
  APPROVED_WITH_FEE("Approved + Fee"),
  WAIVED("Waived"),
  BLOCKED("Blocked")
}

data class BrandDefectionEvent(
  val id: String,
  val week: Int,
  val playerId: String,
  val fromBrandId: String,
  val toBrandId: String,
  val category: BrandCategory,
  val buyoutFee: Long,
  val reason: DefectionReason,
  val status: DefectionStatus = DefectionStatus.PENDING
)

data class SponsorBid(
  val id: String,
  val brandId: String,
  val category: BrandCategory,
  val annualFee: Long,
  val signingBonus: Long,
  val years: Int,
  val exclusivityClause: String,
  val expiresWeek: Int
)

enum class RenewalConcessionDemand(val label: String) {
  NONE("None"),
  CAP_DEFECTIONS("Cap Defections (+35% Buyout)"),
  STRICTER_GEAR_RULES("Stricter Gear Rules"),
  EXTRA_MAJOR_LOGO("Extra Major Logo")
}

enum class RenewalStatus(val label: String) {
  OPEN("Open"),
  SIGNED("Signed"),
  WALKED_AWAY("Walked Away")
}

enum class RenewalDecision {
  ACCEPT_TERMS,
  COUNTER_FOR_MORE,
  DECLINE_TO_MARKET
}

data class BrandRenewalTalk(
  val id: String,
  val brandId: String,
  val category: BrandCategory,
  val seasonYear: Int,
  val priorAnnualFee: Long,
  val proposedAnnualFee: Long,
  val proposedSigningBonus: Long,
  val proposedYears: Int, // 2, 3, or 4
  val defectionsDuringTerm: Int,
  val majorTvRatingAvg: Int, // 0..100
  val sponsorSatisfaction: Int, // 0..100
  val concessionDemand: RenewalConcessionDemand = RenewalConcessionDemand.NONE,
  val status: RenewalStatus = RenewalStatus.OPEN
)

data class TeamCupPlayerCareer(
  val playerId: String,
  val sport: SportType,
  val side: TeamSide,
  val appearances: Int = 0,
  val totalPoints: Double = 0.0,
  val singlesWins: Int = 0,
  val singlesLosses: Int = 0,
  val singlesTies: Int = 0,
  val pairedWins: Int = 0,
  val pairedLosses: Int = 0,
  val pairedTies: Int = 0,
  val clinchingPoints: Int = 0,
  val cupsWon: Int = 0
)

data class TeamCupUndefeatedDuo(
  val pairingId: String,
  val sport: SportType,
  val side: TeamSide,
  val playerAId: String,
  val playerBId: String,
  val matchesPlayed: Int = 0,
  val wins: Int = 0,
  val ties: Int = 0,
  val pointsEarned: Double = 0.0,
  val streakActive: Boolean = true
)

enum class GolfFirmness(val label: String) {
  SOFT("Soft"),
  MEDIUM("Medium"),
  BAKED("Baked")
}

data class GolfSetupSpec(
  val stimpmeter: Double = 11.5, // 10.5, 11.5, 12.5, 13.5, 14.0
  val roughInches: Double = 2.5, // 1.5, 2.5, 3.5, 4.5
  val firmness: GolfFirmness = GolfFirmness.MEDIUM
)

enum class TennisBallSpec(val label: String) {
  HEAVY_FUZZ("Heavy Fuzz"),
  STANDARD("Standard"),
  FAST_LOW_BOUNCE("Fast Ball")
}

enum class TennisRoofPolicy(val label: String) {
  OPEN_AIR("Open Air"),
  RETRACTABLE_STRICT("Roof Strict")
}

data class TennisSetupSpec(
  val courtPaceIndex: Int = 38, // 26, 32, 38, 44, 50
  val ballSpec: TennisBallSpec = TennisBallSpec.STANDARD,
  val roofPolicy: TennisRoofPolicy = TennisRoofPolicy.OPEN_AIR
)

enum class CharterDemandType(val label: String, val impactSummary: String) {
  CAP_GALLERY("Cap Gallery", "Trims gate revenue by 15%"),
  NO_BROADCAST_TOWERS("No Broadcast Towers", "Dips Major TV rating avg -3 pts"),
  HERITAGE_DRESS_CODE("Heritage Dress Code", "Raises prestige +2; slight player friction"),
  DATE_LOCK("Date Lock", "Locks schedule slot; keeps board calm"),
  MEMBERS_ONLY_HOSPITALITY("Members-Only Suites", "Trims hospitality gate by 10%")
}

enum class CharterStatus(val label: String) {
  PENDING("Pending"),
  CONCEDED("Conceded"),
  OVERRULED("Overruled"),
  BOYCOTTED("Boycotted")
}

enum class CharterRuling {
  CONCEDE,
  OVERRULE,
  RELOCATE_BACKUP
}

data class ClubCharterDemand(
  val id: String,
  val venueId: String,
  val tournamentId: String,
  val week: Int,
  val demandType: CharterDemandType,
  val boardTemperament: Int, // 0..100
  val hostingFeeDelta: Long,
  val prestigeBonus: Int,
  val status: CharterStatus = CharterStatus.PENDING
)

enum class BroadcastRegion(val label: String, val shortLabel: String) {
  NORTH_AMERICA("North America", "N. America"),
  EUROPE("Europe", "Europe"),
  ASIA_PACIFIC("Asia-Pacific", "APAC")
}

enum class BroadcastDistribution(val label: String, val shortLabel: String) {
  FREE_TO_AIR("Free-to-Air", "FTA"),
  HYBRID_CABLE("Hybrid Cable", "Cable"),
  PAYWALL_STREAMING("Paywall Streaming", "Streaming")
}

data class RegionalMediaDeal(
  val region: BroadcastRegion,
  val networkName: String,
  val distribution: BroadcastDistribution,
  val annualRightsFee: Long,
  val yearsRemaining: Int,
  val popularityMultiplier: Double,
  val ratingReachBonus: Int,
  val clubTraditionalistDelta: Int
)

data class BroadcastBidOffer(
  val id: String,
  val region: BroadcastRegion,
  val networkName: String,
  val distribution: BroadcastDistribution,
  val annualRightsFee: Long,
  val years: Int,
  val popularityMultiplier: Double,
  val ratingReachBonus: Int,
  val clubTraditionalistDelta: Int,
  val expiresWeek: Int
)

enum class CrossoverFormat(val label: String, val shortLabel: String, val description: String) {
  ONE_CLUB_VS_SERVE_SPEED(
    "One-Club vs. Serve Speed",
    "Club vs. Serve",
    "Closest-to-pin vs. radar-gun aces under stadium lights"
  ),
  MIXED_PRO_AM_SCRAMBLE(
    "Mixed Pro-Am Scramble",
    "Mixed Scramble",
    "9-hole scramble pairing Golf power with Tennis touch"
  ),
  CROSS_SPORT_CHARITY_DOUBLES(
    "Cross-Sport Charity Doubles",
    "Charity Doubles",
    "Exhibition doubles tie-breaks & target-green shootout"
  )
}

data class CrossoverPairing(
  val golferId: String,
  val tennisPlayerId: String,
  val chemistry: Int,
  val exhibitionScore: Int = 0
)

data class CrossoverExhibition(
  val id: String,
  val week: Int,
  val name: String,
  val format: CrossoverFormat,
  val pairings: List<CrossoverPairing>,
  val status: String = "SCHEDULED", // SCHEDULED, COMPLETED
  val winningPairIndex: Int? = null,
  val tvRatingGenerated: Double = 0.0,
  val charityRaised: Long = 0L
)

enum class RuleId(val shortLabel: String) {
  SHOT_SERVE_CLOCK("Shot Clock"),
  ELECTRONIC_LINE_CALLING("Auto Lines"),
  GOLF_BALL_ROLLBACK("Ball Rollback"),
  EQUAL_PURSE_MANDATE("Equal Purse")
}

enum class RuleSportScope(val label: String) {
  GOLF("Golf"),
  TENNIS("Tennis"),
  BOTH("Golf & Tennis")
}

enum class CongressBloc(val label: String, val weightPct: Int) {
  PLAYERS("Players", 40),
  CLUBS("Clubs", 30),
  SPONSORS("Sponsors", 30)
}

enum class CongressPushType(val label: String) {
  NONE("No Lobby Push"),
  APPROVAL("Approval Push (-5)"),
  TREASURY("Treasury Lobby (-$2M)")
}

data class RulePolicyState(
  val id: RuleId,
  val title: String,
  val description: String = "",
  val sport: RuleSportScope,
  val enacted: Boolean = false,
  val lastVotedYear: Int = 0,
  val playerBlocSupport: Int = 45,   // 0..100
  val clubBlocSupport: Int = 45,     // 0..100
  val sponsorBlocSupport: Int = 45   // 0..100
) {
  val weightedSupport: Int
    get() = kotlin.math.round(
      playerBlocSupport * 0.40 + clubBlocSupport * 0.30 + sponsorBlocSupport * 0.30
    ).toInt().coerceIn(0, 100)
}

enum class IntegrityCategory(val label: String) {
  SLOW_PLAY("Slow Play"),
  EQUIPMENT_NONCOMPLIANCE("Equipment Spec"),
  LINE_CALL_DISSENT("Line-Call Dissent"),
  BETTING_ALERT("Integrity Alert")
}

enum class IntegrityCaseStatus(val label: String) {
  OPEN("Open"),
  FINED("Fined"),
  SUSPENDED("Suspended"),
  DISMISSED("Dismissed")
}

enum class IntegrityRuling {
  FINE,
  SUSPEND,
  DISMISS
}

data class IntegrityCase(
  val id: String,
  val week: Int,
  val sport: SportType,
  val playerId: String,
  val category: IntegrityCategory,
  val evidenceStrength: Int, // 0..100
  val proposedFine: Long,
  val suspensionWeeks: Int,
  val status: IntegrityCaseStatus = IntegrityCaseStatus.OPEN
)

enum class RivalOfferStatus(val label: String) {
  PENDING("Pending"),
  DEFECTED("Defected"),
  COUNTERED_STAYED("Retained")
}

enum class RivalTruceStatus(val label: String) {
  COLD_WAR("Cold War"),
  ACTIVE_POACHING("Active Poaching"),
  TRUCE_TALKS("Truce Talks"),
  MERGED("Merged")
}

enum class RivalOfferAction {
  MATCH_RETENTION_BONUS,
  LET_WALK_AND_BAN,
  LET_WALK_OPEN_PATH
}

data class RivalContractOffer(
  val id: String,
  val week: Int,
  val playerId: String,
  val guaranteedBonus: Long,
  val annualSalary: Long,
  val years: Int,
  val status: RivalOfferStatus = RivalOfferStatus.PENDING
)

data class RivalTourState(
  val name: String = "Sovereign League",
  val warChest: Long = 42_000_000L,
  val aggression: Int = 48,            // 0..100
  val rosterIds: List<String> = emptyList(),
  val eventsHeld: Int = 0,
  val tvShareStealPct: Double = 0.0,   // 0..25
  val truceStatus: RivalTruceStatus = RivalTruceStatus.COLD_WAR
)

data class GameState(
  val tourName: String = "Gilded Tour",
  val commissionerName: String = "Director Vance",
  val seasonYear: Int = 2026,
  val currentWeek: Int = 1,
  val maxWeeks: Int = 44,
  val divisionMode: TourDivision = TourDivision.COMBINED,
  val tourFocus: TourFocus = TourFocus.DUAL_COMMISSIONER,
  val startingEra: StartingEra = StartingEra.MODERN_STREAMING,
  val commissionerArchetype: CommissionerArchetype = CommissionerArchetype.CORPORATE_MOGUL,
  val treasury: Long = 28_500_000L,
  val commissionerApproval: Int = 72,
  val tourPrestige: Int = 70,
  val players: List<Player>,
  val venues: List<Venue>,
  val tournaments: List<Tournament>,
  val broadcastDeals: List<BroadcastDeal>,
  val sponsors: List<SponsorDeal>,
  val pendingDecision: CommissionerDecision? = null,
  val usedDecisionIds: List<String> = emptyList(),
  val hallOfFameIds: List<String> = emptyList(),
  val hofNomineeIds: List<String> = emptyList(),
  val pendingSeasonRecap: SeasonSnapshot? = null,
  val activeTeamCup: TeamCupState? = null,
  val brands: List<SponsorBrand> = emptyList(),
  val activeSponsorDeals: Map<String, String?> = emptyMap(),
  val pendingSponsorBids: List<SponsorBid> = emptyList(),
  val pairingHistory: List<PairingChemistry> = emptyList(),
  val rivalryRecords: List<RivalryRecord> = emptyList(),
  val pendingDefections: List<BrandDefectionEvent> = emptyList(),
  val equipmentRollbackActive: Boolean = false,
  val activeBrandRenewals: List<BrandRenewalTalk> = emptyList(),
  val defectionCountByCategory: Map<String, Int> = emptyMap(),
  val activeConcessionsByCategory: Map<String, String> = emptyMap(),
  val lastSeasonMajorRatingAvg: Int = 72,
  val rulebookEnforcementsThisSeason: Int = 0,
  val teamCupCareerLedger: List<TeamCupPlayerCareer> = emptyList(),
  val teamCupUndefeatedLedger: List<TeamCupUndefeatedDuo> = emptyList(),
  val teamCupPeakStreakNotes: List<String> = emptyList(),
  val pendingClubCharters: List<ClubCharterDemand> = emptyList(),
  val mediaDeals: Map<String, RegionalMediaDeal> = emptyMap(),
  val pendingMediaBids: List<BroadcastBidOffer> = emptyList(),
  val scheduledCrossovers: List<CrossoverExhibition> = emptyList(),
  val windowCollisionCount: Int = 0,
  val rulebook: Map<String, RulePolicyState> = emptyMap(),
  val openIntegrityCases: List<IntegrityCase> = emptyList(),
  val congressConvenedYear: Int = 0,
  val rivalTour: RivalTourState = RivalTourState(),
  val pendingRivalOffers: List<RivalContractOffer> = emptyList(),
  val hallOfFamePlaques: List<HallOfFamePlaque> = emptyList(),
  val pendingChampionReveal: ChampionshipRevealPayload? = null,
  val newsFeed: List<NewsItem> = emptyList(),
  val ledger: List<WeeklyFinanceEntry> = emptyList(),
  val treasuryHistory: List<Double> = emptyList(),
  val approvalHistory: List<Double> = emptyList(),
  val seasonArchive: List<SeasonSnapshot> = emptyList(),
  val auditLog: List<String> = emptyList(),
  val lastSavedTimestamp: Long = System.currentTimeMillis(),
  val saveVersion: Int = 12
) {
  val averageMorale: Int
    get() = if (players.isEmpty()) 0 else players.map { it.morale }.average().toInt()

  val averageRivalTemptation: Int
    get() = if (players.isEmpty()) 0 else players.map { it.rivalTourTemptation }.average().toInt()

  val activeBroadcastDeals: List<BroadcastDeal>
    get() = broadcastDeals.filter { it.isActive }

  val activeSponsors: List<SponsorDeal>
    get() = sponsors.filter { it.isActive }

  val weeklyBrandDealIncome: Long
    get() = activeSponsorDeals.values.filterNotNull().sumOf { bidId ->
      brands.firstOrNull { it.id == bidId }?.let { it.annualOffer / 44L } ?: 0L
    }

  val weeklyRegionalMediaIncome: Long
    get() = mediaDeals.values.sumOf { it.annualRightsFee / 44L }

  val totalBroadcastReach: Double
    get() = activeBroadcastDeals.sumOf { it.audienceReachMillions } +
      (mediaDeals.values.sumOf { it.ratingReachBonus } * 0.4).coerceAtLeast(0.0)

  val weeklyBroadcastIncome: Long
    get() = activeBroadcastDeals.sumOf { deal ->
      deal.weeklyFee + if (deal.isDualSport) deal.dualBundleBonus else 0L
    } + weeklyRegionalMediaIncome

  val weeklySponsorIncome: Long
    get() = activeSponsors.sumOf { it.weeklyFee } + weeklyBrandDealIncome

  val weeklyVenueUpkeep: Long
    get() = venues.sumOf { it.weeklyMaintenance }

  val weeklyPurseMandateOverhead: Long
    get() = if (isRuleEnacted(RuleId.EQUAL_PURSE_MANDATE)) 220_000L else 0L

  val weeklyTourOps: Long
    get() = 280_000L +
      (activeBroadcastDeals.size * 45_000L) +
      (venues.sumOf { it.broadcastLevel + it.hospitalityLevel } * 8_000L) +
      weeklyPurseMandateOverhead

  val golfRanking: List<Player>
    get() = players.filter { it.sport == SportType.GOLF }
      .sortedWith(compareByDescending<Player> { it.seasonPoints }.thenByDescending { it.overallRating })

  val tennisRanking: List<Player>
    get() = players.filter { it.sport == SportType.TENNIS }
      .sortedWith(compareByDescending<Player> { it.seasonPoints }.thenByDescending { it.overallRating })

  fun venueById(id: String): Venue? = venues.firstOrNull { it.id == id }

  fun mediaDealFor(region: BroadcastRegion): RegionalMediaDeal? = mediaDeals[region.name]

  fun ruleState(ruleId: RuleId): RulePolicyState? = rulebook[ruleId.name]

  fun isRuleEnacted(ruleId: RuleId): Boolean = rulebook[ruleId.name]?.enacted == true

  fun brandForCategory(category: BrandCategory): SponsorBrand? {
    val id = activeSponsorDeals[category.name] ?: return null
    return brands.firstOrNull { it.id == id }
  }

  fun brandForPlayer(playerId: String): List<SponsorBrand> =
    brands.filter { playerId in it.signedPlayerIds }
}

enum class SaveHealthState {
  IDLE,
  SAVING,
  SAVED,
  ERROR
}

data class SaveCommitResult(
  val ok: Boolean,
  val error: String? = null,
  val slotId: String = "",
  val timestamp: Long = System.currentTimeMillis()
)

data class SaveStatusSnapshot(
  val state: SaveHealthState = SaveHealthState.IDLE,
  val slotId: String? = null,
  val message: String = "Ready",
  val updatedAt: Long = 0L
)

enum class MajorLegKey(val sport: SportType, val shortCode: String, val defaultLabel: String) {
  GOLF_M1(SportType.GOLF, "M1", "Magnolia Masters"),
  GOLF_M2(SportType.GOLF, "M2", "Magnolia Ladies Open"),
  GOLF_M3(SportType.GOLF, "M3", "The Open"),
  GOLF_M4(SportType.GOLF, "M4", "Valhalla Major"),
  TENNIS_S1(SportType.TENNIS, "S1", "Southern Crown"),
  TENNIS_S2(SportType.TENNIS, "S2", "Roland Parc"),
  TENNIS_S3(SportType.TENNIS, "S3", "All-England"),
  TENNIS_S4(SportType.TENNIS, "S4", "Meridian Open");

  companion object {
    fun legsForSport(sport: SportType): List<MajorLegKey> =
      entries.filter { it.sport == sport }
  }
}

data class HallOfFamePlaque(
  val id: String,
  val playerId: String,
  val inductedYear: Int,
  val sport: SportType,
  val division: TourDivision,
  val careerEarnings: Long,
  val majorsWon: Int,
  val weeksAtNumberOne: Int,
  val wonMajorLegs: List<MajorLegKey> = emptyList(),
  val completedCareerGrandSlam: Boolean = false,
  val signatureBrandId: String? = null,
  val signatureRivalId: String? = null,
  val signatureRivalHeat: Int = 0,
  val topTeamCupPartnerId: String? = null,
  val inductionCitation: String = ""
)

data class ChampionshipRevealPayload(
  val id: String,
  val tournamentId: String,
  val tournamentName: String,
  val sport: SportType,
  val tier: EventTier,
  val winnerName: String,
  val winnerCountry: String,
  val winningScoreText: String,
  val prizeMoney: Long,
  val completedCareerGrandSlam: Boolean = false,
  val winningSide: TeamSide? = null,
  val rivalryHeadline: String? = null,
  val endorsedBrandName: String? = null,
  val isInductionReplay: Boolean = false
)

data class SaveSlotMeta(
  val slotId: String,
  val label: String,
  val tourName: String,
  val seasonYear: Int,
  val currentWeek: Int,
  val treasury: Long,
  val approval: Int,
  val updatedAt: Long,
  val isEmpty: Boolean,
  val isActive: Boolean = false
)
