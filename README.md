# TaskManager - Proyecto2

Rama de trabajo: `proy2-pablo`, basada en `proy2`.

## Cambios

- CRUD de tareas conectado al REST API con Retrofit y los repositorios de la base.
- Personas y productos de TaskActivity cargados desde `/api/people` y `/api/products`. Se quitó la lectura de personas desde JSON.
- Estadísticas desde `/api/tasks/metrics` y filtro de la lista por estado. La lista y las estadísticas se vuelven a consultar al regresar a TaskList.
- El formulario envía el título, prioridad, persona, estado y fecha seleccionados. Se mantienen los diálogos de actualización y eliminación.
- Los errores del servidor se muestran en pantalla. Las reglas de negocio las valida el API.

API utilizado: https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/

## Pendiente del API: status y priority

La versión publicada de [Swagger](https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/swagger/) no documenta endpoints para estos dos catálogos. Las consultas a `/api/statuses`, `/api/priorities`, `/api/tasks/statuses` y `/api/tasks/priorities` devolvieron HTTP 404.

Por ese motivo, **status y priority todavía usan los enums de la rama base**. Este requisito queda pendiente de confirmar las rutas con el profesor. No se presenta como completado. Personas y productos sí se cargan desde el API.

## Disponibilidad de productos

El API de Proyecto2 permite consultar productos: `OPTIONS /api/products` y `OPTIONS /api/products/1` respondieron `Allow: GET,HEAD`. El servidor anterior de productos devuelve HTTP 403 (`This web app is stopped`). Por eso la pantalla existente de productos queda en modo consulta, con los campos y acciones de escritura deshabilitados. El dropdown de productos y el CRUD de tareas funcionan con el API indicado para este proyecto. No se agregó un servicio alternativo.

## Problemas encontrados y solución

| Evidencia del problema | Corrección |
| --- | --- |
| La compilación inicial falló con `Unresolved reference 'PeopleApiService'`, `peopleRepository` y `data`. | Se agregó el servicio y el repositorio de personas a la aplicación. `ApiResponse` ahora usa `data`, como el servidor. |
| TaskApiService tenía rutas vacías y TaskManagerApp elegía Room. | Se completaron `/api/tasks`, `/api/tasks/{id}` y `/api/tasks/metrics`, y se seleccionó el repositorio remoto. |
| Al guardar se enviaban título vacío, persona fija, prioridad CRITICAL y estado COMPLETED. | Se leen los controles del formulario y se deja al servidor asignar ID y estado inicial PENDING. |
| La fecha visible era `dd/MM/yyyy`, pero se intentaba leer con `yyyy/MM/DD`. | Se construye LocalDate con el año, mes y día elegidos en el calendario. |
| Los fallos de consulta se convertían en listas vacías o en “no encontrado”. | Se propagan los errores y se distingue HTTP 404 de un fallo de conexión. |
| Las estadísticas podían calcularse antes de cargar tareas y quedarse en cero. | Se consulta el endpoint de métricas y se muestra `-` cuando no hay una respuesta válida. |
| Al elegir “Ninguno”, Gson omitía el null y el API conservaba el producto o la tarea padre. | Se habilitó `serializeNulls()`; se comprobó la desvinculación en el API. |

## Mejoras para ejecución

Se conserva la estructura del profesor. Los cambios adicionales son: HTTPS al servidor indicado, límite de tiempo por solicitud, bloqueo de acciones mientras se guarda o elimina y logs HTTP desactivados en release. No se reintentan automáticamente las solicitudes para evitar duplicar una creación cuando se corta la conexión.

## Pruebas

Pruebas realizadas el 5 de diciembre de 2026:

- API real: creación, consulta, actualización y eliminación; persona inválida; fecha vencida; cambio de estado inválido; motivo de cancelación obligatorio; bloqueo de eliminación y finalización con subtareas; desvincular producto y padre; filtro y métricas.
- Datos controlados: prefijo `Pablo2219-Proyecto2-21fb59ef`, IDs 21 y 22. Ambos eliminados al finalizar, con consulta posterior HTTP 404. El stock del producto quedó igual. [Resultados del API](docs/api-tests.txt).
- Compilación final: `assembleDebug`, `assembleRelease` y `assembleDebugAndroidTest` correctos. `testDebugUnitTest`: 8 pruebas sin fallos (7 del repositorio y 1 de la base). [Evidencia de compilación y pruebas](docs/build-tests.txt).
- Emulador Pixel 7 Pro, Android 13/API 33: prueba instrumentada del formulario, carga de personas y productos, valores guardados, búsqueda por ID, confirmación/cancelación de actualización y eliminación, desvinculación del producto, métricas y los cinco filtros. Resultado: `OK (1 test)`. [Resultado del emulador](docs/emulator-test.txt).
- Comprobación final: no quedaron tareas con el prefijo de pruebas `Pablo2219-Proyecto2-` en el API.

Comando ejecutado desde `TaskManager`:

```text
gradlew.bat assembleDebug testDebugUnitTest assembleDebugAndroidTest assembleRelease --offline
```

Las pruebas de repositorio están en `TaskRemoteRepositoryTest` y la prueba del formulario en `TaskApiInstrumentedTest`. Esta última usa el API real, identifica sus tareas con `Pablo2219-Proyecto2-UI-` y elimina únicamente esos registros al finalizar.

Para abrir el proyecto en Android Studio, seleccionar la carpeta `TaskManager`. No requiere cambiar las dependencias de la rama base.
