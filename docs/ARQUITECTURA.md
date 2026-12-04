# Arquitectura de SVIR-JEE

Sistema de ventas e inventario para la repostería **Dulce Momento** (curso Desarrollo Web Integrado, UTP).
Aplicación web Java 21 empaquetada como `.war` y desplegada en Tomcat 11 con MySQL 8.

## 1. Vista general

```mermaid
flowchart LR
    subgraph Navegador
      T[Tienda pública<br/>/tienda/*.xhtml]
      P[Panel JSF<br/>/app/jsf/*.xhtml]
      J[Panel JSP<br/>/app/*]
      C[Clientes de la API<br/>jQuery, Postman]
    end
    subgraph Tomcat 11
      F[Filtros<br/>Encoding, SecurityHeaders, AuthFilter]
      FS[FacesServlet<br/>Managed Beans CDI]
      S[Servlets JSP]
      R[API REST<br/>Jersey /api/*]
      D[DAO<br/>JDBC puro]
      JP[AuditoriaDAO<br/>JPA / Hibernate]
    end
    DB[(MySQL 8<br/>reposteria_jee)]
    T --> F
    P --> F
    J --> F
    C --> F
    F --> FS
    F --> S
    F --> R
    FS --> D
    S --> D
    R --> D
    FS --> JP
    D --> DB
    JP --> DB
```

Dos paneles de personal conviven (JSP del APF1 y JSF del APF2) y comparten los mismos DAO y la misma sesión
(`usuario`). La **tienda pública** y la **API REST** se agregaron para el avance final.

## 2. Capas y paquetes (`com.svir.jee`)

| Capa | Paquete | Responsabilidad |
|---|---|---|
| Modelo | `model` | Entidades y enumeraciones (`Pedido`, `Producto`, `EstadoPedido`, ...). `Auditoria` es entidad JPA. |
| Acceso a datos | `dao`, `db` | Un DAO por tabla con `PreparedStatement`; `ConexionBD` (singleton) y `JpaUtil` (fábrica JPA). |
| Controlador web (JSP) | `servlet` | Servlets del panel JSP, `ImagenServlet`, `TiendaRedirectServlet` y `StockAjaxServlet` (JSON para el Ajax del dashboard JSF). |
| Controlador web (JSF) | `bean`, `bean.tienda` | Managed Beans CDI: `@ViewScoped`, `@SessionScoped`, `@RequestScoped`. |
| Fachada | `facade` | `VentaFacade`: la venta del punto de venta en una sola operación. |
| API REST | `api` | Recursos Jakarta REST + DTO (`ProductoDTO`, `PedidoEstadoDTO`, `ErrorDTO`). |
| Transversal | `filter`, `util` | Seguridad (`AuthFilter`, `SecurityHeadersFilter`), `Auditor`, `LimiteIntentos`, `ExcelExportador`. |
| Vistas | `webapp/app/jsf`, `webapp/tienda`, `WEB-INF/templates`, `WEB-INF/views` | Facelets (`*.xhtml`) con plantillas y JSP. |

## 3. Patrones de diseño aplicados

| Patrón | Dónde | Para qué |
|---|---|---|
| **MVC** | Modelo `model`, vista Facelets/JSP, controlador `bean`/`servlet` | Separar datos, pantalla y lógica de la petición. |
| **DAO** | `dao/*DAO.java`, `AuditoriaDAO` | Aislar SQL/JPA del resto del sistema. |
| **DTO** | `api/ProductoDTO`, `PedidoEstadoDTO` | Contrato JSON propio, sin exponer campos internos ni datos personales. |
| **Singleton** | `ConexionBD`, `JpaUtil` | Una única fuente de configuración de conexión y una sola `EntityManagerFactory`. |
| **Template Method** | `ListadoBase<T>` | Paginación y filtros de los listados; cada módulo solo define `cargar()` y `textoBusqueda()`. |
| **Facade** | `facade/VentaFacade` (usada por `PosBean`); también `Compradores`, `Auditor`, `ExcelExportador` | Una llamada sencilla que coordina comprador, pedido y comprobante, u oculta varios DAO o una librería. |
| **Front Controller** | `FacesServlet`, `ServletContainer` de Jersey, `AuthFilter` | Un punto de entrada por tecnología. |
| **Filter / Chain of Responsibility** | `EncodingFilter`, `SecurityHeadersFilter`, `AuthFilter` | Reglas transversales antes del controlador. |

## 4. Principios SOLID

- **S** (responsabilidad única): cada DAO maneja una tabla; `ExcelExportador` solo arma el libro; `Auditor` solo registra eventos.
- **O** (abierto/cerrado): `ListadoBase<T>` se extiende (`AuditoriaBean`, `ClienteBean`, ...) sin modificarla.
- **L** (Liskov): todos los listados se usan igual desde las vistas aunque cambie el tipo `T`.
- **I** (segregación de interfaces): los recursos REST están separados por función (`ProductoResource`, `PedidoResource`, `PedidoAdminResource`).
- **D** (inversión de dependencias): los beans reciben `CarritoBean` y `ClienteSesionBean` por inyección CDI (`@Inject`) en lugar de crearlos.

## 5. Librerías de apoyo

| Librería | Uso real en el proyecto |
|---|---|
| **Google Guava** | `ImmutableList` (tipos de documento), `Cache` con expiración (`LimiteIntentos`), `Strings` y `Splitter` (`Textos`). |
| **Apache Commons Lang** | `StringUtils` (normalizar documentos, quitar tildes, recortar). |
| **Apache POI** | Reporte de ventas y stock bajo en Excel (`ExcelExportador`, botón "Exportar a Excel"). |
| **Logback + SLF4J** | Registro en consola y en `logs/svir-jee.log` con rotación diaria (`logback.xml`). |
| **Hibernate (JPA)** | Bitácora de auditoría (`persistence.xml`, unidad `svirPU`). |
| **Jersey + Jackson** | API REST en `/api/*`. |
| **jBCrypt** | Hash de contraseñas. |
| **BootsFaces** | Componentes JSF (`b:panel`, `b:dataTable`) en `/app/jsf/inventario.xhtml`. Es una página independiente porque usa Bootstrap 3 y el resto del sistema usa Bootstrap 5. |
| **jQuery** | Ajax `GET`, `POST` y `PUT` a la API y `GET` al servlet de stock bajo. |
| **JUnit 5 + Mockito** | 64 pruebas automáticas (ver `PRUEBAS.md`). |

## 6. Seguridad por capas

1. **Autenticación**: BCrypt, límite de 5 intentos fallidos cada 15 minutos, cambio de identificador de sesión al ingresar.
2. **Autorización**: `AuthFilter` por rol en `/app/*`; la API de cambio de estado valida el rol de la sesión.
3. **Entrada**: `Textos.limpiar` / `Documentos.validar`; consultas con parámetros (JDBC y JPQL).
4. **Salida**: Facelets escapa `#{...}` por defecto; JSP usa `Textos.escapar`.
5. **Navegador**: cabeceras de seguridad (`SecurityHeadersFilter`) y cookie de sesión `HttpOnly` y `SameSite=Lax`.
6. **Trazabilidad**: tabla `auditoria` (JPA) y log de Logback.

## 7. Correspondencia con la rúbrica del avance final

| Criterio | Dónde se cumple |
|---|---|
| Interfaces gráficas (JSF) | 15 pantallas del panel + 5 de la tienda (`/tienda/*.xhtml`), Facelets, navegación con `h:link`, Ajax con `f:ajax`, Bootstrap 5, BootsFaces, jQuery `GET`, `POST` y `PUT` a la API. |
| Lógica y operaciones | Managed Beans, `h:dataTable`, servlets (incluido el Ajax a `StockAjaxServlet`), `VentaFacade`, API REST (modelo, controlador y servicio). |
| Persistencia BBDD | DAO + JDBC, JPA con `persistence.xml`, `schema.sql`, `scripts/backup-bd.bat` y `restore-bd.bat`. |
| Recursos Java | MVC, DAO, SOLID, TDD (pruebas), Guava, POI, Commons y Logback. |
| Pruebas y seguridad | `docs/PRUEBAS.md`. |
| Despliegue | `docs/DESPLIEGUE.md`, Maven, Tomcat, `deploy.bat`. |
