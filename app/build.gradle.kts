plugins {
    alias(libs.plugins.android)
    alias(libs.plugins.compose)
    alias(libs.plugins.serialization)
    alias(libs.plugins.ksp)
}
android {
    namespace = "dev.folio"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "dev.folio"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "0.2.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    implementation(platform(libs.bom))
    implementation(libs.material)
    implementation(libs.preview)
    debugImplementation(libs.tooling)
    implementation(libs.activity)
    implementation(libs.vm)
    implementation(libs.coroutines)
    implementation(libs.json)
    implementation(libs.room)
    ksp(libs.compiler)
    testImplementation(libs.junit)
    androidTestImplementation(libs.runner)
    androidTestImplementation(libs.ext)
    androidTestImplementation(platform(libs.bom))
    androidTestImplementation(libs.uitest)
}




