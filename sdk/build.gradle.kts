// Библиотека привязки игры к магазину Alata. Чистая Java без зависимостей —
// подключается к любому движку (Android Studio, Unity, Godot, Ren'Py) как обычный AAR.
plugins {
    alias(libs.plugins.android.library)
    `maven-publish`
}

android {
    namespace = "cc.skysparkle.alata.sdk"
    compileSdk = 36
    defaultConfig {
        minSdk = 21
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    publishing { singleVariant("release") { withSourcesJar() } }
}

// JitPack: implementation("com.github.kalarina-bit.nocturna-android:sdk:<тег>")
afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                groupId = "cc.skysparkle.alata"
                artifactId = "sdk"
                version = "1.0.0"
            }
        }
    }
}
