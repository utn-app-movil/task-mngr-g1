# Proyecto2 – Bryan

Base: proy2.
Rama de trabajo: proy2-bryan.

## Implementación

- CRUD de tareas mediante Retrofit y REST API.
- Personas y productos cargados desde el API.
- Estadísticas generales y filtros por estado.
- Subtareas asociadas a una tarea padre.
- Actualización de la lista al regresar del formulario.

## Problemas encontrados y soluciones

Diagnóstico mediante Build Output, revisión de código y pruebas manuales.

| Problema | Solución |
|---|---|
| PeopleApiService y peopleRepository faltantes | Creación e inicialización del servicio y repositorio |
| Diferencia entre data del JSON y datas del modelo | Mapeo con SerializedName |
| URL anterior y rutas de tareas vacías | Configuración del servidor y endpoints |
| Valores fijos al guardar | Lectura de los campos y selectores del formulario |
| Interpretación incorrecta de fechas | Formato estricto día/mes/año |
| Acciones invisibles en modo oscuro | Corrección del tema con DarkActionBar |
| Error de conexión interpretado como tarea inexistente | Diferenciación entre error de conexión y respuesta 404 |
| ID ficticio cuando faltaban datos en la respuesta | Validación del ID recibido del servidor |
| Lista sin actualizar al regresar | Recarga de tareas y estadísticas en onResume |
| Padre cerrado no visible al consultar su subtarea | Conservación y visualización del padre asociado |

## Pruebas realizadas

- Compilación y ejecución correctas en emulador.
- Listado, estadísticas y filtros por estado.
- Carga de personas y productos desde el API.
- Creación, consulta y actualización de la tarea 112.
- Creación de la subtarea 113, asociada a la tarea 112.
- Rechazo al completar el padre con una subtarea abierta.
- Rechazo de cancelación sin motivo.
- Cancelación de la subtarea 113 con motivo y bloqueo de edición.
- Finalización de la tarea 112 después de cerrar su subtarea.
- Eliminación de la tarea temporal 116 y consulta posterior sin resultados.
- Consulta sin conexión y recuperación después de reconectar.
- Actualización de la lista después de crear y eliminar.
- Conservación del padre asociado aunque esté cerrado.

Solo se modificaron tareas propias de prueba.
Las capturas de evidencia se adjuntarán al PR.

## Mejoras

- Eliminación de la carga de personas desde JSON.
- Mensajes de error de conexión y carga.
- Conservación de la lista anterior si falla su actualización.
- Ocultamiento de Guardar y Eliminar en tareas cerradas.
- Corrección del formato mostrado de fecha y hora.
- Desactivación del registro completo de peticiones y respuestas.

## Pendiente

Estado y prioridad todavía se cargan desde los enums del código.
No se localizaron sus endpoints de catálogo en el Swagger consultado.
Se requiere confirmar las rutas con el profesor e integrar estos dropdowns.
Este requisito todavía no se considera cumplido.
