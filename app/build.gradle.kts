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
        versionCode = providers.gradleProperty("releaseVersionCode").map { it.toInt() }.orElse(1).get()
        versionName = providers.gradleProperty("releaseVersionName").orElse("0.1").get()
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
