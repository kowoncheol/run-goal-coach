plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "kr.ac.dankook.mobsys.gowoncheol.rungoalcoach"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "kr.ac.dankook.mobsys.gowoncheol.rungoalcoach"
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
    }
    testOptions {
        // Robolectric 화면 테스트가 레이아웃과 문자열 리소스를 읽을 수 있게 한다.
        unitTests {
            isIncludeAndroidResources = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        // minSdk 24에서도 java.time(LocalDate 등)을 쓰기 위한 라이브러리 디슈가링
        isCoreLibraryDesugaringEnabled = true
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.recyclerview)
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.test.core)
    testImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}