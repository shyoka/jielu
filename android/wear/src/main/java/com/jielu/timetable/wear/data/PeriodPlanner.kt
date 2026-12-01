package com.jielu.timetable.wear.data

/**
 * 作息表增删的纯逻辑。
 *
 * 放在这里而不是 [ScheduleStore] 里，是因为它要在一堆边界上算账 ——
 * 最后一节拖到 23:40、只剩一节不能再删、课间到底留几分钟 ——
 * 这些都能用普通单元测试盯住，不必去搬 Android 的 Context。
 */
object PeriodPlanner {
    /** 一屏翻完的极限。再多，「作息」这个列表自己就不好翻了。 */
    const val MAX_PERIODS = 16

    /** 两节之间留的课间。和默认作息里的 10 分钟一致。 */
    const val BREAK_MINUTES = 10

    const val DEFAULT_LENGTH = 45

    /** 最早/最晚：23:59 之后就没有意义了，也不能跨天。 */
    private const val LAST_MINUTE = 23 * 60 + 59

    /**
     * 在最后一节后面接一节，返回新的一节；排不下时返回 null。
     *
     * 排不下有两种：已经到 [MAX_PERIODS] 节，或者上一节结束得太晚，
     * 连 [MIN_LENGTH] 分钟的课都塞不进当天了。
     */
    fun append(periods: List<Period>): Period? {
        if (periods.size >= MAX_PERIODS) return null
        val last = periods.lastOrNull()
        // 空表就直接从 08:00 开始，不该白送一个课间
        val start = if (last == null) 8 * 60 else ScheduleData.minutesOf(last.end) + BREAK_MINUTES
        val end = (start + DEFAULT_LENGTH).coerceAtMost(LAST_MINUTE)
        if (end - start < MIN_LENGTH) return null
        return Period(format(start), format(end))
    }

    /** 至少留一节 —— 没有作息的课表连「加课」都点不了。 */
    const val MIN_LENGTH = 15

    /** 删掉第 [index] 节；只剩一节或下标越界时返回 null。 */
    fun removeAt(periods: List<Period>, index: Int): List<Period>? {
        if (periods.size <= 1) return null
        if (index !in periods.indices) return null
        return periods.filterIndexed { i, _ -> i != index }
    }

    private fun format(total: Int): String = "%02d:%02d".format(total / 60, total % 60)
}
