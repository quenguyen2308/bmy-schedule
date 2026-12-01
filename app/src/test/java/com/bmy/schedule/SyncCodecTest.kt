package com.bmy.schedule

import com.bmy.schedule.data.ScheduleRepository
import com.bmy.schedule.data.SyncCodec
import com.bmy.schedule.model.ScheduleCategory
import com.bmy.schedule.model.ThemePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SyncCodecTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun encodeAndDecodeSyncCode_roundTripsAndMergesAcrossDevices() {
        val deviceAFile = tempFolder.newFile("device_a.json").apply { delete() }
        val deviceBFile = tempFolder.newFile("device_b.json").apply { delete() }

        val repoA = ScheduleRepository(deviceAFile)
        val repoB = ScheduleRepository(deviceBFile)

        // Device A adds a new event and changes theme
        repoA.addSchedule(
            day = 27,
            month = 12,
            year = 2026,
            category = ScheduleCategory.LIVE,
            title = "Livestream đón năm mới cùng BMY",
            note = "Weibo"
        )
        repoA.setThemePreset(ThemePreset.BERRY)

        val syncCode = repoA.exportSyncCode()
        assertTrue(syncCode.startsWith("BMY1:"))

        val decoded = SyncCodec.decodeSyncPayload(syncCode)
        assertNotNull(decoded)

        // Device B merges from Device A without losing its own events
        val mergeResult = repoB.applySyncState(decoded!!, replaceExisting = false)
        assertEquals(1, mergeResult.addedSchedules)
        assertEquals(0, mergeResult.addedNotes)
        assertTrue(repoB.state.value.schedules.any { it.title == "Livestream đón năm mới cùng BMY" })
    }
}
