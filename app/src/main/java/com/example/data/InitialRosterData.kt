package com.example.data

import com.example.model.GolfRatings
import com.example.model.Player
import com.example.model.SportType
import com.example.model.TennisRatings
import com.example.model.TourDivision

object InitialRosterData {

  fun createInitialPlayers(): List<Player> = listOf(
    // ===== 12 MEN'S GOLFERS =====
    Player(
      "gm1", "Callum Sterling", "SCO", SportType.GOLF, TourDivision.MENS, "Links Tactician",
      29, 1, morale = 84, stamina = 90, fatigue = 10, scandalRisk = 12, starPower = 95, rivalTourTemptation = 22,
      careerEarnings = 54_200_000L, majorsWon = 3, recentForm = 4,
      golfRatings = GolfRatings(90, 91, 93, 88, 90, 94)
    ),
    Player(
      "gm2", "Mateo Delgado", "ESP", SportType.GOLF, TourDivision.MENS, "Big Hitter",
      27, 2, morale = 80, stamina = 92, fatigue = 8, scandalRisk = 18, starPower = 92, rivalTourTemptation = 42,
      careerEarnings = 41_800_000L, majorsWon = 2, recentForm = 3,
      golfRatings = GolfRatings(97, 81, 91, 83, 87, 89)
    ),
    Player(
      "gm3", "Grant Holloway", "USA", SportType.GOLF, TourDivision.MENS, "Iron Striker",
      31, 3, morale = 78, stamina = 86, fatigue = 14, scandalRisk = 9, starPower = 89, rivalTourTemptation = 28,
      careerEarnings = 48_500_000L, majorsWon = 2, recentForm = 2,
      golfRatings = GolfRatings(87, 92, 96, 88, 84, 91)
    ),
    Player(
      "gm4", "Haruto Takahashi", "JPN", SportType.GOLF, TourDivision.MENS, "Short-Game Wizard",
      26, 4, morale = 86, stamina = 94, fatigue = 6, scandalRisk = 6, starPower = 85, rivalTourTemptation = 12,
      careerEarnings = 27_400_000L, majorsWon = 1, recentForm = 5,
      golfRatings = GolfRatings(82, 90, 91, 94, 92, 88)
    ),
    Player(
      "gm5", "Henrik Lindqvist", "SWE", SportType.GOLF, TourDivision.MENS, "Ball Striker",
      30, 5, morale = 75, stamina = 88, fatigue = 12, scandalRisk = 11, starPower = 80, rivalTourTemptation = 30,
      careerEarnings = 24_900_000L, majorsWon = 1, recentForm = 1,
      golfRatings = GolfRatings(91, 86, 89, 82, 86, 84)
    ),
    Player(
      "gm6", "Devon Mercer", "USA", SportType.GOLF, TourDivision.MENS, "Big Hitter",
      25, 6, morale = 81, stamina = 95, fatigue = 5, scandalRisk = 24, starPower = 84, rivalTourTemptation = 54,
      careerEarnings = 18_300_000L, majorsWon = 0, recentForm = 3,
      golfRatings = GolfRatings(98, 74, 86, 79, 84, 80)
    ),
    Player(
      "gm7", "Alistair Reid", "AUS", SportType.GOLF, TourDivision.MENS, "Links Tactician",
      29, 7, morale = 80, stamina = 89, fatigue = 11, scandalRisk = 14, starPower = 83, rivalTourTemptation = 38,
      careerEarnings = 22_100_000L, majorsWon = 1, recentForm = 2,
      golfRatings = GolfRatings(86, 89, 88, 90, 91, 86)
    ),
    Player(
      "gm8", "Thierry Moreau", "FRA", SportType.GOLF, TourDivision.MENS, "Clutch Putter",
      34, 8, morale = 72, stamina = 81, fatigue = 19, scandalRisk = 15, starPower = 79, rivalTourTemptation = 26,
      careerEarnings = 31_600_000L, majorsWon = 1, recentForm = 0,
      golfRatings = GolfRatings(79, 85, 84, 92, 95, 92)
    ),
    Player(
      "gm9", "Sander Berg", "NOR", SportType.GOLF, TourDivision.MENS, "Rising Star",
      23, 9, morale = 87, stamina = 96, fatigue = 4, scandalRisk = 8, starPower = 78, rivalTourTemptation = 18,
      careerEarnings = 9_400_000L, majorsWon = 0, recentForm = 4,
      golfRatings = GolfRatings(92, 83, 86, 77, 81, 78)
    ),
    Player(
      "gm10", "Pieter Van Dijk", "RSA", SportType.GOLF, TourDivision.MENS, "Veteran Tactician",
      35, 10, morale = 71, stamina = 78, fatigue = 22, scandalRisk = 19, starPower = 77, rivalTourTemptation = 48,
      careerEarnings = 34_800_000L, majorsWon = 2, recentForm = -1,
      hallOfFame = false,
      golfRatings = GolfRatings(85, 84, 85, 87, 83, 89)
    ),
    Player(
      "gm11", "Min-Ho Park", "KOR", SportType.GOLF, TourDivision.MENS, "Fairway Metronome",
      24, 11, morale = 83, stamina = 94, fatigue = 6, scandalRisk = 7, starPower = 74, rivalTourTemptation = 15,
      careerEarnings = 11_200_000L, majorsWon = 0, recentForm = 2,
      golfRatings = GolfRatings(80, 95, 88, 84, 86, 80)
    ),
    Player(
      "gm12", "Declan Byrne", "IRL", SportType.GOLF, TourDivision.MENS, "All-Rounder",
      30, 12, morale = 73, stamina = 86, fatigue = 14, scandalRisk = 16, starPower = 71, rivalTourTemptation = 32,
      careerEarnings = 14_700_000L, majorsWon = 0, recentForm = 0,
      golfRatings = GolfRatings(84, 82, 83, 82, 82, 81)
    ),

    // ===== 12 WOMEN'S GOLFERS =====
    Player(
      "gw1", "Soraia Mendes", "BRA", SportType.GOLF, TourDivision.WOMENS, "Iron Striker",
      25, 1, morale = 87, stamina = 93, fatigue = 7, scandalRisk = 8, starPower = 93, rivalTourTemptation = 19,
      careerEarnings = 26_400_000L, majorsWon = 3, recentForm = 5,
      golfRatings = GolfRatings(89, 91, 95, 89, 91, 93)
    ),
    Player(
      "gw2", "Claire Beaumont", "FRA", SportType.GOLF, TourDivision.WOMENS, "Short-Game Wizard",
      27, 2, morale = 83, stamina = 91, fatigue = 9, scandalRisk = 9, starPower = 89, rivalTourTemptation = 16,
      careerEarnings = 21_900_000L, majorsWon = 2, recentForm = 3,
      golfRatings = GolfRatings(83, 92, 91, 95, 92, 90)
    ),
    Player(
      "gw3", "Nadia Lindstrom", "SWE", SportType.GOLF, TourDivision.WOMENS, "Big Hitter",
      24, 3, morale = 84, stamina = 95, fatigue = 5, scandalRisk = 14, starPower = 88, rivalTourTemptation = 29,
      careerEarnings = 15_600_000L, majorsWon = 1, recentForm = 4,
      golfRatings = GolfRatings(95, 82, 88, 84, 88, 87)
    ),
    Player(
      "gw4", "Ji-Yeon Han", "KOR", SportType.GOLF, TourDivision.WOMENS, "Fairway Metronome",
      28, 4, morale = 79, stamina = 90, fatigue = 10, scandalRisk = 5, starPower = 86, rivalTourTemptation = 14,
      careerEarnings = 24_200_000L, majorsWon = 2, recentForm = 2,
      golfRatings = GolfRatings(81, 96, 93, 87, 89, 89)
    ),
    Player(
      "gw5", "Avery Kensington", "USA", SportType.GOLF, TourDivision.WOMENS, "Clutch Putter",
      26, 5, morale = 82, stamina = 92, fatigue = 8, scandalRisk = 11, starPower = 90, rivalTourTemptation = 25,
      careerEarnings = 18_100_000L, majorsWon = 1, recentForm = 3,
      golfRatings = GolfRatings(87, 85, 87, 90, 94, 93)
    ),
    Player(
      "gw6", "Meera Nair", "IND", SportType.GOLF, TourDivision.WOMENS, "Links Tactician",
      25, 6, morale = 85, stamina = 94, fatigue = 6, scandalRisk = 7, starPower = 82, rivalTourTemptation = 17,
      careerEarnings = 9_800_000L, majorsWon = 0, recentForm = 3,
      golfRatings = GolfRatings(84, 90, 89, 88, 87, 84)
    ),
    Player(
      "gw7", "Isla MacLeod", "SCO", SportType.GOLF, TourDivision.WOMENS, "Links Tactician",
      29, 7, morale = 77, stamina = 88, fatigue = 12, scandalRisk = 10, starPower = 80, rivalTourTemptation = 21,
      careerEarnings = 14_300_000L, majorsWon = 1, recentForm = 1,
      golfRatings = GolfRatings(80, 88, 88, 91, 88, 87)
    ),
    Player(
      "gw8", "Yuki Tanabe", "JPN", SportType.GOLF, TourDivision.WOMENS, "Iron Striker",
      23, 8, morale = 88, stamina = 96, fatigue = 4, scandalRisk = 6, starPower = 83, rivalTourTemptation = 11,
      careerEarnings = 7_500_000L, majorsWon = 0, recentForm = 4,
      golfRatings = GolfRatings(82, 91, 93, 84, 86, 82)
    ),
    Player(
      "gw9", "Tessa Calder", "CAN", SportType.GOLF, TourDivision.WOMENS, "Big Hitter",
      27, 9, morale = 76, stamina = 91, fatigue = 9, scandalRisk = 13, starPower = 79, rivalTourTemptation = 23,
      careerEarnings = 11_700_000L, majorsWon = 0, recentForm = 1,
      golfRatings = GolfRatings(93, 79, 85, 81, 84, 80)
    ),
    Player(
      "gw10", "Sofia Ricci", "ITA", SportType.GOLF, TourDivision.WOMENS, "All-Rounder",
      30, 10, morale = 74, stamina = 86, fatigue = 14, scandalRisk = 15, starPower = 75, rivalTourTemptation = 24,
      careerEarnings = 10_400_000L, majorsWon = 0, recentForm = 0,
      golfRatings = GolfRatings(81, 85, 85, 86, 85, 82)
    ),
    Player(
      "gw11", "Hannah Gallagher", "AUS", SportType.GOLF, TourDivision.WOMENS, "Veteran Tactician",
      32, 11, morale = 72, stamina = 83, fatigue = 17, scandalRisk = 12, starPower = 77, rivalTourTemptation = 27,
      careerEarnings = 16_900_000L, majorsWon = 1, recentForm = -1,
      golfRatings = GolfRatings(83, 86, 84, 87, 83, 85)
    ),
    Player(
      "gw12", "Elena Vasquez", "MEX", SportType.GOLF, TourDivision.WOMENS, "Rising Star",
      22, 12, morale = 86, stamina = 97, fatigue = 3, scandalRisk = 10, starPower = 74, rivalTourTemptation = 19,
      careerEarnings = 4_900_000L, majorsWon = 0, recentForm = 3,
      golfRatings = GolfRatings(88, 80, 82, 79, 83, 76)
    ),

    // ===== 12 MEN'S TENNIS PLAYERS =====
    Player(
      "tm1", "Soren Alcaraz-Vance", "ESP", SportType.TENNIS, TourDivision.MENS, "All-Court Artist",
      24, 1, morale = 88, stamina = 95, fatigue = 5, scandalRisk = 8, starPower = 97, rivalTourTemptation = 18,
      careerEarnings = 46_800_000L, majorsWon = 4, recentForm = 5,
      tennisRatings = TennisRatings(89, 96, 90, 93, 96, 97, 91, 93)
    ),
    Player(
      "tm2", "Luka Bellini", "ITA", SportType.TENNIS, TourDivision.MENS, "Baseline Powerhouse",
      25, 2, morale = 85, stamina = 94, fatigue = 6, scandalRisk = 9, starPower = 94, rivalTourTemptation = 20,
      careerEarnings = 39_100_000L, majorsWon = 3, recentForm = 4,
      tennisRatings = TennisRatings(92, 94, 95, 92, 91, 88, 90, 97)
    ),
    Player(
      "tm3", "Sebastian Novak", "SRB", SportType.TENNIS, TourDivision.MENS, "Return Legend",
      34, 3, morale = 79, stamina = 82, fatigue = 18, scandalRisk = 21, starPower = 98, rivalTourTemptation = 34,
      careerEarnings = 112_500_000L, majorsWon = 9, recentForm = 2,
      tennisRatings = TennisRatings(88, 90, 94, 97, 87, 90, 94, 95)
    ),
    Player(
      "tm4", "Arthur Ashford", "GBR", SportType.TENNIS, TourDivision.MENS, "Grass Serve-Volley",
      27, 4, morale = 81, stamina = 91, fatigue = 9, scandalRisk = 12, starPower = 88, rivalTourTemptation = 22,
      careerEarnings = 23_400_000L, majorsWon = 1, recentForm = 3,
      tennisRatings = TennisRatings(94, 88, 86, 84, 89, 78, 96, 88)
    ),
    Player(
      "tm5", "Nikolai Petrov", "EST", SportType.TENNIS, TourDivision.MENS, "Counterpuncher",
      28, 5, morale = 74, stamina = 88, fatigue = 12, scandalRisk = 27, starPower = 83, rivalTourTemptation = 39,
      careerEarnings = 29_200_000L, majorsWon = 1, recentForm = 1,
      tennisRatings = TennisRatings(91, 85, 92, 90, 88, 74, 83, 94)
    ),
    Player(
      "tm6", "Chase Donovan", "USA", SportType.TENNIS, TourDivision.MENS, "Big Server",
      26, 6, morale = 78, stamina = 90, fatigue = 10, scandalRisk = 15, starPower = 86, rivalTourTemptation = 31,
      careerEarnings = 18_700_000L, majorsWon = 0, recentForm = 2,
      tennisRatings = TennisRatings(97, 91, 83, 81, 83, 76, 89, 92)
    ),
    Player(
      "tm7", "Diego Montoya", "ARG", SportType.TENNIS, TourDivision.MENS, "Clay Court Grinder",
      29, 7, morale = 77, stamina = 92, fatigue = 8, scandalRisk = 13, starPower = 80, rivalTourTemptation = 24,
      careerEarnings = 15_900_000L, majorsWon = 0, recentForm = 1,
      tennisRatings = TennisRatings(82, 91, 87, 92, 93, 95, 74, 83)
    ),
    Player(
      "tm8", "Stefanos Papadakis", "GRE", SportType.TENNIS, TourDivision.MENS, "Clay Court Grinder",
      27, 8, morale = 75, stamina = 88, fatigue = 12, scandalRisk = 18, starPower = 82, rivalTourTemptation = 29,
      careerEarnings = 21_400_000L, majorsWon = 0, recentForm = 1,
      tennisRatings = TennisRatings(90, 93, 79, 83, 87, 93, 80, 86)
    ),
    Player(
      "tm9", "Liam McAllister", "AUS", SportType.TENNIS, TourDivision.MENS, "Speed Demon",
      25, 9, morale = 80, stamina = 96, fatigue = 4, scandalRisk = 10, starPower = 81, rivalTourTemptation = 17,
      careerEarnings = 13_600_000L, majorsWon = 0, recentForm = 2,
      tennisRatings = TennisRatings(84, 84, 87, 91, 97, 79, 88, 89)
    ),
    Player(
      "tm10", "Felix Hartmann", "GER", SportType.TENNIS, TourDivision.MENS, "Big Server",
      28, 10, morale = 73, stamina = 86, fatigue = 14, scandalRisk = 25, starPower = 82, rivalTourTemptation = 36,
      careerEarnings = 26_100_000L, majorsWon = 0, recentForm = -1,
      tennisRatings = TennisRatings(94, 85, 91, 84, 84, 86, 82, 88)
    ),
    Player(
      "tm11", "Kenji Sato", "JPN", SportType.TENNIS, TourDivision.MENS, "All-Court Tactician",
      25, 11, morale = 82, stamina = 92, fatigue = 8, scandalRisk = 7, starPower = 79, rivalTourTemptation = 14,
      careerEarnings = 11_300_000L, majorsWon = 0, recentForm = 2,
      tennisRatings = TennisRatings(84, 86, 90, 90, 90, 82, 85, 89)
    ),
    Player(
      "tm12", "Casper Solberg", "NOR", SportType.TENNIS, TourDivision.MENS, "Clay Court Grinder",
      27, 12, morale = 76, stamina = 91, fatigue = 9, scandalRisk = 6, starPower = 77, rivalTourTemptation = 16,
      careerEarnings = 14_800_000L, majorsWon = 0, recentForm = 0,
      tennisRatings = TennisRatings(85, 92, 82, 85, 89, 93, 73, 84)
    ),

    // ===== 12 WOMEN'S TENNIS PLAYERS =====
    Player(
      "tw1", "Klara Lindholm", "POL", SportType.TENNIS, TourDivision.WOMENS, "Clay Court Grinder",
      24, 1, morale = 87, stamina = 94, fatigue = 6, scandalRisk = 7, starPower = 94, rivalTourTemptation = 15,
      careerEarnings = 38_900_000L, majorsWon = 4, recentForm = 5,
      tennisRatings = TennisRatings(86, 95, 92, 94, 94, 98, 82, 91)
    ),
    Player(
      "tw2", "Elena Voronova", "CZE", SportType.TENNIS, TourDivision.WOMENS, "Big Server",
      26, 2, morale = 83, stamina = 90, fatigue = 10, scandalRisk = 11, starPower = 90, rivalTourTemptation = 21,
      careerEarnings = 27_600_000L, majorsWon = 2, recentForm = 3,
      tennisRatings = TennisRatings(95, 93, 89, 86, 86, 83, 95, 92)
    ),
    Player(
      "tw3", "Maya Sterling", "USA", SportType.TENNIS, TourDivision.WOMENS, "Speed Demon",
      22, 3, morale = 88, stamina = 96, fatigue = 4, scandalRisk = 8, starPower = 93, rivalTourTemptation = 19,
      careerEarnings = 22_400_000L, majorsWon = 1, recentForm = 4,
      tennisRatings = TennisRatings(88, 86, 91, 91, 96, 87, 86, 92)
    ),
    Player(
      "tw4", "Camille Laurent", "FRA", SportType.TENNIS, TourDivision.WOMENS, "All-Court Artist",
      26, 4, morale = 82, stamina = 91, fatigue = 9, scandalRisk = 10, starPower = 89, rivalTourTemptation = 18,
      careerEarnings = 21_200_000L, majorsWon = 2, recentForm = 3,
      tennisRatings = TennisRatings(86, 92, 88, 91, 90, 94, 85, 88)
    ),
    Player(
      "tw5", "Ariana Kostova", "BLR", SportType.TENNIS, TourDivision.WOMENS, "Baseline Powerhouse",
      27, 5, morale = 79, stamina = 89, fatigue = 11, scandalRisk = 19, starPower = 87, rivalTourTemptation = 28,
      careerEarnings = 24_800_000L, majorsWon = 2, recentForm = 2,
      tennisRatings = TennisRatings(93, 95, 90, 84, 83, 84, 89, 95)
    ),
    Player(
      "tw6", "Naomi Sato", "JPN", SportType.TENNIS, TourDivision.WOMENS, "Hard-Court Sniper",
      28, 6, morale = 78, stamina = 88, fatigue = 12, scandalRisk = 14, starPower = 91, rivalTourTemptation = 25,
      careerEarnings = 29_300_000L, majorsWon = 3, recentForm = 1,
      tennisRatings = TennisRatings(92, 92, 88, 85, 85, 76, 83, 94)
    ),
    Player(
      "tw7", "Freya Bennett", "GBR", SportType.TENNIS, TourDivision.WOMENS, "Grass Specialist",
      24, 7, morale = 84, stamina = 92, fatigue = 8, scandalRisk = 12, starPower = 84, rivalTourTemptation = 16,
      careerEarnings = 11_900_000L, majorsWon = 0, recentForm = 3,
      tennisRatings = TennisRatings(89, 87, 86, 85, 88, 79, 93, 87)
    ),
    Player(
      "tw8", "Bianca Ferrari", "ITA", SportType.TENNIS, TourDivision.WOMENS, "Counterpuncher",
      26, 8, morale = 81, stamina = 93, fatigue = 7, scandalRisk = 9, starPower = 80, rivalTourTemptation = 14,
      careerEarnings = 13_200_000L, majorsWon = 0, recentForm = 2,
      tennisRatings = TennisRatings(82, 88, 88, 92, 93, 91, 83, 87)
    ),
    Player(
      "tw9", "Zoe Halstead", "AUS", SportType.TENNIS, TourDivision.WOMENS, "All-Court Tactician",
      25, 9, morale = 80, stamina = 90, fatigue = 10, scandalRisk = 10, starPower = 78, rivalTourTemptation = 17,
      careerEarnings = 10_600_000L, majorsWon = 0, recentForm = 1,
      tennisRatings = TennisRatings(87, 86, 87, 86, 87, 81, 90, 88)
    ),
    Player(
      "tw10", "Marta Navarro", "ESP", SportType.TENNIS, TourDivision.WOMENS, "Clay Court Grinder",
      28, 10, morale = 75, stamina = 89, fatigue = 11, scandalRisk = 11, starPower = 76, rivalTourTemptation = 20,
      careerEarnings = 14_500_000L, majorsWon = 0, recentForm = 0,
      tennisRatings = TennisRatings(80, 89, 87, 89, 90, 93, 77, 84)
    ),
    Player(
      "tw11", "Sienna Brooks", "USA", SportType.TENNIS, TourDivision.WOMENS, "Big Server",
      24, 11, morale = 77, stamina = 92, fatigue = 8, scandalRisk = 16, starPower = 79, rivalTourTemptation = 26,
      careerEarnings = 9_100_000L, majorsWon = 0, recentForm = 2,
      tennisRatings = TennisRatings(92, 87, 83, 82, 85, 78, 86, 89)
    ),
    Player(
      "tw12", "Anika Kruger", "GER", SportType.TENNIS, TourDivision.WOMENS, "Rising Star",
      21, 12, morale = 86, stamina = 97, fatigue = 3, scandalRisk = 9, starPower = 75, rivalTourTemptation = 18,
      careerEarnings = 4_600_000L, majorsWon = 0, recentForm = 3,
      tennisRatings = TennisRatings(86, 86, 85, 84, 88, 84, 82, 86)
    )
  )
}
