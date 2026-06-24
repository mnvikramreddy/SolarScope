package com.solarscope.core.network.util

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object DateParser {

    private val isoFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")

    fun parseIso(s: String): Long =
        runCatching {
            LocalDateTime.parse(s, isoFmt)
                .atZone(ZoneId.systemDefault())
                .toEpochSecond()
        }.getOrDefault(0L)
}