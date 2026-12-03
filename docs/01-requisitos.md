# 01 - Requisitos del sistema

Sistema de gestion para la discoteca **Noctua Club**. Monolito Spring MVC con
Thymeleaf, persistencia MySQL y cinco roles fijos.

## Requisitos funcionales

Estado: **S1, S2 y S3** entregados y verificados.

| ID | Requisito | Modulo | Sprint | Estado |
|---|---|---|---|---|
| RF-01 | Inicio de sesion con usuario y clave | Autenticacion | S1 | Hecho |
| RF-02 | Cierre de sesion con invalidacion de la sesion HTTP | Autenticacion | S1 | Hecho |
| RF-03 | Registro inicial del propietario solo si no existen usuarios | Autenticacion | S1 | Hecho |
| RF-04 | Claves almacenadas con hash PBKDF2-HMAC-SHA256 + salt | Autenticacion | S1 | Hecho |
| RF-05 | Cambio de clave propia desde el perfil | Autenticacion | S1 | Hecho |
| RF-06 | Listado de usuarios con rol y estado | Usuarios | S1 | Hecho |
| RF-07 | Crear usuario con uno de los cinco roles | Usuarios | S1 | Hecho |
| RF-08 | Editar usuario y reasignar rol | Usuarios | S1 | Hecho |
| RF-09 | Activar / desactivar cuentas | Usuarios | S1 | Hecho |
| RF-10 | Panel con mosaicos y estadisticas segun el rol | Dashboard | S1 | Hecho |
| RF-11 | Listado de eventos proximos en el panel | Dashboard | S1 | Hecho |
| RF-12 | Modulos del alcance aun no implementados visibles como "en construccion" | Dashboard | S1 | Hecho |
| RF-13 | Crear evento con fecha, horario, aforo, precio y descripcion | Eventos | S1 | Hecho |
| RF-14 | Validar que la hora final sea posterior a la inicial | Eventos | S1 | Hecho |
| RF-15 | Rechazar aforo menor o igual a cero | Eventos | S1 | Hecho |
| RF-16 | Rechazar fechas pasadas al crear un evento | Eventos | S1 | Hecho |
| RF-17 | Evitar eventos duplicados (mismo nombre y fecha) | Eventos | S1 | Hecho |
| RF-18 | Editar evento sin reducir el aforo por debajo de la ocupacion | Eventos | S1 | Hecho |
| RF-19 | Eliminar evento solo si no tiene reservas, entradas, ingresos ni incidencias | Eventos | S1 | Hecho |
| RF-20 | Consultar disponibilidad de aforo por evento | Eventos | S1 | Hecho |
| RF-21 | Registrar clientes con documento unico | Clientes | S2 | Hecho |
| RF-22 | Editar y consultar clientes | Clientes | S2 | Hecho |
| RF-23 | Crear reserva asociada a cliente y evento | Reservas | S2 | Hecho |
| RF-24 | Impedir reservas duplicadas activas por cliente y evento | Reservas | S2 | Hecho |
| RF-25 | Impedir reservas que superen el aforo disponible | Reservas | S2 | Hecho |
| RF-26 | Consultar y cancelar reservas | Reservas | S2 | Hecho |
| RF-27 | Buscar reservas por codigo, cliente o documento | Taquilla | S2 | Hecho |
| RF-28 | Vender entradas simuladas en taquilla | Taquilla | S2 | Hecho |
| RF-29 | Confirmar ingreso de una reserva | Taquilla | S2 | Hecho |
| RF-30 | Registrar entrada manual autorizada | Taquilla | S2 | Hecho |
| RF-31 | Impedir ingresos duplicados | Taquilla | S2 | Hecho |
| RF-32 | Consultar listas e historial de ingreso | Taquilla | S2 | Hecho |
| RF-33 | Registrar productos con precio, stock y stock minimo | Inventario | S3 | Hecho |
| RF-34 | Editar productos y consultar existencias | Inventario | S3 | Hecho |
| RF-35 | Registrar entradas y salidas de inventario | Inventario | S3 | Hecho |
| RF-36 | Impedir salidas mayores a la existencia disponible | Inventario | S3 | Hecho |
| RF-37 | Consultar movimientos de inventario | Inventario | S3 | Hecho |
| RF-38 | Registrar venta simulada con varias lineas | Ventas | S3 | Hecho |
| RF-39 | Calcular subtotales y total de la venta | Ventas | S3 | Hecho |
| RF-40 | Descontar stock de forma transaccional con la venta | Ventas | S3 | Hecho |
| RF-41 | Asociar la venta al turno abierto | Ventas | S3 | Hecho |
| RF-42 | Abrir turno con responsable | Turnos | S3 | Hecho |
| RF-43 | Garantizar un solo turno abierto | Turnos | S3 | Hecho |
| RF-44 | Cerrar turno con resumen de operaciones | Turnos | S3 | Hecho |
| RF-45 | Bloquear operaciones sin turno abierto | Turnos | S3 | Hecho |
| RF-46 | Registrar incidencias con gravedad, turno y usuario | Incidencias | S3 | Hecho |
| RF-47 | Revisar incidencias y consultar historial | Incidencias | S3 | Hecho |
| RF-48 | Que seguridad consulte solo sus incidencias | Incidencias | S3 | Hecho |
| RF-49 | Reporte por turno con cierre de caja | Reportes | S3 | Hecho |
| RF-50 | Reportes de reservas por evento, ingresos, ventas e inventario | Reportes | S3 | Hecho |

## Requisitos no funcionales

| ID | Requisito |
|---|---|
| NFR-01 | Java 21, Spring Boot 3.5.6, Spring MVC, Thymeleaf, Bootstrap 5, JPA/Hibernate, MySQL 8, Maven |
| NFR-02 | Sin capa service, sin API REST (`@RestController`/`@ResponseBody`), sin JSP, sin H2, sin microservicios |
| NFR-03 | Los controladores se comunican directamente con repositorios o con el DAO transaccional |
| NFR-04 | Todo POST exige token CSRF de sesion; toda ruta privada exige sesion autenticada |
| NFR-05 | El rol se valida en el servidor con `@RolPermitido`, no solo ocultando botones |
| NFR-06 | Sin datos de demostracion: solo el catalogo de roles y el propietario creado desde la UI |
| NFR-07 | Interfaz oscura responsive con la paleta del proyecto y confirmacion de operaciones destructivas |
| NFR-08 | Operaciones que afectan varias tablas se ejecutan en una transaccion con bloqueo pesimista |
| NFR-09 | Entregables: codigo fuente, `pom.xml`, `application.properties.example`, `docs/schema.sql`, manuales |
