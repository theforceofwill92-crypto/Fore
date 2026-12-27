package com.example.engine

import android.content.Context
import com.example.model.GameState
import com.example.model.SaveCommitResult
import com.example.model.SaveSlotMeta
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File

/**
 * Pure JVM file-backed save storage powered by SaveGuard.
 * Strictly isolates save slots (slot_1, slot_2, slot_3) and maintains an explicit
 * active-slot pointer file so deleted active slots never resurrect on reload.
 */
class SaveStorageCore(private val savesDir: File) {

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(GameState::class.java).indent("  ")

  val slotIds: List<String> = SaveGuard.PRIMARY_SLOTS

  private val activePointerFile: File
    get() = File(savesDir, "active_slot.txt")

  init {
    savesDir.mkdirs()
  }

  private fun fileFor(slotId: String): File {
    val safe = SaveGuard.sanitizeSlotId(slotId)
    return File(savesDir, "$safe.json")
  }

  fun labelFor(slotId: String): String = when (slotId) {
    "slot_1" -> "Slot 1"
    "slot_2" -> "Slot 2"
    "slot_3" -> "Slot 3"
    else -> slotId
  }

  fun getActiveSlotId(): String? {
    if (!activePointerFile.exists()) return null
    val raw = runCatching { activePointerFile.readText(Charsets.UTF_8).trim() }.getOrNull()
    if (raw.isNullOrBlank()) return null
    val clean = SaveGuard.sanitizeSlotId(raw)
    return clean.takeIf { it in slotIds && fileFor(it).exists() }
  }

  fun setActiveSlotId(slotId: String?): SaveCommitResult {
    return if (slotId == null) {
      clearActiveSlotPointer()
      SaveCommitResult(ok = true, slotId = "", timestamp = System.currentTimeMillis())
    } else {
      val clean = SaveGuard.sanitizeSlotId(slotId)
      require(clean in slotIds) { "Unsupported save slot: $clean" }
      SaveGuard.enqueueAtomicCommit(
        targetFile = activePointerFile,
        payloadJson = clean,
        slotId = "active_slot_pointer",
        verify = { it.trim() == clean }
      )
    }
  }

  fun clearActiveSlotPointer(): Boolean {
    return runCatching {
      if (activePointerFile.exists()) activePointerFile.delete() else true
    }.getOrDefault(false)
  }

  fun saveToSlot(slotId: String, state: GameState, setActive: Boolean = false): SaveCommitResult {
    val cleanSlot = SaveGuard.sanitizeSlotId(slotId)
    if (cleanSlot !in slotIds) {
      return SaveCommitResult(
        ok = false,
        error = "Invalid save slot '$slotId'. Expected slot_1, slot_2, or slot_3.",
        slotId = cleanSlot
      )
    }
    return try {
      val normalized = SaveGuard.normalizeLeagueState(
        state.copy(lastSavedTimestamp = System.currentTimeMillis())
      )
      val json = adapter.toJson(normalized)
      val commit = SaveGuard.enqueueAtomicCommit(
        targetFile = fileFor(cleanSlot),
        payloadJson = json,
        slotId = cleanSlot,
        verify = { readBack ->
          SaveGuard.normalizeRawJson(readBack, moshi)
            .map { validateState(it) }
            .isSuccess
        }
      )
      if (commit.ok && setActive) {
        setActiveSlotId(cleanSlot)
      }
      commit
    } catch (e: Exception) {
      SaveCommitResult(
        ok = false,
        error = e.message ?: "JSON serialization failed",
        slotId = cleanSlot
      )
    }
  }

  fun loadFromSlot(slotId: String): Result<GameState> = runCatching {
    val cleanSlot = SaveGuard.sanitizeSlotId(slotId)
    val file = fileFor(cleanSlot)
    require(file.exists()) { "${labelFor(cleanSlot)} is empty" }
    val json = file.readText(Charsets.UTF_8)
    val state = SaveGuard.normalizeRawJson(json, moshi).getOrThrow()
    validateState(state)
    state
  }

  /**
   * Deletes the given save slot. If it was the active slot, clears the active-slot pointer
   * key so the deleted save cannot resurrect on reload.
   */
  fun deleteSlot(slotId: String): Pair<Boolean, Boolean> {
    val cleanSlot = SaveGuard.sanitizeSlotId(slotId)
    val wasActive = getActiveSlotId() == cleanSlot ||
      (runCatching { activePointerFile.readText(Charsets.UTF_8).trim() }.getOrNull() == cleanSlot)
    val file = fileFor(cleanSlot)
    val deleted = if (file.exists()) file.delete() else false
    if (wasActive) {
      clearActiveSlotPointer()
      // Remove any legacy autosave.json to guarantee zero resurrection of deleted careers
      val legacyAuto = File(savesDir, "autosave.json")
      if (legacyAuto.exists()) legacyAuto.delete()
    }
    return deleted to wasActive
  }

  fun listSlots(activeSlotId: String? = getActiveSlotId()): List<SaveSlotMeta> = slotIds.map { id ->
    val file = fileFor(id)
    val isActive = (id == activeSlotId) && file.exists()
    if (!file.exists()) {
      SaveSlotMeta(
        slotId = id,
        label = labelFor(id),
        tourName = "",
        seasonYear = 0,
        currentWeek = 0,
        treasury = 0L,
        approval = 0,
        updatedAt = 0L,
        isEmpty = true,
        isActive = false
      )
    } else {
      val parsed = runCatching {
        SaveGuard.normalizeRawJson(file.readText(Charsets.UTF_8), moshi).getOrNull()
      }.getOrNull()
      if (parsed == null) {
        SaveSlotMeta(
          slotId = id,
          label = labelFor(id),
          tourName = "Corrupt Save",
          seasonYear = 0,
          currentWeek = 0,
          treasury = 0L,
          approval = 0,
          updatedAt = file.lastModified(),
          isEmpty = true,
          isActive = false
        )
      } else {
        SaveSlotMeta(
          slotId = id,
          label = labelFor(id),
          tourName = parsed.tourName,
          seasonYear = parsed.seasonYear,
          currentWeek = parsed.currentWeek,
          treasury = parsed.treasury,
          approval = parsed.commissionerApproval,
          updatedAt = parsed.lastSavedTimestamp,
          isEmpty = false,
          isActive = isActive
        )
      }
    }
  }

  fun exportJson(state: GameState): String =
    adapter.toJson(SaveGuard.normalizeLeagueState(state.copy(lastSavedTimestamp = System.currentTimeMillis())))

  fun importJson(rawJson: String): Result<GameState> = runCatching {
    require(rawJson.isNotBlank()) { "JSON text is empty" }
    val parsed = SaveGuard.normalizeRawJson(rawJson, moshi).getOrThrow()
    validateState(parsed)
    parsed
  }

  private fun validateState(state: GameState) {
    require(state.players.isNotEmpty()) { "Save missing player roster" }
    require(state.venues.isNotEmpty()) { "Save missing country club venues" }
    require(state.tournaments.isNotEmpty()) { "Save missing tournament calendar" }
  }
}

class SaveRepository(context: Context) {
  private val core = SaveStorageCore(File(context.filesDir, "gilded_tour_saves"))

  val slotIds: List<String> get() = core.slotIds

  fun labelFor(slotId: String): String = core.labelFor(slotId)

  fun getActiveSlotId(): String? = core.getActiveSlotId()

  fun setActiveSlotId(slotId: String?): SaveCommitResult = core.setActiveSlotId(slotId)

  fun saveToSlot(slotId: String, state: GameState, setActive: Boolean = false): SaveCommitResult =
    core.saveToSlot(slotId, state, setActive)

  fun loadFromSlot(slotId: String): Result<GameState> = core.loadFromSlot(slotId)

  fun deleteSlot(slotId: String): Pair<Boolean, Boolean> = core.deleteSlot(slotId)

  fun listSlots(activeSlotId: String? = core.getActiveSlotId()): List<SaveSlotMeta> =
    core.listSlots(activeSlotId)

  fun exportJson(state: GameState): String = core.exportJson(state)

  fun importJson(rawJson: String): Result<GameState> = core.importJson(rawJson)
}
