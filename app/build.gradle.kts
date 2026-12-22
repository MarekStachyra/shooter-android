import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Podpis wydania: keystore.properties (poza repozytorium, w .gitignore)
val signing = Properties().apply { rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }

android {
    namespace = "pl.shooter.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "pl.shooter.app"
        minSdk = 28
        targetSdk = 35
        versionCode = (project.property("APP_VERSION_CODE") as String).toInt()
        versionName = project.property("APP_VERSION_NAME") as String
        // Adres serwera gry i klient Cognito (publiczne identyfikatory, nie sekrety); nadpisz: -PWS_URL=... itd.
        manifestPlaceholders["appAuthRedirectScheme"] = "pl.shooter.app"
        ndk { abiFilters += "arm64-v8a" } // MediaPipe ma duże biblioteki natywne; telefony są arm64
        buildConfigField("String", "WS_URL", "\"${project.property("WS_URL")}\"")
        buildConfigField("String", "COGNITO_DOMAIN", "\"${project.property("COGNITO_DOMAIN")}\"")
        buildConfigField("String", "COGNITO_CLIENT_ID", "\"${project.property("COGNITO_CLIENT_ID")}\"")
    }

    signingConfigs {
        if (signing.containsKey("storeFile")) {
            create("release") {
                storeFile = file(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    androidResources { noCompress += "tflite" }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.okhttp)
    implementation(libs.appauth)
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)
    implementation(libs.mediapipe.vision)
    testImplementation(libs.junit)
    testImplementation(libs.json)
}

// Model detekcji nie jest w gicie: bez niego build kończy się jasnym błędem (pobierz: scripts/fetch_model.sh)
val checkModel by tasks.registering {
    val model = file("src/main/assets/efficientdet_lite0.tflite")
    doLast { if (!model.exists()) throw GradleException("Brak modelu detekcji. Uruchom: scripts/fetch_model.sh") }
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(checkModel) }
