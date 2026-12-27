// SPDX-License-Identifier: MPL-2.0

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.detekt)
    alias(libs.plugins.spotless)
}

android {
    namespace = "com.getbayun.mihon"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.getbayun.mihon"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.all { it.useJUnitPlatform() }
    }

    lint {
        warningsAsErrors = true
        // Dependabot looks after versions. A new release of a library must not break CI by itself.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
        // The extension runs inside Mihon and has no data of its own that a backup could hold.
        disable += "DataExtractionRules"
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }
}

dependencies {
    compileOnly(libs.bundles.provided.by.mihon)

    testImplementation(libs.bundles.provided.by.mihon)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockwebserver)
    testRuntimeOnly(libs.junit.launcher)
}

detekt {
    buildUponDefaultConfig = true
}

spotless {
    val ktlint = libs.versions.ktlint.get()
    kotlin {
        target("src/**/*.kt")
        ktlint(ktlint)
        licenseHeader("// SPDX-License-Identifier: MPL-2.0\n\n", "(package|import|@file)")
    }
    kotlinGradle {
        ktlint(ktlint)
    }
}

// Mihon has all libraries that the extension needs, so the package holds none (ADR-0078). Someone
// who adds one has to check its license (ADR-0016) and change this rule.
val checkNoLibraries by tasks.registering {
    val libraries =
        configurations.named("releaseRuntimeClasspath").flatMap { classpath ->
            classpath.incoming.resolutionResult.rootComponent
                .map { root -> root.dependencies.map { it.requested.displayName } }
        }
    doLast {
        check(libraries.get().isEmpty()) { "The package would hold: ${libraries.get()}" }
    }
}

tasks.named("check") { dependsOn(checkNoLibraries) }
