plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val nasaApiKey = providers.gradleProperty("NASA_API_KEY").orElse("DEMO_KEY")

android {
    namespace = "com.ttulya.apod"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.ttulya.apod"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
        buildConfigField("String", "NASA_API_KEY", "\"${nasaApiKey.get()}\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.squareup.retrofit2:retrofit:3.0.0")
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")

    testImplementation("junit:junit:4.13.2")
}

// A direct JUnit entry point for Windows installations where the Gradle test
// worker cannot read its classpath argument file.
tasks.register<JavaExec>("verifyApodTests") {
    group = "verification"
    description = "Runs APOD network-layer tests through JUnitCore."
    dependsOn(
        "compileDebugUnitTestKotlin",
        "processDebugUnitTestJavaRes",
        "bundleDebugClassesToRuntimeJar",
        "processDebugJavaRes"
    )
    mainClass.set("org.junit.runner.JUnitCore")
    args("com.ttulya.apod.remote.RetrofitApodRemoteSourceTest")
    doFirst { classpath = tasks.named<Test>("testDebugUnitTest").get().classpath }
}

tasks.register<JavaExec>("verifyWidgetTests") {
    group = "verification"
    description = "Runs widget date tests through JUnitCore on Windows."
    dependsOn(
        "compileDebugUnitTestKotlin",
        "processDebugUnitTestJavaRes",
        "bundleDebugClassesToRuntimeJar",
        "processDebugJavaRes"
    )
    mainClass.set("org.junit.runner.JUnitCore")
    args("com.ttulya.apod.widget.WidgetDateTest")
    doFirst { classpath = tasks.named<Test>("testDebugUnitTest").get().classpath }
}
