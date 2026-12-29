package com.jielu.timetable.wear.data

data class ChangelogGroup(val label: String, val items: List<String>)

data class ChangelogSection(
    val version: String,
    /** 双端 / 手机 / 手表 */
    val platform: String,
    val date: String,
    /** 编译所用的 AI：1.8.0 是 MiniMax，其余为 DeepSeek */
    val compiler: String,
    val groups: List<ChangelogGroup>
)

/** 1.8.0 由 MiniMax 编译，其余版本由 DeepSeek 编译。 */
fun aiCompilerOf(version: String): String =
    if (version.trim() == "1.8.0") "MiniMax" else "DeepSeek"

/** 把随包的 changelog.md 解析成「版本 → 分组 → 条目」，用于查看历代更新内容。 */
fun parseChangelog(raw: String): List<ChangelogSection> {
    val sections = mutableListOf<ChangelogSection>()
    val groups = mutableListOf<ChangelogGroup>()
    var rawTitle: String? = null
    var label = ""
    val items = mutableListOf<String>()

    fun flushGroup() {
        if (items.isNotEmpty()) {
            groups.add(ChangelogGroup(label, items.toList()))
            items.clear()
        }
    }
    fun flushSection() {
        flushGroup()
        val title = rawTitle
        if (title != null && groups.isNotEmpty()) {
            val platform = when {
                title.contains("双端") || (title.contains("手表") && title.contains("手机")) -> "双端"
                title.contains("手表") -> "手表"
                title.contains("手机") -> "手机"
                else -> "通用"
            }
            val version = title.substringBefore("（").substringBefore("(").substringBefore("—").trim()
            val date = title.substringAfter("—", "").trim()
            sections.add(
                ChangelogSection(
                    version = version,
                    platform = platform,
                    date = date,
                    compiler = aiCompilerOf(version),
                    groups = groups.toList()
                )
            )
        }
        groups.clear()
    }
    fun clean(text: String) = text
        .replace("**", "")
        .replace("`", "")
        .trim()

    raw.lineSequence().forEach { line ->
        when {
            line.startsWith("## ") -> {
                flushSection()
                rawTitle = line.removePrefix("## ").trim()
                label = ""
            }
            line.startsWith("### ") -> {
                flushGroup()
                label = line.removePrefix("### ").trim()
            }
            line.startsWith("  - ") -> {
                items.add("· " + clean(line.trim().removePrefix("- ")))
            }
            line.trimStart().startsWith("- ") -> {
                items.add(clean(line.trim().removePrefix("- ")))
            }
        }
    }
    flushSection()
    return sections
}

/** 把 GitHub Release 的 markdown 正文清理成适合界面展示的纯文本行。 */
fun cleanReleaseBody(body: String): List<String> {
    if (body.isBlank()) return emptyList()
    val out = mutableListOf<String>()
    body.lineSequence().forEach { raw ->
        val line = raw.trim()
        if (line.isEmpty()) return@forEach
        val cleaned = when {
            line.startsWith("### ") -> line.removePrefix("### ").trim()
            line.startsWith("## ") -> line.removePrefix("## ").trim()
            line.startsWith("# ") -> line.removePrefix("# ").trim()
            line.startsWith("- ") -> "· " + line.removePrefix("- ").trim()
            else -> line
        }.replace("**", "")
            .replace("`", "")
            .replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
            .trim()
        if (cleaned.isNotEmpty()) out.add(cleaned)
    }
    return out
}
