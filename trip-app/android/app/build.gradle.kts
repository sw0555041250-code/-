plugins { id("com.android.application") }

val buildNumber: Int = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "il.trip.rebbe"
    compileSdk = 34
    defaultConfig {
        applicationId = "il.trip.rebbe"
        minSdk = 24
        targetSdk = 34
        versionCode = buildNumber
        versionName = "1.0.$buildNumber"
    }
    signingConfigs {
        create("fixed") {
            storeFile = file("trip.jks"); storePassword = "triprebbe123"
            keyAlias = "trip"; keyPassword = "triprebbe123"
        }
    }
    buildTypes { release { isMinifyEnabled = false; signingConfig = signingConfigs.getByName("fixed") } }
    buildFeatures { buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    sourceSets { getByName("main") { assets.srcDirs("../../web") } }
    androidResources { noCompress += listOf("webp", "json") }
}
dependencies { implementation("androidx.webkit:webkit:1.11.0") }
