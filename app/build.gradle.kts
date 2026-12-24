plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.mesamagic.contador"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.mesamagic.contador"
        minSdk = 33
        // Con 36 o más, Android ignora el bloqueo en horizontal en las tablets.
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        release {
            // Es la que se instala en la tablet: las de depuración de Compose van a tirones. Va firmada con la
            // clave de depuración de este PC, así que solo se puede actualizar desde él.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    // Las cartas inventadas de las pruebas con y sin tablet.
    sourceSets {
        for (pruebas in listOf("test", "androidTest")) getByName(pruebas).kotlin.directories.add("src/comun/java")
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    // La versión que arrastra Compose no funciona en Android 17.
    androidTestImplementation(libs.androidx.test.espresso)
    debugImplementation(libs.compose.ui.test.manifest)
}
