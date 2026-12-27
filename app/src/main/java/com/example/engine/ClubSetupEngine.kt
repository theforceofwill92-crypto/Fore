package com.example.engine

import com.example.model.CharterDemandType
import com.example.model.CharterRuling
import com.example.model.CharterStatus
import com.example.model.ClubCharterDemand
import com.example.model.EventStatus
import com.example.model.EventTier
import com.example.model.GameState
import com.example.model.GolfFirmness
import com.example.model.GolfSetupSpec
import com.example.model.NewsCategory
import com.example.model.NewsItem
import com.example.model.SportType
import com.example.model.TennisBallSpec
import com.example.model.TennisRoofPolicy
import com.example.model.TennisSetupSpec
import com.example.model.Tournament
import com.example.model.Venue
import kotlin.random.Random

data class SetupArchetypeImpact(
  val favored: List<String>,
  val penalized: List<String>,
  val summary: String
)

/**
 * Manages Country Club Charter Wars with autonomous member boards and pre-tournament
 * Golf Stimpmeter/rough/firmness & Tennis Court Pace Index (CPI)/ball/roof setup tuning.
 */
object ClubSetupEngine {

  val STIMP_OPTIONS = listOf(10.5, 11.5, 12.5, 13.5, 14.0)
  val ROUGH_OPTIONS = listOf(1.5, 2.5, 3.5, 4.5)
  val CPI_OPTIONS = listOf(26, 32, 38, 44, 50)
  const val RELOCATION_FEE = 750_000L

  fun effectiveGolfSetup(tournament: Tournament, venue: Venue?): GolfSetupSpec =
    tournament.activeGolfSetup ?: venue?.defaultGolfSetup ?: GolfSetupSpec()

  fun effectiveTennisSetup(tournament: Tournament, venue: Venue?): TennisSetupSpec =
    tournament.activeTennisSetup ?: venue?.defaultTennisSetup ?: TennisSetupSpec()

  fun golfSetupBadge(setup: GolfSetupSpec): String {
    val stimp = if (setup.stimpmeter % 1.0 == 0.0) {
      setup.stimpmeter.toInt().toString()
    } else {
      "%.1f".format(setup.stimpmeter)
    }
    return "Stimp $stimp • ${setup.firmness.label}"
  }

  fun tennisSetupBadge(setup: TennisSetupSpec): String =
    "CPI ${setup.courtPaceIndex} • ${setup.ballSpec.label}"

  fun golfArchetypeImpact(setup: GolfSetupSpec): SetupArchetypeImpact {
    val favored = mutableListOf<String>()
    val penalized = mutableListOf<String>()
    val notes = mutableListOf<String>()

    if (setup.stimpmeter >= 13.5 || setup.firmness == GolfFirmness.BAKED) {
      favored += "Putters & Short Game"
      penalized += "Missed-Green Bombers"
      notes += "Lightning greens punish misses"
    } else if (setup.stimpmeter <= 11.5 && setup.firmness == GolfFirmness.SOFT) {
      favored += "Pin-Seekers & Bombers"
      penalized += "Touch Scramblers"
      notes += "Receptive dartboard setup"
    }

    if (setup.roughInches >= 3.5) {
      favored += "Fairway Finders"
      penalized += "Errant Power Hitters"
      notes += "${"%.1f".format(setup.roughInches)}\" penal rough"
    } else if (setup.roughInches <= 1.5) {
      favored += "Long Drivers"
      notes += "Wide forgiving landing zones"
    }

    if (favored.isEmpty()) favored += "All-Rounders"
    if (penalized.isEmpty()) penalized += "None (Neutral)"
    val summary = if (notes.isEmpty()) "Balanced championship test" else notes.joinToString(" • ")
    return SetupArchetypeImpact(favored.distinct(), penalized.distinct(), summary)
  }

  fun tennisArchetypeImpact(setup: TennisSetupSpec): SetupArchetypeImpact {
    val favored = mutableListOf<String>()
    val penalized = mutableListOf<String>()
    val notes = mutableListOf<String>()

    if (setup.courtPaceIndex >= 44 || setup.ballSpec == TennisBallSpec.FAST_LOW_BOUNCE) {
      favored += "Big Servers & Grass"
      penalized += "Deep-Court Grinders"
      notes += "Skidding fast bounce"
    } else if (setup.courtPaceIndex <= 32 || setup.ballSpec == TennisBallSpec.HEAVY_FUZZ) {
      favored += "Movers & Clay Returners"
      penalized += "Serve-and-Volley"
      notes += "High-friction heavy rallies"
    }

    if (setup.roofPolicy == TennisRoofPolicy.RETRACTABLE_STRICT) {
      notes += "Indoor-calm roof policy"
    } else {
      notes += "Wind & glare in play"
    }

    if (favored.isEmpty()) favored += "All-Court Pros"
    if (penalized.isEmpty()) penalized += "None (Neutral)"
    return SetupArchetypeImpact(favored.distinct(), penalized.distinct(), notes.joinToString(" • "))
  }

  /**
   * Scans upcoming Majors & Signature 1000 events 1..3 weeks ahead.
   * Member boards with strictness >= 60 or satisfaction < 65 issue a ClubCharterDemand.
   */
  fun evaluateClubCharters(
    state: GameState,
    rng: Random = Random.Default
  ): Pair<GameState, List<NewsItem>> {
    val existingTournamentIds = state.pendingClubCharters.map { it.tournamentId }.toSet()
    val newDemands = mutableListOf<ClubCharterDemand>()
    val newsItems = mutableListOf<NewsItem>()

    val windowEvents = state.tournaments.filter { t ->
      t.status == EventStatus.UPCOMING &&
        !t.charterRelocated &&
        (t.tier == EventTier.MAJOR_SLAM || t.tier == EventTier.SIGNATURE_1000) &&
        (t.week - state.currentWeek) in 1..3 &&
        t.id !in existingTournamentIds
    }

    for (tournament in windowEvents) {
      val venue = state.venueById(tournament.venueId) ?: continue
      if (venue.charterStrictness < 60 && venue.boardSatisfaction >= 65) continue

      val candidateTypes = when {
        venue.charterStrictness >= 85 && tournament.tier == EventTier.MAJOR_SLAM -> listOf(
          CharterDemandType.HERITAGE_DRESS_CODE,
          CharterDemandType.CAP_GALLERY,
          CharterDemandType.NO_BROADCAST_TOWERS
        )
        venue.broadcastLevel >= 4 -> listOf(
          CharterDemandType.NO_BROADCAST_TOWERS,
          CharterDemandType.MEMBERS_ONLY_HOSPITALITY,
          CharterDemandType.CAP_GALLERY
        )
        else -> CharterDemandType.entries
      }
      val demandType = candidateTypes[rng.nextInt(candidateTypes.size)]
      val hostingFeeDelta = when (demandType) {
        CharterDemandType.CAP_GALLERY -> -350_000L
        CharterDemandType.NO_BROADCAST_TOWERS -> -200_000L
        CharterDemandType.MEMBERS_ONLY_HOSPITALITY -> -250_000L
        CharterDemandType.DATE_LOCK -> -150_000L
        CharterDemandType.HERITAGE_DRESS_CODE -> 0L
      }
      val prestigeBonus = when (demandType) {
        CharterDemandType.HERITAGE_DRESS_CODE -> 2
        else -> 1
      }
      val temperament = (100 - venue.boardSatisfaction + (venue.charterStrictness / 3)).coerceIn(25, 98)

      val demand = ClubCharterDemand(
        id = "chr_${tournament.id}_s${state.seasonYear}_w${state.currentWeek}",
        venueId = venue.id,
        tournamentId = tournament.id,
        week = tournament.week,
        demandType = demandType,
        boardTemperament = temperament,
        hostingFeeDelta = hostingFeeDelta,
        prestigeBonus = prestigeBonus,
        status = CharterStatus.PENDING
      )
      newDemands += demand
      newsItems += NewsItem(
        id = "n_${demand.id}",
        week = state.currentWeek,
        season = state.seasonYear,
        category = NewsCategory.VENUE,
        headline = "Charter Dispute: ${venue.name} Demands ${demandType.label}",
        detail = "${tournament.name} (Wk ${tournament.week}) • Board Sat ${venue.boardSatisfaction}% • Rule under Tour → Charter Desk."
      )
    }

    if (newDemands.isEmpty()) return state to emptyList()
    return state.copy(
      pendingClubCharters = newDemands + state.pendingClubCharters,
      newsFeed = (newsItems + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to newsItems
  }

  /**
   * Resolves a pending member-board charter demand with Concede, Overrule, or Relocate Backup.
   */
  fun resolveClubCharter(
    state: GameState,
    demandId: String,
    ruling: CharterRuling
  ): Pair<GameState, String> {
    val demand = state.pendingClubCharters.firstOrNull {
      it.id == demandId && it.status == CharterStatus.PENDING
    } ?: return state to "Charter demand not found"

    val venue = state.venueById(demand.venueId) ?: return state to "Host venue not found"
    val tournament = state.tournaments.firstOrNull { it.id == demand.tournamentId }
      ?: return state to "Tournament not found"

    return when (ruling) {
      CharterRuling.CONCEDE -> {
        val nextSat = (venue.boardSatisfaction + 14).coerceAtMost(100)
        val updatedVenues = state.venues.map { v ->
          if (v.id == venue.id) {
            v.copy(
              boardSatisfaction = nextSat,
              prestige = (v.prestige + demand.prestigeBonus).coerceAtMost(99)
            )
          } else v
        }
        val updatedTourneys = state.tournaments.map { t ->
          if (t.id != tournament.id) t else when (demand.demandType) {
            CharterDemandType.CAP_GALLERY -> t.copy(charterGateMultiplier = 0.85)
            CharterDemandType.MEMBERS_ONLY_HOSPITALITY -> t.copy(charterGateMultiplier = 0.90)
            CharterDemandType.NO_BROADCAST_TOWERS -> t.copy(charterTvRatingPenalty = t.charterTvRatingPenalty + 3)
            else -> t
          }
        }
        val updatedPlayers = if (demand.demandType == CharterDemandType.HERITAGE_DRESS_CODE) {
          state.players.map { p ->
            if (!p.retired && p.sport == tournament.sport) {
              p.copy(morale = (p.morale - 2).coerceAtLeast(20))
            } else p
          }
        } else state.players

        val updatedDemands = state.pendingClubCharters.map { d ->
          if (d.id == demand.id) d.copy(status = CharterStatus.CONCEDED) else d
        }
        val news = NewsItem(
          id = "n_chr_con_${demand.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.VENUE,
          headline = "Charter Conceded: ${venue.name} (${demand.demandType.label})",
          detail = "Board satisfaction lifted to $nextSat% (+14) • Prestige +${demand.prestigeBonus}. ${demand.demandType.impactSummary}."
        )
        state.copy(
          venues = updatedVenues,
          tournaments = updatedTourneys,
          players = updatedPlayers,
          tourPrestige = (state.tourPrestige + demand.prestigeBonus).coerceAtMost(100),
          pendingClubCharters = updatedDemands,
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "Conceded to ${venue.name} (+14 board satisfaction)"
      }

      CharterRuling.OVERRULE -> {
        val nextSat = (venue.boardSatisfaction - 18).coerceAtLeast(0)
        val boycotted = nextSat < 30
        val nextStatus = if (boycotted) CharterStatus.BOYCOTTED else CharterStatus.OVERRULED
        val updatedVenues = state.venues.map { v ->
          if (v.id == venue.id) v.copy(boardSatisfaction = nextSat) else v
        }
        val activeDealIds = state.activeSponsorDeals.values.filterNotNull().toSet()
        val updatedBrands = state.brands.map { b ->
          if (b.id in activeDealIds) {
            b.copy(renewalSatisfaction = (b.renewalSatisfaction + 5).coerceAtMost(110))
          } else b
        }
        val updatedDemands = state.pendingClubCharters.map { d ->
          if (d.id == demand.id) d.copy(status = nextStatus) else d
        }
        val news = NewsItem(
          id = "n_chr_ovr_${demand.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = if (boycotted) NewsCategory.BOARD else NewsCategory.VENUE,
          headline = if (boycotted) {
            "REVOLT! ${venue.name} Board Threatens Boycott!"
          } else {
            "Tour Overrules ${venue.name} Charter Demand"
          },
          detail = if (boycotted) {
            "Board sat fell to $nextSat% (<30). Full broadcast upside kept & sponsors +5, but relocate before tee-off!"
          } else {
            "Kept full gate & TV upside. Sponsors +5 renewal satisfaction; board sat slipped to $nextSat%."
          }
        )
        state.copy(
          venues = updatedVenues,
          brands = updatedBrands,
          commissionerApproval = (state.commissionerApproval + if (boycotted) -4 else 0).coerceIn(10, 100),
          tourPrestige = (state.tourPrestige + if (boycotted) -2 else 0).coerceIn(25, 100),
          pendingClubCharters = updatedDemands,
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to if (boycotted) {
          "${venue.name} board in REVOLT ($nextSat%)! Sponsors +5"
        } else {
          "Overruled ${venue.name} • Sponsors +5 sat (Board $nextSat%)"
        }
      }

      CharterRuling.RELOCATE_BACKUP -> {
        val backupVenue = tournament.alternateVenueId?.let { state.venueById(it) }
          ?: state.venues
            .filter { v ->
              v.id != venue.id &&
                if (tournament.sport == SportType.GOLF) v.supportsGolf else v.supportsTennis
            }
            .minByOrNull { it.charterStrictness }
          ?: return state to "No compatible backup venue available"

        val updatedTourneys = state.tournaments.map { t ->
          if (t.id == tournament.id) {
            t.copy(
              venueId = backupVenue.id,
              alternateVenueId = venue.id,
              charterRelocated = true,
              charterGateMultiplier = 1.0,
              charterTvRatingPenalty = 0,
              tennisSurface = if (t.sport == SportType.TENNIS) {
                backupVenue.primarySurface ?: t.tennisSurface
              } else t.tennisSurface
            )
          } else t
        }
        val updatedDemands = state.pendingClubCharters.map { d ->
          if (d.id == demand.id) d.copy(status = CharterStatus.OVERRULED) else d
        }
        val news = NewsItem(
          id = "n_chr_rel_${demand.id}",
          week = state.currentWeek,
          season = state.seasonYear,
          category = NewsCategory.VENUE,
          headline = "${tournament.name} Relocated to ${backupVenue.name}!",
          detail = "Moved away from ${venue.name} (-${FinanceEngine.formatMoneyCompact(RELOCATION_FEE)} fee, -1 prestige). Board leverage neutralized."
        )
        state.copy(
          treasury = state.treasury - RELOCATION_FEE,
          tourPrestige = (state.tourPrestige - 1).coerceAtLeast(25),
          commissionerApproval = (state.commissionerApproval - 1).coerceAtLeast(10),
          tournaments = updatedTourneys,
          pendingClubCharters = updatedDemands,
          newsFeed = (listOf(news) + state.newsFeed).take(40),
          lastSavedTimestamp = System.currentTimeMillis()
        ) to "Relocated to ${backupVenue.name} (-$750K fee, -1 prestige)"
      }
    }
  }

  /**
   * Tunes pre-tournament Golf Stimpmeter / Rough / Firmness setup.
   * Extreme setups shift morale (+4 favored archetypes, -5 penalized archetypes) and log media reaction.
   */
  fun applyGolfSetup(
    state: GameState,
    tournamentId: String,
    setup: GolfSetupSpec
  ): Pair<GameState, String> {
    val idx = state.tournaments.indexOfFirst { it.id == tournamentId }
    if (idx < 0) return state to "Tournament not found"
    val tournament = state.tournaments[idx]
    if (tournament.sport != SportType.GOLF) return state to "Not a Golf event"
    if (tournament.status == EventStatus.COMPLETE) return state to "Event already completed"

    val prev = effectiveGolfSetup(tournament, state.venueById(tournament.venueId))
    if (prev == setup && tournament.activeGolfSetup != null) {
      return state to golfSetupBadge(setup)
    }

    val updatedTourneys = state.tournaments.toMutableList().apply {
      set(idx, tournament.copy(activeGolfSetup = setup))
    }

    var favoredCount = 0
    var penalizedCount = 0
    val isLightning = setup.stimpmeter >= 13.5 || setup.firmness == GolfFirmness.BAKED
    val isThickRough = setup.roughInches >= 3.5
    val isSoftWide = setup.stimpmeter <= 11.5 && setup.firmness == GolfFirmness.SOFT && setup.roughInches <= 2.5

    val updatedPlayers = if (isLightning || isThickRough || isSoftWide) {
      state.players.map { p ->
        val g = p.golfRatings
        if (p.retired || p.sport != SportType.GOLF || g == null) return@map p
        val delta = when {
          isLightning && (g.putting >= 84 || g.shortGame >= 84) -> { favoredCount++; 4 }
          isLightning && (g.putting <= 76 && g.shortGame <= 76) -> { penalizedCount++; -5 }
          isThickRough && g.drivingAccuracy >= 84 -> { favoredCount++; 4 }
          isThickRough && g.drivingAccuracy <= 76 && g.drivingDistance >= 82 -> { penalizedCount++; -5 }
          isSoftWide && g.drivingDistance >= 84 -> { favoredCount++; 4 }
          isSoftWide && g.drivingDistance <= 76 && g.shortGame >= 82 -> { penalizedCount++; -5 }
          else -> 0
        }
        if (delta == 0) p else p.copy(morale = (p.morale + delta).coerceIn(20, 100))
      }
    } else state.players

    val impact = golfArchetypeImpact(setup)
    val badge = golfSetupBadge(setup)
    val reactionDetail = if (favoredCount + penalizedCount > 0) {
      "${impact.summary} • Morale +4 ($favoredCount favored) / -5 ($penalizedCount penalized)."
    } else {
      "${impact.summary} • Rough ${"%.1f".format(setup.roughInches)}\"."
    }
    val news = NewsItem(
      id = "n_gsetup_${tournament.id}_${System.currentTimeMillis() % 100_000}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.GOLF,
      headline = "Course Setup Locked: ${tournament.name} ($badge)",
      detail = reactionDetail
    )

    return state.copy(
      tournaments = updatedTourneys,
      players = updatedPlayers,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "$badge • ${impact.favored.first()}"
  }

  /**
   * Tunes pre-tournament Tennis Court Pace Index (CPI) / Ball Spec / Roof Policy setup.
   * Extreme setups shift morale (+4 favored archetypes, -5 penalized archetypes) and log media reaction.
   */
  fun applyTennisSetup(
    state: GameState,
    tournamentId: String,
    setup: TennisSetupSpec
  ): Pair<GameState, String> {
    val idx = state.tournaments.indexOfFirst { it.id == tournamentId }
    if (idx < 0) return state to "Tournament not found"
    val tournament = state.tournaments[idx]
    if (tournament.sport != SportType.TENNIS) return state to "Not a Tennis event"
    if (tournament.status == EventStatus.COMPLETE) return state to "Event already completed"

    val prev = effectiveTennisSetup(tournament, state.venueById(tournament.venueId))
    if (prev == setup && tournament.activeTennisSetup != null) {
      return state to tennisSetupBadge(setup)
    }

    val updatedTourneys = state.tournaments.toMutableList().apply {
      set(idx, tournament.copy(activeTennisSetup = setup))
    }

    var favoredCount = 0
    var penalizedCount = 0
    val isFastCourt = setup.courtPaceIndex >= 44 || setup.ballSpec == TennisBallSpec.FAST_LOW_BOUNCE
    val isSlowCourt = setup.courtPaceIndex <= 32 || setup.ballSpec == TennisBallSpec.HEAVY_FUZZ

    val updatedPlayers = if (isFastCourt || isSlowCourt) {
      state.players.map { p ->
        val t = p.tennisRatings
        if (p.retired || p.sport != SportType.TENNIS || t == null) return@map p
        val delta = when {
          isFastCourt && (t.serve >= 84 || t.grassRating >= 84) -> { favoredCount++; 4 }
          isFastCourt && (t.serve <= 76 && t.movement >= 82) -> { penalizedCount++; -5 }
          isSlowCourt && (t.movement >= 84 || t.returnGame >= 84 || t.clayRating >= 84) -> { favoredCount++; 4 }
          isSlowCourt && (t.serve >= 84 && t.clayRating <= 78) -> { penalizedCount++; -5 }
          else -> 0
        }
        if (delta == 0) p else p.copy(morale = (p.morale + delta).coerceIn(20, 100))
      }
    } else state.players

    val impact = tennisArchetypeImpact(setup)
    val badge = tennisSetupBadge(setup)
    val reactionDetail = if (favoredCount + penalizedCount > 0) {
      "${impact.summary} • Morale +4 ($favoredCount favored) / -5 ($penalizedCount penalized)."
    } else {
      "${impact.summary} • ${setup.roofPolicy.label}."
    }
    val news = NewsItem(
      id = "n_tsetup_${tournament.id}_${System.currentTimeMillis() % 100_000}",
      week = state.currentWeek,
      season = state.seasonYear,
      category = NewsCategory.TENNIS,
      headline = "Court Spec Set: ${tournament.name} ($badge)",
      detail = reactionDetail
    )

    return state.copy(
      tournaments = updatedTourneys,
      players = updatedPlayers,
      newsFeed = (listOf(news) + state.newsFeed).take(40),
      lastSavedTimestamp = System.currentTimeMillis()
    ) to "$badge • ${impact.favored.first()}"
  }
}
