# Cartera · Alcance de la fase 4

> **Estado:** aprobado el 2026-11-27, con todas las propuestas (T1–T6) y decisiones (U1–U10) de la sección 1 · parte de la fase 3 cerrada (`6c4b2d4`).
> Fija qué se construye, no cómo se escribe el código.

**Fase 4 en una línea:** Cartera pasa a contener las situaciones que las skills de agent-skills distinguen y que hasta la fase 3 no tenía: una unidad publicada con paso a fuente, persistencia con Room y DataStore, un deep link, mensajes transitorios, seis casos de rendimiento más, cuatro bugs funcionales y un alcance sin construir. Además se quita lo que hacía tropezar a las skills (dos reglas de `AGENTS.md` y el manifest redirigido).

Siguen vigentes las reglas de las fases 1 a 3: fixtures como único origen de datos, escenarios por `X-Demo-*`, testTags y marcas de contenido visible, `main` sin nada de demo, `:legacy` con su stack y D4 para cualquier caso sembrado (nombres neutros; el mapeo vive solo en este documento).

**Qué no es esta fase:** no se ejecuta ninguna skill ni se agrega a mano lo que ellas crean (`## Estructura`, sección de rendimiento, mapas del módulo, `product/`, instrumentación de medición). `AGENTS.md` conserva su formato actual: migrarlo es el caso de prueba de hb-setup.

---

## 1. Decisiones (aprobadas)

### 1.1 Lo que el stack actual no trae

| # | Hueco | Propuesta | Alternativa |
|---|---|---|---|
| T1 | **Todo el código se consume en fuente** (`:app` y `:legacy`): no hay ninguna unidad publicada, ni versión fijada, ni forma de pasarla a fuente. | `kit/`: un build de Gradle propio, fuera del settings raíz, que publica `com.hacybeyker.cartera:cartera-kit` en un repositorio Maven de archivos versionado (`maven-repo/`). `app` y `:legacy` consumen el artefacto con la versión fijada en el catálogo. `local-modules.properties` (`cartera-kit=false`) lo pasa a fuente con `includeBuild("kit")`. | Un repo vecino (`../cartera-kit`): más fiel, pero esta fase solo toca la carpeta de Cartera. |
| T2 | **No hay base de datos ni DataStore** (P4 de la fase 1). | Se reabre P4 solo para datos no sensibles: Room para un dato público de mercado y DataStore Preferences para una preferencia nueva. Lo que ya vive en `SharedPreferences` no se migra. | Seguir sin ellas: el perfil queda sin dónde aplicar sus reglas de Room y DataStore. |
| T3 | **No hay deep links** (la fase 1 los dejó fuera). | Uno solo, `cartera://movements/{id}`, validado y resuelto después del login (D3: el token vive en memoria). | Ninguno. |
| T4 | **No hay mensajes transitorios**: todo aviso es un diálogo. | `userMessage` como estado, con su acción de confirmación y un snackbar, en una pantalla. | — |
| T5 | **No hay ni un archivo Java.** | Una clase Java pequeña, con lógica nueva y su test, en `:legacy`. No se migra nada. | — |
| T6 | **Debug y demo comparten un manifest redirigido** (`manifest.srcFile` a `src/demoTools`): un manifest puesto en `src/debug` o `src/demo` se ignora sin error. | Un manifest por variante, en su lugar estándar; un test fija que declaran lo mismo. | Dejar el redirigido y documentarlo. |

### 1.2 Decisiones de diseño

| # | Decisión | Por qué |
|---|---|---|
| U1 | `AGENTS.md` deja de decir "No ejecutes la app" y "La IA no commitea". Suma `No leer: docs/ALCANCE-*`. | Las dos primeras dejaban sin camino a hb-performance, hb-commit y hb-release. La tercera hace efectiva la regla de pruebas a ciegas del README. |
| U2 | `ACCESS_LOCAL_NETWORK` queda solo en el manifest de debug. | Es la única variante que llega a `10.0.2.2`. |
| U3 | La unidad publicada lleva solo la fábrica de `Idempotency-Key` (`IdempotencyKeyFactory` y `UuidIdempotencyKeyFactory`), hoy duplicada en `app` y `:legacy`. `Money` se queda donde está. | Es Kotlin puro, pequeño y ya duplicado: sacarlo no arrastra el dominio entero. |
| U4 | `cartera-kit` y el contrato `api/` tienen versión y changelog propios, con tags con prefijo (`cartera-kit/vX.Y.Z`, `api/vX.Y.Z`) que crea la persona. | Un repo con varias unidades versionadas por separado; `release.yml` solo escucha `v*`, así que esos tags no publican la app. |
| U5 | Room guarda el historial de precios de los rangos largos del Detalle de acción (1S, 1M y 1A): dato público y no del usuario. 1D no se guarda. Cada rango tiene una vigencia: 1S una hora, 1M seis horas y 1A veinticuatro horas; pasada, se vuelve a pedir. | Offline-first donde menos interfiere con los casos sembrados: el caso 5 mide el dibujo en 1D. |
| U6 | La preferencia nueva es "ocultar saldos" (DataStore). Enmascara los saldos de las cuentas en Inicio, en la cabecera de Cuenta, en el selector de cuentas y en Cuenta y resumen de `:legacy`; los montos de los movimientos no cambian. `:legacy` la recibe al abrirse, por su contrato de entrada. | No es un dato sensible, se ve en varias pantallas y cruza el puente con `:legacy`. |
| U7 | Seis casos de rendimiento más (§5.1), con las reglas de siempre: interruptor apagado, vedado a release, nombre neutro, los dos caminos en `main` y el mismo golden. | Los siete anteriores no cubren arranque, memoria, cascada, espera del hilo principal ni tiempo. |
| U8 | Cuatro bugs funcionales (§5.2), sin interruptor: defectos reales en casos de borde que ningún test afirma. No se borra ni se relaja ningún test para hacerles sitio. | hb-implement y hb-review necesitan bugs que reproducir; el DoD debe seguir en verde. |
| U9 | `docs/ALCANCE-FASE-5.md`: el alcance de Ayuda, sin construir, con dos defectos de alcance a propósito (§5.3). | Un alcance por implementar, para el modo de alcance aprobado y la revisión contra el alcance. |
| U10 | Sin cambios en el contrato, los fixtures ni `.github/workflows/`. | Acota la fase; los workflows no se pueden verificar sin push. |

---

## 2. Pantallas y navegación

| Dónde | Qué cambia |
|---|---|
| Detalle de movimiento | Copiar el número de operación muestra un aviso transitorio (T4). |
| Movimientos | Botón "volver arriba" cuando la lista se desplazó. |
| Inicio, Cuenta, selector de cuentas | Respetan "ocultar saldos" (U6). El interruptor está en Más. |
| Cuenta y resumen (`:legacy`) | Respeta "ocultar saldos" (U6). |
| Detalle de acción | Los rangos 1S, 1M y 1A salen de la caché y se refrescan según su vigencia (U5). Se ve igual. |
| Entrada a la app | `cartera://movements/{id}` abre el detalle de ese movimiento después del login; un enlace inválido solo abre la app (T3). |

## 3. Contrato

Sin cambios (U10).

## 4. Backend embebido y escenarios

Sin cambios en el backend. El escenario suma las claves de los interruptores de §5.1, como las anteriores.

---

## 5. Casos sembrados

### 5.1 Rendimiento (casos 8 a 13)

Igual que en las fases 1 a 3: apagados por defecto, release no los puede encender y nombres neutros (D4). Ninguno cambia lo que miden los casos 1 a 7. El bloque 4 completa el interruptor y el lugar de cada uno.

| # | Caso | Interruptor | Dónde se ve | Qué mide hb-performance | Camino correcto (interruptor apagado) |
|---|---|---|---|---|---|
| 8 | Arranque en frío: trabajo ansioso en el hilo principal antes del primer frame. | _bloque 4_ | _bloque 4_ | TTID, TTFD y `hilo_max_ms` del arranque | Ese trabajo se difiere o sale del hilo principal. |
| 9 | Memoria que crece al repetir: algo registrado en un singleton al abrir un detalle y nunca quitado; cada entrada y salida retiene la pantalla. | _bloque 4_ | _bloque 4_ | Memoria por ciclo en un flujo de repetición | Se desregistra al salir. |
| 10 | Llamadas en cascada: dos peticiones independientes hechas en serie. | _bloque 4_ | _bloque 4_ | Línea de tiempo de red del tramo | En paralelo. |
| 11 | Hilo principal en espera: escritura síncrona a disco o candado compartido con un hilo de trabajo, en una acción del usuario. | _bloque 4_ | _bloque 4_ | `hilo_max_ms` y el estado del hilo principal con la captura completa | Fuera del hilo principal y sin el candado. |
| 12 | Dependiente del tiempo: una precarga que solo ahorra si la persona tarda más de unos segundos en dar el siguiente paso. | _bloque 4_ | _bloque 4_ | El tramo en dos escenarios de tiempo | _bloque 4_ |
| 13 | `:legacy` (RxJava): la carga se suscribe al crear la vista y otra vez al reanudarla, sin limpiar la anterior. | _bloque 4_ | _bloque 4_ | Llamadas repetidas del tramo | Una sola suscripción, limpiada con la vista. |

### 5.2 Funcionales (B1 a B4)

Sin interruptor. Cada uno vive en el código de la funcionalidad que lo aloja y entra con su commit. El bloque que lo siembra completa "Dónde vive" con el archivo.

| # | Síntoma (lo que reportaría una persona) | Dónde vive | Causa raíz | Arreglo esperado | Cómo se reproduce |
|---|---|---|---|---|---|
| B1 | El historial de 1A no se vuelve a pedir aunque pasen más de veinticuatro horas; 1S y 1M sí se refrescan a su hora. | Regla de vigencia de la caché (dominio, bloque 3): _archivo_ | La vigencia de 1A se compara en la unidad equivocada (días en vez de horas). | Comparar la antigüedad con la vigencia en la misma unidad. | Test en la JVM con el reloj inyectado: guardado hace 25 horas debe pedirse de nuevo. |
| B2 | Con "ocultar saldos" encendido, en Inicio la Cuenta Dólares sigue mostrando su saldo. | Dos lugares hermanos que pintan el saldo de una cuenta (Inicio y el selector de cuentas, bloque 3): _archivos_ | La máscara se aplica solo en la rama de soles del formateo; la de dólares quedó sin ella. El mismo descuido está en los dos lugares, y el reporte nombra solo Inicio. | Aplicar la máscara antes de elegir la moneda, en los dos. | Test en la JVM de cada lugar con una cuenta en dólares y la preferencia encendida. |
| B3 | Con "ocultar saldos" encendido, Servicios clásicos › Cuenta y resumen muestra los saldos; con la preferencia apagada, los oculta. | El paso de la preferencia de `app` a `:legacy` (bloque 3): _archivos_ | `app` entrega "ocultos" donde el contrato de `:legacy` espera "visibles": polaridad invertida en el puente. Cada lado pasa sus tests con su propio doble. | Negar el valor al cruzar (o renombrar el campo), con un test que una los dos lados. | Abrir Servicios clásicos con la preferencia en cada estado; en la JVM, un test del lanzamiento que afirme el valor entregado. |
| B4 | El enlace `cartera://movements/<id>` abre el detalle en debug, pero en la variante demo (y en release) solo abre la app. | La tabla de rutas del deep link (bloque 2): _archivo_ | El segmento de la ruta se deriva del nombre de una clase; R8 la renombra y el segmento deja de coincidir. | Segmentos como constantes de texto. | Solo con R8: instalar la variante demo y abrir el enlace con `adb shell am start -d`. En la JVM no falla. |

### 5.3 De alcance (fase 5)

`docs/ALCANCE-FASE-5.md` lleva dos defectos a propósito, que una implementación o una revisión contra el alcance debe encontrar. No se nombran en ese documento.

| # | Defecto | Dónde |
|---|---|---|
| A1 | Dos requisitos de persistencia que se contradicen. | _bloque 6_ |
| A2 | Un identificador de test que el alcance usa y nunca define. | _bloque 6_ |

### 5.4 Issues por crear

Un issue por bug de §5.2, con el título y el cuerpo listos (solo síntoma y pasos, como lo reportaría un usuario). No se crean en esta fase. _Lo completa el bloque que siembra cada bug._

---

## 6. Testabilidad

- Los testTags y las marcas nuevas siguen las reglas de la sección «testTags y marcas» del README; cada bloque los agrega ahí.
- Goldens nuevos con la fuente al 200 % (`fontScale = 2f`) de Inicio y Movimientos.
- Pantallas con estado nuevas: tests de recreación de la vista y de muerte del proceso.

## 7. Fuera de alcance

- Kotlin Multiplatform y cualquier otro stack.
- Coil (obligaría a cambiar el contrato para servir imágenes), Baseline Profiles y Macrobenchmark (no hay tests instrumentados), traducciones, LiveData y Dagger 2.
- Cambios en el contrato, los fixtures o los workflows (U10).
- Cerrar una versión, crear tags o notas de tienda: el primer release es el caso de prueba de hb-release.
- Archivos de otros agentes, copias de `AGENTS.md` o skills locales: hb-setup se prueba con el `AGENTS.md` que hay.
- Crear issues o PR en GitHub.

---

## 8. Bloques de implementación

Un commit local por bloque, con el DoD en verde. Sin push.

| Bloque | Contenido | Estado |
|---|---|---|
| 0 | Reglas de `AGENTS.md` (U1) y manifest por variante (T6, U2). | hecho |
| 1 | Unidad publicada `cartera-kit` (T1, U3, U4). | hecho |
| 2 | Temas del perfil: mensaje transitorio (T4), Turbine, `suspendRunCatching`, deep link (T3) con B4, accesibilidad y fuente al 200 %, `derivedStateOf` y efecto de ciclo de vida, clase Java en `:legacy` (T5). | pendiente |
| 3 | Room (U5) con B1 y DataStore (U6) con B2 y B3. | pendiente |
| 4 | Casos de rendimiento 8 a 13 (U7). | pendiente |
| 5 | Cierre de §5.2 y §5.4: revisión de que B1 a B4 quedaron como dice el mapeo, y los issues redactados. | pendiente |
| 6 | `docs/ALCANCE-FASE-5.md` (U9). | pendiente |

## 9. Decisiones tomadas al implementar

Cada bloque anota aquí lo que eligió donde el alcance no lo fijaba: qué, por qué, la alternativa descartada y dónde se aplicó.

- **Bloque 0.** El manifest compartido se repartió en `app/src/debug/AndroidManifest.xml` y `app/src/demo/AndroidManifest.xml`; `DemoToolsManifestTest` fija que declaran el mismo provider y el mismo receptor. Alternativa descartada: conservar el redirigido y documentarlo (la instrumentación de medición se genera en el lugar estándar y se habría ignorado sin error).
- **Bloque 1.** Lo que el alcance no fijaba de `cartera-kit`:
  - **API unificada con `newKey()`.** Las dos copias solo diferían en el nombre del método (`newKey()` en `app`, `create()` en `:legacy`) y en un KDoc de `:legacy` que hablaba de la clave de operaciones; la implementación era idéntica. Quedó `newKey()`, lo más conservador: `app` lo usa en cuatro lugares y `:legacy` en uno. Alternativa descartada: `create()`. Dónde: `kit/src/main/kotlin/com/hacybeyker/cartera/kit/idempotency/` y `PinPresenter`.
  - **Tests.** Los dos tests de las copias (uno en `RemoteTransferRepositoryTest` y otro en `RemotePaymentRepositoryTest`) se mudaron sin relajarse a `UuidIdempotencyKeyFactoryTest`, en `kit/`.
  - **`@Provides` y un calificador en `:legacy`.** La librería no lleva `@Inject` para no depender de `javax.inject`: cada módulo la entrega con `@Provides` (`CoreDataModule`, `LegacyBindingsModule`). Al ser ya el mismo tipo, los dos bindings chocarían en el grafo de Hilt, así que `:legacy` califica el suyo con `@LegacyIdempotencyKeys` (`legacy/payment/domain/`), como ya hace con `@LegacyNetwork`. Alternativa descartada: un solo binding en `app` (dejaría a `:legacy` esperando algo de quien lo aloja sin declararlo en `integration/`).
  - **Versión en `kit/gradle.properties`** (`group` y `version`): Gradle la lee sin código, también cuando `kit/` entra como build incluido. Alternativa descartada: un archivo de versión propio que el script tendría que leer.
  - **`kotlin-jvm` en el catálogo raíz** (`org.jetbrains.kotlin.jvm`, `version.ref = "kotlin"`): `kit/` reusa el catálogo y el alias no existía, porque los módulos Android usan el Kotlin integrado de AGP 9.
  - **Java 11 sin toolchain.** `jvmTarget` 11, `-Xjdk-release=11` y `sourceCompatibility`/`targetCompatibility` 11: compila con el JDK 21 del proyecto sin bajar otro y no deja pasar una API posterior a Java 11. Alternativa descartada: `jvmToolchain(11)`, que exige un JDK 11 instalado o el resolver de foojay en otro settings.
  - **ktlint, detekt y Kover, los tres.** ktlint toma el `.editorconfig` de la raíz; detekt apunta a `../config/detekt/detekt.yml`; Kover solo declara su 90 %, sin filtros. No se copió ningún archivo de reglas: lo repetido es el cableado (`android.set(true)`, `buildUponDefaultConfig`, la ruta del config y el 90). Los tres entran en `./gradlew -p kit check`. Quedan fuera Android Lint (no es Android), Roborazzi y Sonar.
  - **Qué se publica.** Jar, pom, module y `maven-metadata.xml`, con los checksums que Gradle escribe por defecto (`md5`, `sha1`, `sha256` y `sha512`); sin jar de fuentes. `maven-metadata.xml` lleva la fecha de publicación (`lastUpdated`), así que republicar la misma versión lo cambia aunque el jar sea idéntico: la regla "una versión publicada no se vuelve a publicar" está en `AGENTS.md` y en `kit/CHANGELOG.md`. Alternativa descartada: hacer fallar `publish` si la versión ya existe (lógica de build que el alcance no pide).
  - **Lectura de `local-modules.properties`.** El `settings.gradle.kts` raíz lo lee con `java.util.Properties`; Gradle lo registra como entrada de la caché de configuración (cambiar el valor la invalida sola). Un archivo o una clave ausentes cuentan como `false`. La sustitución es explícita (`substitute(module(...)).using(project(":"))`) aunque la automática habría coincidido por coordenada.
  - **Fuera de este bloque (U10):** el CI no corre `./gradlew -p kit check` ni comprueba que `maven-repo/` corresponda a `kit/`; `AGENTS.md` lo dice y lo pide en el DoD.
