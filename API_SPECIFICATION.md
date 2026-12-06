# 📡 TaskManager REST API Specification Document

This document defines the complete functional requirements, business rules, data schemas, and exact JSON request/response payloads required for the REST API to be consumed by the TaskManager Android Application.

---

## 🏛️ 1. Global Architecture & Response Envelope

All API endpoints **MUST** return a top-level JSON wrapper adhering to the `ApiResponse<T>` contract:

```json
{
  "data": null,
  "responseCode": "STRING_RESPONSE_CODE",
  "message": "Human-readable description of the operation result."
}
```

### 📌 Base URL Configuration
- **Base URL:** `https://apiproduct-d4aefnf0h9gscvc4.eastus-01.azurewebsites.net/`
- **Headers:** `Content-Type: application/json`

---

## 🗄️ 2. Data Schemas & Field Dictionaries

### 📋 A. Task Data Model (`Task`)

| Field Name | JSON Key | Data Type | Nullable | Example / Format | Description & Constraints |
| :--- | :--- | :--- | :---: | :--- | :--- |
| **Task ID** | `id` | Integer | **No** | `1` | Primary Key. Auto-incremented on backend (`0` sent on creation). |
| **Title** | `title` | String | **No** | `"Mantenimiento Servidores"` | Mandatory non-empty string. |
| **Description** | `description` | String | **No** | `"Aplicar parches de seguridad"` | Detailed description. |
| **Due Date** | `dueDate` | String | **No** | `"2025-06-15"` | Format `YYYY-MM-DD` (ISO-8601). |
| **Creation Date** | `creationDate` | String | **No** | `"2025-05-01"` | Format `YYYY-MM-DD` (ISO-8601). Defaults to current date. |
| **Status** | `status` | String | **No** | `"PENDING"` | Enum: `"PENDING"`, `"IN_PROGRESS"`, `"COMPLETED"`, `"CANCELLED"`. |
| **Assigned To** | `assignedTo` | String | **No** | `"Juan Pérez"` | Selected name from `assets/people.json`. |
| **Priority** | `priority` | String | **No** | `"HIGH"` | Enum: `"LOW"`, `"MEDIUM"`, `"HIGH"`, `"CRITICAL"`. |
| **Notes** | `notes` | String | **No** | `"Revisar backups antes"` | Observations or notes. |
| **Parent Task ID** | `parentTaskId` | Integer | **Yes** | `2` | `null` for main task; Integer ID if subtask of an existing task. |
| **Cancellation Reason** | `cancellationReason` | String | **Yes** | `"Falta de presupuesto"` | Mandatory if `status` is `"CANCELLED"`; otherwise `null`. |
| **Status Change Date** | `statusChangeDateTime` | String | **Yes** | `"2025-05-02T10:30:00"` | Format `YYYY-MM-DDTHH:mm:ss` (ISO-8601). Updated on status changes. |
| **Product ID** | `productId` | Integer | **Yes** | `1` | ID of required product / insumo from products inventory. |
| **Product Name** | `productNombre` | String | **Yes** | `"Mouse Inalámbrico"` | Name of required product / insumo. |

---

### 📦 B. Product Data Model (`Product`)

| Field Name | JSON Key | Data Type | Nullable | Example | Description |
| :--- | :--- | :--- | :---: | :--- | :--- |
| **Product ID** | `id` | Integer | **No** | `1` | Auto-incremental product ID. |
| **Name** | `nombre` | String | **No** | `"Mouse Inalámbrico"` | Product name. |
| **Category** | `categoria` | String | **No** | `"Electrónica"` | Category name. |
| **Price** | `precio` | Double | **No** | `18.99` | Unit price. |
| **Quantity / Stock** | `cantidad` | Integer | **No** | `35` | Available stock count. |
| **Photo Path** | `fotoPath` | String | **Yes** | `""` | Image URL or file path. |

---

### 📊 C. Task Metrics Model (`TaskMetrics`)

| Field Name | JSON Key | Data Type | Example | Description |
| :--- | :--- | :--- | :--- | :--- |
| **Total Tasks** | `totalTasks` | Integer | `15` | Total count of all tasks. |
| **Pending Count** | `pendingCount` | Integer | `5` | Count of tasks in `PENDING` status. |
| **In Progress Count**| `inProgressCount` | Integer | `4` | Count of tasks in `IN_PROGRESS` status. |
| **Completed Count** | `completedCount` | Integer | `4` | Count of tasks in `COMPLETED` status. |
| **Cancelled Count** | `cancelledCount` | Integer | `2` | Count of tasks in `CANCELLED` status. |

---

## ⚙️ 3. Business Rules & State Machine Requirements

1. **Auto-Incremental Primary Keys:**
   - The primary key `id` for new tasks **MUST** be generated auto-incrementally by the backend database (`1`, `2`, `3`...).
2. **Initial Task Status:**
   - New tasks submitted via `POST /api/tasks` **MUST** be initialized with `status: "PENDING"`.
3. **Task Inmutability:**
   - Tasks in status `"COMPLETED"` or `"CANCELLED"` **CANNOT** be updated or deleted. Attempting to update/delete them must return HTTP 409 Conflict.
4. **Forbidden Regress Transition:**
   - A task currently in `"IN_PROGRESS"` **CANNOT** regress back to `"PENDING"`. Attempting to do so must return HTTP 400 Bad Request.
5. **Due Date Validation:**
   - Transitioning a task to `"IN_PROGRESS"` requires that `dueDate >= currentDate`. If `dueDate` is in the past, return HTTP 400 Bad Request.
6. **Cancellation Reason Requirement:**
   - Transitioning a task to `"CANCELLED"` **REQUIRES** a non-empty `cancellationReason`.
7. **Product Stock Validation:**
   - Associating a `productId` to a task requires that `cantidad > 0` in product inventory.

---

## 🚀 4. REST Endpoints Specification

### 1️⃣ `GET /api/tasks` - List All Tasks (With Optional Status Query Parameter)
- **HTTP Method:** `GET`
- **Query Parameter:** `status` (Optional string: `"PENDING"`, `"IN_PROGRESS"`, `"COMPLETED"`, `"CANCELLED"`)
- **Example Request:** `GET /api/tasks?status=IN_PROGRESS`

#### Success Response (HTTP 200 OK)
```json
{
  "data": [
    {
      "id": 1,
      "title": "Mantenimiento Servidores",
      "description": "Aplicar parches de seguridad",
      "dueDate": "2025-06-15",
      "creationDate": "2025-05-01",
      "status": "IN_PROGRESS",
      "assignedTo": "Juan Pérez",
      "priority": "HIGH",
      "notes": "Revisar backups antes",
      "parentTaskId": null,
      "cancellationReason": null,
      "statusChangeDateTime": "2025-05-02T10:30:00",
      "productId": 1,
      "productNombre": "Mouse Inalámbrico"
    }
  ],
  "responseCode": "TASKS_FOUND",
  "message": "Lista de tareas obtenida correctamente."
}
```

---

### 2️⃣ `GET /api/tasks/{id}` - Get Task by ID
- **HTTP Method:** `GET`
- **URL Path Parameter:** `id` (Integer)
- **Example Request:** `GET /api/tasks/1`

#### Success Response (HTTP 200 OK)
```json
{
  "data": {
    "id": 1,
    "title": "Mantenimiento Servidores",
    "description": "Aplicar parches de seguridad",
    "dueDate": "2025-06-15",
    "creationDate": "2025-05-01",
    "status": "IN_PROGRESS",
    "assignedTo": "Juan Pérez",
    "priority": "HIGH",
    "notes": "Revisar backups antes",
    "parentTaskId": null,
    "cancellationReason": null,
    "statusChangeDateTime": "2025-05-02T10:30:00",
    "productId": 1,
    "productNombre": "Mouse Inalámbrico"
  },
  "responseCode": "TASK_FOUND",
  "message": "Tarea encontrada con éxito."
}
```

#### Error Response (HTTP 404 Not Found)
```json
{
  "data": null,
  "responseCode": "TASK_NOT_FOUND",
  "message": "La tarea con el ID especificado no fue encontrada."
}
```

---

### 3️⃣ `POST /api/tasks` - Create New Task
- **HTTP Method:** `POST`
- **Example Request Payload:**
```json
{
  "id": 0,
  "title": "Instalar Licencias de Software",
  "description": "Desplegar licencias en ventas",
  "dueDate": "2025-07-01",
  "creationDate": "2025-05-02",
  "status": "PENDING",
  "assignedTo": "María Gómez",
  "priority": "MEDIUM",
  "notes": "Coordinar horario con el jefe de área",
  "parentTaskId": 1,
  "cancellationReason": null,
  "statusChangeDateTime": "2025-05-02T11:00:00",
  "productId": 2,
  "productNombre": "Teclado Ergonómico"
}
```

#### Success Response (HTTP 201 Created)
```json
{
  "data": {
    "id": 2,
    "title": "Instalar Licencias de Software",
    "description": "Desplegar licencias en ventas",
    "dueDate": "2025-07-01",
    "creationDate": "2025-05-02",
    "status": "PENDING",
    "assignedTo": "María Gómez",
    "priority": "MEDIUM",
    "notes": "Coordinar horario con el jefe de área",
    "parentTaskId": 1,
    "cancellationReason": null,
    "statusChangeDateTime": "2025-05-02T11:00:00",
    "productId": 2,
    "productNombre": "Teclado Ergonómico"
  },
  "responseCode": "TASK_CREATED",
  "message": "Tarea creada con éxito."
}
```

#### Error Response: Insufficient Product Stock (HTTP 400 Bad Request)
```json
{
  "data": null,
  "responseCode": "PRODUCT_NO_STOCK",
  "message": "El producto 'Teclado Ergonómico' no tiene stock disponible (Stock: 0)."
}
```

---

### 4️⃣ `PUT /api/tasks/{id}` - Update Task & State Machine
- **HTTP Method:** `PUT`
- **URL Path Parameter:** `id` (Integer)
- **Example Request Payload:**
```json
{
  "id": 1,
  "title": "Mantenimiento Servidores",
  "description": "Aplicar parches de seguridad",
  "dueDate": "2025-06-15",
  "creationDate": "2025-05-01",
  "status": "CANCELLED",
  "assignedTo": "Juan Pérez",
  "priority": "HIGH",
  "notes": "Revisar backups antes",
  "parentTaskId": null,
  "cancellationReason": "Sin ventana de mantenimiento aprobada",
  "statusChangeDateTime": "2025-05-03T16:45:00",
  "productId": 1,
  "productNombre": "Mouse Inalámbrico"
}
```

#### Success Response (HTTP 200 OK)
```json
{
  "data": {
    "id": 1,
    "title": "Mantenimiento Servidores",
    "description": "Aplicar parches de seguridad",
    "dueDate": "2025-06-15",
    "creationDate": "2025-05-01",
    "status": "CANCELLED",
    "assignedTo": "Juan Pérez",
    "priority": "HIGH",
    "notes": "Revisar backups antes",
    "parentTaskId": null,
    "cancellationReason": "Sin ventana de mantenimiento aprobada",
    "statusChangeDateTime": "2025-05-03T16:45:00",
    "productId": 1,
    "productNombre": "Mouse Inalámbrico"
  },
  "responseCode": "TASK_UPDATED",
  "message": "Tarea actualizada correctamente."
}
```

#### Error Payloads Matrix

| Scenario | HTTP Status Code | Response Payload (`ApiResponse<null>`) |
| :--- | :---: | :--- |
| **Task is Completed or Cancelled** | `409 Conflict` | `{"data": null, "responseCode": "TASK_IMMUTABLE", "message": "Una tarea completada o cancelada no se puede modificar."}` |
| **Forbidden Transition `IN_PROGRESS` $\rightarrow$ `PENDING`** | `400 Bad Request` | `{"data": null, "responseCode": "INVALID_STATE_TRANSITION", "message": "Una tarea en progreso no puede moverse a estado Pendiente."}` |
| **Transition to `IN_PROGRESS` with `dueDate` in the past** | `400 Bad Request` | `{"data": null, "responseCode": "EXPIRED_DUE_DATE", "message": "No se puede mover a En Progreso porque la fecha de vencimiento es menor a la fecha actual."}` |
| **Transition to `CANCELLED` without `cancellationReason`** | `400 Bad Request` | `{"data": null, "responseCode": "MISSING_CANCELLATION_REASON", "message": "Debe indicar la razón de cancelación."}` |

---

### 5️⃣ `DELETE /api/tasks/{id}` - Delete Task
- **HTTP Method:** `DELETE`
- **URL Path Parameter:** `id` (Integer)

#### Success Response (HTTP 200 OK)
```json
{
  "data": true,
  "responseCode": "TASK_DELETED",
  "message": "Tarea eliminada correctamente."
}
```

#### Error Response: Immutable Task (HTTP 409 Conflict)
```json
{
  "data": false,
  "responseCode": "TASK_IMMUTABLE",
  "message": "Una tarea completada o cancelada no se puede eliminar."
}
```

---

### 6️⃣ `GET /api/tasks/metrics` - Task Metrics Dashboard
- **HTTP Method:** `GET`

#### Success Response (HTTP 200 OK)
```json
{
  "data": {
    "totalTasks": 15,
    "pendingCount": 5,
    "inProgressCount": 4,
    "completedCount": 4,
    "cancelledCount": 2
  },
  "responseCode": "METRICS_FOUND",
  "message": "Métricas obtenidas con éxito."
}
```

---

### 7️⃣ `GET /api/products` - List Inventory Products
- **HTTP Method:** `GET`

#### Success Response (HTTP 200 OK)
```json
{
  "data": [
    {
      "id": 1,
      "nombre": "Mouse Inalámbrico",
      "categoria": "Electrónica",
      "precio": 18.99,
      "cantidad": 35,
      "fotoPath": ""
    },
    {
      "id": 2,
      "nombre": "Teclado Ergonómico",
      "categoria": "Electrónica",
      "precio": 45.50,
      "cantidad": 0,
      "fotoPath": ""
    }
  ],
  "responseCode": "INFO_FOUND",
  "message": "Action executed sucessfully."
}
```
