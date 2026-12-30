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
            versionCode = 42,
            versionName = "1.12.0",
            items = listOf(
                "时间滚轮加入惯性，快速滑动后继续滑行并逐渐减速、吸附整格；修复快速滑动卡顿与数字叠加",
                "重新载入示例、清除本机改动、恢复默认作息前加入二次确认",
                "新增检查更新：手动触发检查 GitHub Release，可跳转下载并查看更新内容",
                "点击版本号查看历代更新，先列版本再看详情，标注平台与编译 AI"
            )
        ),
        ReleaseNote(
            versionCode = 54,
            versionName = "1.13.0",
            items = listOf(
                "更新公告标注平台与编译 AI；正式版日志合并测试版改动",
                "检查更新检测到新版本时直接显示更新内容",
                "修复退到后台再回来时时间与课程进度不更新",
                "作息时间支持左滑更改或删除；调休向导加入过渡动画",
                "修复带左滑选项的界面无法右滑退出",
                "设置首页精简，同类型设置合并进二级菜单；动画整体提速",
                "调试中心分组并加入时间滚轮、左滑删除、二级确认与 10 秒进度测试",
                "加载动画换新：圆点绕透明轨道旋转，拖尾等粗同色并缓慢伸缩",
                "新增全局错误报告页与调试中心崩溃测试",
                "新增蜜桃、樱粉、燕麦、薄荷等 M3E 柔和全局配色"
            )
        )
    )

    /** 从 [fromCode] 之后直到当前版本的所有更新说明。 */
    fun since(fromCode: Int): List<ReleaseNote> =
        history.filter { it.versionCode > fromCode && it.versionCode <= BuildConfig.VERSION_CODE }
}
