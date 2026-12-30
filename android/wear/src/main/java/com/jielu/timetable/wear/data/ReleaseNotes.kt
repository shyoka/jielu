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
            versionCode = 43,
            versionName = "1.13.0-beta1",
            items = listOf(
                "更新公告标出平台（双端 / 手机 / 手表）与编译 AI",
                "检查更新检测到新版本时直接显示更新内容",
                "正式版更新日志合并 beta 版改动，不再单列每个 beta 版本"
            )
        ),
        ReleaseNote(
            versionCode = 44,
            versionName = "1.13.0-beta2",
            items = listOf(
                "修复应用退到后台再回来时时间与课程进度不更新的问题",
                "作息时间支持左滑更改或删除",
                "调休调课向导加入步骤过渡动画",
                "修复带左滑选项的界面无法右滑退出的问题"
            )
        ),
        ReleaseNote(
            versionCode = 45,
            versionName = "1.13.0-beta3",
            items = listOf(
                "设置首页精简，拆成外观、课表、数据、关于与更新等二级菜单",
                "动画整体再加快一些",
                "调试中心分组并加入时间滚轮、左滑删除、二级确认与 10 秒进度条测试",
                "加载动画改为实心多边形：缓慢旋转，每秒快转一圈并变形"
            )
        ),
        ReleaseNote(
            versionCode = 46,
            versionName = "1.13.0-beta4",
            items = listOf(
                "加载动画删除圆形，变形改为渐变融合，并新增可选颜色",
                "进度条 10 秒测试按当前选择的进度条样式播放"
            )
        ),
        ReleaseNote(
            versionCode = 47,
            versionName = "1.13.0-beta5",
            items = listOf(
                "加载动画改为圆点绕透明圆轨道旋转，带渐隐拖尾",
                "新增蜜桃、樱粉、燕麦、薄荷等 M3E 柔和全局配色"
            )
        ),
        ReleaseNote(
            versionCode = 48,
            versionName = "1.13.0-beta6",
            items = listOf(
                "同步版本号；本次改动主要在手机端底部弹层手势"
            )
        ),
        ReleaseNote(
            versionCode = 49,
            versionName = "1.13.0-beta7",
            items = listOf(
                "加载动画拖尾改为与圆点等粗同色，每 2 秒快速变长后慢慢恢复原长"
            )
        ),
        ReleaseNote(
            versionCode = 50,
            versionName = "1.13.0-beta8",
            items = listOf(
                "加载动画拖尾改为缓慢变长再慢慢恢复"
            )
        ),
        ReleaseNote(
            versionCode = 51,
            versionName = "1.13.0-beta9",
            items = listOf(
                "同步版本号；修复主要在手机端底部弹层"
            )
        ),
        ReleaseNote(
            versionCode = 52,
            versionName = "1.13.0-beta10",
            items = listOf(
                "新增错误报告页：闪退后下次启动查看错误日志，可退出或清除恢复",
                "调试中心新增崩溃测试，可模拟错误卡死跳转错误报告页"
            )
        ),
        ReleaseNote(
            versionCode = 53,
            versionName = "1.13.0-beta11",
            items = listOf(
                "同步版本号；本次改动主要为回滚手机底部弹层"
            )
        )
    )

    /** 从 [fromCode] 之后直到当前版本的所有更新说明。 */
    fun since(fromCode: Int): List<ReleaseNote> =
        history.filter { it.versionCode > fromCode && it.versionCode <= BuildConfig.VERSION_CODE }
}
