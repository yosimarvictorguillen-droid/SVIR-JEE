# Pruebas de software y de seguridad

Resultado de la última ejecución de `mvn clean package`: **64 pruebas, 0 fallos, 0 errores, 0 omitidas**.

## 1. Cómo ejecutarlas

```bash
mvn test                 # solo pruebas
mvn clean package        # pruebas + construcción del .war (si una prueba falla, no se genera el .war)
```

- Las pruebas de integración (DAO, JPA, API) usan la base `reposteria_jee` y **solo leen**, con una excepción:
  `AuditoriaDAOTest` guarda una fila con el evento `PRUEBA_JUNIT` y la borra al terminar. Si MySQL no está
  disponible, esas pruebas se **omiten** (no fallan).
- Durante las pruebas se activa `svir.auditoria.apagada=true` (en `pom.xml`) para que los filtros y servlets
  probados no escriban eventos en la bitácora real.

## 2. Inventario de pruebas (TDD y regresión)

| Clase | Pruebas | Qué verifica |
|---|---|---|
| `DocumentosTest` | 8 | Validación de DNI, carné de extranjería y pasaporte; normalización; lista inmutable (Guava). |
| `TextosTest` | 4 | Limpieza de texto, nombres equivalentes sin tildes, escape de HTML. |
| `PaginaTest` | 4 | Cálculo de páginas, parámetros inválidos, `OFFSET` para SQL. |
| `FiltrosTest` | 3 | Armado de la cadena de consulta con codificación. |
| `LimiteIntentosTest` | 4 | Bloqueo al 5.º fallo, independencia por clave, desbloqueo, vencimiento de la ventana. |
| `PasswordUtilTest` | 3 | Hash BCrypt, sal aleatoria, valores nulos. |
| `ExcelExportadorTest` | 3 | El libro `.xlsx` (Apache POI) se genera y se vuelve a leer con los datos correctos. |
| `DaoLecturaTest` | 5 | Consultas JDBC de productos, ingredientes, clientes, usuarios, reportes y pedidos. |
| `AuditoriaDAOTest` | 2 | JPA: `persistence.xml`, guardar, filtrar con JPQL, escapar `LIKE` y borrar. |
| `ApiRestTest` | 9 | API REST en memoria: JSON del catálogo, `404`, id no numérico, `POST` de documento, reglas de rol del `PUT`. |
| `AuthFilterTest` | 6 | Control de acceso por rol en el panel JSP y JSF. |
| `InyeccionSqlTest` | 2 | Seguridad: payloads de inyección SQL en usuario y cliente. |
| `XssTest` | 2 | Seguridad: payloads XSS en `Textos.limpiar` y `Textos.escapar`. |
| `CabecerasSeguridadTest` | 3 | Seguridad: cabeceras HTTP y `no-store` en el panel. |
| `VistasXhtmlTest` | 3 | Las páginas `.xhtml` son XML bien formado, sus plantillas existen y ningún validador toma límites de la fila de una tabla. |
| `VentaFacadeTest` | 3 | La fachada de venta llama al DAO en orden y no crea pedidos con comprobante o comprador inválidos (Mockito). |
| **Total** | **64** | |

## 3. Pruebas de seguridad: resultados y hallazgos

Revisión del código y pruebas automáticas contra los riesgos más comunes (referencia OWASP Top 10).

### Hallazgos corregidos

| ID | Riesgo (OWASP) | Hallazgo | Corrección | Prueba |
|---|---|---|---|---|
| S-01 | A07 Autenticación | Al iniciar sesión se reutilizaba el identificador de sesión anterior (fijación de sesión). | `changeSessionId()` al autenticar (personal JSP, personal JSF y clientes). | Revisión de código |
| S-02 | A07 Autenticación | Sin límite de intentos: se podían probar claves sin parar (fuerza bruta). | `LimiteIntentos`: 5 fallos cada 15 minutos por usuario o documento; cada bloqueo queda en la auditoría. | `LimiteIntentosTest` |
| S-03 | A09 Registro | La contraseña inicial del ADMIN se escribía en el log al arrancar. | Se quitó del mensaje. | Revisión de código |
| S-04 | A05 Configuración | El login JSP mostraba al usuario el mensaje técnico de la base de datos. | Mensaje genérico; el detalle solo va al log. | Revisión de código |
| S-05 | A05 Configuración | Faltaban cabeceras de seguridad (`nosniff`, `X-Frame-Options`, `Referrer-Policy`). | `SecurityHeadersFilter`. | `CabecerasSeguridadTest` |
| S-06 | A05 Configuración | La cookie de sesión era legible desde JavaScript. | `HttpOnly` en `web.xml`. | Revisión de `web.xml` |
| S-07 | A04 Diseño | Tras cerrar sesión, el botón *Atrás* podía mostrar páginas del panel guardadas en caché. | `Cache-Control: no-store` en el panel. | `CabecerasSeguridadTest` |
| S-08 | A03 Inyección (XSS reflejado) | Tras un login fallido, el correo escrito se volvía a imprimir sin escapar dentro del campo del formulario (`value="..."`): una comilla permitía inyectar HTML. | `Textos.limpiar` al leerlo (quita `<`, `>`, `&`, comillas). | `XssTest` |
| S-09 | A01 Control de acceso (CSRF) | OWASP ZAP: la cookie de sesión no declaraba el atributo `SameSite`. | `<CookieProcessor sameSiteCookies="lax"/>` en `META-INF/context.xml`. | Verificado en el navegador (`HttpOnly`, `SameSite=Lax`) |

### Controles verificados (sin hallazgos)

| Riesgo | Resultado | Prueba |
|---|---|---|
| A03 Inyección SQL | Los DAO usan `PreparedStatement` y la auditoría usa parámetros JPQL: los payloads `' OR '1'='1`, `'; DROP TABLE ...` no devuelven filas ni rompen la consulta. | `InyeccionSqlTest`, `AuditoriaDAOTest`, `ApiRestTest` |
| A03 XSS | El texto libre se limpia (`Textos.limpiar`) y se escapa al imprimir (`Textos.escapar`; Facelets escapa `#{}` por defecto). | `XssTest` |
| A01 Control de acceso | Cada rol solo entra a sus módulos; sin sesión se redirige al login; el `PUT` de la API valida el rol. | `AuthFilterTest`, `ApiRestTest` |
| A02 Criptografía | Contraseñas con BCrypt y sal aleatoria; nunca en texto plano. | `PasswordUtilTest` |

### Observaciones pendientes o aceptadas

| ID | Observación | Nivel | Decisión |
|---|---|---|---|
| P-01 | El usuario ADMIN inicial (`admin@dulcemomento.com`) tiene una contraseña conocida. | Medio | Cambiarla en el primer ingreso (pantalla *Usuarios*). |
| P-02 | Cualquiera puede consultar el estado de un pedido si conoce su número (página *Mis pedidos* y `GET /api/pedidos/{id}/estado`). No se muestran datos personales. | Bajo | Aceptado por diseño de la tienda; mejora futura: código de seguimiento. |
| P-03 | En desarrollo se usa HTTP. | Medio | En producción servir por HTTPS y marcar la cookie como `Secure`. |
| P-04 | Los formularios JSP del panel y el `PUT` de la API no llevan token anti-CSRF (JSF sí, por su `ViewState`). | Medio | Mejora futura: token CSRF; la cookie `SameSite=Lax` ya limita las peticiones desde otros sitios. |
| P-05 | No hay `Content-Security-Policy` porque la interfaz usa scripts de CDN y *inline*. | Bajo | Mejora futura. |
| P-06 | Los recursos cargados desde CDN no llevan atributo de integridad (`integrity`). | Medio | Mejora futura. |
| P-07 | BootsFaces 2.0.1 incluye `jquery.datatables` 1.10.23, con una vulnerabilidad conocida (CVE-2021-23445). | Medio | Riesgo aceptado: viene dentro de la librería y solo se carga en la página *Inventario* (ADMIN y VENTAS). Actualizar cuando BootsFaces publique una versión corregida. |

## 4. Análisis con OWASP ZAP

ZAP 2.17.1, 4 de diciembre de 2026, **análisis pasivo** (exploración manual de la tienda y del panel, sin ataques
activos), limitado a `http://localhost:8080`. **Ninguna alerta de riesgo alto.**

| Alerta | Riesgo | Evaluación |
|---|---|---|
| Ausencia de tokens anti-CSRF | Medio | El formulario revisado es JSF, protegido con `ViewState`. Ver P-04. |
| Cabecera `Content-Security-Policy` no configurada | Medio | P-05. |
| Falta de atributo de integridad en recursos externos | Medio | P-06. |
| Librería JavaScript vulnerable | Medio | P-07. |
| Cookie sin atributo `SameSite` | Bajo | Corregida (S-09). |
| Marcas de tiempo Unix | Bajo | Detectada en un archivo de librería (`datatables.min.js`); sin impacto. |
| Scripts JavaScript de otros dominios | Bajo | Esperado: Bootstrap y jQuery desde CDN. |
| 5 avisos informativos | Informativo | Sin acción. |

La corrección S-09 se aplicó después del análisis; no se volvió a ejecutar ZAP.

## 5. Pruebas manuales en pantalla

| Prueba | Resultado |
|---|---|
| Entrar a un módulo sin permiso con un rol distinto de ADMIN | Redirige al dashboard con aviso. |
| Cinco contraseñas incorrectas seguidas | El acceso queda bloqueado 15 minutos. |
| Escribir `<script>alert(1)</script>` en la referencia de un pedido con delivery | Se muestra como texto sin `<` ni `>`; no se ejecuta. |
| Respaldo de la base con `scripts\backup-bd.bat` | Genera el `.sql` con las 14 tablas (la restauración no se ha probado). |

**Pendiente:** OWASP Dependency-Check (`mvn org.owasp:dependency-check-maven:check`) para revisar las librerías.
