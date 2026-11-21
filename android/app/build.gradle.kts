plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
    alias(libs.plugins.google.services)
}

android {
    namespace = "uz.alien.dictup"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        // Play Store'dagi eski ilova bilan bir xil: yangilanish sifatida chiqadi.
        applicationId = "uz.alien.dictup"
        minSdk = 24
        targetSdk = 37
        // Eski (XML) ilova oxirgi versiyasi: 31 / 5.3.0
        versionCode = 32
        versionName = "6.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "R2_BASE_URL", "\"https://pub-6e47b1773dc442dc969c5d51b2cfe125.r2.dev/\"")
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
        }
        // Release'ning aynan nusxasi, lekin alohida paket: Play Store'dagi ilova bilan
        // yonma-yon o'rnatiladi. Nomi src/staging/res/values/strings.xml da.
        create("staging") {
            initWith(getByName("release"))
            applicationIdSuffix = ".staging"
            versionNameSuffix = "-staging"
            matchingFallbacks += listOf("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Room sxemasi JSON ko'rinishida git'da saqlanadi: migratsiyalar va
    // eski ilova bazasi bilan moslik (identity hash) shu fayllar orqali tekshiriladi.
    sourceSets {
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
        // App Check: release va staging Play Integrity'dan foydalanadi (debug'da o'z provayderi)
        getByName("release").kotlin.directories.add("src/playIntegrity/java")
        getByName("staging").kotlin.directories.add("src/playIntegrity/java")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.play.app.update.ktx)

    // Yangiliklar va so'rovnomalar: Firestore, anonim kirish, App Check
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    releaseImplementation(libs.firebase.appcheck.playintegrity)
    "stagingImplementation"(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
