package com.jielu.timetable.wear

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jielu.timetable.wear.data.ScheduleStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LegacyOverlayDeleteTest {

    private fun waitLoad() {
        // loadBlocking 在 IO 线程跑，等一小会儿让它读完 pref
        Thread.sleep(600)
    }

    private fun waitUntil(timeoutMs: Long = 4000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end && !condition()) {
            Thread.sleep(50)
        }
    }

    @Test
    fun legacy_overlay_course_and_adjustment_can_be_deleted_and_stay_deleted() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ScheduleStore.init(ctx)
        waitLoad()
        ScheduleStore.clear()
        // 模拟旧版本留下的覆盖层数据：id 不带 local-course- / local-adj- 前缀
        val legacy = """
            {"courses":[{"id":"legacy-course-1","name":"旧课程","day":1,"start":"07:55","end":"08:40"}],
             "adjustments":[{"id":"legacy-adj-1","kind":"off","from":"2027-03-01","to":""}]}
        """.trimIndent()
        ctx.getSharedPreferences("jielu.wear", Context.MODE_PRIVATE).edit()
            .putString("local.overlay", legacy)
            .apply()
        ScheduleStore.reload()
        waitUntil { ScheduleStore.data.value?.courses.orEmpty().any { it.id == "legacy-course-1" } }

        val before = ScheduleStore.data.value
        assertTrue(before?.courses.orEmpty().any { it.id == "legacy-course-1" })
        assertTrue(before?.adjustments.orEmpty().any { it.id == "legacy-adj-1" })

        assertTrue(ScheduleStore.deleteCourse("legacy-course-1"))
        assertTrue(ScheduleStore.removeAdjustment("legacy-adj-1"))
        val after = ScheduleStore.data.value
        assertFalse(after?.courses.orEmpty().any { it.id == "legacy-course-1" })
        assertFalse(after?.adjustments.orEmpty().any { it.id == "legacy-adj-1" })

        // 模拟退出重进：从磁盘重新读覆盖层后也不应该回来
        ScheduleStore.reload()
        waitLoad()
        val reloaded = ScheduleStore.data.value
        assertFalse(reloaded?.courses.orEmpty().any { it.id == "legacy-course-1" })
        assertFalse(reloaded?.adjustments.orEmpty().any { it.id == "legacy-adj-1" })
        // 清理，避免全局 ScheduleStore 的状态影响其他测试
        ScheduleStore.clear()
    }
}
