package dev.pixelstitch.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import java.util.UUID

data class Project(val id: String, val name: String, val createdAt: Long)

data class PaletteColor(val id: Int, val name: String, val argb: Int)

data class Pattern(
    val width: Int,
    val height: Int,
    val palette: List<PaletteColor>,
    val stitches: ByteArray,
    val completed: ByteArray,
)

class ProjectRepository(context: Context, databaseName: String = "projects.db") : AutoCloseable {
    private val database = ProjectsDatabase(context.applicationContext, databaseName)

    fun list(): List<Project> {
        return database.readableDatabase.query(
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
    }

    fun create(name: String): Project {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Project name must not be empty" }
        val project = Project(UUID.randomUUID().toString(), trimmedName, System.currentTimeMillis())
        val values = ContentValues().apply {
            put("id", project.id)
            put("name", project.name)
            put("created_at", project.createdAt)
        }
        val db = database.writableDatabase
        db.beginTransaction()
        try {
            db.insertOrThrow("projects", null, values)
            createSamplePattern(db, project.id)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return project
    }

    fun loadPattern(projectId: String): Pattern {
        val db = database.readableDatabase
        val palette = db.query(
            "palette", arrayOf("color_id", "name", "argb"), "project_id = ?",
            arrayOf(projectId), null, null, "color_id ASC",
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(PaletteColor(cursor.getInt(0), cursor.getString(1), cursor.getInt(2)))
                }
            }
        }
        return db.query(
            "patterns", arrayOf("width", "height", "stitches", "completed"),
            "project_id = ?", arrayOf(projectId), null, null, null,
        ).use { cursor ->
            if (!cursor.moveToFirst()) throw SQLiteException("Pattern not found")
            val width = cursor.getInt(0)
            val height = cursor.getInt(1)
            val stitches = cursor.getBlob(2)
            val completed = cursor.getBlob(3)
            val paletteIds = palette.map { it.id }.toSet()
            if (width <= 0 || height <= 0 || width.toLong() * height != stitches.size.toLong() ||
                stitches.size != completed.size || palette.isEmpty() ||
                stitches.any { stitch -> (stitch.toInt() and 0xff) !in paletteIds } ||
                completed.any { it != 0.toByte() && it != 1.toByte() }
            ) {
                throw SQLiteException("Invalid pattern data")
            }
            Pattern(width, height, palette, stitches, completed)
        }
    }

    fun setCompleted(projectId: String, index: Int, completed: Boolean) {
        val db = database.writableDatabase
        db.beginTransaction()
        try {
            val progress = db.query(
                "patterns", arrayOf("completed"), "project_id = ?", arrayOf(projectId),
                null, null, null,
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

    override fun close() {
        database.close()
    }
}

private class ProjectsDatabase(context: Context, name: String) :
    SQLiteOpenHelper(context, name, null, 2) {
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

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion != 1 || newVersion != 2) {
            throw SQLiteException("Unsupported project database upgrade: $oldVersion to $newVersion")
        }
        createPatternTables(db)
        db.query("projects", arrayOf("id"), null, null, null, null, null).use { cursor ->
            while (cursor.moveToNext()) createSamplePattern(db, cursor.getString(0))
        }
    }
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
            PRIMARY KEY (project_id, color_id)
        )""",
    )
}

private fun createSamplePattern(db: SQLiteDatabase, projectId: String) {
    val width = 24
    val height = 24
    val stitches = ByteArray(width * height) { index ->
        val x = index % width
        val y = index / width
        when {
            x in 7..16 && y in 7..16 -> 2
            x in 3..20 && y in 3..20 -> 1
            else -> 0
        }
    }
    db.insertOrThrow("patterns", null, ContentValues().apply {
        put("project_id", projectId)
        put("width", width)
        put("height", height)
        put("stitches", stitches)
        put("completed", ByteArray(stitches.size))
    })
    listOf(
        PaletteColor(0, "Cream", 0xfff4e8cf.toInt()),
        PaletteColor(1, "Teal", 0xff438b87.toInt()),
        PaletteColor(2, "Coral", 0xffcf6e5f.toInt()),
    ).forEach { color ->
        db.insertOrThrow("palette", null, ContentValues().apply {
            put("project_id", projectId)
            put("color_id", color.id)
            put("name", color.name)
            put("argb", color.argb)
        })
    }
}
