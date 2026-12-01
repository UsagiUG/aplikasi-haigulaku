import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.haigulaku.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.haigulaku.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"

        // Alamat server (spike-ocr di Azure). Diisi di gradle.properties: haigulaku.serverUrl=https://...
        val server = providers.gradleProperty("haigulaku.serverUrl").getOrElse("")
        buildConfigField("String", "SERVER_URL", "\"$server\"")
        // Versi build yang tampil di dashboard: hash commit terakhir yang mengubah folder android (+ "*" bila ada perubahan
        // yang belum di-commit) dan jam build. "dev" bila git tidak tersedia.
        buildConfigField("String", "GIT_HASH", "\"${versiGit()}\"")
        val jamBuild = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("d MMM HH.mm", Locale.forLanguageTag("id-ID")))
        buildConfigField("String", "WAKTU_BUILD", "\"$jamBuild\"")
        // Client ID Web Google (sama dengan GOOGLE_CLIENT_ID di server OCR). Diisi di gradle.properties.
        // Token Google dengan Client ID ini dipakai untuk login ke Firebase dan untuk POST /ocr (K-25).
        val clientId = providers.gradleProperty("haigulaku.googleClientIdWeb").getOrElse("")
        buildConfigField("String", "GOOGLE_CLIENT_ID_WEB", "\"$clientId\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.05.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.0")
    implementation("androidx.navigation:navigation-compose:2.9.0")

    val camerax = "1.4.2"
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")

    // Login Google lewat Credential Manager.
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    // Pembaca barcode di HP (model ikut dalam aplikasi, tidak perlu internet).
    implementation("com.google.mlkit:barcode-scanning:17.3.0")

    // Firebase (K-25): login (Authentication) dan penyimpanan (Firestore, termasuk cache offline di HP).
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    // await() untuk menunggu login Firebase selesai. Penyimpanan entri tidak memakai await (K-25).
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
    // Firebase membawa Guava hanya saat aplikasi berjalan, dan mengganti listenablefuture dengan versi kosong.
    // Akibatnya CameraX (ListenableFuture) gagal dikompilasi. Guava dipakai juga saat kompilasi, dengan versi yang sama.
    implementation("com.google.guava:guava:32.1.3-android")

    testImplementation("junit:junit:4.13.2")
    // org.json asli untuk unit test (versi di android.jar hanya kerangka kosong).
    testImplementation("org.json:json:20240303")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}

/** Hash commit terakhir yang mengubah folder android; ditambah "*" bila ada perubahan yang belum di-commit. */
fun versiGit(): String = try {
    fun git(vararg arg: String): String {
        val proses = ProcessBuilder("git", *arg).directory(rootDir).redirectErrorStream(true).start()
        val keluaran = proses.inputStream.bufferedReader().readText().trim()
        if (proses.waitFor() != 0) throw IllegalStateException(keluaran)
        return keluaran
    }
    // Commit terakhir yang mengubah folder android (rootDir), bukan commit terakhir di branch,
    // supaya commit dokumen atau diagram tidak mengubah versi aplikasi. Kosong bila belum pernah di-commit.
    val hash = git("log", "-1", "--format=%h", "--", ".").ifEmpty { "baru" }
    val kotor = git("status", "--porcelain", "--", ".").isNotEmpty()
    hash + if (kotor) "*" else ""
} catch (e: Exception) {
    "dev"
}
