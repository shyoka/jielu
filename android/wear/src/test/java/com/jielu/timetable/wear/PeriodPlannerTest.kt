package com.jielu.timetable.wear

import com.jielu.timetable.wear.data.Period
import com.jielu.timetable.wear.data.PeriodPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PeriodPlannerTest {

    private fun p(start: String, end: String) = Period(start, end)

    @Test
    fun `append starts after a ten minute break`() {
        val next = PeriodPlanner.append(listOf(p("08:00", "08:45")))
        assertNotNull(next)
        assertEquals("08:55", next!!.start)
        assertEquals("09:40", next.end)
    }

    @Test
    fun `append to empty list starts at eight`() {
        val next = PeriodPlanner.append(emptyList())
        assertEquals("08:00", next?.start)
        assertEquals("08:45", next?.end)
    }

    @Test
    fun `append keeps chaining`() {
        var periods = List(0) { p("08:00", "08:45") }
        repeat(4) {
            val next = PeriodPlanner.append(periods) ?: error("第 ${periods.size + 1} 节应当还能加")
            periods = periods + next
        }
        assertEquals(4, periods.size)
        assertEquals("08:00", periods[0].start)
        assertEquals("10:45", periods[3].start)
        assertEquals("11:30", periods[3].end)
    }

    @Test
    fun `append refuses when the day is full`() {
        // 23:40 下课，再留 10 分钟课间就只剩 9 分钟，塞不下一节
        assertNull(PeriodPlanner.append(listOf(p("22:50", "23:40"))))
    }

    @Test
    fun `append still fits right before midnight`() {
        val next = PeriodPlanner.append(listOf(p("22:00", "22:30")))
        assertEquals("22:40", next?.start)
        assertEquals("23:25", next?.end)
    }

    @Test
    fun `append refuses past the cap`() {
        val full = List(PeriodPlanner.MAX_PERIODS) { p("08:00", "08:45") }
        assertNull(PeriodPlanner.append(full))
    }

    @Test
    fun `remove drops the right one`() {
        val periods = listOf(p("08:00", "08:45"), p("08:55", "09:40"), p("10:00", "10:45"))
        val next = PeriodPlanner.removeAt(periods, 1)
        assertNotNull(next)
        assertEquals(2, next!!.size)
        assertEquals("08:00", next[0].start)
        assertEquals("10:00", next[1].start)
    }

    @Test
    fun `remove refuses to empty the day`() {
        assertNull(PeriodPlanner.removeAt(listOf(p("08:00", "08:45")), 0))
    }

    @Test
    fun `remove ignores out of range index`() {
        val periods = listOf(p("08:00", "08:45"), p("08:55", "09:40"))
        assertNull(PeriodPlanner.removeAt(periods, -1))
        assertNull(PeriodPlanner.removeAt(periods, 2))
    }
}
