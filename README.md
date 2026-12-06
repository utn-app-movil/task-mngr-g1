# task-mngr-g1

## Evidencias de solucion de problemas y modificaciones

Para este proyecto 2 me toco hacer varios arreglos para que todo funcionara bien con el api de produccion. Aqui dejo documentado lo que fui encontrando (y depurando) y como lo solucione:

### 1. Problema con la estructura del proyecto
Al inicio me di cuenta que el proyecto no me compilaba porque todo el codigo de android estaba metido dentro de una subcarpeta llamada "TaskManager". Gradle y Android Studio no lo reconocian bien asi. 
Lo que hice fue mover todos los archivos de configuracion y la carpeta app a la raiz del repositorio y borrar lo duplicado. Ya con eso compilo bien.

### 2. Error con el ApiResponse (Debugging)
Estuve un buen rato pegado porque no me cargaban las tareas. Haciendo pruebas manuales al api me fije en el JSON que devolvia el backend y vi que el modelo `ApiResponse.kt` estaba esperando una variable llamada `datas`, pero el api de produccion en realidad mandaba `data`.
Corregi el modelo para que dijera `val data: T?` y actualize los repositorios (TaskRemoteRepository, ProductRepositoryImpl, PeopleRepositoryImpl) para que mapearan bien el json.

### 3. Faltaba instanciar un repositorio
La app se me cerraba de golpe al intentar cargar los asignados porque en `TaskManagerApp.kt` nunca se declaro el `PeopleRepositoryImpl`. 
Ahi tuve que agregar un `by lazy` para inicializar el peopleRepository pasandole el RetrofitClient correspondiente, porque sino el viewmodel se quedaba nulo.

### 4. URL de produccion
El proyecto apuntaba a una URL vieja que ya no servia (apiproduct...). Actualice el `BASE_URL` en el RetrofitClient para poner la correcta que venia en las instrucciones (taskmanager-api-movil...).

### 5. Dropdowns y lista de tareas
- **Dropdown AssignTo:** Ya quite la lectura del archivo `people.json` de los assets (y tambien borre el archivo del proyecto). Ahora el `PeopleViewModel` hace la peticion asincrona al endpoint `/api/people` y con eso se llena el spinner directamente.
- **TaskList:** Revise que la pantalla de TaskList estuviera pegandose bien a `api/tasks/metrics` y ya actualiza bien los textos de arriba (Total, pending, in progress, etc). Tambien estuve probando el filtro por status y vi que la lista se recarga correctamente dependiendo de lo que seleccione en el spinner.

Con todo esto ya deje la app funcional conectada 100% al api remoto.
