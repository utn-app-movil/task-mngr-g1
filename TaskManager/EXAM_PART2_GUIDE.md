# 📝 Examen Práctico - Parte 2: Consumo de API REST en TaskManager (3.5 Horas)

## 📌 Datos Generales del Examen
- **Asignatura:** Desarrollo de Aplicaciones Móviles Android
- **Duración:** 3.5 Horas (Modalidad Individual en Laboratorio)
- **Tema Principal:** Consumo de Servicios Web REST con **Retrofit 2**, **Gson**, **Corrutinas (`viewModelScope.launch`)**, **StateFlow**, Patrón **Repository** y procesamiento de envolvente `ApiResponse<T>`.

---

## 🎯 Enunciado y Consigna para los Estudiantes

El proyecto actual `TaskManager` cuenta con la interfaz de usuario y las reglas de negocio desarrolladas en la Parte 1. Su objetivo en la **Parte 2** es conectar la aplicación con la API REST central (`https://apiproduct-d4aefnf0h9gscvc4.eastus-01.azurewebsites.net/`) para reemplazar la persistencia local y realizar la gestión de tareas de manera remota.

---

## 🛠️ Lista de Modificaciones y Fixes a Realizar por los Estudiantes

### 1. Configuración de Retrofit y Adapters de Fecha (`RetrofitClient.kt`) — **[20 Puntos]**
- **Problema Actual:** Al enviar peticiones con fechas (`LocalDate`), la API devuelve el error:
  `"El campo 'dueDate' es obligatorio y debe tener el formato YYYY-MM-DD."`
- **Tarea del Estudiante:**
  1. Configurar la URL Base en `RetrofitClient.kt`:
     `https://apiproduct-d4aefnf0h9gscvc4.eastus-01.azurewebsites.net/`
  2. Implementar los TypeAdapters de Gson (`LocalDateAdapter` y `LocalDateTimeAdapter`) para formatear fechas a String en formato ISO (`YYYY-MM-DD` y `YYYY-MM-DDTHH:mm:ss`).
  3. Registrar los adaptadores en `GsonBuilder()` y pasarlo a `GsonConverterFactory.create(gson)`.

---

### 2. Definición de la Interfaz Retrofit (`TaskApiService.kt`) — **[20 Puntos]**
- **Tarea del Estudiante:**
  Completar las anotaciones y firmas de métodos asíncronos (`suspend`) en `TaskApiService`:
  - `GET api/tasks`: Consulta de lista de tareas con parámetro opcional `@Query("status")`.
  - `GET api/tasks/{id}`: Búsqueda de tarea por ID.
  - `POST api/tasks`: Creación de tarea (debe retornar `Response<ApiResponse<Task>>`).
  - `PUT api/tasks/{id}`: Actualización de tarea y transiciones de estado.
  - `DELETE api/tasks/{id}`: Eliminación de tarea.
  - `GET api/tasks/metrics`: Consulta de métricas del dashboard (`ApiResponse<TaskMetrics>`).

---

### 3. Implementación del Repositorio Remoto y Parseo de Errores (`TaskRemoteRepository.kt`) — **[25 Puntos]**
- **Tarea del Estudiante:**
  1. Consumir los métodos de `TaskApiService` en `TaskRemoteRepository`.
  2. **Parseo de Errores HTTP (Fix Crucial):** Cuando la API retorne un código de error HTTP (400 Bad Request, 404 Not Found, 409 Conflict), extraer y leer el JSON de respuesta del cuerpo de error (`response.errorBody()?.string()`) utilizando Gson:
     ```kotlin
     val errorResponse = Gson().fromJson(errorJson, ApiResponse::class.java)
     val message = errorResponse?.message
     ```
  3. Lanzar la excepción con el mensaje del servidor para que el ViewModel y la UI lo informen al usuario mediante Toast / ProgressDialog.

---

### 4. Configuración de Inyección en la Aplicación (`TaskManagerApp.kt`) — **[15 Puntos]**
- **Tarea del Estudiante:**
  Modificar la propiedad `taskRepository` en `TaskManagerApp.kt` para apuntar a la implementación remota:
  ```kotlin
  val taskRepository: ITaskRepository by lazy {
      TaskRemoteRepository(RetrofitClient.taskApiService)
  }
  ```

---

### 5. Integración en ViewModel y UI (`TaskViewModel.kt`, `TaskListActivity.kt` y `TaskActivity.kt`) — **[20 Puntos]**
- **Tarea del Estudiante:**
  1. En `TaskViewModel.kt`, mantener las corrutinas mediante `viewModelScope.launch` al invocar las operaciones asíncronas del repositorio.
  2. En `TaskListActivity.kt`, recolectar los estados de `tasks` y `taskMetrics` para actualizar la lista de tareas y el dashboard en tiempo real.
  3. En `TaskActivity.kt`, capturar las respuestas del servidor en las operaciones de guardar y eliminar, cerrando el `ProgressDialog` e informando al usuario en caso de éxito o error.

---

## 📊 Rúbrica de Calificación (100 Puntos Total)

| Criterio / Tarea | Puntaje | Descripción de la Evaluación |
| :--- | :---: | :--- |
| **1. Configuración de Retrofit & Serializador de Fechas** | **20 pts** | Configuración correcta de `RetrofitClient` con `GsonBuilder` y TypeAdapters para `LocalDate`/`LocalDateTime`. |
| **2. Interfaz de Endpoints REST (`TaskApiService`)** | **20 pts** | Mapeo adecuado de anotaciones `@GET`, `@POST`, `@PUT`, `@DELETE`, `@Query` y `@Path` con la envolvente `ApiResponse<T>`. |
| **3. Parseo de Errores HTTP en Repositorio (`TaskRemoteRepository`)** | **25 pts** | Extracción adecuada de mensajes de error de `response.errorBody()` para respuestas HTTP 400, 404 y 409. |
| **4. Enrutamiento de Repositorio (`TaskManagerApp`)** | **15 pts** | Conexión correcta de `TaskManagerApp` usando `TaskRemoteRepository`. |
| **5. ViewModel, Corrutinas y UI (`TaskViewModel` y Actividades)** | **20 pts** | Uso de `viewModelScope.launch`, actualización reactiva con `StateFlow` y retroalimentación visual al usuario. |

---

## 🛠️ Guía de Verificación y Soluciones Esperadas para el Docente

### Solution Check 1: `RetrofitClient.kt`
```kotlin
private val gson: Gson by lazy {
    GsonBuilder()
        .registerTypeAdapter(LocalDate::class.java, LocalDateAdapter())
        .registerTypeAdapter(LocalDateTime::class.java, LocalDateTimeAdapter())
        .create()
}

private val retrofit: Retrofit by lazy {
    Retrofit.Builder()
        .baseUrl("https://apiproduct-d4aefnf0h9gscvc4.eastus-01.azurewebsites.net/")
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
}
```

### Solution Check 2: `TaskRemoteRepository.kt` (Parseo de Error)
```kotlin
private fun <T> parseErrorResponse(response: Response<ApiResponse<T>>): String {
    return try {
        val errorJson = response.errorBody()?.string()
        val errorResponse = Gson().fromJson(errorJson, ApiResponse::class.java)
        errorResponse?.message ?: "Error en el servidor (${response.code()})"
    } catch (e: Exception) {
        "Error en el servidor (${response.code()})"
    }
}
```
