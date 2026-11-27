import java.util.Properties

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // `cartera-kit` se publica desde `kit/` a este repositorio de archivos, versionado en el repo: su grupo no se
        // busca en ningún otro.
        exclusiveContent {
            forRepository {
                maven {
                    name = "carteraKit"
                    url = uri(settingsDir.resolve("maven-repo"))
                }
            }
            filter {
                includeGroup("com.hacybeyker.cartera")
            }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "Cartera"
include(":app")
include(":legacy")

// Con `cartera-kit=true`, `kit/` entra en fuente y reemplaza al artefacto publicado. Es configuración local: el
// archivo versionado queda en `false`.
val localModules =
    Properties().apply {
        settingsDir.resolve("local-modules.properties").takeIf { it.isFile }?.inputStream()?.use(::load)
    }
if (localModules.getProperty("cartera-kit").toBoolean()) {
    includeBuild("kit") {
        dependencySubstitution {
            substitute(module("com.hacybeyker.cartera:cartera-kit")).using(project(":"))
        }
    }
}
