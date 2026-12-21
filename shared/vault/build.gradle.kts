plugins {
    id("org.jetbrains.kotlin.jvm")
    id("app.cash.sqldelight") version "2.4.1"
}

kotlin {
    jvmToolchain(17)
}

sqldelight {
    databases {
        create("VaultDatabase") {
            packageName.set("org.aetherfeed.shared.vault")
            dialect("app.cash.sqldelight:sqlite-3-38-dialect:2.4.1")
            srcDirs("src/main/sqldelight")
        }
    }
}

dependencies {
    implementation(project(":shared-domain"))
    // [GAP] sqlcipher 4.5.0 not on Maven Central — using plain SQLite until encryption module added
    // See GAPS.md §1 for vault encryption path
    implementation("app.cash.sqldelight:sqlite-driver:2.4.1")
    implementation("app.cash.sqldelight:coroutines-extensions:2.4.1")
    testImplementation(kotlin("test"))
}
