package com.bmy.schedule.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

object SyncCodec {
    private const val PREFIX = "BMY1:"

    fun encodeSyncCode(state: ScheduleStoreState): String {
        val json = ScheduleRepository.serialize(state)
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { gzip ->
            gzip.write(json.toByteArray(Charsets.UTF_8))
        }
        val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray())
        return "$PREFIX$encoded"
    }

    fun decodeSyncPayload(rawInput: String): ScheduleStoreState? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val jsonText = if (trimmed.startsWith(PREFIX)) {
            val base64Part = trimmed.removePrefix(PREFIX).trim()
            runCatching {
                val compressed = Base64.getUrlDecoder().decode(base64Part)
                GZIPInputStream(ByteArrayInputStream(compressed)).use { gzip ->
                    gzip.readBytes().toString(Charsets.UTF_8)
                }
            }.getOrNull() ?: return null
        } else {
            trimmed
        }

        return runCatching {
            ScheduleRepository.deserialize(jsonText)
        }.getOrNull()
    }
}
