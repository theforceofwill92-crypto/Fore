package com.example.engine

import com.example.model.GameState
import com.example.model.SaveCommitResult
import com.example.model.SaveHealthState
import com.example.model.SaveStatusSnapshot
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.File
import java.io.FileOutputStream
import java.util.ArrayDeque

/**
 * Hardened save normalization, serialized atomic commit queue with verification
 * read-back, strict slot isolation, and end-of-season integrity auditing.
 */
object SaveGuard {

  val PRIMARY_SLOTS: List<String> = listOf("slot_1", "slot_2", "slot_3")

  private val commitLock = Any()
  private val pendingQueue = ArrayDeque<() -> SaveCommitResult>()
  private var isDraining = false

  private val listKeysDefaultEmpty = listOf(
    "usedDecisionIds",
    "hallOfFameIds",
    "hofNomineeIds",
    "brands",
    "pendingSponsorBids",
    "pairingHistory",
    "rivalryRecords",
    "pendingDefections",
    "activeBrandRenewals",
    "teamCupCareerLedger",
    "teamCupUndefeatedLedger",
    "teamCupPeakStreakNotes",
    "pendingClubCharters",
    "pendingMediaBids",
    "scheduledCrossovers",
    "openIntegrityCases",
    "pendingRivalOffers",
    "hallOfFamePlaques",
    "newsFeed",
    "ledger",
    "treasuryHistory",
    "approvalHistory",
    "seasonArchive",
    "auditLog"
  )

  private val mapKeysDefaultEmpty = listOf(
    "activeSponsorDeals",
    "defectionCountByCategory",
    "activeConcessionsByCategory",
    "mediaDeals",
    "rulebook"
  )

  /**
   * Sanitizes and parses raw JSON (including older/partial saves from earlier versions
   * missing newly introduced keys or containing unknown legacy fields such as supportStaff,
   * pendingStaffPoaches, or academies) into a fully hydrated GameState.
   */
  fun normalizeRawJson(rawJson: String, moshi: Moshi): Result<GameState> = runCatching {
    require(rawJson.isNotBlank()) { "Save JSON is empty" }
    val mapType = Types.newParameterizedType(
      MutableMap::class.java,
      String::class.java,
      Any::class.java
    )
    val mapAdapter = moshi.adapter<MutableMap<String, Any?>>(mapType)
    val rawMap = mapAdapter.fromJson(rawJson) ?: error("Invalid JSON object")

    val sanitized = sanitizeRootMap(rawMap)
    val normalizedJson = mapAdapter.toJson(sanitized)
    val stateAdapter = moshi.adapter(GameState::class.java)
    val parsed = stateAdapter.fromJson(normalizedJson) ?: error("Could not hydrate GameState")
    normalizeLeagueState(parsed)
  }

  /**
   * Injects safe defaults for every field added across Prompts 1-15 so missing or null
   * JSON keys never throw during Moshi deserialization.
   */
  @Suppress("UNCHECKED_CAST")
  private fun sanitizeRootMap(raw: MutableMap<String, Any?>): MutableMap<String, Any?> {
    val root = LinkedHashMap<String, Any?>(raw)

    // Remove legacy/optional unmodeled extension keys cleanly without crashing
    listOf("supportStaff", "pendingStaffPoaches", "academies").forEach { root.remove(it) }

    // Scalar defaults
    if (root["tourName"] !is String || (root["tourName"] as String).isBlank()) root["tourName"] = "Gilded Tour"
    if (root["commissionerName"] !is String || (root["commissionerName"] as String).isBlank()) root["commissionerName"] = "Director Vance"
    if (root["seasonYear"] !is Number) root["seasonYear"] = 2026
    if (root["currentWeek"] !is Number) root["currentWeek"] = 1
    if (root["maxWeeks"] !is Number) root["maxWeeks"] = 44
    if (root["treasury"] !is Number) root["treasury"] = 28_500_000L
    if (root["commissionerApproval"] !is Number) root["commissionerApproval"] = 72
    if (root["tourPrestige"] !is Number) root["tourPrestige"] = 70
    if (root["equipmentRollbackActive"] !is Boolean) root["equipmentRollbackActive"] = false
    if (root["lastSeasonMajorRatingAvg"] !is Number) root["lastSeasonMajorRatingAvg"] = 72
    if (root["rulebookEnforcementsThisSeason"] !is Number) root["rulebookEnforcementsThisSeason"] = 0
    if (root["windowCollisionCount"] !is Number) root["windowCollisionCount"] = 0
    if (root["congressConvenedYear"] !is Number) root["congressConvenedYear"] = 0
    if (root["lastSavedTimestamp"] !is Number) root["lastSavedTimestamp"] = System.currentTimeMillis()
    if (root["saveVersion"] !is Number) root["saveVersion"] = 11

    // Enum defaults if missing/null
    if (root["divisionMode"] !is String) root["divisionMode"] = "COMBINED"
    if (root["tourFocus"] !is String) root["tourFocus"] = "DUAL_COMMISSIONER"
    if (root["startingEra"] !is String) root["startingEra"] = "MODERN_STREAMING"
    if (root["commissionerArchetype"] !is String) root["commissionerArchetype"] = "CORPORATE_MOGUL"

    // Default all list fields
    listKeysDefaultEmpty.forEach { key ->
      val value = root[key]
      root[key] = when (value) {
        is List<*> -> value.filterNotNull()
        else -> emptyList<Any>()
      }
    }

    // Default all map fields
    mapKeysDefaultEmpty.forEach { key ->
      val value = root[key]
      root[key] = when (value) {
        is Map<*, *> -> LinkedHashMap<String, Any?>().apply {
          value.forEach { (k, v) -> if (k is String) put(k, v) }
        }
        else -> emptyMap<String, Any?>()
      }
    }

    // Default rivalTour nested object
    val rawRival = root["rivalTour"] as? Map<*, *>
    val rivalMap = LinkedHashMap<String, Any?>()
    rivalMap["name"] = (rawRival?.get("name") as? String)?.takeIf { it.isNotBlank() } ?: "Sovereign League"
    rivalMap["warChest"] = (rawRival?.get("warChest") as? Number) ?: 42_000_000L
    rivalMap["aggression"] = (rawRival?.get("aggression") as? Number) ?: 48
    rivalMap["rosterIds"] = (rawRival?.get("rosterIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList<String>()
    rivalMap["eventsHeld"] = (rawRival?.get("eventsHeld") as? Number) ?: 0
    rivalMap["tvShareStealPct"] = (rawRival?.get("tvShareStealPct") as? Number) ?: 0.0
    rivalMap["truceStatus"] = (rawRival?.get("truceStatus") as? String) ?: "COLD_WAR"
    root["rivalTour"] = rivalMap

    // Default newly added fields inside players[]
    val rawPlayers = root["players"] as? List<*>
    if (rawPlayers != null) {
      root["players"] = rawPlayers.mapNotNull { entry ->
        val p = (entry as? Map<*, *>)?.let { LinkedHashMap<String, Any?>().apply { it.forEach { (k, v) -> if (k is String) put(k, v) } } }
          ?: return@mapNotNull null
        if (p["endorsedBrandIds"] !is Map<*, *>) p["endorsedBrandIds"] = emptyMap<String, String?>()
        if (p["brandLoyalty"] !is Number) p["brandLoyalty"] = 72
        if (p["suspendedWeeksRemaining"] !is Number) p["suspendedWeeksRemaining"] = 0
        if (p["onRivalTour"] !is Boolean) p["onRivalTour"] = false
        if (p["bannedFromMajors"] !is Boolean) p["bannedFromMajors"] = false
        if (p["reentryFineDue"] !is Number) p["reentryFineDue"] = 0L
        if (p["wonMajorLegs"] !is List<*>) p["wonMajorLegs"] = emptyList<String>()
        if (p["majorLegWinCounts"] !is Map<*, *>) p["majorLegWinCounts"] = emptyMap<String, Int>()
        p
      }
    }

    // Default newly added fields inside venues[]
    val rawVenues = root["venues"] as? List<*>
    if (rawVenues != null) {
      root["venues"] = rawVenues.mapNotNull { entry ->
        val v = (entry as? Map<*, *>)?.let { LinkedHashMap<String, Any?>().apply { it.forEach { (k, v) -> if (k is String) put(k, v) } } }
          ?: return@mapNotNull null
        if (v["boardSatisfaction"] !is Number) v["boardSatisfaction"] = 72
        if (v["charterStrictness"] !is Number) v["charterStrictness"] = 55
        v
      }
    }

    // Default newly added fields inside tournaments[]
    val rawTournaments = root["tournaments"] as? List<*>
    if (rawTournaments != null) {
      root["tournaments"] = rawTournaments.mapNotNull { entry ->
        val t = (entry as? Map<*, *>)?.let { LinkedHashMap<String, Any?>().apply { it.forEach { (k, v) -> if (k is String) put(k, v) } } }
          ?: return@mapNotNull null
        if (t["charterGateMultiplier"] !is Number) t["charterGateMultiplier"] = 1.0
        if (t["charterTvRatingPenalty"] !is Number) t["charterTvRatingPenalty"] = 0
        if (t["charterRelocated"] !is Boolean) t["charterRelocated"] = false
        if (t["windowCollisionPenalty"] !is Number) t["windowCollisionPenalty"] = 0
        t
      }
    }

    // Default nested activeTeamCup nulls cleanly if malformed
    val rawCup = root["activeTeamCup"]
    if (rawCup != null && rawCup !is Map<*, *>) {
      root["activeTeamCup"] = null
    } else if (rawCup is Map<*, *>) {
      val cup = LinkedHashMap<String, Any?>()
      rawCup.forEach { (k, v) -> if (k is String) cup[k] = v }
      if (cup["blueRosterIds"] !is List<*>) cup["blueRosterIds"] = emptyList<String>()
      if (cup["goldRosterIds"] !is List<*>) cup["goldRosterIds"] = emptyList<String>()
      if (cup["matches"] !is List<*>) cup["matches"] = emptyList<Any>()
      if (cup["activeDay"] !is Number) cup["activeDay"] = 1
      if (cup["tiebreakTriggered"] !is Boolean) cup["tiebreakTriggered"] = false
      root["activeTeamCup"] = cup
    }

    return root
  }

  /**
   * Hydrates an in-memory GameState across every subsystem introduced in Prompts 1-15
   * so no empty map/list or stale reference can cause runtime errors.
   */
  fun normalizeLeagueState(raw: GameState): GameState {
    val withBrands = SponsorEngine.ensureBrandsHydrated(raw)
    val withMedia = BroadcastCrossoverEngine.ensureMediaHydrated(withBrands)
    val withGov = GovernanceIntegrityEngine.ensureGovernanceHydrated(withMedia)
    val withRival = RivalTourEngine.ensureRivalHydrated(withGov)
    val withPlaques = LegacyShowcaseEngine.ensurePlaquesHydrated(withRival)

    val validTournamentIds = withPlaques.tournaments.map { it.id }.toSet()
    val safeTeamCup = withPlaques.activeTeamCup?.takeIf { it.tournamentId in validTournamentIds }
    val maxW = withPlaques.maxWeeks.coerceAtLeast(1)

    return withPlaques.copy(
      tourName = withPlaques.tourName.ifBlank { "Gilded Tour" },
      commissionerName = withPlaques.commissionerName.ifBlank { "Director Vance" },
      maxWeeks = maxW,
      currentWeek = withPlaques.currentWeek.coerceIn(1, maxW),
      commissionerApproval = withPlaques.commissionerApproval.coerceIn(0, 100),
      tourPrestige = withPlaques.tourPrestige.coerceIn(0, 100),
      lastSeasonMajorRatingAvg = withPlaques.lastSeasonMajorRatingAvg.coerceIn(0, 100),
      activeTeamCup = safeTeamCup,
      auditLog = withPlaques.auditLog.take(12),
      saveVersion = maxOf(withPlaques.saveVersion, 12)
    )
  }

  /**
   * Executes a synchronous write through the single serialized commit queue using
   * a temporary file, full read-back verification, and atomic replace.
   */
  fun enqueueAtomicCommit(
    targetFile: File,
    payloadJson: String,
    slotId: String,
    verify: (String) -> Boolean
  ): SaveCommitResult {
    val task: () -> SaveCommitResult = {
      commitAtomicInternal(targetFile, payloadJson, slotId, verify)
    }
    var result: SaveCommitResult? = null
    synchronized(commitLock) {
      pendingQueue.addLast(task)
      if (!isDraining) {
        isDraining = true
        try {
          while (pendingQueue.isNotEmpty()) {
            val next = pendingQueue.removeFirst()
            val out = next()
            if (next === task) result = out
          }
        } finally {
          isDraining = false
        }
      }
    }
    return result ?: task()
  }

  private fun commitAtomicInternal(
    targetFile: File,
    payloadJson: String,
    slotId: String,
    verify: (String) -> Boolean
  ): SaveCommitResult {
    val now = System.currentTimeMillis()
    val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
    return try {
      targetFile.parentFile?.mkdirs()
      val bytes = payloadJson.toByteArray(Charsets.UTF_8)
      FileOutputStream(tmpFile).use { fos ->
        fos.write(bytes)
        fos.flush()
        runCatching { fos.fd.sync() }
      }

      // Verification read-back before replacing live slot file
      val readBack = tmpFile.readText(Charsets.UTF_8)
      if (readBack != payloadJson) {
        tmpFile.delete()
        return SaveCommitResult(
          ok = false,
          error = "Save verification mismatch on $slotId",
          slotId = slotId,
          timestamp = now
        )
      }
      if (!verify(readBack)) {
        tmpFile.delete()
        return SaveCommitResult(
          ok = false,
          error = "Save verification parse failed on $slotId",
          slotId = slotId,
          timestamp = now
        )
      }

      if (targetFile.exists()) {
        val renamed = tmpFile.renameTo(targetFile)
        if (!renamed) {
          tmpFile.copyTo(targetFile, overwrite = true)
          tmpFile.delete()
        }
      } else {
        if (!tmpFile.renameTo(targetFile)) {
          tmpFile.copyTo(targetFile, overwrite = true)
          tmpFile.delete()
        }
      }
      SaveCommitResult(ok = true, error = null, slotId = slotId, timestamp = now)
    } catch (e: Exception) {
      runCatching { if (tmpFile.exists()) tmpFile.delete() }
      SaveCommitResult(
        ok = false,
        error = e.message ?: "Disk write failure",
        slotId = slotId,
        timestamp = now
      )
    }
  }

  fun sanitizeSlotId(slotId: String): String {
    val cleaned = slotId.trim().replace(Regex("[^a-zA-Z0-9_]"), "_")
    return if (cleaned.isBlank()) "slot_1" else cleaned
  }

  fun isPrimarySlot(slotId: String): Boolean = slotId in PRIMARY_SLOTS

  fun buildStatusSnapshot(result: SaveCommitResult, label: String): SaveStatusSnapshot =
    if (result.ok) {
      SaveStatusSnapshot(
        state = SaveHealthState.SAVED,
        slotId = result.slotId,
        message = "Saved to $label",
        updatedAt = result.timestamp
      )
    } else {
      SaveStatusSnapshot(
        state = SaveHealthState.ERROR,
        slotId = result.slotId,
        message = result.error ?: "Save failed",
        updatedAt = result.timestamp
      )
    }

  /**
   * Post-season integrity audit executed after Week 44 rollover (and runnable on demand
   * from the Commissioner Sandbox):
   * - Prunes orphaned player/venue/tournament IDs across every subsystem
   * - Clamps all player ratings to 50..99 and meters to 0..100
   * - Recalculates contiguous worldRank values (1..N) per sport & division
   * - Records a concise health line into GameState.auditLog
   */
  fun runSeasonIntegrityAudit(state: GameState): Pair<GameState, String> {
    var orphansPruned = 0
    var valuesClamped = 0

    fun clampInt(value: Int, min: Int, max: Int): Int {
      val clamped = value.coerceIn(min, max)
      if (clamped != value) valuesClamped++
      return clamped
    }

    fun clampDouble(value: Double, min: Double, max: Double): Double {
      val clamped = value.coerceIn(min, max)
      if (clamped != value) valuesClamped++
      return clamped
    }

    // 1. Clamp player ratings (50..99) and meters (0..100)
    val clampedPlayers = state.players.map { p ->
      val safeGolf = p.golfRatings?.let { g ->
        g.copy(
          drivingDistance = clampInt(g.drivingDistance, 50, 99),
          drivingAccuracy = clampInt(g.drivingAccuracy, 50, 99),
          approach = clampInt(g.approach, 50, 99),
          shortGame = clampInt(g.shortGame, 50, 99),
          putting = clampInt(g.putting, 50, 99),
          clutch = clampInt(g.clutch, 50, 99)
        )
      }
      val safeTennis = p.tennisRatings?.let { t ->
        t.copy(
          serve = clampInt(t.serve, 50, 99),
          forehand = clampInt(t.forehand, 50, 99),
          backhand = clampInt(t.backhand, 50, 99),
          returnGame = clampInt(t.returnGame, 50, 99),
          movement = clampInt(t.movement, 50, 99),
          clayRating = clampInt(t.clayRating, 50, 99),
          grassRating = clampInt(t.grassRating, 50, 99),
          hardRating = clampInt(t.hardRating, 50, 99)
        )
      }
      val safeReentry = if (p.reentryFineDue < 0L) { valuesClamped++; 0L } else p.reentryFineDue
      val safeSusp = if (p.suspendedWeeksRemaining < 0) { valuesClamped++; 0 } else p.suspendedWeeksRemaining
      p.copy(
        morale = clampInt(p.morale, 0, 100),
        stamina = clampInt(p.stamina, 0, 100),
        fatigue = clampInt(p.fatigue, 0, 100),
        scandalRisk = clampInt(p.scandalRisk, 0, 100),
        starPower = clampInt(p.starPower, 0, 100),
        rivalTourTemptation = clampInt(p.rivalTourTemptation, 0, 100),
        brandLoyalty = clampInt(p.brandLoyalty, 0, 100),
        reentryFineDue = safeReentry,
        suspendedWeeksRemaining = safeSusp,
        golfRatings = safeGolf,
        tennisRatings = safeTennis
      )
    }

    // 2. Clamp venue meters & levels
    val clampedVenues = state.venues.map { v ->
      v.copy(
        prestige = clampInt(v.prestige, 0, 100),
        boardSatisfaction = clampInt(v.boardSatisfaction, 0, 100),
        charterStrictness = clampInt(v.charterStrictness, 0, 100),
        turfLevel = clampInt(v.turfLevel, 1, 5),
        stadiumLevel = clampInt(v.stadiumLevel, 1, 5),
        broadcastLevel = clampInt(v.broadcastLevel, 1, 5),
        hospitalityLevel = clampInt(v.hospitalityLevel, 1, 5),
        ticketMultiplier = clampDouble(v.ticketMultiplier, 0.5, 2.0)
      )
    }

    val validPlayerIds = clampedPlayers.map { it.id }.toSet()
    val validVenueIds = clampedVenues.map { it.id }.toSet()
    val fallbackVenueId = clampedVenues.firstOrNull()?.id

    // 3. Repair orphaned venue IDs on tournaments
    val repairedTournaments = state.tournaments.map { t ->
      var venueId = t.venueId
      if (venueId !in validVenueIds && fallbackVenueId != null) {
        orphansPruned++
        venueId = clampedVenues.firstOrNull { v ->
          (t.sport == com.example.model.SportType.GOLF && v.supportsGolf) ||
            (t.sport == com.example.model.SportType.TENNIS && v.supportsTennis)
        }?.id ?: fallbackVenueId
      }
      val altVenue = t.alternateVenueId?.takeIf { it in validVenueIds }
      if (t.alternateVenueId != null && altVenue == null) orphansPruned++
      t.copy(venueId = venueId, alternateVenueId = altVenue)
    }
    val validTournamentIds = repairedTournaments.map { it.id }.toSet()

    // 4. Prune orphaned player/venue/tournament IDs across subsystems
    val hof = state.hallOfFameIds.filter { it in validPlayerIds }.distinct()
    orphansPruned += (state.hallOfFameIds.size - hof.size).coerceAtLeast(0)

    val nominees = state.hofNomineeIds.filter { it in validPlayerIds }.distinct()
    orphansPruned += (state.hofNomineeIds.size - nominees.size).coerceAtLeast(0)

    val cleanBrands = state.brands.map { b ->
      val signed = b.signedPlayerIds.filter { it in validPlayerIds }.distinct()
      orphansPruned += (b.signedPlayerIds.size - signed.size).coerceAtLeast(0)
      b.copy(
        signedPlayerIds = signed,
        renewalSatisfaction = clampInt(b.renewalSatisfaction, 0, 100)
      )
    }

    val cleanPairings = state.pairingHistory.filter {
      it.playerAId in validPlayerIds && it.playerBId in validPlayerIds
    }.map { it.copy(chemistryScore = clampInt(it.chemistryScore, 0, 100)) }
    orphansPruned += (state.pairingHistory.size - cleanPairings.size)

    val cleanRivalries = state.rivalryRecords.filter {
      it.playerAId in validPlayerIds && it.playerBId in validPlayerIds
    }.map { it.copy(heatLevel = clampInt(it.heatLevel, 0, 100)) }
    orphansPruned += (state.rivalryRecords.size - cleanRivalries.size)

    val cleanDefections = state.pendingDefections.filter { it.playerId in validPlayerIds }
    orphansPruned += (state.pendingDefections.size - cleanDefections.size)

    val cleanCareerLedger = state.teamCupCareerLedger.filter { it.playerId in validPlayerIds }
    orphansPruned += (state.teamCupCareerLedger.size - cleanCareerLedger.size)

    val cleanUndefeated = state.teamCupUndefeatedLedger.filter {
      it.playerAId in validPlayerIds && it.playerBId in validPlayerIds
    }
    orphansPruned += (state.teamCupUndefeatedLedger.size - cleanUndefeated.size)

    val cleanCharters = state.pendingClubCharters.filter {
      it.venueId in validVenueIds && it.tournamentId in validTournamentIds
    }.map { it.copy(boardTemperament = clampInt(it.boardTemperament, 0, 100)) }
    orphansPruned += (state.pendingClubCharters.size - cleanCharters.size)

    val cleanCrossovers = state.scheduledCrossovers.mapNotNull { ex ->
      val keptPairs = ex.pairings.filter {
        it.golferId in validPlayerIds && it.tennisPlayerId in validPlayerIds
      }
      orphansPruned += (ex.pairings.size - keptPairs.size)
      if (keptPairs.isEmpty() && ex.status == "SCHEDULED") {
        null
      } else {
        ex.copy(pairings = keptPairs)
      }
    }

    val cleanIntegrityCases = state.openIntegrityCases.filter {
      it.playerId in validPlayerIds
    }.map { it.copy(evidenceStrength = clampInt(it.evidenceStrength, 0, 100)) }
    orphansPruned += (state.openIntegrityCases.size - cleanIntegrityCases.size)

    val cleanRivalRoster = state.rivalTour.rosterIds.filter { it in validPlayerIds }.distinct()
    orphansPruned += (state.rivalTour.rosterIds.size - cleanRivalRoster.size).coerceAtLeast(0)
    val cleanRivalTour = state.rivalTour.copy(
      rosterIds = cleanRivalRoster,
      aggression = clampInt(state.rivalTour.aggression, 0, 100),
      tvShareStealPct = clampDouble(state.rivalTour.tvShareStealPct, 0.0, 25.0),
      warChest = if (state.rivalTour.warChest < 0L) { valuesClamped++; 0L } else state.rivalTour.warChest
    )

    val cleanRivalOffers = state.pendingRivalOffers.filter { it.playerId in validPlayerIds }
    orphansPruned += (state.pendingRivalOffers.size - cleanRivalOffers.size)

    val cleanPlaques = state.hallOfFamePlaques
      .filter { it.playerId in validPlayerIds }
      .map { pl ->
        val safeRival = pl.signatureRivalId?.takeIf { it in validPlayerIds }
        val safePartner = pl.topTeamCupPartnerId?.takeIf { it in validPlayerIds }
        if (pl.signatureRivalId != null && safeRival == null) orphansPruned++
        if (pl.topTeamCupPartnerId != null && safePartner == null) orphansPruned++
        pl.copy(
          signatureRivalId = safeRival,
          topTeamCupPartnerId = safePartner,
          signatureRivalHeat = clampInt(pl.signatureRivalHeat, 0, 100),
          wonMajorLegs = pl.wonMajorLegs.filter { it.sport == pl.sport }.distinct()
        )
      }
    orphansPruned += (state.hallOfFamePlaques.size - cleanPlaques.size)

    val cleanRulebook = state.rulebook.mapValues { (_, r) ->
      r.copy(
        playerBlocSupport = clampInt(r.playerBlocSupport, 0, 100),
        clubBlocSupport = clampInt(r.clubBlocSupport, 0, 100),
        sponsorBlocSupport = clampInt(r.sponsorBlocSupport, 0, 100)
      )
    }

    val cleanTeamCup = state.activeTeamCup?.let { cup ->
      if (cup.tournamentId !in validTournamentIds) {
        orphansPruned++
        null
      } else {
        val blue = cup.blueRosterIds.filter { it in validPlayerIds }
        val gold = cup.goldRosterIds.filter { it in validPlayerIds }
        orphansPruned += (cup.blueRosterIds.size - blue.size) + (cup.goldRosterIds.size - gold.size)
        val matches = cup.matches.filter { m ->
          m.sideAPlayerIds.all { it in validPlayerIds } && m.sideBPlayerIds.all { it in validPlayerIds }
        }
        orphansPruned += (cup.matches.size - matches.size)
        cup.copy(blueRosterIds = blue, goldRosterIds = gold, matches = matches)
      }
    }

    // 5. Recalculate contiguous worldRank (1..N) per sport & division for active players
    val rankedPlayers = RankingsEconomyEngine.recomputeWorldRanks(clampedPlayers)
    val activeRankedCount = rankedPlayers.count { !it.retired }

    val approval = clampInt(state.commissionerApproval, 0, 100)
    val prestige = clampInt(state.tourPrestige, 0, 100)
    val majorAvg = clampInt(state.lastSeasonMajorRatingAvg, 0, 100)

    val summary = "S${state.seasonYear} Audit OK • $orphansPruned orphan(s) pruned • $valuesClamped clamped • $activeRankedCount ranked 1..N"
    val nextAuditLog = (listOf(summary) + state.auditLog).take(12)

    val audited = state.copy(
      players = rankedPlayers,
      venues = clampedVenues,
      tournaments = repairedTournaments,
      hallOfFameIds = hof,
      hofNomineeIds = nominees,
      brands = cleanBrands,
      pairingHistory = cleanPairings,
      rivalryRecords = cleanRivalries,
      pendingDefections = cleanDefections,
      teamCupCareerLedger = cleanCareerLedger,
      teamCupUndefeatedLedger = cleanUndefeated,
      pendingClubCharters = cleanCharters,
      scheduledCrossovers = cleanCrossovers,
      openIntegrityCases = cleanIntegrityCases,
      rivalTour = cleanRivalTour,
      pendingRivalOffers = cleanRivalOffers,
      hallOfFamePlaques = cleanPlaques,
      rulebook = cleanRulebook,
      activeTeamCup = cleanTeamCup,
      commissionerApproval = approval,
      tourPrestige = prestige,
      lastSeasonMajorRatingAvg = majorAvg,
      auditLog = nextAuditLog
    )

    return audited to summary
  }
}
