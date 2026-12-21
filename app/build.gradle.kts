plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.fytcan.radio"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.fytcan.radio"
        minSdk = 26          // FYT UIS7862 chạy Android 10; vẫn cài được trên máy Android 8+
        targetSdk = 34
        // CI truyền -PciBuild=<số lần chạy> để versionCode luôn tăng (cần cho tự cập nhật).
        val ciBuild = (project.findProperty("ciBuild") as String?)?.toIntOrNull()
        versionCode = if (ciBuild != null) 1000 + ciBuild else 1
        versionName = "1.0.0" + (ciBuild?.let { "-b$it" } ?: "")
        buildConfigField("String", "UPDATE_BASE",
            "\"https://github.com/hungpqz/fyt-radio/releases/download/latest/\"")
    }

    // Khóa ký cố định trong repo (không phải bí mật): APK build ở đâu cũng cùng chữ ký,
    // nên cập nhật đè lên được mà không mất kênh yêu thích.
    signingConfigs {
        create("radio") {
            storeFile = file("radio.keystore")
            storePassword = "android"
            keyAlias = "radio"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("radio")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("radio")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Không chạy lint khi build bản phát hành (CI chỉ cần APK).
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core"))

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.session)
}
