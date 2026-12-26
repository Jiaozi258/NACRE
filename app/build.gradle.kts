import java.awt.Rectangle
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.asmrhelper"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.asmrhelper"
        minSdk = 26
        targetSdk = 35
        versionCode = 23
        versionName = "0.29.4"
    }

    // Keep both languages available when switching language offline in a split APK.
    bundle { language { enableSplit = false } }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.animation)
    debugImplementation(libs.compose.ui.tooling)

    // Navigation
    implementation(libs.navigation.compose)

    // Lifecycle
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)

    // Hilt
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.android.compiler)

    // Media3
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)

    // Media Compat (for MediaSession notification controls)
    implementation(libs.media.compat)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Coroutines
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.android)

    // Coil
    implementation(libs.coil.compose)
    implementation(libs.palette.ktx)

    // Networking (音源层 HTTP)
    implementation(libs.okhttp)

    // Core
    implementation(libs.core.ktx)
    implementation(libs.activity.compose)
    implementation(libs.splashscreen)

    implementation(libs.zxing)
    implementation(libs.rhino)

    // Test
    testImplementation(libs.junit)
    // JVM 单测中 android.jar 的 org.json 是 stub（默认抛 not mocked），补一个真实实现
    testImplementation(libs.json)
}

// Keep the approved source sheets out of the APK. Decode each sheet once at build
// time and package only its individual frames. The device never decodes a sheet.
abstract class ExtractTownArt : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sheets: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun extract() {
        val root = output.dir("town").get().asFile
        fun read(name: String, width: Int, height: Int): BufferedImage {
            val image = ImageIO.read(sheets.file("$name.png").get().asFile)
            check(image.width == width && image.height == height) { "Unexpected town sheet dimensions for $name" }
            return image
        }
        fun save(name: String, image: BufferedImage) {
            val file = root.resolve("$name.png")
            file.parentFile.mkdirs()
            check(ImageIO.write(image, "png", file))
        }
        for (mood in listOf("normal", "happy", "sad")) {
            val sheet = read(mood, 1254, 1254)
            for (id in 0..8) {
                // Discard the two-pixel divider around each portrait.
                val x = (id % 3) * 418 + 2
                val y = (id / 3) * 418 + 2
                save("portraits/${id}_$mood", sheet.getSubimage(x, y, 414, 414))
            }
        }

        val sheet = read("atlas", 1536, 1024)
        save("farm", sheet.getSubimage(0, 0, 1536, 340))
        // Source-pixel bounds with breathing room around each silhouette.
        val frames = listOf(
            Rectangle(22, 356, 293, 253),
            Rectangle(334, 351, 281, 259),
            Rectangle(629, 350, 281, 260),
            Rectangle(921, 348, 291, 263),
            Rectangle(1214, 350, 322, 255),
            Rectangle(2, 647, 328, 336),
            Rectangle(309, 627, 333, 358),
            Rectangle(646, 620, 246, 367),
            Rectangle(896, 627, 344, 361),
            Rectangle(1241, 620, 287, 367)
        )
        for ((id, frame) in frames.withIndex()) {
            val tile = sheet.getSubimage(frame.x, frame.y, frame.width, frame.height)
            if (id != 5 && id != 6) {
                save("tower/$id", tile)
                continue
            }
            // The miner's cape and bride's hem have overlapping bounding boxes.
            // Split the gap at x=326 above row 906 and x=314 below it.
            val sprite = BufferedImage(frame.width, frame.height, BufferedImage.TYPE_INT_ARGB)
            for (y in 0 until frame.height) {
                val split = (if (frame.y + y < 906) 326 else 314) - frame.x
                val from = if (id == 5) 0 else split
                val count = if (id == 5) split else frame.width - split
                val row = tile.getRGB(from, y, count, 1, null, 0, count)
                sprite.setRGB(from, y, count, 1, row, 0, count)
            }
            save("tower/$id", sprite)
        }
    }
}

androidComponents.onVariants { variant ->
    val name = variant.name.replaceFirstChar { it.uppercaseChar() }
    val frames = tasks.register<ExtractTownArt>("extract${name}TownArt") {
        sheets.set(layout.projectDirectory.dir("src/main/townArt"))
    }
    variant.sources.assets?.addGeneratedSourceDirectory(frames, ExtractTownArt::output)
}
