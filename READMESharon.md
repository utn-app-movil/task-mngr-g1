# Proyecto 2 — Task Manager REST API

**Estudiante:** Sharon Jacamo Alvarado  
**Universidad:** Universidad Técnica Nacional (UTN)  
**Curso:** Programación de Dispositivos Móviles I  
**Profesor:** Ever Barahona  
**Rama de trabajo:** `proy2-sharon`  
**Rama base:** `proy2`

## Objetivo

Integrar la API REST al proyecto Android existente, corregir problemas de compilación y funcionamiento, y verificar las funcionalidades mediante pruebas en el emulador Pixel 6.

## Implementación y solución de problemas

| Problema | Solución aplicada | Evidencia |
|---|---|---|
| JAVA_HOME no configurado en PowerShell | Configuración temporal con el JBR de Android Studio | 28 |
| Errores iniciales de Kotlin | Revisión de referencias, interfaces y repositorios | 29, 06 |
| Inconsistencia entre `data` y `datas` | Adaptación de `ApiResponse` para admitir ambos nombres | 01–02 |
| Falta de `PeopleApiService` | Creación de la interfaz de consulta de personas y ajuste del import | 03–04 |
| Falta de `peopleRepository` y uso del repositorio local para tareas | Ajuste de `TaskManagerApp` para conectar los repositorios remotos | 05 |
| Rutas vacías de `TaskApiService` | Incorporación de los endpoints de consulta, CRUD y métricas | 07–08 |
| Datos fijos en `saveTask()` | Lectura de los campos y selecciones del formulario | 09–11 |
| Formato de fecha incorrecto | Cambio a `dd/MM/yyyy` en la interfaz | 12–13 |
| Carga inicial de responsables desde assets | Eliminación de esa dependencia y revisión de los observadores de personas y productos | 14–16 |
| Acciones CRUD no visibles | Se intentó corregir el tema; posteriormente se propuso incorporar botones visibles en el formulario | 25–27 |

## API REST

Se utilizó la dirección suministrada en el campus:

`https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/`

[Documentación Swagger](https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/swagger/)

Las operaciones documentadas incluyen `GET /api/tasks`, `POST /api/tasks`, `GET /api/tasks/{id}`, `PUT /api/tasks/{id}`, `DELETE /api/tasks/{id}`, `GET /api/tasks/metrics`, `GET /api/people` y `GET /api/products`. Se conservó la arquitectura de repositorios, ViewModel y Retrofit del proyecto base.

## Pruebas realizadas

| Prueba | Resultado observado | Evidencia |
|---|---|---|
| Compilaciones intermedias | BUILD SUCCESSFUL | 06, 08, 17 |
| Inicio de la aplicación en Pixel 6 | Menú principal visible | 18 |
| Consulta de productos | Inventario visible | 19 |
| Consulta de tareas | Lista visible | 20 |
| Dashboard | Estadísticas visibles; total observado de 79 tareas (46 pendientes, 9 en progreso, 10 completadas y 14 canceladas) | 20 |
| Filtro PENDING | Verificado visualmente | 21 |
| Filtro IN_PROGRESS | Verificado visualmente | 22 |
| Filtro COMPLETED | Verificado visualmente | 23 |
| Filtro CANCELLED | Verificado visualmente | 24 |
| Formulario y responsable | Campos y selección de responsable visibles | 25 |
| Guardar, actualizar y eliminar | Pendiente de verificación exitosa | 25–27 |

## Mejoras y limitaciones pendientes

Se trabajó en mejorar la usabilidad mediante acciones visibles de guardado, eliminación y cancelación, y mensajes de validación en lugar de salidas silenciosas. La compilación y las pruebas de esa última modificación aún no cuentan con evidencia de éxito. No se afirma que el CRUD de escritura haya sido validado.

Status y Priority conservan los enums locales y las reglas de transición de estados del proyecto original. La documentación Swagger consultada no muestra endpoints independientes para estos catálogos; queda pendiente resolver la carga remota solicitada. También queda pendiente verificar completamente los desplegables, internacionalizar los nuevos mensajes y revisar los ajustes de producción.

## Ejecución

Abrir la carpeta `TaskManager` en Android Studio, sincronizar Gradle, seleccionar un emulador o dispositivo Android y ejecutar la configuración `app`. Para compilar desde PowerShell, ejecutar `./gradlew.bat assembleDebug` (con Java configurado). La API es compartida: las pruebas de escritura deben realizarse únicamente sobre tareas propias.

## Evidencias de desarrollo y pruebas

Las siguientes capturas corresponden al trabajo realizado durante el desarrollo. Las capturas de errores se incluyen como parte de la bitácora, no como pruebas exitosas.

### 01 ApiResponse antes

![01 ApiResponse antes](evidencias_proyecto2/01_ApiResponse_antes.png)

### 02 ApiResponse despues

![02 ApiResponse despues](evidencias_proyecto2/02_ApiResponse_despues.png)

### 03 PeopleApiService creacion

![03 PeopleApiService creacion](evidencias_proyecto2/03_PeopleApiService_creacion.png)

### 04 PeopleRepository import

![04 PeopleRepository import](evidencias_proyecto2/04_PeopleRepository_import.png)

### 05 TaskManagerApp correccion

![05 TaskManagerApp correccion](evidencias_proyecto2/05_TaskManagerApp_correccion.png)

### 06 Build successful

![06 Build successful](evidencias_proyecto2/06_Build_successful.png)

### 07 TaskApiService endpoints

![07 TaskApiService endpoints](evidencias_proyecto2/07_TaskApiService_endpoints.png)

### 08 Build successful endpoints

![08 Build successful endpoints](evidencias_proyecto2/08_Build_successful_endpoints.png)

### 09 TaskActivity antes

![09 TaskActivity antes](evidencias_proyecto2/09_TaskActivity_antes.png)

### 10 saveTask antes

![10 saveTask antes](evidencias_proyecto2/10_saveTask_antes.png)

### 11 saveTask despues

![11 saveTask despues](evidencias_proyecto2/11_saveTask_despues.png)

### 12 fecha antes

![12 fecha antes](evidencias_proyecto2/12_fecha_antes.png)

### 13 fecha despues

![13 fecha despues](evidencias_proyecto2/13_fecha_despues.png)

### 14 setupSpinners despues

![14 setupSpinners despues](evidencias_proyecto2/14_setupSpinners_despues.png)

### 15 observePeople revision

![15 observePeople revision](evidencias_proyecto2/15_observePeople_revision.png)

### 16 observeProducts revision

![16 observeProducts revision](evidencias_proyecto2/16_observeProducts_revision.png)

### 17 compilacion exitosa

![17 compilacion exitosa](evidencias_proyecto2/17_compilacion_exitosa.png)

### 18 menu principal

![18 menu principal](evidencias_proyecto2/18_menu_principal.png)

### 19 lista productos

![19 lista productos](evidencias_proyecto2/19_lista_productos.png)

### 20 lista tareas dashboard

![20 lista tareas dashboard](evidencias_proyecto2/20_lista_tareas_dashboard.png)

### 21 filtro pending

![21 filtro pending](evidencias_proyecto2/21_filtro_pending.png)

### 22 filtro in progress

![22 filtro in progress](evidencias_proyecto2/22_filtro_in_progress.png)

### 23 filtro completed

![23 filtro completed](evidencias_proyecto2/23_filtro_completed.png)

### 24 filtro cancelled

![24 filtro cancelled](evidencias_proyecto2/24_filtro_cancelled.png)

### 25 formulario tarea

![25 formulario tarea](evidencias_proyecto2/25_formulario_tarea.png)

### 26 formulario sin acciones

![26 formulario sin acciones](evidencias_proyecto2/26_formulario_sin_acciones.png)

### 27 error tema

![27 error tema](evidencias_proyecto2/27_error_tema.png)

### 28 error java home

![28 error java home](evidencias_proyecto2/28_error_java_home.png)

### 29 errores compilacion inicial

![29 errores compilacion inicial](evidencias_proyecto2/29_errores_compilacion_inicial.png)

