// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

subprojects {
    configurations.configureEach {
        resolutionStrategy {
            // Última versión publicada en Maven Central (no existe 1.14.x de com.squareup:javapoet).
            force("com.squareup:javapoet:1.13.0")
        }
    }
}