import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    id("com.google.protobuf") version "0.10.1"
}

// Release signing: read from keystore.properties (local, git-ignored) or
// environment variables (CI). If neither is present, release builds are unsigned.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(propKey: String, envKey: String): String? =
    keystoreProps.getProperty(propKey) ?: System.getenv(envKey)

val releaseStoreFile = signingValue("storeFile", "LOCOMOTIVE_KEYSTORE_FILE")

// Build the release version from the tag
val releaseTag: String? = System.getenv("TAG_NAME") ?: System.getenv("GH_RELEASE_VERSION")
val versionParts: List<Int>? = releaseTag?.let { tag ->
    val match = Regex("""^v(\d+)\.(\d+)\.(\d+)$""").matchEntire(tag)
        ?: throw GradleException("Release tag '$tag' must look like v1.2.3")
    match.destructured.toList().map { it.toInt() }
}
versionParts?.let { (major, minor, patch) ->
    if (minor > 999 || patch > 999) throw GradleException("Minor and patch must be 0-999 (got $releaseTag)")
    if (major == 0 && minor == 0 && patch == 0) throw GradleException("v0.0.0 would give versionCode 0, which Android rejects")
}

android {
    namespace = "ds454.locomotive.androidfrontend"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "ds454.locomotive.androidfrontend"
        minSdk = 24
        targetSdk = 36
        versionCode = versionParts?.let { (major, minor, patch) -> major * 1000000 + minor * 1000 + patch } ?: 1
        versionName = versionParts?.joinToString(".") ?: "dev"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile)
                storePassword = signingValue("storePassword", "LOCOMOTIVE_KEYSTORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "LOCOMOTIVE_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "LOCOMOTIVE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            isMinifyEnabled = false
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

    sourceSets {
        getByName("main") {
            val proto = (this as ExtensionAware).extensions.getByName("proto") as SourceDirectorySet
            proto.srcDir("../local-dev/proto")
        }
    }
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:3.25.5"
    }
    plugins {
        create("grpc") {
            artifact = "io.grpc:protoc-gen-grpc-java:1.85.1"
        }
    }
    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                create("java") { option("lite") }
            }
            task.plugins {
                create("grpc") { option("lite") }
            }
        }
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.fragment)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.flexbox)
    implementation(libs.constraintlayout)
    implementation(libs.recyclerview)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    implementation(libs.protobuf.javalite)
    implementation(libs.grpc.okhttp)
    implementation(libs.grpc.protobuf.lite)
    implementation(libs.grpc.stub)
}