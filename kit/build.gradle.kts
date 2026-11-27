import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.kover)
    `maven-publish`
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
        // Se compila con un JDK más nuevo que Java 11: sin esto podría usarse una API que ese nivel no tiene.
        freeCompilerArgs.add("-Xjdk-release=11")
    }
}

dependencies {
    testImplementation(libs.junit)
}

ktlint {
    android.set(true)
    ignoreFailures.set(false)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(files("../config/detekt/detekt.yml"))
}

kover {
    reports {
        verify {
            rule("Line coverage of the unit") {
                minBound(90)
            }
        }
    }
}

// El artefacto se versiona en el repo: dos publicaciones del mismo código deben dar el mismo jar.
tasks.withType<AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

publishing {
    publications {
        create<MavenPublication>("kit") {
            from(components["java"])
        }
    }
    repositories {
        maven {
            name = "repo"
            url = uri(layout.projectDirectory.dir("../maven-repo"))
        }
    }
}
