package dev.pixelstitch.e2e

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import dev.pixelstitch.MainActivity
import org.junit.Rule
import org.junit.Test

class ProjectWorkspaceTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun progressUndoRedoAndReopen() {
        val name = "Test ${System.nanoTime()}"
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Create from image") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Create from image").performClick()
        compose.onNodeWithText("Create a blank pattern instead").performClick()
        compose.onNodeWithText("Project name").performTextInput(name)
        compose.onNodeWithText("Create").performClick()
        waitForText("0 of 576 stitches completed")
        compose
            .onNodeWithContentDescription(
                "Pattern grid. Use the controls below to select a stitch.",
            ).performTouchInput { click(Offset(width / 2f, height / 2f)) }
        waitForText("1 of 576 stitches completed")
        waitForEnabled("Undo")
        compose.onNodeWithText("Undo").performClick()
        waitForText("0 of 576 stitches completed")
        waitForEnabled("Redo")
        compose.onNodeWithText("Redo").performClick()
        waitForText("1 of 576 stitches completed")
        waitForEnabled("Back")
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText(name).performClick()
        waitForText("1 of 576 stitches completed")
    }

    @Test
    fun blankPatternValidatesDimensionsAndReopens() {
        val name = "Blank ${System.nanoTime()}"
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Create from image") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Create from image").performClick()
        compose.onNodeWithText("Create a blank pattern instead").performClick()
        compose.onNodeWithText("Project name").performTextInput(name)
        compose.onNodeWithText("Width").performTextClearance()
        compose.onNodeWithText("Width").performTextInput("0")
        compose.onNodeWithText("Create").performClick()
        waitForText("Enter width and height between 1 and 1,024 stitches.")
        compose.onNodeWithText("Width").performTextClearance()
        compose.onNodeWithText("Width").performTextInput("3")
        compose.onNodeWithText("Height").performTextClearance()
        compose.onNodeWithText("Height").performTextInput("2")
        compose.onNodeWithText("Create").performClick()
        waitForText("0 of 6 stitches completed")
        waitForEnabled("Back")
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText(name).performClick()
        waitForText("0 of 6 stitches completed")
    }

    @Test
    fun imageImportIsPrimaryAndBlankCreationIsSecondary() {
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Create from image") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Create from image").performClick()
        compose.onNodeWithText("Select image").assertExists()
        compose.onNodeWithText("Create a blank pattern instead").assertExists()
    }

    private fun waitForText(text: String) {
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitForEnabled(text: String) {
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText(text) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
