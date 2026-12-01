package com.bmy.schedule.data

import android.content.Intent
import android.util.Log
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import com.google.api.client.http.ByteArrayContent
import com.google.api.services.drive.Drive
import com.google.api.services.drive.model.File as DriveFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface DriveSyncResult {
    data object NotSignedIn : DriveSyncResult
    data class NeedsConsent(val intent: Intent) : DriveSyncResult
    data class Success(val addedSchedules: Int, val addedNotes: Int) : DriveSyncResult
    data class Failure(val message: String) : DriveSyncResult
}

class DriveSyncDataSource(private val authManager: DriveAuthManager) {

    private fun drive(): Drive? {
        val account = authManager.getSignedInAccount() ?: return null
        return authManager.buildDriveService(account)
    }

    suspend fun sync(repository: ScheduleRepository): DriveSyncResult = withContext(Dispatchers.IO) {
        val drive = drive() ?: return@withContext DriveSyncResult.NotSignedIn
        runCatching {
            val existingFileId = findFileId(drive, SYNC_FILENAME)
            var mergeResult = SyncMergeResult(0, 0)

            if (existingFileId != null) {
                val remoteJson = drive.files()
                    .get(existingFileId)
                    .executeMediaAsInputStream()
                    .bufferedReader()
                    .readText()

                SyncCodec.decodeSyncPayload(remoteJson)?.let { remoteState ->
                    mergeResult = repository.applySyncState(remoteState, replaceExisting = false)
                }
            }

            val mergedBytes = repository.exportJson().toByteArray(Charsets.UTF_8)
            val content = ByteArrayContent("application/json", mergedBytes)
            val metadata = DriveFile().setName(SYNC_FILENAME)

            if (existingFileId != null) {
                drive.files().update(existingFileId, metadata, content).execute()
            } else {
                metadata.setParents(listOf("appDataFolder"))
                drive.files().create(metadata, content).setFields("id").execute()
            }

            DriveSyncResult.Success(
                addedSchedules = mergeResult.addedSchedules,
                addedNotes = mergeResult.addedNotes
            )
        }.getOrElse { e ->
            if (e is UserRecoverableAuthIOException) {
                DriveSyncResult.NeedsConsent(e.intent)
            } else {
                Log.w(TAG, "Google Drive sync failed: ${e.message}", e)
                DriveSyncResult.Failure(e.localizedMessage ?: "Lỗi đồng bộ Google Drive")
            }
        }
    }

    private fun findFileId(drive: Drive, filename: String): String? {
        val files = drive.files().list()
            .setSpaces("appDataFolder")
            .setQ("name = '$filename'")
            .setFields("files(id, name)")
            .execute()
            .files
        return files?.firstOrNull()?.id
    }

    companion object {
        private const val TAG = "DriveSyncDataSource"
        private const val SYNC_FILENAME = "bmy_schedule_data.json"
    }
}
