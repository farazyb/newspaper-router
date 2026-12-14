import java.util.Base64

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kover)
    alias(libs.plugins.detekt)
}

val apiBaseUrl = providers.gradleProperty("apiBaseUrl")
val releaseKeystore = layout.buildDirectory.file("signing/release.jks")
val signingSecrets =
    listOf("ANDROID_KEYSTORE_BASE64", "ANDROID_KEYSTORE_PASSWORD", "ANDROID_KEY_ALIAS", "ANDROID_KEY_PASSWORD")
        .associateWith { providers.environmentVariable(it) }

android {
    namespace = "nl.newspaperrouter.driver"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "nl.newspaperrouter.driver"
        minSdk = 31
        targetSdk = 37
        versionCode = providers.environmentVariable("GITHUB_RUN_NUMBER").map { it.toInt() }.getOrElse(1)
        versionName = providers.environmentVariable("GITHUB_SHA").map { it.take(7) }.getOrElse("0.1.0")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["adminPassword"] =
            providers.environmentVariable("DEVICE_TEST_ADMIN_PASSWORD").getOrElse("")
    }

    signingConfigs {
        create("release") {
            storeFile = releaseKeystore.get().asFile
            storePassword = signingSecrets.getValue("ANDROID_KEYSTORE_PASSWORD").orNull
            keyAlias = signingSecrets.getValue("ANDROID_KEY_ALIAS").orNull
            keyPassword = signingSecrets.getValue("ANDROID_KEY_PASSWORD").orNull
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"http://localhost:8000\"")
        }
        release {
            buildConfigField("String", "API_BASE_URL", "\"${apiBaseUrl.getOrElse("")}\"")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    lint {
        warningsAsErrors = true
        disable += "NewerVersionAvailable"
    }
}

val checkReleaseInputs by tasks.registering {
    val url = apiBaseUrl
    val secrets = signingSecrets
    doLast {
        val missing = (secrets + ("apiBaseUrl" to url)).filterValues { it.orNull.isNullOrBlank() }.keys
        check(missing.isEmpty()) { "A release build needs ${missing.joinToString()}." }
        check(url.get().startsWith("https://")) { "apiBaseUrl must start with https://." }
    }
}

val writeReleaseKeystore by tasks.registering {
    dependsOn(checkReleaseInputs)
    val encoded = signingSecrets.getValue("ANDROID_KEYSTORE_BASE64")
    val keystore = releaseKeystore
    doLast {
        keystore.get().asFile.apply { parentFile.mkdirs() }.writeBytes(Base64.getMimeDecoder().decode(encoded.get()))
    }
}

tasks.named { it == "preReleaseBuild" }.configureEach { dependsOn(writeReleaseKeystore) }

detekt {
    source.setFrom("src", "build.gradle.kts", rootProject.files("build.gradle.kts", "settings.gradle.kts"))
    buildUponDefaultConfig = true
}

kover {
    reports {
        verify {
            rule {
                minBound(80)
            }
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.robolectric)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)

    detektPlugins(libs.detekt.rules.ktlint.wrapper)
}
