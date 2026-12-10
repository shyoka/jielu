package com.jielu.timetable.wear.ui

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileImportTest {

    private fun tempDir(): File = Files.createTempDirectory("jielu-import").toFile()

    @Test
    fun `reads utf8 text from a file`() {
        val dir = tempDir()
        val file = File(dir, "timetable.json")
        file.writeText("{\"courses\":[]}——中文")
        assertEquals("{\"courses\":[]}——中文", readFileText(file))
    }

    @Test
    fun `refuses a file larger than the cap`() {
        val dir = tempDir()
        val file = File(dir, "huge.json")
        file.writeBytes(ByteArray(5 * 1024 * 1024))
        assertNull(readFileText(file))
    }

    @Test
    fun `missing file returns null instead of throwing`() {
        assertNull(readFileText(File(tempDir(), "nope.json")))
    }

    @Test
    fun `candidates are newest first and capped at twenty`() {
        val dir = tempDir()
        repeat(25) { index ->
            val file = File(dir, "f$index.json")
            file.writeText("{}")
            file.setLastModified(1_000L + index)
        }
        val result = importCandidates(listOf(dir))
        assertEquals(20, result.size)
        assertEquals("f24.json", result.first().name)
        assertEquals("f5.json", result.last().name)
    }

    @Test
    fun `directories and empty files are skipped`() {
        val dir = tempDir()
        File(dir, "folder").mkdirs()
        File(dir, "empty.json").writeText("")
        File(dir, "real.json").writeText("{}")
        val names = importCandidates(listOf(dir)).map { it.name }
        assertEquals(listOf("real.json"), names)
    }

    @Test
    fun `unreadable directory is ignored`() {
        val result = importCandidates(listOf(File(tempDir(), "missing")))
        assertTrue(result.isEmpty())
    }

    @Test
    fun `size label switches unit by magnitude`() {
        assertEquals("512 B", fileSizeLabel(512))
        assertEquals("27 KB", fileSizeLabel(27 * 1024L))
        assertEquals("3 MB", fileSizeLabel(3L * 1024 * 1024))
    }
}
