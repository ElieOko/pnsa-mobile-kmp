import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

android {
    namespace = "app.partners.pnsa"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "app.partners.reperejeunes"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 4
        versionName = "1.2"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        release {
            isShrinkResources = true
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

//tasks.register("verifyNativeSymbols") {
//    dependsOn("bundleRelease")
//
//    doLast {
//        val symbolsDir = layout.buildDirectory
//            .dir("outputs/native-debug-symbols/release")
//            .get()
//            .asFile
//
//        val zipFile = symbolsDir.resolve("native-debug-symbols.zip")
//
//        if (zipFile.exists()) {
//            println("SUCCESS: Native symbols ZIP found: $zipFile")
//        } else {
//            println("WARNING: Native symbols ZIP not found.")
//            println("Directory checked: $symbolsDir")
//        }
//    }
//}