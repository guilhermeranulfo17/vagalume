plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

// Versão vem da tag do Git no GitHub (ex.: v0.3.0). Localmente usa 0.0.0.
val appVersionName: String = (System.getenv("VAGALUME_VERSION") ?: "0.0.0").removePrefix("v")
val appVersionCode: Int = appVersionName.split(".").map { it.toIntOrNull() ?: 0 }
    .let { (it.getOrElse(0) { 0 } * 10000) + (it.getOrElse(1) { 0 } * 100) + it.getOrElse(2) { 0 } }
    .coerceAtLeast(1)

android {
    namespace = "app.vagalume"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "app.vagalume"
        minSdk = 28
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
    }

    // A chave de assinatura fica só nos "secrets" do GitHub, nunca no repositório.
    val keystorePath = System.getenv("VAGALUME_KEYSTORE")
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("VAGALUME_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("VAGALUME_KEY_ALIAS")
                keyPassword = System.getenv("VAGALUME_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (keystorePath != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.tv.material)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.coil.compose)
    implementation(libs.coil.rede) // sem isto o Coil 3 não abre imagens da internet (capas do YouTube)
    implementation(libs.youtube.player)
    implementation(libs.nanohttpd)
    implementation(libs.qrcodegen)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

// Para testar o painel de verdade no computador: ./gradlew testDebugUnitTest --tests '*PainelDemo*' -PpainelDemo=1
tasks.withType<Test>().configureEach {
    val demo = providers.gradleProperty("painelDemo").orNull
    if (demo != null) {
        systemProperty("painel.demo", demo)
        outputs.upToDateWhen { false }
    }
}
