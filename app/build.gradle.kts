plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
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
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("io.coil-kt.coil3:coil-compose:3.3.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.3.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.squareup.retrofit2:retrofit:3.0.0")
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")
    implementation("org.jsoup:jsoup:1.21.2")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:core-ktx:1.7.0")
    androidTestImplementation("androidx.test.ext:junit-ktx:1.3.0")
    androidTestImplementation("androidx.room:room-testing:2.8.5")
}

// A direct JUnit entry point for Windows installations where the Gradle test
// worker cannot read its classpath argument file.
tasks.register<JavaExec>("verifyApodTests") {
    group = "verification"
    description = "Runs all APOD unit tests through JUnitCore."
    dependsOn(
        "compileDebugUnitTestKotlin",
        "compileDebugUnitTestJavaWithJavac",
        "processDebugUnitTestJavaRes",
        "processDebugJavaRes"
    )
    mainClass.set("org.junit.runner.JUnitCore")
    args(
        "com.ttulya.apod.remote.RetrofitApodRemoteSourceTest",
        "com.ttulya.apod.remote.FallbackApodRemoteSourceTest",
        "com.ttulya.apod.remote.NasaScienceApodTest",
        "com.ttulya.apod.domain.DefaultApodRepositoryTest",
        "com.ttulya.apod.ui.ApodErrorMessageTest",
        "com.ttulya.apod.sync.SyncLogicTest",
        "com.ttulya.apod.sync.DailyApodSyncTest",
        "com.ttulya.apod.events.EventCatalogTest",
        "com.ttulya.apod.widget.WidgetDateTest"
    )
    doFirst {
        classpath = files(
            tasks.named("compileDebugKotlin").get().outputs.files,
            tasks.named("compileDebugJavaWithJavac").get().outputs.files,
            tasks.named("compileDebugUnitTestKotlin").get().outputs.files,
            tasks.named("compileDebugUnitTestJavaWithJavac").get().outputs.files,
            configurations.getByName("debugUnitTestRuntimeClasspath")
        )
    }
}

tasks.register<JavaExec>("verifyArchiveTests") {
    group = "verification"
    description = "Runs archive repository tests through JUnitCore on Windows."
    dependsOn(
        "compileDebugUnitTestKotlin",
        "processDebugUnitTestJavaRes",
        "bundleDebugClassesToRuntimeJar",
        "processDebugJavaRes"
    )
    mainClass.set("org.junit.runner.JUnitCore")
    args("com.ttulya.apod.domain.DefaultApodRepositoryTest")
    doFirst { classpath = tasks.named<Test>("testDebugUnitTest").get().classpath }
}

tasks.register<JavaExec>("verifyDailySyncTests") {
    group = "verification"
    description = "Runs daily APOD sync tests through JUnitCore."
    dependsOn("compileDebugUnitTestKotlin", "processDebugUnitTestJavaRes", "processDebugJavaRes")
    mainClass.set("org.junit.runner.JUnitCore")
    args("com.ttulya.apod.sync.DailyApodSyncTest", "com.ttulya.apod.sync.SyncLogicTest")
    doFirst {
        classpath = files(
            tasks.named("compileDebugKotlin").get().outputs.files,
            tasks.named("compileDebugJavaWithJavac").get().outputs.files,
            tasks.named("compileDebugUnitTestKotlin").get().outputs.files,
            configurations.getByName("debugUnitTestRuntimeClasspath")
        )
    }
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
