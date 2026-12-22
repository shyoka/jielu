package com.jielu.timetable.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * 手机端的唯一数据源：整份课表以 JSON 存在 SharedPreferences 里。
 * 修改都走「拷贝数据 → 持久化 → 推送 StateFlow」，页面只订阅 [data]。
 */
object ScheduleStore {

    private const val PREFS = "jielu.schedule"
    private const val KEY_JSON = "json"

    private var appContext: Context? = null

    private val _data = MutableStateFlow<ScheduleData?>(null)
    val data: StateFlow<ScheduleData?> = _data

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        val raw = prefs()?.getString(KEY_JSON, null)
        val parsed = raw?.let { ScheduleData.parse(it) }
        if (parsed != null) {
            // 过期的调休 / 请假在打开时顺手删掉，列表与计数都只留还有效的
            val cleaned = parsed.withoutExpiredAdjustments()
            _data.value = cleaned
            if (cleaned !== parsed) persist(cleaned)
            return
        }
        val sample = runCatching {
            context.assets.open("sample.json").bufferedReader().use { it.readText() }
        }.getOrNull()
        val seeded = sample?.let { ScheduleData.parse(it)?.withoutExpiredAdjustments() }
        _data.value = seeded
        if (seeded != null) persist(seeded)
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun persist(value: ScheduleData) {
        prefs()?.edit()?.putString(KEY_JSON, toJson(value))?.apply()
    }

    private fun update(block: (ScheduleData) -> ScheduleData) {
        val current = _data.value ?: return
        val next = block(current)
        _data.value = next
        persist(next)
    }

    /* ---------- 课程 ---------- */

    fun addCourse(course: Course) = update { it.copy(courses = it.courses + course) }

    fun updateCourse(course: Course) = update { d ->
        d.copy(courses = d.courses.map { if (it.id == course.id) course else it })
    }

    fun deleteCourses(ids: Set<String>) = update { d ->
        d.copy(courses = d.courses.filterNot { it.id in ids })
    }

    /* ---------- 作息 / 学期（与手机网页版同规则） ---------- */

    fun setPeriods(periods: List<Period>) {
        if (periods.isEmpty()) return
        update { d ->
            d.copy(periods = periods, courses = CourseSync.applyPeriods(d.courses, periods))
        }
    }

    fun setTerm(start: LocalDate, weeks: Int) = update { d ->
        val total = weeks.coerceIn(1, 40)
        d.copy(
            term = Term(start.toString(), total),
            courses = CourseSync.syncWeeks(d.courses, total, d.term.weeks)
        )
    }

    /* ---------- 调休 ---------- */

    fun addAdjustment(kind: String, from: LocalDate, to: LocalDate?, note: String) = update { d ->
        val item = Adjustment(
            id = "adj-${System.currentTimeMillis()}",
            kind = if (kind == "off") "off" else "swap",
            from = from.toString(),
            to = if (kind == "swap" && to != null) to.toString() else "",
            note = note.trim()
        )
        d.copy(adjustments = d.adjustments.filterNot { it.isExpired() } + item)
    }

    fun updateAdjustment(id: String, kind: String, from: LocalDate, to: LocalDate?, note: String) = update { d ->
        val item = Adjustment(
            id = id,
            kind = if (kind == "off") "off" else "swap",
            from = from.toString(),
            to = if (kind == "swap" && to != null) to.toString() else "",
            note = note.trim()
        )
        d.copy(adjustments = d.adjustments.map { if (it.id == id) item else it })
    }

    fun removeAdjustment(id: String) = update { d ->
        d.copy(adjustments = d.adjustments.filterNot { it.id == id })
    }

    /* ---------- 导入 / 导出 ---------- */

    fun exportJson(): String = _data.value?.withoutExpiredAdjustments()?.let { toJson(it) } ?: ""

    /** 手动触发一次清理（界面换日、重新回到前台时调用）。 */
    fun pruneExpiredAdjustments() {
        val current = _data.value ?: return
        val cleaned = current.withoutExpiredAdjustments()
        if (cleaned !== current) {
            _data.value = cleaned
            persist(cleaned)
        }
    }

    fun importJson(raw: String): Int {
        val parsed = ScheduleData.parse(raw)?.withoutExpiredAdjustments() ?: return -1
        _data.value = parsed
        persist(parsed)
        return parsed.courses.size
    }

    fun resetSample(context: Context): Boolean {
        val sample = runCatching {
            context.assets.open("sample.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return false
        return importJson(sample) >= 0
    }

    fun clearCourses() = update { it.copy(courses = emptyList()) }

    fun newCourseId(): String = "c${System.currentTimeMillis()}"

    fun toJson(data: ScheduleData): String {
        val root = JSONObject()
        root.put("term", JSONObject().put("start", data.term.start).put("weeks", data.term.weeks))
        root.put("periods", JSONArray().apply {
            data.periods.forEach {
                put(JSONObject().put("start", it.start).put("end", it.end))
            }
        })
        root.put("courses", JSONArray().apply {
            data.courses.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("name", c.name); put("day", c.day)
                    put("start", c.start); put("end", c.end)
                    put("room", c.room); put("teacher", c.teacher)
                    put("kind", c.kind); put("tone", c.tone); put("credits", c.credits)
                    put("weekStart", c.weekStart); put("weekEnd", c.weekEnd)
                    put("parity", c.parity); put("note", c.note)
                    c.periodStart?.let { put("periodStart", it) }
                    c.periodEnd?.let { put("periodEnd", it) }
                })
            }
        })
        root.put("adjustments", JSONArray().apply {
            data.adjustments.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("kind", a.kind)
                    put("from", a.from); put("to", a.to); put("note", a.note)
                })
            }
        })
        return root.toString()
    }
}
