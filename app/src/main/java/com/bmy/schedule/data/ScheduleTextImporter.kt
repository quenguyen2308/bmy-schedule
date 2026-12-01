package com.bmy.schedule.data

import com.bmy.schedule.model.ScheduleCategory
import com.bmy.schedule.model.ScheduleItem
import com.bmy.schedule.model.StickyNote
import java.time.YearMonth

data class ParsedImportResult(
    val schedules: List<ScheduleItem>,
    val stickyNotes: List<StickyNote>
)

object ScheduleTextImporter {

    private val leadingBulletRegex = Regex("""^[\s\-•*📌🗓️✨🎤📺🎬📸🎂💌👉]+""")
    private val headerLineRegex = Regex(
        """^(lịch\s*trình(\s*(bạch\s*lộc|bmy))?|schedule)(\s*tháng\s*\d{1,2}(\s*[/\-]\s*\d{4})?)?\s*[:\-–—]?\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val slashDateRegex = Regex("""\b(\d{1,2})[/.\-](\d{1,2})(?:[/.\-](\d{2,4}))?\b""")
    private val ngayDateRegex = Regex("""\bngày\s+(\d{1,2})\b""", RegexOption.IGNORE_CASE)
    private val leadingDayOnlyRegex = Regex("""^(\d{1,2})(?:\s*[:.\-–—)]\s*|\s+)(.+)$""")
    private val timeRegex = Regex("""\b(\d{1,2})[:hH](\d{2})\b""")
    private val undatedPrefixRegex = Regex("""^(chưa\s*chốt\s*ngày|note|ghi\s*chú)\s*[:\-–—]?\s*""", RegexOption.IGNORE_CASE)

    fun parse(
        rawText: String,
        targetMonth: YearMonth,
        categories: List<ScheduleCategory> = ScheduleCategory.defaults(),
        idSeed: Long = System.currentTimeMillis()
    ): ParsedImportResult {
        val schedules = mutableListOf<ScheduleItem>()
        val stickyNotes = mutableListOf<StickyNote>()
        var nextId = idSeed

        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        for (rawLine in lines) {
            val line = rawLine.replace(leadingBulletRegex, "").trim()
            if (line.isEmpty() || headerLineRegex.matches(line)) continue

            var remaining = line
            var parsedDay: Int? = null
            var parsedMonth: Int = targetMonth.monthValue
            var parsedYear: Int = targetMonth.year

            val slashMatch = slashDateRegex.find(remaining)
            if (slashMatch != null) {
                val d = slashMatch.groupValues[1].toIntOrNull()
                val m = slashMatch.groupValues[2].toIntOrNull()
                val y = slashMatch.groupValues[3].toIntOrNull()
                if (d != null && m != null && m in 1..12) {
                    parsedMonth = m
                    if (y != null) {
                        parsedYear = if (y < 100) 2000 + y else y
                    }
                    val maxDays = YearMonth.of(parsedYear, parsedMonth).lengthOfMonth()
                    if (d in 1..maxDays) {
                        parsedDay = d
                        remaining = remaining.removeRange(slashMatch.range).trim()
                    }
                }
            } else {
                val ngayMatch = ngayDateRegex.find(remaining)
                if (ngayMatch != null) {
                    val d = ngayMatch.groupValues[1].toIntOrNull()
                    if (d != null && d in 1..targetMonth.lengthOfMonth()) {
                        parsedDay = d
                        remaining = remaining.removeRange(ngayMatch.range).trim()
                    }
                } else {
                    val dayOnlyMatch = leadingDayOnlyRegex.find(remaining)
                    if (dayOnlyMatch != null) {
                        val d = dayOnlyMatch.groupValues[1].toIntOrNull()
                        if (d != null && d in 1..targetMonth.lengthOfMonth()) {
                            parsedDay = d
                            remaining = dayOnlyMatch.groupValues[2].trim()
                        }
                    }
                }
            }

            val timeMatch = timeRegex.find(remaining)
            if (timeMatch != null) {
                val hour = timeMatch.groupValues[1].toIntOrNull()
                val minute = timeMatch.groupValues[2].toIntOrNull()
                if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
                    remaining = remaining.removeRange(timeMatch.range).trim()
                }
            }

            remaining = remaining
                .replace(undatedPrefixRegex, "")
                .replace(Regex("""^[\s:,\-–—|()]+"""), "")
                .replace(Regex("""\(\s*\)"""), "")
                .replace(Regex("""\s{2,}"""), " ")
                .trim()

            if (remaining.isEmpty()) continue

            val parts = remaining.split("|", limit = 2)
            val title = parts[0].trim().trimEnd('-', '–', '—', ':', ',')
            val note = if (parts.size > 1) parts[1].trim() else ""
            if (title.isEmpty()) continue

            val category = detectCategory("$title $note", categories)

            if (parsedDay != null) {
                schedules.add(
                    ScheduleItem(
                        id = nextId++,
                        day = parsedDay,
                        month = parsedMonth,
                        year = parsedYear,
                        category = category,
                        title = title,
                        time = "",
                        note = note,
                        done = false
                    )
                )
            } else {
                stickyNotes.add(
                    StickyNote(
                        id = nextId++,
                        month = targetMonth.monthValue,
                        year = targetMonth.year,
                        category = category,
                        title = title,
                        colorIndex = stickyNotes.size % 4
                    )
                )
            }
        }

        return ParsedImportResult(schedules = schedules, stickyNotes = stickyNotes)
    }

    fun detectCategory(
        text: String,
        categories: List<ScheduleCategory> = ScheduleCategory.defaults()
    ): ScheduleCategory {
        val lower = text.lowercase()
        val matchedId = when {
            listOf("fancon", "concert", "đêm hội", "gào thét", "lễ trao giải", "thảm đỏ").any { it in lower } ->
                ScheduleCategory.CONCERT.id
            listOf("sinh nhật", "kỷ niệm", "debut", "fanmeeting").any { it in lower } ->
                ScheduleCategory.BIRTHDAY.id
            listOf("livestream", "live", "weibo live", "phát trực tiếp").any { it in lower } ->
                ScheduleCategory.LIVE.id
            listOf("quay", "ghi hình", "keep running", "show", "hậu trường").any { it in lower } ->
                ScheduleCategory.FILMING.id
            listOf("tạp chí", "bìa", "bazaar", "vogue", "elle", "brand", "thương hiệu", "jimmy choo", "pop-up").any { it in lower } ->
                ScheduleCategory.MAGAZINE.id
            else -> ScheduleCategory.BROADCAST.id
        }
        return ScheduleCategory.fromId(matchedId, categories)
    }

    val sampleTemplate: String = """
        05 - Đêm hội Gào Thét iQIYI | Thảm đỏ 17:30
        14 - Ghi hình Keep Running | Cáp Nhĩ Tân
        19 - Sự kiện thương hiệu Jimmy Choo
        23 - Kỷ niệm debut & Fanmeeting ấm cúng
        Chưa chốt ngày: Phim mới dự kiến lên sóng tuần 3
    """.trimIndent()
}
