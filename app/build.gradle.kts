import java.util.Properties

plugins {
    id("com.android.application")
}

// Versions-Literale als Fallback für lokale Builds und den F-Droid-Buildserver (dort ohne
// -P-Properties). Werden vor jedem Release-Tag v* per scripts/set_release_version.sh gesetzt
// und committed — F-Droid liest sie per Regex aus dieser Datei (UpdateCheckData in
// docs/store/fdroid/dev.susertux.fernweh.yml), daher eigene Variablen mit stabilen Namen.
val releaseVersionCodeFallback = 35   // letzter stabiler Stand: Tag v2.0.2
val releaseVersionNameFallback = "2.0.2"

android {
    namespace = "dev.susertux.fernweh"
    compileSdk = 37
    compileSdkMinor = 2
    buildToolsVersion = "37.0.0"

    // AGP bettet Dependency-Metadaten in den APK-Signing-Block ein — F-Droids
    // Scanner meldet das als "Found Dependency metadata" (check apk, minor). Deaktivieren.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    defaultConfig {
        applicationId = "dev.susertux.fernweh"
        minSdk = 26
        targetSdk = 37
        // Produktiv setzt die Release-CI die Version aus dem Git-Tag via
        // -PreleaseVersionName/-PreleaseVersionCode (siehe .github/workflows/release.yml) —
        // identisch zu den Literalen oben. Fallback: lokale Builds + F-Droid-Buildserver.
        versionCode = (project.findProperty("releaseVersionCode") as String?)?.toIntOrNull() ?: releaseVersionCodeFallback
        versionName = (project.findProperty("releaseVersionName") as String?) ?: releaseVersionNameFallback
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

    testOptions {
        unitTests.isIncludeAndroidResources = true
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
    constraints {
        // AGP stellt das Lint-Tool in einer eigenen Konfiguration bereit.
        add("androidLintTool", "com.google.guava:guava:33.8.0-jre")
        add("androidLintTool", "org.apache.commons:commons-lang3:3.22.0")
        add("androidLintTool", "org.apache.httpcomponents:httpclient:4.5.14")
        add("androidLintTool", "org.bouncycastle:bcpkix-jdk18on:1.87")
        add("androidLintTool", "org.bouncycastle:bcprov-jdk18on:1.87")
    }
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.activity:activity-ktx:1.13.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    // Echte org.json-Implementierung fuer lokale Unit-Tests (android.jar-Stubs werfen sonst).
    testImplementation("org.json:json:20261213")
}
