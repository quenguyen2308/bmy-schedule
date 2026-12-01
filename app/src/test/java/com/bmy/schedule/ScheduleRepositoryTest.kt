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
        assertTrue(initial.schedules.isEmpty())
        assertTrue(initial.stickyNotes.isEmpty())
        assertEquals(ThemePreset.PEACH, initial.themePreset)

        // Add sticky note & new schedule
        repo.addStickyNote(
            month = 12,
            year = 2026,
            category = ScheduleCategory.BROADCAST,
            title = "Phim mới lên sóng"
        )
        assertEquals(1, repo.state.value.stickyNotes.size)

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

    @Test
    fun repository_supportsCategoryCrudAndPersistence() {
        val file = tempFolder.newFile("test_categories.json").apply { delete() }
        val repo = ScheduleRepository(file)

        val initialCount = repo.state.value.categories.size
        repo.addCategory("Quảng cáo", "🛍️", "indigo", isSpecial = false)
        assertEquals(initialCount + 1, repo.state.value.categories.size)

        val created = repo.state.value.categories.last()
        repo.updateCategory(created.copy(label = "Đại ngôn", emoji = "👑", isSpecial = true))
        val updated = repo.state.value.categories.first { it.id == created.id }
        assertEquals("Đại ngôn", updated.label)
        assertTrue(updated.isSpecial)

        val reloaded = ScheduleRepository(file)
        assertTrue(reloaded.state.value.categories.any { it.id == created.id && it.label == "Đại ngôn" })

        reloaded.deleteCategory(created.id)
        assertEquals(initialCount, reloaded.state.value.categories.size)
    }

    @Test
    fun applySyncState_renamingScheduleDoesNotDuplicateOldTitle() {
        val file = tempFolder.newFile("test_rename_sync.json").apply { delete() }
        val repo = ScheduleRepository(file)

        repo.addSchedule(
            day = 10,
            month = 12,
            year = 2026,
            category = ScheduleCategory.BROADCAST,
            title = "Tên cũ",
            note = ""
        )
        val original = repo.state.value.schedules.single()
        val staleRemoteCopy = repo.state.value.copy(
            schedules = listOf(original.copy(updatedAt = original.id))
        )

        // Rename locally (bumps updatedAt)
        repo.updateSchedule(original.copy(title = "Tên mới"))
        assertEquals(1, repo.state.value.schedules.size)

        // Syncing with stale remote copy having old title must NOT re-add "Tên cũ"
        val merge = repo.applySyncState(staleRemoteCopy, replaceExisting = false)
        assertEquals(0, merge.addedSchedules)
        assertEquals(1, repo.state.value.schedules.size)
        assertEquals("Tên mới", repo.state.value.schedules.single().title)
    }

    @Test
    fun applySyncState_syncsCategoryAddEditAndDelete() {
        val fileA = tempFolder.newFile("cat_a.json").apply { delete() }
        val fileB = tempFolder.newFile("cat_b.json").apply { delete() }
        val repoA = ScheduleRepository(fileA)
        val repoB = ScheduleRepository(fileB)

        // Device A adds a category and edits an existing one
        repoA.addCategory("Quảng cáo", "🛍️", "indigo", isSpecial = false)
        val concert = repoA.state.value.categories.first { it.id == "concert" }
        repoA.updateCategory(concert.copy(label = "Fancon VIP"))

        // Device B syncs from A -> receives new category & updated label
        repoB.applySyncState(repoA.state.value, replaceExisting = false)
        assertTrue(repoB.state.value.categories.any { it.label == "Quảng cáo" })
        assertEquals("Fancon VIP", repoB.state.value.categories.first { it.id == "concert" }.label)

        // Device A deletes "Quảng cáo", Device B syncs -> deleted there too
        val adCat = repoA.state.value.categories.first { it.label == "Quảng cáo" }
        repoA.deleteCategory(adCat.id)
        repoB.applySyncState(repoA.state.value, replaceExisting = false)
        assertFalse(repoB.state.value.categories.any { it.id == adCat.id })
    }
}
