# Diccionario de datos - base `reposteria_jee`

Generado desde `information_schema` de MySQL 8.4 (14 tablas). El script `schema.sql` crea la estructura completa;
`AppStartupListener` aplica al arrancar las migraciones que falten. El respaldo se hace con `scripts/backup-bd.bat`.

Convenciones: clave `PRI` = llave primaria, `UNI` = valor único, `MUL` = índice o llave foránea.

## auditoria

Bitácora de seguridad (entidad JPA): inicios de sesión, accesos denegados, pedidos de la tienda y reportes.

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `bigint` | NO | PRI |  | auto_increment |
| `fecha` | `datetime(6)` | NO | MUL |  |  |
| `usuario` | `varchar(150)` | NO |  |  |  |
| `accion` | `varchar(40)` | NO | MUL |  |  |
| `detalle` | `varchar(500)` | YES |  |  |  |

## clientes

Compradores con cuenta en la tienda. El documento (DNI, carné de extranjería o pasaporte) es único.

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `nombre` | `varchar(100)` | NO |  |  |  |
| `tipo_documento` | `varchar(12)` | NO |  | `DNI` |  |
| `dni` | `varchar(12)` | YES | UNI |  |  |
| `ruc` | `varchar(11)` | YES |  |  |  |
| `telefono` | `varchar(20)` | YES |  |  |  |
| `direccion` | `varchar(255)` | YES |  |  |  |
| `email` | `varchar(150)` | YES |  |  |  |
| `password_hash` | `varchar(100)` | YES |  |  |  |
| `activo` | `tinyint(1)` | NO |  | `1` |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |
| `updated_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED on update CURRENT_TIMESTAMP |

## conversiones_invitado

Trazabilidad de cada paso de invitado a cliente (cómo se validó la identidad y cuántos pedidos se vincularon).

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `invitado_id` | `int` | NO | MUL |  |  |
| `cliente_id` | `int` | NO | MUL |  |  |
| `pedidos_vinculados` | `int` | NO |  | `0` |  |
| `validacion` | `varchar(30)` | NO |  |  |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |

Llaves foráneas:
- `cliente_id` -> `clientes.id`
- `invitado_id` -> `invitados.id`

## detalle_pedido

Líneas de cada pedido: producto, cantidad pedida, cantidad atendida, precio y subtotal.

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `pedido_id` | `int` | NO | MUL |  |  |
| `producto_id` | `int` | NO | MUL |  |  |
| `cantidad` | `int` | NO |  |  |  |
| `cantidad_atendida` | `int` | NO |  | `0` |  |
| `precio_unitario` | `decimal(10,2)` | NO |  |  |  |
| `subtotal` | `decimal(10,2)` | NO |  |  |  |
| `estado` | `enum('PENDIENTE','PARCIAL','ATENDIDO','CANCELADO')` | NO |  | `PENDIENTE` |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |

Llaves foráneas:
- `pedido_id` -> `pedidos.id`
- `producto_id` -> `productos.id`

## ingredientes

Insumos de cocina con unidad de medida, stock y stock mínimo.

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `nombre` | `varchar(100)` | NO |  |  |  |
| `unidad_medida` | `varchar(20)` | NO |  |  |  |
| `stock` | `decimal(10,2)` | NO |  | `0.00` |  |
| `stock_minimo` | `decimal(10,2)` | NO |  | `0.00` |  |
| `activo` | `tinyint(1)` | NO |  | `1` |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |
| `updated_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED on update CURRENT_TIMESTAMP |

## invitados

Compradores sin cuenta, identificados por su documento único. Pasan a ACTIVO/CONVERTIDO al crear su cuenta.

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `tipo_documento` | `varchar(12)` | NO |  | `DNI` |  |
| `documento` | `varchar(12)` | NO | UNI |  |  |
| `nombre` | `varchar(150)` | NO |  |  |  |
| `telefono` | `varchar(30)` | YES |  |  |  |
| `estado` | `enum('ACTIVO','CONVERTIDO')` | NO |  | `ACTIVO` |  |
| `cliente_id` | `int` | YES | MUL |  |  |
| `fecha_conversion` | `datetime` | YES |  |  |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |

Llaves foráneas:
- `n` -> `v.i`
- `l` -> `i.e`
- `l` -> `i.e`
- `d` -> `.`

## movimientos_ingrediente

Kárdex de ingredientes: cada entrada, salida o ajuste con stock anterior y nuevo.

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `ingrediente_id` | `int` | NO | MUL |  |  |
| `tipo` | `enum('ENTRADA','SALIDA','AJUSTE')` | NO |  |  |  |
| `motivo` | `enum('COMPRA','PRODUCCION','CANCELACION','MERMA','AJUSTE_MANUAL')` | NO |  |  |  |
| `cantidad` | `decimal(10,2)` | NO |  |  |  |
| `stock_anterior` | `decimal(10,2)` | NO |  |  |  |
| `stock_nuevo` | `decimal(10,2)` | NO |  |  |  |
| `referencia_tipo` | `enum('PRODUCCION','MANUAL','COMPRA')` | NO |  |  |  |
| `referencia_id` | `int` | YES |  |  |  |
| `usuario_id` | `int` | YES | MUL |  |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |

Llaves foráneas:
- `ingrediente_id` -> `ingredientes.id`
- `usuario_id` -> `usuarios.id`

## movimientos_producto

Kárdex de productos: cada entrada, salida o ajuste con stock anterior y nuevo.

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `producto_id` | `int` | NO | MUL |  |  |
| `tipo` | `enum('ENTRADA','SALIDA','AJUSTE')` | NO |  |  |  |
| `motivo` | `enum('PRODUCCION','VENTA','CANCELACION','MERMA','AJUSTE_MANUAL')` | NO |  |  |  |
| `cantidad` | `int` | NO |  |  |  |
| `stock_anterior` | `int` | NO |  |  |  |
| `stock_nuevo` | `int` | NO |  |  |  |
| `referencia_tipo` | `enum('PEDIDO','PRODUCCION','MANUAL')` | NO |  |  |  |
| `referencia_id` | `int` | YES |  |  |  |
| `usuario_id` | `int` | YES | MUL |  |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |

Llaves foráneas:
- `producto_id` -> `productos.id`
- `usuario_id` -> `usuarios.id`

## pedidos

Cabecera del pedido (comprador, canal, estado, total, observación y datos del comprobante B001/F001).

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `cliente_id` | `int` | YES | MUL |  |  |
| `invitado_id` | `int` | YES | MUL |  |  |
| `nombre_invitado` | `varchar(150)` | YES |  |  |  |
| `usuario_id` | `int` | YES | MUL |  |  |
| `total` | `decimal(10,2)` | NO |  | `0.00` |  |
| `estado` | `enum('PENDIENTE','PARCIAL','PREPARACION','LISTO','EN_CAMINO','ENTREGADO','CANCELADO')` | NO |  | `PENDIENTE` |  |
| `tipo_origen` | `enum('PRESENCIAL','TIENDA','WHATSAPP','WEB','DELIVERY')` | NO |  | `PRESENCIAL` |  |
| `observacion` | `text` | YES |  |  |  |
| `comprobante_tipo` | `varchar(20)` | YES |  |  |  |
| `comprobante_numero` | `varchar(20)` | YES | UNI |  |  |
| `comprobante_documento` | `varchar(20)` | YES |  |  |  |
| `comprobante_fecha` | `datetime` | YES |  |  |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |
| `updated_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED on update CURRENT_TIMESTAMP |

Llaves foráneas:
- `cliente_id` -> `clientes.id`
- `invitado_id` -> `invitados.id`
- `usuario_id` -> `usuarios.id`

## produccion_detalle

Productos y cantidades de cada orden de producción.

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `produccion_id` | `int` | NO | MUL |  |  |
| `producto_id` | `int` | NO | MUL |  |  |
| `cantidad_planificada` | `int` | NO |  |  |  |
| `cantidad_producida` | `int` | NO |  | `0` |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |

Llaves foráneas:
- `produccion_id` -> `producciones.id`
- `producto_id` -> `productos.id`

## producciones

Órdenes de producción de la cocina (por pedido o para stock).

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `tipo` | `enum('PEDIDO','STOCK')` | NO |  |  |  |
| `pedido_id` | `int` | YES | MUL |  |  |
| `usuario_id` | `int` | NO | MUL |  |  |
| `estado` | `enum('PENDIENTE','EN_PROCESO','TERMINADO','CANCELADO')` | NO |  | `PENDIENTE` |  |
| `observacion` | `text` | YES |  |  |  |
| `fecha_inicio` | `timestamp` | YES |  |  |  |
| `fecha_fin` | `timestamp` | YES |  |  |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |
| `updated_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED on update CURRENT_TIMESTAMP |

Llaves foráneas:
- `pedido_id` -> `pedidos.id`
- `usuario_id` -> `usuarios.id`

## productos

Catálogo de postres a la venta, con precio, stock y stock mínimo.

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `nombre` | `varchar(100)` | NO |  |  |  |
| `descripcion` | `text` | YES |  |  |  |
| `precio` | `decimal(10,2)` | NO |  |  |  |
| `stock` | `int` | NO |  | `0` |  |
| `stock_minimo` | `int` | NO |  | `0` |  |
| `activo` | `tinyint(1)` | NO |  | `1` |  |
| `imagen_url` | `varchar(500)` | YES |  |  |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |
| `updated_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED on update CURRENT_TIMESTAMP |

## recetas

Cuánto de cada ingrediente lleva una unidad de cada producto.

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `producto_id` | `int` | NO | MUL |  |  |
| `ingrediente_id` | `int` | NO | MUL |  |  |
| `cantidad` | `decimal(10,2)` | NO |  |  |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |
| `updated_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED on update CURRENT_TIMESTAMP |

Llaves foráneas:
- `ingrediente_id` -> `ingredientes.id`
- `producto_id` -> `productos.id`

## usuarios

Personal interno que entra al panel (rol ADMIN, VENTAS, COCINA o REPARTIDOR). La clave se guarda con BCrypt.

| Columna | Tipo | Nulo | Clave | Por defecto | Extra |
|---|---|---|---|---|---|
| `id` | `int` | NO | PRI |  | auto_increment |
| `nombre` | `varchar(100)` | NO |  |  |  |
| `email` | `varchar(120)` | NO | UNI |  |  |
| `password_hash` | `varchar(255)` | NO |  |  |  |
| `rol` | `enum('ADMIN','VENTAS','COCINA','REPARTIDOR')` | NO |  |  |  |
| `activo` | `tinyint(1)` | NO |  | `1` |  |
| `telefono` | `varchar(20)` | YES |  |  |  |
| `created_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED |
| `updated_at` | `timestamp` | NO |  | `CURRENT_TIMESTAMP` | DEFAULT_GENERATED on update CURRENT_TIMESTAMP |

## Relaciones principales

```mermaid
erDiagram
    clientes ||--o{ pedidos : "realiza"
    invitados ||--o{ pedidos : "realiza (sin cuenta)"
    invitados ||--o| conversiones_invitado : "se convierte"
    usuarios ||--o{ pedidos : "atiende"
    pedidos ||--|{ detalle_pedido : "contiene"
    productos ||--o{ detalle_pedido : "se vende en"
    productos ||--o{ recetas : "lleva"
    ingredientes ||--o{ recetas : "se usa en"
    producciones ||--|{ produccion_detalle : "produce"
    productos ||--o{ produccion_detalle : "es producido"
    productos ||--o{ movimientos_producto : "kardex"
    ingredientes ||--o{ movimientos_ingrediente : "kardex"
```
