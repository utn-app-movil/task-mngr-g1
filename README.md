# TaskManager — Proyecto 2

Rama de trabajo: `proy2-caguirret`, a partir de `proy2`. Proyecto Android en Kotlin con Retrofit y MVVM. Se tomó Proyecto 1 como referencia, sin fusionar su repositorio local con el nuevo repositorio REST.

## Implementación y correcciones

- Se activó `TaskRemoteRepository` en lugar de Room y se configuró el host indicado por el docente.
- Se completaron las rutas REST de tareas y métricas y se ajustó `ApiResponse` para usar `data` conforme al contrato.
- Se integró el servicio de personas (`GET /api/people`) y el catálogo de productos (`GET /api/products`) en el formulario, sin cargar personas desde el JSON local.
- Se eliminaron los valores fijos del guardado de tareas: título, prioridad y asignación provienen del formulario. Las nuevas tareas se crean en PENDING según la regla del servidor.
- Se corrigió el formato de fecha y la serialización ISO, y se propagaron los errores de la API en lugar de devolver un ID ficticio o una lista vacía.
- Se actualizó el listado al regresar de la edición, se integraron las métricas remotas y se conservó el filtro por estado. Se retiró el logging HTTP de cuerpos completos. No se añadieron dependencias ni pantallas.

## Diagnóstico de Status y Priority

Durante la ejecución inicial, los dos dropdownlists quedaron vacíos y la consulta de prioridades devolvió «La tarea con el ID especificado no fue encontrada». Las rutas provisionales `api/tasks/statuses` y `api/tasks/priorities` no figuran en Swagger 1.2.0; el documento publicado solo muestra operaciones de tareas, métricas, personas y productos. La captura del error y las capturas de Swagger se adjuntan abajo.

La consola de Swagger confirmó `inlineSpec: true`, sin solicitud independiente de una especificación JSON en los recursos observados. Sus esquemas `TaskStatus` y `Priority` definen los valores permitidos PENDING, IN_PROGRESS, COMPLETED, CANCELLED y LOW, MEDIUM, HIGH, CRITICAL, respectivamente. No se pudo confirmar un endpoint REST específico para esos catálogos.

**Solución provisional:** `TaskViewModel.loadCatalogs()` reutiliza `TaskStatus.entries` y `TaskPriority.entries`, enumeraciones existentes que coinciden con el contrato. Así el formulario deja de llamar a las rutas provisionales desde ese método. No se introdujeron nuevos valores fijos ni archivos JSON de respaldo. Las declaraciones provisionales permanecen en las capas de servicio/repositorio sin ser utilizadas por `loadCatalogs()`. Esta solución no cumple íntegramente el requisito de obtener ambos catálogos mediante REST; queda pendiente confirmar las rutas con el docente. Se compiló después del cambio, pero no se aportó una captura de ambos dropdownlists después de corregir el método.

Documentación: [Swagger del proyecto](https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/swagger/).

## Pruebas realizadas y resultados

En Windows, desde `TaskManager`, se reportó el resultado del comando de compilación y pruebas preparado:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

Salida inicial aportada:

```text
BUILD SUCCESSFUL in 1m 2s
42 actionable tasks: 42 executed
Configuration cache entry stored.
```

Salida después de modificar `loadCatalogs()`:

```text
BUILD SUCCESSFUL in 8s
42 actionable tasks: 15 executed, 27 up-to-date
Configuration cache entry reused.
```

Se incluyeron cuatro pruebas unitarias en `ApiContractTest.kt` sobre formato ISO, envolvente `data`, ausencia de payload y error HTTP 409. No se adjuntó el informe individual de pruebas; la evidencia disponible es la salida global de Gradle.

| Escenario | Resultado observado |
|---|---|
| Ejecución en emulador Android API 36 | Menú y pantallas abiertas correctamente. |
| Consulta REST de tareas y métricas | Total inicial 79: 46 pendientes, 9 en progreso, 10 completadas y 14 canceladas. En una consulta posterior, total 80 y pendientes 47; API compartida. |
| Filtros CANCELLED e IN_PROGRESS | Los registros visibles coinciden con el estado seleccionado. |
| Consulta de una tarea cancelada | Campos bloqueados y aviso de que no se puede modificar. |
| Tarea padre, personas y productos | Dropdownlists muestran registros; productos muestran stock. |
| Consulta de producto por ID | Se recuperó el producto ID 1 con nombre, categoría, precio y cantidad. |
| Status y Priority | Error inicial documentado; cambio provisional compilado. Ejecución posterior pendiente. |
| Creación, actualización, eliminación y validaciones de subtareas sobre registros propios | Pendientes de evidencia de ejecución. |
| Fallos de red y ejecución release | No verificados. |

No se acredita la creación de la tarea adicional observada en las métricas, dado que el servidor se comparte con otros estudiantes. No se presentan resultados de escritura no comprobados.

## Evidencias de ejecución y diagnóstico

- [Menú principal](evidencias/01_menu_principal.webp)
- [Dashboard y listado de tareas](evidencias/02_dashboard_tareas.webp)
- [Filtro CANCELLED](evidencias/03_filtro_cancelled.webp)
- [Filtro IN_PROGRESS](evidencias/04_filtro_in_progress.webp)
- [Bloqueo de tarea cancelada](evidencias/05_tarea_cancelada_bloqueada.webp)
- [Dropdown de tarea padre](evidencias/06_tareas_padre.webp)
- [Dropdown AssignTo](evidencias/07_catalogo_personas.webp)
- [Dropdown Products](evidencias/08_catalogo_productos.webp)
- [Listado de productos](evidencias/09_listado_productos.webp)
- [Consulta de producto por ID](evidencias/10_busqueda_producto_id.webp)
- [Error inicial de catálogos](evidencias/11_error_catalogos.webp)
- [Reglas de negocio Swagger](evidencias/12_swagger_reglas.webp)
- [Endpoints Swagger](evidencias/13_swagger_endpoints.webp)
- [Esquemas Swagger](evidencias/14_swagger_schemas.webp)
