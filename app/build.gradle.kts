import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.util.Base64
import javax.imageio.ImageIO

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

/** Decode the checked-in artwork into a compact resource, without machine-specific paths. */
@CacheableTask
abstract class GenerateBrandLogo : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val encodedLogo: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val bytes = Base64.getMimeDecoder().decode(encodedLogo.get().asFile.readText())
        val source = ImageIO.read(bytes.inputStream()) ?: error("Invalid CanteenGo logo PNG")
        val output = BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB)
        val graphics = output.createGraphics()
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            val scale = minOf(512.0 / source.width, 512.0 / source.height)
            val width = (source.width * scale).toInt().coerceAtLeast(1)
            val height = (source.height * scale).toInt().coerceAtLeast(1)
            graphics.drawImage(source, (512 - width) / 2, (512 - height) / 2, width, height, null)
        } finally {
            graphics.dispose()
        }
        val file = outputDirectory.file("drawable-nodpi/canteengo_brand_logo.png").get().asFile
        file.parentFile.mkdirs()
        check(ImageIO.write(output, "png", file)) { "Could not generate CanteenGo logo" }
    }
}

val generateBrandLogo = tasks.register<GenerateBrandLogo>("generateBrandLogo") {
    encodedLogo.set(layout.projectDirectory.file("branding/canteengo_logo.png.base64"))
    outputDirectory.set(layout.buildDirectory.dir("generated/branding/res"))
}

androidComponents.onVariants { variant ->
    variant.sources.res?.addGeneratedSourceDirectory(generateBrandLogo, GenerateBrandLogo::outputDirectory)
}

android {
    namespace = "com.example.canteengo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.canteengo"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
}