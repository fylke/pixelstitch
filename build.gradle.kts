plugins {
    id("com.android.application") version "8.10.1" apply false
    id("org.jetbrains.kotlin.android") version "2.1.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.20" apply false
    id("io.gitlab.arturbosch.detekt") version "1.23.8" apply false
    id("org.jlleitschuh.gradle.ktlint") version "12.2.0"
    id("org.jetbrains.kotlinx.kover") version "0.9.11" apply false
}

ktlint {
    version.set("1.5.0")
}

tasks.register<Exec>("loadMetroid") {
    group = "development"
    description = "Build the app and select Metroid.bmp on a running emulator."
    dependsOn(":app:assembleDebug")
    workingDir(rootDir)
    commandLine("bash", "scripts/load-metroid.sh")
}
