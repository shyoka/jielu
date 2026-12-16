package com.jielu.timetable.wear

import com.jielu.timetable.wear.data.Course
import com.jielu.timetable.wear.data.CourseSync
import com.jielu.timetable.wear.data.LocalOverrides
import com.jielu.timetable.wear.data.Period
import com.jielu.timetable.wear.data.ScheduleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CourseSyncTest {

    private fun course(
        id: String = "c1",
        start: String = "08:00",
        end: String = "08:45",
        weekStart: Int = 1,
        weekEnd: Int = 18,
        periodStart: Int? = null,
        periodEnd: Int? = null
    ) = Course(
        id = id,
        name = "数学",
        day = 1,
        start = start,
        end = end,
        room = "101",
        teacher = "",
        kind = "",
        tone = "clay",
        credits = 0.0,
        weekStart = weekStart,
        weekEnd = weekEnd,
        parity = "all",
        note = "",
        periodStart = periodStart,
        periodEnd = periodEnd
    )

    private fun period(start: String, end: String) = Period(start, end)

    @Test
    fun `bound course follows the new period times`() {
        val periods = listOf(period("08:10", "08:55"), period("09:05", "09:50"))
        val result = CourseSync.applyPeriods(
            listOf(course(periodStart = 1, periodEnd = 2)),
            periods
        )
        assertEquals("08:10", result[0].start)
        assertEquals("09:50", result[0].end)
        assertEquals(1, result[0].periodStart)
    }

    @Test
    fun `course keeps its time when the bound period is gone`() {
        val result = CourseSync.applyPeriods(
            listOf(course(start = "08:00", end = "08:45", periodStart = 3, periodEnd = 4)),
            listOf(period("08:10", "08:55"), period("09:05", "09:50"))
        )
        assertEquals("08:00", result[0].start)
        assertEquals("08:45", result[0].end)
        assertNull(result[0].periodStart)
        assertNull(result[0].periodEnd)
    }

    @Test
    fun `course without period binding is left untouched`() {
        val result = CourseSync.applyPeriods(
            listOf(course(start = "07:20", end = "09:20")),
            listOf(period("08:10", "08:55"))
        )
        assertEquals("07:20", result[0].start)
        assertEquals("09:20", result[0].end)
    }

    @Test
    fun `clampWeeks pulls late weeks back into the term`() {
        val result = CourseSync.clampWeeks(listOf(course(weekStart = 5, weekEnd = 18)), 8)
        assertEquals(5, result[0].weekStart)
        assertEquals(8, result[0].weekEnd)
    }

    @Test
    fun `clampWeeks moves a start past the end back to the last week`() {
        val result = CourseSync.clampWeeks(listOf(course(weekStart = 12, weekEnd = 18)), 8)
        assertEquals(8, result[0].weekStart)
        assertEquals(8, result[0].weekEnd)
    }

    @Test
    fun `clampWeeks leaves courses already inside the term alone`() {
        val original = course(weekStart = 1, weekEnd = 5)
        val result = CourseSync.clampWeeks(listOf(original), 8)
        assertEquals(original, result[0])
    }

    @Test
    fun `local course with the same id replaces the baseline one`() {
        val raw = """
            {"term":{"start":"2026-08-31","weeks":18},"periods":[{"start":"08:00","end":"08:45"}],
             "courses":[{"id":"c1","name":"数学","day":1,"start":"08:00","end":"08:45","weekStart":1,"weekEnd":18,
                         "periodStart":1,"periodEnd":1}]}
        """.trimIndent()
        val base = ScheduleData.parse(raw)!!
        assertEquals(1, base.courses[0].periodStart)
        val patched = base.courses[0].copy(start = "08:10", end = "08:55")
        val merged = LocalOverrides.merge(base, LocalOverrides(courses = listOf(patched)))!!
        assertEquals(1, merged.courses.size)
        assertEquals("08:10", merged.courses[0].start)
    }

    @Test
    fun `extending the term extends courses that run to the end`() {
        val result = CourseSync.syncWeeks(listOf(course(weekStart = 1, weekEnd = 8)), 9, 8)
        assertEquals(1, result[0].weekStart)
        assertEquals(9, result[0].weekEnd)
    }

    @Test
    fun `extending the term leaves courses that ended earlier alone`() {
        val result = CourseSync.syncWeeks(listOf(course(weekStart = 1, weekEnd = 6)), 9, 8)
        assertEquals(6, result[0].weekEnd)
    }

    @Test
    fun `shrinking the term still clamps to the new end`() {
        val result = CourseSync.syncWeeks(listOf(course(weekStart = 1, weekEnd = 9)), 8, 9)
        assertEquals(8, result[0].weekEnd)
    }
}
