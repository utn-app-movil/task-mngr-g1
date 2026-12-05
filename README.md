# task-mngr-g1

# Proyecto 2 – AllenVargas-Proyecto2

# 

# Autor: Allen Vargas Cousin (GitHub: AJVC) – rama proy2-allen

# 

# En este proyecto la app Task Manager pasó de guardar los datos en Room (base local) a consumir el API REST compartido con Retrofit.

# 

# API usada: https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/

# 

# 1\. Problemas encontrados y cómo se resolvieron

# \#	Problema	Cómo lo encontré	Solución

# 1	La app no leía ningún dato del API	En el código, ApiResponse tenía el campo datas, pero el API responde data (se ve en el Logcat)	Renombré el campo a data en ApiResponse.kt y en los 5 usos de TaskRemoteRepository.kt

# 2	Las llamadas no llegaban al API	Las rutas de TaskApiService estaban vacías o incompletas	Completé las rutas: api/tasks, api/tasks/{id}, api/tasks/metrics

# 3	No había forma de pedir las personas al API	No existía PeopleApiService ni peopleRepository	Creé PeopleApiService (GET api/people), lo conecté en RetrofitClient, PeopleRepositoryImpl y TaskManagerApp

# 4	La app seguía usando la base local	TaskManagerApp usaba taskRoomRepository	Ahora usa taskRemoteRepository

# 5	Error 403 "web app is stopped"	Respuesta del servidor en la primera prueba	Cambié BASE\_URL al servidor activo (el de arriba)

# 6	Se guardaban valores fijos	Al revisar saveTask en TaskActivity encontré título, estado, prioridad, persona y fecha escritos a mano	Ahora todo se lee de los campos y spinners del formulario

# 7	Toda tarea se guardaba como COMPLETED	TaskViewModel.saveTask forzaba ese estado	Quité esa línea; la tarea nueva queda PENDING

# 8	La condición de updateTask bloqueaba cambios de estado válidos	Prueba de editar tareas	Agregué currentStatus != TaskStatus.IN\_PROGRESS a la condición

# 9	La lista de tareas no se actualizaba al volver de crear/editar	Revisando TaskListActivity: no tenía onResume y las tareas se pedían una sola vez	TaskViewModel ahora tiene refreshTasks() y TaskListActivity.onResume() recarga tareas y métricas

# 2\. Dropdowns de TaskActivity

# Assign To: se llena con GET /api/people. Tiene la opción inicial "Seleccione una persona" y no deja guardar sin elegir una (antes aparecía una persona por defecto). Ya no se usa people.json.

# Producto: se llena con GET /api/products.

# Tarea padre: se llena con GET /api/tasks (solo tareas principales en PENDING o IN\_PROGRESS).

# Status y Priority: se llenan con los enums TaskStatus y TaskPriority. (Pendiente de confirmar: según la especificación del API que revisé, no hay un endpoint para estos dos valores. Si el profesor indica uno, se cambia.)

# 3\. TaskList

# Estadísticas por estado: vienen de GET /api/tasks/metrics y se muestran arriba.

# Filtro por estado: filtra la lista cargada según el estado elegido.

# Pruebas: con el filtro COMPLETED salieron 4 tareas (la tarjeta decía 4) y con IN\_PROGRESS salieron 3 (la tarjeta decía 3).

# Recarga al volver: en Logcat se ve que a las 15:24:30 se guardó una tarea con PUT /api/tasks/50 y a las 15:25:05, al volver con el botón atrás, aparecen GET /api/tasks y GET /api/tasks/metrics sin haber vuelto a abrir la pantalla.

# 4\. Pruebas realizadas

# 

# Como el API es compartido, usé tareas con prefijo AllenVC-.

# 

# Crear tarea: AllenVC-prueba1 (ID 34), AllenVC-prueba2 (ID 40), AllenVC-Prueba3 (ID 43, con tarea padre ID 4).

# Verificación en Logcat (filtro okhttp): el POST envía "assignedTo":"Sofía Castro" y el servidor responde TASK\_CREATED con la misma persona. El PUT posterior (ID 43) responde TASK\_UPDATED y conserva la persona.

# Cambio de estado PENDING → IN\_PROGRESS: funciona y muestra "Último cambio de estado".

# Cancelar: pide la razón de cancelación y, una vez cancelada, el formulario queda bloqueado.

# Las métricas cambian al crear o cambiar estado (por ejemplo 14 → 15 pendientes tras crear una tarea).

# Prueba final de creación (AllenVC-Final): aparece en la lista al volver y el mensaje muestra el ID real.

# 

# Una sospecha de que la persona asignada cambiaba al guardar (Juan Pérez → Carlos Rojas) no se pudo reproducir: en las pruebas de arriba la persona se mantuvo igual.

# 

# 5\. Mejoras para producción

# El log de HTTP (Level.BODY) ahora solo se activa en debug (BuildConfig.DEBUG); en release no imprime datos. Para eso activé buildFeatures { buildConfig = true }.

# addTask ya no inventa el ID 1 si el servidor no devuelve la tarea; ahora lanza un error que se muestra al usuario.

# Validación de la persona asignada en el formulario.

# La lista y las estadísticas se actualizan al volver a la pantalla.

# 6\. Pendientes / limitaciones conocidas

# Al volver a la lista, las tareas y las métricas se piden dos veces (no afecta el resultado, no investigué la causa).

# Si falla la carga de personas, productos o tareas, la pantalla queda vacía sin mensaje de error.

# Quedan textos escritos directamente en el código (no en strings.xml).

# El código de Room sigue en el proyecto pero ya no se usa.

