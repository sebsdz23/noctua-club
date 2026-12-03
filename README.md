# Noctua Club - Sistema de gestion para una discoteca

Aplicacion web monolitica para administrar eventos, personal, clientes, reservas,
aforo, taquilla, control de ingreso, inventario, ventas, turnos, incidencias y
reportes de una discoteca.

| Dato | Valor |
|---|---|
| Stack | Java 21, Spring Boot 3.5.6, Spring MVC, Thymeleaf, Bootstrap 5, JPA/Hibernate, MySQL 8, Maven |
| Puerto | 8090 |
| Base de datos | `discoteca` (MySQL 8, utf8mb4) |
| Persistencia | Controlador -> repositorio / DAO -> Hibernate (sin capa service) |
| Estado | Sprints 1, 2 y 3 entregados y verificados |

## Capturas del sistema

Capturas reales de la aplicacion con datos de verificacion. La base de datos de
prueba no se incluye en el repositorio y los nombres y documentos de clientes
fueron anonimizados para las capturas.

### Portada publica

![Portada de la aplicacion](docs/capturas/14-landing.png)

### Acceso

![Pantalla de ingreso](docs/capturas/01-login.png)

### Modulos del sistema

| Captura | Captura |
|---|---|
| ![Panel del propietario](docs/capturas/02-panel.png) | ![Eventos](docs/capturas/03-eventos.png) |
| ![Reservas](docs/capturas/04-reservas.png) | ![Taquilla](docs/capturas/05-taquilla.png) |
| ![Ingresos](docs/capturas/06-ingresos.png) | ![Productos](docs/capturas/07-productos.png) |
| ![Inventario](docs/capturas/08-inventario.png) | ![Ventas](docs/capturas/09-ventas.png) |
| ![Nueva venta](docs/capturas/10-venta-nueva.png) | ![Turnos](docs/capturas/11-turnos.png) |
| ![Incidencias](docs/capturas/12-incidencias.png) | ![Reportes](docs/capturas/13-reportes.png) |

## Requisitos

- JDK 21 o superior (probado con JDK 25 compilando `--release 21`).
- MySQL 8.0 en ejecucion.
- El Maven Wrapper incluido (`mvnw` / `mvnw.cmd`). No hace falta Maven instalado.

## 0. Clonar el repositorio

```bash
git clone https://github.com/sebsdz23/noctua-club.git
cd noctua-club
```

## 1. Preparar la base de datos

Con un MySQL propio (puerto 3306) ejecuta como administrador:

```sql
CREATE DATABASE discoteca CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'discoteca_app'@'localhost' IDENTIFIED BY 'CAMBIAR_CLAVE';
GRANT ALL PRIVILEGES ON discoteca.* TO 'discoteca_app'@'localhost';
FLUSH PRIVILEGES;
```

Tambien puedes crear el esquema completo desde el script:

```bash
mysql -u root -p < docs/schema.sql
```

Notas del entorno de desarrollo del autor:

- La instancia del proyecto es el servicio de Windows **`MySQLNoctua`**
  (`Inicio: Automático`) en `127.0.0.1:3307`, con datadir
  `C:\ProgramData\mysql-noctua\data` y configuracion en
  `C:\ProgramData\mysql-noctua\my.ini`. Arranca solo al encender el equipo.
- El servicio `MySQL80` original (puerto 3306) no se modifico.
- `iniciar-bd.cmd` solo comprueba el estado del servicio y lo inicia si esta
  detenido (requiere consola de administrador).

### Comandos utiles del servicio

```powershell
Get-Service MySQLNoctua                  # estado y tipo de inicio
net stop MySQLNoctua                     # detener (consola de administrador)
net start MySQLNoctua                    # iniciar (consola de administrador)
Restart-Service MySQLNoctua              # reiniciar (consola de administrador)
```

Si algun dia hay que reinstalarlo:

```powershell
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe' --remove MySQLNoctua
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe' --install MySQLNoctua --defaults-file='C:\ProgramData\mysql-noctua\my.ini'
sc.exe config MySQLNoctua start= auto
net start MySQLNoctua
```

## 2. Configurar la aplicacion

Copia la plantilla y ajusta usuario, clave y puerto:

```bash
copy src\main\resources\application.properties.example src\main\resources\application.properties
```

`application.properties` no se versiona. La plantilla de entrega es
`application.properties.example`.

## 3. Compilar y ejecutar

Desde la raiz del repositorio, con el wrapper incluido:

```powershell
.\mvnw.cmd clean package
.\mvnw.cmd spring-boot:run
```

En Linux o macOS:

```bash
./mvnw clean package
./mvnw spring-boot:run
```

O directo con el jar:

```powershell
java -jar target\discoteca-1.0.0.jar
```

Abrir <http://localhost:8090> para ver la portada publica. El ingreso del
personal esta en <http://localhost:8090/login>.

## 4. Primer uso

1. Abre `/` y pulsa **Ingresar**; si la base no tiene usuarios, `/login` muestra
   el enlace **Registrar al propietario del club**.
2. Crea la cuenta del propietario (esa ruta se deshabilita en cuanto existe un usuario).
3. Entra con esa cuenta y crea el resto del personal en **Usuarios**.
4. Crea los eventos en **Eventos**.

Cuentas creadas durante la verificacion local (solo existen en esa base, no en el
codigo). Las claves se definen al crear cada cuenta y no se versionan:

| Usuario | Rol |
|---|---|
| `propietario` | Propietario / Administrador |
| `taquilla1` | Taquilla |
| `seguridad1` | Seguridad |
| `bartender1` | Bartender |
| `admin1` | Administrador de turno |

## Funcionalidades del Sprint 1

- **Autenticacion**: ingreso, salida, registro inicial del propietario, cambio de
  clave, PBKDF2 con salt, rotacion de sesion y token CSRF en todos los POST.
- **Usuarios**: alta, edicion, asignacion de los cinco roles, activacion y baja
  logica, con proteccion del ultimo propietario.
- **Eventos**: alta, edicion, consulta, detalle con aforo disponible y borrado
  condicionado a que no existan dependencias.
- **Panel mosaico**: tarjetas distintas por rol, indicadores reales y lista de
  eventos proximos.
- **Diseno**: tema oscuro `#101012`, acento neon `#FF1744`, Bootstrap e iconos
  servidos localmente, confirmaciones con modal y avisos flash.

## Funcionalidades del Sprint 2

- **Clientes**: alta y edicion con documento unico, busqueda por nombre/apellido/
  documento, baja logica y listado con estado.
- **Reservas**: creacion con validacion de aforo y de reserva duplicada, detalle,
  confirmacion y cancelacion con liberacion de cupo.
- **Taquilla**: venta simulada de entradas al precio del evento, entradas de
  cortesia sin cobro, anulacion mientras esten vigentes y total recaudado.
- **Ingresos**: verificacion por codigo `RES-00001` / `ENT-00001` o por numero,
  bloqueo del doble ingreso, cambio de estado (UTILIZADA / INGRESADA) e historial
  filtrable por evento.
- **Integridad**: `OperacionDao` ejecuta reservas, ventas, anulaciones e ingresos
  en una transaccion con bloqueo pesimista del evento o del documento.

## Funcionalidades del Sprint 3

- **Productos**: alta y edicion con nombre unico, categoria, precio, stock minimo
  y baja logica. El stock no se edita a mano: solo cambia con movimientos.
- **Inventario**: entradas, salidas y ajustes con motivo obligatorio, usuario,
  turno y existencia resultante. Una salida mayor al stock se rechaza.
- **Ventas**: varias lineas por venta, subtotales y total calculados con
  `BigDecimal`; descuento de stock y movimiento de salida en la misma transaccion.
- **Turnos**: apertura con responsable, un solo turno abierto (indice unico),
  cierre con totales de productos, entradas, ingresos e incidencias.
- **Incidencias**: gravedad, descripcion, evento opcional, turno y autor.
  Seguridad solo ve las propias; propietario y administrador revisan todas.
- **Reportes**: cierre de caja por turno, productos mas vendidos, ventas,
  entradas, incidencias, movimientos y consolidado de aforo por evento.

### Regla transversal: sin turno abierto no se opera

Con el Sprint 3, **toda venta de productos, venta de entradas, movimiento de
inventario e incidencia exige un turno abierto**. Las reservas y los ingresos en
puerta siguen disponibles sin turno porque no afectan la caja. Si no hay turno,
la interfaz deshabilita el formulario y el DAO rechaza la operacion con un
mensaje explicito.

Las ventas de taquilla anteriores al Sprint 3 conservan `turno_id = NULL`; las
nuevas quedan asociadas al turno vigente y aparecen en su cierre de caja.

## Roles y accesos del Sprint 3

| Modulo | Propietario | Adm. turno | Taquilla | Bartender | Seguridad |
|---|:--:|:--:|:--:|:--:|:--:|
| Productos (crear/editar) | T | - | - | - | - |
| Productos (consultar) | T | L | - | L | - |
| Inventario (mover) | T | - | - | T | - |
| Inventario (consultar) | T | L | - | T | - |
| Ventas (registrar) | T | - | - | T | - |
| Ventas (historial) | T | L (su turno) | - | T (su turno) | - |
| Turnos (abrir/cerrar) | T | T | - | - | - |
| Turnos (consultar) | T | T | T | T | T |
| Incidencias (registrar) | T | T | - | - | T |
| Incidencias (revisar/todas) | T | T | - | - | - |
| Reportes | T | L (su turno) | - | - | - |

## Estructura

```
discoteca/
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/
├── iniciar-bd.cmd
├── docs/
│   ├── capturas/ (14 pantallas del sistema)
│   ├── 01-requisitos.md
│   ├── 02-permisos.md
│   ├── 03-modelo-er.md
│   ├── 04-arquitectura.md
│   ├── 05-sprints.md
│   ├── 06-pruebas-sprint1.md
│   ├── 07-pruebas-sprint2.md
│   ├── 08-guion-sprint2.md
│   ├── 09-pruebas-sprint3.md
│   └── schema.sql
└── src/
    ├── main/java/com/discoteca/gestion/
    │   ├── DiscotecaApplication.java
    │   ├── config/       WebConfig, CatalogosIniciales
    │   ├── controller/   Auth, Dashboard, Usuario, Evento, Cliente, Reserva, Taquilla,
    │   │                 Ingreso, Producto, Inventario, Venta, Turno, Incidencia, Reporte
    │   ├── dao/          OperacionDao, OperacionException
    │   ├── entity/       13 entidades + enums
    │   ├── repository/   13 repositorios JPA (incluye DetalleVenta)
    │   ├── security/     SesionUsuario, RolPermitido, AuthInterceptor, CabecerasSeguridadFilter
    │   └── util/         ClaveUtil, CodigoUtil, DineroUtil
    ├── main/resources/
    │   ├── application.properties(.example), banner.txt
    │   ├── static/       css, js, img (logo + landing), vendor (Bootstrap + iconos)
    │   └── templates/    landing, index, auth, dashboard, usuarios, eventos, clientes,
    │                     reservas, taquilla, ingresos, productos, inventario, ventas,
    │                     turnos, incidencias, reportes, error, fragments
    └── test/java/com/discoteca/gestion/  ClaveUtilTest, CatalogoRolesTest, CodigoUtilTest,
                                          CabecerasSeguridadFilterTest, ProductoTest,
                                          TurnoTest, VentaTest
```

## Restricciones respetadas

- Sin capa service: los controladores usan repositorios y, para operaciones
  compuestas, un DAO transaccional.
- Sin API REST: solo `@Controller` con vistas Thymeleaf y POST + redirect.
- Sin JSP, sin H2, sin MongoDB, sin microservicios, sin pagos reales.
- Sin datos de demostracion: solo el catalogo de los cinco roles.
- Venta y descuento de stock en una sola transaccion con bloqueo pesimista del
  producto; si una linea no tiene existencias, no se guarda ninguna.
- Un solo turno abierto garantizado por el indice unico de `turno.abierto`.
- Sin turno abierto no se venden entradas ni productos, no se mueve inventario y
  no se registran incidencias.

## Problemas comunes

| Sintoma | Causa / solucion |
|---|---|
| `Communications link failure` | El servicio esta detenido: ejecuta `iniciar-bd.cmd` o `net start MySQLNoctua` como administrador |
| `Access denied for user 'discoteca_app'` | Usuario o clave distintos a los de `application.properties` |
| El enlace de registro inicial no aparece | Ya existe al menos un usuario en la base |
| `Table 'discoteca.usuario' doesn't exist` | Revisa `spring.jpa.hibernate.ddl-auto=update` y los permisos del usuario |
