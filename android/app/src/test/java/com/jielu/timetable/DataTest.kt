package com.jielu.timetable

import com.jielu.timetable.data.Course
import com.jielu.timetable.data.CourseSync
import com.jielu.timetable.data.Period
import com.jielu.timetable.data.ScheduleData
import com.jielu.timetable.data.ScheduleStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataTest {

    private fun course(
        id: String = "c1",
        weekEnd: Int = 8,
        periodStart: Int? = 1,
        periodEnd: Int? = 1
    ) = Course(
        id = id, name = "数学", day = 1, start = "08:00", end = "08:45",
        room = "101", teacher = "", kind = "", tone = "clay", credits = 0.0,
        weekStart = 1, weekEnd = weekEnd, parity = "all", note = "",
        periodStart = periodStart, periodEnd = periodEnd
    )

    @Test
    fun `export and parse round trip`() {
        val data = ScheduleData(
            term = com.jielu.timetable.data.Term("2026-11-30", 8),
            periods = listOf(Period("08:00", "08:45")),
            courses = listOf(course()),
            adjustments = emptyList()
        )
        val json = ScheduleStore.toJson(data)
        val parsed = ScheduleData.parse(json)
        assertNotNull(parsed)
        assertEquals(1, parsed!!.courses.size)
        assertEquals(1, parsed.courses[0].periodStart)
        assertEquals(8, parsed.term.weeks)
    }

    @Test
    fun `term extension stretches courses that ran to the end`() {
        val out = CourseSync.syncWeeks(listOf(course(weekEnd = 8)), 9, 8)
        assertEquals(9, out[0].weekEnd)
    }

    @Test
    fun `period change updates bound courses`() {
        val out = CourseSync.applyPeriods(listOf(course()), listOf(Period("07:50", "08:35")))
        assertEquals("07:50", out[0].start)
        assertEquals("08:35", out[0].end)
    }

    @Test
    fun `empty course list still parses`() {
        val parsed = ScheduleData.parse("{\"term\":{\"start\":\"2026-11-30\",\"weeks\":8},\"periods\":[],\"courses\":[]}")
        assertNotNull(parsed)
        assertTrue(parsed!!.courses.isEmpty())
    }
}
