package com.bmy.schedule

import com.bmy.schedule.data.ScheduleTextImporter
import com.bmy.schedule.model.ScheduleCategory
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth

class ScheduleTextImporterTest {

    @Test
    fun parse_extractsDatedSchedulesAndUndatedStickyNotes() {
        val raw = """
            Lịch trình BMY tháng 12
            05/12 - 19:30 - Đêm hội Gào Thét iQIYI | Thảm đỏ 17:30
            Ngày 14: 09:00 Ghi hình Keep Running | Cáp Nhĩ Tân
            • 19.12 (15:30) Sự kiện thương hiệu Jimmy Choo
            Chưa chốt ngày: Phim mới dự kiến lên sóng tuần 3
        """.trimIndent()

        val result = ScheduleTextImporter.parse(raw, YearMonth.of(2026, 12), idSeed = 1000L)

        assertEquals(3, result.schedules.size)
        assertEquals(1, result.stickyNotes.size)

        val first = result.schedules[0]
        assertEquals(5, first.day)
        assertEquals(12, first.month)
        assertEquals("", first.time)
        assertEquals("Đêm hội Gào Thét iQIYI", first.title)
        assertEquals("Thảm đỏ 17:30", first.note)
        assertEquals(ScheduleCategory.CONCERT, first.category)

        val second = result.schedules[1]
        assertEquals(14, second.day)
        assertEquals("", second.time)
        assertEquals(ScheduleCategory.FILMING, second.category)

        val third = result.schedules[2]
        assertEquals(19, third.day)
        assertEquals("", third.time)
        assertEquals(ScheduleCategory.MAGAZINE, third.category)

        val note = result.stickyNotes[0]
        assertEquals("Phim mới dự kiến lên sóng tuần 3", note.title)
        assertEquals(ScheduleCategory.BROADCAST, note.category)
    }

    @Test
    fun parse_supportsDayOnlyLinesForSelectedMonth() {
        val raw = """
            05 - Đêm hội Gào Thét iQIYI | Thảm đỏ 17:30
            14: Ghi hình Keep Running
            19. Sự kiện thương hiệu Jimmy Choo
            Chưa chốt ngày: Phim mới lên sóng
        """.trimIndent()

        val result = ScheduleTextImporter.parse(raw, YearMonth.of(2027, 1), idSeed = 2000L)

        assertEquals(3, result.schedules.size)
        assertEquals(1, result.stickyNotes.size)

        assertEquals(5, result.schedules[0].day)
        assertEquals(1, result.schedules[0].month)
        assertEquals(2027, result.schedules[0].year)
        assertEquals("Đêm hội Gào Thét iQIYI", result.schedules[0].title)

        assertEquals(14, result.schedules[1].day)
        assertEquals(1, result.schedules[1].month)
        assertEquals("Ghi hình Keep Running", result.schedules[1].title)

        assertEquals(19, result.schedules[2].day)
        assertEquals("Sự kiện thương hiệu Jimmy Choo", result.schedules[2].title)
    }
}
