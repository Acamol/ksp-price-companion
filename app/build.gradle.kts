plugins {
    id("com.android.application")
}

android {
    namespace = "il.co.pricedrop.companion"
    compileSdk = 35

    defaultConfig {
        applicationId = "il.co.pricedrop.companion"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    sourceSets.getByName("main").assets.directories.add("../fastlane/metadata/android/en-US")
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
