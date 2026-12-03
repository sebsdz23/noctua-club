# 02 - Matriz de permisos

Cinco roles fijos definidos en `RolNombre`. La matriz se aplica en dos capas:

1. `AuthInterceptor` valida la sesion y la anotacion `@RolPermitido` de cada handler.
2. Cada controlador vuelve a validar reglas de pertenencia (por ejemplo, que un
   usuario no desactive su propia cuenta).

Leyenda: **T** acceso total · **L** solo lectura · **-** sin acceso.

| Modulo / accion | Propietario | Adm. turno | Taquilla | Bartender | Seguridad |
|---|:--:|:--:|:--:|:--:|:--:|
| Iniciar / cerrar sesion | T | T | T | T | T |
| Cambiar su propia clave | T | T | T | T | T |
| Registro inicial del propietario | T (1.ª vez) | - | - | - | - |
| Panel mosaico | T | T | T | T | T |
| Crear usuario / asignar rol | T | - | - | - | - |
| Editar / activar / desactivar usuarios | T | - | - | - | - |
| Crear y editar eventos | T | T | - | - | - |
| Consultar eventos y aforo | T | T | T | - | L |
| Eliminar evento sin dependencias | T | T | - | - | - |
| Crear y editar clientes | T | T | T | - | - |
| Buscar clientes | T | T | T | - | L |
| Crear, editar, cancelar reservas | T | T | - | - | - |
| Consultar reservas | T | T | T | - | L |
| Verificar reserva y confirmar ingreso | T | T | T | - | T |
| Vender entradas en taquilla | T | - | T | - | - |
| Entrada manual / cortesia | T | - | T | - | - |
| Listas e historial de ingreso | T | T | T | - | T |
| Crear y editar productos | T | - | - | L | - |
| Consultar existencias y movimientos | T | L | - | T | - |
| Entradas y salidas de inventario | T | - | - | T | - |
| Registrar ventas simuladas | T | - | - | T | - |
| Historial de ventas | T | L (su turno) | - | T (su turno) | - |
| Abrir y cerrar turno | T | T | - | - | - |
| Consultar turno activo | T | T | T | T | T |
| Registrar incidencia | T | T | - | - | T |
| Revisar incidencias / ver todas | T | T | - | - | - |
| Consultar sus propias incidencias | T | T | - | - | T |
| Reportes generales y cierres | T | L (su turno) | - | - | - |

## Reglas de proteccion adicionales (ya implementadas en S1 y S2)

- El propietario no puede desactivar su propia cuenta.
- El propietario no puede quitarse a si mismo el rol PROPIETARIO.
- El sistema no puede quedar sin ningun propietario activo.
- Un usuario inactivo no puede iniciar sesion (mismo mensaje que una clave erronea).
- Todas las peticiones POST exigen el token CSRF de la sesion.
- Seguridad consulta clientes, reservas e ingresos, pero no puede crear ni modificar
  (los metodos de escritura exigen `@RolPermitido` de propietario, administrador o
  taquilla). Taquilla no crea ni cancela reservas.
- Una reserva solo se puede confirmar o cancelar por propietario o administrador de turno.

## Reglas del Sprint 3

- **Productos**: solo el propietario crea, edita y activa/desactiva. Administrador
  y bartender consultan; el stock no se edita en el formulario, solo con
  movimientos de inventario.
- **Inventario**: propietario y bartender registran entradas, salidas y ajustes;
  el administrador solo consulta existencias e historial.
- **Ventas**: propietario y bartender registran; el administrador y el bartender
  solo ven las ventas propias o las de los turnos que tuvieron a cargo.
- **Turnos**: propietario y administrador abren y cierran; todos los roles
  consultan el turno activo. El cierre calcula los totales y no admite reapertura.
- **Incidencias**: propietario, administrador y seguridad registran; seguridad
  solo consulta las suyas y no puede revisarlas. Revisar y ver todas queda para
  propietario y administrador.
- **Reportes**: el propietario ve todos los turnos y el consolidado general; el
  administrador ve unicamente los turnos que abrio o cerro.
- **Turno obligatorio**: sin turno abierto no se venden entradas ni productos, no
  se mueve inventario y no se registran incidencias. Las reservas y el control de
  ingreso no dependen de la caja.
