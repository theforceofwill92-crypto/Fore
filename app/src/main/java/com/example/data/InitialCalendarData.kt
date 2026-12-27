package com.example.data

import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GolfFormat
import com.example.model.MajorLegKey
import com.example.model.SportType
import com.example.model.TennisFormat
import com.example.model.TennisSurface
import com.example.model.TourDivision
import com.example.model.Tournament

object InitialCalendarData {

  fun createSeasonCalendar(seasonYear: Int): List<Tournament> = listOf(
    Tournament(
      "t_${seasonYear}_w1_t", "Southern Crown Slam", 1, SportType.TENNIS, TourDivision.COMBINED,
      EventTier.MAJOR_SLAM, "v_harbour_crown", 6_200_000L, 2000, EventStatus.ACTIVE,
      tennisSurface = TennisSurface.HARD, tennisFormat = TennisFormat.BEST_OF_5,
      majorLegKey = MajorLegKey.TENNIS_S1
    ),
    Tournament(
      "t_${seasonYear}_w3_g", "Sonoran Desert Open", 3, SportType.GOLF, TourDivision.COMBINED,
      EventTier.TOUR_500, "v_palm_desert", 2_800_000L, 500,
      golfFormat = GolfFormat.STROKE_PLAY, enableCut = true
    ),
    Tournament(
      "t_${seasonYear}_w5_g", "Scottsdale Stadium Classic", 5, SportType.GOLF, TourDivision.MENS,
      EventTier.SIGNATURE_1000, "v_scottsdale", 4_100_000L, 1000,
      golfFormat = GolfFormat.STROKE_PLAY, enableCut = true
    ),
    Tournament(
      "t_${seasonYear}_w7_g", "Pebble Cliff Pro-Am", 7, SportType.GOLF, TourDivision.COMBINED,
      EventTier.SIGNATURE_1000, "v_pebble", 4_400_000L, 1000,
      golfFormat = GolfFormat.STROKE_PLAY, enableCut = true
    ),
    Tournament(
      "t_${seasonYear}_w9_t", "Desert Oasis Masters", 9, SportType.TENNIS, TourDivision.COMBINED,
      EventTier.SIGNATURE_1000, "v_oasis", 4_500_000L, 1000,
      tennisSurface = TennisSurface.HARD, tennisFormat = TennisFormat.BEST_OF_3
    ),
    Tournament(
      "t_${seasonYear}_w11_g", "Royal Dunes Match-Play", 11, SportType.GOLF, TourDivision.COMBINED,
      EventTier.SIGNATURE_1000, "v_royal_melb", 3_900_000L, 1000,
      golfFormat = GolfFormat.MATCH_PLAY, enableCut = false
    ),
    Tournament(
      "t_${seasonYear}_w13_g", "Magnolia National Masters", 13, SportType.GOLF, TourDivision.COMBINED,
      EventTier.MAJOR_SLAM, "v_magnolia", 7_500_000L, 2000,
      golfFormat = GolfFormat.STROKE_PLAY, enableCut = true,
      holePars = listOf(4, 5, 4, 3, 4, 3, 4, 5, 4, 4, 4, 3, 5, 4, 5, 3, 4, 4),
      majorLegKey = MajorLegKey.GOLF_M1
    ),
    Tournament(
      "t_${seasonYear}_w15_t", "Monte Carlo Clay Masters", 15, SportType.TENNIS, TourDivision.MENS,
      EventTier.SIGNATURE_1000, "v_montecarlo", 3_800_000L, 1000,
      tennisSurface = TennisSurface.CLAY, tennisFormat = TennisFormat.BEST_OF_3
    ),
    Tournament(
      "t_${seasonYear}_w17_g", "Valhalla Pines Championship", 17, SportType.GOLF, TourDivision.WOMENS,
      EventTier.SIGNATURE_1000, "v_valhalla", 3_600_000L, 1000,
      golfFormat = GolfFormat.STROKE_PLAY, enableCut = true
    ),
    Tournament(
      "t_${seasonYear}_w19_t", "Palazzo Foro Internazionali", 19, SportType.TENNIS, TourDivision.COMBINED,
      EventTier.SIGNATURE_1000, "v_palazzo", 4_100_000L, 1000,
      tennisSurface = TennisSurface.CLAY, tennisFormat = TennisFormat.BEST_OF_3
    ),
    Tournament(
      "t_${seasonYear}_w21_t", "Roland Parc Slam", 21, SportType.TENNIS, TourDivision.COMBINED,
      EventTier.MAJOR_SLAM, "v_roland", 6_800_000L, 2000,
      tennisSurface = TennisSurface.CLAY, tennisFormat = TennisFormat.BEST_OF_5,
      majorLegKey = MajorLegKey.TENNIS_S2
    ),
    Tournament(
      "t_${seasonYear}_w23_g", "The Magnolia Ladies Open", 23, SportType.GOLF, TourDivision.WOMENS,
      EventTier.MAJOR_SLAM, "v_pebble", 6_000_000L, 2000,
      golfFormat = GolfFormat.STROKE_PLAY, enableCut = true,
      majorLegKey = MajorLegKey.GOLF_M2
    ),
    Tournament(
      "t_${seasonYear}_w25_t", "London Lawn Warm-Up", 25, SportType.TENNIS, TourDivision.COMBINED,
      EventTier.TOUR_500, "v_allengland", 2_500_000L, 500,
      tennisSurface = TennisSurface.GRASS, tennisFormat = TennisFormat.BEST_OF_3
    ),
    Tournament(
      "t_${seasonYear}_w27_t", "All-England Championships", 27, SportType.TENNIS, TourDivision.COMBINED,
      EventTier.MAJOR_SLAM, "v_allengland", 7_200_000L, 2000,
      tennisSurface = TennisSurface.GRASS, tennisFormat = TennisFormat.BEST_OF_5,
      majorLegKey = MajorLegKey.TENNIS_S3
    ),
    Tournament(
      "t_${seasonYear}_w29_g", "The Open at St. Andrews", 29, SportType.GOLF, TourDivision.COMBINED,
      EventTier.MAJOR_SLAM, "v_standrews", 7_400_000L, 2000,
      golfFormat = GolfFormat.STROKE_PLAY, enableCut = true,
      holePars = listOf(4, 4, 4, 4, 5, 4, 4, 3, 4, 4, 3, 4, 4, 5, 4, 4, 4, 4),
      majorLegKey = MajorLegKey.GOLF_M3
    ),
    Tournament(
      "t_${seasonYear}_w31_g", "Muirfield Links Cup", 31, SportType.GOLF, TourDivision.COMBINED,
      EventTier.TOUR_500, "v_muir", 3_100_000L, 500,
      golfFormat = GolfFormat.MATCH_PLAY, enableCut = false
    ),
    Tournament(
      "t_${seasonYear}_w33_t", "Oasis Summer Showcase", 33, SportType.TENNIS, TourDivision.WOMENS,
      EventTier.TOUR_500, "v_oasis", 2_600_000L, 500,
      tennisSurface = TennisSurface.HARD, tennisFormat = TennisFormat.BEST_OF_3
    ),
    Tournament(
      "t_${seasonYear}_w35_t", "Meridian Open Slam", 35, SportType.TENNIS, TourDivision.COMBINED,
      EventTier.MAJOR_SLAM, "v_meridian", 7_500_000L, 2000,
      tennisSurface = TennisSurface.HARD, tennisFormat = TennisFormat.BEST_OF_5,
      majorLegKey = MajorLegKey.TENNIS_S4
    ),
    Tournament(
      "t_${seasonYear}_w37_g", "Valhalla Major Championship", 37, SportType.GOLF, TourDivision.MENS,
      EventTier.MAJOR_SLAM, "v_valhalla", 6_500_000L, 2000,
      golfFormat = GolfFormat.STROKE_PLAY, enableCut = true,
      majorLegKey = MajorLegKey.GOLF_M4
    ),
    Tournament(
      "t_${seasonYear}_w38_g", "Continental Team Cup", 38, SportType.GOLF, TourDivision.COMBINED,
      EventTier.TEAM_CUP, "v_muir", 4_200_000L, 1200,
      golfFormat = GolfFormat.MATCH_PLAY, enableCut = false
    ),
    Tournament(
      "t_${seasonYear}_w39_t", "Gilded Nations Cup", 39, SportType.TENNIS, TourDivision.COMBINED,
      EventTier.TEAM_CUP, "v_palazzo", 3_800_000L, 1200,
      tennisSurface = TennisSurface.CLAY, tennisFormat = TennisFormat.BEST_OF_3
    ),
    Tournament(
      "t_${seasonYear}_w41_t", "Alpine Indoor Masters", 41, SportType.TENNIS, TourDivision.COMBINED,
      EventTier.SIGNATURE_1000, "v_basel", 4_300_000L, 1000,
      tennisSurface = TennisSurface.HARD, tennisFormat = TennisFormat.BEST_OF_3
    ),
    Tournament(
      "t_${seasonYear}_w43_t", "Gilded Tour Tennis Finals", 43, SportType.TENNIS, TourDivision.COMBINED,
      EventTier.SIGNATURE_1000, "v_basel", 6_000_000L, 1500,
      tennisSurface = TennisSurface.HARD, tennisFormat = TennisFormat.BEST_OF_3
    ),
    Tournament(
      "t_${seasonYear}_w44_g", "Gilded Tour Golf Finals", 44, SportType.GOLF, TourDivision.COMBINED,
      EventTier.MAJOR_SLAM, "v_magnolia", 8_000_000L, 2000,
      golfFormat = GolfFormat.STROKE_PLAY, enableCut = false
    )
  )
}
