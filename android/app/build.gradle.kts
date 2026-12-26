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

        // Yangiliklar bildirishnomasi mavzusi: foydalanuvchilarga (`news`) faqat release obuna bo'ladi
        buildConfigField("String", "NEWS_TOPIC", "\"news_test\"")

        // Debug va staging: Google'ning test reklamalari. O'z reklamamizni ko'rish yoki bosish AdMob
        // hisobini xavfga qo'yadi, staging paketi esa AdMob'da ro'yxatdan o'tmagan.
        buildConfigField("String", "AD_INTERSTITIAL_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
        buildConfigField("String", "AD_REWARDED_ID", "\"ca-app-pub-3940256099942544/5224354917\"")
    }

    buildTypes {
        // Play Store'dagi ilova bilan yonma-yon o'rnatiladi. Nomi src/debug/res da, yangi logo src/rebrand/res da.
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            optimization {
                enable = true
            }
            buildConfigField("String", "NEWS_TOPIC", "\"news\"")
            buildConfigField("String", "AD_INTERSTITIAL_ID", "\"ca-app-pub-7031957988362944/5271395557\"")
            buildConfigField("String", "AD_REWARDED_ID", "\"ca-app-pub-7031957988362944/4534925817\"")
        }
        // Release'ning aynan nusxasi, lekin alohida paket: Play Store'dagi ilova bilan
        // yonma-yon o'rnatiladi. Nomi src/staging/res/values/strings.xml da.
        create("staging") {
            initWith(getByName("release"))
            applicationIdSuffix = ".staging"
            buildConfigField("String", "NEWS_TOPIC", "\"news_test\"")
            buildConfigField("String", "AD_INTERSTITIAL_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "AD_REWARDED_ID", "\"ca-app-pub-3940256099942544/5224354917\"")
            versionNameSuffix = "-staging"
            matchingFallbacks += listOf("release")
        }
        // Release tezligini telefonda ko'rish uchun: R8 bilan, yangi logo bilan, alohida paket. Debug kaliti
        // bilan imzolanadi, shuning uchun App Check (Yangiliklar) ishlamasligi mumkin.
        create("perf") {
            initWith(getByName("staging"))
            applicationIdSuffix = ".perf"
            versionNameSuffix = "-perf"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
        // Faqat Baseline Profile yaratish uchun (`:baselineprofile`). R8 o'chirilgan: profil asl klass va
        // metod nomlari bilan yoziladi, release'da R8 uni o'zi yangi nomlarga moslaydi. Debug kaliti bilan
        // imzolanadi; paket staging bilan bir xil (google-services.json'da bor).
        create("benchmark") {
            initWith(getByName("staging"))
            optimization {
                enable = false
            }
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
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
        getByName("benchmark").kotlin.directories.add("src/playIntegrity/java")
        getByName("perf").kotlin.directories.add("src/playIntegrity/java")
        // Rebrending e'longacha faqat shu ikki build'da; release'ga kirmaydi
        getByName("debug").res.directories.add("src/rebrand/res")
        getByName("perf").res.directories.add("src/rebrand/res")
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
    // Push xabarlar (FCM o'zi ko'rsatadi) va avtomatik statistika (sessiyalar, faol foydalanuvchilar)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.analytics)
    implementation(libs.play.services.ads)
    releaseImplementation(libs.firebase.appcheck.playintegrity)
    "stagingImplementation"(libs.firebase.appcheck.playintegrity)
    "benchmarkImplementation"(libs.firebase.appcheck.playintegrity)
    "perfImplementation"(libs.firebase.appcheck.playintegrity)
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
