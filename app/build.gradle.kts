import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.cash.sqldelight")
}

kotlin {
    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.ui)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation("app.cash.sqldelight:sqlite-driver:2.0.2")
                implementation("org.bouncycastle:bcprov-jdk18on:1.78.1")
            }
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

sqldelight {
    databases {
        create("AppDatabase") {
            packageName.set("com.diarytasks.db")
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.diarytasks.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            // java.sql — SQLite-драйвер (DriverManager);
            // jdk.crypto.ec — TLS для будущей синхронизации (Яндекс Диск)
            modules("java.sql", "jdk.crypto.ec")
            packageName = "DiaryTasks"
            packageVersion = "1.0.3"
            // Важно: только ASCII. jpackage пишет конфиг WiX в системной кодировке
            // Windows (cp1252 на CI), кириллица роняет packageMsi с "Input length = 1"
            description = "Encrypted diary and task tracker"
            vendor = "DiaryTasks"

            windows {
                menuGroup = "DiaryTasks"
                // GUI-приложение без консольного окна. При необходимости отладки
                // временно поставить true и запускать exe из cmd.
                console = false
                // Стабильный UUID нужен, чтобы новые версии корректно обновляли старые (MSI)
                upgradeUuid = "7c3b5a1e-9f2d-4e8a-b6c1-3d5f7a9e2b4c"
                iconFile.set(rootProject.file("icons/app-icon.ico"))
            }
        }
    }
}
