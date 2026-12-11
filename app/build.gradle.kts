import java.util.Properties

plugins {
    id("com.android.application")
}

// Variables de entorno (no se suben a GitHub): MAPS_API_KEY y, opcional, API_BASE_URL
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.refreshpro.lavanderia"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.refreshpro.lavanderia"
        minSdk = 24
        targetSdk = 34
        versionCode = 2
        versionName = "2.0"

        manifestPlaceholders["MAPS_API_KEY"] = localProps.getProperty("MAPS_API_KEY", "")

        // Servicio REST (catálogo de servicios). Debe terminar en "/"
        val urlApi = localProps.getProperty(
            "API_BASE_URL",
            "https://raw.githubusercontent.com/ArturoU5/DesarrolloMovil2/main/api/"
        )
        buildConfigField("String", "API_BASE_URL", "\"$urlApi\"")
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Para el curso: el APK release se firma con la clave debug y es instalable en cualquier teléfono
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Firebase: el plugin solo se aplica si existe app/google-services.json (ver README)
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

dependencies {
    // UI
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    // MVVM: ViewModel + Coroutines + Flow
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

    // REST
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // Imágenes
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // Firebase (Authentication, Firestore, Storage)
    implementation(platform("com.google.firebase:firebase-bom:34.19.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")

    // Mapas y ubicación
    implementation("com.google.android.gms:play-services-maps:18.2.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")
}
