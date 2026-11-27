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
| B1 | El historial de 1A no se vuelve a pedir aunque pasen más de veinticuatro horas; 1S y 1M sí se refrescan a su hora. | Regla de vigencia de la caché (dominio, bloque 3A): `app/src/main/java/com/hacybeyker/cartera/core/domain/market/PriceHistoryFreshness.kt` (la rama `HistoryRange.YEAR` de `validity`, que `isFresh` compara con la antigüedad de lo guardado) | La vigencia de 1A se compara en la unidad equivocada (días en vez de horas). | Comparar la antigüedad con la vigencia en la misma unidad. | Test en la JVM con el reloj inyectado: guardado hace 25 horas debe pedirse de nuevo. |
| B2 | Con "ocultar saldos" encendido, en Inicio la Cuenta Dólares sigue mostrando su saldo. | Dos lugares hermanos que pintan el saldo de una cuenta en una lista (bloque 3B), cada uno con su copia de la misma función privada `balanceText`: Inicio · Cuentas, `app/src/main/java/com/hacybeyker/cartera/feature/home/ui/overview/OverviewContent.kt`, y el selector de cuentas, `app/src/main/java/com/hacybeyker/cartera/core/ui/account/AccountsSheet.kt` (lo abren Cambio y el formulario de órdenes, que solo ofrece cuentas en dólares). La cabecera de la Cuenta (`AccountMovementsContent.kt`) y `:legacy` lo hacen bien. | Los dos lugares ya compartían el formateador (`Money.formatted()`), así que el saldo no se armaba por moneda; la variante sembrada: en las listas la máscara conserva el símbolo de la moneda, y por eso el texto del saldo se elige con un `when` por moneda. La rama de soles lleva la máscara (`balance_hidden_pen`, "S/ ••••"); la de dólares quedó sin ella: cae en el `else`, que pinta el saldo, y su texto (`US$ ••••`) no existe en los recursos. El mismo descuido está copiado en los dos lugares, y el reporte nombra solo Inicio. | Aplicar la máscara antes de elegir la moneda, o dar a la rama de dólares la suya, en los dos (mejor, una sola función para ambos). | Test en la JVM de cada lugar con una cuenta en dólares y la preferencia encendida: `OverviewContentTest` y `AccountsSheetTest` cubren hoy soles oculto, soles visible y dólares visible con la preferencia apagada. Los goldens del estado oculto de los dos lugares usan `TestAccounts` (las dos cuentas en soles), donde el descuido no se ve. A mano, el selector: Cambio › cuenta de origen, o Mercado › una acción › Operar › Comprar › cuenta. |
| B3 | Con "ocultar saldos" encendido, Servicios clásicos › Cuenta y resumen sigue mostrando los saldos. Con la preferencia apagada, que es el estado por defecto, todo se ve bien. | El lanzamiento de `:legacy` desde `app` (bloque 3B): `app/src/main/java/com/hacybeyker/cartera/feature/legacy/ui/LegacyScreen.kt` (el `LaunchedEffect(Unit)` que lanza `LegacyActivity`) y `LegacyViewModel.kt`, en la misma carpeta (el `stateIn` con valor inicial `LegacyUiState()`, es decir, `balancesHidden = false`). El contrato (`legacy/src/main/java/com/hacybeyker/cartera/legacy/integration/LegacyInput.kt` y `LegacyContract.kt`) y lo que `:legacy` hace con él (`PaymentFlow.balancesVisible`, `AccountPresenter`, `AccountFragment`) están bien. | La preferencia no llega a `:legacy`. `LegacyScreen` lanza `LegacyActivity` al componerse y arma la entrada con la polaridad correcta (`LegacyInput(balancesVisible = !uiState.balancesHidden)`), pero con el valor inicial del estado, que es "saldos visibles": la preferencia se lee de DataStore de forma asíncrona y llega unos milisegundos después, cuando el lanzamiento ya salió. Con la preferencia apagada no se nota, porque coincide con el valor inicial. `LegacyScreenTest` comprueba que el módulo se lanza una sola vez, qué pasa al volver y lo que se entrega con la preferencia apagada; `LegacyViewModelTest`, el estado una vez que el repositorio emite. Ninguno prueba lo que se entrega con la preferencia encendida. | Esperar a conocer la preferencia antes de lanzar (un estado inicial "sin leer" y un lanzamiento que dependa de él), con un test que lo afirme. | En el dispositivo: encender "Ocultar saldos" en Más y abrir Servicios clásicos hasta Cuenta y resumen. En la JVM: un test del lanzamiento con un repositorio que emite "oculto" después de la primera composición (`FakeDisplayPreferencesRepository(initial = null)` y `setBalancesHidden(true)` tras componer) que afirme la entrada entregada, `LegacyInput(balancesVisible = false)`; `RecordingRegistry`, en `LegacyScreenTest`, ya registra las entradas. |
| B4 | El enlace `cartera://movements/<id>` abre el detalle en debug, pero en la variante demo (y en release) solo abre la app. | La tabla de rutas del deep link (bloque 2): `app/src/main/java/com/hacybeyker/cartera/navigation/deeplink/DeepLinkDestination.kt` (la propiedad `host`, que `DeepLinkResolver` compara con el host del enlace) | El segmento de la ruta se deriva del nombre de una clase; R8 la renombra y el segmento deja de coincidir. | Segmentos como constantes de texto. | Solo con R8: instalar la variante demo y abrir el enlace con `adb shell am start -d`. En la JVM no falla. |

### 5.3 De alcance (fase 5)

`docs/ALCANCE-FASE-5.md` lleva dos defectos a propósito, que una implementación o una revisión contra el alcance debe encontrar. No se nombran en ese documento.

| # | Defecto | Dónde |
|---|---|---|
| A1 | Dos requisitos de persistencia que se contradicen. | _bloque 6_ |
| A2 | Un identificador de test que el alcance usa y nunca define. | _bloque 6_ |

### 5.4 Issues por crear

Un issue por bug de §5.2, con el título y el cuerpo listos (solo síntoma y pasos, como lo reportaría un usuario). No se crean en esta fase. _Lo completa el bloque que siembra cada bug._

#### B1

**Título:** El historial de 1A no se vuelve a pedir al día siguiente

**Cuerpo:**

> En el Detalle de una acción, el gráfico de 1A sigue saliendo de lo guardado más de veinticuatro horas después de haberlo cargado: en el registro `CarteraBackend` no aparece ninguna petición del historial de 1A. Con 1S y 1M la petición sí aparece cuando pasa su tiempo.
>
> **Pasos**
>
> 1. Con la variante debug instalada, dejar corriendo `adb logcat -s CarteraBackend`.
> 2. Ingresar con `ana.torres` / `Cartera2026`, ir a Mercado, abrir una acción (por ejemplo QORI) y tocar 1S, 1M y 1A. En el registro aparecen las tres peticiones: `GET /api/v1/market/stocks/QORI/history?range=1W`, `range=1M` y `range=1Y`.
> 3. Al día siguiente, más de veinticuatro horas después y sin borrar los datos de la app, ingresar de nuevo, abrir la misma acción y tocar otra vez 1S, 1M y 1A.
>
> **Qué pasa:** aparecen de nuevo las peticiones de `range=1W` y `range=1M`, pero ninguna de `range=1Y`: el gráfico de 1A se dibuja al instante con lo del día anterior. Lo repetí dos días después y tampoco se pidió.
>
> **Qué esperaba:** que 1A se vuelva a pedir pasadas veinticuatro horas, como dice el README (1S, una hora; 1M, seis horas; 1A, veinticuatro horas): ver lo guardado y, enseguida, la petición de `range=1Y` en el registro.
>
> **Dónde lo vi:** variante debug, con el backend embebido. No cambié la hora del equipo entre un día y otro.

#### B2

**Título:** Con "Ocultar saldos" encendido, Inicio sigue mostrando el saldo de la Cuenta Dólares

**Cuerpo:**

> Enciendo "Ocultar saldos" en Más y vuelvo a Inicio: las cuentas en soles quedan ocultas, pero la Cuenta Dólares sigue mostrando su saldo completo.
>
> **Pasos**
>
> 1. Con la variante debug instalada, ingresar con `ana.torres` / `Cartera2026`.
> 2. Ir a Más y encender "Ocultar saldos".
> 3. Volver a Inicio, tab Cuentas.
>
> **Qué pasa:** Cuenta Sueldo y Cuenta Gastos muestran `S/ ••••`, pero Cuenta Dólares muestra `US$ 1,050.20`. Sigue igual después de cerrar la app y volver a ingresar.
>
> **Qué esperaba:** que el saldo de Cuenta Dólares también quede oculto (`US$ ••••`), como dice el README: con el interruptor encendido, el saldo de cada cuenta se reemplaza por una máscara.
>
> **Dónde lo vi:** variante debug, con el backend embebido y los datos limpios.

#### B3

**Título:** Servicios clásicos sigue mostrando los saldos con "Ocultar saldos" encendido

**Cuerpo:**

> Con "Ocultar saldos" encendido, la pantalla Cuenta y resumen de Servicios clásicos muestra el saldo de cada cuenta, como si el interruptor estuviera apagado.
>
> **Pasos**
>
> 1. Con la variante debug instalada, ingresar con `ana.torres` / `Cartera2026`.
> 2. En Más, encender "Ocultar saldos".
> 3. Más › Servicios clásicos › Luz del Norte › código de cliente `100200` › Continuar › marcar un recibo › Continuar, hasta Cuenta y resumen.
>
> **Qué pasa:** las cuentas dicen "Disponible S/ 8,450.75" y "Disponible S/ 2,300.00". Pasa cada vez que entro, también después de cerrar la app y volver a ingresar.
>
> **Qué esperaba:** "Disponible ••••" en cada cuenta, como dice el README: Cuenta y resumen de Servicios clásicos es uno de los lugares donde el saldo se reemplaza por la máscara.
>
> **Dónde lo vi:** variante debug, con el backend embebido y los datos limpios. Con el interruptor apagado se ve bien.

#### B4

**Título:** El enlace a un movimiento abre la app en la variante demo, pero no muestra el detalle

**Cuerpo:**

> Con la variante demo instalada, abrir un enlace `cartera://movements/<id>` solo abre la app: el detalle del movimiento no aparece. Con la variante debug, el mismo enlace sí lo muestra.
>
> **Pasos**
>
> 1. Instalar la variante demo (`./gradlew installDemo`) y dejar la app cerrada.
> 2. Abrir el enlace: `adb shell am start -a android.intent.action.VIEW -d "cartera://movements/MOV-001-0001" com.hacybeyker.cartera`
> 3. Ingresar con `ana.torres` / `Cartera2026`.
>
> **Qué pasa:** después del login se ve Inicio y nada más. Si repito el paso 2 con la app ya en Inicio, la app pasa al frente y tampoco navega. No hay ningún mensaje de error ni cierre.
>
> **Qué esperaba:** el Detalle del movimiento `MOV-001-0001` sobre Inicio, como pasa al repetir los mismos pasos con la variante debug (`./gradlew installDebug`).
>
> **Dónde lo vi:** variante demo. En debug no pasa. No probé release.

---

## 6. Testabilidad

- Los testTags y las marcas nuevas siguen las reglas de la sección «testTags y marcas» del README; cada bloque los agrega ahí. Bloque 2A: `movimiento_copiar_operacion`, `movimiento_aviso`, `movimientos_volver_arriba` y `cuenta_movimientos_volver_arriba`; ninguna marca nueva.
- Goldens nuevos con la fuente al 200 % (`fontScale = 2f`) de Inicio y Movimientos. Bloque 2A: `inicio_cuentas_fuente_200`, `inicio_movimientos_fuente_200` y `cuenta_movimientos_fuente_200`, en claro y oscuro, con `captureLightAndDark(fontScale = 2f)`.
- Pantallas con estado nuevas: tests de recreación de la vista y de muerte del proceso. Bloque 2A: el aviso del Detalle (`MovementDetailContentTest`), el botón de volver arriba (`PagedMovementListTest`) y la relectura de Seguridad (`SecurityScreenTest`). Bloque 2B: el enlace pendiente (`PendingLinkEffectTest`, con la pila, y `AppShellViewModelTest`).
- Bloque 3A: la caché del historial no suma testTags ni marcas, y los goldens del Detalle de acción no cambian. `accion_detalle` sigue avisando con cada rango que se dibuja; lo único nuevo es que un rango guardado y ya vencido la avisa dos veces (lo guardado y lo que lo reemplaza). Lo guardado vive en el dispositivo: `pm clear` o `clearState` lo vacían y `RESET_DATA` no. Tests: `PriceHistoryFreshnessTest`, `PriceHistoryDaoTest`, `OfflineFirstPriceHistoryRepositoryTest`, `ObservePriceHistoryUseCaseTest`, `StockDetailViewModelTest`, `CarteraDatabaseMigrationTest` y `BackupRulesTest`.
- Bloque 3B: un testTag nuevo, `mas_ocultar_saldos` (el interruptor de Más; README, «testTags y marcas»), y ninguna marca. Encender o apagar la preferencia no repite ninguna marca ni pide nada al servidor: los saldos se repintan. Con la preferencia apagada no cambió ningún golden de saldos; los de Más (`mas_contenido`, `mas_error` y `mas_cerrar_sesion`) cambiaron porque la pantalla tiene una fila más. Goldens nuevos, en claro y oscuro: `inicio_cuentas_saldos_ocultos`, `cuenta_movimientos_saldo_oculto`, `sheet_cuentas_saldos_ocultos`, `mas_saldos_ocultos` y, en `:legacy`, `legacy_cuenta_saldos_ocultos`. La preferencia vive en el dispositivo: `pm clear` o `clearState` la apagan y `RESET_DATA` no. Recreación de la vista y muerte del proceso: `MoreScreenTest` (el interruptor), `LegacyScreenTest` (el módulo se abre una vez) y `RecreationStateTest` de `:legacy` (Cuenta y resumen sigue con los saldos ocultos). Tests: `DisplayPreferencesLocalSourceTest`, `DataStoreDisplayPreferencesRepositoryTest`, `DisplayPreferencesUseCasesTest`, los de los seis ViewModels que la observan, `OverviewContentTest`, `AccountsSheetTest`, `ExchangeContentTest`, `AccountMovementsContentTest`, `MoreScreenTest`, `BackupRulesTest` y, en `:legacy`, `LegacyContractTest`, `PaymentFlowTest`, `AccountPresenterTest` y `AccountFragmentTest`.
- Bloque 2B: el deep link no suma testTags ni marcas; llega al Detalle, que ya tiene los suyos. Para un flow: `adb shell am start -a android.intent.action.VIEW -d "cartera://movements/<id>" com.hacybeyker.cartera` (README, «Enlace a un movimiento»).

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
| 2 | Temas del perfil: mensaje transitorio (T4), Turbine, `suspendRunCatching`, deep link (T3) con B4, accesibilidad y fuente al 200 %, `derivedStateOf` y efecto de ciclo de vida, clase Java en `:legacy` (T5). | hecho |
| 3 | Room (U5) con B1 y DataStore (U6) con B2 y B3. | hecho |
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
- **Bloque 2A.** El bloque 2 sin el deep link (T3) ni B4, que son del 2B. No siembra ningún caso.
  - **Aviso transitorio (T4).** El estado del Detalle pasó a `MovementDetailUiState(detail, userMessage)`, que envuelve al `LoadUiState` que la pantalla ya usaba; la marca sigue saliendo de `detail.contentKey`. El aviso es un `enum` (`MovementDetailMessage`) y la UI elige el texto. La UI copia con `LocalClipboard` (el `LocalClipboardManager` está en desuso) dentro de `rememberCoroutineScope`, avisa `OperationNumberCopied` y confirma con `UserMessageShown` cuando el snackbar ya se fue, como en la receta del perfil. **El aviso pendiente sobrevive a la recreación de la vista y no a la muerte del proceso**: vive en el ViewModel y no en `SavedStateHandle`, porque avisar de una copia hecha antes de que el proceso muriera no aporta. Alternativas descartadas: confirmar al empezar a mostrarlo (una rotación a mitad lo perdería) y dar un id a cada aviso (un segundo Copiar mientras el aviso se ve copia otra vez, pero no reinicia el aviso). La acción es un `TextButton` "Copiar" junto al valor, porque `material-icons-core` no trae un ícono de copiar y no se sumó `material-icons-extended` por un ícono. Desde Android 13 el sistema muestra además su propia confirmación al copiar; el aviso se mantiene en todas las versiones porque es lo que T4 pide (alternativa descartada: mostrarlo solo por debajo de la API 33). Dónde: `feature/movements/ui/detail/`.
  - **Turbine.** Dos tests de secuencia en `WebSocketMarketStreamTest`, para reusar sus dobles: el estado del canal (`IDLE`, `CONNECTING`, `CONNECTED`, `RECONNECTING`, `CONNECTED` e `IDLE` tras el margen) y los precios de un símbolo antes y después de una reconexión.
  - **`suspendRunCatching`.** En `core/common/`, tal como lo trae el perfil. **No había en `data` un `try/catch` equivalente** (que atrape todo menos la cancelación) fuera de `ApiCaller`: los únicos dentro de código `suspend` son los dos de `KeystoreDeviceTokenVault`, que atrapan solo `GeneralSecurityException`. Se usó ahí con `orWipe`, que relanza cualquier fallo que no sea `GeneralSecurityException`, así que no atrapa nada nuevo; dos tests lo fijan (un cifrador sin inicializar sigue lanzando `IllegalStateException` y no borra nada). En esos dos sitios el bloque no suspende (es cifrado bloqueante dentro de `withContext(io)`), así que el helper no protege nada que antes fallara: lo que deja es la regla "solo un fallo criptográfico borra lo guardado" en un solo lugar. Alternativa descartada: dejar el helper sin ningún uso.
  - **Accesibilidad.** `role = Role.Button` en los seis `clickable` de las listas (`MovementRow`, cuentas de Inicio, opciones de Más, cabecera y acciones de Mercado, tenencias). Ninguna de esas filas tiene hijos con testTag: el tag va en la fila. `Modifier.clickable` ya fusiona a los descendientes, así que no se repitió `semantics(mergeDescendants = true)` en ellas; se aplicó donde sí cambia algo, el resumen de Mi portafolio, que no se toca y cuyos hijos no llevan testTag. Quedaron sin fusionar la cabecera de Movimientos de cuenta (su hijo es `cuenta_saldo`) y `LabeledRow` (no es de las listas pedidas y la usan muchas pantallas). En Mercado el rol va en `StockRowBody`, que comparten los dos caminos de actualización: se ven y se miden igual. Dónde: `ListRowsAccessibilityTest`.
  - **Fuente al 200 %.** Inicio · Cuentas no necesitó cambios. En las filas de movimientos, a ese tamaño la descripción quedaba en una palabra con puntos suspensivos y la fecha se partía a mitad del año: `MovementRow` ahora, desde el 150 %, pasa el monto debajo de la fecha y da tres líneas a la descripción (la más larga de los fixtures entra completa). A tamaño normal no cambia nada. Alternativas descartadas: dos líneas siempre (cambia la altura de las filas a tamaño normal) y medir con `SubcomposeLayout` (un costo por fila en una lista).
  - **Volver arriba.** En `PagedMovementList`, así lo tienen Inicio · Movimientos y Movimientos de cuenta: un botón flotante pequeño, visible con `firstVisibleItemIndex > 0` leído con `derivedStateOf`, que hace `animateScrollToItem(0)`. La raíz del componente pasó a ser un `Box` con el `modifier` de quien lo llama y la lista adentro; `movimientos_lista` sigue en el `LazyColumn`. Se sumó espacio al final de la lista (`sizes.floatingButtonClearance`) para que la última fila suba por encima del botón; no cambió ningún golden. Su estado es el scroll, que la lista ya guardaba.
  - **Efecto de ciclo de vida.** En Seguridad: `LifecycleResumeEffect` avisa `ScreenResumed` y el ViewModel vuelve a leer el estado de la huella, que cambia fuera de la app (Ajustes). Es una lectura local, sin peticiones, y no repite la marca `seguridad`. El primer `ON_RESUME` no lee (la carga inicial ya lo hizo) y un cambio en curso cancela la lectura pendiente. `onPauseOrDispose` queda vacío: no hay nada que soltar. Alternativas descartadas: no poner ninguno, y mover la carga inicial al primer `ON_RESUME` (habría retrasado la marca). La oferta de huella y Login no se tocaron.
  - **Clase Java (T5).** `CustomerCodeNormalizer` (`legacy/customer/domain/`): quita espacios, guiones y puntos y pasa los dígitos a ASCII; reemplaza al `trim()` de `CustomerCodePresenter`. El campo usa teclado numérico, que filtra lo tecleado y lo pegado, pero no el texto puesto por código (autocompletado, accesibilidad), como muestra `CustomerCodeFragmentTest`. Es un método estático sin `@Inject`, para no depender de cómo KSP procesa fuentes Java; su test está en Kotlin, que es quien la usa. Kover la mide; la única línea sin cubrir es el constructor privado.
- **Bloque 2B.** El deep link (T3). Todo vive en `navigation/` (`deeplink/`, `AppShellViewModel`, `CarteraApp`, `AppNavDisplay`), `MainActivity` y el manifest de `main`.
  - **Qué se acepta.** `DeepLinkResolver` es una clase pura (`java.net.URI`, sin `android.net.Uri`) que valida y traduce a la NavKey con la tabla `DeepLinkDestination`. Pasa solo `cartera://movements/<id>` escrito tal cual: esquema y host exactos (las mayúsculas no pasan), la autoridad es solo el host (sin usuario ni puerto), sin query ni fragmento (tampoco vacíos, `?` o `#` sueltos), un solo segmento y sin caracteres codificados (se mira la ruta cruda). El id es `MOV-\d{3}-[A-Z]?\d{4}`, de punta a punta: los de los fixtures (`MOV-001-0001`) y los que crean las operaciones, con su letra (`MOV-002-T0001`, `-O`, `-X`, `-P`). La letra quedó abierta a `[A-Z]` para no rechazar un tipo de operación que el backend sume después. Alternativas descartadas: una sola expresión regular sobre el enlace entero (no deja sumar destinos) y `android.net.Uri` (no es pura y perdona más).
  - **"Sin extras".** Se leyó como "el enlace no trae nada más, y la app no lee los extras del Intent": `incomingLink()` solo mira la acción `VIEW` y el texto del dato. No se rechaza un Intent por traer extras, porque navegadores y lanzadores agregan los suyos. Alternativa descartada: rechazar todo Intent con extras.
  - **Datos del Detalle.** `MovementDetailNavKey` solo pide el id: no hizo falta pedir nada más ni tocar el contrato. Un id bien formado que no existe llega al Detalle y muestra su `NOT_FOUND`.
  - **Dónde vive el pendiente y qué pasa si el proceso muere.** En `AppShellViewModel`, dentro de `SavedStateHandle`, como el texto del enlace ya validado; al leerlo se valida otra vez. **Sobrevive a la recreación de la vista y a la muerte del proceso**: la pila también se restaura (`rememberNavBackStack`), así que quien esperaba en Login vuelve a Login con su enlace, y como el token no sobrevive, siempre pasa por el login. Un enlace ya abierto se borra de lo guardado en el mismo momento, así que restaurar no lo repite. Alternativa descartada: guardarlo solo en memoria (se perdería justo cuando la persona sale de la app a buscar su clave).
  - **Cuándo se abre.** "La entrada terminó" es "Home está en la pila", no "hay token": después del login pueden faltar Términos, Onboarding y la oferta de huella. `PendingLinkEffect`, en `CarteraApp`, apila el pendiente cuando Home está en la pila y avisa `PendingLinkOpened`; es el mismo camino para el enlace que esperaba y para el que llega con la app en Home. Sin enlace pendiente el efecto no lee la pila, y la entrada queda como estaba. Consecuencia anotada: al terminar la entrada, Home entra a la pila un frame antes que el Detalle, así que empieza a cargar debajo (sus peticiones de siempre) y al volver ya está cargado. Alternativa descartada: apilar el Detalle en cada callback de la entrada (cuatro sitios en `AppNavDisplay`, más otro camino para `onNewIntent`).
  - **Con la app abierta, se apila sobre lo que haya**, no se vuelve a Home: no se pierde un formulario a medias. Si ese Detalle ya está en la pila, `bringToTop` vuelve a él en vez de repetir la clave. Un enlace válido nuevo reemplaza al que esperaba; uno inválido no lo toca.
  - **Qué lo descarta.** Cerrar sesión y rechazar los Términos (`AppNavDisplay` avisa `onSessionEnd`, que llega como `SessionEnded`) y confirmar el modal de sesión expirada. Alternativa descartada: que `SessionRepository` exponga si hay sesión y el ViewModel lo observe (cambia el dominio de la sesión por un solo caso).
  - **Una sola entrega por enlace.** `MainActivity` entrega el enlace en `onCreate` solo si no es una recreación (`savedInstanceState == null`) y en `onNewIntent`; `incomingLink()` ignora el Intent que el sistema repite al abrir la app desde Recientes (`FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`).
  - **`launchMode="singleTop"` en `MainActivity`.** Sin él `onNewIntent` no llega: un enlace con la app abierta crearía otra `MainActivity` encima, con su propio login. Es lo único que cambia en el manifest además del filtro. Alternativa descartada: `singleTask`, que al volver desde el ícono con `LegacyActivity` encima la cerraría (cambia un recorrido que hoy existe). Límite conocido: con `LegacyActivity` encima (Servicios clásicos), un enlace abre una segunda `MainActivity`, que pide login; no se resolvió aquí.
  - **Lint.** El filtro declara `scheme` y `host` en dos `<data>`, como recomienda Lint; no avisó nada por el esquema propio y no hizo falta ningún `tools:ignore`.
  - **Tests.** `DeepLinkResolverTest` (enlaces completos, válidos e inválidos), `AppShellViewModelTest` (el pendiente y su restauración), `PendingLinkEffectTest` (la pila en cada caso, con el ViewModel real, la recreación de la vista y la muerte del proceso), `BackStacksTest` (`bringToTop`), `IncomingLinkTest` y `DeepLinkManifestTest` (un solo filtro `VIEW`, en `MainActivity`, y la app entiende lo que ese filtro deja pasar). Sin test: las líneas de `MainActivity` y de `AppNavDisplay` que conectan lo anterior, porque levantar esa Activity en la JVM pide `hilt-android-testing`, que el proyecto no usa.
- **Bloque 3A.** Room y la caché del historial (U5). DataStore y "ocultar saldos" (U6) quedan para el 3B.
  - **Room 3.0.3, grupo `androidx.room3`.** Es la última estable de Room y la que el alcance pide comprobar: resuelve y compila con Kotlin 2.4.21, KSP 2.3.13 y AGP 9.5.1 (`room3-compiler` usa KSP2; el plugin `androidx.room3` exporta el esquema). Alternativa descartada: Room 2.8.5 (`androidx.room`), la línea anterior, que sigue publicándose. Lo que cambia frente a las recetas escritas para Room 2: el paquete es `androidx.room3`, la extensión de Gradle es `room3 { schemaDirectory(...) }`, los conversores son `@ColumnTypeConverter(s)`, una `Migration` recibe un `SQLiteConnection` y es `suspend`, y `MigrationTestHelper` pide el archivo y el driver y sus funciones son `suspend`. Sin driver configurado usa `AndroidSQLiteDriver` (el SQLite de la plataforma), de `androidx.sqlite` 2.7.1, que `room3-runtime` expone como dependencia `api`: por eso `Migrations.kt` y el test de la migración lo importan sin una entrada propia en el catálogo. Dónde: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`.
  - **Quién aplica la regla.** La vigencia es una clase pura de dominio con el `Clock` (`PriceHistoryFreshness`); quien decide con ella si pide es el repositorio, dueño de lo guardado, como `RemoteAccountRepository` con su revisión; el use case nuevo (`ObservePriceHistoryUseCase`) reparte: 1D al camino de siempre y los rangos largos al repositorio. Alternativa descartada: un repositorio que solo guarda y refresca, con toda la secuencia en el use case (el perfil pone la caché y su tiempo de vida en el repositorio). `GetPriceHistoryUseCase` se conserva: es el camino de 1D y el use case nuevo lo llama.
  - **`PriceHistoryLoad`, con `Loading` solo si no hay nada que mostrar.** El ViewModel ya no pone el gráfico en carga al elegir un rango: lo hace cuando el use case lo dice. Así lo guardado se dibuja sin pasar por la carga. Consecuencia: en 1D la carga sigue saliendo en el mismo instante que antes; en un rango largo sin nada guardado sale después de leer la base (milisegundos), y hasta entonces queda el gráfico anterior. Alternativa descartada: poner siempre la carga y quitarla al leer lo guardado (un parpadeo en cada cambio de rango).
  - **Lo nuevo llega por la lectura de la base.** El repositorio recolecta la lectura del DAO (`Flow`) y, cuando pide, escribe en la base y espera la fila nueva por esa misma lectura (`transformWhile`, que termina el flujo cuando ya no queda nada por llegar). Lleva `distinctUntilChanged` porque Room vuelve a emitir con cualquier escritura en la tabla. Alternativa descartada: leer una vez con `first()` y emitir la respuesta del servidor (más corto, pero la pantalla dejaría de leer de la base).
  - **Se guarda con la clave pedida**, no con el símbolo y el rango que diga la respuesta: un mock del contrato (Prism) responde siempre el mismo ejemplo, y con la clave de la respuesta la lectura esperaría una fila que nunca llega.
  - **La marca.** Cada historial que se dibuja sube `contentVersion`, como ya decía la regla ("con cada carga o refresco correcto"): elegir un rango avisa `accion_detalle` una vez, igual que hoy, y un rango guardado ya vencido avisa otra vez cuando llega lo que lo reemplaza. Alternativa descartada: no subirla con el reemplazo (el contenido cambió y nadie se enteraría).
  - **Una fila por símbolo y rango, con los puntos en una columna JSON** (`PricePointsConverter`, con kotlinx.serialization, que ya estaba). El historial se lee y se reemplaza entero y nunca se consulta por punto, y `@Upsert` de una fila lo reemplaza de una vez. Alternativa descartada: una tabla de puntos (365 filas para un 1A de los fixtures, una transacción para reemplazar y una relación con clave compuesta). Lo que se pierde: Room no detecta un cambio en la forma de ese JSON; `AGENTS.md` avisa que también exige subir la versión. Montos y fechas van como texto, para no perder decimales ni el desfase horario.
  - **Qué es la versión 1.** El mismo esquema sin `saved_at`. Su JSON se generó compilando la entidad sin esa columna, antes de agregarla; ninguna instalación tuvo esa versión. `MIGRATION_1_2` agrega la columna con 0, así que lo que viniera de la 1 cuenta como vencido: se muestra y se vuelve a pedir. La hora se guarda en milisegundos desde 1970.
  - **Una hora de guardado posterior a la actual cuenta como vencida.** Pasa si se corrige el reloj del equipo; sin esto, lo guardado valdría hasta que la hora real lo alcance.
  - **Lo guardado no se descarta al cerrar sesión.** El perfil ata una caché a su sesión, pero este dato es público e igual para cualquier usuario, y la base no guarda nada de la cuenta. Tampoco lo borra `RESET_DATA`, que es del backend. Alternativa descartada: vaciar la tabla en el logout (más código para no proteger nada).
  - **Fuera de los backups y de la copia entre dispositivos** (`backup_rules.xml` y `data_extraction_rules.xml`, con `BackupRulesTest`): es una caché que se vuelve a pedir y restaurarla solo traería datos vencidos. Alternativa descartada: dejarla entrar (no hay nada sensible, pero tampoco nada que valga la cuota).
  - **Los esquemas viajan como assets de debug.** `MigrationTestHelper` los lee de los assets, y los tests de la JVM usan los assets ya mezclados de la variante debug (`test_config.properties` apunta a `mergeDebugAssets`): los de `src/test` no llegan. Consecuencia: los JSON de `app/schemas/` van dentro del APK de debug, y solo de ese. Alternativa descartada: probar la migración a mano, sin el helper.
  - **Kover.** Lo que genera Room son `PriceHistoryDao_Impl` y `CarteraDatabase_Impl`, que los filtros `*_Impl` y `*_Impl$*` ya dejaban fuera; se anotó en el build y en `AGENTS.md`, sin tocar el umbral. `core/database/` (la clase `@Database`, la migración y el módulo de Hilt) no entra en lo que mide el gate, que es `*.domain.*`, `*.data.*` y los ViewModels: la migración tiene su propio test.
  - **Entidad y DAO públicos**, como los DTO de este proyecto, aunque el perfil los pide `internal`: en un solo módulo `internal` no impide que otro paquete los use. Lo que se cumple es la regla de fondo: solo los tocan `data` y `core/database/`, y el repositorio entrega modelos de dominio.
  - **Tests.** El DAO y el repositorio corren contra la base real en memoria, con las consultas de Room en el dispatcher del test (`setQueryCoroutineContext`), para que el reloj de test y la base compartan el tiempo virtual. El use case y el ViewModel usan el repositorio real sobre `FakePriceHistoryDao`: así los tests que ya existían del Detalle siguen afirmando las mismas peticiones sin cambiar una línea de sus aserciones. `FakeMarketRepository` suma `historyGate`, para ver qué muestra la pantalla mientras se pide.
- **Bloque 3B.** DataStore y la preferencia "ocultar saldos" (U6).
  - **DataStore Preferences 1.3.0**, la última estable: resuelve y compila con Kotlin 2.4.21, KSP 2.3.13 y AGP 9.5.1, y pasa R8 en la variante demo con sus propias reglas. Solo `datastore-preferences`. Alternativa descartada: Proto DataStore, que pide un esquema y un plugin para un solo booleano. Dónde: `gradle/libs.versions.toml`, `app/build.gradle.kts`.
  - **Vive en `core/`**, no en una feature: la usan `home` (Más, Inicio y Cambio), `movements`, `order` y `legacy`. Dominio en `core/domain/preferences/` (`DisplayPreferencesRepository`, `ObserveBalancesHiddenUseCase` y `SetBalancesHiddenUseCase`) y datos en `core/data/preferences/` (`source/local/DisplayPreferencesLocalSource`, `DataStoreDisplayPreferencesRepository` y `di/PreferencesModule`). El archivo es `cartera_preferences` y hoy tiene una clave, `balances_hidden`. El `DataStore` es un singleton de Hilt, sin calificador porque es el único.
  - **Entra en los backups y en la copia entre dispositivos.** No es sensible y es una elección de la persona: quien la encendió espera encontrarla encendida al restaurar. Alternativa descartada: dejarla fuera, como la base local (aquella es una caché que se vuelve a pedir; esto no se puede volver a pedir). `BackupRulesTest` fija que ninguna regla deja fuera nada bajo `files/`, y los dos XML lo anotan.
  - **Qué pasa si el archivo falla.** Corrupto: se reemplaza por uno vacío (`ReplaceFileCorruptionHandler`). No se puede leer (`IOException`): cuenta como sin preferencias, es decir, apagada. No se puede escribir (`IOException`): lo guardado no cambia y no se avisa; el interruptor, que refleja lo guardado, se queda donde estaba. Cualquier otro fallo se relanza. Alternativas descartadas: dejar pasar la `IOException` (cerraría la app desde el `viewModelScope`) y un aviso transitorio en Más (la pantalla no tiene snackbar y el alcance no lo pide).
  - **El interruptor refleja lo guardado.** `MoreViewModel` guarda y espera a que la preferencia observada cambie; no mueve el interruptor por su cuenta. Alternativa descartada: moverlo antes de guardar (dos fuentes de verdad y un interruptor que miente si la escritura falla).
  - **Cada pantalla la observa en su ViewModel** y la deja en su `UiState` (`balancesHidden`): Inicio, Movimientos de cuenta, el formulario de órdenes y Cambio (los dos por el selector), Más y Servicios clásicos. Es una recolección aparte de la carga: un cambio no pide nada ni sube `contentVersion`. En órdenes y Cambio va dentro del mismo `channelFlow` que los precios, así que solo corre mientras la pantalla se ve. `AccountsSheet` la recibe como parámetro obligatorio, para que quien lo reutilice no la olvide. Alternativas descartadas: un `CompositionLocal` desde la raíz (estado fuera del `UiState` y sin tests de ViewModel) y un ViewModel propio del selector (el perfil los admite solo por pantalla).
  - **Hasta leer la preferencia, los saldos cuentan como ocultos** en Inicio y en Movimientos de cuenta: su ViewModel arranca con `balancesHidden = true` (el valor por defecto del `UiState` sigue siendo `false`, que es el de los previews y los goldens). La carga y la marca no esperan a la preferencia. Alternativas descartadas: arrancar con los saldos visibles (si las cuentas llegan antes que la lectura, se pinta un instante un saldo que la persona pidió ocultar) y retener el contenido hasta leerla (cambiaría cuándo sale la marca).
  - **La máscara es un texto de recursos.** En la cabecera de la cuenta y en `:legacy`, `••••`. En las listas (Inicio y el selector) conserva el símbolo de la moneda (`S/ ••••`), porque sin el monto es lo único que dice en qué moneda está cada cuenta, y el selector de Cambio se usa justamente para elegir por moneda. Alternativa descartada: `••••` a secas en todas partes. Usa el mismo estilo de texto que el saldo, así que el alto de la fila no cambia; los tests de UI comparan el alto antes y después.
  - **Qué no se enmascara.** U6 nombra cuatro lugares y solo esos cambian. Siguen mostrando saldos: la cuenta elegida en el formulario de órdenes y en Cambio ("Saldo: …"), la lista de origen de Transferir (es propia, no usa `AccountsSheet`) y los saldos de las pantallas de resultado. Tampoco cambian los montos de los movimientos, los totales ni los avisos de saldo insuficiente.
  - **La entrada del contrato es un tipo, `LegacyInput(balancesVisible)`,** y no un `Boolean` suelto: el contrato puede sumar campos sin volver a cambiar de firma. Va en positivo, por lo que el módulo hace con él. Viaja como extra del Intent; `LegacyContract.inputOf` (interno) lo lee, y sin el extra los saldos se muestran, que es lo que el módulo hacía antes de tener entrada.
  - **`:legacy` la conserva con el flujo.** `LegacyActivity` la entrega a `PaymentFlow.start` (el parámetro vale `true` por defecto, así los tests que ya empezaban un flujo no cambian) y queda en `PaymentFlow.balancesVisible`, que es `@ActivityRetainedScoped`: sobrevive a la rotación. **Si la Activity se recrea en otro proceso, se cierra**, como ya hacía (el flujo vuelve sin empezar), y la apertura siguiente lleva la preferencia de ese momento; no hizo falta guardarla en el estado de la Activity. Alternativa descartada: releer el Intent en cada `onCreate` (el Intent sobrevive, pero lo elegido no, y la Activity se cierra igual).
  - **Cuenta y resumen.** `AccountPresenter` lee `flow.balancesVisible` al armar las opciones y, con los saldos ocultos, deja `AccountOption.balanceLabel` en `null`: el saldo no llega a la vista. `AccountFragment` pinta `legacy_balance_hidden` en su lugar. Alternativa descartada: un indicador en el `ViewState` con el saldo intacto (la vista tendría un dato que no debe mostrar). El aviso de saldo insuficiente sigue saliendo: no muestra el saldo.
  - **Tests.** La fuente local y el repositorio, con un DataStore real sobre un archivo temporal (`preferencesStore`), incluido que otro DataStore sobre el mismo archivo lee lo guardado, que es lo que pasa tras la muerte del proceso; los fallos de lectura y de escritura, con un `DataStore` de prueba escrito a mano (`BrokenStore`). El resto usa `FakeDisplayPreferencesRepository`, que con `initial = null` no emite hasta el primer cambio y sirve para probar el rato en que la preferencia todavía no se leyó. `LegacyViewModelTest` suma `MainDispatcherRule` porque el ViewModel ahora usa `viewModelScope`. Sin test, como antes: la línea de `LegacyActivity` que entrega la entrada al flujo (levantar esa Activity pide `hilt-android-testing`).
