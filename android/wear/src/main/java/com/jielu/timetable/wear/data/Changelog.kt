package com.jielu.timetable.wear.data

data class ChangelogGroup(val label: String, val items: List<String>)
data class ChangelogSection(val title: String, val groups: List<ChangelogGroup>)

/** 把随包的 changelog.md 解析成「版本 → 分组 → 条目」，用于查看历代更新内容。 */
fun parseChangelog(raw: String): List<ChangelogSection> {
    val sections = mutableListOf<ChangelogSection>()
    val groups = mutableListOf<ChangelogGroup>()
    var title: String? = null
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
        if (title != null && groups.isNotEmpty()) {
            sections.add(ChangelogSection(title!!, groups.toList()))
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
                title = line.removePrefix("## ").trim()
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
