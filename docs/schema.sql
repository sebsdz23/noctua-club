-- =====================================================================
--  NOCTUA CLUB - Sistema de gestion de discoteca
--  Esquema relacional para MySQL 8.0 (InnoDB, utf8mb4)
--
--  Uso:
--    mysql -u root -p < docs/schema.sql
--
--  El script crea la base de datos, las 13 tablas con sus claves foraneas,
--  restricciones e indices, e inserta unicamente el catalogo de los cinco
--  roles del sistema. NO incluye datos de demostracion: los usuarios,
--  eventos, clientes, reservas y ventas se crean desde la interfaz.
--
--  Si la aplicacion arranca con spring.jpa.hibernate.ddl-auto=update y la
--  base ya existe, Hibernate valida/ajusta el esquema sin borrar informacion.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS discoteca
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE discoteca;

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
DROP TABLE IF EXISTS `cliente`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cliente` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `apellido` varchar(80) NOT NULL,
  `correo` varchar(120) DEFAULT NULL,
  `creado_en` datetime(6) NOT NULL,
  `documento` varchar(20) NOT NULL,
  `nombre` varchar(80) NOT NULL,
  `telefono` varchar(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cliente_documento` (`documento`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `detalle_venta`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `detalle_venta` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int NOT NULL,
  `precio_unitario` decimal(10,2) NOT NULL,
  `subtotal` decimal(12,2) NOT NULL,
  `producto_id` bigint NOT NULL,
  `venta_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_detalle_producto` (`producto_id`),
  KEY `fk_detalle_venta` (`venta_id`),
  CONSTRAINT `fk_detalle_producto` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`),
  CONSTRAINT `fk_detalle_venta` FOREIGN KEY (`venta_id`) REFERENCES `venta` (`id`),
  CONSTRAINT `detalle_venta_chk_1` CHECK (((`cantidad` >= 1) and (`cantidad` <= 100000)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `entrada`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `entrada` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int NOT NULL,
  `emitida_en` datetime(6) NOT NULL,
  `estado` enum('ANULADA','UTILIZADA','VIGENTE') NOT NULL,
  `precio_unitario` decimal(10,2) NOT NULL,
  `tipo` enum('CORTESIA','RESERVA','TAQUILLA') NOT NULL,
  `total` decimal(12,2) NOT NULL,
  `cliente_id` bigint DEFAULT NULL,
  `emitida_por` bigint DEFAULT NULL,
  `evento_id` bigint NOT NULL,
  `reserva_id` bigint DEFAULT NULL,
  `turno_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_entrada_cliente` (`cliente_id`),
  KEY `fk_entrada_usuario` (`emitida_por`),
  KEY `fk_entrada_evento` (`evento_id`),
  KEY `fk_entrada_reserva` (`reserva_id`),
  KEY `fk_entrada_turno` (`turno_id`),
  CONSTRAINT `fk_entrada_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `cliente` (`id`),
  CONSTRAINT `fk_entrada_evento` FOREIGN KEY (`evento_id`) REFERENCES `evento` (`id`),
  CONSTRAINT `fk_entrada_reserva` FOREIGN KEY (`reserva_id`) REFERENCES `reserva` (`id`),
  CONSTRAINT `fk_entrada_turno` FOREIGN KEY (`turno_id`) REFERENCES `turno` (`id`),
  CONSTRAINT `fk_entrada_usuario` FOREIGN KEY (`emitida_por`) REFERENCES `usuario` (`id`),
  CONSTRAINT `entrada_chk_1` CHECK (((`cantidad` >= 1) and (`cantidad` <= 1000)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `evento`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `evento` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `aforo` int NOT NULL,
  `creado_en` datetime(6) NOT NULL,
  `descripcion` varchar(300) DEFAULT NULL,
  `estado` enum('CANCELADO','EN_CURSO','FINALIZADO','PROGRAMADO') NOT NULL,
  `fecha` date NOT NULL,
  `hora_fin` time(6) NOT NULL,
  `hora_inicio` time(6) NOT NULL,
  `nombre` varchar(80) NOT NULL,
  `precio_entrada` decimal(10,2) NOT NULL,
  `creado_por` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_evento_usuario` (`creado_por`),
  CONSTRAINT `fk_evento_usuario` FOREIGN KEY (`creado_por`) REFERENCES `usuario` (`id`),
  CONSTRAINT `evento_chk_1` CHECK (((`aforo` <= 100000) and (`aforo` >= 1)))
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `incidencia`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `incidencia` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(400) NOT NULL,
  `estado` enum('ABIERTA','REVISADA') NOT NULL,
  `fecha_hora` datetime(6) NOT NULL,
  `fecha_revision` datetime(6) DEFAULT NULL,
  `gravedad` enum('GRAVE','LEVE','MEDIA') NOT NULL,
  `evento_id` bigint DEFAULT NULL,
  `revisada_por` bigint DEFAULT NULL,
  `turno_id` bigint DEFAULT NULL,
  `usuario_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_incidencia_evento` (`evento_id`),
  KEY `fk_incidencia_revision` (`revisada_por`),
  KEY `fk_incidencia_turno` (`turno_id`),
  KEY `fk_incidencia_usuario` (`usuario_id`),
  CONSTRAINT `fk_incidencia_evento` FOREIGN KEY (`evento_id`) REFERENCES `evento` (`id`),
  CONSTRAINT `fk_incidencia_revision` FOREIGN KEY (`revisada_por`) REFERENCES `usuario` (`id`),
  CONSTRAINT `fk_incidencia_turno` FOREIGN KEY (`turno_id`) REFERENCES `turno` (`id`),
  CONSTRAINT `fk_incidencia_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuario` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `movimiento_inventario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `movimiento_inventario` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` int NOT NULL,
  `fecha_hora` datetime(6) NOT NULL,
  `motivo` varchar(150) NOT NULL,
  `stock_resultante` int NOT NULL,
  `tipo` enum('AJUSTE','ENTRADA','SALIDA') NOT NULL,
  `producto_id` bigint NOT NULL,
  `turno_id` bigint DEFAULT NULL,
  `usuario_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_movimiento_producto` (`producto_id`),
  KEY `fk_movimiento_turno` (`turno_id`),
  KEY `fk_movimiento_usuario` (`usuario_id`),
  CONSTRAINT `fk_movimiento_producto` FOREIGN KEY (`producto_id`) REFERENCES `producto` (`id`),
  CONSTRAINT `fk_movimiento_turno` FOREIGN KEY (`turno_id`) REFERENCES `turno` (`id`),
  CONSTRAINT `fk_movimiento_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuario` (`id`),
  CONSTRAINT `movimiento_inventario_chk_1` CHECK ((`cantidad` >= 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `producto`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `producto` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `categoria` enum('BEBIDA','COCTEL','OTRO','SNACK') NOT NULL,
  `creado_en` datetime(6) NOT NULL,
  `nombre` varchar(80) NOT NULL,
  `precio` decimal(10,2) NOT NULL,
  `stock` int NOT NULL,
  `stock_minimo` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_producto_nombre` (`nombre`),
  CONSTRAINT `producto_chk_1` CHECK ((`stock` >= 0)),
  CONSTRAINT `producto_chk_2` CHECK ((`stock_minimo` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `registro_ingreso`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `registro_ingreso` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fecha_hora` datetime(6) NOT NULL,
  `personas` int NOT NULL,
  `tipo` enum('CORTESIA','RESERVA','TAQUILLA') NOT NULL,
  `entrada_id` bigint DEFAULT NULL,
  `evento_id` bigint NOT NULL,
  `registrado_por` bigint DEFAULT NULL,
  `reserva_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ingreso_reserva` (`reserva_id`),
  UNIQUE KEY `uk_ingreso_entrada` (`entrada_id`),
  KEY `fk_ingreso_evento` (`evento_id`),
  KEY `fk_ingreso_usuario` (`registrado_por`),
  CONSTRAINT `fk_ingreso_entrada` FOREIGN KEY (`entrada_id`) REFERENCES `entrada` (`id`),
  CONSTRAINT `fk_ingreso_evento` FOREIGN KEY (`evento_id`) REFERENCES `evento` (`id`),
  CONSTRAINT `fk_ingreso_reserva` FOREIGN KEY (`reserva_id`) REFERENCES `reserva` (`id`),
  CONSTRAINT `fk_ingreso_usuario` FOREIGN KEY (`registrado_por`) REFERENCES `usuario` (`id`),
  CONSTRAINT `registro_ingreso_chk_1` CHECK (((`personas` >= 1) and (`personas` <= 1000)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `reserva`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reserva` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad_personas` int NOT NULL,
  `estado` enum('CANCELADA','CONFIRMADA','INGRESADA','PENDIENTE') NOT NULL,
  `fecha_reserva` datetime(6) NOT NULL,
  `observaciones` varchar(300) DEFAULT NULL,
  `cliente_id` bigint NOT NULL,
  `evento_id` bigint NOT NULL,
  `registrada_por` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_reserva_cliente` (`cliente_id`),
  KEY `fk_reserva_evento` (`evento_id`),
  KEY `fk_reserva_usuario` (`registrada_por`),
  CONSTRAINT `fk_reserva_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `cliente` (`id`),
  CONSTRAINT `fk_reserva_evento` FOREIGN KEY (`evento_id`) REFERENCES `evento` (`id`),
  CONSTRAINT `fk_reserva_usuario` FOREIGN KEY (`registrada_por`) REFERENCES `usuario` (`id`),
  CONSTRAINT `reserva_chk_1` CHECK (((`cantidad_personas` >= 1) and (`cantidad_personas` <= 1000)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `rol`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rol` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` enum('ADMIN_TURNO','BARTENDER','PROPIETARIO','SEGURIDAD','TAQUILLA') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK43kr6s7bts1wqfv43f7jd87kp` (`nombre`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `turno`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `turno` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `abierto` bit(1) DEFAULT NULL,
  `estado` enum('ABIERTO','CERRADO') NOT NULL,
  `fecha_apertura` datetime(6) NOT NULL,
  `fecha_cierre` datetime(6) DEFAULT NULL,
  `observaciones` varchar(300) DEFAULT NULL,
  `total_entradas` decimal(12,2) DEFAULT NULL,
  `total_incidencias` int DEFAULT NULL,
  `total_ingresos` int DEFAULT NULL,
  `total_productos` decimal(12,2) DEFAULT NULL,
  `total_recaudado` decimal(12,2) DEFAULT NULL,
  `cerrado_por` bigint DEFAULT NULL,
  `responsable_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK2jw1l0j6ug7at4aupfj696ytm` (`abierto`),
  KEY `fk_turno_cierre` (`cerrado_por`),
  KEY `fk_turno_responsable` (`responsable_id`),
  CONSTRAINT `fk_turno_cierre` FOREIGN KEY (`cerrado_por`) REFERENCES `usuario` (`id`),
  CONSTRAINT `fk_turno_responsable` FOREIGN KEY (`responsable_id`) REFERENCES `usuario` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `usuario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuario` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `clave_hash` varchar(160) NOT NULL,
  `correo` varchar(120) NOT NULL,
  `creado_en` datetime(6) NOT NULL,
  `nombre` varchar(80) NOT NULL,
  `usuario` varchar(40) NOT NULL,
  `rol_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_usuario_usuario` (`usuario`),
  KEY `fk_usuario_rol` (`rol_id`),
  CONSTRAINT `fk_usuario_rol` FOREIGN KEY (`rol_id`) REFERENCES `rol` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `venta`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `venta` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fecha_hora` datetime(6) NOT NULL,
  `observacion` varchar(200) DEFAULT NULL,
  `total` decimal(12,2) NOT NULL,
  `turno_id` bigint NOT NULL,
  `usuario_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_venta_turno` (`turno_id`),
  KEY `fk_venta_usuario` (`usuario_id`),
  CONSTRAINT `fk_venta_turno` FOREIGN KEY (`turno_id`) REFERENCES `turno` (`id`),
  CONSTRAINT `fk_venta_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuario` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- ---------------------------------------------------------------------
--  Catalogo de roles (la aplicacion los siembra si la tabla esta vacia)
-- ---------------------------------------------------------------------
INSERT INTO rol (nombre) VALUES
    ('PROPIETARIO'),
    ('ADMIN_TURNO'),
    ('TAQUILLA'),
    ('BARTENDER'),
    ('SEGURIDAD');