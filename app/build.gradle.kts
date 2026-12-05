plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.hackerz24"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.hackerz24"
        minSdk = 26
        targetSdk = 35
        versionCode = 15
        versionName = "1.2.4"
        buildConfigField(
            "String",
            "SIGNATURE_SHA256",
            "\"" + (providers.gradleProperty("hz24SignatureSha256").orNull
                ?: System.getenv("HZ24_SIGNATURE_SHA256").orEmpty()) + "\""
        )
    }

    signingConfigs {
        create("release") {
            val ks = providers.gradleProperty("hz24KeystoreFile").orNull
                ?: System.getenv("HZ24_KEYSTORE")
            if (!ks.isNullOrBlank()) storeFile = file(ks)
            storePassword = providers.gradleProperty("hz24StorePassword").orNull
                ?: System.getenv("HZ24_STORE_PASSWORD").orEmpty()
            keyAlias = providers.gradleProperty("hz24KeyAlias").orNull
                ?: System.getenv("HZ24_KEY_ALIAS").orEmpty().ifBlank { "hackerz24" }
            val keyPass = providers.gradleProperty("hz24KeyPassword").orNull
                ?: System.getenv("HZ24_KEY_PASSWORD")
            if (!keyPass.isNullOrBlank()) keyPassword = keyPass
            storeType = "JKS"
        }
    }

    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
            // CI can supply one stable keystore so every cloud-built APK keeps
            // the same signature; otherwise Android rejects the next update
            // with INSTALL_FAILED_UPDATE_INCOMPATIBLE.
            val stable = signingConfigs.getByName("release")
            if (stable.storeFile != null) signingConfig = stable
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (signingConfigs.getByName("release").storeFile != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/*.kotlin_module", "META-INF/DEPENDENCIES",
                "META-INF/versions/9/OSGI-INF/MANIFEST.MF", "META-INF/OSGI-INF/MANIFEST.MF",
                "META-INF/versions/9/**", "META-INF/LICENSE*", "META-INF/NOTICE*"
            )
        }
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(bom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.activity:activity-ktx:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.navigation:navigation-compose:2.8.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Android has no X.509-creation API; BouncyCastle NON multi-release for Android + mergeDebugJavaResource.
    implementation("org.bouncycastle:bcprov-jdk15to18:1.78.1")
    implementation("org.bouncycastle:bcpkix-jdk15to18:1.78.1")

    // Raw VpnService -> TCP needs a proven native tunnel (scaffold seam). TODO(verify)

    // JVM unit tests: pure parsing/merge/JSON/share logic, no Android runtime.
    testImplementation("junit:junit:4.13.2")
    // Real org.json implementation; the mockable android.jar only throws.
    testImplementation("org.json:json:20240303")
}
