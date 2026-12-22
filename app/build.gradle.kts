plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "pk.lrc.ems"
    compileSdk = 35

    defaultConfig {
        applicationId = "pk.lrc.ems"
        minSdk = 26
        targetSdk = 35
        // Every GitHub build gets a higher number, so the app can tell that a newer version exists.
        val run = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionCode = run
        versionName = "1.$run"
        // Portal address. Change here if the site moves.
        buildConfigField("String", "BASE_URL", "\"https://ems.lrcpk.com/\"")
        // Careers portal (job openings shown in the app)
        buildConfigField("String", "CAREERS_URL", "\"https://careers.lrcpk.com/\"")
    }

    // One fixed signing key for every build (from GitHub secrets), so a new APK installs over the old one.
    val keystorePath: String? = System.getenv("EMS_KEYSTORE_FILE")
    signingConfigs {
        create("lrc") {
            if (keystorePath != null) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("EMS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("EMS_KEY_ALIAS") ?: "lrcems"
                keyPassword = System.getenv("EMS_KEY_PASSWORD") ?: System.getenv("EMS_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (keystorePath != null) signingConfig = signingConfigs.getByName("lrc")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.06.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.exifinterface:exifinterface:1.4.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
}
