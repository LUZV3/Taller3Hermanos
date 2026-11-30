-- TALLER3HERMANOS: estructura MySQL 8.4. No elimina ni reemplaza registros.
-- Ejecutar con una cuenta autorizada para crear la base de datos y sus tablas.
CREATE DATABASE IF NOT EXISTS taller3hermanos
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE taller3hermanos;

CREATE TABLE IF NOT EXISTS productos (
  codigo VARCHAR(40) PRIMARY KEY,
  nombre VARCHAR(160) NOT NULL,
  medida VARCHAR(80) NOT NULL,
  marca VARCHAR(80) NOT NULL,
  categoria VARCHAR(30) NOT NULL,
  condicion VARCHAR(10) NOT NULL,
  precio DECIMAL(12,2) NOT NULL,
  cantidad INT NOT NULL DEFAULT 0,
  stock_minimo INT NOT NULL DEFAULT 0,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT chk_producto_precio CHECK (precio > 0),
  CONSTRAINT chk_producto_cantidad CHECK (cantidad >= 0 AND stock_minimo >= 0),
  CONSTRAINT chk_producto_categoria CHECK (categoria IN ('Cámaras','Llantas nuevas','Llantas usadas','Servicios')),
  CONSTRAINT chk_producto_condicion CHECK (
    (categoria = 'Servicios' AND condicion = '' AND cantidad = 0 AND stock_minimo = 0) OR
    (categoria = 'Llantas usadas' AND condicion = 'Usada') OR
    (categoria IN ('Cámaras','Llantas nuevas') AND condicion = 'Nueva')),
  INDEX idx_producto_categoria (categoria, activo),
  INDEX idx_producto_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS proveedores (
  codigo VARCHAR(40) PRIMARY KEY,
  nombre VARCHAR(160) NOT NULL,
  telefono VARCHAR(40) NOT NULL DEFAULT '',
  direccion VARCHAR(255) NOT NULL DEFAULT '',
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  INDEX idx_proveedor_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS operaciones (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  tipo VARCHAR(10) NOT NULL,
  folio VARCHAR(40) UNIQUE,
  fecha DATE NOT NULL,
  proveedor_codigo VARCHAR(40),
  tercero VARCHAR(220) NOT NULL,
  responsable VARCHAR(160) NOT NULL DEFAULT '',
  total DECIMAL(14,2) NOT NULL,
  CONSTRAINT fk_operacion_proveedor FOREIGN KEY (proveedor_codigo) REFERENCES proveedores(codigo),
  CONSTRAINT chk_operacion_tipo CHECK (tipo IN ('Compra','Venta')),
  CONSTRAINT chk_operacion_total CHECK (total > 0),
  CONSTRAINT chk_operacion_proveedor CHECK (
    (tipo = 'Compra' AND proveedor_codigo IS NOT NULL) OR
    (tipo = 'Venta' AND proveedor_codigo IS NULL)),
  INDEX idx_operacion_tipo_fecha (tipo, fecha)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS detalles (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  operacion_id BIGINT NOT NULL,
  producto_codigo VARCHAR(40) NOT NULL,
  nombre VARCHAR(160) NOT NULL,
  categoria VARCHAR(30) NOT NULL,
  cantidad INT NOT NULL,
  precio DECIMAL(12,2) NOT NULL,
  CONSTRAINT fk_detalle_operacion FOREIGN KEY (operacion_id) REFERENCES operaciones(id),
  CONSTRAINT fk_detalle_producto FOREIGN KEY (producto_codigo) REFERENCES productos(codigo),
  CONSTRAINT chk_detalle_cantidad CHECK (cantidad > 0),
  CONSTRAINT chk_detalle_precio CHECK (precio > 0),
  INDEX idx_detalle_producto (producto_codigo, operacion_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS caja (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  fecha DATE NOT NULL,
  tipo VARCHAR(30) NOT NULL,
  concepto VARCHAR(255) NOT NULL,
  importe DECIMAL(14,2) NOT NULL,
  referencia VARCHAR(80) NOT NULL,
  entrada BOOLEAN NOT NULL,
  operacion_id BIGINT UNIQUE,
  CONSTRAINT fk_caja_operacion FOREIGN KEY (operacion_id) REFERENCES operaciones(id),
  CONSTRAINT chk_caja_importe CHECK (importe > 0),
  CONSTRAINT chk_caja_tipo CHECK (tipo IN ('Cobro de venta','Pago de compra','Gasto','Otra entrada','Otra salida')),
  CONSTRAINT chk_caja_sentido CHECK (
    (tipo IN ('Cobro de venta','Otra entrada') AND entrada = TRUE) OR
    (tipo IN ('Pago de compra','Gasto','Otra salida') AND entrada = FALSE)),
  INDEX idx_caja_fecha_tipo (fecha, tipo)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS inventario (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  fecha DATE NOT NULL,
  producto_codigo VARCHAR(40) NOT NULL,
  tipo VARCHAR(30) NOT NULL,
  cantidad INT NOT NULL,
  existencia INT NOT NULL,
  referencia VARCHAR(80) NOT NULL,
  operacion_id BIGINT,
  CONSTRAINT fk_inventario_producto FOREIGN KEY (producto_codigo) REFERENCES productos(codigo),
  CONSTRAINT fk_inventario_operacion FOREIGN KEY (operacion_id) REFERENCES operaciones(id),
  CONSTRAINT chk_inventario_cantidad CHECK (cantidad > 0 AND existencia >= 0),
  CONSTRAINT chk_inventario_tipo CHECK (tipo IN ('Entrada inicial','Compra','Venta')),
  INDEX idx_inventario_producto_fecha (producto_codigo, fecha, id),
  INDEX idx_inventario_fecha (fecha)
) ENGINE=InnoDB;

-- CREATE TABLE IF NOT EXISTS no migra estructuras antiguas incompatibles.
-- Si la base ya existía, revisar sus columnas antes de ejecutar la aplicación.
