plugins {
    id("com.android.application") version "8.7.3"
    id("org.jetbrains.kotlin.android") version "2.0.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
}

// ---- Flat-folder layout -------------------------------------------------
// Every file lives next to this script. These tasks sort them into the
// folders Android expects (in build/stage) every time you build:
//   *.kt                      -> main sources  (names ending Test.kt / TestSupport.kt -> unit tests)
//   <resfolder>__<name>.xml   -> res/<resfolder>/<name>.xml   (e.g. values__strings.xml)
val stageMain = tasks.register<Sync>("stageMainSources") {
    from(layout.projectDirectory) { include("*.kt"); exclude("*Test.kt", "TestSupport.kt") }
    into(layout.buildDirectory.dir("stage/main"))
}
val stageTest = tasks.register<Sync>("stageTestSources") {
    from(layout.projectDirectory) { include("*Test.kt", "TestSupport.kt") }
    into(layout.buildDirectory.dir("stage/test"))
}
val stageRes = tasks.register<Sync>("stageResources") {
    from(layout.projectDirectory) { include("*__*.xml") }
    into(layout.buildDirectory.dir("stage/res"))
    eachFile {
        val parts = name.split("__", limit = 2)
        relativePath = RelativePath(true, parts[0], parts[1])
    }
    includeEmptyDirs = false
}

android {
    namespace = "com.roohu.ludonight"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.roohu.ludonight"   // change if you must keep an existing ID
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    sourceSets {
        getByName("main") {
            manifest.srcFile("AndroidManifest.xml")
            java.srcDir(stageMain.map { it.destinationDir })
            res.srcDir(stageRes.map { it.destinationDir })
        }
        getByName("test") {
            java.srcDir(stageTest.map { it.destinationDir })
        }
    }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(stageMain, stageTest, stageRes) }

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    testImplementation("junit:junit:4.13.2")
}
