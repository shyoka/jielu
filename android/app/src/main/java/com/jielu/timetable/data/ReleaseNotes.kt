package com.jielu.timetable.data

import com.jielu.timetable.BuildConfig

/** 一个版本相对上一版本的主要改动，更新引导里按版本倒序列出。 */
data class ReleaseNote(
    val versionCode: Int,
    val versionName: String,
    val items: List<String>
)

/** 内置的更新说明；只保留近几个版本，跨版本更新时把漏掉的改动一并补上。 */
object ReleaseNotes {
    // versionCode 与 app/build.gradle 保持一致
    private val history = listOf(
        ReleaseNote(
            versionCode = 35,
            versionName = "1.11.18",
            items = listOf(
                "时间与日期选择改为左右滚轮，不再强制弹出键盘",
                "新增「最后一分钟显示秒」开关",
                "自动清理已经过期的调休和请假"
            )
        ),
        ReleaseNote(
            versionCode = 36,
            versionName = "1.11.19",
            items = listOf(
                "滚轮选择加入跟手滚动、换项弹跳和松手回弹",
                "修复滚轮选中项与高亮位置错位的问题",
                "列表滑动时边缘条目缩小淡出，底部导航随滚动让位",
                "课程增删使用 M3E 弹簧补间，平滑补位",
                "版本更新时可在引导里跳过，引导结束或跳过后查看本版更新内容"
            )
        ),
        ReleaseNote(
            versionCode = 37,
            versionName = "1.11.20",
            items = listOf(
                "修复更新后引导不出现的问题",
                "版本更新时可在引导里跳过，走完或跳过后再查看本版更新内容",
                "首次安装不显示跳过，也不显示更新内容页"
            )
        )
    )

    /** 从 [fromCode] 之后直到当前版本的所有更新说明。 */
    fun since(fromCode: Int): List<ReleaseNote> =
        history.filter { it.versionCode > fromCode && it.versionCode <= BuildConfig.VERSION_CODE }
}
