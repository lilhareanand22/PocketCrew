import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

// The OpenAI key stays in local.properties, which Git ignores. It is empty when not set.
val openAiKey: String =
    Properties()
        .apply {
            val file = rootProject.layout.projectDirectory.file("local.properties")
            load(
                providers
                    .fileContents(file)
                    .asText
                    .getOrElse("")
                    .reader(),
            )
        }.getProperty("OPENAI_API_KEY", "")
        .trim()
        .removeSurrounding("\"")

// Each developer adds their own Firebase file, so the app must also build without it.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.example.pocketcrew"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.pocketcrew"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // Debug only: anyone who has an app can read a key that is packed inside it.
            buildConfigField("String", "OPENAI_API_KEY", "\"$openAiKey\"")
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    // Several ADK and Firebase libraries ship these files, which would clash in the APK.
    packaging {
        resources {
            merges += "**/META-INF/INDEX.LIST"
            merges += "**/META-INF/DEPENDENCIES"
        }
    }
    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
        htmlReport = true
        xmlReport = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

ktlint {
    version.set(libs.versions.ktlint)
}

detekt {
    // By default, detekt skips the debug, release and androidTest source sets.
    source.setFrom("src")
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    ksp(libs.hilt.compiler)

    implementation(libs.adk.core)
    implementation(libs.adk.firebase)
    implementation(libs.adk.litertlm)
    implementation(libs.adk.mlkit)
    debugImplementation(libs.adk.openai)
    ksp(libs.adk.processor)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.ai)
    debugImplementation(libs.firebase.appcheck.debug)
    releaseImplementation(libs.firebase.appcheck.playintegrity)
    implementation(libs.litertlm.android)
    implementation(libs.mlkit.genai.common)
    implementation(libs.mlkit.genai.prompt)

    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    // Compose ui-test brings in 3.5.0, which crashes on SDK 37.
    testImplementation(libs.androidx.espresso.core)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// Stage order for verifyAll. mustRunAfter, not dependsOn, so each stage can still run alone.
tasks.configureEach {
    when {
        name == "ktlintCheck" -> mustRunAfter(":verifyAllStart")
        name == "detekt" -> mustRunAfter("ktlintCheck")
        name == "preBuild" || name == "assembleDebug" -> mustRunAfter("detekt")
        name == "testDebugUnitTest" -> mustRunAfter("assembleDebug")
        name.startsWith("lint") -> mustRunAfter("testDebugUnitTest")
    }
}
