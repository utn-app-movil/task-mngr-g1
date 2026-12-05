# Proyecto 2 - Task Manager con REST API

## Problemas que encontré y cómo los solucioné

### Error 1: La app no compilaba

Cuando le di Run a la app no compiló y en la pestaña Build salieron errores en rojo diciendo que no encontraba `PeopleApiService` ni `peopleRepository`. Pasaba porque esas partes no existían pero otras clases ya las estaban usando. Para arreglarlo cree el archivo `PeopleApiService.kt` para pedir las personas al API, agregue el import en `PeopleRepositoryImpl.kt` y agregue `peopleRepository` en `TaskManagerApp.kt`.

![Error 1](app/capturas/errores/01-error-compilacion.png)

### Error 2: Los datos del API llegaban vacíos

Después de arreglar el error anterior seguían saliendo errores en Build por la palabra `datas`. En el Swagger vi que el API responde con el campo `data`, pero en el código estaba escrito como `datas`, por eso la app no encontraba los datos. Cambie el nombre a `data` en `ApiResponse.kt` y en `TaskRemoteRepository.kt`.

![Error 2 antes](app/capturas/errores/02-Datas-Datas.png)

![Error 2 después](app/capturas/errores/02-Datas_2.png)

### Error 3: Las direcciones del API estaban vacías

Las direcciones de las acciones en `TaskApiService.kt` estaban todas en blanco (`@GET("")`, `@POST("")`...), entonces la app no pedía nada a `api/tasks`. Les puse la dirección que corresponde a cada una: `api/tasks`, `api/tasks/{id}` y `api/tasks/metrics`. También cambie la dirección principal en `RetrofitClient.kt` por la del Swagger.

![Error 3](app/capturas/errores/03-Rutas.png)

### Error 4: La app seguía guardando en el celular

Cree una tarea en la app y aparecía en la lista, pero en el Swagger no estaba. Era porque en `TaskManagerApp.kt` el `taskRepository` todavía usaba la base de datos del celular (Room) y no el API. Lo cambie para que use `TaskRemoteRepository` y así todo lo de tareas pase por el API.

### Error 5: La tarea se guardaba con datos que yo no escribí

Aunque llenara el formulario, la tarea se guardaba con el título vacío, prioridad CRITICAL y asignada a una persona que no existe. En `saveTask` de `TaskActivity.kt` esos datos estaban escritos a mano. Lo cambie para que lea el título, el estado, la prioridad y la persona que elige el usuario en la pantalla.

![Error 5](app/capturas/errores/05-Datos-fijos.png)

### Error 6: La fecha de vencimiento no se guardaba bien

Elegía una fecha futura y la tarea quedaba con la fecha de hoy. En `TaskActivity.kt` la fecha se leía con el formato `yyyy/MM/DD`, pero el formato correcto que se mostrabe en el form era día/mes/año, y cuando fallaba ponía la fecha de hoy sin avisar. Cambie el formato a `dd/MM/yyyy` y si la fecha no sirve ahora sale un mensaje.

![Error 6](app/capturas/errores/06-Fecha.png)

### Error 7: Las tareas nuevas nacían completadas

Al crear una tarea quedaba en estado COMPLETED y después ya no se podía editar. En `TaskViewModel.kt`, dentro de `saveTask`, estaba escrito que toda tarea nueva se guarda como COMPLETED. Lo cambie a PENDING que es como tiene que nacer una tarea.

![Error 7](app/capturas/errores/07-Tasks-Estado-C.png)

### Error 8: La lista no se actualizaba

Si creaba, editaba o borraba una tarea y regresaba a la lista, todo seguía igual y las estadísticas de arriba tampoco cambiaban. Pasaba porque en `TaskViewModel.kt` la lista y las estadísticas se pedían al API una sola vez. Agregue la función `refreshAll()` que vuelve a pedir todo y la llamo después de guardar, editar o borrar. Para que se actualice al regresar a la pantalla.

### Error 9: Los errores del API no se mostraban

Cuando algo fallaba, por ejemplo sin internet, la lista quedaba vacía y no salía ningún mensaje. En `TaskRemoteRepository.kt` cuando había error el código devolvía una lista vacía. Lo cambie para que lea el mensaje que manda el API y lo muestre en un Toast (con `errorMessage` en `TaskViewModel.kt` y `TaskListActivity.kt`).

### Error 10: La hora se mandaba en un formato que el API no pide

La fecha y hora del cambio de estado se enviaba con muchos decimales (fracciones de segundo), y el API pide el formato año-mes-díaThora:minutos:segundos. En `RetrofitClient.kt` cambie el formato de `LocalDateTime` para que lo mande como el API lo pide, sin los decimales.

## Mejoras que hice

### Mejora 1: Lista de personas y de productos desde el API

Antes la lista de Asignado a se llenaba con el archivo `people.json` que estaba dentro de la app. Ahora en `TaskActivity.kt` se llena con lo que responde el API (`api/people`), igual que los productos (`api/products`). Usé el archivo `PeopleApiService.kt` para pedirlas. Si el API no responde, la app usa el `people.json` para que la lista no quede vacía.

### Mejora 2: Filtro por estado

Antes el filtro buscaba entre las tareas que ya estaban cargadas en el celular. Ahora en `TaskListActivity.kt` y `TaskViewModel.kt`, cuando elijo un estado, la app le pide al API solo las tareas de ese estado (`api/tasks?status=PENDING`).

### Mejora 3: Mensajes del API

Antes `TaskViewModel.kt` revisaba las reglas por su cuenta (por ejemplo si la tarea estaba completada) y después el API las volvía a revisar, o sea estaban repetidas. Quité esas revisiones de `updateTask` y `removeTask`. Ahora la app solo muestra el mensaje que manda el API, que lo lee `TaskRemoteRepository.kt`.

![Mejora 3](app/capturas/mejoras/Validaciones-repetidas.png)

### Mejora 4: Aviso cuando no hay internet

En `TaskViewModel.kt` agregue una parte que revisa qué tipo de error fue. Si es porque no hay internet sale el mensaje "No hay conexión con el servidor".

### Mejora 5: Cuadro de Cargando datos en la lista

En `TaskViewModel.kt` agregue la variable `isLoading` que dice si la app está esperando al API. En `TaskListActivity.kt` uso esa variable para mostrar el cuadro de carga mientras espera y quitarlo cuando termina.

### Mejora 6: Textos en strings.xml

Había mensajes escritos directo en el código como "Datos incompletos" o "Total:". Los pase a `strings.xml` en español y en inglés y en `TaskActivity.kt`, `TaskListActivity.kt` y `TaskViewModel.kt`.

### Mejora 7: El id de una tarea nueva

En `TaskRemoteRepository.kt`, en la función `addTask`, si el API no devolvía el id de la tarea nueva el código ponía el número 1. Lo cambie para que ponga 0 y no invente un id que no es.

![Mejora 7](app/capturas/mejoras/ID.png)

### Mejora 8: Más tiempo de espera

En `RetrofitClient.kt` subí el tiempo de espera de 30 a 60 segundos porque el servidor a veces tardaba en responder. 

### Mejora 9: Que no se pierda la opción elegida

En `TaskActivity.kt` las listas de personas, productos y tareas padre se llenan cuando el API responde. A veces la tarea abría antes que la lista y la opción elegida se perdía. Ahora la app guarda lo que tiene la tarea (persona, producto y tarea padre) y lo vuelve a seleccionar cuando la lista termina de cargar.




## Pruebas realizadas

Para las pruebas use mi nombre en los títulos de las tareas

### Prueba 1: Crear una tarea

Cree una tarea, la tarea se guardó con éxito, con estado Pendiente y se le asignó el id 20.

![Prueba 1-1](app/capturas/prueba/test1.png)
![Prueba 1-2](app/capturas/prueba/test1-2.png)
![Prueba 1-3](app/capturas/prueba/test1-3.png)


### Prueba 2: Listas que vienen del API

Abrí las listas del Task form una por una: estado, prioridad, asignado a y producto, luego miré las llamadas al API por el Logcat. Lo que se esperaba de la prueba es que la tarea solo tenga el estado Pendiente para seleccionar, y la persona asignada, la tarea padre y los productos se llenaran desde la API.

![Prueba 2-1](app/capturas/prueba/test2-1.png)
![Prueba 2-2](app/capturas/prueba/test2-2.png)
![Prueba 2-3](app/capturas/prueba/test2-3.png)


### Prueba 3: Ver una tarea

Abrí la lista de tareas, entré a la tarea y miré que los datos se rellenaran correctamente y observé la petición de la tarea en el Logcat.

![Prueba 3-1](app/capturas/prueba/test3-1.png)
![Prueba 3-2](app/capturas/prueba/test3-2.png)
![Prueba 3-3](app/capturas/prueba/test3-3.png)


### Prueba 4: Editar una tarea

Abrí una tarea y edité su descripción.

![Prueba 4-1](app/capturas/prueba/test4-1.png)
![Prueba 4-2](app/capturas/prueba/test4-2.png)
![Prueba 4-3](app/capturas/prueba/test4-3.png)


### Prueba 5: Pasar de Pendiente a En progreso

Abrí la tarea que creé con una fecha futura, cambié su estado a En progreso y miré la petición de PUT en el Logcat.

![Prueba 5-1](app/capturas/prueba/test5-1.png)
![Prueba 5-2](app/capturas/prueba/test5-2.png)


### Prueba 6: En progreso con fecha vencida

Creé una tarea con una fecha pasada e intenté cambiar su estado a En progreso, esperando que saliera el mensaje de que la fecha de vencimiento es menor a la fecha actual.

![Prueba 6-1](app/capturas/prueba/test6-1.png)
![Prueba 6-2](app/capturas/prueba/test6-2.png)
![Prueba 6-3](app/capturas/prueba/test6-3.png)
![Prueba 6-4](app/capturas/prueba/test6-4.png)
![Prueba 6-5](app/capturas/prueba/test6-5.png)

### Prueba 7: Regresar a Pendiente

Abrí la tarea de la Prueba 1 para observar la lista de estado: En progreso, Completada o Cancelada, y que no aparezca el estado Pendiente.

![Prueba 7-1](app/capturas/prueba/test7-1.png)


### Prueba 8: Cancelar sin razón

Intenté cancelar una tarea sin un motivo de cancelación, lo que esperaba era el mensaje de que se debe dar un motivo para cancelar la tarea y que su estado siguiera en Pendiente.

![Prueba 8-1](app/capturas/prueba/test8-1.png)


### Prueba 9: Cancelar con razón

En la misma tarea coloqué un motivo para cancelarla, observé que su estado cambiara a Cancelada y miré la petición desde el Logcat.

![Prueba 9-1](app/capturas/prueba/test9-1.png)
![Prueba 9-2](app/capturas/prueba/test9-2.png)
![Prueba 9-3](app/capturas/prueba/test9-3.png)


### Prueba 10: Editar o borrar una tarea terminada

Abrí la tarea que ya tengo en estado Cancelado y probé eliminarla. Esperaba que saliera el aviso de que no se puede modificar, que los campos estuvieran bloqueados y que la API no me permitiera realizar la petición.

![Prueba 10-1](app/capturas/prueba/test10-1.png)
![Prueba 10-2](app/capturas/prueba/test10-2.png)
![Prueba 10-3](app/capturas/prueba/test10-3.png)
![Prueba 10-4](app/capturas/prueba/test10-4.png)


### Prueba 11: Producto sin stock

La API no contaba con productos con stock 0 para realizar la prueba, para que saltara el mensaje de que el producto no tiene stock disponible.

![Prueba 11-1](app/capturas/prueba/test11-1.png)


### Prueba 12: Tarea padre

Creé una tarea y le asigné una tarea padre, luego miré la tarea nueva para observar si la padre se asignó correctamente.

![Prueba 12-1](app/capturas/prueba/test12-1.png)


### Prueba 13: Borrar una tarea

Abrí la tarea que estaba en estado Pendiente y la eliminé. Esperaba que no apareciera en la lista ni en las estadísticas, y miré la petición.

![Prueba 13-1](app/capturas/prueba/test13-1.png)
![Prueba 13-2](app/capturas/prueba/test13-2.png)
![Prueba 13-3](app/capturas/prueba/test13-3.png)
![Prueba 13-4](app/capturas/prueba/test13-4.png)
![Prueba 13-5](app/capturas/prueba/test13-5.png)
![Prueba 13-6](app/capturas/prueba/test13-6.png)

### Prueba 14: Filtro por estado

Probé 2 filtros de estado de la lista y miré su petición.

![Prueba 14-1](app/capturas/prueba/test14-1.png)
![Prueba 14-2](app/capturas/prueba/test14-2.png)
![Prueba 14-3](app/capturas/prueba/test14-3.png)


### Prueba 15: Estadísticas de arriba

Observé los números de las estadísticas, que igualmente en la Prueba 13 se observó cuando subieron y bajaron las estadísticas.

![Prueba 15-1](app/capturas/prueba/test15-1.png)


### Prueba 16: Sin internet

Desactivé el internet del celular y abrí la lista de tareas, esperando que saliera el mensaje de no hay conexión con el servidor. Luego al volver activarlo, debe de cargar la lista de tareas desde la API

![Prueba 16-1](app/capturas/prueba/test16-1.png)
![Prueba 16-2](app/capturas/prueba/test16-2.png)