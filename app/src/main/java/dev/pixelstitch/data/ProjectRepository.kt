package dev.pixelstitch.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

private const val MAX_COLOR_ID = 0xffff

data class Project(
    val id: String,
    val name: String,
    val createdAt: Long,
)

data class PaletteColor(
    val id: Int,
    val name: String,
    val argb: Int,
    val symbol: String = "?",
)

data class Pattern(
    val width: Int,
    val height: Int,
    val palette: List<PaletteColor>,
    val stitches: ShortArray,
    val completed: ByteArray,
)

class ProjectRepository(
    context: Context,
    databaseName: String = "projects.db",
) : AutoCloseable {
    private val database = ProjectsDatabase(context.applicationContext, databaseName)

    fun list(): List<Project> =
        database.readableDatabase
            .query(
                "projects",
                arrayOf("id", "name", "created_at"),
                null,
                null,
                null,
                null,
                "created_at DESC, rowid DESC",
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(Project(cursor.getString(0), cursor.getString(1), cursor.getLong(2)))
                    }
                }
            }

    fun create(
        name: String,
        pattern: Pattern,
    ): Project {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Project name must not be empty" }
        validateNewPattern(pattern)
        val project = Project(UUID.randomUUID().toString(), trimmedName, System.currentTimeMillis())
        val values =
            ContentValues().apply {
                put("id", project.id)
                put("name", project.name)
                put("created_at", project.createdAt)
            }
        val db = database.writableDatabase
        db.beginTransaction()
        try {
            db.insertOrThrow("projects", null, values)
            insertPattern(db, project.id, pattern)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return project
    }

    fun rename(
        projectId: String,
        name: String,
    ): Project {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Project name must not be empty" }
        val values = ContentValues().apply { put("name", trimmedName) }
        val db = database.writableDatabase
        if (db.update("projects", values, "id = ?", arrayOf(projectId)) != 1) {
            throw SQLiteException("Project not found")
        }
        return list().single { it.id == projectId }
    }

    fun delete(projectId: String) {
        val db = database.writableDatabase
        if (db.delete("projects", "id = ?", arrayOf(projectId)) != 1) {
            throw SQLiteException("Project not found")
        }
    }

    fun duplicate(projectId: String): Project {
        val source =
            list().firstOrNull { it.id == projectId }
                ?: throw SQLiteException("Project not found")
        val pattern = loadPattern(projectId)
        return create("${source.name} copy", pattern)
    }

    fun loadPattern(projectId: String): Pattern {
        val db = database.readableDatabase
        val palette =
            db
                .query(
                    "palette",
                    arrayOf("color_id", "name", "argb", "symbol"),
                    "project_id = ?",
                    arrayOf(projectId),
                    null,
                    null,
                    "color_id ASC",
                ).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            val symbolText = cursor.getString(3)
                            val symbol = symbolText.ifEmpty { "?" }
                            add(PaletteColor(cursor.getInt(0), cursor.getString(1), cursor.getInt(2), symbol))
                        }
                    }
                }
        return db
            .query(
                "patterns",
                arrayOf("width", "height", "stitches", "completed"),
                "project_id = ?",
                arrayOf(projectId),
                null,
                null,
                null,
            ).use { cursor ->
                if (!cursor.moveToFirst()) throw SQLiteException("Pattern not found")
                val width = cursor.getInt(0)
                val height = cursor.getInt(1)
                val stitches = decodeStitches(cursor.getBlob(2))
                val completed = cursor.getBlob(3)
                val paletteIds = palette.map { it.id }.toSet()
                if (width !in 1..MAX_PATTERN_DIMENSION ||
                    height !in 1..MAX_PATTERN_DIMENSION ||
                    width.toLong() * height != stitches.size.toLong() ||
                    stitches.size != completed.size ||
                    palette.isEmpty() ||
                    stitches.any { stitch -> (stitch.toInt() and MAX_COLOR_ID) !in paletteIds } ||
                    completed.any { it != 0.toByte() && it != 1.toByte() }
                ) {
                    throw SQLiteException("Invalid pattern data")
                }
                Pattern(width, height, palette, stitches, completed)
            }
    }

    fun setCompleted(
        projectId: String,
        index: Int,
        completed: Boolean,
    ) {
        val db = database.writableDatabase
        db.beginTransaction()
        try {
            val progress =
                db
                    .query(
                        "patterns",
                        arrayOf("completed"),
                        "project_id = ?",
                        arrayOf(projectId),
                        null,
                        null,
                        null,
                    ).use { cursor ->
                        if (!cursor.moveToFirst()) throw SQLiteException("Pattern not found")
                        cursor.getBlob(0)
                    }
            require(index in progress.indices) { "Stitch index out of bounds" }
            progress[index] = if (completed) 1 else 0
            val values = ContentValues().apply { put("completed", progress) }
            if (db.update("patterns", values, "project_id = ?", arrayOf(projectId)) != 1) {
                throw SQLiteException("Could not save stitch progress")
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun setStitches(
        projectId: String,
        changes: Map<Int, Int>,
    ) {
        if (changes.isEmpty()) return
        val db = database.writableDatabase
        db.beginTransaction()
        try {
            val pattern =
                db
                    .query(
                        "patterns",
                        arrayOf("stitches"),
                        "project_id = ?",
                        arrayOf(projectId),
                        null,
                        null,
                        null,
                    ).use { cursor ->
                        if (!cursor.moveToFirst()) throw SQLiteException("Pattern not found")
                        decodeStitches(cursor.getBlob(0))
                    }
            val paletteIds =
                db
                    .query(
                        "palette",
                        arrayOf("color_id"),
                        "project_id = ?",
                        arrayOf(projectId),
                        null,
                        null,
                        null,
                    ).use { cursor ->
                        buildSet {
                            while (cursor.moveToNext()) add(cursor.getInt(0))
                        }
                    }
            changes.forEach { (index, colorId) ->
                require(index in pattern.indices) { "Stitch index out of bounds" }
                require(colorId in paletteIds) { "Palette color not found" }
                pattern[index] = colorId.toShort()
            }
            val values = ContentValues().apply { put("stitches", encodeStitches(pattern)) }
            if (db.update("patterns", values, "project_id = ?", arrayOf(projectId)) != 1) {
                throw SQLiteException("Could not save pattern edits")
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun replacePalette(
        projectId: String,
        palette: List<PaletteColor>,
        stitchRemap: Map<Int, Int> = emptyMap(),
        stitchChanges: Map<Int, Int> = emptyMap(),
    ) {
        require(palette.isNotEmpty()) { "Palette must contain at least one color" }
        require(palette.map { it.id }.distinct().size == palette.size) { "Palette color IDs must be unique" }
        require(palette.all { it.id in 0..MAX_COLOR_ID }) { "Palette color ID out of range" }
        require(palette.all { it.name.isNotBlank() }) { "Palette color name must not be blank" }
        require(palette.all { it.symbol.isNotBlank() }) { "Palette symbol must not be blank" }
        require(palette.map { it.symbol }.distinct().size == palette.size) {
            "Palette symbols must be unique"
        }
        val db = database.writableDatabase
        db.beginTransaction()
        try {
            val newIds = palette.map { it.id }.toSet()
            val stitches =
                db
                    .query(
                        "patterns",
                        arrayOf("stitches"),
                        "project_id = ?",
                        arrayOf(projectId),
                        null,
                        null,
                        null,
                    ).use { cursor ->
                        if (!cursor.moveToFirst()) throw SQLiteException("Pattern not found")
                        decodeStitches(cursor.getBlob(0))
                    }
            stitchRemap.forEach { (oldId, newId) ->
                require(oldId in 0..MAX_COLOR_ID && newId in newIds) { "Invalid palette remap" }
            }
            stitches.indices.forEach { index ->
                val oldId = stitches[index].toInt() and MAX_COLOR_ID
                val remapped = stitchRemap[oldId] ?: oldId
                require(remapped in newIds) { "Pattern references a palette color that is not in the palette" }
                stitches[index] = remapped.toShort()
            }
            stitchChanges.forEach { (index, colorId) ->
                require(index in stitches.indices) { "Stitch index out of bounds" }
                require(colorId in newIds) { "Palette color not found" }
                stitches[index] = colorId.toShort()
            }
            db.delete("palette", "project_id = ?", arrayOf(projectId))
            palette.forEach { color ->
                db.insertOrThrow(
                    "palette",
                    null,
                    ContentValues().apply {
                        put("project_id", projectId)
                        put("color_id", color.id)
                        put("name", color.name)
                        put("argb", color.argb)
                        put("symbol", color.symbol.toString())
                    },
                )
            }
            val values = ContentValues().apply { put("stitches", encodeStitches(stitches)) }
            if (db.update("patterns", values, "project_id = ?", arrayOf(projectId)) != 1) {
                throw SQLiteException("Could not save palette changes")
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    override fun close() {
        database.close()
    }
}

private fun validateNewPattern(pattern: Pattern) {
    requireValidDimensions(pattern.width, pattern.height)
    require(
        pattern.stitches.size == pattern.width * pattern.height &&
            pattern.completed.size == pattern.stitches.size,
    ) { "Invalid pattern dimensions" }
    val ids = pattern.palette.map { it.id }.toSet()
    require(ids.isNotEmpty() && ids.size == pattern.palette.size && ids.all { it in 0..MAX_COLOR_ID }) {
        "Invalid palette"
    }
    require(
        pattern.palette.all { it.name.isNotBlank() } &&
            pattern.palette
                .map { it.symbol }
                .distinct()
                .size == pattern.palette.size,
    ) { "Invalid palette entries" }
    require(
        pattern.stitches.all { (it.toInt() and MAX_COLOR_ID) in ids } &&
            pattern.completed.all { it == 0.toByte() || it == 1.toByte() },
    ) { "Invalid stitch data" }
}

private fun insertPattern(
    db: SQLiteDatabase,
    projectId: String,
    pattern: Pattern,
) {
    db.insertOrThrow(
        "patterns",
        null,
        ContentValues().apply {
            put("project_id", projectId)
            put("width", pattern.width)
            put("height", pattern.height)
            put("stitches", encodeStitches(pattern.stitches))
            put("completed", pattern.completed)
        },
    )
    pattern.palette.forEach { color ->
        db.insertOrThrow(
            "palette",
            null,
            ContentValues().apply {
                put("project_id", projectId)
                put("color_id", color.id)
                put("name", color.name)
                put("argb", color.argb)
                put("symbol", color.symbol.toString())
            },
        )
    }
}

private class ProjectsDatabase(
    context: Context,
    name: String,
) : SQLiteOpenHelper(context, name, null, 4) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE projects (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        createPatternTables(db)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int,
    ) {
        var version = oldVersion
        if (version == 1) {
            createPatternTables(db)
            db.query("projects", arrayOf("id"), null, null, null, null, null).use { cursor ->
                while (cursor.moveToNext()) createSamplePattern(db, cursor.getString(0))
            }
            version = 3
        }
        if (version == 2) {
            db.execSQL("ALTER TABLE palette ADD COLUMN symbol TEXT NOT NULL DEFAULT '?'")
            val symbols = mapOf(0 to "A", 1 to "B", 2 to "C")
            symbols.forEach { (id, symbol) ->
                val values = ContentValues().apply { put("symbol", symbol) }
                db.update("palette", values, "color_id = ?", arrayOf(id.toString()))
            }
            version = 3
        }
        if (version == 3 && newVersion >= 4) {
            val legacyPatterns =
                db
                    .query(
                        "patterns",
                        arrayOf("project_id", "stitches"),
                        null,
                        null,
                        null,
                        null,
                        null,
                    ).use { cursor ->
                        buildList {
                            while (cursor.moveToNext()) add(cursor.getString(0) to cursor.getBlob(1))
                        }
                    }
            legacyPatterns.forEach { (projectId, byteStitches) ->
                val shortStitches =
                    ShortArray(byteStitches.size) {
                        (byteStitches[it].toInt() and 0xff).toShort()
                    }
                val values = ContentValues().apply { put("stitches", encodeStitches(shortStitches)) }
                if (db.update("patterns", values, "project_id = ?", arrayOf(projectId)) != 1) {
                    throw SQLiteException("Could not migrate pattern stitches")
                }
            }
            version = 4
        }
        if (version != newVersion) {
            throw SQLiteException("Unsupported project database upgrade: $oldVersion to $newVersion")
        }
    }
}

private fun decodeStitches(data: ByteArray): ShortArray {
    if (data.size % Short.SIZE_BYTES != 0) throw SQLiteException("Invalid stitch data")
    val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
    return ShortArray(data.size / Short.SIZE_BYTES) { buffer.short }
}

private fun encodeStitches(stitches: ShortArray): ByteArray {
    val buffer = ByteBuffer.allocate(stitches.size * Short.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN)
    stitches.forEach(buffer::putShort)
    return buffer.array()
}

private fun createPatternTables(db: SQLiteDatabase) {
    db.execSQL(
        """CREATE TABLE patterns (
            project_id TEXT NOT NULL PRIMARY KEY REFERENCES projects(id) ON DELETE CASCADE,
            width INTEGER NOT NULL, height INTEGER NOT NULL,
            stitches BLOB NOT NULL, completed BLOB NOT NULL
        )""",
    )
    db.execSQL(
        """CREATE TABLE palette (
            project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
            color_id INTEGER NOT NULL, name TEXT NOT NULL, argb INTEGER NOT NULL,
            symbol TEXT NOT NULL DEFAULT '?',
            PRIMARY KEY (project_id, color_id)
        )""",
    )
}

private fun createSamplePattern(
    db: SQLiteDatabase,
    projectId: String,
) {
    val width = 24
    val height = 24
    val stitches =
        ByteArray(width * height) { index ->
            val x = index % width
            val y = index / width
            when {
                x in 7..16 && y in 7..16 -> 2
                x in 3..20 && y in 3..20 -> 1
                else -> 0
            }
        }
    db.insertOrThrow(
        "patterns",
        null,
        ContentValues().apply {
            put("project_id", projectId)
            put("width", width)
            put("height", height)
            put("stitches", stitches)
            put("completed", ByteArray(stitches.size))
        },
    )
    listOf(
        PaletteColor(0, "Cream", 0xfff4e8cf.toInt(), "A"),
        PaletteColor(1, "Teal", 0xff438b87.toInt(), "B"),
        PaletteColor(2, "Coral", 0xffcf6e5f.toInt(), "C"),
    ).forEach { color ->
        db.insertOrThrow(
            "palette",
            null,
            ContentValues().apply {
                put("project_id", projectId)
                put("color_id", color.id)
                put("name", color.name)
                put("argb", color.argb)
                put("symbol", color.symbol.toString())
            },
        )
    }
}
