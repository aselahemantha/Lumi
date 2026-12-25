package com.nebulatech.lumi.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class NotificationRelativeTimeTest {

    private val now = Instant.parse("2026-12-25T12:00:00Z")

    @Test
    fun `formatRelativeTime formats seconds minutes hours days and older dates`() {
        assertEquals(
            "Just now",
            RoomNotificationRepository.formatRelativeTime("2026-12-25T11:59:30Z", now, ZoneOffset.UTC),
        )
        assertEquals(
            "5m ago",
            RoomNotificationRepository.formatRelativeTime("2026-12-25T11:55:00Z", now, ZoneOffset.UTC),
        )
        assertEquals(
            "3h ago",
            RoomNotificationRepository.formatRelativeTime("2026-12-25T09:00:00Z", now, ZoneOffset.UTC),
        )
        assertEquals(
            "Yesterday",
            RoomNotificationRepository.formatRelativeTime("2026-12-24T10:00:00Z", now, ZoneOffset.UTC),
        )
        assertEquals(
            "4d ago",
            RoomNotificationRepository.formatRelativeTime("2026-12-21T10:00:00Z", now, ZoneOffset.UTC),
        )
        assertEquals(
            "Dec 10",
            RoomNotificationRepository.formatRelativeTime("2026-12-10T10:00:00Z", now, ZoneOffset.UTC),
        )
        assertEquals(
            "Just now",
            RoomNotificationRepository.formatRelativeTime("not-a-timestamp", now, ZoneOffset.UTC, fallback = "Just now"),
        )
    }
}
