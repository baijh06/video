import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    androidTarget()

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.activity.compose)
            implementation(compose.materialIconsExtended)
            implementation(libs.androidx.appcompat)
            implementation("com.google.android.material:material:1.12.0")
            implementation("androidx.compose.material3:material3:1.3.1")
            implementation("androidx.constraintlayout:constraintlayout:2.2.1")
            implementation("androidx.navigation:navigation-fragment-ktx:2.9.0")
            implementation("androidx.navigation:navigation-ui-ktx:2.9.0")
            implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.2")
            implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.2")
            implementation("io.coil-kt:coil-compose:2.7.0")
            implementation("io.coil-kt:coil-video:2.7.0")
            implementation("com.google.accompanist:accompanist-permissions:0.36.0")
            implementation(libs.datastore.preferences)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(projects.shared)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

android {
    namespace = "com.example.musicplayer"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.example.musicplayer"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    debugImplementation(libs.compose.uiTooling)
}

