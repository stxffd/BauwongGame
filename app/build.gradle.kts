import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val contentFile = "res/xml/game_content_structured.xml"

if (file("src/main/$contentFile").exists()) {
    throw GradleException(
        "app/src/main/$contentFile darf nicht mehr im Projekt liegen. " +
            "Die echten Spielinhalte gehören in den Ordner aus `gameContent.dir` (local.properties)."
    )
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use { stream -> localProperties.load(stream) }
}

// Relative Pfade gelten ab dem Projektordner.
val gameContentDir: File? = localProperties.getProperty("gameContent.dir")
    ?.let { path -> rootProject.file(path) }
    ?.takeIf { dir -> File(dir, contentFile).exists() }

val useExampleContent = gameContentDir == null

android {
    namespace = "de.stefandrexler.bauwonggame"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.stefandrexler.bauwonggame"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }

    // Die echten Spielinhalte sind nicht im Repository enthalten. Sie liegen in einem eigenen
    // Ordner außerhalb des Projekts, der in local.properties per `gameContent.dir` angegeben wird
    // (darin: res/xml/game_content_structured.xml). Fehlt er, werden die Beispielinhalte verwendet.
    sourceSets.getByName("main").res.srcDir(
        if (useExampleContent) "game-content-example/res" else File(gameContentDir!!, "res")
    )
}

// Release-Builds dürfen nie mit den Beispielinhalten gebaut werden.
tasks.matching { it.name.startsWith("pre") && it.name.endsWith("ReleaseBuild") }.configureEach {
    val exampleOnly = useExampleContent
    doFirst {
        if (exampleOnly) {
            throw GradleException(
                "Release-Build ohne echte Spielinhalte: `gameContent.dir` in local.properties " +
                    "fehlt oder der Ordner enthält keine res/xml/game_content_structured.xml."
            )
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    // Echte org.json-Implementierung für JVM-Tests (im android.jar sind nur Stubs)
    testImplementation(libs.json)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}