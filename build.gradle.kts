plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.novadesk.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.novadesk.launcher"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0-Ultimate"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.documentfile)

    implementation(project(":core-model"))
    implementation(project(":core-data"))
    implementation(project(":core-ui"))
    implementation(project(":windowmanager"))
    implementation(project(":desktop"))
    implementation(project(":taskbar"))
    implementation(project(":startmenu"))
    implementation(project(":explorer"))
    implementation(project(":applications"))
    implementation(project(":browser"))
    implementation(project(":store"))
    implementation(project(":settings"))
    implementation(project(":security"))
    implementation(project(":users"))
    implementation(project(":workspaces"))
    implementation(project(":remote-windows"))
    implementation(project(":updates"))
}
