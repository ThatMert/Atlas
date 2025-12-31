plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.jarvis.data"
    compileSdk = 34

    defaultConfig {
        minSdk = 29
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    
    kotlinOptions {
        jvmTarget = "17"
    }
    
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":core"))
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    
    // Porcupine (Picovoice)
    implementation("ai.picovoice:porcupine-android:3.0.0")
    
    // Vosk
    implementation("com.alphacephei:vosk-android:0.3.47")
    
    // ONNX Runtime
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.16.3")
    
    // OBD Java API
    implementation("com.github.eltonvs:obd-java-api:1.0.1")
    
    // AndroidX
    implementation("androidx.core:core-ktx:1.12.0")
}

