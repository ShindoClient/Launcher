import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.hot.reload)

    // Static analysis (configure rules in config/detekt.yml): ./gradlew detekt
    // alias(libs.plugins.detekt)

    // Code formatting: ./gradlew spotlessApply (then add a spotless { kotlin { ktlint() } } block)
    // alias(libs.plugins.spotless)
}

fun property(name: String): String = providers.gradleProperty(name).get()

group = property("app.group")
version = property("app.version")

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(libs.compose.runtime)
    implementation(libs.foundation)
    implementation(libs.ui)
    implementation(libs.components.resources)

    implementation(libs.bundles.kotlinx)
    implementation(libs.kotlin.logging)
    runtimeOnly(libs.logback.classic)

    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.datetime)

    implementation(libs.okio)
    implementation(libs.kotlinx.io.core)
    implementation(libs.directories)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(platform(libs.junit.bom))
    testRuntimeOnly(libs.junit.platform.launcher)
}

compose.resources {
    packageOfResClass = "${property("app.group")}.generated.resources"
    publicResClass = false
}

compose.desktop {
    application {
        mainClass = "${property("app.group")}.MainKt"

        jvmArgs += listOf("-Xms64m", "-Xmx512m")
        // Fallback when GPU rendering misbehaves (VMs, some Linux drivers): jvmArgs += "-Dskiko.renderApi=SOFTWARE"

        nativeDistributions {
            targetFormats(
                TargetFormat.Msi,
                TargetFormat.Exe,
                TargetFormat.Dmg,
                TargetFormat.Deb,
                TargetFormat.Rpm,
            )
            packageName = property("app.name")
            packageVersion = property("app.version")
            description = property("app.description")
            vendor = property("app.vendor")
            copyright = property("app.copyright")

            // jlink only keeps the JDK modules it detects. java.net.http is used by the updater and
            // jdk.crypto.ec is required for TLS to GitHub on JDK 21. Add more here (e.g. "java.sql").
            modules("java.net.http", "jdk.crypto.ec", "jdk.unsupported")

            windows {
                iconFile.set(project.file("packaging/icon.ico"))
                menuGroup = property("app.name")
                shortcut = true
                perUserInstall = true
                dirChooser = true
                // Keep this UUID stable for the life of your app, it lets new MSI versions upgrade old ones.
                // Generate a new one for every project you create from this template.
                upgradeUuid = "e29424c7-601e-4466-b348-67ace1b93274"
            }
            macOS {
                iconFile.set(project.file("packaging/icon.icns"))
                bundleID = property("app.group")
                dockName = property("app.name")
                // Signing / notarization: set signing { sign.set(true) } and notarization { ... } here.
            }
            linux {
                iconFile.set(project.file("packaging/icon.png"))
                shortcut = true
                menuGroup = property("app.name")
            }
        }

        // Obfuscation / shrinking of the release build with ProGuard:
        // buildTypes.release.proguard {
        //     isEnabled = true
        //     configurationFiles.from(project.file("proguard-rules.pro"))
        // }
    }
}

tasks.processResources {
    val values = mapOf(
        "name" to property("app.name"),
        "version" to property("app.version"),
        "githubOwner" to property("github.owner"),
        "githubRepo" to property("github.repo"),
    )
    inputs.properties(values)
    filesMatching("app.properties") { expand(values) }
}

tasks.test {
    useJUnitPlatform()
}
