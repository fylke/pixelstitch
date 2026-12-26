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
}
