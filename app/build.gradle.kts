import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// local.properties 읽기
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}
val aiBaseUrl = localProperties.getProperty("AI_BASE_URL") ?: "http://10.0.2.2:8000/"
val aiApiKey = localProperties.getProperty("AI_API_KEY") ?: ""

android {
    namespace = "com.example.ifme"
    compileSdk {
        version = release(37)
    }

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.example.ifme"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // BuildConfig 상수로 주입
        buildConfigField("String", "AI_BASE_URL", "\"$aiBaseUrl\"")
        buildConfigField("String", "AI_API_KEY", "\"$aiApiKey\"")
        manifestPlaceholders["usesCleartextTraffic"] = "false"
    }

    buildTypes {
        getByName("debug") {
            buildConfigField("String", "AI_BASE_URL", "\"$aiBaseUrl\"")
            manifestPlaceholders["usesCleartextTraffic"] = "true"
        }
        release {
            optimization {
                enable = false
            }
            val releaseBaseUrl = localProperties.getProperty("AI_RELEASE_BASE_URL") ?: aiBaseUrl
            buildConfigField("String", "AI_BASE_URL", "\"$releaseBaseUrl\"")
            manifestPlaceholders["usesCleartextTraffic"] = "false"
        }
        // 계측 테스트(androidTest) 전용 빌드.
        // 패키지 이름이 com.example.ifme.uitest 로 달라서, 테스트 설치/삭제가
        // 실제로 실행하는 앱(com.example.ifme)과 그 데이터에 영향을 주지 않음.
        create("uiTest") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".uitest"
            buildConfigField("String", "AI_BASE_URL", "\"$aiBaseUrl\"")
            manifestPlaceholders["usesCleartextTraffic"] = "true"
        }
    }
    // androidTest 는 uiTest 빌드로만 실행 (명령: ./gradlew connectedUiTestAndroidTest)
    testBuildType = "uiTest"
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)

    // FastAPI 연동용 Retrofit2 & Gson
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}