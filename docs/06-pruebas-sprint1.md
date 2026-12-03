# 06 - Pruebas del Sprint 1

Entorno: Windows, JDK 25 compilando con `--release 21`, Spring Boot 3.5.6,
MySQL 8.0.45 en `127.0.0.1:3307` (servicio de Windows `MySQLNoctua`, inicio
automatico), aplicacion en `http://localhost:8090`.

## Pruebas automaticas (`mvnw clean package`)

```
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| Clase | Casos |
|---|---|
| `ClaveUtilTest` | el hash no expone la clave; salts distintos; verificacion correcta/incorrecta; hash invalido rechazado |
| `CatalogoRolesTest` | el enum tiene exactamente los cinco roles |

No se agregaron pruebas `@SpringBootTest` porque el proyecto no puede usar H2:
las pruebas de integracion requieren MySQL y se ejecutan manualmente (abajo).

## Pruebas funcionales manuales (HTTP real)

| # | Caso | Resultado |
|---|---|---|
| 1 | GET `/` sin sesion | 200, formulario de ingreso |
| 2 | GET `/registro-inicial` | 200, formulario del propietario |
| 3 | POST `/registro-inicial` valido | 302 `/login` + mensaje "Cuenta de propietario creada" |
| 4 | POST `/login` correcto | 302 `/panel`, saludo con el nombre del usuario |
| 5 | POST `/login` con clave erronea | 200 con "Usuario o clave incorrectos" |
| 6 | GET `/panel` sin sesion | 302 `/login` |
| 7 | POST `/usuarios/nuevo` con rol TAQUILLA | 302 `/usuarios`, aparece la cuenta |
| 8 | POST `/eventos/nuevo` valido | 302 `/eventos`, aparece "Neon Nights" |
| 9 | POST `/eventos/nuevo` con hora fin < hora inicio | formulario con "debe ser posterior a la hora de inicio" |
| 10 | POST `/eventos/nuevo` duplicado | formulario con "Ya existe un evento con ese nombre" |
| 11 | POST sin `_csrf` | 302 `/acceso-denegado?motivo=csrf` |
| 12 | Taquilla GET `/usuarios` | 302 `/acceso-denegado` |
| 13 | Taquilla GET `/eventos` | 200, sin boton "Nuevo evento" |
| 14 | Taquilla GET `/eventos/nuevo` | 302 `/acceso-denegado` |
| 15 | Propietario POST `/usuarios/1/estado` | cuenta protegida, no se desactiva |
| 16 | Propietario POST `/usuarios/1/editar` cambiando su rol | rechazado, sigue PROPIETARIO |
| 17 | POST `/logout` | 302 `/login`, sesion invalidada; `/panel` vuelve a `/login` |
| 18 | GET `/no-existe` con `Accept: text/html` | 404 con pagina propia del club |
| 19 | Assets `/css`, `/js`, `/img`, `/vendor` | 200 (Bootstrap, iconos y fuente woff2 servidos localmente) |
| 20 | Migracion del datadir a `C:\ProgramData\mysql-noctua\data` | 180 archivos copiados; 2 usuarios, 1 evento y 5 roles intactos |
| 21 | Servicio `MySQLNoctua` instalado con inicio automatico | `Running / Automatic` |
| 22 | Reinicio del servicio (`net stop` + `net start`) | vuelve a `Running`, puerto 3307 a la escucha, la app conecta sin cambios |

## Verificacion en base de datos

```sql
SHOW TABLES;  -- 13 tablas creadas por Hibernate
SELECT r.nombre, COUNT(u.id) FROM rol r LEFT JOIN usuario u ON u.rol_id = r.id GROUP BY r.nombre;
```

Resultado: 5 roles (`PROPIETARIO`, `ADMIN_TURNO`, `TAQUILLA`, `BARTENDER`, `SEGURIDAD`),
1 propietario activo, 1 taquilla activa y 1 evento programado ("Neon Nights",
28/11/2026, 21:00-23:59, aforo 200).

`docs/schema.sql` se genero desde esa misma base (`mysqldump --no-data`), por lo que
el script y el modelo real coinciden.

## Riesgos abiertos

- No hay pruebas automatizadas de UI; la verificacion visual del mosaico es manual.
- Las pruebas de integracion dependen de que MySQL este disponible (no hay H2).
- Los reportes y el cierre de turno se validaran en el Sprint 3.
