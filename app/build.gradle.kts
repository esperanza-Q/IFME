plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.ifme"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.ifme"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
        // 계측 테스트(androidTest) 전용 빌드.
        // 패키지 이름이 com.example.ifme.uitest 로 달라서, 테스트 설치/삭제가
        // 실제로 실행하는 앱(com.example.ifme)과 그 데이터에 영향을 주지 않음.
        create("uiTest") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".uitest"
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
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}