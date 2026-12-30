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
        ),
        ReleaseNote(
            versionCode = 40,
            versionName = "1.12.0",
            items = listOf(
                "时间数字滚轮加入惯性，快速滑动后继续滑行并逐渐减速、吸附整格；修复快速滑动卡顿与数字叠加",
                "恢复示例课表、清空课程前加入二次确认",
                "新增检查更新：可手动检查 GitHub Release，进入软件自动检查一次（超时不重试、可在设置关闭），发现新版本可跳转下载并查看更新内容",
                "点击版本号可查看历代版本更新内容，标注平台与编译 AI",
                "调休、开学等年月日选择改为小日历弹窗；底部导航选中去掉圆圈描边"
            )
        ),
        ReleaseNote(
            versionCode = 52,
            versionName = "1.13.0",
            items = listOf(
                "更新公告标注平台（双端 / 手机 / 手表）与编译 AI；正式版日志合并测试版改动",
                "检查更新检测到新版本时直接显示更新内容",
                "修复退到后台再回来时时间与课程进度不更新",
                "设置首页精简，同类型设置合并进二级菜单；动画整体提速",
                "调试中心分组并加入时间滚轮、左滑删除、二级确认与 10 秒进度条测试",
                "加载动画换新：圆点绕透明轨道旋转，拖尾等粗同色并缓慢伸缩",
                "新增全局错误报告页与调试中心崩溃测试",
                "新增抹茶、海盐、薰衣草、蜜桃、燕麦等 M3E 柔和全局配色"
            )
        )
    )

    /** 从 [fromCode] 之后直到当前版本的所有更新说明。 */
    fun since(fromCode: Int): List<ReleaseNote> =
        history.filter { it.versionCode > fromCode && it.versionCode <= BuildConfig.VERSION_CODE }
}
