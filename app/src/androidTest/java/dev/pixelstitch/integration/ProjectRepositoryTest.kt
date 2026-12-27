package dev.pixelstitch.integration

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.pixelstitch.data.Project
import dev.pixelstitch.data.ProjectRepository
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databaseName = "test-${UUID.randomUUID()}.db"

    @After
    fun cleanUp() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun projectsPersistAcrossRepositoryInstances() {
        val first: Project
        val second: Project
        ProjectRepository(context, databaseName).use { repository ->
            assertTrue(repository.list().isEmpty())
            first = repository.create("  First pattern  ")
            second = repository.create("Second pattern")
        }

        assertEquals("First pattern", first.name)
        assertNotEquals(first.id, second.id)
        ProjectRepository(context, databaseName).use { repository ->
            assertEquals(listOf(second, first), repository.list())
        }
    }

    @Test
    fun blankNamesAreRejectedWithoutSaving() {
        ProjectRepository(context, databaseName).use { repository ->
            try {
                repository.create("  \n ")
                throw AssertionError("Expected an invalid project name to be rejected")
            } catch (_: IllegalArgumentException) {
                assertTrue(repository.list().isEmpty())
            }
        }
    }

    @Test
    fun progressAndPalettePersistAcrossRepositoryInstances() {
        val project = ProjectRepository(context, databaseName).use { repository ->
            val created = repository.create("Pattern")
            val pattern = repository.loadPattern(created.id)
            assertEquals(24, pattern.width)
            assertEquals(24, pattern.height)
            assertEquals(3, pattern.palette.size)
            assertEquals(0, pattern.completed[25].toInt())
            repository.setCompleted(created.id, 25, true)
            created
        }
        ProjectRepository(context, databaseName).use { repository ->
            val pattern = repository.loadPattern(project.id)
            assertEquals(1, pattern.completed[25].toInt())
            assertEquals(0, pattern.completed[26].toInt())
            repository.setCompleted(project.id, 25, false)
        }
        ProjectRepository(context, databaseName).use { repository ->
            assertEquals(0, repository.loadPattern(project.id).completed[25].toInt())
        }
    }

    @Test
    fun migratesExistingProjectsWithoutLosingMetadata() {
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE projects (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, created_at INTEGER NOT NULL)")
            db.execSQL("INSERT INTO projects VALUES ('old-id', 'Existing project', 123)")
            db.version = 1
        }
        ProjectRepository(context, databaseName).use { repository ->
            assertEquals(listOf(Project("old-id", "Existing project", 123)), repository.list())
            val pattern = repository.loadPattern("old-id")
            assertEquals(24 * 24, pattern.stitches.size)
            assertArrayEquals(ByteArray(24 * 24), pattern.completed)
        }
    }

    @Test
    fun migratesPaletteSymbolsWithoutLosingPatternData() {
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE projects (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, created_at INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE patterns (project_id TEXT NOT NULL PRIMARY KEY REFERENCES projects(id) ON DELETE CASCADE, width INTEGER NOT NULL, height INTEGER NOT NULL, stitches BLOB NOT NULL, completed BLOB NOT NULL)")
            db.execSQL("CREATE TABLE palette (project_id TEXT NOT NULL REFERENCES projects(id) ON DELETE CASCADE, color_id INTEGER NOT NULL, name TEXT NOT NULL, argb INTEGER NOT NULL, PRIMARY KEY (project_id, color_id))")
            db.execSQL("INSERT INTO projects VALUES ('symbol-id', 'Symbol project', 456)")
            db.execSQL("INSERT INTO patterns VALUES ('symbol-id', 1, 1, X'01', X'00')")
            db.execSQL("INSERT INTO palette VALUES ('symbol-id', 1, 'Teal', -12345678)")
            db.version = 2
        }
        ProjectRepository(context, databaseName).use { repository ->
            val pattern = repository.loadPattern("symbol-id")
            assertEquals(1, pattern.width)
            assertEquals('B', pattern.palette.single().symbol)
            assertEquals(1, pattern.stitches[0].toInt() and 0xff)
        }
    }

    @Test
    fun invalidProgressUpdateDoesNotChangeStoredProgress() {
        ProjectRepository(context, databaseName).use { repository ->
            val project = repository.create("Pattern")
            repository.setCompleted(project.id, 0, true)
            try {
                repository.setCompleted(project.id, 24 * 24, true)
                throw AssertionError("Expected an invalid stitch to be rejected")
            } catch (_: IllegalArgumentException) {
                val progress = repository.loadPattern(project.id).completed
                assertEquals(1, progress[0].toInt())
                assertFalse(progress.drop(1).any { it != 0.toByte() })
            }
        }
    }

    @Test
    fun stitchEditsAndPaletteChangesPersistAcrossRepositoryInstances() {
        val project = ProjectRepository(context, databaseName).use { repository ->
            val created = repository.create("Editable")
            repository.setStitches(created.id, mapOf(0 to 2, 1 to 2))
            val palette = repository.loadPattern(created.id).palette
            repository.replacePalette(
                created.id,
                palette.map { if (it.id == 2) it.copy(name = "Warm coral", symbol = 'R') else it },
            )
            created
        }
        ProjectRepository(context, databaseName).use { repository ->
            val pattern = repository.loadPattern(project.id)
            assertEquals(2, pattern.stitches[0].toInt() and 0xff)
            assertEquals(2, pattern.stitches[1].toInt() and 0xff)
            val coral = pattern.palette.single { it.id == 2 }
            assertEquals("Warm coral", coral.name)
            assertEquals('R', coral.symbol)
        }
    }

    @Test
    fun removingPaletteColorRemapsItsStitches() {
        ProjectRepository(context, databaseName).use { repository ->
            val project = repository.create("Palette removal")
            repository.setStitches(project.id, mapOf(0 to 2, 1 to 2))
            val pattern = repository.loadPattern(project.id)
            val replacement = pattern.palette.first { it.id != 2 }.id
            repository.replacePalette(
                project.id,
                pattern.palette.filter { it.id != 2 },
                mapOf(2 to replacement),
            )
            val updated = repository.loadPattern(project.id)
            assertEquals(replacement, updated.stitches[0].toInt() and 0xff)
            assertEquals(replacement, updated.stitches[1].toInt() and 0xff)
        }
    }
}
