import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
    implementation("org.jetbrains.compose.components:components-resources:1.12.1")
}

compose.desktop {
    application {
        mainClass = "io.booky.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "io.booky"
            packageVersion = "1.0.0"

            windows {
                        iconFile.set(project.file("icons/icon.ico"))
                        shortcut = true
                        menu = true
                        menuGroup = "Booky"
                        dirChooser = true
                        upgradeUuid = "4ec67105-d3c2-47f1-925c-e67e59b93246"
                    }
            linux   { iconFile.set(project.file("icons/icon.png")) }
        }
    }
}
