@echo off
rem ============================================================
rem  Respaldo (backup) de la base de datos reposteria_jee.
rem  Genera respaldos\reposteria_jee_AAAAMMDD_HHMM.sql con mysqldump
rem  (estructura + datos + rutinas + triggers, en una sola transaccion
rem  para que el respaldo sea consistente aunque la tienda este en uso).
rem
rem  El usuario y la clave se leen de src\main\resources\db.properties:
rem  no se escriben en este archivo ni se piden por pantalla.
rem
rem  Uso:  scripts\backup-bd.bat
rem  Restaurar:  scripts\restore-bd.bat respaldos\reposteria_jee_AAAAMMDD_HHMM.sql
rem ============================================================
setlocal

set "MYSQL_BIN=C:\Program Files\MySQL\MySQL Server 8.4\bin"
set "BD=reposteria_jee"
set "RAIZ=%~dp0.."
set "PROPS=%RAIZ%\src\main\resources\db.properties"
set "DESTINO=%RAIZ%\respaldos"

if not exist "%MYSQL_BIN%\mysqldump.exe" (
    echo ERROR: no se encontro mysqldump.exe en "%MYSQL_BIN%".
    echo Ajusta la variable MYSQL_BIN al inicio de este archivo.
    exit /b 1
)
if not exist "%PROPS%" (
    echo ERROR: no se encontro %PROPS%
    echo Copia db.properties.example a db.properties y escribe tu clave.
    exit /b 1
)

set "DB_USER="
for /f "usebackq tokens=1,* delims==" %%a in (`findstr /b /c:"db.user=" /c:"db.password=" "%PROPS%"`) do (
    if "%%a"=="db.user" set "DB_USER=%%b"
    if "%%a"=="db.password" set "MYSQL_PWD=%%b"
)
if "%DB_USER%"=="" (
    echo ERROR: db.user no esta definido en db.properties
    exit /b 1
)

for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd_HHmm"') do set "FECHA=%%i"
if not exist "%DESTINO%" mkdir "%DESTINO%"
set "ARCHIVO=%DESTINO%\%BD%_%FECHA%.sql"

echo.
echo === Respaldo de la base de datos %BD% ===
"%MYSQL_BIN%\mysqldump.exe" -u %DB_USER% --default-character-set=utf8mb4 --single-transaction --routines --triggers --databases %BD% --result-file="%ARCHIVO%"
if errorlevel 1 (
    echo.
    echo ERROR: mysqldump fallo. Revisa que MySQL este iniciado y que la clave de db.properties sea correcta.
    if exist "%ARCHIVO%" del /f /q "%ARCHIVO%"
    exit /b 1
)

echo.
echo Respaldo creado: %ARCHIVO%
echo Guardalo fuera de este equipo (nube o disco externo): contiene datos de clientes y NO se sube a GitHub.
endlocal
