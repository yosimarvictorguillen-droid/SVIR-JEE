# API REST de SVIR-JEE

Jakarta REST (Jersey 3.1) bajo la ruta **`/svir-jee/api`**. Responde JSON en UTF-8.
Código: paquete `com.svir.jee.api`. Las pruebas están en `ApiRestTest`.

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `GET` | `/api/productos` | Público | Productos activos del catálogo. |
| `GET` | `/api/productos/{id}` | Público | Un producto activo; `404` si no existe. |
| `GET` | `/api/pedidos/{id}/estado` | Público | Estado, canal, total y fecha de un pedido (sin datos personales). |
| `PUT` | `/api/pedidos/{id}/estado` | Personal con sesión | Cambia el estado de un pedido. |
| `POST` | `/api/documentos/validar` | Público | Revisa el formato de un documento (no consulta la base de datos). |

## Ejemplos

```bash
# Catálogo
curl http://localhost:8080/svir-jee/api/productos

# Un producto
curl http://localhost:8080/svir-jee/api/productos/1

# Estado de un pedido
curl http://localhost:8080/svir-jee/api/pedidos/12/estado
```

Respuesta de `GET /api/productos/1`:

```json
{ "id": 1, "nombre": "Torta de chocolate", "descripcion": "Torta de chocolate rellena de manjar",
  "precio": 45.00, "stock": 8, "disponible": true, "imagenUrl": null }
```

Respuesta de `GET /api/pedidos/12/estado`:

```json
{ "id": 12, "estado": "LISTO", "canal": "TIENDA", "total": 57.50, "fecha": "2026-11-20T10:31:05" }
```

## Cambio de estado (`PUT`)

Usa la sesión del panel (cookie `JSESSIONID`): primero se inicia sesión en `/svir-jee/login`.

```bash
curl -X PUT http://localhost:8080/svir-jee/api/pedidos/12/estado \
     -H "Content-Type: application/json" -b "JSESSIONID=<tu cookie>" \
     -d '{"estado":"LISTO"}'
```

| Rol | Estados que puede poner |
|---|---|
| `ADMIN`, `VENTAS` | `PENDIENTE`, `PREPARACION`, `LISTO`, `EN_CAMINO`, `ENTREGADO` |
| `REPARTIDOR` | `EN_CAMINO`, `ENTREGADO` |
| `COCINA` | ninguno |

`CANCELADO` no se acepta por la API porque devuelve stock: se cancela desde la pantalla *Pedidos*.
Cada cambio queda en la bitácora de auditoría (`API_ESTADO_PEDIDO`).

## Validación de documento (`POST`)

```bash
curl -X POST http://localhost:8080/svir-jee/api/documentos/validar \
     -H "Content-Type: application/json" -d '{"tipo":"DNI","documento":"1234"}'
```

```json
{ "valido": false, "mensaje": "El DNI debe tener 8 dígitos." }
```

Tipos: `DNI`, `CE` y `PASAPORTE`. Sin cuerpo responde `400`.

## Códigos de respuesta

| Código | Cuándo |
|---|---|
| `200` | Correcto. |
| `400` | Estado no válido en el cuerpo. |
| `401` | No hay sesión de personal. |
| `403` | El rol no puede dejar el pedido en ese estado. |
| `404` | El producto o pedido no existe, o el id no es un número. |
| `409` | El pedido ya está `ENTREGADO` o `CANCELADO`. |
| `500` | Error de base de datos (el detalle solo queda en el log). |

Los errores devuelven `{"error": "mensaje"}`.

## Uso desde las páginas (jQuery)

La página *Mis pedidos* (`/tienda/mis-pedidos.xhtml`) consulta `GET /api/pedidos/{id}/estado` cada 20 segundos
con `$.getJSON` mientras el pedido siga en curso, y se recarga sola cuando cambia el estado:

```javascript
$.getJSON(contexto + '/api/pedidos/' + id + '/estado').done(function (pedido) {
    if (pedido.estado !== estadoActual) { window.location.reload(); }
});
```

Además:

- El **checkout** (`/tienda/checkout.xhtml`) envía un `POST` con `$.ajax` a `/api/documentos/validar` al cambiar el documento y muestra el resultado bajo el campo.
- El **panel de reparto** (`/app/jsf/repartidor.xhtml`) cambia el estado con un `PUT` con `$.ajax` a `/api/pedidos/{id}/estado` usando la sesión del personal.

## Ajax a un WebServlet (fuera de la API)

El dashboard JSF (`/app/jsf/dashboard.xhtml`, tarjeta *Alertas de stock*) llama con `$.getJSON` a
`GET /svir-jee/app/ajax/stock-bajo`, atendido por `StockAjaxServlet`. Exige sesión del personal (`ADMIN`, `VENTAS` o
`COCINA`).

```json
{ "productos": [ { "nombre": "Queque marmoleado", "stock": 1, "minimo": 4 } ], "ingredientes": [] }
```
