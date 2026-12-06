## Correcciones y Soluciones Implementadas

### 1. Conectividad y Adaptadores de Datos (`RetrofitClient.kt`)
- **Endpoint de Azure:** Se configuró correctamente la URL base oficial del API REST en producción.
- **Serialización Robusta:** Se habilitó el modo `.setLenient()` en Gson y se implementaron adaptadores personalizados (`LocalDateAdapter` / `LocalDateTimeAdapter`) para estandarizar el formato de fechas ISO requeridas por el servidor.

### 2. Arquitectura de Red y Envolventes (`ApiService.kt`, `ApiResponse.kt`)
- **Interfaces REST:** Se consolidó el consumo de los endpoints mediante `TaskApiService`, `PeopleApiService` y `ProductApiService`.
- **Mapeo de Respuestas:** Se optimizó la clase genérica `ApiResponse<T>` para interpretar de forma retrocompatible las respuestas del servidor.

### 3. Persistencia y Gestión de Errores (`TaskRemoteRepository.kt`, `TaskActivity.kt`)
- **Parser Flexible:** Se adaptaron los repositorios para procesar respuestas de escritura variadas (objetos, cadenas de texto o IDs), eliminando excepciones de formato.
- **Validación y Alertas:** Se implementó un sistema de captura de errores HTTP que extrae el mensaje y código exacto devuelto por el servidor, presentándolo al usuario mediante un `AlertDialog`.

### 4. Lógica de Negocio y Vistas (`TaskViewModel.kt`, `TaskListActivity.kt`)
- **Reglas de Estado:** Se aseguró el cumplimiento de las reglas de negocio (creación de tareas en estado `PENDING`).
- **Dropdowns Dinámicos:** Se conectó la carga de datos de personal, productos y tareas padre directamente desde los endpoints correspondientes.
- **Métricas y Filtros:** Se habilitó el panel superior de estadísticas (`TaskMetrics`) mediante `StateFlow` y el filtrado dinámico de tareas por estado.

### 5. Estabilidad y Compilación
- Se resolvieron conflictos de importaciones ambiguas (como `Person`) y errores de sintaxis, asegurando una compilación limpia y exitosa (**`BUILD SUCCESSFUL`**).