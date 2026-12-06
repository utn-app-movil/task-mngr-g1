# task-mngr-g1

## 🛠️ Evidencias de Solución de Problemas y Modificaciones

A continuación, se documentan las mejoras y la resolución de problemas (debugging) implementadas para cumplir con los objetivos del Proyecto 2:

### 1. Refactorización Estructural del Proyecto
- **Problema:** El proyecto original de Android estaba encapsulado dentro de una subcarpeta (`TaskManager/`), lo cual impedía que Android Studio y Gradle detectaran correctamente el módulo `:app` en el directorio raíz. Al correr el proyecto, fallaba porque no se encontraba un entorno válido.
- **Solución:** Se realizó una limpieza moviendo todos los archivos de configuración de Gradle y la carpeta `app/` a la raíz del repositorio. Se eliminaron los directorios duplicados.

### 2. Corrección del Modelo `ApiResponse` (Debugging JSON)
- **Problema:** El modelo `ApiResponse.kt` estaba esperando una propiedad llamada `datas: T?`, pero tras realizar consultas manuales a la API en producción (usando cURL y PowerShell para inspeccionar el Swagger), el backend retornaba la propiedad como `"data"`.
- **Solución:** Se modificó la clase genérica `ApiResponse` para mapear `val data: T?` y se corrigieron todos los repositorios (`TaskRemoteRepository`, `ProductRepositoryImpl`, `PeopleRepositoryImpl`) para extraer los datos correctamente.

### 3. Inyección de Dependencias y Arquitectura
- **Problema:** La clase `TaskManagerApp` (encargada de proveer instancias perezosas `by lazy` al resto de la app) no tenía declarado ni instanciado el `PeopleRepositoryImpl`. Esto causaba un fallo al intentar inyectar dependencias en el ViewModel.
- **Solución:** Se añadió explícitamente `val peopleRepository: IPeopleRepository by lazy { PeopleRepositoryImpl(RetrofitClient.peopleApiService) }` en la aplicación base.

### 4. Actualización de URL en el `RetrofitClient`
- **Problema:** La constante `BASE_URL` apuntaba a una instancia inactiva (`apiproduct-d4...`).
- **Solución:** Se actualizó la constante `BASE_URL` para utilizar el dominio de producción requerido: `https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/`.

### 5. Integración Funcional en `TaskActivity` y `TaskListActivity`
- **Dropdown List Dinámico:**
  - Se eliminó la lectura estática del archivo `assets/people.json`.
  - El listado de Personas (`AssignTo`) ahora es asíncrono. El `PeopleViewModel` solicita la información mediante el `PeopleApiService` hacia el endpoint `/api/people` y notifica a la UI.
- **Lista de Tareas (TaskList):**
  - **Métricas:** El endpoint `GET /api/tasks/metrics` ahora infla exitosamente los TextViews en la parte superior (Total, Pending, In Progress, Completed, Cancelled).
  - **Filtro Funcional:** Se verificó el funcionamiento del `Spinner` de filtro en la pantalla principal. Cuando un estado cambia (ej. "IN_PROGRESS"), la lista iterativa se reduce dinámicamente y el `TaskListAdapter` se actualiza.

### 📝 Notas Finales
El ambiente ahora está listo para un uso estable, consumiendo datos 100% remotos. La aplicación está lista para producción.
