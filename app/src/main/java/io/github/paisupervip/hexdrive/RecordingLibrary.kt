package io.github.paisupervip.hexdrive

import java.io.File

/**
 * Where recordings live and how they are named. Pure [File] work — no Android
 * types — so the naming and pruning rules are unit-testable. Files are never
 * overwritten: a colliding stamp gets a numeric suffix, and only files with no
 * data row (header-only, usually orphaned by process death) are ever removed.
 */
object RecordingLibrary {
    private val NAME = Regex("hexdrive-\\d{8}-\\d{6}(-\\d+)?\\.csv")

    /** A free file at `dir/hexdrive-<stamp>.csv`, suffixed `-1`, `-2`, … if taken. [dir] is created. */
    fun uniqueFile(dir: File, stamp: String): File {
        dir.mkdirs()
        var file = File(dir, "hexdrive-$stamp.csv")
        var n = 1
        while (file.exists()) {
            file = File(dir, "hexdrive-$stamp-$n.csv")
            n++
        }
        return file
    }

    /**
     * Recordings newest-first (by modification time). Non-matching names are
     * skipped; a matched file with no data row is deleted and skipped.
     */
    fun list(dir: File): List<File> {
        val files = dir.listFiles() ?: return emptyList()
        return files
            .filter { it.isFile && NAME.matches(it.name) }
            .onEach { if (!hasDataRow(it)) it.delete() }
            .filter { it.exists() }
            .sortedByDescending { it.lastModified() }
    }

    /** True when the file holds at least one line after the header. */
    private fun hasDataRow(file: File): Boolean = file.bufferedReader().use { r ->
        r.readLine() != null && r.readLine() != null
    }
}
