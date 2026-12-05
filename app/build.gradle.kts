import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val tgApiId: String = localProps.getProperty("TG_API_ID") ?: System.getenv("TG_API_ID") ?: "0"
val tgApiHash: String = localProps.getProperty("TG_API_HASH") ?: System.getenv("TG_API_HASH") ?: ""

android {
    namespace = "com.irisgram"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.irisgram"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"

        buildConfigField("int", "TG_API_ID", tgApiId)
        buildConfigField("String", "TG_API_HASH", "\"$tgApiHash\"")

        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    // Постоянный ключ подписи: обновления APK ставятся поверх без удаления приложения.
    // Ключ лежит в репозитории — держите репозиторий приватным.
    signingConfigs {
        create("iris") {
            storeFile = file("iris-release.jks")
            storePassword = "irisgram123"
            keyAlias = "iris"
            keyPassword = "irisgram123"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("iris")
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

    composeOptions {
        kotlinCompilerExtensionVersion = libs.versions.composeCompiler.get()
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.vm)
    implementation(libs.lifecycle.runtime)
    implementation(libs.coroutines)
    implementation(libs.coil)
    implementation(libs.lottie)
    implementation(libs.tdlib)
}
