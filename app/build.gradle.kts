import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Firma della release: in CI dalle variabili d'ambiente (secret del repository),
// in locale da keystore.properties (fuori da git). Senza nessuna delle due la
// release resta non firmata e si costruisce solo la debug.
val keystoreProps = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun signingValue(env: String, prop: String): String? =
    System.getenv(env)?.takeIf { it.isNotBlank() } ?: keystoreProps.getProperty(prop)

android {
    namespace = "com.darkglassd3v.tabreader"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.darkglassd3v.tabreader"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        create("release") {
            signingValue("TABREADER_KEYSTORE", "storeFile")?.let { storeFile = rootProject.file(it) }
            storePassword = signingValue("TABREADER_STORE_PASSWORD", "storePassword")
            keyAlias = signingValue("TABREADER_KEY_ALIAS", "keyAlias")
            keyPassword = signingValue("TABREADER_KEY_PASSWORD", "keyPassword")
        }
    }

    buildTypes {
        release {
            // shortcut: niente R8 finché non c'è una prova di avvio dell'APK minificato su un
            // dispositivo (TODO), per non rischiare serializer tolti a runtime; costa ~7 MB.
            isMinifyEnabled = false
            val release = signingConfigs.getByName("release")
            if (release.storeFile?.exists() == true) signingConfig = release
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Robolectric: le prove dell'interfaccia girano sulla JVM, senza telefono né emulatore
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.04.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
