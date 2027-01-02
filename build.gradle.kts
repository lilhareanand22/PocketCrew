// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

tasks.register("verifyAllStart") {
    description = "Prints the verifyAll banner."
    doLast {
        println("=== verifyAll: formatting, static analysis, compile, unit tests, Android Lint ===")
    }
}

tasks.register("verifyAll") {
    group = "verification"
    description = "Runs every check. The stage order is set in app/build.gradle.kts."
    dependsOn(
        ":verifyAllStart",
        ":app:ktlintCheck",
        ":app:detekt",
        ":app:assembleDebug",
        ":app:testDebugUnitTest",
        ":app:lintDebug",
    )
    doLast {
        println("=== verifyAll passed ===")
    }
}
