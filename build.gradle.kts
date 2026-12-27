buildscript {
    repositories {
        google()
    }
    dependencies {
        // Override AGP's older bundled R8/D8 so Kotlin 2.4 metadata and large Compose
        // screens dex cleanly without warnings or register-allocation bugs.
        classpath("com.android.tools:r8:8.13.23")
    }
}

plugins {
    id("com.android.application") version "8.10.1" apply false
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.4.21" apply false
}
