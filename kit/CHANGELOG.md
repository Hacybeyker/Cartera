# Changelog — cartera-kit

> Cambios de la unidad `com.hacybeyker.cartera:cartera-kit`. Formato basado en [Keep a Changelog](https://keepachangelog.com/es/1.1.0/)
> y versionado con [SemVer](https://semver.org/lang/es/). El changelog de la app está en [`../CHANGELOG.md`](../CHANGELOG.md).

## Cómo se versiona la unidad

La versión está en `gradle.properties` (`version`) y es independiente de la versión de la app. `app` y `:legacy` consumen
el artefacto publicado en `../maven-repo/` con la versión fijada en `../gradle/libs.versions.toml` (`carteraKit`).

- **MAJOR.** Rompe a quien ya la usa: se quita, se renombra o cambia de firma una clase o una función pública.
- **MINOR.** Agrega API pública sin tocar la que existe.
- **PATCH.** No cambia la API pública: correcciones y cambios internos.

Una versión publicada no se vuelve a publicar: un cambio sale con una versión nueva (`./gradlew -p kit publish`, desde
la raíz del repo) y la app lo recibe cuando sube la versión fijada. Los tags de la unidad son `cartera-kit/vX.Y.Z`.

## [Unreleased]

## [1.0.0] - 2026-11-27

Primera versión: la fábrica de `Idempotency-Key` que `app` y `:legacy` tenían cada uno por su lado.

### Added

- `IdempotencyKeyFactory`: entrega una clave de idempotencia nueva en cada llamada a `newKey()`.
- `UuidIdempotencyKeyFactory`: la implementación con UUID aleatorios (`java.util.UUID`).
