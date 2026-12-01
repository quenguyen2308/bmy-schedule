package com.bmy.schedule.data

import android.content.Context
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
    val themePreset: ThemePreset = ThemePreset.PEACH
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

    fun addSchedule(
        day: Int,
        month: Int,
        year: Int,
        category: ScheduleCategory,
        title: String,
        note: String
    ) {
        val newItem = ScheduleItem(
            id = System.currentTimeMillis(),
            day = day,
            month = month,
            year = year,
            category = category,
            title = title.trim(),
            time = "",
            note = note.trim(),
            done = false
        )
        _state.update { it.copy(schedules = it.schedules + newItem) }
        persist()
    }

    fun updateSchedule(updated: ScheduleItem) {
        _state.update { current ->
            current.copy(
                schedules = current.schedules.map { if (it.id == updated.id) updated else it }
            )
        }
        persist()
    }

    fun toggleDone(id: Long) {
        _state.update { current ->
            current.copy(
                schedules = current.schedules.map {
                    if (it.id == id) it.copy(done = !it.done) else it
                }
            )
        }
        persist()
    }

    fun deleteSchedule(id: Long) {
        _state.update { current ->
            current.copy(schedules = current.schedules.filterNot { it.id == id })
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
                schedules = current.schedules + pinned
            )
        }
        persist()
    }

    fun deleteStickyNote(noteId: Long) {
        _state.update { current ->
            current.copy(stickyNotes = current.stickyNotes.filterNot { it.id == noteId })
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
        val shortLabel = trimmed.split("/").first().trim().take(18)
        val newCat = ScheduleCategory(
            id = "cat_${System.currentTimeMillis()}",
            label = trimmed,
            shortLabel = shortLabel.ifEmpty { trimmed },
            emoji = emoji.trim().ifEmpty { "📌" },
            isSpecial = isSpecial,
            colorStyleId = colorStyleId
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
            emoji = updated.emoji.trim().ifEmpty { "📌" }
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
        val existingScheduleKeys = current.schedules.map {
            "${it.year}-${it.month}-${it.day}-${it.title.trim().lowercase()}"
        }.toHashSet()
        val existingNoteKeys = current.stickyNotes.map {
            "${it.year}-${it.month}-${it.title.trim().lowercase()}"
        }.toHashSet()

        val newSchedules = incoming.schedules.filter {
            val key = "${it.year}-${it.month}-${it.day}-${it.title.trim().lowercase()}"
            existingScheduleKeys.add(key)
        }
        val newNotes = incoming.stickyNotes.filter {
            val key = "${it.year}-${it.month}-${it.title.trim().lowercase()}"
            existingNoteKeys.add(key)
        }

        _state.update {
            it.copy(
                schedules = it.schedules + newSchedules,
                stickyNotes = newNotes + it.stickyNotes
            )
        }
        persist()
        return SyncMergeResult(
            addedSchedules = newSchedules.size,
            addedNotes = newNotes.size
        )
    }

    private fun loadOrSeed(): ScheduleStoreState {
        if (storageFile.exists()) {
            runCatching {
                return deserialize(storageFile.readText())
            }
        }
        val seeded = defaultSeedState()
        runCatching { storageFile.writeText(serialize(seeded)) }
        return seeded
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
            root.put("themePreset", state.themePreset.id)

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
                            colorStyleId = obj.optString("colorStyleId", "pink")
                        )
                    )
                }
            }
            val resolvedCategories = categories.ifEmpty { ScheduleCategory.defaults() }

            val schedules = mutableListOf<ScheduleItem>()
            val schedulesArr = root.optJSONArray("schedules") ?: JSONArray()
            for (i in 0 until schedulesArr.length()) {
                val obj = schedulesArr.getJSONObject(i)
                schedules.add(
                    ScheduleItem(
                        id = obj.getLong("id"),
                        day = obj.getInt("day"),
                        month = obj.getInt("month"),
                        year = obj.optInt("year", 2026),
                        category = ScheduleCategory.fromId(obj.optString("category"), resolvedCategories),
                        title = obj.getString("title"),
                        time = obj.optString("time", ""),
                        note = obj.optString("note", ""),
                        done = obj.optBoolean("done", false)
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

            return ScheduleStoreState(
                schedules = schedules,
                stickyNotes = stickyNotes,
                categories = resolvedCategories,
                themePreset = preset
            )
        }

        fun defaultSeedState(): ScheduleStoreState = ScheduleStoreState(
            themePreset = ThemePreset.PEACH,
            schedules = listOf(
                ScheduleItem(
                    id = 1L,
                    day = 2,
                    month = 12,
                    year = 2026,
                    category = ScheduleCategory.MAGAZINE,
                    title = "Chụp bìa tạp chí Harper’s BAZAAR",
                    time = "14:00",
                    note = "Studio Thượng Hải - concept mùa đông",
                    done = true
                ),
                ScheduleItem(
                    id = 2L,
                    day = 5,
                    month = 12,
                    year = 2026,
                    category = ScheduleCategory.CONCERT,
                    title = "Đêm hội Gào Thét iQIYI 2026",
                    time = "19:30",
                    note = "Thảm đỏ lúc 17:30, nhớ canh link livestream",
                    done = false
                ),
                ScheduleItem(
                    id = 3L,
                    day = 5,
                    month = 12,
                    year = 2026,
                    category = ScheduleCategory.LIVE,
                    title = "Livestream hậu trường thảm đỏ",
                    time = "17:00",
                    note = "Weibo Live chính thức của phòng làm việc",
                    done = false
                ),
                ScheduleItem(
                    id = 4L,
                    day = 14,
                    month = 12,
                    year = 2026,
                    category = ScheduleCategory.FILMING,
                    title = "Ghi hình Keep Running bản đặc biệt",
                    time = "09:00",
                    note = "Địa điểm: Cáp Nhĩ Tân",
                    done = false
                ),
                ScheduleItem(
                    id = 5L,
                    day = 19,
                    month = 12,
                    year = 2026,
                    category = ScheduleCategory.MAGAZINE,
                    title = "Sự kiện thương hiệu Jimmy Choo",
                    time = "15:30",
                    note = "Check-in thảm đỏ & phỏng vấn ngắn",
                    done = false
                ),
                ScheduleItem(
                    id = 6L,
                    day = 23,
                    month = 12,
                    year = 2026,
                    category = ScheduleCategory.BIRTHDAY,
                    title = "Kỷ niệm debut & Fanmeeting ấm cúng",
                    time = "20:00",
                    note = "Chuẩn bị project chúc mừng BMY 🍍",
                    done = false
                )
            ),
            stickyNotes = listOf(
                StickyNote(
                    id = 101L,
                    month = 12,
                    year = 2026,
                    category = ScheduleCategory.BROADCAST,
                    title = "Phim mới dự kiến lên sóng tuần 3",
                    colorIndex = 0
                ),
                StickyNote(
                    id = 102L,
                    month = 12,
                    year = 2026,
                    category = ScheduleCategory.MAGAZINE,
                    title = "Bộ ảnh tạp chí cuối năm đang chờ lịch phát hành",
                    colorIndex = 1
                ),
                StickyNote(
                    id = 103L,
                    month = 12,
                    year = 2026,
                    category = ScheduleCategory.LIVE,
                    title = "Livestream giao lưu cùng Bạch Nhung cuối tháng",
                    colorIndex = 2
                )
            )
        )
    }
}
