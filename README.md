# TaskManager - Proyecto 2

Rama: proy2-mario (base proy2).

## Cambios realizados

- Se configuró Retrofit con la URL del API del profesor.
- Se cambió el repositorio de tareas de Room al remoto y se completaron las rutas de consulta, inserción, modificación y eliminación.
- Se cargan las personas y productos por medio del API. No se usa el archivo JSON para llenar las personas.
- Se corrigieron los datos que se enviaban al guardar: título, persona, estado, prioridad y fecha.
- Las estadísticas se consultan en el API y se actualizan al regresar a la lista. El filtro usa las tareas recibidas del servidor.
- Se conserva la validación de las transiciones del Proyecto 1 y se muestran los errores de las operaciones remotas.

## Problemas encontrados

| Problema | Solución |
| --- | --- |
| Faltaba PeopleApiService y el repositorio de personas. | Se agregó el servicio y se configuró en TaskManagerApp. |
| La respuesta JSON usa data y no datas. | Se corrigió ApiResponse y su uso en el repositorio. |
| Las rutas de TaskApiService estaban vacías. | Se agregaron las rutas que aparecen en Swagger. |
| El formulario enviaba título vacío, estado y persona fijos. | Se leen los valores seleccionados en los controles. |
| La fecha mostrada no coincidía con el patrón usado al guardar. | Se construye LocalDate usando el calendario. |
| La lista no se recargaba al volver de editar. | Se consulta nuevamente en onResume. |
| Un error de conexión se mostraba como una lista vacía. | Se informa el error al usuario. |

## Limitaciones del API

Swagger solo publica los endpoints de tareas, métricas, personas y productos. No publica catálogos independientes de status ni priority. Las consultas a cuatro rutas posibles devolvieron 404. Se mantienen los enums del modelo original, que coinciden con los valores documentados por el servidor. Queda pendiente confirmar los endpoints con el profesor.

Los endpoints de productos publicados son de consulta; la pantalla de productos se mantiene en modo de lectura.

## Mejoras

Se bloquean las acciones durante las operaciones de guardado y eliminación, se desactivan los logs HTTP y se configuró un tiempo máximo de conexión. Se envían los valores null explícitos para quitar asociaciones de producto o tarea padre.

## Evidencia y pruebas

- [Resultados de las consultas y operaciones de prueba del API](docs/pruebas-api.txt).
- [Resultado del intento de compilación](docs/compilacion.txt).
- Se verificaron los cambios con git diff --check.

Se compiló y ejecutó correctamente la aplicación en Android Studio utilizando un dispositivo físico HONOR 600.

Para verificar la aplicación en Android Studio, abrir TaskManager y ejecutar:

1. Crear una tarea de prueba con un título identificable, persona, prioridad y fecha.
2. Buscarla por ID y verificar los datos persistidos.
3. Editar los campos y verificar los cambios.
4. Revisar las estadísticas y los cinco filtros de la lista.
5. Eliminar únicamente la tarea de prueba y verificar que ya no aparezca.

Comando de compilación y pruebas locales en Windows (desde TaskManager):

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```
