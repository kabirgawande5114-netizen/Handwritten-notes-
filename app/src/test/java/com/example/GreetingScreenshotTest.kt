package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.model.DrawingStroke
import com.example.data.model.DrawingTool
import com.example.data.model.NoteCanvasData
import com.example.data.model.PaperStyle
import com.example.ui.home.NoteThumbnailCanvas
import com.example.ui.theme.HandwrittenNotesTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun notes_thumbnail_screenshot() {
    composeTestRule.setContent {
      HandwrittenNotesTheme {
        NoteThumbnailCanvas(
          canvasData = NoteCanvasData(
            strokes = listOf(
              DrawingStroke(
                id = "1",
                points = emptyList(),
                colorHex = 0xFF4F46E5,
                strokeWidth = 6f,
                tool = DrawingTool.PEN
              )
            )
          ),
          paperStyleStr = "RULED"
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
