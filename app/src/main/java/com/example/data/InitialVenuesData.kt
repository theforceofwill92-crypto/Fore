package com.example.data

import com.example.model.GolfFirmness
import com.example.model.GolfSetupSpec
import com.example.model.TennisBallSpec
import com.example.model.TennisRoofPolicy
import com.example.model.TennisSetupSpec
import com.example.model.TennisSurface
import com.example.model.Venue
import com.example.model.VenueStyle

object InitialVenuesData {

  fun createInitialVenues(): List<Venue> = listOf(
    // ===== 8 ICONIC GOLF COURSES =====
    Venue(
      "v_magnolia", "Magnolia National", "Augusta, GA", "USA",
      supportsGolf = true, supportsTennis = false,
      surfaceOrStyle = VenueStyle.PARKLAND, primarySurface = null, prestigeStars = 5,
      par = 72, baseCapacity = 40_000, prestige = 98, weeklyMaintenance = 92_000L,
      turfLevel = 5, stadiumLevel = 4, broadcastLevel = 4, hospitalityLevel = 4,
      boardSatisfaction = 74, charterStrictness = 92,
      defaultGolfSetup = GolfSetupSpec(13.5, 2.5, GolfFirmness.BAKED)
    ),
    Venue(
      "v_standrews", "St. Andrews Links", "Fife", "SCO",
      supportsGolf = true, supportsTennis = false,
      surfaceOrStyle = VenueStyle.LINKS, primarySurface = null, prestigeStars = 5,
      par = 72, baseCapacity = 38_000, prestige = 97, weeklyMaintenance = 86_000L,
      turfLevel = 4, stadiumLevel = 3, broadcastLevel = 4, hospitalityLevel = 3,
      boardSatisfaction = 78, charterStrictness = 84,
      defaultGolfSetup = GolfSetupSpec(11.5, 3.5, GolfFirmness.BAKED)
    ),
    Venue(
      "v_pebble", "Pebble Cliff Reserve", "Monterey, CA", "USA",
      supportsGolf = true, supportsTennis = false,
      surfaceOrStyle = VenueStyle.LINKS, primarySurface = null, prestigeStars = 5,
      par = 72, baseCapacity = 32_000, prestige = 94, weeklyMaintenance = 84_000L,
      turfLevel = 4, stadiumLevel = 3, broadcastLevel = 4, hospitalityLevel = 4,
      boardSatisfaction = 68, charterStrictness = 72,
      defaultGolfSetup = GolfSetupSpec(12.5, 3.5, GolfFirmness.MEDIUM)
    ),
    Venue(
      "v_valhalla", "Valhalla Pines Club", "Louisville, KY", "USA",
      supportsGolf = true, supportsTennis = false,
      surfaceOrStyle = VenueStyle.PARKLAND, primarySurface = null, prestigeStars = 4,
      par = 71, baseCapacity = 30_000, prestige = 86, weeklyMaintenance = 72_000L,
      turfLevel = 3, stadiumLevel = 3, broadcastLevel = 3, hospitalityLevel = 3,
      boardSatisfaction = 75, charterStrictness = 58,
      defaultGolfSetup = GolfSetupSpec(11.5, 3.5, GolfFirmness.MEDIUM)
    ),
    Venue(
      "v_muir", "Muirfield Heath", "East Lothian", "SCO",
      supportsGolf = true, supportsTennis = false,
      surfaceOrStyle = VenueStyle.LINKS, primarySurface = null, prestigeStars = 5,
      par = 71, baseCapacity = 29_000, prestige = 92, weeklyMaintenance = 78_000L,
      turfLevel = 4, stadiumLevel = 2, broadcastLevel = 3, hospitalityLevel = 3,
      boardSatisfaction = 62, charterStrictness = 88,
      defaultGolfSetup = GolfSetupSpec(12.5, 4.5, GolfFirmness.BAKED)
    ),
    Venue(
      "v_scottsdale", "Scottsdale Canyon Club", "Phoenix, AZ", "USA",
      supportsGolf = true, supportsTennis = false,
      surfaceOrStyle = VenueStyle.DESERT, primarySurface = null, prestigeStars = 4,
      par = 71, baseCapacity = 46_000, prestige = 84, weeklyMaintenance = 68_000L,
      turfLevel = 3, stadiumLevel = 4, broadcastLevel = 3, hospitalityLevel = 4,
      boardSatisfaction = 82, charterStrictness = 35,
      defaultGolfSetup = GolfSetupSpec(10.5, 1.5, GolfFirmness.SOFT)
    ),
    Venue(
      "v_royal_melb", "Royal Melbourne Dunes", "Melbourne", "AUS",
      supportsGolf = true, supportsTennis = false,
      surfaceOrStyle = VenueStyle.LINKS, primarySurface = null, prestigeStars = 5,
      par = 72, baseCapacity = 34_000, prestige = 91, weeklyMaintenance = 76_000L,
      turfLevel = 4, stadiumLevel = 3, broadcastLevel = 3, hospitalityLevel = 3,
      boardSatisfaction = 70, charterStrictness = 76,
      defaultGolfSetup = GolfSetupSpec(13.5, 2.5, GolfFirmness.BAKED)
    ),
    Venue(
      "v_palm_desert", "Sonoran Mirage Estate", "Palm Springs, CA", "USA",
      supportsGolf = true, supportsTennis = false,
      surfaceOrStyle = VenueStyle.DESERT, primarySurface = null, prestigeStars = 3,
      par = 72, baseCapacity = 25_000, prestige = 78, weeklyMaintenance = 58_000L,
      turfLevel = 2, stadiumLevel = 2, broadcastLevel = 3, hospitalityLevel = 3,
      boardSatisfaction = 84, charterStrictness = 32,
      defaultGolfSetup = GolfSetupSpec(10.5, 1.5, GolfFirmness.SOFT)
    ),

    // ===== 8 ICONIC TENNIS CLUBS =====
    Venue(
      "v_allengland", "All-England Lawn Club", "London", "GBR",
      supportsGolf = false, supportsTennis = true,
      surfaceOrStyle = VenueStyle.GRASS, primarySurface = TennisSurface.GRASS, prestigeStars = 5,
      par = 72, baseCapacity = 22_500, prestige = 99, weeklyMaintenance = 98_000L,
      turfLevel = 5, stadiumLevel = 4, broadcastLevel = 5, hospitalityLevel = 4,
      boardSatisfaction = 72, charterStrictness = 94,
      defaultTennisSetup = TennisSetupSpec(44, TennisBallSpec.FAST_LOW_BOUNCE, TennisRoofPolicy.RETRACTABLE_STRICT)
    ),
    Venue(
      "v_roland", "Roland Parc", "Paris", "FRA",
      supportsGolf = false, supportsTennis = true,
      surfaceOrStyle = VenueStyle.CLAY, primarySurface = TennisSurface.CLAY, prestigeStars = 5,
      par = 72, baseCapacity = 24_000, prestige = 97, weeklyMaintenance = 90_000L,
      turfLevel = 4, stadiumLevel = 4, broadcastLevel = 4, hospitalityLevel = 4,
      boardSatisfaction = 64, charterStrictness = 80,
      defaultTennisSetup = TennisSetupSpec(26, TennisBallSpec.HEAVY_FUZZ, TennisRoofPolicy.OPEN_AIR)
    ),
    Venue(
      "v_meridian", "Meridian Open Arena", "New York, NY", "USA",
      supportsGolf = false, supportsTennis = true,
      surfaceOrStyle = VenueStyle.HARD, primarySurface = TennisSurface.HARD, prestigeStars = 5,
      par = 72, baseCapacity = 29_500, prestige = 95, weeklyMaintenance = 96_000L,
      turfLevel = 4, stadiumLevel = 5, broadcastLevel = 5, hospitalityLevel = 4,
      boardSatisfaction = 76, charterStrictness = 54,
      defaultTennisSetup = TennisSetupSpec(38, TennisBallSpec.STANDARD, TennisRoofPolicy.RETRACTABLE_STRICT)
    ),
    Venue(
      "v_harbour_crown", "Harbour Crown Stadium", "Melbourne", "AUS",
      supportsGolf = false, supportsTennis = true,
      surfaceOrStyle = VenueStyle.HARD, primarySurface = TennisSurface.HARD, prestigeStars = 5,
      par = 72, baseCapacity = 26_000, prestige = 93, weeklyMaintenance = 86_000L,
      turfLevel = 4, stadiumLevel = 4, broadcastLevel = 4, hospitalityLevel = 3,
      boardSatisfaction = 78, charterStrictness = 50,
      defaultTennisSetup = TennisSetupSpec(44, TennisBallSpec.STANDARD, TennisRoofPolicy.RETRACTABLE_STRICT)
    ),
    Venue(
      "v_montecarlo", "Monte Carlo Clay Terrace", "Roquebrune", "MON",
      supportsGolf = false, supportsTennis = true,
      surfaceOrStyle = VenueStyle.CLAY, primarySurface = TennisSurface.CLAY, prestigeStars = 4,
      par = 72, baseCapacity = 16_500, prestige = 89, weeklyMaintenance = 74_000L,
      turfLevel = 3, stadiumLevel = 2, broadcastLevel = 3, hospitalityLevel = 5,
      boardSatisfaction = 60, charterStrictness = 82,
      defaultTennisSetup = TennisSetupSpec(26, TennisBallSpec.HEAVY_FUZZ, TennisRoofPolicy.OPEN_AIR)
    ),
    Venue(
      "v_oasis", "Desert Oasis Tennis Park", "Indian Wells, CA", "USA",
      supportsGolf = false, supportsTennis = true,
      surfaceOrStyle = VenueStyle.HARD, primarySurface = TennisSurface.HARD, prestigeStars = 4,
      par = 72, baseCapacity = 25_000, prestige = 90, weeklyMaintenance = 78_000L,
      turfLevel = 3, stadiumLevel = 4, broadcastLevel = 4, hospitalityLevel = 4,
      boardSatisfaction = 80, charterStrictness = 44,
      defaultTennisSetup = TennisSetupSpec(32, TennisBallSpec.HEAVY_FUZZ, TennisRoofPolicy.OPEN_AIR)
    ),
    Venue(
      "v_palazzo", "Palazzo Foro Grounds", "Rome", "ITA",
      supportsGolf = false, supportsTennis = true,
      surfaceOrStyle = VenueStyle.CLAY, primarySurface = TennisSurface.CLAY, prestigeStars = 4,
      par = 72, baseCapacity = 19_000, prestige = 87, weeklyMaintenance = 70_000L,
      turfLevel = 3, stadiumLevel = 3, broadcastLevel = 3, hospitalityLevel = 3,
      boardSatisfaction = 63, charterStrictness = 68,
      defaultTennisSetup = TennisSetupSpec(32, TennisBallSpec.HEAVY_FUZZ, TennisRoofPolicy.OPEN_AIR)
    ),
    Venue(
      "v_basel", "Alpine Indoor Hall", "Basel", "SUI",
      supportsGolf = false, supportsTennis = true,
      surfaceOrStyle = VenueStyle.INDOOR_HARD, primarySurface = TennisSurface.HARD, prestigeStars = 4,
      par = 72, baseCapacity = 15_000, prestige = 84, weeklyMaintenance = 66_000L,
      turfLevel = 3, stadiumLevel = 3, broadcastLevel = 4, hospitalityLevel = 4,
      boardSatisfaction = 77, charterStrictness = 48,
      defaultTennisSetup = TennisSetupSpec(50, TennisBallSpec.FAST_LOW_BOUNCE, TennisRoofPolicy.RETRACTABLE_STRICT)
    )
  )
}
