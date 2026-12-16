package com.jielu.timetable.wear.data

/**
 * 手机端改作息 / 改学期周数时，会顺带把课程改掉：
 *  - 改了某一节的时间，绑定了这一节的课跟着改上下课时间；
 *  - 把学期周数改短，课程的周次范围被夹回新学期。
 *
 * 手表端原来只动作息本身，改完课表还是老时间、老周次，和手机对不上。
 * 这里把同样的规则搬过来，做成纯函数，方便单测。
 */
object CourseSync {

    /**
     * 按新作息重算每门课的时间。
     *
     * 绑定了起止节次的课：节次还在就跟着新时间走；节次被删掉就解开绑定、
     * 保留原来的时间 —— 和手机端 `savePeriods` 的规则一致。
     */
    fun applyPeriods(courses: List<Course>, periods: List<Period>): List<Course> = courses.map { course ->
        val startIndex = course.periodStart ?: return@map course
        val endIndex = course.periodEnd ?: return@map course
        val startPeriod = periods.getOrNull(startIndex - 1)
        val endPeriod = periods.getOrNull(endIndex - 1)
        if (startPeriod != null && endPeriod != null) {
            course.copy(start = startPeriod.start, end = endPeriod.end)
        } else {
            course.copy(periodStart = null, periodEnd = null)
        }
    }

    /** 学期总周数变短后，把课程的周次夹回 [1, weeks]；和手机端 `saveTerm` 一致。 */
    fun clampWeeks(courses: List<Course>, weeks: Int): List<Course> {
        val total = weeks.coerceAtLeast(1)
        return courses.map { course ->
            val start = course.weekStart.coerceIn(1, total)
            val end = course.weekEnd.coerceIn(start, total)
            if (start != course.weekStart || end != course.weekEnd) {
                course.copy(weekStart = start, weekEnd = end)
            } else {
                course
            }
        }
    }
}
