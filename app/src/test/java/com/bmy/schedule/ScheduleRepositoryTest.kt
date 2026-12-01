package com.bmy.schedule

import com.bmy.schedule.data.ScheduleRepository
import com.bmy.schedule.model.ScheduleCategory
import com.bmy.schedule.model.ThemePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ScheduleRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun repository_seedsAndPersistsScheduleOperations() {
        val file = tempFolder.newFile("test_schedule.json").apply { delete() }
        val repo = ScheduleRepository(file)

        val initial = repo.state.value
        assertTrue(initial.schedules.isNotEmpty())
        assertTrue(initial.stickyNotes.isNotEmpty())
        assertEquals(ThemePreset.PEACH, initial.themePreset)

        // Add new schedule
        repo.addSchedule(
            day = 10,
            month = 12,
            year = 2026,
            category = ScheduleCategory.LIVE,
            title = "Livestream giao lưu",
            note = "Weibo"
        )
        val added = repo.state.value.schedules.first { it.title == "Livestream giao lưu" }
        assertFalse(added.done)

        // Toggle done
        repo.toggleDone(added.id)
        assertTrue(repo.state.value.schedules.first { it.id == added.id }.done)

        // Pin sticky note to day 10
        val noteToPin = repo.state.value.stickyNotes.first()
        repo.pinStickyNote(noteToPin.id, targetDay = 10, targetMonth = 12, targetYear = 2026)
        assertFalse(repo.state.value.stickyNotes.any { it.id == noteToPin.id })
        assertTrue(repo.state.value.schedules.any { it.title == noteToPin.title && it.day == 10 })

        // Switch theme preset
        repo.setThemePreset(ThemePreset.BERRY)

        // Reload from disk to verify JSON persistence
        val reloaded = ScheduleRepository(file)
        assertEquals(ThemePreset.BERRY, reloaded.state.value.themePreset)
        assertTrue(reloaded.state.value.schedules.any { it.title == "Livestream giao lưu" && it.done })
        assertTrue(reloaded.state.value.schedules.any { it.title == noteToPin.title && it.day == 10 })
    }
}
