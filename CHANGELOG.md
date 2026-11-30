# Changelog — Cartera

> Todos los cambios notables de este proyecto están documentados aquí.
> Formato basado en [Keep a Changelog](https://keepachangelog.com/es/1.1.0/).

---

## [Unreleased]

### Corregido

- Debug alcanza `10.0.2.2` en Android 17: el manifest compartido declara `ACCESS_LOCAL_NETWORK` (se concede con `adb shell pm grant`), necesario para apuntar la app a un mock del contrato en la máquina anfitriona.

### Added
- Proyecto inicializado a partir de [ScaffoldingAndroidCompose](https://github.com/hacybeyker/ScaffoldingAndroidCompose)
- Documento de alcance de la fase 1 (`docs/ALCANCE-FASE-1.md`).
- Documento de alcance de la fase 2 (`docs/ALCANCE-FASE-2.md`).
- Documento de alcance de la fase 3 (`docs/ALCANCE-FASE-3.md`).
- Documento de alcance de la fase 4 (`docs/ALCANCE-FASE-4.md`).
- Documento de alcance de la fase 5 (`docs/ALCANCE-FASE-5.md`).
- Licencia MIT.
- Contrato de la API en OpenAPI 3.1 (`api/openapi.yaml`), con errores RFC 9457 y la regla de transferencia.
- Fixtures de la usuaria de prueba, sus tres cuentas y sus movimientos, con un generador de semilla fija (`api/tools/`).
- Backend embebido para debug y demo: login con JWT, cuentas, movimientos paginados por cursor, detalle, desglose, transferencias con `Idempotency-Key` y `POST /_demo/reset`.
- Escenarios de red por cabecera en el backend embebido: latencia, tasa y tipo de fallo, TTL de la sesión y backend caído.
- Variante `demo`: hereda de release, es `profileable` y se firma con la clave debug.
- Dependencias de red: Retrofit 3, OkHttp 5 y `kotlinx-serialization-json`.
- Cliente HTTP de la API: servicios Retrofit, DTO del contrato, errores RFC 9457 tipados, token Bearer en memoria y `BASE_URL` y timeouts en BuildConfig.
- Escenarios de demo controlables por adb (`SET_SCENARIO`, `RESET_DATA`) y por los argumentos de `launchApp` de Maestro, guardados en el dispositivo.
- README con el usuario de prueba y cómo cambiar los escenarios.
- Splash que pide la configuración de la app, con Reintentar ante un error o el backend caído.
- Login con usuario y contraseña (mostrar u ocultar): credenciales incorrectas bajo el formulario y errores de red en un modal.
- Términos y condiciones, que reaparecen cuando cambia su versión, y onboarding de tres páginas que se ve una vez por instalación.
- Sesión en memoria y modal "Tu sesión expiró" ante cualquier llamada autenticada que responda `SESSION_EXPIRED` o `UNAUTHORIZED`.
- Estados y modales comunes (carga, error con Reintentar, progreso bloqueante, error y confirmación) con testTags expuestos como `resource-id`.
- Punto de extensión para las marcas de contenido visible de cada pantalla.
- Home con barra inferior Inicio · Mercado · Cambio · Más, donde cada tab conserva su estado.
- Inicio con saludo y tabs Cuentas · Movimientos: saldo por cuenta y movimientos de todas las cuentas, paginados por cursor.
- Movimientos de cada cuenta, detalle del movimiento y desglose con su ilustración de categoría.
- Paginación con fila de Reintentar cuando falla la carga de más, sin perder lo ya cargado.
- Más: nombre, Servicios clásicos (próximamente), Cerrar sesión con confirmación y Versión.
- Pantalla Escenario en debug y demo, oculta tras 7 toques en Versión, con Guardar, Valores por defecto y Restablecer datos.
- Transferencia: formulario con validación en el cliente, confirmación con progreso bloqueante y resultado con el n.º de operación y el nuevo saldo.
- Reintentar una transferencia reenvía la misma `Idempotency-Key`, así nunca se cobra dos veces.
- Modales propios para saldo insuficiente, destino inexistente y monedas distintas, y errores de validación por campo.
- Confirmaciones para salir del formulario con datos y para cancelar en la confirmación.
- Interruptores del cliente, apagados al inicio y con el mismo nombre en BuildConfig, en el escenario, adb, launchApp y la pantalla Escenario: página completa de movimientos (`movements_full_page`), refresco anticipado de cuentas (`accounts_eager_refresh`) y transición enriquecida del desglose (`breakdown_rich_transition`). Release no los puede encender.
- Interruptores del cliente `quotes_full_refresh` (camino de actualización de Mercado) y `chart_live_path` (camino de dibujo del gráfico del Detalle de acción), apagados al inicio y con el mismo nombre en BuildConfig, en el escenario, adb, launchApp y la pantalla Escenario. Los dos caminos de cada uno se ven igual. Release no los puede encender.
- Ilustraciones de categoría en `drawable-nodpi`, para la transición enriquecida del desglose.
- Caché de cuentas en memoria: el formulario la reutiliza y una transferencia la invalida, así al volver al inicio se piden las cuentas una sola vez.
- Contrato de mercado, portafolio, órdenes, cambio de divisas e ingreso con huella en `api/openapi.yaml`, con sus reglas de negocio, los códigos `INSUFFICIENT_HOLDINGS`, `QUOTE_EXPIRED` e `INVALID_DEVICE` y las cabeceras `X-Demo-Tick-Ms`, `X-Demo-Stream-Drop-S` y `X-Demo-Quote-Ttl-S`.
- Fixtures de mercado con un generador de semilla fija (`api/tools/generate_market.py`): ocho acciones, sus ticks e historiales (1D, 1W, 1M y 1Y), el portafolio de Ana y el tipo de cambio USD/PEN con sus ticks.
- Backend embebido: acciones con precio vigente, detalle e historial; portafolio valorizado; órdenes de compra y venta a mercado en la cuenta en dólares con `Idempotency-Key`; cotizaciones que vencen y cambio entre cuentas propias; registro, ingreso y revocación de huella.
- Escenario: intervalo de ticks (`tick_ms`), corte del canal (`stream_drop_s`) y vigencia de la cotización (`quote_ttl_s`) por adb, launchApp y la pantalla Escenario.
- Canal en vivo `WS /market/stream` en el backend embebido, con su contrato en `api/asyncapi.yaml` (AsyncAPI 3.0): suscripción por símbolo y por par con el valor actual al suscribirse, `quote` y `fx` en cada tick de un reloj de mercado global, cierre 4401 al vencer la sesión, corte de demo con `stream_drop_s` y logs de apertura, suscripción, ticks, corte y cierre en `CarteraBackend`.
- Tab Mercado: cabecera de Mi portafolio con su valor y la variación del día, y las ocho acciones con precio y variación que se actualizan solos por el canal en vivo, fila por fila. Si el canal se cae, aviso "Reconectando…" y los precios quedan en su último valor.
- Cliente del canal en vivo: una sola conexión compartida con suscripciones por símbolo y por par, abierta solo mientras una pantalla con precios se ve, reconexión con espera de 1, 2, 4 y 8 s y modal de sesión expirada ante un 401 en el handshake o un cierre 4401.
- Datos de mercado y portafolio en la app (acciones, detalle, historial por rango y portafolio), con el portafolio recalculado en el cliente con los precios en vivo.
- Detalle de acción: precio en vivo con su variación, gráfico de línea dibujado con el Canvas de Compose y rangos 1D, 1S, 1M y 1A, mínimo y máximo de la serie, datos del día y la tenencia propia con su ganancia o pérdida en vivo. En 1D, el último punto del gráfico sigue al precio.
- Mi portafolio: totales y cada tenencia con cantidad, precio promedio, precio actual, valor de mercado y ganancia o pérdida en vivo; tocar una tenencia abre su detalle.
- Órdenes de compra y venta: Operar en el Detalle de acción abre un bottom sheet con Comprar y Vender (Vender solo con tenencia); formulario con cantidad, cuenta en dólares elegida en un bottom sheet y total estimado en vivo; confirmación con "El precio final puede variar" y progreso bloqueante; resultado con precio ejecutado, total, nuevo saldo y nueva tenencia, y Volver a Mercado.
- Validación de la orden en el cliente (cantidad entera, saldo en una compra y tenencia en una venta), `Idempotency-Key` reutilizada en cada Reintentar y modales propios para saldo y acciones insuficientes.
- Bottom sheet de cuentas reutilizable (`sheet_cuentas`), con alias, número enmascarado y saldo disponible.
- Categoría de movimientos Inversiones (`INVESTMENT`) para los movimientos de las órdenes.
- Tab Cambio: compra y venta de USD/PEN en vivo por el canal, calculadora con monto, sentido (de dólares a soles o al revés), cuentas de origen y destino en el bottom sheet de cuentas (solo las de su moneda) y lo que se recibe en vivo, con la misma regla y el mismo redondeo que el servidor; aviso "Reconectando…" si el canal se cae.
- Bottom sheet "Cómo calculamos el tipo de cambio", con la compra, la venta, cuál se aplica en cada sentido y un ejemplo con la cotización de ahora.
- Confirmación del cambio con la cotización pedida al continuar y su cuenta regresiva; al vencer (por el reloj o por un `QUOTE_EXPIRED` del servidor) ofrece la cotización nueva en un modal, y usarla reinicia la cuenta regresiva con otra `Idempotency-Key`.
- Resultado del cambio con monto debitado, monto acreditado, tipo de cambio y los nuevos saldos de las dos cuentas, y Volver a Cambio; "No pudimos confirmar el cambio" si terminó sin respuesta.
- Validación del cambio en el cliente (monto, saldo, un centavo como mínimo y cuentas de las monedas del sentido), `Idempotency-Key` reutilizada en cada Reintentar y modales propios para saldo insuficiente y monedas que no corresponden.
- Ingreso con huella (`androidx.biometric` 1.1.0): oferta "Ingresa con tu huella" con Activar y Omitir tras el onboarding, una vez por instalación y solo si el dispositivo tiene una huella registrada y no está registrado.
- Registro del dispositivo: el diálogo de huella del sistema autoriza una clave AES del Android Keystore que exige la huella en cada uso y se invalida con una huella nueva; se guarda solo el `deviceToken` cifrado. Cancelar el diálogo no llama al servidor ni guarda nada.
- "Ingresar con huella" en Login cuando el dispositivo está registrado: la misma sesión en memoria que el login con clave, con Términos y Onboarding si corresponden. Si el servidor ya no reconoce el dispositivo (`INVALID_DEVICE`) o se registró una huella nueva, se borra lo guardado, se oculta el botón y se explica bajo el formulario.
- El backend embebido guarda los dispositivos registrados para ingresar con huella en el dispositivo, así el ingreso con huella funciona tras un arranque en frío; RESET_DATA y `DELETE /auth/biometric` también los borran.
- Pantalla Seguridad, desde Más, con el interruptor "Ingresar con huella": activarlo registra el dispositivo y desactivarlo lo revoca (`DELETE /auth/biometric`) y borra el token y la clave; sin huella en el dispositivo queda deshabilitado con su explicación.
- Menú lateral en Home, abierto con el botón de la barra de Inicio: Mi portafolio, Cambio (elige el tab), Seguridad, Ayuda (próximamente) y Cerrar sesión con la misma confirmación que Más. Se cierra deslizando, tocando fuera o con Atrás.
- Coach marks la primera vez que se entra a Home: tres pasos (Transferir, el tab Mercado y el botón del menú) que resaltan cada elemento, con Siguiente, Entendido en el último y Omitir. Se ven una vez por instalación.
- Módulo `:legacy` (Android library con Fragments, XML con ViewBinding, AppCompat, Material Components, RxJava 3 e Hilt) con `LegacyActivity`, del que depende `app`.
- `LegacyContract` y `LegacyResult`: el punto de entrada a `:legacy`, con un resultado tipado.
- Interfaces propias de `:legacy` para la sesión, la URL base, el aviso de sesión expirada y las marcas de contenido visible, que `app` conecta con Hilt (`feature/legacy/`).
- Goldens de Views de Roborazzi, en claro y oscuro, para `:legacy` (`legacy/src/test/screenshots/`).
- Contrato del pago de servicios en `api/openapi.yaml`: `GET /billers`, `GET /billers/{billerId}/debts` (con `includeHistory`), `POST /bill-payments` con `Idempotency-Key` y clave de operaciones, y `GET /bill-payments/{paymentId}/voucher` (HTML), con los códigos `BILLER_NOT_FOUND`, `CUSTOMER_NOT_FOUND`, `PAYMENT_NOT_FOUND`, `INVALID_PIN` y `DEBT_ALREADY_PAID`.
- Fixtures del pago de servicios con un generador de semilla fija (`api/tools/generate_billers.py`): veinte empresas por rubro, cuatro con clientes y recibos de referencia, el histórico de 24 meses de Luz del Norte y la clave de operaciones de Ana (`operationsPin`).
- Backend embebido: `BillDesk` con empresas, recibos pendientes, pago de recibos con clave de operaciones, saldo e idempotencia (movimiento `SERVICES` "Pago de <empresa>" y operaciones desde 80000001) y constancia HTML sin ids ni scripts.
- Escenario: ids de endpoint `billers`, `biller_debts`, `bill_payments` y `bill_voucher` con latencia y fallos por endpoint, y la semilla del teclado de la clave (`pin_pad_seed`) por adb, launchApp y la pantalla Escenario; el cliente la lee con `PinPadSeed`.
- Pago de servicios en `:legacy` (MVP con RxJava 3, Fragments y XML): Empresas con buscador en el servidor y lista por rubro, Código de cliente con su validación de formato, Recibos pendientes con casillas y total exacto, y Cuenta y resumen con cuentas en soles; errores de red y del servidor en un diálogo de AppCompat con Reintentar y Cancelar.
- Red propia de `:legacy` (Retrofit con `adapter-rxjava3` y `kotlinx-serialization`) sobre el cliente HTTP de la app, que `app` entrega con `LegacyHttpClient`: sus llamadas llevan el token y pasan por los interceptores del escenario. Un 401 cierra la Activity y abre el modal de sesión expirada.
- Marcas de contenido visible `legacy_empresas` y `legacy_recibos`, y goldens de cada pantalla de `:legacy` en claro y oscuro.
- Interruptores del cliente `billers_full_rebind` (camino del buscador de Empresas) y `debts_main_decode` (camino de carga de los Recibos pendientes), apagados al inicio y con el mismo nombre en BuildConfig, en el escenario, adb, launchApp y la pantalla Escenario. `:legacy` los consulta por `LegacyFeatureFlags`, que `app` conecta con Hilt. Los dos caminos de cada uno se ven igual. Release no los puede encender.
- Clave de operaciones en `:legacy`: teclado de cuatro dígitos sin ids (`PinPadView`, dibujado con Canvas; cada tecla es un nodo virtual de accesibilidad que solo expone su texto y el clic) cuyo orden sale de la semilla del escenario `pin_pad_seed` (0 = fijo; otra semilla, una permutación determinista) y se reordena tras una clave incorrecta. El cuarto dígito envía el pago (`POST /bill-payments`) con una `Idempotency-Key` nueva por intento; Reintentar tras un error de red o del servidor reenvía la misma orden. Diálogos para saldo insuficiente, recibo ya pagado y otros rechazos.
- Constancia en `:legacy`: la constancia HTML del pago en un `WebView` sin id (sin JavaScript, archivos, contenido, red ni zoom) con su marca `legacy_constancia` tras `onPageFinished`, y Finalizar; Atrás equivale a Finalizar y la Constancia queda como única pantalla.
- `LegacyResult.Paid`: al volver de un pago, Servicios clásicos invalida las cuentas (`AccountChanges`) y Más, Inicio y las pantallas con saldos vuelven a pedirlas una sola vez.
- Goldens de la Clave (orden fijo, con dos dígitos, con la semilla 7, con error y teclado reordenado, enviando) y de la Constancia (cargando, con Finalizar y sin constancia).
- Contrato `1.0.0` en SemVer para `openapi.yaml` y `asyncapi.yaml`, con `api/CHANGELOG.md` (qué es MAJOR, MINOR y PATCH para este contrato y qué trae la primera versión), `servers` con el backend embebido y un servidor de ejemplo sin desplegar, contacto y licencia, y una descripción en cada operación.
- Ejemplos con nombre en cada respuesta del contrato (de éxito y de error), tomados de los fixtures: un mock generado solo desde el contrato (Prism) devuelve los mismos datos que el backend embebido.
- `docs/CONTRATO.md`: guía para implementar el servidor en NestJS, Spring o Node (JWT, errores RFC 9457, cursores, idempotencia, reglas de negocio, canal en vivo, qué es solo de demo, `api/fixtures/` como semilla y cómo probar con Prism).
- Lint de los contratos con Spectral (`.spectral.yaml`, `spectral:oas` y `spectral:asyncapi`, cero problemas) en un job `contract` del CI, independiente de los demás.
- Tests de contrato en la JVM (`demo/contract/`, con `openapi-request-validator-core` 3.0.0, solo en tests): validan las respuestas del backend embebido y los ejemplos contra los esquemas de `openapi.yaml`, incluida la constancia `text/html`, y los campos que el esquema no declara.
- Propiedad de Gradle `cartera.baseUrl`: cambia `BASE_URL` solo en debug (la URL debe terminar en `/`, o el build falla) para correr la app contra un mock del contrato desde el emulador (`http://10.0.2.2:4010/`).
- Unidad `cartera-kit` (`kit/`): una librería de Kotlin puro con su propio build de Gradle, su versión y su changelog, publicada como `com.hacybeyker.cartera:cartera-kit` 1.0.0 en `maven-repo/`, un repositorio Maven de archivos versionado en el repo. Se verifica con `./gradlew -p kit check` y se publica con `./gradlew -p kit publish`.
- `local-modules.properties`: con `cartera-kit=true` el build toma `kit/` en fuente en vez del artefacto publicado; se versiona en `false`.
- Detalle de movimiento: **Copiar** junto al n.º de operación, que lo deja en el portapapeles y muestra unos segundos el aviso "Número de operación copiado" al pie de la pantalla.
- Botón **Volver arriba** en las listas de movimientos (Inicio y cada cuenta): aparece cuando la primera fila ya no se ve y lleva la lista al inicio.
- Accesibilidad: las filas que se tocan en las listas (movimientos, cuentas, opciones de Más, acciones, Mi portafolio y tenencias) se anuncian como un botón, y el resumen de Mi portafolio se lee de una vez.
- Goldens de Inicio y de las listas de movimientos con la fuente del sistema al 200 %.
- Servicios clásicos acepta el código de cliente con los espacios, guiones y puntos con que viene en el recibo: se quitan antes de validarlo y de enviarlo. La regla vive en una clase Java de `:legacy` (`CustomerCodeNormalizer`), la primera del proyecto.
- `suspendRunCatching` (`core/common/`), el `runCatching` del código `suspend` que deja pasar la cancelación.
- Tests de secuencia con Turbine sobre el canal en vivo: el estado al caer y reconectar, y los precios de un símbolo antes y después de la reconexión.
- Enlace `cartera://movements/<id>`: abre el Detalle de ese movimiento sobre Home. Sin sesión espera a que termine la entrada (login y, si tocan, Términos, Onboarding y la oferta de huella); con la app en Home o más adentro se apila en el momento. Se abre una sola vez, y cerrar sesión descarta el que esperaba.
- Detalle de acción: el historial de los rangos 1S, 1M y 1A se guarda en el dispositivo y se vuelve a pedir cuando vence (1S, una hora; 1M, seis horas; 1A, veinticuatro horas). Mientras vale, volver a ese rango dibuja el gráfico al instante y sin red; vencido, se ve lo guardado mientras llega lo nuevo, y si la petición falla se queda lo guardado. 1D se pide siempre.
- Base local con Room 3 (`cartera.db`): esquema versionado en `app/schemas/`, migraciones explícitas con su test y fuera de los respaldos del dispositivo. Guarda solo datos públicos de mercado.
- Más: interruptor **Ocultar saldos**, apagado por defecto. Con él encendido, el saldo de cada cuenta se reemplaza por una máscara en Inicio, en la cabecera de Movimientos de cuenta, en el selector de cuentas (Cambio y órdenes) y en Cuenta y resumen de Servicios clásicos; los montos de los movimientos no cambian. Se guarda en el dispositivo y sigue como se dejó al cerrar la app o la sesión.
- Preferencias con DataStore Preferences 1.3.0 (`cartera_preferences`), para "Ocultar saldos". Lo que ya se guardaba en SharedPreferences sigue ahí.
- Interruptores del cliente `storage_eager_open` (camino de apertura del almacenamiento local al abrir la app), `stock_detail_staged_load` (camino de carga del Detalle de acción) y `exchange_direct_start` (camino de inicio del cambio de divisas, al tocar Continuar en Cambio), apagados al inicio y con el mismo nombre en BuildConfig, en el escenario, adb, launchApp y la pantalla Escenario. Los dos caminos de cada uno piden lo mismo y terminan en la misma pantalla. El primero se lee una vez, al abrir la app; los otros dos, en cada uso. Release no los puede encender.
- Interruptores del cliente `session_watch_one_shot` (camino de escucha del aviso de sesión expirada en Servicios clásicos), `portfolio_reuse_window` (camino de carga de Mi portafolio) y `account_resume_load` (camino de carga de Cuenta y resumen, en Servicios clásicos), apagados al inicio y con el mismo nombre en BuildConfig, en el escenario, adb, launchApp y la pantalla Escenario. Con cualquiera de sus dos caminos cada pantalla termina igual. Se leen al usarse: al abrir Servicios clásicos, en cada carga de Mi portafolio y cada vez que Cuenta y resumen queda a la vista. Release no los puede encender.

### Changed
- Actualiza dependencias: Lifecycle 2.11.1, Navigation 3 1.2.2, detekt 2.0.0-alpha.7 y Roborazzi 1.80.0.
- La fábrica de `Idempotency-Key` deja de estar copiada en `app` y en `:legacy` y pasa a `cartera-kit`: los dos módulos consumen el artefacto con la versión fijada en `gradle/libs.versions.toml` (`carteraKit`).
- Dependabot ignora `com.hacybeyker.cartera:cartera-kit`, que no está en ningún repositorio público.
- `LegacyContract` recibe una entrada, `LegacyInput(balancesVisible)`: quien abre Servicios clásicos le dice si el módulo muestra los saldos de las cuentas.
- Servicios clásicos se cierra en cuanto una de sus peticiones recibe un 401, también si la pantalla que la hizo ya no está a la vista; antes, ese cierre esperaba a que la persona volviera a esa pantalla o a la petición siguiente.
- Más suma la fila "Ocultar saldos" entre Seguridad y Servicios clásicos.
- Las herramientas de demo se declaran en el manifest de cada variante (`app/src/debug/` y `app/src/demo/`) en vez de en uno compartido en `demoTools`; el permiso `ACCESS_LOCAL_NETWORK` queda solo en debug.
- `AGENTS.md` deja de prohibir que un agente ejecute la app o haga commits, y marca `docs/ALCANCE-*` como lectura vedada para quien investiga la app sin conocer sus casos sembrados.
- Con la fuente del sistema al 150 % o más, la fila de un movimiento muestra el monto debajo de la fecha y la descripción en hasta tres líneas, en vez de recortarla a una palabra y partir la fecha.
- Seguridad vuelve a leer si el dispositivo tiene huella cada vez que la app regresa a primer plano: tras registrar o quitar una huella en Ajustes, el interruptor ya refleja el cambio sin salir de la pantalla.
- El baúl del `deviceToken` (`KeystoreDeviceTokenVault`) decide en un solo lugar qué fallo borra lo guardado: solo uno criptográfico; cualquier otro sigue su camino, como antes.
- `MainActivity` pasa a `singleTop`: un enlace que llega con la app abierta lo recibe la pantalla que ya está, en vez de abrir otra.
- El desglose usa un Crossfade entre sus estados (carga, error y contenido).
- Inicio y Movimientos vuelven a pedir sus datos al mostrarse solo si una transferencia los cambió; Inicio refresca solo las cuentas.
- El tab Mercado deja de ser "Próximamente"; tocar una acción o Mi portafolio lleva al Detalle de acción y a Mi portafolio.
- El aviso "Reconectando…" y la fila etiqueta · valor pasan a componentes compartidos (`core/ui/market/`, `core/designsystem/component/`).
- `ApiCaller` ya no trata cualquier `IllegalArgumentException` como respuesta inválida, solo los errores de lectura de la respuesta.
- Las marcas de contenido visible avisan una vez por cada carga o refresco, no una vez por pantalla.
- `hilt-lifecycle-viewmodel-compose` se declara en el catálogo en vez de llegar transitiva.
- Gradle 9.9.3, AGP 9.5.3, Navigation 3 1.2.1, Compose BOM 2026.11.01, `kotlinx-serialization` 1.13.0, KSP 2.3.14, Robolectric 4.18.1, Roborazzi 1.79.0, el plugin de Sonar 7.6.0.18749 y `actions/setup-java` 6.3.0 en el CI.
- `compileSdk` pasa a 37.1 en `app` y `:legacy`, que exige Compose 1.13 (del BOM 2026.11.01); `targetSdk` sigue en 37.
- La capa de coach marks bloquea los toques sobre Home sin consumirlos: con Compose 1.13, consumirlos cancelaba Siguiente y Omitir.
- Login avisa su marca `login` cuando ya sabe si muestra "Ingresar con huella".
- Tras el onboarding (o tras el login, si ya se vio) puede seguir la oferta de ingreso con huella en vez de Home.
- `MainActivity` pasa a ser una `FragmentActivity`, que `BiometricPrompt` exige.
- El tab Más usa el ícono de tres puntos, para no repetir el del botón del menú lateral.
- Al volver a Home en un tab pedido (tras una orden o un cambio), ese tab se ve desde el primer frame.
- `POST /_demo/reset` también devuelve tenencias, precios, cotizaciones y dispositivos registrados a su estado inicial; con el canal en vivo abierto, no lo cierra y le envía los valores iniciales de lo suscrito.
- La `Idempotency-Key` vale por usuario y por operación: la misma clave en una transferencia y en una orden no se cruza.
- Una orden confirmada, o que terminó sin respuesta o con un error del servidor, invalida las cuentas y el portafolio: Mercado, Mi portafolio y el Detalle de acción vuelven a pedir solo el portafolio al mostrarse, e Inicio solo las cuentas.
- El generador de `Idempotency-Key` pasa a `core/` para compartirlo entre transferencias y órdenes.
- El tab Cambio deja de ser "Próximamente".
- Un cambio confirmado, o que terminó sin respuesta o con un error del servidor, invalida las cuentas: Cambio e Inicio vuelven a pedirlas al mostrarse.
- Servicios clásicos abre `LegacyActivity` en vez de mostrar "Próximamente"; al volver se ve Más.
- `LegacyActivity` abre en Empresas, la primera pantalla del pago de servicios.
- Los gates (ktlint, detekt, Lint, Kover y Roborazzi) y el DoD cubren `:app` y `:legacy`; la configuración común vive en el `build.gradle.kts` raíz.
- Sonar y el CI analizan y publican los reportes de los dos módulos.
- Fragment 1.9.1 llega a `app` por `:legacy`.
- `asyncapi.yaml` pasa a AsyncAPI 3.1.0.
- El `network_security_config` pasa a ser un recurso por variante (`src/main`, `src/demo` y `src/debug`) en vez de uno compartido por debug y demo.
- Las respuestas 404 y 422 del contrato se documentan en línea en cada operación, con su ejemplo, en vez de por una respuesta compartida.

### Removed
- `hilt-navigation-compose`, que ningún import usaba.
- Los íconos `.webp` del launcher por densidad (`mipmap-*dpi`): con minSdk 26 se usa siempre el ícono adaptativo.

### Fixed
- Código de cliente muestra bajo el campo el mensaje de "No encontramos ese código de cliente" al volver desde Recibos pendientes: el estado guardado de la vista ya no borra el error que fija el Presenter.
- Empresas muestra la lista completa desde su primera fila al vaciar el buscador o cambiar la consulta, en vez de conservar el desplazamiento de la lista anterior.
- Tras un error del servidor al confirmar una transferencia, volver al inicio vuelve a pedir las cuentas: el cobro no está descartado.
- Un 401 sin cuerpo RFC 9457 también abre el modal de sesión expirada.
- Un monto o una fecha mal formados en una respuesta se muestran como error del servicio en vez de cerrar la app.

### Security
- Configuración de seguridad de red: sin tráfico en claro, salvo hacia `127.0.0.1` en debug y demo, y hacia `10.0.2.2` (la máquina anfitriona desde el emulador) solo en debug.
- Los enlaces de entrada se validan antes de navegar: solo vale la forma exacta `cartera://movements/<id de movimiento>`, sin query, fragmento ni segmentos de más. Cualquier otro enlace se descarta sin avisar, y ninguno salta el login.
- El `deviceToken` cifrado del ingreso con huella queda fuera de los backups y de la transferencia entre dispositivos; el token de sesión sigue solo en memoria y cerrar sesión no borra el `deviceToken`.
- La preferencia "Ocultar saldos" no es un dato sensible: se guarda sin cifrar y entra en los backups y en la transferencia entre dispositivos.

---

<!-- Ejemplo de entrada:

## [1.0.0] — 2026-11-07

### Added
- Feature X implementada por capas dentro de la feature (domain → data → ui)

### Changed
- Refactor de Z para mejorar legibilidad

### Removed
- Eliminado código obsoleto de A

### Fixed
- Bug Y corregido en la feature Z

-->

[Unreleased]: https://github.com/Hacybeyker/Cartera/compare/v1.0.0...HEAD
