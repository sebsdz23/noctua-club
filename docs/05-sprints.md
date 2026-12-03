# 05 - Plan de sprints y SDD

## Sprint 1 - Estructura y administracion (ENTREGADO)

| Historia | Como... | Quiero... | Para... |
|---|---|---|---|
| HU-01 | propietario | registrar mi cuenta la primera vez | administrar el club sin datos precargados |
| HU-02 | personal del club | iniciar y cerrar sesion | entrar solo a mis modulos |
| HU-03 | propietario | crear usuarios y asignarles rol | que cada area tenga su acceso |
| HU-04 | propietario | activar o desactivar cuentas | retirar personal sin borrar su historial |
| HU-05 | cualquier usuario | cambiar mi clave | proteger mi cuenta |
| HU-06 | propietario / adm. turno | crear y editar eventos con aforo | programar las noches del club |
| HU-07 | cualquier rol autorizado | ver eventos y aforo disponible | planificar la operacion |
| HU-08 | cualquier usuario | un panel distinto segun mi rol | llegar rapido a lo mio |

**Criterios de aceptacion verificados**

- `/registro-inicial` responde 302 a `/login` cuando ya existe un usuario.
- Un POST sin `_csrf` termina en `/acceso-denegado?motivo=csrf`.
- Taquilla recibe `/acceso-denegado` al pedir `/usuarios`.
- El propietario no puede desactivarse ni quitarse el rol.
- Un aforo de 0, una hora final anterior a la inicial o una fecha pasada no se guardan.
- Un evento repetido (nombre + fecha) no se guarda.
- Las claves en la tabla `usuario` empiezan por `pbkdf2$` y no contienen la clave.

## Sprint 2 - Operacion y reservas (ENTREGADO)

| Historia | Como... | Quiero... | Para... |
|---|---|---|---|
| HU-09 | taquilla / adm. turno | registrar clientes con documento unico | identificarlos en reservas e ingresos |
| HU-10 | adm. turno | crear reservas validando aforo y duplicados | no sobrevender una noche |
| HU-11 | adm. turno | confirmar y cancelar reservas | controlar el cupo real |
| HU-12 | taquilla | vender entradas simuladas y registrar cortesia | cobrar el acceso |
| HU-13 | seguridad / taquilla | confirmar el ingreso con reserva o entrada | impedir el doble acceso |
| HU-14 | seguridad / adm. turno | consultar el historial de ingresos | auditar la puerta |

**Criterios de aceptacion verificados**

- Un documento repetido no crea un segundo cliente.
- Una reserva duplicada (mismo cliente y evento con estado vigente) se rechaza.
- Una reserva o venta que supera el aforo disponible se rechaza con el numero de cupos.
- Confirmar dos veces la misma reserva informa que ya estaba confirmada.
- Una reserva cancelada libera cupo; una ingresada no se puede cancelar.
- La cortesia emite una entrada con total cero y tipo CORTESIA.
- El ingreso por entrada la marca UTILIZADA y no admite un segundo ingreso.
- El ingreso por reserva exige estado CONFIRMADA y la marca INGRESADA.
- Un codigo invalido o inexistente informa el motivo sin romper la pantalla.
- Taquilla no crea ni cancela reservas; seguridad solo consulta.

## Sprint 3 - Operaciones y cierre (ENTREGADO)

| Historia | Como... | Quiero... | Para... |
|---|---|---|---|
| HU-15 | propietario | gestionar productos y existencias | saber que se puede vender y que falta |
| HU-16 | bartender | registrar entradas, salidas y ajustes | mantener el inventario al dia con trazabilidad |
| HU-17 | bartender | registrar ventas con varias lineas | cobrar y descontar stock en una sola operacion |
| HU-18 | propietario / adm. turno | abrir y cerrar turno con resumen | controlar la caja de cada noche |
| HU-19 | seguridad / adm. turno | registrar y revisar incidencias | dejar constancia de lo ocurrido |
| HU-20 | propietario / adm. turno | consultar reportes con datos reales | tomar decisiones y cerrar caja |

**Criterios de aceptacion verificados**

- Un producto con nombre repetido (sin distinguir mayusculas) no se guarda.
- Editar un producto no cambia el stock; solo los movimientos lo hacen.
- Una salida mayor a la existencia se rechaza e informa cuantas unidades hay.
- Un ajuste fija la existencia en la cantidad indicada y deja movimiento.
- Una venta con una linea sin stock no guarda ninguna linea (rollback).
- El total de la venta es la suma de precio por cantidad de cada linea.
- Cada linea vendida genera un movimiento `SALIDA` con la existencia resultante.
- No se puede abrir un segundo turno mientras exista uno abierto.
- Sin turno abierto se rechazan ventas, movimientos e incidencias.
- El cierre guarda totales de productos, entradas, recaudado, ingresos e incidencias.
- Seguridad solo ve sus incidencias y no puede revisarlas.
- El administrador de turno solo ve los turnos que abrio o cerro.

Entregables tecnicos: `productos/`, `inventario/`, `ventas/`, `turnos/`,
`incidencias/`, `reportes/`, extension de `OperacionDao` para ventas, inventario
y cierre, pruebas funcionales y documentacion.

## Ciclo SDD aplicado

Cada requisito recorre: definicion (RF) -> historia (HU) -> criterios de
aceptacion -> reglas de negocio -> diseno tecnico -> implementacion -> pruebas ->
validacion. El estado de cada RF esta en [`01-requisitos.md`](01-requisitos.md) y
la evidencia de pruebas en [`06-pruebas-sprint1.md`](06-pruebas-sprint1.md),
[`07-pruebas-sprint2.md`](07-pruebas-sprint2.md) y
[`09-pruebas-sprint3.md`](09-pruebas-sprint3.md).

No se implementa ningun modulo fuera del sprint aprobado. Con los tres sprints
cerrados, el panel ya no muestra modulos "en construccion": todas las tarjetas
del alcance son enlaces reales.
