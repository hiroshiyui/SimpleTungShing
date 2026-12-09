plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "org.ghostsinthelab.app.simpletungshing"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "org.ghostsinthelab.app.simpletungshing"
        minSdk = 26
        targetSdk = 37
        versionCode = 10
        versionName = "1.5.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                keepRules {
                    files.add(file("proguard-rules.pro"))
                }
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
    androidResources {
        generateLocaleConfig = true
    }
    // Keep every language in the base APK of an app bundle: the in-app language picker and
    // the widget's WidgetLocale switch locales at runtime, which a language split would leave
    // without the strings for any language but the device's.
    bundle {
        language {
            enableSplit = false
        }
    }
    // F-Droid rejects the Google Play "Dependency metadata" signing block, so leave it out.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

// APKs come out as simpletungshing_v<versionName>-<buildType>.apk, the names used for releases.
base {
    archivesName = "simpletungshing_v${android.defaultConfig.versionName}"
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.datastore.preferences)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}