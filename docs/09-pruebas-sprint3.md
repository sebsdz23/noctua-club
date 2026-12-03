# 09 - Pruebas del Sprint 3

Entorno: Windows, JDK 25 compilando con `--release 21`, Spring Boot 3.5.6,
MySQL 8.0.45 en `127.0.0.1:3307` (servicio `MySQLNoctua`), aplicacion en
`http://localhost:8090`.

## Pruebas automaticas (`mvnw clean package`)

```
Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| Clase | Casos |
|---|---|
| `ClaveUtilTest` | hash sin texto plano, salts distintos, verificacion, hash invalido |
| `CatalogoRolesTest` | el enum tiene exactamente los cinco roles |
| `CodigoUtilTest` | RES-/ENT- con ceros, numero solo, minusculas; codigos invalidos |
| `CabecerasSeguridadFilterTest` | `nosniff`, `SAMEORIGIN` y `same-origin` |
| `ProductoTest` | valores por defecto y stock bajo en el minimo |
| `TurnoTest` | nace abierto, cierre y liberacion de la bandera unica |
| `VentaTest` | detalle enlazado, subtotal y codigo `VTA-00007` |

Las pruebas de integracion no usan H2 (prohibido): se ejecutaron contra MySQL
real por HTTP con sesion y token CSRF.

## Pruebas funcionales manuales (HTTP real)

| # | Caso | Resultado |
|---|---|---|
| 1 | Login del propietario | 302 `/panel` |
| 2 | GET panel, productos, inventario, ventas, turnos, incidencias, reportes | 200, sin error de plantilla |
| 3 | POST `/productos/nuevo` (Cerveza Noctua, stock 10) | producto creado |
| 4 | POST `/productos/nuevo` (Ron Viejo, stock 4) | producto creado |
| 5 | Nombre repetido cambiando mayusculas | "Ya existe un producto con ese nombre" |
| 6 | Precio negativo | "El precio no puede ser negativo" |
| 7 | POST `/turnos/abrir` | turno abierto con el usuario de sesion |
| 8 | Abrir un segundo turno | "Ya hay un turno abierto" |
| 9 | Movimiento `ENTRADA` de 6 | existencia 16 |
| 10 | Movimiento `SALIDA` de 2 | existencia 14 |
| 11 | Movimiento `SALIDA` de 999 | "solo hay 14" |
| 12 | Movimiento `AJUSTE` a 12 | existencia fijada en 12 |
| 13 | Movimiento con cantidad 0 | "debe ser mayor que cero" |
| 14 | Venta de 3 cervezas + 2 rones | `VTA-00001`, total 178000 |
| 15 | Venta de 100 cervezas con 12 | "Stock insuficiente ... solo quedan 12" |
| 16 | Venta sin lineas | "Agrega al menos un producto a la venta" |
| 17 | GET `/ventas/1` | detalle con subtotales 18000 y 160000 |
| 18 | POST `/incidencias/nueva` (GRAVE, evento 1) | incidencia abierta |
| 19 | Incidencia sin descripcion | "La descripcion es obligatoria" |
| 20 | POST `/incidencias/1/revisar` | estado REVISADA y revisor |
| 21 | Revisar dos veces | "ya estaba revisada" |
| 22 | GET `/reportes?turnoId=1` con turno abierto | totales calculados en vivo |
| 23 | GET `/turnos/1` | venta `VTA-00001` e incidencia |
| 24 | POST `/turnos/1/cerrar` | productos 178000, entradas 0, incidencias 1 |
| 25 | Cerrar dos veces | "ya estaba cerrado" |
| 26 | Venta de productos sin turno | redirige a `/turnos`, "No hay turno abierto" |
| 27 | Movimiento de inventario sin turno | "No hay turno abierto" |
| 28 | Taquilla en productos, ventas, inventario, incidencias y reportes | `/acceso-denegado` |
| 29 | Taquilla en turnos y venta de entradas sin turno | 200 y "No hay turno abierto" |
| 30 | Seguridad en incidencias | solo ve las propias; revisar da acceso denegado |
| 31 | Bartender en productos | consulta; sin boton de alta; POST de alta denegado |
| 32 | Bartender en inventario y ventas | permitido |
| 33 | Bartender en incidencias y reportes | acceso denegado |
| 34 | Administrador en productos, inventario, ventas, incidencias y reportes | 200 |
| 35 | Administrador abre turno 2 | responsable `admin1` |
| 36 | Taquilla vende 2 entradas del evento 3 | `ENT-00004`, turno 2, total 100000 |
| 37 | Venta de 500 entradas con 98 cupos | "solo quedan 98 cupos" |
| 38 | Bartender registra entrada de 1 cerveza | existencia 10 |
| 39 | Bartender vende 1 cerveza | `VTA-00002`, total 6000 |
| 40 | Seguridad registra incidencia | asociada al turno 2 y a su usuario |
| 41 | Reporte del administrador | turno 2, entradas 100000, productos 6000 |
| 42 | Administrador cierra turno 2 | recaudado 106000, 1 incidencia |
| 43 | Administrador pide el turno 1 | no lo ve; el selector muestra solo el turno 2 |
| 44 | Editar producto con stock 999 en el formulario | el stock real sigue en 9 |
| 45 | Desactivar producto y venderlo | "esta inactivo" |
| 46 | Reactivar el producto | producto disponible otra vez |
| 47 | Panel de cada rol | mosaicos y modulos del Sprint 3 sin errores |
| 48 | Cerrar el turno 3 y repetir venta, inventario e incidencia | las tres operaciones quedan bloqueadas |
| 49 | Abrir el turno 4 y consultar la lista con turno activo | boton "Cerrar turno" y mensaje del modal correctos |
| 50 | Taquilla y seguridad consultan turnos | solo ven el turno activo, sin historial ni totales de turnos pasados |
| 51 | Bartender vende en un turno abierto por el administrador | `VTA-00003` visible en su historial y en el detalle |
| 52 | GET `/` sin sesion | 200, portada publica de la aplicacion |
| 53 | GET `/login` y autenticacion | formulario de ingreso y redireccion a `/panel` |

## Verificacion en base de datos

```sql
SELECT id, estado, abierto, total_productos, total_entradas,
       total_recaudado, total_ingresos, total_incidencias
FROM turno;

SELECT id, nombre, stock, stock_minimo, activo FROM producto;
SELECT id, turno_id, tipo, cantidad, total FROM entrada;
SELECT id, turno_id, usuario_id, total FROM venta;
SELECT tipo, cantidad, stock_resultante, motivo FROM movimiento_inventario;
```

Resultado observado al cerrar la verificacion:

| Tabla | Contenido |
|---|---|
| `turno` | 7 turnos cerrados; #1 recaudo 178000, #2 recaudo 106000 (6000 productos + 100000 entradas), #6 recaudo 6500; #3, #4, #5 y #7 en cero |
| `producto` | Cerveza Noctua stock 8 (minimo 4); Ron Viejo stock 2 (minimo 2, en alerta) |
| `venta` | 3 ventas: 178000 del propietario, 6000 y 6500 del bartender |
| `detalle_venta` | 4 lineas con precio y subtotal historicos |
| `entrada` | 4 entradas; `ENT-00004` con `turno_id = 2` y 100000 |
| `movimiento_inventario` | 8 movimientos: entradas, salidas, ajuste y las salidas de cada venta |
| `incidencia` | 2: una del propietario (revisada) y una de seguridad (abierta) |

## Concurrencia e integridad

- La venta bloquea el turno abierto y cada producto con `PESSIMISTIC_WRITE`,
  siempre en orden de id para evitar interbloqueos.
- El stock se descuenta en la misma transaccion que crea la venta; una linea sin
  existencias produce rollback de toda la venta.
- `turno.abierto` con indice unico impide dos turnos abiertos aunque dos
  administradores pulsen "Abrir" al mismo tiempo.
- El cierre bloquea la fila del turno; una venta no puede quedar asociada a un
  turno que se cerro en paralelo.
- Los totales del cierre quedan guardados en `turno`, de modo que el reporte
  conserva la foto aunque luego cambien precios o productos.

## Riesgos abiertos

- La prueba de concurrencia real (dos hilos HTTP simultaneos) no se automatizo;
  la garantia es el bloqueo pesimista mas el indice unico de `turno.abierto`.
- No hay pruebas automatizadas de interfaz; la revision visual de las seis
  pantallas nuevas es manual.
- Las entradas de taquilla del Sprint 2 conservan `turno_id NULL`; no aparecen en
  el cierre de un turno, pero si en su evento y en el consolidado general.
- El control de ingreso no se asocia a un turno: el cierre cuenta los ingresos
  ocurridos dentro de la ventana de apertura, de modo que un ingreso posterior al
  cierre no modifica el total ya guardado.
- El ajuste de inventario fija la existencia en la cantidad indicada (no es un
  delta); el formulario lo explica y el movimiento guarda la existencia resultante.
