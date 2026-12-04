# SVIR-JEE — Sistema de Ventas e Inventario para Repostería

Sistema web de la repostería **Dulce Momento** (curso Desarrollo Web Integrado, UTP, Grupo 7). Java EE sobre
Tomcat: dos paneles para el personal (JSP y Jakarta Faces), una **tienda pública en JSF**, una **API REST** y MySQL.

---

## Stack tecnológico

| Capa | Tecnología |
|---|---|
| Lenguaje y servidor | Java 21, Apache Tomcat 11 (Jakarta EE 11), Maven (`.war`) |
| Interfaz | Jakarta Faces 4.1 (Mojarra) + Facelets, JSP/Servlets, Bootstrap 5, BootsFaces 2.0 (página *Inventario*), Ajax (`f:ajax`) y jQuery |
| Beans | CDI (Weld 6): `@ViewScoped`, `@SessionScoped`, `@RequestScoped` |
| API | Jakarta REST (Jersey 3.1) + Jackson, rutas `/api/*` |
| Datos | MySQL 8 · DAO con JDBC puro (`PreparedStatement`) · JPA/Hibernate para la bitácora (`persistence.xml`) |
| Librerías | Google Guava, Apache Commons Lang, Apache POI (Excel), Logback/SLF4J, jBCrypt |
| Pruebas | JUnit 5 + Mockito: 64 pruebas (unitarias, integración, API y seguridad) |

Documentación técnica en [`docs/`](docs): [arquitectura](docs/ARQUITECTURA.md), [API REST](docs/API.md),
[base de datos](docs/BASE_DE_DATOS.md), [pruebas y seguridad](docs/PRUEBAS.md) y [despliegue](docs/DESPLIEGUE.md).

---

## Módulos

### Tienda pública (JSF, sin login de personal)

| Página | Ruta | Qué hace |
|---|---|---|
| Inicio | `/tienda/home.xhtml` | Presentación y productos destacados. |
| Catálogo | `/tienda/catalogo.xhtml` | Buscador con Ajax y botón *Agregar* que actualiza el carrito sin recargar. |
| Carrito | `/tienda/carrito.xhtml` | Tabla de datos JSF; cantidades y quitar con Ajax. |
| Checkout | `/tienda/checkout.xhtml` | Recojo o delivery (dirección y GPS). Invitado con documento único o cliente con sesión. |
| Mis pedidos | `/tienda/mis-pedidos.xhtml` | Historial, búsqueda por número, nombre o teléfono; el estado se refresca con jQuery + API. |
| Registro / ingreso | modal en todas las páginas | Documento único (DNI, CE o pasaporte); vincula compras anteriores como invitado. |

Las URL antiguas (`/home`, `/catalogo`, `/carrito`, `/checkout`, `/mis-pedidos`) redirigen a estas páginas.

### Panel del personal

Roles: `ADMIN`, `VENTAS`, `COCINA`, `REPARTIDOR` (sesión `HttpSession`, `AuthFilter` protege `/app/*`).

| Módulo | JSP | JSF | Roles |
|---|---|---|---|
| Dashboard | `/app/dashboard` | `/app/jsf/dashboard.xhtml` | Todos |
| Productos, Clientes, Invitados, Pedidos, Punto de venta | `/app/...` | `/app/jsf/....xhtml` | ADMIN, VENTAS |
| Ingredientes, Recetas, Producción | `/app/...` | `/app/jsf/....xhtml` | ADMIN, COCINA |
| Inventario (BootsFaces) | — | `/app/jsf/inventario.xhtml` | ADMIN, VENTAS |
| Reparto | `/app/repartidor` | `/app/jsf/repartidor.xhtml` | ADMIN, VENTAS, REPARTIDOR |
| Movimientos, Usuarios, Reportes (con **Exportar a Excel**) | `/app/...` | `/app/jsf/....xhtml` | ADMIN |
| **Auditoría** (bitácora JPA) | — | `/app/jsf/auditoria.xhtml` | ADMIN |

Login del personal: JSP en `/login`, JSF en `/jsf/login.xhtml` (comparten la misma sesión).

### API REST

`GET /api/productos`, `GET /api/productos/{id}`, `GET /api/pedidos/{id}/estado` (públicos), `POST /api/documentos/validar` (checkout) y
`PUT /api/pedidos/{id}/estado` (personal con sesión). Detalle y ejemplos en [`docs/API.md`](docs/API.md).

---

## Lógica transaccional destacada

- **Crear pedido**: atiende de inmediato lo que el stock permita, descuenta `productos.stock` y registra el
  movimiento, todo en una sola transacción JDBC (`PedidoDAO.crear`).
- **Cancelar pedido**: devuelve el stock atendido y registra la reversa.
- **Producción**: exige receta, descuenta ingredientes, suma stock al terminar y actualiza el pedido de origen.
- **Documento único**: un documento pertenece a una sola persona (cliente o invitado); al registrarse, las compras
  como invitado se vinculan solo si demuestra un pedido anterior (límite de 5 intentos cada 15 minutos).

Cada operación abre su propia `Connection`, usa `setAutoCommit(false)` y hace `rollback()` si algo falla.

---

## Seguridad

BCrypt, límite de intentos, cambio de sesión al ingresar, `AuthFilter` por rol, consultas con parámetros, texto
limpio/escapado, cabeceras HTTP de seguridad, cookie `HttpOnly` y `SameSite=Lax` y bitácora de auditoría. Resultados de las pruebas y
observaciones pendientes en [`docs/PRUEBAS.md`](docs/PRUEBAS.md).

---

## Estructura del proyecto

```
SVIR-JEE/
├── pom.xml
├── schema.sql                  # 14 tablas + datos de ejemplo
├── deploy.bat                  # despliegue en Tomcat
├── scripts/                    # backup-bd.bat, restore-bd.bat
├── docs/                       # documentación técnica (Markdown)
├── prototipos/                 # 3 alternativas de UI estáticas
└── src/
    ├── main/java/com/svir/jee/
    │   ├── api/                # recursos REST + DTO
    │   ├── bean/ , bean/tienda/  # Managed Beans (panel y tienda)
    │   ├── dao/ , db/          # DAO JDBC, ConexionBD, JpaUtil
    │   ├── facade/             # VentaFacade (venta del punto de venta)
    │   ├── filter/             # Encoding, SecurityHeaders, Auth
    │   ├── model/ , servlet/ , util/
    ├── main/resources/         # db.properties(.example), logback.xml, META-INF/persistence.xml
    ├── main/webapp/            # tienda/, app/jsf/, jsf/, WEB-INF/{templates,views}, assets/
    └── test/java/              # 64 pruebas JUnit
```

---

## Instalación y ejecución

```bash
mysql -u root -p < schema.sql                                   # 1. base de datos
copy src\main\resources\db.properties.example src\main\resources\db.properties   # 2. y edita usuario/clave
mvn clean package                                               # 3. pruebas + target/svir-jee.war
deploy.bat                                                      # 4. copia el .war a Tomcat
```

La aplicación queda en `http://localhost:8080/svir-jee/`. En el primer arranque (tabla `usuarios` vacía) se crea el
usuario `admin@dulcemomento.com`; **cambia su contraseña al entrar**. Más detalle en
[`docs/DESPLIEGUE.md`](docs/DESPLIEGUE.md).

Respaldo y restauración de la base: `scripts\backup-bd.bat` y `scripts\restore-bd.bat`.
Javadoc: `mvn javadoc:javadoc` (se genera en `target/reports/apidocs`).

---

## Prototipos estáticos

`prototipos/alternativa-1|2|3/` son mockups HTML/CSS (Login, Dashboard, Formulario, Tabla y Reportes) en tres estilos.
La *Alternativa 1* es la que se llevó a producción.
