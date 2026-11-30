# Cartera · Alcance de la fase 5

> **Estado:** aprobado el 2026-11-30, con todas las decisiones de la sección 1 · parte de la fase 4 cerrada.
> Fija qué se construye, no cómo se escribe el código.

**Fase 5 en una línea:** Ayuda deja de ser "Próximamente": un centro de ayuda con temas, artículos y búsqueda, una valoración por artículo y un formulario para escribir a soporte, servidos por el backend embebido con endpoints nuevos del contrato.

Siguen vigentes las reglas de las fases 1 a 4 y las de `AGENTS.md`: fixtures como único origen de datos, escenarios por `X-Demo-*`, testTags y marcas de contenido visible, `main` sin nada de demo, Clean Architecture + MVVM con UDF por features, y el DoD de siempre. Si cambia el contrato, cambian juntos el YAML, los fixtures, el backend, `api/CHANGELOG.md` y `docs/CONTRATO.md`.

**Qué no es esta fase:** no siembra casos de rendimiento ni bugs, no suma interruptores del cliente y no toca `:legacy` ni `cartera-kit`.

---

## 1. Decisiones (aprobadas)

| # | Decisión | Por qué |
|---|---|---|
| H1 | Ayuda reemplaza la pantalla "Próximamente" y se sigue abriendo desde el menú lateral (`menu_ayuda`). No se suma otra entrada. | La entrada ya existe y está en los coach marks. |
| H2 | El contenido (temas y artículos) lo sirve el backend, no va dentro de la app. | Se corrige un artículo sin publicar una versión. |
| H3 | La búsqueda la resuelve el servidor, sobre el título y el resumen de cada artículo, sin distinguir mayúsculas ni tildes. El cliente pide desde 3 caracteres y espera 300 ms sin cambios en el texto antes de pedir; con menos de 3 muestra la lista completa. | Un solo lugar decide qué coincide, igual para cualquier cliente. |
| H4 | "¿Te sirvió?" se guarda en el servidor, un voto por persona y artículo; votar otra vez lo reemplaza. El artículo trae el voto de quien lo abre. | La pantalla sabe si ya se votó sin guardar nada en el dispositivo. |
| H5 | Escribir a soporte crea una consulta con su `Idempotency-Key` (la fábrica de `cartera-kit`), que se reutiliza en cada Reintentar, como las transferencias. | Un reintento tras un corte no crea dos consultas. |
| H6 | El contrato sube a `1.1.0` (MINOR: endpoints nuevos, nada cambia en los existentes). | Regla de versiones de `api/CHANGELOG.md`. |

---

## 2. Pantallas y navegación

Las tres pantallas nuevas se apilan sobre Home, como el resto de los detalles. Atrás vuelve a la anterior.

| Pantalla | Qué muestra y qué hace |
|---|---|
| Ayuda | Barra con "Ayuda" y volver, un campo de búsqueda y la lista de temas, cada uno con sus artículos (título y resumen). Tocar un artículo abre el Artículo. Al pie, fijo, el botón "Escríbenos". Con una búsqueda de 3 caracteres o más, la lista muestra solo los temas con artículos que coinciden; si no hay ninguno, el estado vacío ("No encontramos artículos para «…»") con "Escríbenos" a la vista. Borrar la búsqueda vuelve a la lista completa sin pedirla otra vez. El texto de la búsqueda sobrevive a la rotación; la muerte del proceso vuelve a la lista completa. |
| Artículo | Título, fecha de actualización y el cuerpo en párrafos. Al final, "¿Te sirvió?" con "Sí" y "No": votar envía el voto y, cuando el servidor lo acepta, los dos botones se reemplazan por "Gracias por tu respuesta". Si quien lo abre ya había votado, se ve directamente el agradecimiento. Un error al votar se muestra con el modal de error (Reintentar envía el mismo voto). Un artículo que no existe muestra el error sin Reintentar (`NOT_FOUND`). |
| Escríbenos | Tema (obligatorio, en un bottom sheet con los temas de Ayuda y "Otro"; los temas salen de `GET /help/articles` sin búsqueda, que la pantalla pide al abrirse, con sus estados de carga y error) y mensaje (obligatorio, de 10 a 1000 caracteres sin contar los espacios de los extremos, con un contador). "Enviar" valida en el cliente y muestra los errores bajo cada campo; sin errores, crea la consulta. Los errores de red y del servidor van en el modal de error (Reintentar con la misma clave); un `VALIDATION_ERROR` del servidor va bajo cada campo. **Borrador:** si la persona sale sin enviar (Atrás, otra app o cerrando la app desde Recientes), al volver a Escríbenos encuentra el tema y el mensaje como los dejó. El borrador se descarta al enviarse la consulta y al cerrar sesión. |
| Escríbenos · resultado | El número de la consulta, el tema y "Te responderemos por correo en hasta 2 días hábiles". "Volver a Ayuda" (y Atrás) regresa a Ayuda y saca Escríbenos de la pila. |

## 3. Contrato

Cuatro operaciones nuevas en `api/openapi.yaml`, todas con Bearer y con los errores de siempre (RFC 9457, 401 y 5xx). `asyncapi.yaml` no cambia salvo `info.version`.

| Operación | Endpoint (id del escenario) | Respuesta |
|---|---|---|
| `GET /help/articles` (query opcional `q`, de 3 a 100 caracteres) | `help_articles` | `200` con `topics`: cada tema con `id`, `name` y `articles` (`id`, `title`, `summary`). Con `q`, solo los temas con coincidencias; sin ninguna, `topics` vacío. `q` con menos de 3 caracteres: `422 VALIDATION_ERROR`. |
| `GET /help/articles/{articleId}` | `help_article` | `200` con `id`, `topicId`, `title`, `updatedAt`, `body` (lista de párrafos) y `myVote` (`true`, `false` o `null`). `404 NOT_FOUND` si no existe. |
| `PUT /help/articles/{articleId}/vote` | `help_vote` | Cuerpo `{ "useful": true }`. `204`. Reemplaza el voto anterior de esa persona. `404 NOT_FOUND` si el artículo no existe. |
| `POST /support/requests` (cabecera `Idempotency-Key`) | `support_requests` | Cuerpo `topicId` (un tema de Ayuda u `OTHER`) y `message`. `201` con `requestId` (`SR-` y 8 dígitos, desde `SR-00000001`), `topicId`, `createdAt` y `responseWithinBusinessDays` (2). `422 VALIDATION_ERROR` con los errores por campo (`topicId`, `message`). La misma clave con el mismo cuerpo devuelve la misma consulta. |

Cada respuesta documentada trae ejemplos con nombre tomados de los fixtures, y el primero es el que sirve Prism.

## 4. Backend embebido y escenarios

- Una mesa nueva, `HelpDesk`, con sus cuatro endpoints en el router y su estado en `BackendState`: los votos por persona y artículo, y las consultas creadas con su numeración e idempotencia. `POST /_demo/reset` y cada proceso los vacían.
- Fixtures nuevos en `api/fixtures/help/`: cuatro temas (Cuenta y acceso, Transferencias, Inversiones, Pago de servicios) con tres artículos cada uno, escritos a mano (sin generador) y con al menos dos artículos que coincidan con la búsqueda "clave". `FixturesTest` fija que cada artículo pertenece a un tema que existe y que los ids no se repiten.
- Los cuatro ids de endpoint se suman a la lista del escenario (latencia, fallos y `default=`), al README y al texto de la pantalla Escenario. No hay claves nuevas.
- Tests de contrato: las cuatro operaciones, con sus respuestas de éxito y de error, como las demás.

## 5. Seguridad y datos

- El texto de una consulta a soporte no se escribe en el almacenamiento del dispositivo: ni en Room, ni en DataStore, ni en `SharedPreferences`, ni en archivos. Puede incluir datos personales o de las cuentas de la persona; vive en memoria mientras la app está abierta y no viaja en logs.
- Las búsquedas no se guardan ni se registran en logs del cliente.
- Ayuda no suma tablas a `cartera.db` ni claves a `cartera_preferences`. `backup_rules.xml` y `data_extraction_rules.xml` no cambian.

---

## 6. Testabilidad

- testTags con la convención del README («testTags y marcas»). Esta tabla es la lista completa de testTags nuevos de la fase; `ayuda_proximamente` deja de existir.

| Pantalla | testTags |
|---|---|
| Ayuda | `ayuda_pantalla`, `ayuda_buscar`, `ayuda_lista`, `ayuda_tema_<topicId>`, `ayuda_item_<articleId>`, `ayuda_escribenos` y estados `ayuda_*` (con `ayuda_vacio` para una búsqueda sin resultados) |
| Artículo | `ayuda_articulo`, `ayuda_articulo_titulo`, `ayuda_articulo_util_si`, `ayuda_articulo_util_no`, `ayuda_articulo_gracias` y estados `ayuda_articulo_*` |
| Escríbenos | `consulta_pantalla`, `consulta_tema`, `consulta_mensaje`, `consulta_contador`, `consulta_enviar`, `<campo>_error` (`consulta_tema`, `consulta_mensaje`) y estados `consulta_*` |
| Sheet de temas | `sheet_temas`, `sheet_temas_item_<topicId>` (con `sheet_temas_item_OTHER`) |
| Escríbenos · resultado | `consulta_resultado`, `consulta_resultado_numero`, `consulta_resultado_tema`, `consulta_volver_ayuda` |

- Marcas nuevas: `ayuda` (la lista completa cargada y cada búsqueda que trae resultados), `ayuda_articulo` (el artículo cargado; votar no la repite) y `consulta_resultado`. Escribir en la búsqueda no avisa nada hasta que llega la respuesta.
- Goldens, en claro y oscuro: `ayuda_contenido`, `ayuda_vacio`, `ayuda_error`, `ayuda_articulo_contenido`, `ayuda_articulo_gracias`, `consulta_formulario`, `consulta_errores`, `consulta_resultado` y `sheet_temas`; y con la fuente al 200 %, `ayuda_fuente_200` y `ayuda_articulo_fuente_200`. El golden de "Próximamente" de Ayuda se borra.
- Pantallas con estado: tests de recreación de la vista y de muerte del proceso para la búsqueda de Ayuda y el formulario de Escríbenos.
- Flow de referencia, para testigo: menú lateral › Ayuda (marca `ayuda`) › buscar "clave" › tocar el primer resultado y esperar `ayuda_articulo_cuerpo` › "Sí" (`ayuda_articulo_gracias`) › Atrás › "Escríbenos" › tema Cuenta y acceso, un mensaje válido › Enviar (marca `consulta_resultado`) › "Volver a Ayuda".

## 7. Fuera de alcance

- Chat en vivo, adjuntos, respuestas de soporte dentro de la app y el historial de consultas.
- Enlaces entre artículos, imágenes en el cuerpo y deep links a un artículo.
- Cambios en `:legacy`, `cartera-kit` y los workflows.
- Interruptores del cliente y casos sembrados.

---

## 8. Bloques de implementación

Un commit local por bloque, con el DoD en verde (y Spectral en el bloque que toca el contrato). Sin push.

| Bloque | Contenido | Estado |
|---|---|---|
| 1 | Contrato `1.1.0`, fixtures de Ayuda, `HelpDesk`, tests de contrato, `docs/CONTRATO.md` y `api/CHANGELOG.md`. | pendiente |
| 2 | Ayuda (lista y búsqueda) y Artículo (con el voto). | pendiente |
| 3 | Escríbenos, su sheet de temas y su resultado. | pendiente |

## 9. Decisiones tomadas al implementar

Cada bloque anota aquí lo que eligió donde el alcance no lo fijaba: qué, por qué, la alternativa descartada y dónde se aplicó.
