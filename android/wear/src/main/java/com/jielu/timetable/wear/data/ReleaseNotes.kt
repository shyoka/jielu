package com.jielu.timetable.wear.data

import com.jielu.timetable.wear.BuildConfig

/** 一个版本相对上一版本的主要改动，更新引导里按版本倒序列出。 */
data class ReleaseNote(
    val versionCode: Int,
    val versionName: String,
    val items: List<String>
)

/** 内置的更新说明；只保留近几个版本，跨版本更新时把漏掉的改动一并补上。 */
object ReleaseNotes {
    // versionCode 与 wear/build.gradle 保持一致
    private val history = listOf(
        ReleaseNote(
            versionCode = 37,
            versionName = "1.11.18",
            items = listOf(
                "时间与日期改用左右滚轮选择",
                "添加 / 编辑课程可以使用自定义时间",
                "新增「最后一分钟显示秒」开关"
            )
        ),
        ReleaseNote(
            versionCode = 38,
            versionName = "1.11.19",
            items = listOf(
                "滚轮滑动跟手、换项弹跳，松手弹簧回正",
                "修复滚轮选中项与高亮位置错位的问题",
                "版本更新时可在引导里跳过，引导结束或跳过后查看本版更新内容"
            )
        ),
        ReleaseNote(
            versionCode = 39,
            versionName = "1.11.20",
            items = listOf(
                "修复更新后引导不出现的问题",
                "版本更新时可在引导里跳过，走完或跳过后再查看本版更新内容"
            )
        ),
        ReleaseNote(
            versionCode = 40,
            versionName = "1.12.0-beta1",
            items = listOf(
                "时间滚轮加入惯性：快速滑动后继续滑行并逐渐减速，最后吸附到整格",
                "重新载入示例、清除本机改动、恢复默认作息前加入二次确认",
                "新增检查更新，需手动触发，可跳转 GitHub 下载",
                "点击版本号可查看历代版本更新内容（先选版本再看详情）",
                "未正式发布的版本改用 1.12.0-beta1 这类测试版编号"
            )
        ),
        ReleaseNote(
            versionCode = 41,
            versionName = "1.12.0-beta2",
            items = listOf(
                "修复滚轮快速滑动时的卡顿与数字叠加",
                "更新日志先列版本，点进某个版本再看详情"
            )
        ),
        ReleaseNote(
            versionCode = 42,
            versionName = "1.12.0",
            items = listOf(
                "正式版汇总：滚轮惯性与快速滑动修复、重置操作二次确认、检查更新、按版本分层更新日志"
            )
        )
    )

    /** 从 [fromCode] 之后直到当前版本的所有更新说明。 */
    fun since(fromCode: Int): List<ReleaseNote> =
        history.filter { it.versionCode > fromCode && it.versionCode <= BuildConfig.VERSION_CODE }
}
