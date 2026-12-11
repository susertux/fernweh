import java.util.Properties

plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.reisecountdown"
    compileSdk = 37
    compileSdkMinor = 2
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "dev.susertux.fernweh"
        minSdk = 26
        targetSdk = 37
        // Fallback fuer lokale Builds. Produktiv setzt die Release-CI die Version aus dem
        // Git-Tag via -PreleaseVersionName/-PreleaseVersionCode (siehe .github/workflows/release.yml).
        versionCode = (project.findProperty("releaseVersionCode") as String?)?.toIntOrNull() ?: 11
        versionName = (project.findProperty("releaseVersionName") as String?) ?: "1.7"
    }

    // Signing nur mit lokaler keystore.properties (gitignored). Ohne sie (z. B. auf
    // F-Droid/IzzyOnDroid-Buildservern) wird unsigned gebaut — die signieren selbst.
    val keystorePropsFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties().also { p ->
        if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { p.load(it) }
    }
    val signingEnabled = keystoreProps.getProperty("storePassword") != null

    signingConfigs {
        create("release") {
            if (signingEnabled) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile", "keystore/fernweh-release.jks"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias", "fernweh")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            if (signingEnabled) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    lint {
        // local.properties ist maschinen-spezifisch und gitignored — der Escape-Check dort ist sinnlos.
        disable += "PropertyEscape"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-ktx:1.13.0")
    testImplementation("junit:junit:4.13.2")
    // Echte org.json-Implementierung fuer lokale Unit-Tests (android.jar-Stubs werfen sonst).
    testImplementation("org.json:json:20260814")
}
