package com.nebulatech.lumi.core

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.ZoneId

/**
 * Emits the current [LocalDate] immediately and automatically emits again just after midnight
 * so ViewModels stay accurate when the app remains open across a day boundary.
 */
fun currentDateFlow(zoneId: ZoneId = ZoneId.systemDefault()): Flow<LocalDate> = flow {
    while (true) {
        val today = LocalDate.now(zoneId)
        emit(today)
        val nextMidnight = today.plusDays(1).atStartOfDay(zoneId).toInstant()
        val delayMs = (nextMidnight.toEpochMilli() - System.currentTimeMillis()).coerceAtLeast(1_000L) + 1_000L
        delay(delayMs)
    }
}
