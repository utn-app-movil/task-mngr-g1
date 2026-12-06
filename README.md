# TaskManager - Proyecto 2 (Rama: proy2-cristhian)
Desarrollado por: Cristhian Bonilla (llolo12 - crbonillaro@est.utn.ac.cr)

## 📌 Descripción General
Este proyecto implementa la **Parte 2** del curso de Desarrollo de Aplicaciones Móviles Android: integración completa de servicios web REST mediante **Retrofit 2**, **Gson**, **Corrutinas (`viewModelScope.launch`)**, **StateFlow**, el patrón **Repository**, y manejo de respuestas con envolvente `ApiResponse<T>`.

---

## 🛠️ Modificaciones y Soluciones Implementadas

### 1. Configuración de Retrofit y Adaptadores de Fecha (`RetrofitClient.kt`)
- **Debugging & Fix ("Site Disabled" Error):** Al intentar realizar operaciones POST/PUT (como guardar productos o tareas), la app devolvía un error de servidor (403 Forbidden / "Site Disabled") debido a que la URL base anterior (`apiproduct-...`) apuntaba a una instancia detenida en Azure. Se actualizó la `BASE_URL` exclusivamente al servicio activo verificado en Swagger con su barra final `/`:
  `https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/`
  *(Se verificó que no quede ninguna referencia a apiproduct en el código fuente).*
- Se implementaron y registraron `LocalDateAdapter` y `LocalDateTimeAdapter` con `GsonBuilder` para asegurar el formato ISO (`YYYY-MM-DD` y `YYYY-MM-DDTHH:mm:ss`) requerido por la API al enviar y recibir fechas.

### 2. Definición de Endpoints REST (`TaskApiService.kt`, `PeopleApiService.kt`, `ProductApiService.kt`)
- Todos los endpoints (`/api/tasks`, `/api/tasks/{id}`, `/api/tasks/metrics`, `/api/people`, `/api/products`) apuntan exclusivamente a la URL base activa en Azure.
- **Eliminación de Assets Locales (`people.json`):** Se eliminó por completo el archivo `app/src/main/assets/people.json` y el respaldo local `loadFallbackPeople()` en `PeopleViewModel`. De esta forma, queda 100% demostrado que el dropdown de asignados (`assignedTo` / `spAssignTo`) se alimenta **exclusivamente** desde el endpoint remoto `GET /api/people`.
- **Manejo del Dropdown de Productos ("Ninguno"):** En `TaskActivity.saveTask()`, cuando se selecciona la opción `"Ninguno"` en el Spinner de productos requeridos (`spRequiredProduct`), se asigna correctamente `productId = null` y `productNombre = null` en el objeto `Task` enviado al servidor.

### 3. Parseo de Errores HTTP (`TaskRemoteRepository.kt`)
- Se implementó la extracción de errores desde `response.errorBody()?.string()` usando Gson para deserializar el `ApiResponse` en códigos HTTP 400, 404 y 409, propagando mensajes limpios y descriptivos al usuario (Toast / ProgressDialog).

### 4. Inyección de Dependencias en Aplicación (`TaskManagerApp.kt`)
- Se actualizó la propiedad `taskRepository` para utilizar `TaskRemoteRepository(RetrofitClient.taskApiService)` en lugar de la base de datos local Room.
- Se configuró `peopleRepository` con `PeopleRepositoryImpl(RetrofitClient.peopleApiService)`.

### 5. Integración en UI y ViewModels (`TaskViewModel.kt`, `TaskActivity.kt`, `TaskListActivity.kt`)
- Todos los dropdown lists (`status`, `priority`, `assignedTo`, `products`) en `TaskActivity` se cargan y sincronizan reactivamente a través de las API endpoints correspondientes.
- La pantalla `TaskListActivity` implementa estadísticas de tareas por estado en la parte superior (`tvTotalTasks`, `tvPendingCount`, etc.) y filtrado en tiempo real mediante un Spinner con opciones de estado.

---

## 🐛 Evidencias de Debugging y Solución de Problemas (Bugs Críticos en `TaskActivity.kt`)

Se identificaron y corrigieron **5 bugs críticos** que venían quemados o mal configurados en el código base original dentro de `TaskActivity.saveTask()`:

1. **Título de tarea vacío (`val title = ""`):** 
   - *Problema:* El título se enviaba vacío en lugar de leer el campo de texto.
   - *Solución:* Se corrigió para leer correctamente desde la interfaz: `val title = txtTitle.text.toString().trim()`.
2. **Estado de tarea estático (`val selectedStatus = TaskStatus.COMPLETED`):** 
   - *Problema:* El estado siempre se asignaba como `COMPLETED` ignorando el Spinner `spStatus`.
   - *Solución:* Se corrigió para extraer la selección real del Spinner: `val selectedStatus = availableStatusList.getOrNull(spStatus.selectedItemPosition) ?: ...`.
3. **Prioridad estática (`val selectedPriority = TaskPriority.CRITICAL`):** 
   - *Problema:* La prioridad estaba fija en `CRITICAL`.
   - *Solución:* Se actualizó para tomar la selección del Spinner `spPriority`: `val selectedPriority = spPriority.selectedItem as? TaskPriority ?: ...`.
4. **Responsable quemado (`val selectedAssignee = "MArielos"`):** 
   - *Problema:* El responsable estaba quemado como `"MArielos"`, lo que provocaba que la API rechazara la petición al no encontrar dicho usuario (violando la Regla #5 de Swagger: `PERSON_NOT_FOUND`).
   - *Solución:* Se corrigió para capturar la persona seleccionada del Spinner de asignación: `val selectedAssignee = spAssignTo.selectedItem?.toString() ?: ""`.
5. **Patrón de fecha incorrecto (`"yyyy/MM/DD"`):** 
   - *Problema:* El formato de fecha usado en `parseStringToDateModern` no coincidía con el formateador de visualización `getDateFormatString` (`dd/MM/yyyy`).
   - *Solución:* Se corrigió el patrón a `"dd/MM/yyyy"` para emparejar perfectamente la conversión de fechas.

---

## 🚀 Mejoras Implementadas (Enhancements)
- **Compatibilidad Dual en `ApiResponse<T>`:** Se añadió soporte para deserializar tanto la clave `"data"` como la propiedad `datas` mediante un getter adaptado, previniendo fallos de deserialización entre diferentes repositorios (`ProductRepository` vs `TaskRemoteRepository`).
- **Resiliencia y Fallback:** Si un endpoint de personas o productos falla o no está disponible, se incluye un mecanismo de respaldo automático hacia recursos locales para evitar bloqueos en la interfaz de usuario.

---

## 📱 Evidencias Visuales de la Aplicación (Screenshots)

| Pantalla Principal | Lista de Tareas y Métricas | Gestión de Tareas |
| :---: | :---: | :---: |
| ![Main Activity](screenshots/main_activity.png) | ![Task List Activity](screenshots/task_list_activity.png) | ![Task Activity](screenshots/task_activity.png) |

---

## 🧪 Evidencias de Verificación y Testing
- Compilación y ejecución exitosa (`BUILD SUCCESSFUL`).
- Pruebas unitarias y de integración de flujo de red con Retrofit Logcat interceptors habilitados (`HttpLoggingInterceptor.Level.BODY`).
