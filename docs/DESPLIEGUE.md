# Plan de despliegue

## 1. Requisitos

| Componente | Versión |
|---|---|
| Java (JDK) | 21 |
| Apache Maven | 3.9 o superior |
| Apache Tomcat | 11.0.x (Jakarta EE 11) |
| MySQL Server | 8.x (probado con 8.4) |
| Memoria | 1 GB libre para Tomcat; el `.war` pesa unos 58 MB por las librerías (POI, Hibernate, Jersey, Guava, BootsFaces). |

Tomcat **no** incluye JSF ni CDI: Mojarra (Jakarta Faces 4.1) y Weld 6 viajan dentro del `.war`.

## 2. Base de datos

1. Crear la base y las tablas:

   ```bash
   mysql -u root -p < schema.sql
   ```

   (`schema.sql` crea `reposteria_jee` con sus 14 tablas y datos de ejemplo.)
2. Copiar `src/main/resources/db.properties.example` a `src/main/resources/db.properties` y escribir el usuario y la clave de MySQL.
   Ese archivo **no se sube a GitHub**.
3. Al arrancar, `AppStartupListener` aplica las migraciones que falten y crea el usuario ADMIN inicial si la tabla `usuarios` está vacía.
   Cambia su contraseña en el primer ingreso.

## 3. Construcción con Maven

```bash
mvn clean package
```

- Ejecuta las 64 pruebas; si alguna falla, no se genera el `.war`.
- Resultado: `target/svir-jee.war`.
- Documentación técnica (Javadoc): `mvn javadoc:javadoc` → `target/reports/apidocs/index.html`.

## 4. Despliegue en Tomcat

Con el script del proyecto (ajusta `TOMCAT_HOME` al inicio si Tomcat está en otra carpeta):

```bash
deploy.bat
```

Pasos manuales equivalentes:

1. Detener Tomcat.
2. Borrar `webapps/svir-jee` y `webapps/svir-jee.war`.
3. Copiar `target/svir-jee.war` a `webapps/`.
4. Iniciar Tomcat y esperar a que termine de desplegar (la primera vez tarda más por Hibernate y Jersey).
5. Abrir el navegador y presionar `Ctrl+F5`.

### Direcciones

| Qué | URL |
|---|---|
| Tienda pública | `http://localhost:8080/svir-jee/` |
| Panel JSP del personal | `http://localhost:8080/svir-jee/login` |
| Panel JSF del personal | `http://localhost:8080/svir-jee/jsf/login.xhtml` |
| API REST | `http://localhost:8080/svir-jee/api/productos` |

## 5. Respaldos y restauración

```bash
scripts\backup-bd.bat                                   # crea respaldos\reposteria_jee_AAAAMMDD_HHMM.sql
scripts\restore-bd.bat respaldos\reposteria_jee_....sql # pide confirmación; reemplaza los datos actuales
```

Los scripts leen el usuario y la clave de `db.properties` y usan `mysqldump --single-transaction`, por lo que se
puede respaldar con la tienda en uso. La carpeta `respaldos/` no se sube a GitHub porque contiene datos de clientes.
Recomendación: ejecutar el respaldo cada día y copiarlo a otro equipo o a la nube.

## 6. Registro (logs)

| Archivo | Contenido |
|---|---|
| `<TOMCAT>/logs/svir-jee.log` | Eventos de la aplicación (Logback), rotación diaria, 30 días. |
| `<TOMCAT>/logs/catalina.*.log` | Arranque y errores de Tomcat. |
| Pantalla *Auditoría* (panel JSF, solo ADMIN) | Inicios de sesión, accesos denegados, pedidos de la tienda y reportes. |

## 7. Verificación después de desplegar

1. Abrir la tienda, ver el catálogo, agregar un producto y confirmar que el numerito del carrito cambia sin recargar la página.
2. Entrar a `/svir-jee/api/productos` y ver el JSON.
3. Entrar al panel con el ADMIN, abrir *Reportes* y descargar el Excel.
4. Abrir *Administración > Auditoría* y comprobar que aparece el inicio de sesión.
5. Abrir *Ventas > Inventario* (BootsFaces) y, en el dashboard, pulsar *Ver detalle* en *Alertas de stock*.

## 8. Problemas frecuentes

| Síntoma | Causa probable | Solución |
|---|---|---|
| `No se encontro db.properties` | Falta copiar el ejemplo. | Crear `db.properties` desde `db.properties.example`. |
| La pantalla de Auditoría dice que no pudo leer la lista | La tabla `auditoria` no existe o JPA no pudo conectarse. | Reiniciar la aplicación (la tabla se crea al arrancar) y revisar `svir-jee.log`. El resto del sistema sigue funcionando. |
| `Address already in use` al iniciar Tomcat | Otro Tomcat sigue abierto. | Cerrarlo desde el Administrador de tareas (`java.exe`). |
| Estilos o páginas viejas | Caché del navegador. | `Ctrl+F5`. |
| `/api/...` responde 404 | El `.war` anterior sigue desplegado. | Seguir los pasos manuales del punto 4 (borrar la carpeta desplegada). |
