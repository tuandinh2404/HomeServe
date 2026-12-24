plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.ctrlcctrlv.homeserve"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.ctrlcctrlv.homeserve"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "BASE_URL", "\"https://homeserve-vm96.onrender.com/\"")

    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Ký bản release bằng khóa debug để cài được APK lên máy thật (giống mẫu Flutter).
            // Muốn đưa lên Google Play thì phải tạo keystore riêng.
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        buildConfig = true   // bật để dùng được BuildConfig.BASE_URL trong code Java
    }

}

dependencies {
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.logging)
    implementation(libs.recyclerview)
    implementation(libs.mpandroidchart)
    implementation(libs.glide)   // tải + cache ảnh từ link (ảnh dịch vụ, bằng cấp, giấy tờ)


    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}