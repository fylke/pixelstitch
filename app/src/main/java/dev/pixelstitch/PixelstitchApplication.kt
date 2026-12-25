package dev.pixelstitch

import android.app.Application
import dev.pixelstitch.data.ProjectRepository

class PixelstitchApplication : Application() {
    val projects: ProjectRepository by lazy { ProjectRepository(this) }
}
