package dev.pixelstitch.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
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
}
