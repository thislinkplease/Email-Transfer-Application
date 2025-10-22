plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("kapt")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.emailtransferapplication"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.emailtransferapplication"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        // WorkManager: đảm bảo các worker có tên duy nhất khi cần
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            // để debug Compose preview tiện hơn
            isMinifyEnabled = false
        }
    }

    // Bật Compose
    buildFeatures {
        compose = true
    }
    composeOptions {
        // khớp với Compose BOM bên dưới
        kotlinCompilerExtensionVersion = "1.6.8"
    }

    // Java/Kotlin target
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-Xjvm-default=all" // cho một số API KTX
        )
    }

    // Tránh xung đột META-INF từ các lib (mail/activation)
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1,LICENSE*,NOTICE*,DEPENDENCIES}"
        }
    }
}

dependencies {
    // ---- Compose BOM giúp đồng bộ version các artifact Compose ----
    implementation(platform("androidx.compose:compose-bom:2024.08.00"))

    // UI cơ bản
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.2")

    // ViewModel + Compose integration (cung cấp hàm viewModel())
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.4")

    // Coroutines (code của bạn dùng suspend/Dispatchers)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Room (DB lưu email + attachments)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")

    // WorkManager (đồng bộ POP định kỳ)
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Bảo mật lưu credential (đã dùng trong CredentialsStore)
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Jakarta Mail + Activation để gửi/nhận SMTP/POP3 (namespace jakarta.*)
    implementation("com.sun.mail:jakarta.mail:2.0.1")
    implementation("com.sun.activation:jakarta.activation:2.0.1")

    // Debug/preview tools
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // (Tuỳ chọn) Unit test / androidTest cơ bản
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.08.00"))
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
