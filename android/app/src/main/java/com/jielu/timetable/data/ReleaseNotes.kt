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
            versionCode = 41,
            versionName = "1.13.0-beta1",
            items = listOf(
                "更新公告标出平台（双端 / 手机 / 手表）与编译 AI（1.8.0 为 MiniMax，其余 DeepSeek）",
                "检查更新检测到新版本时直接显示更新内容",
                "正式版更新日志合并 beta 版改动，不再单列每个 beta 版本"
            )
        ),
        ReleaseNote(
            versionCode = 42,
            versionName = "1.13.0-beta2",
            items = listOf(
                "修复应用退到后台再回来时时间与课程进度不更新的问题"
            )
        ),
        ReleaseNote(
            versionCode = 43,
            versionName = "1.13.0-beta3",
            items = listOf(
                "设置首页精简，同类型设置合并进二级菜单",
                "动画整体再加快一些",
                "调试中心分组并加入时间滚轮、左滑删除、二级确认与 10 秒进度条测试",
                "加载动画改为实心多边形：缓慢旋转，每秒快转一圈并变形"
            )
        ),
        ReleaseNote(
            versionCode = 44,
            versionName = "1.13.0-beta4",
            items = listOf(
                "加载动画删除圆形，变形改为渐变融合，并新增可选颜色",
                "手机底部弹层支持上滑慢慢展开到全屏，全屏后下滑不再收起"
            )
        ),
        ReleaseNote(
            versionCode = 45,
            versionName = "1.13.0-beta5",
            items = listOf(
                "加载动画改为圆点绕透明圆轨道旋转，带渐隐拖尾",
                "新增抹茶、海盐、薰衣草、蜜桃、燕麦等 M3E 柔和全局配色",
                "手机底部弹层恢复原弹出方式；全屏后下滑不再收起或露出上一界面"
            )
        ),
        ReleaseNote(
            versionCode = 46,
            versionName = "1.13.0-beta6",
            items = listOf(
                "底部弹层按原方式弹出，上滑可慢慢拉成全屏；进入全屏后像二级页面一样锁定，下滑不会收起或露出上一界面"
            )
        ),
        ReleaseNote(
            versionCode = 47,
            versionName = "1.13.0-beta7",
            items = listOf(
                "加载动画拖尾改为与圆点等粗同色，每 2 秒快速变长后慢慢恢复原长"
            )
        ),
        ReleaseNote(
            versionCode = 48,
            versionName = "1.13.0-beta8",
            items = listOf(
                "加载动画拖尾改为缓慢变长再慢慢恢复",
                "底部弹层全屏覆盖整个屏幕",
                "提示条绘制在弹层之上，调试中心提示条测试可见"
            )
        ),
        ReleaseNote(
            versionCode = 49,
            versionName = "1.13.0-beta9",
            items = listOf(
                "修复底部弹层上滑展开时闪退的问题"
            )
        ),
        ReleaseNote(
            versionCode = 50,
            versionName = "1.13.0-beta10",
            items = listOf(
                "新增错误报告页：闪退后下次启动查看错误日志，可复制报告、退出或清除恢复正常",
                "调试中心新增崩溃测试，可模拟错误卡死跳转错误报告页",
                "加固底部弹层上滑手势并记录最近操作日志"
            )
        ),
        ReleaseNote(
            versionCode = 51,
            versionName = "1.13.0-beta11",
            items = listOf(
                "回滚底部弹层：移除自定义上滑全屏手势，恢复为原来的弹出方式，修复上滑时卡死/闪退"
            )
        )
    )

    /** 从 [fromCode] 之后直到当前版本的所有更新说明。 */
    fun since(fromCode: Int): List<ReleaseNote> =
        history.filter { it.versionCode > fromCode && it.versionCode <= BuildConfig.VERSION_CODE }
}
