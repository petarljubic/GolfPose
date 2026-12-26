plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.example.golfpose"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.golfpose"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

val ktlint = configurations.create("ktlint")

val kotlinFiles = arrayOf("*.kts", "app/*.kts", "app/src/**/*.kt")

val ktlintCheck = tasks.register<JavaExec>("ktlintCheck") {
    description = "Checks the Kotlin code style."
    val report = layout.buildDirectory.file("reports/ktlint.txt")
    val checked = files(fileTree(rootDir) { include(*kotlinFiles) }, rootProject.file(".editorconfig"))
    inputs.files(checked).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(report)
    runKtlint("--reporter=plain", "--reporter=plain,output=${report.get().asFile}")
}

tasks.register<JavaExec>("ktlintFormat") {
    description = "Fixes the Kotlin code style where possible."
    runKtlint("--format")
}

fun JavaExec.runKtlint(vararg options: String) {
    group = "verification"
    classpath = ktlint
    mainClass = "io.github.ktlint.core.Main"
    workingDir = rootDir
    args(*options, *kotlinFiles)
}

tasks.named("check") { dependsOn(ktlintCheck) }

// ArchitectureTest reads the source files, so an old result is only valid while they stay the same.
tasks.withType<Test>().configureEach {
    inputs.dir("src/main/java").withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    "ktlint"(libs.ktlint.cli)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mediapipe.tasks.vision)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.junit)
    testImplementation(libs.konsist)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
