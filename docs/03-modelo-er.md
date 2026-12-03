# 03 - Modelo entidad-relacion

Modelo normalizado (3FN) de 13 tablas. El esquema ejecutable esta en
[`schema.sql`](schema.sql); las entidades JPA viven en `entity/`.

## Diagrama

```mermaid
erDiagram
    ROL ||--o{ USUARIO : asigna
    USUARIO ||--o{ EVENTO : crea
    USUARIO ||--o{ TURNO : responde
    USUARIO ||--o{ VENTA : registra
    USUARIO ||--o{ MOVIMIENTO_INVENTARIO : ejecuta
    USUARIO ||--o{ INCIDENCIA : reporta
    USUARIO ||--o{ ENTRADA : emite
    USUARIO ||--o{ REGISTRO_INGRESO : controla
    EVENTO ||--o{ RESERVA : recibe
    EVENTO ||--o{ ENTRADA : emite
    EVENTO ||--o{ INCIDENCIA : afecta
    CLIENTE ||--o{ RESERVA : solicita
    CLIENTE ||--o{ ENTRADA : compra
    RESERVA ||--o| REGISTRO_INGRESO : verifica
    RESERVA ||--o{ ENTRADA : origina
    ENTRADA ||--o| REGISTRO_INGRESO : verifica
    PRODUCTO ||--o{ DETALLE_VENTA : contiene
    PRODUCTO ||--o{ MOVIMIENTO_INVENTARIO : afecta
    VENTA ||--|{ DETALLE_VENTA : compone
    TURNO ||--o{ VENTA : agrupa
    TURNO ||--o{ ENTRADA : agrupa
    TURNO ||--o{ MOVIMIENTO_INVENTARIO : agrupa
    TURNO ||--o{ INCIDENCIA : agrupa
```

## Diccionario de tablas

| Tabla | Clave primaria | Claves foraneas | Restricciones principales |
|---|---|---|---|
| `rol` | id | - | `nombre` unico (5 valores del enum) |
| `usuario` | id | rol_id | `usuario` unico, `clave_hash` obligatorio, `activo` |
| `evento` | id | creado_por | `aforo > 0`, `precio_entrada >= 0`, `hora_fin > hora_inicio` (aplicacion) |
| `cliente` | id | - | `documento` unico, telefono y nombre obligatorios |
| `reserva` | id | cliente_id, evento_id, registrada_por | `cantidad_personas >= 1`, una reserva activa por cliente y evento |
| `entrada` | id | evento_id, cliente_id, reserva_id, turno_id, emitida_por | `cantidad >= 1`, `total >= 0`, estado VIGENTE/UTILIZADA/ANULADA |
| `registro_ingreso` | id | evento_id, reserva_id, entrada_id, registrado_por | `reserva_id` unico y `entrada_id` unico (anti doble ingreso) |
| `producto` | id | - | `nombre` unico, `stock >= 0`, `stock_minimo >= 0` |
| `movimiento_inventario` | id | producto_id, usuario_id, turno_id | `cantidad > 0`, guarda `stock_resultante` |
| `venta` | id | turno_id, usuario_id | `total >= 0`, total = suma de subtotales |
| `detalle_venta` | id | venta_id, producto_id | `cantidad >= 1`, `subtotal >= 0` |
| `turno` | id | responsable_id, cerrado_por | `abierto` unico nullable: garantiza un solo turno abierto |
| `incidencia` | id | turno_id, usuario_id, evento_id, revisada_por | `descripcion` obligatoria, gravedad LEVE/MEDIA/GRAVE |

## Reglas de integridad

1. **Aforo sin doble conteo**
   `ocupado = suma(reservas con estado <> CANCELADA) + suma(entradas con estado <> ANULADA y sin reserva)`.
   Un ingreso no libera ni suma aforo: la persona sigue dentro del establecimiento.
2. **Ingreso unico**: los indices unicos de `registro_ingreso.reserva_id` y
   `registro_ingreso.entrada_id` impiden registrar dos veces el mismo documento.
3. **Turno unico**: `turno.abierto` vale TRUE mientras el turno esta activo y NULL
   al cerrarlo; el indice unico permite muchos NULL y un solo TRUE.
4. **Integridad referencial**: todas las claves foraneas usan `ON DELETE RESTRICT`,
   por lo que un evento con reservas no puede borrarse.
5. **Bajas logicas**: usuarios y productos se desactivan (`activo = false`) para no
   romper el historial de ventas, movimientos y eventos creados.
6. **Transacciones**: las operaciones que tocan varias tablas se ejecutan en
   `OperacionDao` con `@Transactional` y bloqueo pesimista (`PESSIMISTIC_WRITE`)
   sobre el evento, la reserva, la entrada, el turno o el producto. Cubre reservas,
   venta de entradas, anulaciones e ingresos (Sprint 2) y venta de productos,
   movimientos de inventario y cierre de turno (Sprint 3).
7. **Stock y venta**: el stock se descuenta en la misma transaccion que crea la
   venta y su detalle; cada linea genera un movimiento `SALIDA` con la existencia
   resultante. Una salida o venta mayor a la existencia se rechaza.
8. **Caja**: un solo turno abierto (indice unico nullable), y toda operacion de
   caja o inventario exige turno abierto. El cierre guarda una foto de los totales.
9. **Sin datos de demostracion**: solo se siembran los cinco roles. El resto de
   registros se crea desde la interfaz.
