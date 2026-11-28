import com.android.build.gradle.internal.cxx.configure.gradleLocalProperties

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(21)
}

android {
    namespace = "com.tosunyan.foodrecipes.network"
    compileSdk = 37

    defaultConfig {
        minSdk = 26

        val properties = gradleLocalProperties(rootDir, providers)

        fun getProperty(key: String): String {
            return System.getenv(key) ?: properties.getProperty(key) ?: ""
        }

        buildConfigField(
            type = "String",
            name = "MealApiUrl",
            value = getProperty("MEAL_API_URL"),
        )
        buildConfigField(
            type = "String",
            name = "MealApiKey",
            value = getProperty("MEAL_API_KEY"),
        )
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.di)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)

    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    testImplementation(libs.kotlin.test.junit)
}
