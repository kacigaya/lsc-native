package com.gaya.lscnative.automation

import com.gaya.lscnative.core.model.Schedule
import com.gaya.lscnative.core.model.WeekDay
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class NextTriggerMillisTest {

    private val amsterdam = ZoneId.of("Europe/Amsterdam")

    private fun epochMillis(moment: String): Long = ZonedDateTime.parse(moment).toInstant().toEpochMilli()

    @Test
    fun `empty days triggers later today`() {
        val schedule = Schedule(minuteOfDay = 9 * 60)
        val now = ZonedDateTime.parse("2025-01-15T07:30:00+01:00[Europe/Amsterdam]")
        val trigger = nextTriggerMillis(schedule, now, amsterdam)
        assertEquals(epochMillis("2025-01-15T09:00:00+01:00[Europe/Amsterdam]"), trigger)
    }

    @Test
    fun `empty days rolls to tomorrow when today slot passed`() {
        val schedule = Schedule(minuteOfDay = 8 * 60)
        val now = ZonedDateTime.parse("2025-01-15T10:00:00+01:00[Europe/Amsterdam]")
        val trigger = nextTriggerMillis(schedule, now, amsterdam)
        assertEquals(epochMillis("2025-01-16T08:00:00+01:00[Europe/Amsterdam]"), trigger)
    }

    @Test
    fun `exact slot boundary counts as passed`() {
        val schedule = Schedule(minuteOfDay = 8 * 60)
        val now = ZonedDateTime.parse("2025-01-15T08:00:00+01:00[Europe/Amsterdam]")
        val trigger = nextTriggerMillis(schedule, now, amsterdam)
        assertEquals(epochMillis("2025-01-16T08:00:00+01:00[Europe/Amsterdam]"), trigger)
    }

    @Test
    fun `week wrap picks same weekday next week`() {
        val schedule = Schedule(minuteOfDay = 8 * 60, days = setOf(WeekDay.MON))
        val now = ZonedDateTime.parse("2025-01-13T09:00:00+01:00[Europe/Amsterdam]")
        val trigger = nextTriggerMillis(schedule, now, amsterdam)
        assertEquals(epochMillis("2025-01-20T08:00:00+01:00[Europe/Amsterdam]"), trigger)
    }

    @Test
    fun `skips days outside schedule`() {
        val schedule = Schedule(minuteOfDay = 9 * 60, days = setOf(WeekDay.TUE, WeekDay.THU))
        val now = ZonedDateTime.parse("2025-01-15T10:00:00+01:00[Europe/Amsterdam]")
        val trigger = nextTriggerMillis(schedule, now, amsterdam)
        assertEquals(epochMillis("2025-01-16T09:00:00+01:00[Europe/Amsterdam]"), trigger)
    }

    @Test
    fun `today slot still used when day allowed`() {
        val schedule = Schedule(minuteOfDay = 9 * 60, days = setOf(WeekDay.WED, WeekDay.FRI))
        val now = ZonedDateTime.parse("2025-01-15T07:00:00+01:00[Europe/Amsterdam]")
        val trigger = nextTriggerMillis(schedule, now, amsterdam)
        assertEquals(epochMillis("2025-01-15T09:00:00+01:00[Europe/Amsterdam]"), trigger)
    }

    @Test
    fun `wraps across weekend`() {
        val schedule = Schedule(minuteOfDay = 7 * 60, days = setOf(WeekDay.FRI, WeekDay.MON))
        val now = ZonedDateTime.parse("2025-01-17T08:00:00+01:00[Europe/Amsterdam]")
        val trigger = nextTriggerMillis(schedule, now, amsterdam)
        assertEquals(epochMillis("2025-01-20T07:00:00+01:00[Europe/Amsterdam]"), trigger)
    }

    @Test
    fun `now in other zone is converted before matching`() {
        val schedule = Schedule(minuteOfDay = 9 * 60)
        val now = ZonedDateTime.parse("2025-01-15T07:30:00Z")
        val trigger = nextTriggerMillis(schedule, now, amsterdam)
        assertEquals(epochMillis("2025-01-15T09:00:00+01:00[Europe/Amsterdam]"), trigger)
    }

    @Test
    fun `wall clock time holds on spring forward day`() {
        val schedule = Schedule(minuteOfDay = 8 * 60, days = setOf(WeekDay.SUN))
        val now = ZonedDateTime.parse("2025-03-29T12:00:00+01:00[Europe/Amsterdam]")
        val trigger = nextTriggerMillis(schedule, now, amsterdam)
        assertEquals(epochMillis("2025-03-30T08:00:00+02:00[Europe/Amsterdam]"), trigger)
    }

    @Test
    fun `wall clock time holds on fall back day`() {
        val schedule = Schedule(minuteOfDay = 8 * 60)
        val now = ZonedDateTime.parse("2025-10-25T12:00:00+02:00[Europe/Amsterdam]")
        val trigger = nextTriggerMillis(schedule, now, amsterdam)
        assertEquals(epochMillis("2025-10-26T08:00:00+01:00[Europe/Amsterdam]"), trigger)
    }

    @Test
    fun `slot inside dst gap shifts forward`() {
        val schedule = Schedule(minuteOfDay = 2 * 60 + 30)
        val now = ZonedDateTime.parse("2025-03-29T12:00:00+01:00[Europe/Amsterdam]")
        val trigger = nextTriggerMillis(schedule, now, amsterdam)
        assertEquals(epochMillis("2025-03-30T03:30:00+02:00[Europe/Amsterdam]"), trigger)
    }
}
