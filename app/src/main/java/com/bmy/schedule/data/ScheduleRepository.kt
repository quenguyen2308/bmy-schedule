package com.bmy.schedule.data

import android.content.Context
import com.bmy.schedule.model.CalendarBgScaleMode
import com.bmy.schedule.model.ScheduleCategory
import com.bmy.schedule.model.ScheduleItem
import com.bmy.schedule.model.StickyNote
import com.bmy.schedule.model.ThemePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ScheduleStoreState(
    val schedules: List<ScheduleItem> = emptyList(),
    val stickyNotes: List<StickyNote> = emptyList(),
    val categories: List<ScheduleCategory> = ScheduleCategory.defaults(),
    val themePreset: ThemePreset = ThemePreset.PEACH,
    val calendarBgPath: String? = null,
    val calendarBgAlpha: Float = 0.22f,
    val calendarBgScaleMode: CalendarBgScaleMode = CalendarBgScaleMode.FILL_HEIGHT,
    val deletedScheduleIds: Set<Long> = emptySet(),
    val deletedNoteIds: Set<Long> = emptySet(),
    val deletedCategoryIds: Set<String> = emptySet()
)

data class SyncMergeResult(
    val addedSchedules: Int,
    val addedNotes: Int
)

class ScheduleRepository(private val storageFile: File) {

    constructor(context: Context) : this(File(context.filesDir, "bachloc_schedule_v1.json"))

    private val _state = MutableStateFlow(loadOrSeed())
    val state: StateFlow<ScheduleStoreState> = _state.asStateFlow()

    fun setThemePreset(preset: ThemePreset) {
        _state.update { it.copy(themePreset = preset) }
        persist()
    }

    fun setCalendarBackground(bytes: ByteArray) {
        runCatching {
            val oldPath = _state.value.calendarBgPath
            val targetFile = File(
                storageFile.parentFile,
                "calendar_watermark_${System.currentTimeMillis()}.png"
            )
            targetFile.writeBytes(bytes)
            _state.update { it.copy(calendarBgPath = targetFile.absolutePath) }
            persist()
            if (oldPath != null && oldPath != targetFile.absolutePath) {
                runCatching { File(oldPath).delete() }
            }
        }
    }

    fun setCalendarBgAlpha(alpha: Float) {
        val clamped = alpha.coerceIn(0.08f, 0.50f)
        _state.update { it.copy(calendarBgAlpha = clamped) }
        persist()
    }

    fun setCalendarBgScaleMode(mode: CalendarBgScaleMode) {
        _state.update { it.copy(calendarBgScaleMode = mode) }
        persist()
    }

    fun clearCalendarBackground() {
        runCatching {
            _state.value.calendarBgPath?.let { File(it).delete() }
        }
        _state.update {
            it.copy(
                calendarBgPath = null,
                calendarBgAlpha = 0.22f,
                calendarBgScaleMode = CalendarBgScaleMode.FILL_HEIGHT
            )
        }
        persist()
    }

    fun addSchedule(
        day: Int,
        month: Int,
        year: Int,
        category: ScheduleCategory,
        title: String,
        note: String
    ) {
        val now = System.currentTimeMillis()
        val newItem = ScheduleItem(
            id = now,
            day = day,
            month = month,
            year = year,
            category = category,
            title = title.trim(),
            time = "",
            note = note.trim(),
            done = false,
            updatedAt = now
        )
        _state.update { it.copy(schedules = it.schedules + newItem) }
        persist()
    }

    fun updateSchedule(updated: ScheduleItem) {
        val bumped = updated.copy(updatedAt = System.currentTimeMillis())
        _state.update { current ->
            current.copy(
                schedules = current.schedules.map { if (it.id == bumped.id) bumped else it }
            )
        }
        persist()
    }

    fun toggleDone(id: Long) {
        val now = System.currentTimeMillis()
        _state.update { current ->
            current.copy(
                schedules = current.schedules.map {
                    if (it.id == id) it.copy(done = !it.done, updatedAt = now) else it
                }
            )
        }
        persist()
    }

    fun deleteSchedule(id: Long) {
        _state.update { current ->
            current.copy(
                schedules = current.schedules.filterNot { it.id == id },
                deletedScheduleIds = current.deletedScheduleIds + id
            )
        }
        persist()
    }

    fun addStickyNote(
        month: Int,
        year: Int,
        category: ScheduleCategory,
        title: String
    ) {
        val note = StickyNote(
            id = System.currentTimeMillis(),
            month = month,
            year = year,
            category = category,
            title = title.trim(),
            colorIndex = (_state.value.stickyNotes.size) % 4
        )
        _state.update { it.copy(stickyNotes = listOf(note) + it.stickyNotes) }
        persist()
    }

    fun pinStickyNote(noteId: Long, targetDay: Int, targetMonth: Int, targetYear: Int) {
        val note = _state.value.stickyNotes.firstOrNull { it.id == noteId } ?: return
        val pinned = ScheduleItem(
            id = System.currentTimeMillis(),
            day = targetDay,
            month = targetMonth,
            year = targetYear,
            category = note.category,
            title = note.title,
            time = "",
            note = "Được ghim từ ghi chú tháng",
            done = false
        )
        _state.update { current ->
            current.copy(
                stickyNotes = current.stickyNotes.filterNot { it.id == noteId },
                deletedNoteIds = current.deletedNoteIds + noteId,
                schedules = current.schedules + pinned
            )
        }
        persist()
    }

    fun deleteStickyNote(noteId: Long) {
        _state.update { current ->
            current.copy(
                stickyNotes = current.stickyNotes.filterNot { it.id == noteId },
                deletedNoteIds = current.deletedNoteIds + noteId
            )
        }
        persist()
    }

    fun addCategory(
        label: String,
        emoji: String,
        colorStyleId: String,
        isSpecial: Boolean
    ) {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return
        val now = System.currentTimeMillis()
        val shortLabel = trimmed.split("/").first().trim().take(18)
        val newCat = ScheduleCategory(
            id = "cat_$now",
            label = trimmed,
            shortLabel = shortLabel.ifEmpty { trimmed },
            emoji = emoji.trim().ifEmpty { "📌" },
            isSpecial = isSpecial,
            colorStyleId = colorStyleId,
            updatedAt = now
        )
        _state.update { it.copy(categories = it.categories + newCat) }
        persist()
    }

    fun updateCategory(updated: ScheduleCategory) {
        val trimmed = updated.label.trim()
        if (trimmed.isEmpty()) return
        val normalized = updated.copy(
            label = trimmed,
            shortLabel = trimmed.split("/").first().trim().take(18).ifEmpty { trimmed },
            emoji = updated.emoji.trim().ifEmpty { "📌" },
            updatedAt = System.currentTimeMillis()
        )
        _state.update { current ->
            current.copy(
                categories = current.categories.map { if (it.id == normalized.id) normalized else it },
                schedules = current.schedules.map {
                    if (it.category.id == normalized.id) it.copy(category = normalized) else it
                },
                stickyNotes = current.stickyNotes.map {
                    if (it.category.id == normalized.id) it.copy(category = normalized) else it
                }
            )
        }
        persist()
    }

    fun deleteCategory(categoryId: String) {
        val current = _state.value
        if (current.categories.size <= 1) return
        val remaining = current.categories.filterNot { it.id == categoryId }
        val fallback = remaining.first()
        _state.update {
            it.copy(
                categories = remaining,
                deletedCategoryIds = it.deletedCategoryIds + categoryId,
                schedules = it.schedules.map { s ->
                    if (s.category.id == categoryId) s.copy(category = fallback) else s
                },
                stickyNotes = it.stickyNotes.map { n ->
                    if (n.category.id == categoryId) n.copy(category = fallback) else n
                }
            )
        }
        persist()
    }

    fun importBatch(schedules: List<ScheduleItem>, stickyNotes: List<StickyNote>) {
        if (schedules.isEmpty() && stickyNotes.isEmpty()) return
        _state.update { current ->
            current.copy(
                schedules = current.schedules + schedules,
                stickyNotes = stickyNotes + current.stickyNotes
            )
        }
        persist()
    }

    fun exportJson(): String = serialize(_state.value)

    fun exportSyncCode(): String = SyncCodec.encodeSyncCode(_state.value)

    fun reloadFromDisk() {
        if (storageFile.exists()) {
            runCatching {
                val diskState = deserialize(storageFile.readText())
                applySyncState(diskState, replaceExisting = false)
            }
        }
    }

    fun applySyncState(incoming: ScheduleStoreState, replaceExisting: Boolean): SyncMergeResult {
        if (replaceExisting) {
            _state.value = incoming
            persist()
            return SyncMergeResult(
                addedSchedules = incoming.schedules.size,
                addedNotes = incoming.stickyNotes.size
            )
        }

        val current = _state.value
        val allDeletedScheduleIds = current.deletedScheduleIds + incoming.deletedScheduleIds
        val allDeletedNoteIds = current.deletedNoteIds + incoming.deletedNoteIds
        val allDeletedCategoryIds = current.deletedCategoryIds + incoming.deletedCategoryIds

        val mergedCategoryMap = linkedMapOf<String, ScheduleCategory>()
        current.categories
            .filterNot { it.id in allDeletedCategoryIds }
            .forEach { mergedCategoryMap[it.id] = it }
        incoming.categories
            .filterNot { it.id in allDeletedCategoryIds }
            .forEach { remoteCat ->
                val existingCat = mergedCategoryMap[remoteCat.id]
                if (existingCat == null ||
                    remoteCat.updatedAt > existingCat.updatedAt ||
                    (existingCat.updatedAt == 0L && remoteCat != existingCat)
                ) {
                    mergedCategoryMap[remoteCat.id] = remoteCat
                }
            }
        val mergedCategories = mergedCategoryMap.values.toList().ifEmpty { ScheduleCategory.defaults() }

        val survivingLocalSchedules = current.schedules.filterNot { it.id in allDeletedScheduleIds }
        val survivingLocalNotes = current.stickyNotes.filterNot { it.id in allDeletedNoteIds }

        val mergedById = linkedMapOf<Long, ScheduleItem>()
        for (local in survivingLocalSchedules) {
            mergedById[local.id] = local
        }

        val existingScheduleKeys = survivingLocalSchedules.map {
            "${it.year}-${it.month}-${it.day}-${it.title.trim().lowercase()}"
        }.toHashSet()

        var addedSchedulesCount = 0
        for (remote in incoming.schedules) {
            if (remote.id in allDeletedScheduleIds) continue
            val existingSameId = mergedById[remote.id]
            if (existingSameId != null) {
                if (remote.updatedAt > existingSameId.updatedAt) {
                    mergedById[remote.id] = remote
                }
            } else {
                val key = "${remote.year}-${remote.month}-${remote.day}-${remote.title.trim().lowercase()}"
                if (existingScheduleKeys.add(key)) {
                    mergedById[remote.id] = remote
                    addedSchedulesCount++
                }
            }
        }

        val localNoteIds = survivingLocalNotes.map { it.id }.toHashSet()
        val existingNoteKeys = survivingLocalNotes.map {
            "${it.year}-${it.month}-${it.title.trim().lowercase()}"
        }.toHashSet()

        val newNotes = incoming.stickyNotes
            .filterNot { it.id in allDeletedNoteIds || it.id in localNoteIds }
            .filter {
                val key = "${it.year}-${it.month}-${it.title.trim().lowercase()}"
                existingNoteKeys.add(key)
            }

        _state.update {
            it.copy(
                categories = mergedCategories,
                schedules = mergedById.values.map { s ->
                    s.copy(category = ScheduleCategory.fromId(s.category.id, mergedCategories))
                },
                stickyNotes = (newNotes + survivingLocalNotes).map { n ->
                    n.copy(category = ScheduleCategory.fromId(n.category.id, mergedCategories))
                },
                deletedScheduleIds = allDeletedScheduleIds,
                deletedNoteIds = allDeletedNoteIds,
                deletedCategoryIds = allDeletedCategoryIds
            )
        }
        persist()
        return SyncMergeResult(
            addedSchedules = addedSchedulesCount,
            addedNotes = newNotes.size
        )
    }

    private fun loadOrSeed(): ScheduleStoreState {
        if (storageFile.exists()) {
            runCatching {
                val raw = storageFile.readText()
                val parsed = deserialize(raw)
                val root = JSONObject(raw)
                if (!root.optBoolean("mockupCleared", false)) {
                    val cleaned = parsed.copy(
                        schedules = parsed.schedules.filterNot { it.id in 1L..6L },
                        stickyNotes = parsed.stickyNotes.filterNot { it.id in 101L..103L }
                    )
                    runCatching { storageFile.writeText(serialize(cleaned)) }
                    return cleaned
                }
                return parsed
            }
        }
        val emptyState = defaultSeedState()
        runCatching { storageFile.writeText(serialize(emptyState)) }
        return emptyState
    }

    private fun persist() {
        runCatching {
            storageFile.parentFile?.mkdirs()
            storageFile.writeText(serialize(_state.value))
        }
    }

    companion object {
        fun serialize(state: ScheduleStoreState): String {
            val root = JSONObject()
            root.put("mockupCleared", true)
            root.put("themePreset", state.themePreset.id)
            if (state.calendarBgPath != null) {
                root.put("calendarBgPath", state.calendarBgPath)
            }
            root.put("calendarBgAlpha", state.calendarBgAlpha.toDouble())
            root.put("calendarBgScaleMode", state.calendarBgScaleMode.id)

            val catsArr = JSONArray()
            state.categories.forEach { cat ->
                catsArr.put(
                    JSONObject().apply {
                        put("id", cat.id)
                        put("label", cat.label)
                        put("shortLabel", cat.shortLabel)
                        put("emoji", cat.emoji)
                        put("isSpecial", cat.isSpecial)
                        put("colorStyleId", cat.colorStyleId)
                        put("updatedAt", cat.updatedAt)
                    }
                )
            }
            root.put("categories", catsArr)

            val schedulesArr = JSONArray()
            state.schedules.forEach { item ->
                schedulesArr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("day", item.day)
                        put("month", item.month)
                        put("year", item.year)
                        put("category", item.category.id)
                        put("title", item.title)
                        put("time", item.time)
                        put("note", item.note)
                        put("done", item.done)
                        put("updatedAt", item.updatedAt)
                    }
                )
            }
            root.put("schedules", schedulesArr)

            val notesArr = JSONArray()
            state.stickyNotes.forEach { note ->
                notesArr.put(
                    JSONObject().apply {
                        put("id", note.id)
                        put("month", note.month)
                        put("year", note.year)
                        put("category", note.category.id)
                        put("title", note.title)
                        put("colorIndex", note.colorIndex)
                    }
                )
            }
            root.put("stickyNotes", notesArr)

            val deletedSchedulesArr = JSONArray()
            state.deletedScheduleIds.forEach { deletedSchedulesArr.put(it) }
            root.put("deletedScheduleIds", deletedSchedulesArr)

            val deletedNotesArr = JSONArray()
            state.deletedNoteIds.forEach { deletedNotesArr.put(it) }
            root.put("deletedNoteIds", deletedNotesArr)

            val deletedCatsArr = JSONArray()
            state.deletedCategoryIds.forEach { deletedCatsArr.put(it) }
            root.put("deletedCategoryIds", deletedCatsArr)

            return root.toString()
        }

        fun deserialize(jsonText: String): ScheduleStoreState {
            val root = JSONObject(jsonText)
            val preset = ThemePreset.fromId(root.optString("themePreset"))

            val categories = mutableListOf<ScheduleCategory>()
            val catsArr = root.optJSONArray("categories")
            if (catsArr != null && catsArr.length() > 0) {
                for (i in 0 until catsArr.length()) {
                    val obj = catsArr.getJSONObject(i)
                    val label = obj.getString("label")
                    categories.add(
                        ScheduleCategory(
                            id = obj.getString("id"),
                            label = label,
                            shortLabel = obj.optString("shortLabel", label),
                            emoji = obj.optString("emoji", "📌"),
                            isSpecial = obj.optBoolean("isSpecial", false),
                            colorStyleId = obj.optString("colorStyleId", "pink"),
                            updatedAt = obj.optLong("updatedAt", 0L)
                        )
                    )
                }
            }
            val resolvedCategories = categories.ifEmpty { ScheduleCategory.defaults() }

            val schedules = mutableListOf<ScheduleItem>()
            val schedulesArr = root.optJSONArray("schedules") ?: JSONArray()
            for (i in 0 until schedulesArr.length()) {
                val obj = schedulesArr.getJSONObject(i)
                val itemId = obj.getLong("id")
                schedules.add(
                    ScheduleItem(
                        id = itemId,
                        day = obj.getInt("day"),
                        month = obj.getInt("month"),
                        year = obj.optInt("year", 2026),
                        category = ScheduleCategory.fromId(obj.optString("category"), resolvedCategories),
                        title = obj.getString("title"),
                        time = obj.optString("time", ""),
                        note = obj.optString("note", ""),
                        done = obj.optBoolean("done", false),
                        updatedAt = obj.optLong("updatedAt", itemId)
                    )
                )
            }

            val stickyNotes = mutableListOf<StickyNote>()
            val notesArr = root.optJSONArray("stickyNotes") ?: JSONArray()
            for (i in 0 until notesArr.length()) {
                val obj = notesArr.getJSONObject(i)
                stickyNotes.add(
                    StickyNote(
                        id = obj.getLong("id"),
                        month = obj.optInt("month", 12),
                        year = obj.optInt("year", 2026),
                        category = ScheduleCategory.fromId(obj.optString("category"), resolvedCategories),
                        title = obj.getString("title"),
                        colorIndex = obj.optInt("colorIndex", i % 4)
                    )
                )
            }

            val rawBgPath = root.optString("calendarBgPath", "").takeIf {
                it.isNotBlank() && File(it).exists()
            }
            val rawBgAlpha = root.optDouble("calendarBgAlpha", 0.22).toFloat().coerceIn(0.08f, 0.50f)
            val rawBgScaleMode = CalendarBgScaleMode.fromId(root.optString("calendarBgScaleMode", ""))

            val deletedSchedules = mutableSetOf<Long>()
            val deletedSchedulesArr = root.optJSONArray("deletedScheduleIds")
            if (deletedSchedulesArr != null) {
                for (i in 0 until deletedSchedulesArr.length()) {
                    deletedSchedules.add(deletedSchedulesArr.getLong(i))
                }
            }

            val deletedNotes = mutableSetOf<Long>()
            val deletedNotesArr = root.optJSONArray("deletedNoteIds")
            if (deletedNotesArr != null) {
                for (i in 0 until deletedNotesArr.length()) {
                    deletedNotes.add(deletedNotesArr.getLong(i))
                }
            }

            val deletedCats = mutableSetOf<String>()
            val deletedCatsArr = root.optJSONArray("deletedCategoryIds")
            if (deletedCatsArr != null) {
                for (i in 0 until deletedCatsArr.length()) {
                    deletedCats.add(deletedCatsArr.getString(i))
                }
            }

            return ScheduleStoreState(
                schedules = schedules,
                stickyNotes = stickyNotes,
                categories = resolvedCategories,
                themePreset = preset,
                calendarBgPath = rawBgPath,
                calendarBgAlpha = rawBgAlpha,
                calendarBgScaleMode = rawBgScaleMode,
                deletedScheduleIds = deletedSchedules,
                deletedNoteIds = deletedNotes,
                deletedCategoryIds = deletedCats
            )
        }

        fun defaultSeedState(): ScheduleStoreState = ScheduleStoreState(
            themePreset = ThemePreset.PEACH,
            categories = ScheduleCategory.defaults(),
            schedules = emptyList(),
            stickyNotes = emptyList()
        )
    }
}
