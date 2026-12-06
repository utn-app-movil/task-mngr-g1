# task-mngr-g1

## Proyecto 2 - Saray Castillo

Rama proy2-saray, hecha a partir de proy2.

API: https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/

## Problemas que encontré y su solución

Para encontrar los errores comparé la rama proy2 con semana12-1 y revisé el swagger del API.

1. En RetrofitClient.kt la URL base apuntaba a apiproduct, que ya no responde. La cambié por la URL del API del proyecto.
2. En ApiResponse.kt el campo se llamaba datas, pero el API devuelve data, entonces todo llegaba en null. Lo renombré a data y lo cambié también en TaskRemoteRepository.kt.
3. En TaskApiService.kt todas las rutas estaban vacías. Les puse las rutas del swagger: api/tasks, api/tasks/{id} y api/tasks/metrics.
4. El proyecto no compilaba porque faltaba PeopleApiService.kt. Lo creé con api/people y api/people/{id}.
5. En TaskManagerApp.kt taskRepository seguía usando Room y faltaba peopleRepository. Hice que taskRepository use TaskRemoteRepository y agregué peopleRepository.
6. En TaskViewModel.kt las tareas nuevas se guardaban como completed. Lo cambié para que se guarden como pending.
7. En TaskActivity.kt, al guardar, el título, el estado, la prioridad y el asignado tenían valores fijos. Hice que se lean de la pantalla.
8. En TaskActivity.kt la fecha de vencimiento se leía con el formato yyyy/MM/DD y la fecha de cambio de estado se mostraba como yyyy/dd/MM. En los dos casos usé dd/MM/yyyy.

## Cambios para producción

- El log de Retrofit estaba en BODY, que imprime todas las peticiones con sus datos. Lo dejé en NONE.
- Pasé a strings.xml, en español y en inglés, los textos que estaban escritos dentro del código en TaskActivity, TaskListActivity, TaskViewModel y en los layouts de tareas.

## Mejoras

- La lista y las estadísticas no se actualizaban al volver de guardar una tarea. Hice lo mismo que en ProductListActivity: agregué loadTasks() en TaskViewModel y lo llamo en onResume() de TaskListActivity.
- Una tarea recién creada no salía en el spinner de tarea padre hasta salir y volver a entrar. Ahora la lista de padres se recarga en onResume() y después de guardar o eliminar.
- El filtro de la lista usa los estados de TaskStatus en vez de una lista escrita a mano.

## Listas de TaskActivity

- Asignado a se llena con api/people.
- Productos se llena con api/products.
- Status y priority siguen usando los enums, porque el API no tiene un endpoint para eso. En el swagger también aparecen como enums.

## Pruebas

Todas las tareas de prueba llevan Saray en el título para no mezclarlas con las de los compañeros.

Directo al API con curl:

1. Creé una tarea mandando el estado completed y el API la guardó como pending.
2. Creé una subtarea y quedó con su tarea padre.
3. Asigné una persona que no existe y respondió PERSON_NOT_FOUND.
4. Pasé una tarea de pending a completed y respondió INVALID_STATE_TRANSITION.
5. Pasé una tarea de pending a in progress y se guardó con la fecha y hora del cambio.
6. Pasé una tarea de in progress a pending y respondió INVALID_STATE_TRANSITION.
7. Cancelé sin razón y respondió MISSING_CANCELLATION_REASON.
8. Cancelé una tarea con subtareas abiertas y respondió TASK_HAS_OPEN_SUBTASKS.
9. Pasé a in progress una tarea vencida y respondió EXPIRED_DUE_DATE.

Desde la app en el emulador:

1. La lista y las estadísticas cargan del API y coinciden con api/tasks/metrics.
2. Filtré por in progress y solo salieron esas tareas.
3. Creé la tarea 98 con prioridad high, María Gómez y un producto. Se guardó en pending con esos datos.
4. Intenté cancelar la 98 sin razón y salió el mensaje de que falta la razón.
5. Pasé la 98 a in progress y se guardó la fecha y hora del cambio.
6. Creé la subtarea 99 con la 98 como padre. La 98 ya salía en el spinner sin tener que salir de la pantalla.
7. Intenté pasar la 95, que está vencida, a in progress y salió el mensaje de que la fecha ya pasó.
8. Intenté cancelar la 98 con la 99 abierta y la app mostró el mensaje que devuelve el API.
9. Cancelé la 99 y después la 98, y las dos quedaron canceladas con su razón.
10. Busqué la 98 cancelada y el formulario quedó bloqueado.
11. Eliminé la 93. Ya no existe en el API y las estadísticas se actualizaron al volver a la lista.

## Debugging

- Al compilar, Gradle no podía descargar Retrofit. El error decía PKIX path building failed. Revisé el certificado de la conexión y lo emitía Avast, el antivirus de mi compu, porque revisaba las conexiones HTTPS.
- En el emulador la lista salía vacía y las estadísticas en 0. En Logcat salía ERR_CERT_AUTHORITY_INVALID por lo mismo. No cambié la app para aceptar ese certificado porque en producción no se debe hacer. Desinstalé Avast y la app se conectó sin cambiar nada.
- Después de cerrar el emulador a la fuerza dejó de abrir. Lo arreglé con Cold Boot Now desde Device Manager.

## Evidencias

Lista y estadísticas cargadas del API.

![Lista](evidencias/proy2/01_lista.png)

Filtro por in progress.

![Filtro](evidencias/proy2/02_filtro.png)

Tarea nueva con datos del API.

![Formulario](evidencias/proy2/03_form.png)

Cancelar sin razón.

![Sin razon](evidencias/proy2/04_cancel_sin_razon.png)

Tarea vencida a in progress.

![Vencida](evidencias/proy2/05_vencida.png)

Mensaje del API por subtareas abiertas.

![Subtareas abiertas](evidencias/proy2/06_subtareas_abiertas.png)

Tarea cancelada bloqueada.

![Bloqueada](evidencias/proy2/07_bloqueada.png)
