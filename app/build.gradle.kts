plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.iamhk.bit"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.iamhk.bit"
        minSdk = 26
        targetSdk = 34
        // CI passes -PbitBuild=<run number>; it matches the release tag v1.0.<run number>.
        val build = (project.findProperty("bitBuild") as String?)?.toIntOrNull() ?: 1
        versionCode = build
        versionName = "1.0.$build"
    }

    signingConfigs {
        create("bit") {
            val f = System.getenv("BIT_KEYSTORE_FILE")
            if (f != null) {
                storeFile = file(f)
                storePassword = System.getenv("BIT_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("BIT_KEY_ALIAS")
                keyPassword = System.getenv("BIT_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Fixed key (from CI secrets) keeps the signature identical across builds, so updates install over old versions.
            signingConfig = if (System.getenv("BIT_KEYSTORE_FILE") != null) signingConfigs.getByName("bit") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
}
