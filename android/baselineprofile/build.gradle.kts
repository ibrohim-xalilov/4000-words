// Baseline Profile generatori: ilovaning asosiy yo'llarini bosib chiqadi va ART uchun oldindan
// kompilyatsiya qilinadigan metodlar ro'yxatini yozadi (ilova tezroq ochiladi va silliqroq ishlaydi).
//
// Yaratish (API 33+ emulyator yoki qurilma):
//   ./gradlew :baselineprofile:connectedBenchmarkAndroidTest \
//     -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=BaselineProfile
// Natija `build/outputs/connected_android_test_additional_output/` ichidagi `*-baseline-prof.txt`;
// u `app/src/main/baselineProfiles/baseline-prof.txt` ga ko'chiriladi.
plugins {
    alias(libs.plugins.android.test)
}

android {
    namespace = "uz.alien.dictup.baselineprofile"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 28
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        create("benchmark") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    targetProjectPath = ":app"
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

dependencies {
    implementation(libs.androidx.junit)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}

// Faqat benchmark varianti kerak
androidComponents {
    beforeVariants(selector().all()) { it.enable = it.buildType == "benchmark" }
}
