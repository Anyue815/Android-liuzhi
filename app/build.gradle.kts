plugins {
    id("com.android.application")
}

android {
    namespace = "com.liuzhi.android"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.liuzhi.android"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // 真机 USB 调试：adb reverse tcp:3000 tcp:3000；模拟器由 Environment 自动换成 10.0.2.2
            buildConfigField("String", "BASE_URL", "\"http://127.0.0.1:3000\"")
        }
        create("staging") {
            initWith(getByName("debug"))
            // 线上演示环境，明文 HTTP 已在 network_security_config.xml 白名单放行
            buildConfigField("String", "BASE_URL", "\"http://106.52.196.104\"")
            matchingFallbacks += listOf("debug")
        }
        release {
            optimization {
                enable = false
            }
            buildConfigField("String", "BASE_URL", "\"https://liuzhi815.cn\"")
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.10.1")
    implementation("androidx.activity:activity-ktx:1.8.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.10.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
implementation("androidx.recyclerview:recyclerview:1.3.2")

    // 协程与生命周期
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.6.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.1")

    // 网络层：成员1统一维护
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.6.4")
    // SSE 解析单测：MockWebServer 覆盖正常流、空行、error 事件、中文、中途取消
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
}