# 07 - Pruebas del Sprint 2

Entorno: Windows, JDK 25 compilando con `--release 21`, Spring Boot 3.5.6,
MySQL 8.0.45 en `127.0.0.1:3307` (servicio `MySQLNoctua`, inicio automatico),
aplicacion en `http://localhost:8090`.

## Pruebas automaticas (`mvnw clean package`)

```
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| Clase | Casos |
|---|---|
| `ClaveUtilTest` | hash sin texto plano, salts distintos, verificacion, hash invalido |
| `CatalogoRolesTest` | el enum tiene exactamente los cinco roles |
| `CodigoUtilTest` | RES-/ENT- con ceros, numero solo, minusculas; codigos invalidos |
| `CabecerasSeguridadFilterTest` | la respuesta incluye `nosniff`, `SAMEORIGIN` y `same-origin` |

Las pruebas de integracion no usan H2 (prohibido): se ejecutaron contra MySQL
real por HTTP con `Invoke-WebRequest` y sesion + token CSRF.

## Pruebas funcionales manuales (HTTP real)

| # | Caso | Resultado |
|---|---|---|
| 1 | POST `/clientes/nuevo` valido | 302 `/clientes`, aparece el cliente |
| 2 | POST `/clientes/nuevo` con documento repetido | formulario con "Ya existe un cliente con ese documento" |
| 3 | GET `/clientes?q=laura` | solo el cliente que coincide |
| 4 | GET `/reservas/nuevo?eventoId=1` | formulario con clientes activos y "200 cupos libres" |
| 5 | POST `/reservas/nuevo` (2 personas) | 302 `/reservas`, aparece `RES-00001` en estado Pendiente |
| 6 | Repetir reserva del mismo cliente y evento | "El cliente ya tiene una reserva vigente para este evento" |
| 7 | Reserva de 500 personas con 198 disponibles | "solo quedan 198 cupos para este evento" |
| 8 | POST `/reservas/1/confirmar` | 302 `/reservas`, "Reserva confirmada" |
| 9 | Confirmar dos veces | "La reserva ya estaba confirmada" |
| 10 | GET `/taquilla` | 200; ocupado 2, sin entradas emitidas |
| 11 | POST `/taquilla/vender` (3 entradas) | 302 `/taquilla`; `ENT-00001` con total 150000 |
| 12 | Venta de 500 entradas con 195 disponibles | "solo quedan 195 cupos para este evento" |
| 13 | Venta marcada como cortesia | `ENT-00002`, tipo Cortesia, total 0, "sin cobro" |
| 14 | POST `/ingresos/entrada` con `ENT-00001` | "Ingreso autorizado ... para 3 persona(s)" |
| 15 | Repetir el ingreso de `ENT-00001` | "Esta entrada ya fue utilizada" |
| 16 | POST `/ingresos/reserva` con `RES-00001` | "Ingreso autorizado ... para 2 persona(s)" |
| 17 | Repetir el ingreso de `RES-00001` | "Esta reserva ya tiene un ingreso registrado" |
| 18 | Codigo `abc` en ingreso | "Codigo de reserva invalido" |
| 19 | Codigo `RES-99999` | "La reserva no existe" |
| 20 | GET `/ingresos?eventoId=1` | 2 ingresos, uno por reserva y uno por entrada |
| 21 | Cancelar `RES-00001` despues del ingreso | "El cliente ya ingreso con esta reserva: no se puede cancelar" |
| 22 | Anular `ENT-00001` ya utilizada | "La entrada ya fue utilizada: no se puede anular" |
| 23 | Anular `ENT-00002` vigente | "Entrada ENT-00002 anulada"; ocupado baja de 6 a 5 |
| 24 | Taquilla GET `/taquilla`, `/clientes/nuevo`, `/ingresos` | 200 (permitido) |
| 25 | Taquilla GET `/reservas/nuevo` y `/usuarios` | 302 `/acceso-denegado` |
| 26 | Seguridad GET `/clientes`, `/reservas`, `/ingresos` | 200 (solo lectura) |
| 27 | Seguridad GET `/clientes/nuevo`, `/reservas/nuevo`, `/taquilla` | 302 `/acceso-denegado` |
| 28 | Panel del propietario | mosaicos Eventos, Clientes, Reservas, Taquilla, Ingresos, Usuarios, Perfil |
| 29 | Panel de taquilla | Eventos, Clientes, Reservas, Taquilla, Ingresos, Perfil |
| 30 | Panel de seguridad | Eventos, Clientes, Reservas, Ingresos, Perfil |
| 31 | GET `/reservas?q=RES-00001` | 1 reserva (busqueda por codigo) |
| 32 | GET `/reservas?q=Laura` y `q=1020304050` | 1 reserva (nombre y documento) |
| 33 | GET `/reservas?q=1020304051` (cliente sin reserva) | lista vacia con mensaje |
| 34 | GET `/reservas?q=Laura&eventoId=1` y `eventoId=2` | 1 y 0 resultados |

## Verificacion en base de datos

```sql
SELECT id, cantidad_personas, estado FROM reserva;          -- 1 | 2 | INGRESADA
SELECT id, tipo, cantidad, total, estado FROM entrada;      -- ENT-00001 UTILIZADA / ENT-00002 ANULADA
SELECT id, reserva_id, entrada_id, personas FROM registro_ingreso;
```

Resultado observado:

| Tabla | Contenido |
|---|---|
| `reserva` | 1 reserva de 2 personas en estado INGRESADA |
| `entrada` | `ENT-00001` TAQUILLA 3 personas $150000 UTILIZADA; `ENT-00002` CORTESIA 1 persona $0 ANULADA |
| `registro_ingreso` | 2 filas: una con `entrada_id`, otra con `reserva_id` |
| Aforo ocupado | 5 = 2 (reserva ingresada) + 3 (entrada utilizada); la anulada no cuenta |

## Concurrencia e integridad

- `OperacionDao` bloquea el evento con `PESSIMISTIC_WRITE` antes de validar cupo,
  de modo que dos ventas simultaneas no pueden pasar ambas la validacion.
- La reserva o la entrada se bloquean igualmente antes de registrar el ingreso.
- Los indices unicos `uk_ingreso_reserva` y `uk_ingreso_entrada` impiden fisicamente
  un segundo ingreso del mismo documento.
- Cualquier `OperacionException` produce rollback: no queda una entrada emitida sin
  actualizar su estado ni un ingreso sin marcar el documento.

## Endurecimiento HTTP

| Mejora | Verificacion |
|---|---|
| `.gitattributes` | `mvnw` en LF y `*.cmd` en CRLF al versionar |
| `CabecerasSeguridadFilter` | `GET /` y `/vendor/bootstrap/bootstrap.min.css` devuelven `X-Content-Type-Options: nosniff`, `X-Frame-Options: SAMEORIGIN` y `Referrer-Policy: same-origin` |
| Cookie de sesion | `Set-Cookie: JSESSIONID=...; Path=/; HttpOnly; SameSite=Lax` |

## Riesgos abiertos

- La prueba de concurrencia real (dos hilos HTTP simultaneos) no se automatizo;
  la garantia es el bloqueo pesimista mas los indices unicos.
- Las ventas de taquilla del Sprint 2 se registraron sin turno (`turno_id NULL`).
  **Resuelto en el Sprint 3**: desde entonces la venta exige turno abierto y queda
  asociada a el; las filas historicas se conservan sin turno.
- No hay pruebas automatizadas de UI; la revision visual del mosaico y las tablas
  es manual.
