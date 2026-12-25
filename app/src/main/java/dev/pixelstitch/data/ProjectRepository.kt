package dev.pixelstitch.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import java.util.UUID

data class Project(val id: String, val name: String, val createdAt: Long)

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
        database.writableDatabase.insertOrThrow("projects", null, values)
        return project
    }

    override fun close() {
        database.close()
    }
}

private class ProjectsDatabase(context: Context, name: String) :
    SQLiteOpenHelper(context, name, null, 1) {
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
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        throw SQLiteException("Unsupported project database upgrade: $oldVersion to $newVersion")
    }
}
